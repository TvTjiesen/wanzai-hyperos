[CmdletBinding(SupportsShouldProcess)]
param(
    [Parameter(Mandatory = $true)][string]$ApkPath,
    [string]$Caption = 'Wanzai Demo',
    [string]$StateDir = $env:OPENCLAW_STATE_DIR,
    [string]$CliPath = $env:OPENCLAW_CLI_PATH,
    [string]$NodePath = $env:OPENCLAW_NODE_PATH
)
$ErrorActionPreference = 'Stop'
if (!$StateDir -or !$CliPath -or !(Test-Path -LiteralPath $CliPath -PathType Leaf)) {
    throw 'Specify the isolated OpenClaw state directory and official CLI entry.'
}
$apk = Get-Item -LiteralPath $ApkPath
if ($apk.PSIsContainer -or $apk.Extension -ne '.apk' -or !$apk.Length) { throw 'Expected a nonempty APK.' }
$channel = 'openclaw-weixin'
$StateDir = (Resolve-Path -LiteralPath $StateDir).Path
$env:OPENCLAW_STATE_DIR = $StateDir
$env:OPENCLAW_CONFIG_PATH = Join-Path $StateDir 'openclaw.json'
$env:OPENCLAW_WORKSPACE = Join-Path $StateDir 'workspace'
if ($NodePath) {
    $env:NODE_PATH = $NodePath
}
$pin = [IO.File]::ReadAllText((Join-Path $StateDir 'release-recipient.sha256')).Trim()
if ($pin -notmatch '^[A-Fa-f0-9]{64}$') { throw 'Invalid recipient pin.' }
$cfg = [IO.File]::ReadAllText($env:OPENCLAW_CONFIG_PATH) | ConvertFrom-Json
if ($cfg.plugins.allow -notcontains $channel -or $cfg.gateway.mode -ne 'local' -or $cfg.gateway.bind -ne 'loopback' -or $cfg.gateway.remote.url -or $env:OPENCLAW_GATEWAY_URL) { throw 'Expected isolated local gateway.' }
function Invoke-ReleaseRpc([string]$Method, [hashtable]$Payload) {
    $json = ConvertTo-Json -InputObject $Payload -Depth 5 -Compress
    # Windows PowerShell's legacy argument parser splits quoted JSON at spaces.
    if ($PSVersionTable.PSVersion -lt [version]'7.3' -or $PSNativeCommandArgumentPassing -eq 'Legacy') {
        $json = $json.Replace(' ', '\u0020').Replace('"','\"')
    }
    $ErrorActionPreference = 'Continue'
    $output = & node $CliPath gateway call $Method --params $json --json --timeout 90000 2>&1
    $ErrorActionPreference = 'Stop'
    $response = ($output | Out-String).Trim()
    if ($LASTEXITCODE -ne 0) {
        $reason = [regex]::Match($response,'Weixin rejected \w+=-?\d+|missing reply context|recipient does not match binding|fetch failed|invalid send params|gateway closed|timed out|not allowed|unconfirmed response|invalid response').Value
        throw "Gateway $Method failed ($reason). Check WeChat before retrying."
    }
    try { return ConvertFrom-Json -InputObject $response -ErrorAction Stop } catch { throw "Cannot verify $Method response." }
}
$routes = (Invoke-ReleaseRpc 'sessions.list' @{includeLastMessage=$false}).sessions
$targets = @($routes | Where-Object { $_.lastChannel -eq $channel -and $_.kind -eq 'direct' -and $_.lastTo -cmatch '^[a-zA-Z0-9_-]+@im\.wechat$' -and $_.lastAccountId })
if ($targets.Count -ne 1) { throw 'No unique direct WeChat route. No file sent.' }
$target = $targets[0]
$bytes = [Text.Encoding]::UTF8.GetBytes($target.lastAccountId + '|' + $target.lastTo)
$digest = [BitConverter]::ToString([Security.Cryptography.SHA256]::Create().ComputeHash($bytes)).Replace('-','')
if ($digest -ne $pin) { throw 'Recipient changed. No file sent.' }
$sha = (Get-FileHash -LiteralPath $apk.FullName -Algorithm SHA256).Hash.ToLowerInvariant()
$name = 'wanzai-demo-' + $sha.Substring(0,8) + '.apk'
$ledger = Join-Path $StateDir 'release-receipts'
$receipt = Join-Path $ledger "$sha.txt"
Write-Output "Verified pinned self-chat, SHA256=$sha bytes=$($apk.Length)"
if (Test-Path -LiteralPath $receipt) {
    $previous = [IO.File]::ReadAllText($receipt).Trim()
    if ($previous -notin @('submitted','desktop-confirmed')) { throw 'Earlier attempt unresolved. Check WeChat before retrying.' }
    Write-Output "Duplicate skipped: $previous"
    return
}
if (!$PSCmdlet.ShouldProcess('Pinned WeChat self-chat', "Submit $name")) { return }
$copy = Join-Path $env:OPENCLAW_WORKSPACE $name
if (!(Test-Path -LiteralPath $copy)) { [IO.File]::Copy($apk.FullName,$copy,$false) }
if ((Get-FileHash -LiteralPath $copy).Hash -ne $sha) { throw 'Staged APK changed.' }
$request = @{channel=$channel;accountId=$target.lastAccountId;to=$target.lastTo;mediaUrl=$copy.Replace('\','/');message="$Caption ($($sha.Substring(0,8)))";idempotencyKey="wanzai-$sha"}
[IO.Directory]::CreateDirectory($ledger) | Out-Null
# Reserve the hash atomically. An interrupted submission must be reconciled before resending.
[IO.File]::Open($receipt,[IO.FileMode]::CreateNew,[IO.FileAccess]::Write,[IO.FileShare]::None).Dispose()
$result = Invoke-ReleaseRpc 'send' $request
if ($result.channel -ne $channel -or !$result.messageId -or $result.runId -ne $request.idempotencyKey) {throw 'Unverified send response. Check WeChat before retrying.'}
[IO.File]::WriteAllText($receipt,'submitted')
Write-Output 'Gateway submission acknowledged. Device receipt unconfirmed.'
