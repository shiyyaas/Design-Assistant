# Builds the Windows worker runtime the desktop app ships as a bundle resource.
# The result is a self-contained directory: python.exe, the backend package,
# its wheels and FFmpeg. No Python installation is needed on the target machine.
param(
    [string]$Python = "python",
    [string]$Out = "worker-dist",
    [string]$Backend = "../../backend",
    [string]$Clip = "public/fixtures/walk.mp4"
)

$ErrorActionPreference = "Stop"
$backendPath = (Resolve-Path (Join-Path (Get-Location) $Backend)).Path
$outPath = Join-Path (Get-Location) $Out
if (Test-Path $outPath) { Remove-Item -Recurse -Force $outPath }
New-Item -ItemType Directory -Path $outPath | Out-Null

$prefix = (& $Python -c "import sys; print(sys.prefix)").Trim()
Write-Host "Using Python at $prefix"

foreach ($item in @("python.exe", "pythonw.exe", "DLLs", "Lib")) {
    Copy-Item -Recurse -Force (Join-Path $prefix $item) $outPath
}
Get-ChildItem $prefix -Filter "*.dll" | Copy-Item -Destination $outPath
# Keep the interpreter, drop what a headless worker never imports.
foreach ($extra in @("Lib/test", "Lib/idlelib", "Lib/tkinter", "Lib/turtledemo", "Lib/ensurepip",
        "Lib/lib2to3", "Lib/venv", "Lib/pydoc_data", "DLLs/tcl86t.dll", "DLLs/tk86t.dll")) {
    Remove-Item -Recurse -Force (Join-Path $outPath $extra) -ErrorAction SilentlyContinue
}

& $Python -m pip install --quiet --disable-pip-version-check --no-warn-script-location `
    --target (Join-Path $outPath "Lib/site-packages") -r (Join-Path $backendPath "requirements.txt")
if ($LASTEXITCODE -ne 0) { throw "pip install failed" }

$site = Join-Path $outPath "Lib/site-packages"
# mediapipe and rembg declare training and plotting stacks the worker never
# imports: JAX, matplotlib, sympy, sounddevice and sentencepiece.
foreach ($extra in @("jax", "jaxlib", "matplotlib", "mpl_toolkits", "sympy", "sounddevice",
        "_sounddevice_data", "sentencepiece", "pip", "setuptools", "pkg_resources", "wheel")) {
    Remove-Item -Recurse -Force (Join-Path $site $extra) -ErrorAction SilentlyContinue
}
Get-ChildItem $site -Directory | ForEach-Object {
    $mb = [math]::Round((Get-ChildItem $_.FullName -Recurse -File | Measure-Object -Property Length -Sum).Sum / 1MB)
    if ($mb -ge 10) { Write-Host ("  {0,-28} {1,4} MB" -f $_.Name, $mb) }
}
Copy-Item -Recurse -Force (Join-Path $backendPath "app") $site
Copy-Item -Recurse -Force (Join-Path $backendPath "fixtures") $site

$ffmpegZip = Join-Path $env:TEMP "ffmpeg-essentials.zip"
Invoke-WebRequest -Uri "https://www.gyan.dev/ffmpeg/builds/ffmpeg-release-essentials.zip" -OutFile $ffmpegZip
$ffmpegDir = Join-Path $env:TEMP "ffmpeg-essentials"
Expand-Archive -Path $ffmpegZip -DestinationPath $ffmpegDir -Force
foreach ($tool in @("ffmpeg.exe", "ffprobe.exe")) {
    $found = Get-ChildItem $ffmpegDir -Recurse -Filter $tool | Select-Object -First 1
    if (!$found) { throw "$tool missing from the FFmpeg archive" }
    Copy-Item $found.FullName $outPath
}

$worker = Join-Path $outPath "python.exe"
$data = Join-Path $env:TEMP "fashyy-worker-pack"
& $worker -m app.worker --data-dir $data --print-models
if ($LASTEXITCODE -ne 0) { throw "The packaged worker did not start" }
& $worker -m app.worker --data-dir $data --install-models
if ($LASTEXITCODE -ne 0) { throw "Model installation failed" }
& $worker -m app.worker --data-dir $data --self-test --clip $Clip
if ($LASTEXITCODE -ne 0) { throw "The packaged worker failed its self test" }

Get-ChildItem $outPath -Directory | ForEach-Object {
    $mb = [math]::Round((Get-ChildItem $_.FullName -Recurse -File | Measure-Object -Property Length -Sum).Sum / 1MB)
    Write-Host ("  {0,-16} {1,6} MB" -f $_.Name, $mb)
}
$size = [math]::Round((Get-ChildItem $outPath -Recurse -File | Measure-Object -Property Length -Sum).Sum / 1MB)
Write-Host "Worker runtime ready at $outPath ($size MB before compression)"
