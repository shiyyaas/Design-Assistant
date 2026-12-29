# Design-Assistant — project memory

## Environment quirks (expensive to rediscover)

- **mediapipe 1.4 dropped `mp.solutions`.** Only
  `mediapipe.tasks.python.vision.PoseLandmarker` exists and it needs a `.task`
  bundle. A tracker must be created per clip (non-increasing timestamps throw).
- **MediaPipe loads libEGL even for CPU pose.** No root in this container:
  `apt-get download libegl1 libglvnd0 libglx0 libgl1 libgles2`, `dpkg-deb -x`
  into `~/.local/egl`, `export LD_LIBRARY_PATH=$HOME/.local/egl`. On GitHub
  `ubuntu-latest`, `apt-get install libegl1` works.
- Model URLs that work: MobileNetV2 ONNX from onnx/models, labels from
  `raw.githubusercontent.com/pytorch/hub/master/imagenet_classes.txt` (the
  onnx/models label file 404s), pose lite from `storage.googleapis.com`.
  Caches: `~/.cache/wardrobe` (`WARDROBE_MODEL_CACHE`), `U2NET_HOME`.
- **.NET 8 at `~/.dotnet`** (no PATH); run with
  `DOTNET_SYSTEM_GLOBALIZATION_INVARIANT=1` (no ICU). **WinUI cannot build on
  Linux** (net472 XAML compiler, `Exec format error`) — publish on
  `windows-latest`. Unpackaged WinUI 3 needs `resources.pri` beside the exe, so
  keep `EnableMsixTooling=true` and `ProjectPriFileName=resources.pri`.
- **Tauri demo mode is production** (since v0.1.6): demo data lives in its own
  IndexedDB `fashyy-demo`; Local/Hosted use `fashyy-<profile>`; `reviewBuild`
  only changes a label and the `preview` profile in `frames.ts`. Android demo
  (v0.1.7) seeds in `Demo.kt`, prefs `studio_demo`, `filesDir/demo`; Media3
  needs `DefaultDataSource.Factory` for `file:` URIs.
- **Playwright needs an override config** (`channel: 'chrome'` is absent; use
  `channel: undefined`, absolute `testDir`, `webServer: undefined`, start
  `npx vite preview --bypass-lock`). `vite preview` keeps a lock file that a
  killed server can leave stale.

## Shell gotcha in this harness

`cd X && cmd &` backgrounds the whole thing, so the parent shell keeps its old
cwd. Use `cd X; cmd &` or absolute paths.

## Architecture

- `backend/app/` — FastAPI, API only. `main.py` imports the routers, which
  import `extraction` → `rembg`, so the whole ML stack loads at startup.
- Garment contract (`models.Garment`) has no `original_path`; the original is
  `/garments/{id}/original`. Provisional thresholds are named as such
  (`category.MIN_CONFIDENCE`, `runway.analyze.THRESHOLDS`).
- M0 Android spike: `apps/android-m0-spike/`, build with
  `JAVA_HOME=/tmp/jdk ./gradlew :app:assembleDebug :app:lintDebug`; SDK at
  `/tmp/android-sdk`. No device and no `/dev/kvm`, so on-device numbers are
  missing. `scripts/analyze_trace.py` summarises the CSV trace.

## Local worker (desktop-tauri + backend)

- `backend/app/worker.py` binds `127.0.0.1`, prints one handshake line
  `{"event":"ready","host","port","token"}`; flags `--data-dir`, `--port`,
  `--token`, `--parent-pid`, `--print-models`, `--install-models`,
  `--self-test [--clip]`.
- `src-tauri/src/worker.rs` spawns it and kills it on drop; the frontend
  reaches it through `VITE_LOCAL_WORKER_URL/TOKEN` or the Rust command. The
  worker's CORS list must carry the page origin (`tauri://localhost`,
  `https://tauri.localhost`, Vite dev origins).
- `scripts/pack-worker.ps1` copies the setup-python prefix, `pip install
  --target Lib/site-packages`, adds `backend/app` + fixtures, drops FFmpeg
  beside `python.exe`. **Keep matplotlib** (mediapipe imports it for pose);
  `jax`, `sympy`, `tkinter` and the test suite are already dropped.
- `worker.conf.json` merges `bundle.resources` only in the release build, so
  `verify-windows.ps1` zips the whole install directory.
- Windows CI quoting: `npm.cmd ... --grep-invert 'a|b'` breaks; use a plain
  word or select the spec file.
- Verified in `release.yml` run 52522530673 (`0.0.0-dev.25`): runtime 1022 MB
  unpacked, installer 249 MB, portable zip 379 MB, models 355 MB fetched on
  first Local setup. `tauri-windows.yml` jobs: `local` (ubuntu, `--grep @local`)
  and `pack` (windows, runtime + self test).

## Size and runtime facts (measured 2026-12-29)

- **The dependency set is not padded**: 46/60 distributions are imported and
  they are 95% of the installed bytes. Only `sounddevice`/`sentencepiece` are
  removable; `matplotlib` is required by MediaPipe's Python layer and
  `pymatting` (pulling `numba`/`llvmlite`, 142 MB) by `import rembg`, even
  though the app never alpha-mattes. Shrink by replacing components, not
  trimming.
- **Rembg chain ≈ 318 MB on Windows, 526 MB on Linux.** Headless OpenCV saves
  140 MB on Linux with the pipeline unchanged.
- **`u2netp` beats `u2net` on both axes**: 4.4 MB vs 167.8 MB, 2.3× faster,
  IoU 0.99. INT8 dynamic is a loss (42 MB but 3.1× slower on CPU).
- **Runway memory is the frame list** in `analyze._series_for`: 704 MiB peak
  vs 308 MiB streamed on an 18 s clip; 120 s is 2.8 GB of buffers.
  `landmarks.extract` already accepts a generator.
- **FFmpeg binaries are GPLv3** (gyan.dev builds are all static GPLv3); the
  LGPL shared set the worker needs is 151.3 MB vs 210.8 MB static.
- Harness: `.github/workflows/size-research.yml` + `experiments/size/*.py`.
  Study: `docs/research/shared/APPLICATION-SIZE-OPTIMIZATION.md`.

## GitHub Actions gotchas

- `ubuntu-latest` has neither FFmpeg nor `libEGL.so.1`: install
  `ffmpeg libegl1 libgl1 libgles2 libglx-mesa0` before importing mediapipe.
- Bash steps run `bash -e` without `pipefail`, so `cmd | tee out.md` reports
  tee's status. Add `set -o pipefail` when the step must fail.
