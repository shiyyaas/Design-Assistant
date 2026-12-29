# Design-Assistant — project memory

## Environment quirks (expensive to rediscover)

- **mediapipe 1.4 removed the legacy `mp.solutions` API.** Only
  `mediapipe.tasks.python.vision.PoseLandmarker` exists, and it needs a `.task`
  bundle. Any tutorial using `mp.solutions.pose` will fail here.
- **MediaPipe loads libEGL even for CPU inference.** This container has no root,
  so `apt install libegl1` is impossible. Workaround: `apt-get download libegl1
  libglvnd0 libglx0 libgl1 libgles2`, `dpkg-deb -x` into `~/.local/egl`, then
  `export LD_LIBRARY_PATH=$HOME/.local/egl`. Without it, importing fails with
  `OSError: libEGL.so.1`.
- **Pose tracker must be created per clip.** MediaPipe rejects non-increasing
  timestamps, so reusing one landmarker across two videos throws
  `Input timestamp must be monotonically increasing`.
- Model URLs that work: MobileNetV2 ONNX from the onnx/models repo, labels from
  `raw.githubusercontent.com/pytorch/hub/master/imagenet_classes.txt` (the
  onnx/models label file is 404), pose landmarker lite from
  `storage.googleapis.com/mediapipe-models/...`.
- Model cache: `~/.cache/wardrobe` (`WARDROBE_MODEL_CACHE`), rembg at
  `~/.rembg/models` (`U2NET_HOME`).
- **.NET 8 SDK is installed at `~/.dotnet`** (dotnet-install, no PATH). Run it
  with `DOTNET_SYSTEM_GLOBALIZATION_INVARIANT=1`; the container has no ICU.
- **WinUI cannot build on Linux.** The Windows App SDK XAML compiler is a
  net472 `.exe`; `dotnet build apps/desktop/Fashyy.Desktop` fails with
  `Exec format error`. The shared `Fashyy.Desktop.Core`, tests, and console
  smoke harness build/run on Linux; the WinUI publish and zip must run on
  `windows-latest` via `.github/workflows/windows-ci.yml`.
