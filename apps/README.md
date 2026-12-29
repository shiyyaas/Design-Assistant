# Native clients

Two native clients with manual Local and Hosted modes.

| | Android | Desktop (Windows) |
| --- | --- | --- |
| Status | [`android/`](android/README.md) · Wardrobe, Look Builder, Runway, Mirror and 3D demo | [`desktop/`](desktop-tauri/README.md) · Wardrobe, saved-look repair, Runway, Mirror and 3D demo |
| Language | Kotlin | Rust, React and TypeScript (Tauri 2) |
| Camera | Front-camera preview | WebView2 webcam preview |
| Pose | Tracking pending | Tracking pending |
| Render | Compose Canvas | Three.js and WebView2 |
| Service | Manual Local or Hosted HTTPS | Manual Local or Hosted HTTPS |
| Mirror | gated by Step 7 | v1 target, gated by Step 7W |
| 3D | v1 target, validation pending | v1 target, validation pending |

Both consume the same contract: [API-CONTRACT.md](../docs/API-CONTRACT.md).

Android Mirror is gated by measured capability across an expanding device cohort, not by the model name. A device that falls short of the reduced profile keeps its other supported features. Vivo Y50/Y30 are available test examples only. Windows Mirror is now a v1 target, independently gated by Step 7W; no performance promise. See [PLAN.md](../docs/blueprint/PLAN.md),
[PRODUCT.md](../docs/blueprint/PRODUCT.md), and
[ARCHITECTURE.md](../docs/blueprint/ARCHITECTURE.md).

## Available test examples and expanding device coverage

| Role | Device | Spec | Use |
|---|---|---|---|
| Android sample | Vivo Y50 | Snapdragon 665, Adreno 610 | Available example; no exclusive gate |
| Android sample | Vivo Y30 | Helio P35, PowerVR GE8320 | Available example; measure independently |
| Additional Android devices | As available | Diverse OS/SoC/GPU/ABI/memory/page size | Expand cohort across entry, midrange, and high capability |
| Windows companion | i5-4310U, 12 GB, Windows 10 | 2-core Haswell, HD 4400 | Companion; measure first |

## Operating modes

Both clients support manual Local storage. Future Android processing uses Kotlin, Room and local ML. Future Windows processing uses a bundled Python/FastAPI runtime on secure loopback. Both retain Hosted connections, no accounts, explicit mode selection, model readiness and separate data. See [decision](../docs/blueprint/OPERATING-MODES.md).

## Shared requirements

Both clients target Wardrobe, Live Mirror, 3D and Runway; live Mirror and 3D remain subject to device gates. Both clients use the same contract and keep live camera frames on the
device. Once models and a garment are cached, test the Android mirror with the
service disconnected.

The [mirror comparison](../docs/research/mirror/COMPETITORS.md) defines common
test scenarios. Use the same garment texture and normalised anchors on both
platforms. Report performance independently.

### Android candidate

Test CameraX, MediaPipe Tasks and OpenGL ES. Measure preview delay during sustained use, including thermal throttling and camera rotation.

### Windows scope

The official Windows application uses a Rust bridge for Hosted HTTPS and Windows credentials. React renders the interface, WebView2 hosts the camera preview and Three.js renders example GLBs. Manual Local storage uses IndexedDB. The managed worker and device gates remain pending.

## Where the code is

```
apps/
  android-m0-spike/   Kotlin measurement app (M0, not the production app)
  android/            Production Android app (Step 5)
  desktop-tauri/      Official Windows application
  desktop/            Legacy WinUI rollback source
```

The Android spike is a real Gradle project. It exists to answer the Step 7 gate,
not to become the production app. Keep its measurement code and delete the rest
when the gate is decided.

### Release workflows

The release workflow is one `release.yml` that builds both clients and
publishes one release. See [Deployment](../docs/DEPLOYMENT.md#releases) for the
required signing secrets and artifact names.

The Windows job packages a per-user NSIS installer and a portable ZIP with the same embedded application. WebView2 is required. The review workflow builds a separate identity with sample data. All builds run on GitHub Actions.

### Android M0 spike

Open [`android-m0-spike/README.md`](android-m0-spike/README.md) for build,
install, trace and protocol details. In short:

```sh
cd apps/android-m0-spike
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

It uses CameraX, MediaPipe Tasks and OpenGL ES 3, measures overlay age per
presented frame, and writes a CSV trace. The first build downloads about 22 MB
of model files into a gitignored directory.
