# Native clients

Two clients, one service.

| | Android | Desktop (Windows) |
| --- | --- | --- |
| Status | M0 spike in [`android-m0-spike/`](android-m0-spike/README.md) | v1.1 |
| Language | Kotlin | C++/WinRT (WinUI 3) |
| Camera | CameraX | MediaCapture + MediaFrameReader |
| Pose | MediaPipe Tasks, GPU delegate | MediaPipe native |
| Render | OpenGL ES 3 | Direct3D 11 |
| Service | remote over HTTPS | remote over HTTPS |
| Mirror | gated by M0 | gated by M0 |

Both consume the same contract: [API-CONTRACT.md](../docs/API-CONTRACT.md).

The mirror is gated by Milestone 0 on both Android phones. If the Vivo Y50 passes and the Vivo Y30 falls short, the mirror is gated by device capability; the Y30 keeps Wardrobe + Runway. If the Y50 fails, the mirror moves to v1.1. See [PRODUCT.md](../docs/blueprint/PRODUCT.md) and [ARCHITECTURE.md](../docs/blueprint/ARCHITECTURE.md).

## Target devices

| Role | Device | Spec | Use |
|---|---|---|---|
| **Primary Android** | **Vivo Y50** | Snapdragon 665, Adreno 610, 8 GB | Product target; M0 pass gate |
| **Floor Android** | **Vivo Y30** | Helio P35, PowerVR GE8320, 4–6 GB, Android 10 | Stress test; mirror may be disabled |
| Windows v1.1 | i5-4310U, 12 GB, Windows 10 | 2-core Haswell, HD 4400 | Companion; measure first |

## Shared mirror requirements

Android provides Wardrobe, Live Mirror and Runway in v1. Windows follows in v1.1. Both mirrors, when enabled, should track the wearer in real time, switch saved garments, preserve foreground hands and hair, recover after tracking loss and release the camera on exit. Keep live frames on the device. Once models and a garment are cached, test the mirror with the service disconnected.

The [mirror comparison](../docs/research/mirror/COMPETITORS.md) defines common test scenarios. Use the same garment texture and normalised anchors on both platforms. Report performance independently.

### Android candidate

Test CameraX, MediaPipe Tasks and OpenGL ES. Measure preview delay during sustained use, including thermal throttling and camera rotation.

### Windows candidates

Compare a native MediaCapture and MediaFrameReader pipeline with a Direct3D renderer against an embedded web renderer if considered. Choose the shell after testing end-to-end delay, camera switching and GPU transfers on an integrated-GPU laptop. A desktop camera may be built in or connected by USB. Support resizing and keyboard garment selection.

## Where the code is

```
apps/
  android-m0-spike/   Kotlin measurement app (M0, not the v1 app)
  desktop/            Windows project (not created yet)
```

The Android spike is a real Gradle project. It exists to answer the M0 gate, not
to become the v1 app. Keep its measurement code and delete the rest when the
gate is decided.

### Release workflows

Tagging `v*` publishes the Android APK and, once the v1.1 project exists, the
Windows zip. See [Deployment](../docs/DEPLOYMENT.md#releases) for the required
signing secrets and artifact names.

The Windows workflow expects
`apps/desktop/Fashyy.Desktop/Fashyy.Desktop.csproj`; it fails fast until that
project is created.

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