- **Unpackaged WinUI 3 needs `resources.pri` beside the exe.** Without it the
  app exits before `OnLaunched` and no window appears. Never set
  `EnablePriGenTooling`/`EnableCoreMrtTooling` to false; keep
  `EnableMsixTooling=true` and `ProjectPriFileName=resources.pri` so
  `dotnet publish` names and copies it (WindowsAppSDK#6720). CI asserts it.
- **Tauri demo mode is production now (since v0.1.6 + demo branch).** The
  `VITE_REVIEW` gate is gone; demo data lives in its own IndexedDB database
  `fashyy-demo` while Local/Hosted use `fashyy-<profile>`. `reviewBuild` only
  controls the "· Review" label and the `preview` profile in `frames.ts`.
- **Android demo mode shipped in v0.1.7.** `apps/android/.../Demo.kt` holds the
  seeds; `Dataset(..., demo = true)` keys prefs `studio_demo` and `filesDir/demo`,
  so demo, `local` and `sha256(url)` storage cannot collide. Sample webp/mp4 live
  in `app/src/main/assets/demo/` (copied from `apps/desktop-tauri/public`).
  `SettingsStore.previousMode` restores the mode on exit. Media3 review needs
  `DefaultDataSource.Factory` for `file:` URIs, not `DefaultHttpDataSource`.
- **Playwright locally needs an override config.** `playwright.config.ts`
  pins `channel: 'chrome'`, which is absent here (`/usr/bin/chromium` exists).
  Use a temp config copying the base with `channel: undefined`,
  `testDir` absolute and `webServer: undefined`, start
  `npx vite preview --bypass-lock` yourself, then run
  `npx playwright test --config /tmp/pw.local.config.ts`.
- **`vite preview` has a command lock in `node_modules/.vite/lock`.** A killed
  server can leave a zombie PID that still trips "Found another Vite preview
  process"; pass `--bypass-lock` or the check keeps failing.

## Shell gotcha in this harness

`cd X && cmd &` backgrounds the whole `cd X && cmd`, so the parent shell keeps
its old cwd. Use `cd X; cmd &` or absolute paths.

## Architecture

- `backend/app/` — FastAPI, API only (browser client removed). Was: `web/` held three pages, served by a
  StaticFiles mount registered **last** so it does not shadow API routes.
- Garment contract (`models.Garment`) is shared with the mirror and deliberately
  has no `original_path`; the original is at `/garments/{id}/original`.
- Thresholds that are provisional are named as such in code:
  `category.MIN_CONFIDENCE`, `runway.analyze.THRESHOLDS`.
- M0 Android spike: `apps/android-m0-spike/`. Build with
  `JAVA_HOME=/tmp/jdk ./gradlew :app:assembleDebug :app:lintDebug`; SDK at
  `/tmp/android-sdk`, adb at `/tmp/android-sdk/platform-tools/adb`. No device
  is attached and `/dev/kvm` is absent, so on-device M0 numbers are still
  missing. `scripts/analyze_trace.py` summarises the CSV trace.

## Local processing worker (desktop-tauri + backend)

- `backend/app/worker.py` runs one loopback server per app launch: binds
  `127.0.0.1`, prints exactly one handshake line
  `{"event":"ready","host","port","token"}` on stdout, then serves. Flags:
  `--data-dir`, `--port`, `--token`, `--parent-pid` (exits with the parent),
  `--print-models`, `--install-models`, `--self-test [--clip VIDEO]`.
- `src-tauri/src/worker.rs` spawns it (`local_worker` command returns
  `{url, token}` or `null`), kills it on drop, and reuses the child while it
  lives. Bundled runtime is expected at `<resource_dir>/worker/python.exe`
  with `-m app.worker`; dev spawn uses `FASHYY_WORKER_PYTHON` or `python` with
  cwd `backend/`.
- The frontend reaches the worker through `VITE_LOCAL_WORKER_URL` /
  `VITE_LOCAL_WORKER_TOKEN` (browser builds, CI) or the Rust command (Tauri).
  **The worker's CORS list must include the page origin** — it carries
  `tauri://localhost`, `https://tauri.localhost` and the Vite dev origins.
- `scripts/pack-worker.ps1` builds `worker-dist` by copying the setup-python
  prefix (exe + DLLs + Lib), `pip install --target Lib/site-packages`, adding
  `backend/app` and `backend/fixtures` to site-packages, and dropping an
  FFmpeg build beside `python.exe` (the worker prepends its own directory to
  PATH). Result is ~1.0 GB, ~370 MB zipped.
- Pruning the pack: remove `Lib/test`, `Lib/idlelib`, `Lib/tkinter`,
  `jax`, `jaxlib`, `sympy`, `pip`, `setuptools`. **Keep matplotlib** —
  mediapipe imports it while running pose tasks (removing it broke clip
  analysis with `No module named 'matplotlib'`). Heaviest remaining:
  cv2 162 MB, scipy 109 MB, llvmlite 116 MB (pymatting), mediapipe 90 MB.
- `worker.conf.json` (`bundle.resources {"../worker-dist": "worker"}`) is
  merged with `--config` only by the release build; a build without it is a
  manual-only Local mode. Because resources now live beside the exe,
  `verify-windows.ps1` zips the whole install directory, not just `Fashyy.exe`.
- Windows CI quoting: `npm.cmd ... --grep-invert 'a|b'` breaks (cmd.exe re-splits
  the pipe) and `--grep-invert @production` loses the argument; use a plain
  word (`--grep-invert production`) or select the spec file instead.
- Verified end to end in non-publishing `release.yml` run 52522530673
  (`0.0.0-dev.25`): NSIS + portable both open with `worker/python.exe` bundled;
  Windows artifact 624 MB (1022 MB runtime uncompressed → 370 MB zip).
- CI: `tauri-windows.yml` jobs `local` (ubuntu, real worker + `npm test
  --grep @local`) and `pack` (windows, runtime + self test). `browser` runs
  `--grep-invert '@production|@local'`.
