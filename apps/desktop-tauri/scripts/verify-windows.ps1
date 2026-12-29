$ErrorActionPreference = 'Stop'
$dir = 'src-tauri/target/x86_64-pc-windows-msvc/release'
$exe = (Resolve-Path "$dir/Fashyy.exe").Path
$setup = @(Get-ChildItem "$dir/bundle/nsis/*.exe")
if ($setup.Count -ne 1 -or $setup[0].Length -lt 1MB) { throw 'Missing NSIS installer' }
if ((Get-Item $exe).VersionInfo.ProductName -ne 'Fashyy') { throw 'Unexpected product name' }

$out = (New-Item -ItemType Directory -Path installer-dist).FullName
$installer = Join-Path $out 'Fashyy-Setup-x64.exe'
Copy-Item $setup[0].FullName $installer
$zip = Join-Path $out 'Fashyy-Windows-x64.zip'
$portable = Join-Path $env:RUNNER_TEMP 'portable'

function Test-Startup($path) {
    if ((Get-Item $path).VersionInfo.ProductName -ne 'Fashyy') { throw 'Wrong application metadata' }
    if ((Get-FileHash $path).Hash -ne $hash) { throw "Executable hash mismatch: $path" }
    $process = Start-Process -FilePath $path -PassThru
    try {
        for ($i = 0; $i -lt 30; $i++) {
            Start-Sleep -Seconds 1
            $process.Refresh()
            if ($process.HasExited) { throw "Startup exited with $($process.ExitCode)" }
            if ($process.MainWindowHandle -ne 0) { break }
        }
        if ($process.MainWindowHandle -eq 0) { throw 'No visible application window' }
        Write-Host "Window opened for $path"
    } finally {
        if (!$process.HasExited) {
            $process.CloseMainWindow() | Out-Null
            if (!$process.WaitForExit(8000)) { Stop-Process -Id $process.Id }
        }
    }
}

$legacy = Join-Path $env:LOCALAPPDATA 'Fashyy'
$preview = Join-Path $env:LOCALAPPDATA 'com.fashyy.desktop.preview'
$production = Join-Path $env:LOCALAPPDATA 'com.fashyy.windows'
$install = Join-Path $env:LOCALAPPDATA 'Programs\Fashyy Desktop'
foreach ($folder in @($legacy, $preview, $production)) {
    New-Item -ItemType Directory -Path $folder -Force | Out-Null
    Set-Content -LiteralPath (Join-Path $folder 'preserve.txt') -Value 'keep'
}
$process = Start-Process -FilePath $installer -ArgumentList '/S' -Wait -PassThru
if ($process.ExitCode -ne 0) { throw "Setup failed with $($process.ExitCode)" }
$installed = Join-Path $install 'Fashyy.exe'
$uninstaller = Join-Path $install 'uninstall.exe'
if (!(Test-Path $uninstaller)) { throw 'Missing uninstaller' }
try {
    # The Tauri bundler patches the executable with the NSIS bundle type.
    # Archive the actual installed payload to guarantee byte-for-byte parity.
    $hash = (Get-FileHash $installed).Hash
    $metadata = (Get-Item $installed).VersionInfo
    if ($metadata.FileVersion -ne (Get-Item $exe).VersionInfo.FileVersion) { throw 'Version mismatch' }
    Write-Host "Installed Fashyy version $($metadata.FileVersion) SHA256 $hash"
    Test-Startup $installed
    $worker = Join-Path $install 'worker\python.exe'
    if (!(Test-Path $worker)) { throw 'Bundled worker runtime missing' }
    & $worker -m app.worker --data-dir (Join-Path $env:RUNNER_TEMP 'worker-check') --print-models
    if ($LASTEXITCODE -ne 0) { throw 'Bundled worker did not start' }
    Compress-Archive -Path (Join-Path $install '*') -DestinationPath $zip
    Expand-Archive -LiteralPath $zip -DestinationPath $portable
    Test-Startup (Join-Path $portable 'Fashyy.exe')
    $shortcut = Join-Path ([Environment]::GetFolderPath('Programs')) 'Fashyy Desktop\Fashyy.lnk'
    if (!(Test-Path $shortcut)) { throw 'Start Menu shortcut missing' }
    $shell = New-Object -ComObject WScript.Shell
    if ($shell.CreateShortcut($shortcut).TargetPath -ne $installed) { throw 'Incorrect shortcut target' }
    Write-Host 'Installed Tauri executable matches portable build and Start Menu shortcut.'
} finally {
    $process = Start-Process -FilePath $uninstaller -ArgumentList '/S' -Wait -PassThru
    if ($process.ExitCode -ne 0 -or (Test-Path $installed) -or (Test-Path $shortcut)) { throw 'Uninstall failed' }
}
foreach ($folder in @($legacy, $preview, $production)) {
    if ((Get-Content (Join-Path $folder 'preserve.txt')) -ne 'keep') { throw 'Data changed' }
}
Write-Host 'Uninstall passed. All three data markers survived.'
