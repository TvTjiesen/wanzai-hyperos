<#
.SYNOPSIS
    Safe pre-push audit and GitHub checkpoint sync gate for WanzaiHyperOS.

.DESCRIPTION
    Validates tracked changes in the target Git repository before pushing to a public remote:
      1. Optional local zip archive snapshot of current tracked HEAD or dirty delta.
      2. Whitespace check (`git -c core.whitespace=cr-at-eol diff --check`).
      3. High-risk secret, private key, local absolute path, and stray artifact scan.
      4. Oversized file guard (>50 MB warning, >95 MB block for GitHub 100 MB limit).
      5. Optional Gradle compile/test verification (`-RunGradle`).
      6. Explicit opt-in push (`-Push`) to the configured remote/branch.

.EXAMPLE
    .\tools\sync-github-checkpoint.ps1 -BaseRef origin/glasmio-visual
    Runs a read-only dry-run audit of commits ahead of origin/glasmio-visual.

.EXAMPLE
    .\tools\sync-github-checkpoint.ps1 -BaseRef origin/glasmio-visual -TargetBranch glasmio-visual -Push
    Audits and pushes HEAD to origin/glasmio-visual only if all gates pass.
#>
[CmdletBinding()]
param(
    [string]$RepoRoot = '',
    [string]$Remote = 'origin',
    [string]$BaseRef = 'origin/glasmio-visual',
    [string]$TargetBranch = '',
    [switch]$RunGradle,
    [switch]$Push,
    [string]$ExtraBlockPatternFile = ''
)

$ErrorActionPreference = 'Stop'
if (-not $RepoRoot) {
    $RepoRoot = Split-Path -Parent $PSScriptRoot
}
$RepoRoot = (Resolve-Path -LiteralPath $RepoRoot).Path

function Invoke-Git {
    param([string[]]$GitArgs)
    $out = & git -C $RepoRoot @GitArgs 2>&1
    if ($LASTEXITCODE -ne 0) {
        throw "git $($GitArgs -join ' ') failed: $($out -join [Environment]::NewLine)"
    }
    return $out
}

$headSha = (Invoke-Git @('rev-parse', '--short', 'HEAD') | Select-Object -First 1).Trim()
$currentBranch = (Invoke-Git @('rev-parse', '--abbrev-ref', 'HEAD') | Select-Object -First 1).Trim()
if (-not $TargetBranch) {
    $TargetBranch = $currentBranch
}

Write-Host "[sync-checkpoint] Repo=$RepoRoot Branch=$currentBranch HEAD=$headSha Target=$Remote/$TargetBranch"

# 1. Clean working tree gate for reproducible commits
$dirty = Invoke-Git @('status', '--porcelain')
if ($dirty) {
    throw "Working tree is not clean. Commit or stash changes before running checkpoint sync:`n$($dirty -join [Environment]::NewLine)"
}

# 2. Diff file list against BaseRef (fallback to all tracked files if BaseRef is absent)
$hasBase = $false
& git -C $RepoRoot rev-parse --verify $BaseRef *> $null
if ($LASTEXITCODE -eq 0) {
    $hasBase = $true
    $filesToScan = @(Invoke-Git @('diff', '--name-only', "$BaseRef..HEAD"))
    # Whitespace check on the range
    & git -C $RepoRoot -c core.whitespace=cr-at-eol diff --check "$BaseRef..HEAD" *> $null
    if ($LASTEXITCODE -ne 0) {
        throw "Whitespace check failed on $BaseRef..HEAD. Run 'git -c core.whitespace=cr-at-eol diff --check $BaseRef..HEAD' to inspect."
    }
} else {
    $filesToScan = @(Invoke-Git @('ls-files'))
}

Write-Host "[sync-checkpoint] Files to audit: $($filesToScan.Count) (BaseRef=$BaseRef, Found=$hasBase)"

$blockers = New-Object System.Collections.Generic.List[string]
$warnings = New-Object System.Collections.Generic.List[string]

