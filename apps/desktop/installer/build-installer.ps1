param(
    [Parameter(Mandatory)][string]$Version,
    [string]$PublishDir = "publish",
    [string]$OutputDir = "installer-dist",
    [switch]$VerifyInstall
)
$ErrorActionPreference = "Stop"

if ($Version -notmatch '^(\d+\.\d+\.\d+)([-.][0-9A-Za-z.-]+)?$') {
    throw "Invalid installer version: $Version"
}
$numericVersion = $Matches[1]
$payload = (Resolve-Path -LiteralPath $PublishDir).Path
foreach ($name in @("Fashyy.Desktop.exe", "resources.pri")) {
    if (-not (Test-Path -LiteralPath (Join-Path $payload $name) -PathType Leaf)) {
        throw "Missing $name at the root of $payload; publish the self-contained WinUI app first."
    }
}
$out = (New-Item -ItemType Directory -Force -Path $OutputDir).FullName
if ($out.StartsWith($payload + [IO.Path]::DirectorySeparatorChar, [StringComparison]::OrdinalIgnoreCase) -or $out -eq $payload) {
    throw "Installer output must be outside the publish directory."
}
$setup = Join-Path $out "Fashyy-Setup-x64.exe"
if (Test-Path -LiteralPath $setup) { Remove-Item -LiteralPath $setup -Force }

$compiler = Get-Command ISCC.exe -ErrorAction SilentlyContinue
$iscc = if ($compiler) { $compiler.Source } else {
    Join-Path ${env:ProgramFiles(x86)} "Inno Setup 6\ISCC.exe"
}
if (-not (Test-Path -LiteralPath $iscc -PathType Leaf)) {
    throw "Inno Setup 6 (ISCC.exe) not found. Install the official compiler or use the GitHub Windows runner."
}

$env:FASHYY_INSTALLER_VERSION = $Version
$env:FASHYY_INSTALLER_NUMERIC_VERSION = $numericVersion
$env:FASHYY_INSTALLER_PAYLOAD = $payload
$env:FASHYY_INSTALLER_OUTPUT = $out
try {
    & $iscc (Join-Path $PSScriptRoot "Fashyy.iss")
    if ($LASTEXITCODE -ne 0) { throw "Inno Setup compilation failed ($LASTEXITCODE)." }
} finally {
    foreach ($name in @("FASHYY_INSTALLER_VERSION", "FASHYY_INSTALLER_NUMERIC_VERSION", "FASHYY_INSTALLER_PAYLOAD", "FASHYY_INSTALLER_OUTPUT")) {
        Remove-Item "Env:$name" -ErrorAction SilentlyContinue
    }
}
if (-not (Test-Path -LiteralPath $setup -PathType Leaf) -or (Get-Item -LiteralPath $setup).Length -eq 0) {
    throw "Installer missing or empty."
}
Write-Host "Built $setup"
Write-Host "Authenticode status: $((Get-AuthenticodeSignature -FilePath $setup).Status)"
if (-not $VerifyInstall) { return }

# The verification switch is intended for disposable CI runners only: it registers
# and removes a test installation under the same application ID.
$testRoot = Join-Path ([IO.Path]::GetTempPath()) ("Fashyy installer test " + [Guid]::NewGuid().ToString("N"))
$installDir = Join-Path $testRoot "app"
New-Item -ItemType Directory -Path $testRoot | Out-Null
try {
    $log = Join-Path $testRoot "install.log"
    $process = Start-Process -FilePath $setup -ArgumentList "/VERYSILENT /SUPPRESSMSGBOXES /NORESTART /SP- /DIR=""$installDir"" /LOG=""$log""" -Wait -PassThru
    if ($process.ExitCode -ne 0) {
        Get-Content $log -Tail 80 -ErrorAction SilentlyContinue
        throw "Installer exited with $($process.ExitCode)."
    }
    $exe = Join-Path $installDir "Fashyy.Desktop.exe"
    foreach ($file in (Get-ChildItem -LiteralPath $payload -Recurse -File -Force)) {
        $relative = [IO.Path]::GetRelativePath($payload, $file.FullName)
        $installed = Join-Path $installDir $relative
        if (-not (Test-Path -LiteralPath $installed -PathType Leaf)) {
            throw "Installed payload missing: $relative"
        }
        if ((Get-FileHash -LiteralPath $file.FullName).Hash -ne (Get-FileHash -LiteralPath $installed).Hash) {
            throw "Installed payload differs: $relative"
        }
    }
    $stdout = Join-Path $testRoot "smoke.out"
    $stderr = Join-Path $testRoot "smoke.err"
    $smoke = Start-Process -FilePath $exe -ArgumentList "--smoke-test" -WorkingDirectory $installDir -Wait -PassThru -RedirectStandardOutput $stdout -RedirectStandardError $stderr
    Get-Content $stdout -ErrorAction SilentlyContinue
    Get-Content $stderr -ErrorAction SilentlyContinue
    if ($smoke.ExitCode -ne 0 -or (Get-Content $stdout -Raw -ErrorAction SilentlyContinue) -notmatch "API base URL:") {
        throw "Installed executable did not reach the smoke harness."
    }
    Write-Host "Installed app payload and smoke check passed."
} finally {
    $uninstaller = Get-ChildItem -LiteralPath $installDir -Filter "unins*.exe" -File -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($uninstaller) {
        $result = Start-Process -FilePath $uninstaller.FullName -ArgumentList "/VERYSILENT /SUPPRESSMSGBOXES /NORESTART" -Wait -PassThru
        if ($result.ExitCode -ne 0) { throw "Uninstaller exited with $($result.ExitCode)." }
        if (Test-Path -LiteralPath (Join-Path $installDir "Fashyy.Desktop.exe")) { throw "Uninstall did not remove the app executable." }
        Write-Host "Uninstall passed."
    } else {
        throw "No uninstaller was produced."
    }
}
