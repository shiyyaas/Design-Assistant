# Native clients

Two clients, one service.

| | Android | Desktop (Windows) |
| --- | --- | --- |
| Status | not started | not started |
| Language | Kotlin | to be decided |
| Camera | CameraX | OS camera API or webview |
| Pose | MediaPipe Tasks, GPU delegate | same models, different runtime |
| Render | OpenGL ES | depends on the shell |
| Service | remote over HTTPS | bundled, `127.0.0.1` |
| Mirror | required | required |

Both consume the same contract: [API-CONTRACT.md](../docs/API-CONTRACT.md).

## Shared mirror requirements

Android and Windows must both provide Wardrobe, Live Mirror and Runway. Both mirrors should track the wearer in real time, switch saved garments, preserve foreground hands and hair, recover after tracking loss and release the camera on exit. Keep live frames on the device. Once models and a garment are cached, test the mirror with the service disconnected.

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