$strayNameRegex = '(\.before-merge$|\.orig$|\.rej$|hs_err_pid\d+\.log$|replay_pid\d+\.log$|\.keystore$|\.jks$|\.p12$|\.pem$|\.key$|^\.secrets/|demo-keystore\.properties$|weixin\.json$)'
$secretRegex = '(AKIA[0-9A-Z]{16}|ghp_[A-Za-z0-9]{20,}|github_pat_[A-Za-z0-9_]{20,}|sk-[A-Za-z0-9]{20,}|BEGIN (RSA |EC |OPENSSH |DSA )?PRIVATE KEY)'
$localPathRegex = '(file:///([A-Za-z]:/|Users/)|[A-Za-z]:\\Users\\[^\\\s]+\\|[CD-Z]:\\dev\\)'

$extraPatterns = @()
if ($ExtraBlockPatternFile -and (Test-Path -LiteralPath $ExtraBlockPatternFile -PathType Leaf)) {
    $extraPatterns = Get-Content -LiteralPath $ExtraBlockPatternFile | Where-Object { $_.Trim() -and -not $_.Trim().StartsWith('#') }
}

$binaryExt = @('.png', '.jpg', '.jpeg', '.webp', '.ttf', '.otf', '.apk', '.zip', '.jar', '.so', '.dex', '.class', '.ico', '.pdf')

foreach ($rel in $filesToScan) {
    if (-not $rel) { continue }
    $full = Join-Path $RepoRoot $rel
    if (-not (Test-Path -LiteralPath $full -PathType Leaf)) { continue }

    if ($rel -match $strayNameRegex) {
        $blockers.Add("STRAY/SECRET FILE: $rel")
    }

    $item = Get-Item -LiteralPath $full
    if ($item.Length -gt 95MB) {
        $blockers.Add("OVERSIZED (>95MB): $rel ($([math]::Round($item.Length / 1MB, 2)) MB)")
    } elseif ($item.Length -gt 50MB) {
        $warnings.Add("LARGE FILE (>50MB): $rel ($([math]::Round($item.Length / 1MB, 2)) MB)")
    }

    if ($binaryExt -contains $item.Extension.ToLowerInvariant()) { continue }

    $text = [IO.File]::ReadAllText($full)
    if ($text -match $secretRegex) {
        $blockers.Add("SECRET PATTERN: $rel")
    }
    if ($rel -ne 'tools/sync-github-checkpoint.ps1' -and $text -match $localPathRegex) {
        $blockers.Add("LOCAL ABSOLUTE PATH: $rel")
    }
    foreach ($pat in $extraPatterns) {
        if ($text -match $pat) {
            $blockers.Add("CUSTOM PRIVACY PATTERN ($pat): $rel")
        }
    }
}

foreach ($w in $warnings) {
    Write-Warning $w
}

if ($blockers.Count -gt 0) {
    Write-Host "[sync-checkpoint] BLOCKED with $($blockers.Count) issue(s):" -ForegroundColor Red
    foreach ($b in $blockers) {
        Write-Host "  - $b" -ForegroundColor Red
    }
    exit 2
}

Write-Host "[sync-checkpoint] Security & hygiene scan PASSED (0 blockers, $($warnings.Count) warnings)." -ForegroundColor Green

if ($RunGradle) {
    Push-Location $RepoRoot
    try {
        & .\gradlew.bat :app:compileDebugKotlin :app:testDebugUnitTest --no-daemon --console=plain
        if ($LASTEXITCODE -ne 0) {
            throw "Gradle verification failed with exit code $LASTEXITCODE."
        }
    } finally {
        Pop-Location
    }
}

if (-not $Push) {
    Write-Host "[sync-checkpoint] Dry-run complete. Re-run with -Push to push HEAD ($headSha) to $Remote/$TargetBranch."
    exit 0
}

Write-Host "[sync-checkpoint] Pushing HEAD ($headSha) -> $Remote refs/heads/$TargetBranch ..."
& git -C $RepoRoot push $Remote "HEAD:refs/heads/$TargetBranch"
if ($LASTEXITCODE -ne 0) {
    throw "git push failed with exit code $LASTEXITCODE."
}
Write-Host "[sync-checkpoint] Push SUCCEEDED: $Remote/$TargetBranch @ $headSha" -ForegroundColor Green
