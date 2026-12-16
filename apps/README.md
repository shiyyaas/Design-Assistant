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
| Mirror | the real thing | secondary, see below |

Both consume the same contract: [API-CONTRACT.md](../docs/API-CONTRACT.md).

## What is actually native

The word is doing different amounts of work on each platform, and pretending
otherwise will cost weeks.

**Android is native in the sense that matters.** `CameraX` gives frames
straight from the sensor, MediaPipe runs on the GPU through its Android
delegate, and the warp is an OpenGL ES draw call. This is the only way to get
the frame rates the [mirror research](../docs/research/mirror/NATIVE-MIRROR.md)
measured on real hardware.

**Desktop is a shell unless someone writes a Direct3D renderer.** Tauri gives
you WebView2, Electron gives you Chromium. Both run the mirror through the same
JavaScript and WebGL pipeline as the browser client that was just deleted, with
the same latency. A genuinely native Windows mirror means C++ and Direct3D, or
C# and WinUI with a native capture pipeline. That is a different project.

## The recommendation for desktop

**Consider leaving the mirror off the desktop app entirely.**

The wardrobe is a catalogue, which wants a big screen and a file picker. The
runway analyzer produces a report, which you read on a laptop. Neither is
phone-shaped. The mirror is: you prop a phone up, step back, and look at
yourself. That is a phone in a room, not a laptop on a desk.

So the desktop client should be wardrobe and runway, and the Android client
should be all three. That keeps the desktop app honest — it does everything a
desktop is good at, and claims nothing it cannot deliver — and it removes the
awkward question of which shell to use for a feature that will not perform
properly in either.

If the mirror has to be on desktop, say so before the shell is chosen, because
it changes the answer.

## Where the code will go

```
apps/
  android/          Kotlin project
  desktop/          shell project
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
   - the capture-to-texture path, so frames never touch CPU memory
   - pose and segmentation wired to the live-stream API
   - the TPS warp as an OpenGL ES vertex buffer
   - the restore-skin occlusion pass from
     [MIRROR-ALGORITHM.md](../docs/research/mirror/MIRROR-ALGORITHM.md)
   - an API client for the wardrobe

Step 3 is where the work is. Steps 1 and 2 are generated, and generating them
by hand would produce something that looks finished and does not build.
