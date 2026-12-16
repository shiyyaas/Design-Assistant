# Native clients

Two clients, one service.

| | Android | Desktop (Windows) |
| --- | --- | --- |
| Status | v1 target | v1.1 |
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

## Where the code will go

```
apps/
  android/          Kotlin project
  desktop/          Windows project
```

Neither directory is created yet. An empty directory is not a starting point,
and a Gradle project written by hand, blind, with guessed plugin versions, does
not build.

### How the Android app should start

1. Android Studio, New Project, Empty Compose Activity, Kotlin. This generates
   a Gradle setup whose AGP, Kotlin and Compose versions actually match each
   other. Hand-written build files are the most common reason a fresh project
   will not compile.
2. Add `camera-camera2`, `camera-lifecycle`, `camera-view`, and
   `com.google.mediapipe:tasks-vision`.
3. Then the parts that are specific to this product, which are the parts worth
   writing carefully:
   - the capture-to-texture path, measuring any CPU copies
   - pose and segmentation wired to the live-stream API
   - the TPS warp as an OpenGL ES vertex buffer
   - the restore-skin occlusion pass from
     [MIRROR-ALGORITHM.md](../docs/research/mirror/MIRROR-ALGORITHM.md)
   - an API client for the wardrobe

Step 3 is where the work is. Steps 1 and 2 are generated, and generating them
by hand would produce something that looks finished and does not build.
