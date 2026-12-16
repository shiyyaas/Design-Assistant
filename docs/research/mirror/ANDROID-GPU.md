# Mirror study 06 — Keeping Android camera frames and garments together

16 December 2026 · [Mirror library](README.md) · [Client plan](../../../apps/README.md) · [Reproduce the tests](#reproduce-the-tests)

**Decision to test.** Start with CameraX, a Kotlin controller and an OpenGL ES 3 compositor. Keep the full-resolution preview on a surface. Prepare one smaller input for both pose and clothing analysis. Start with one analysis job in flight and one replaceable waiting frame. Compare that policy against dropping arrivals while busy. Choose the delegate and scheduling policy after measuring both overlay freshness and the visible update rate on real phones.

The two experiments here answer narrower questions. A synthetic queue shows how a mirror can display old poses even while completing many jobs. An offscreen OpenGL ES test shows how a single upload setting can shift the clothing mask. Neither measures Android device performance.

## What the source code actually does

| Primary source | Observation | Design consequence |
|---|---|---|
| [CameraX DefaultSurfaceProcessor](https://github.com/androidx/androidx/blob/dbf22052e19d295ff062b59c100e7a8f41626f32/camera/camera-core/src/main/java/androidx/camera/core/processing/DefaultSurfaceProcessor.java#L248-L270) | The renderer updates a texture, reads its transform, applies the output transform and passes the texture timestamp to rendering. | Use the public [SurfaceProcessor](https://developer.android.com/reference/androidx/camera/core/SurfaceProcessor) and [SurfaceOutput](https://developer.android.com/reference/androidx/camera/core/SurfaceOutput) contracts. The internal class is a reference only. |
| [MediaPipe Android pose helper](https://github.com/google-ai-edge/mediapipe-samples/blob/9d5b76870246b6bc575d63b6e30589182e3443b5/examples/pose_landmarker/android/app/src/main/java/com/google/mediapipe/examples/poselandmarker/PoseLandmarkerHelper.kt#L145-L185) | The helper timestamps with uptime, copies a plane into an RGBA bitmap and creates an upright, potentially reflected bitmap for async input. | Selecting the GPU delegate still leaves preparation work. Preserve the original camera timestamp separately from the task submission time. |
| [Android category segmentation helper](https://github.com/google-ai-edge/mediapipe-samples/blob/9d5b76870246b6bc575d63b6e30589182e3443b5/examples/image_segmentation/android/category_mask/app/src/main/java/com/google/mediapipe/examples/imagesegmenter/ImageSegmenterHelper.kt#L167-L210) and [result handling](https://github.com/google-ai-edge/mediapipe-samples/blob/9d5b76870246b6bc575d63b6e30589182e3443b5/examples/image_segmentation/android/category_mask/app/src/main/java/com/google/mediapipe/examples/imagesegmenter/ImageSegmenterHelper.kt#L368-L395) | The sample independently converts camera input and scans output bytes to build display information. | Share the prepared input where the runtime permits. For the mirror, test uploading category bytes directly instead of building a coloured debug bitmap. |
| [MediaPipe framework paper](https://arxiv.org/abs/1906.08172) and [GPU architecture](https://developers.google.com/edge/mediapipe/framework/framework_concepts/gpu) | Timestamped streams connect work across processing stages. GPU processing requires explicit context management. | Preserve one capture identity across asynchronous tasks. A shared model runtime does not guarantee that the app renderer can import its textures directly. |
| [Android engineering blog on CameraX effects](https://android-developers.googleblog.com/2024/12/whats-new-in-camerax-140-and-jetpack-compose-support.html) and [OverlayEffect reference](https://developer.android.com/reference/androidx/camera/effects/OverlayEffect) | OverlayEffect can hold frames in GL textures and release a selected timestamp for Canvas drawing. A full queue automatically releases its oldest frame. | Build a landmark-only reference view to check coordinates. Count missing timestamps and expired frames. A queued overlay can be perfectly aligned and still feel late. |

## Proposed frame path

```mermaid
flowchart LR
    C[CameraX] --> P[Preview surface]
    C --> A[ImageAnalysis]
    A --> I[One upright analysis input]
    I --> L[Pose landmarks]
    I --> M[Clothing labels]
    L --> J[Join by capture ID]
    M --> J
    P --> R[OpenGL ES renderer]
    J --> R
    G[Cached wardrobe texture] --> R
    R --> D[Display]
```

### Capture and ownership

1. Bind preview and analysis with a shared viewport. Verify the actual selected resolutions and crop rectangles. Start with the [tracking experiment](TRACKING.md) as a reason to test an analysis width near 500 pixels. Keep a second configuration at the device's negotiated resolution.
2. Keep a record of session ID, capture timestamp in nanoseconds, crop, rotation, camera facing, analysis dimensions and output transform. Assign an increasing task timestamp in milliseconds and retain a lookup to the original record. Never use independent calls to uptime as the key for joining the two tasks.
3. Use [CameraX keep-only-latest analysis](https://developer.android.com/media/camera/camerax/analyze). Release each ImageProxy exactly once after copying the required data or after the last owner finishes reading it. Overwriting a waiting frame also releases its resources. Never give two sample helpers ownership of the same proxy.
4. Keep a bounded pool of owned inputs. If either [live task drops an input](https://ai.google.dev/edge/mediapipe/solutions/vision/pose_landmarker/android), expire the incomplete result. Release a buffer only when the runtime has finished reading it. A timeout alone cannot prove ownership has returned.
5. Verify whether preview and analysis timestamps match on the actual camera configuration. Use a common clock for intervals. If the sensor timebase is unknown, report application arrival-to-render timing separately. Check sensor-to-screen delay optically.

### Display policy

**Matched-frame control.** Retain a bounded set of preview textures, pair with results for the same exposure and draw the corresponding camera image. A SurfaceTexture can advance to a later frame. Holding an external texture name alone cannot preserve its old pixels. Copy any frame that must survive the next update to an owned texture. Measure the extra delay and memory.

**Fresh-preview trial.** Keep the current camera image moving. Apply the newest complete pose and mask only within a tested age budget. If a hand crosses quickly and no safe match exists, fade the garment and keep the camera visible. In [study 04](OCCLUSION.md), a 20-pixel synthetic offset moved 4,598 predicted clothing pixels outside the expected region. Choose the age budget by observed movement and errors on replay clips.

An empty camera view, camera restart or permission revocation invalidates the session. A late callback from the previous session must never paint a garment on the next wearer. Release camera and GL resources on exit. Reload the garment texture from its private cached source after context loss.

## Experiment A — what should happen when inference falls behind?

[Executable queue model](experiments/android_queue.py). One camera produces 600 frames in 20 seconds at 30 Hz. One synthetic worker represents preparation plus a complete set of results. The 22 ms and 45 ms service times are invented test inputs. A third run changes from 22 to 45 ms halfway through. No backlog is drained beyond the observation window.

| Workload | Policy | Completed by 20 s | Median result age | 95th percentile age |
|---|---|---:|---:|---:|
| 22 ms | All three | 600 | 22 ms | 22 ms |
| 45 ms | Queue every arrival | 444 | 2,629.2 ms | 4,956.7 ms |
| 45 ms | Replace waiting frame | 444 | 61.7 ms | 76.7 ms |
| 45 ms | Drop while busy | 300 | 45 ms | 45 ms |
| Slowdown | Queue every arrival | 522 | 22 ms | 2,320 ms |
| Slowdown | Replace waiting frame | 522 | 22 ms | 75 ms |
| Slowdown | Drop while busy | 450 | 22 ms | 45 ms |

**What changes the decision.** At 45 ms, the first two strategies finish the same number of jobs. Their late results differ by almost five seconds. Dropping while busy produces the youngest completed results but updates only 15 times per second. A displayed overlay also ages between updates. Measure age at every display refresh before choosing between the two bounded options.

Age here is completion minus capture for completed jobs. It excludes display waiting, camera buffering and the time a result stays visible. The unbounded queue is a deliberately bad control. These policies are abstract simulations, not measured implementations of CameraX or MediaPipe.

## Renderer design and mask upload

Follow the [SurfaceTexture contract](https://developer.android.com/reference/android/graphics/SurfaceTexture). Signal the GL thread from the frame callback, update the texture with its owning context current and read the transform again after each update. Apply the CameraX output transformation and any desired selfie reflection exactly once. Verify with a raised left hand and an asymmetric logo.

| Resource | Candidate representation | Handling |
|---|---|---|
| Camera preview | External OES texture | Sample through the camera transform. Keep CPU readback outside the display loop. |
| Garment | RGBA texture with known alpha convention | Upload on selection. Blend in a common linear colour space with the camera. Preserve holes and transparent edges. |
| Clothes mask | One unsigned byte per label, GL_R8UI | Use an unsigned sampler and nearest or exact texel access. Interpolating class numbers can invent a category. |
| Soft boundary | Separate scalar coverage texture | Filter only continuous values. Compare against hard labels and retain the original camera outside the torso. |
| Warp | Indexed triangles with updated texture coordinates | Reuse topology. Compare 10 × 14 with 20 × 28 from [study 03](DEFORMATION.md). Check visible reversals before drawing. |

Start by drawing the camera as the opaque base, then the clipped garment mesh. Skip the faulty archived restoration pass. Avoid per-frame texture allocation and full framebuffer readback. A CPU spline solve with a small vertex update is an acceptable baseline until profiling shows it dominates.

### Experiment B — a six-pixel error in a 21-pixel mask

[Offscreen shader test](experiments/android_mask.py). I created an EGL pbuffer and ran a GLSL ES 3.00 fragment shader using OpenGL ES 3.2 on Mesa llvmpipe. The input is a tightly packed 7 × 3 one-byte category map. The shader paints class 4 red and everything else blue. The test reads back all 21 pixels and checks them against the original labels. Padding at the end of the input keeps both reads within allocated memory.

| Upload setting | Row starts in bytes | Incorrect output pixels |
|---|---|---:|
| GL_UNPACK_ALIGNMENT = 4 | 0, 8, 16 | 6 of 21 |
| GL_UNPACK_ALIGNMENT = 1 | 0, 7, 14 | 0 of 21 |

A width divisible by four can hide the defect. Set unpack alignment to one for tightly packed byte masks. If a producer pads each row, use the actual stride with the appropriate unpack row length in pixels or repack first. Restore pixel-store state for subsequent uploads. See [Khronos pixel storage rules](https://registry.khronos.org/OpenGL-Refpages/es3.0/html/glPixelStorei.xhtml).

This test verifies upload semantics and an integer shader branch on a software renderer. It does not test Android drivers, camera textures, garment warping or GPU throughput. The readback is for verification only.

### Memory costs worth measuring

For a 1280 × 720 frame, a tightly packed RGBA8 buffer holds 3.52 MiB. At 30 frames per second one such full-frame copy moves 105.47 MiB/s of payload. Two independent copies double that figure before rotation, allocations or GPU uploads. Three retained RGBA8 preview frames occupy 10.55 MiB before driver padding. A 512 × 288 byte mask occupies 144 KiB. Six float32 confidence maps of that size occupy 3.375 MiB. These are arithmetic estimates, excluding model weights and temporary tensors. Check the returned mask dimensions at runtime.

## Delegate, heat and performance plan

[LiteRT GPU guidance](https://developers.google.com/edge/litert/performance/gpu) describes the synchronisation cost when unsupported operations split execution between CPU and GPU. The compositor also needs GPU time. Compare four configurations on the same camera stream.

| Pose | Segmentation | Question |
|---|---|---|
| CPU | CPU | How fast is the portable fallback with GPU rendering? |
| GPU | CPU | Does accelerating pose improve the age of the complete result? |
| CPU | GPU | Does segmentation benefit enough to justify transfers? |
| GPU | GPU | Does competition with drawing erase the inference gain? |

Create and use GPU tasks on their required thread. Verify delegate startup and fallback, record model versions and distinguish requested acceleration from confirmed execution. If a task fails, retain a working camera preview, reinitialise on CPU and inform the user if overlay quality must drop.

1. **Replay first.** Feed identical saved frames and timestamps into each configuration. Compare mask identity, collar drift, sleeve crossings and recovery after sudden movement. Include portrait, landscape, odd-width crops and front-camera reflection.
2. **Live next.** Use one lower-cost Android device and a second device with a different GPU family. Record OS, device, camera, input resolution, battery state, display refresh rate and charging state. Repeat each run three times. Report cold startup separately from a ten-minute sustained run.
3. **Trace each stage.** Log frame IDs at arrival, preparation, task submission, both callbacks, upload, draw and presentation where available. Count dropped inputs, incomplete joins, expired overlays and distinct updates. Compare the first and final minute. Include stalled frames in the user-visible measurements.
4. **Validate instrumentation.** [Perfetto FrameTimeline](https://perfetto.dev/docs/data-sources/frametimeline) documents SurfaceView limitations. [Android GPU Inspector](https://developer.android.com/agi/frame-trace/frame-profiler) translates GLES through ANGLE for frame capture. Use these to locate costs and confirm the result with uninstrumented runs and an external high-speed recording.
5. **Respond to sustained load.** Watch [Android thermal status and headroom](https://developer.android.com/games/optimize/adpf/thermal). Poll headroom at most once every ten seconds and handle unavailable values. Disable decorative blur first, then compare a smaller analysis input or lower paired update rate. Keep foreground protection and Stop camera available. Recheck stability before raising quality.

**Decision gate.** Retain the simplest pipeline that keeps motion aligned during the final minute without recurring heat-related stalls or hand overlap. If bitmap preparation dominates, investigate GPU buffer sharing before replacing the model. If result age is low but alignment is wrong, inspect timestamps and transforms first. No phone FPS target has been validated.

## Reproduce the tests

The queue model uses Python's standard library. The shader probe used Python 3.12, PyOpenGL 3.1.10, NumPy and Linux Mesa with EGL and GLES libraries available. Use a disposable environment with those packages. Run from the repository root.

```sh
python docs/research/mirror/experiments/android_queue.py
PYOPENGL_PLATFORM=egl EGL_PLATFORM=surfaceless LIBGL_ALWAYS_SOFTWARE=1 \
  python docs/research/mirror/experiments/android_mask.py
```

**Next study.** Apply the same frame identity, label integrity and delay checks to the Windows webcam and GPU pipeline. Keep both clients in scope.
