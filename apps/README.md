# Native clients

Two clients, one service.

| | Android | Desktop (Windows) |
| --- | --- | --- |
| Status | M0 spike in [`android-m0-spike/`](android-m0-spike/README.md); production app in Step 5 | WinUI 3 shell in [`desktop/`](desktop/README.md); wardrobe in Step 6, runway in Step 10 |
| Language | Kotlin | C#/.NET 8 (WinUI 3) |
| Camera | CameraX | Not in the first Windows release |
| Pose | MediaPipe Tasks, GPU delegate | Not in the first Windows release |
| Render | OpenGL ES 3 | WinUI 3 |
| Service | remote over HTTPS | remote over HTTPS |
| Mirror | gated by Step 7 | deferred |

Both consume the same contract: [API-CONTRACT.md](../docs/API-CONTRACT.md).

The Android mirror is gated by the Step 7 measurement on both Android phones. If
the Vivo Y50 passes and the Vivo Y30 falls short, the mirror is gated by device
capability; the Y30 keeps Wardrobe + Runway. If the Y50 fails, the mirror moves
to a later experiment. The Windows client is a wardrobe and runway companion;
it does not promise a live mirror. See [PLAN.md](../docs/blueprint/PLAN.md),
[PRODUCT.md](../docs/blueprint/PRODUCT.md), and
[ARCHITECTURE.md](../docs/blueprint/ARCHITECTURE.md).

## Target devices

| Role | Device | Spec | Use |
|---|---|---|---|
| **Primary Android** | **Vivo Y50** | Snapdragon 665, Adreno 610, 8 GB | Product target; Step 7 pass gate |
| **Floor Android** | **Vivo Y30** | Helio P35, PowerVR GE8320, 4–6 GB, Android 10 | Stress test; mirror may be disabled |
| Windows companion | i5-4310U, 12 GB, Windows 10 | 2-core Haswell, HD 4400 | Companion; measure first |

## Shared requirements

Android provides Wardrobe, Live Mirror and Runway. Windows provides Wardrobe and
Runway. Both clients use the same contract and keep live camera frames on the
device. Once models and a garment are cached, test the Android mirror with the
service disconnected.

The [mirror comparison](../docs/research/mirror/COMPETITORS.md) defines common
test scenarios. Use the same garment texture and normalised anchors on both
platforms. Report performance independently.

### Android candidate

Test CameraX, MediaPipe Tasks and OpenGL ES. Measure preview delay during sustained use, including thermal throttling and camera rotation.

### Windows scope

The first Windows release is a WinUI 3 wardrobe and runway companion. It talks
to the hosted API and does not bundle Python or the model files. A Windows live
mirror is a separate decision; if it is pursued, evaluate MediaCapture,
MediaFrameReader, native MediaPipe and Direct3D against a WebView2 fallback on
the target laptop.

## Where the code is

```
apps/
  android-m0-spike/   Kotlin measurement app (M0, not the production app)
  android/            Production Android app (Step 5)
  desktop/            Windows project (Step 2)
```

The Android spike is a real Gradle project. It exists to answer the Step 7 gate,
not to become the production app. Keep its measurement code and delete the rest
when the gate is decided.

### Release workflows

The target is one `release.yml` that builds both clients and publishes one
release. The current split workflows are transitional and are replaced in
Step 3. See [Deployment](../docs/DEPLOYMENT.md#releases) for the required
signing secrets and artifact names.

The Windows project is
`apps/desktop/Fashyy.Desktop/Fashyy.Desktop.csproj`. The transitional
`windows-release.yml` still publishes separately; Step 3 replaces it with the
combined release workflow.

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
