[CmdletBinding(SupportsShouldProcess)]
param(
    [string]$StateDir = $env:OPENCLAW_STATE_DIR,
    [string]$CliPath = $env:OPENCLAW_CLI_PATH,
    [string]$NodePath = $env:OPENCLAW_NODE_PATH
)
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$apk = Join-Path $root 'app\build\outputs\apk\demo\app-demo.apk'
$localSettings = Join-Path $env:LOCALAPPDATA 'WanzaiRelease\weixin.json'
if (!$StateDir -and !$CliPath -and (Test-Path -LiteralPath $localSettings)) {
    $settings = [IO.File]::ReadAllText($localSettings) | ConvertFrom-Json
    $StateDir = $settings.stateDir
    $CliPath = $settings.cliPath
    if (!$NodePath -and $settings.PSObject.Properties.Name -contains 'nodePath') {
        $NodePath = $settings.nodePath
    }
}
if (!$StateDir -or !$CliPath) { throw 'Specify the isolated WeChat state directory and OpenClaw CLI.' }
$before = @{}
foreach ($key in 'OPENCLAW_STATE_DIR','OPENCLAW_CONFIG_PATH','OPENCLAW_WORKSPACE','NODE_PATH') {
    $before[$key] = [Environment]::GetEnvironmentVariable($key,'Process')
}
Push-Location $root
try {
    if (!$WhatIfPreference) {
        & .\gradlew.bat :app:testDebugUnitTest :app:assembleDemo --no-daemon --console=plain
        if ($LASTEXITCODE -ne 0) { throw 'Tests or Demo build failed. No file sent.' }
    }
    & (Join-Path $PSScriptRoot 'send-demo-to-wechat.ps1') -StateDir $StateDir -CliPath $CliPath -NodePath $NodePath -ApkPath $apk -WhatIf:$WhatIfPreference
} finally {
    foreach ($key in $before.Keys) { [Environment]::SetEnvironmentVariable($key, $before[$key], 'Process') }
    Pop-Location
}
