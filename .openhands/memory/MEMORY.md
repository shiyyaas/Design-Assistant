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

## Shell gotcha in this harness

`cd X && cmd &` backgrounds the whole `cd X && cmd`, so the parent shell keeps
its old cwd. Use `cd X; cmd &` or absolute paths.

## Architecture

- `backend/app/` — FastAPI, API only (browser client removed). Was: `web/` held three pages, served by a
  StaticFiles mount registered **last** so it does not shadow API routes.
- Garment contract (`models.Garment`) is shared with the mirror and deliberately
  has no `original_path`; the original is at `/garments/{id}/original`.
- Runway clients in both apps upload to `/runway/analyze`, render abstention,
  summary, events, and Unseen, and delete runs. Both play the stored clip and
  seek to event timestamps: Android uses Media3 ExoPlayer with a bearer header;
  Windows downloads to a temp file and uses `MediaPlayerElement`.
- `v0.1.2` is the first successful tag-triggered release: one tag built the
  signed APK, Windows zip, and checksums. The four signing secrets are set.
  GitHub's secret editor can retain a trailing newline; `release.yml` strips
  whitespace from all four values before signing. Locally generated values are
  in gitignored `.signing/secrets.env`; alias `fashyy`.
- Android release builds reject plain HTTP outside localhost. For a USB phone,
  use `adb reverse tcp:8000 tcp:8000` and `http://127.0.0.1:8000`; otherwise
  use an HTTPS service URL.
- Thresholds that are provisional are named as such in code:
  `category.MIN_CONFIDENCE`, `runway.analyze.THRESHOLDS`.
- M0 Android spike: `apps/android-m0-spike/`. Build with
  `JAVA_HOME=/tmp/jdk ./gradlew :app:assembleDebug :app:lintDebug`; SDK at
  `/tmp/android-sdk`, adb at `/tmp/android-sdk/platform-tools/adb`. No device
  is attached and `/dev/kvm` is absent, so on-device M0 numbers are still
  missing. `scripts/analyze_trace.py` summarises the CSV trace.
