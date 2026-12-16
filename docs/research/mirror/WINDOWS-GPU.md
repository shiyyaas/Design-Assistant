# Mirror study 07 — Windows webcam to display

16 December 2026 · [Mirror library](README.md) · [Android comparison](ANDROID-GPU.md) · [Native client scope](../../../apps/README.md)

**Recommendation to test.** Build a small Windows reference view with WinUI 3, MediaCapture, MediaFrameReader and a Direct3D 11 preview. Start with a CPU-readable camera frame and the same landmark and mask definitions as Android. Then measure whether GPU capture and accelerated inference improve the age of the garment on screen. Keep the choice of desktop shell open until the comparison runs on an integrated-GPU laptop.

Both clients require a live mirror. The key desktop question is what happens when a person moves while the application is resizing, the camera feed is buffered or inference slows down. Two portable tests below cover scheduling, row padding and monitor scaling. They ran on Linux without a Windows camera, DXGI or Direct3D device.

## Three implementation paths

| Candidate | What it buys | First risk to measure |
|---|---|---|
| WinUI 3 with a C++/WinRT camera and D3D11 component | Direct access to camera resources, GPU textures and presentation timing. C# can own the catalogue and controls if the team prefers. | Engineering effort around resource lifetime, interop and GPU resets |
| **Native capture with CPU frame access** and a D3D11 preview | Easy inspection of the exact pixels supplied to each model. Useful fallback on cameras that deliver system-memory buffers. | Format conversion, allocations and upload time. Use as the first control within the native path. |
| WebView2 with WebGL, or a web catalogue next to a native preview | Reuse UI work and compare the same six-anchor warp with browser tooling. | Measure the cost of crossing process boundaries. Keep pixels in one pipeline and send selection IDs and actions across the bridge. |

A [WebView2 shared buffer](https://learn.microsoft.com/en-us/microsoft-edge/webview2/reference/win32/icorewebview2environment12) can share memory with script. It does not establish that a webcam texture is directly sampleable in WebGL. Avoid transporting full frames as JSON or base64. The bundled Python wardrobe service supplies cached garment assets through the [API contract](../../API-CONTRACT.md). Keep it outside the live frame loop. Test with the service disconnected after the selected top and model files are cached.

## Source review — what a Windows implementation must handle

### 1. Capture and ownership

The [Microsoft CameraFrames sample](https://github.com/microsoft/Windows-universal-samples/blob/4eb2fcb499c5bc549e918920cfd2b64396a650d9/Samples/CameraFrames/cs/Scenario1_DisplayDepthColorIR.xaml.cs#L184-L246) explicitly requests CPU memory, calls TryAcquireLatestFrame and handles a missing frame during shutdown. Its teardown removes event handlers and stops and disposes readers. It is a UWP reference for capture behaviour. WinUI 3 packaging and camera permissions need their own checks.

[Microsoft's frame processing guide](https://learn.microsoft.com/en-us/windows/apps/develop/camera/process-media-frames-with-mediaframereader) makes a critical distinction. Cpu guarantees a SoftwareBitmap. Auto lets the system choose. Inspect each frame for a Direct3DSurface or SoftwareBitmap. Accessing those objects creates references that can outlive the frame wrapper. Retaining them indefinitely can exhaust the capture pool.

- Select one colour source. Log device ID locally, negotiated subtype, dimensions and actual cadence. Test the built-in camera and a USB webcam separately. Allow permission denial and a camera already in use.
- Use [Realtime acquisition](https://learn.microsoft.com/en-us/uwp/api/windows.media.capture.frames.mediaframereader.acquisitionmode). Keep the callback short. Acquire the newest available frame and return immediately on null. A bounded application queue is still needed after the callback returns.
- Assign a session and frame ID. Retain the source timestamp when available and a monotonic application arrival time. Join pose and mask by frame ID. Never subtract timestamps from different clock domains without validating the conversion.
- Copy to an owned buffer or retain a correctly scoped reference until the consumer and GPU have finished. Release displaced pending work. On camera switch, invalidate the session before accepting new results.

### 2. Textures and inference

For a GPU frame, [IDirect3DDxgiInterfaceAccess](https://learn.microsoft.com/en-us/windows/win32/api/windows.graphics.directx.direct3d11.interop/nf-windows-graphics-directx-direct3d11-interop-idirect3ddxgiinterfaceaccess-getinterface) provides access to the underlying Direct3D interface. Verify device identity, adapter, format, array slice and shader binding support. A valid texture can still need conversion or a copy. Record each transfer before describing the path as zero-copy.

For a CPU frame, preserve actual row stride. Convert NV12 with its negotiated colour range and matrix or request a supported RGB format and measure conversion cost. Test a neutral grey ramp, red and blue patches and a white shirt before comparing lighting algorithms. At 1920 × 1080, one tightly packed BGRA frame occupies 7.91 MiB. One such copy at 30 Hz moves 237.3 MiB/s of payload before any scaling or additional copies.

Use the [MediaPipe test assets](TRACKING.md#reproduce-the-cpu-experiment) as a numerical reference. First verify that a candidate Windows runtime can execute the required pipeline. [Windows ML](https://learn.microsoft.com/en-us/windows/ai/new-windows-ml/overview) uses ONNX Runtime. A MediaPipe task archive includes processing conventions that an exported graph alone does not reproduce. Compare crop, rotation, normalisation, pose decoding, landmark order and the six mask labels on identical frames.

[Windows ML provider documentation](https://learn.microsoft.com/en-us/windows/ai/new-windows-ml/supported-execution-providers) distinguishes included CPU and legacy DirectML support from providers downloaded on demand on eligible Windows 11 systems. Check OS build, drivers, first-run downloads and offline restart. [ONNX Runtime's DirectML guidance](https://onnxruntime.ai/docs/execution-providers/DirectML-ExecutionProvider.html) describes sustained engineering status. Keep a CPU comparison and log actual graph placement. A D3D11 renderer and GPU inference can still exchange data through system memory.

### 3. Rendering and presentation

Use a [WinUI SwapChainPanel](https://learn.microsoft.com/en-us/windows/windows-app-sdk/api/winrt/microsoft.ui.xaml.controls.swapchainpanel) with UI-thread attachment. Observe panel size and composition scale changes. Convert logical dimensions to physical pixels once. Keep the renderer responsible for its immediate context, synchronise resizing with presentation and release old back-buffer views before recreating them.

Draw the opaque camera, then the [warped mesh](DEFORMATION.md) under the [visible clothing mask](OCCLUSION.md). A candidate D3D11 label texture is R8_UINT read by integer texel coordinates. Never interpolate numeric class IDs. Keep cutout transparency separate from label membership. Apply the same crop, letterboxing and selfie reflection to camera pixels, mask and anchors. Keep UI text unreflected.

The [DirectX team's flip-model article](https://devblogs.microsoft.com/directx/dxgi-flip-model/) explains presentation queuing and the frame latency waitable object. Test a supported composition swap chain against a baseline and log actual presentation mode. An independent-flip timing claim cannot be assumed for a window surrounded by XAML controls. Avoid blocking the UI thread while waiting for presentation.

## Experiment A — measure the result that is still on screen

[Study 06](ANDROID-GPU.md) measured the age of completed jobs. A completed pose can remain visible for several refreshes. [Towards Streaming Perception](https://arxiv.org/abs/2005.10420) motivates evaluating what is available as the world changes. Here the metric is the age of the latest completed overlay at each simulated refresh, including repeats.

The [Python simulation](experiments/windows_display.py) generates 600 captures at 30 Hz over 20 seconds. One worker takes a fixed 22, 45 or 65 ms per job. **Drop** rejects arrivals while busy. **Latest** keeps one replaceable waiting frame. The first refresh coincides with capture. The table excludes startup before the first result. The 100 ms threshold is diagnostic only.

| Work per frame | Policy | Results completed | Median age at 60 Hz | 95th percentile at 60 Hz | 60 Hz refreshes over 100 ms |
|---|---|---:|---:|---:|---:|
| 22 ms | Either | 600 | 41.7 ms | 50.0 ms | 0% |
| 45 ms | Drop | 300 | 66.7 ms | 100.0 ms | 0% |
| 45 ms | Latest | 444 | 83.3 ms | 116.7 ms | 5.5% |
| 65 ms | Drop | 300 | 91.7 ms | 116.7 ms | 25.0% |
| 65 ms | Latest | 307 | 116.7 ms | 150.0 ms | 56.6% |

**The slowest case gains seven completions while making the displayed result substantially older.** A queued frame can already be stale when processing starts. At 45 ms, the additional 144 completions could improve smoothness. Compare the garment's motion with the person's movement before choosing a policy.

To check sensitivity, the script shifts the display clock by one-third of a millisecond at a time over one refresh period. At 65 ms of work the 60 Hz 95th-percentile ranges are 115.0–131.3 ms for Drop and 140.0–156.3 ms for Latest. At 120 Hz they are 123.3–131.3 and 143.3–151.3 ms. The ranges remain separate in this case. At 45 ms they overlap. Avoid selecting a policy from a single timing alignment.

This simulation assumes immediate availability at job completion. It excludes sensor exposure, irregular capture, OS scheduling, GPU queues, scanout and any decision to hide old overlays. Measure these separately. The results do not predict Windows FPS.

## Experiment B — why a correctly tracked collar can move

The [layout probe](experiments/windows_layout.py) uses a synthetic seven-column, three-row class map with an eight-byte source pitch. Reading seven bytes per row and advancing by seven misclassified **7 of 21** pixels as clothing or non-clothing. Advancing by the actual pitch gave zero errors. In [D3D11 mapped resources](https://learn.microsoft.com/en-us/windows/win32/api/d3d11/ns-d3d11-d3d11_mapped_subresource), RowPitch can include padding. In a real copy, respect source and destination pitches independently.

The same script projects a point at (320, 180) in a reflected 1280 × 720 feed into an 800 × 600 logical panel. The full frame is fitted inside the panel with bars above and below. Applying a stretched mask or ignoring display scale displaces that point.

| Display scale | Correct physical point | Stretch error | Ignoring scale |
|---|---|---:|---:|
| 100% | (600, 187.5) | 37.5 px | 0 px |
| 150% | (900, 281.25) | 56.25 px | 314.3 px |
| 200% | (1200, 375) | 75 px | 628.6 px |

These are computed coordinates before rasterisation. The 150% case yields a visible error even with perfect inference. Test a left-hand marker and asymmetric lettering while moving the window between monitors. Check alignment before increasing smoothing.

## Windows validation and decision

1. **Reference replay.** Reuse the [Android motion sequence](COMPETITORS.md#first-comparison-protocol) with identical saved landmarks, garment and masks. Compare pixels before introducing a second inference runtime.
2. **Live comparison.** Test CPU capture and Auto capture on an integrated-GPU laptop, then a hybrid laptop if available. Record camera and rendering adapters. Repeat with the external display attached, on battery and on mains power. Keep other settings fixed when changing one variable.
3. **Measurement.** Correlate capture IDs, inference completions, drawn overlay IDs and [PresentMon traces](https://github.com/GameTechDev/PresentMon/blob/main/README-ConsoleApplication.md). PresentMon alone cannot identify the pose used in a frame. Use an external high-speed camera to observe real motion and displayed movement together.
4. **Failure recovery.** Deny permission, unplug the USB camera, minimise, lock and resume, change DPI and trigger a camera switch during inference. Stop capture on exit, discard old callbacks and check resource counts after repeated restarts. For device removal, rebuild graphics resources and reload cached garments.
5. **Choose the shell.** Compare native rendering and an embedded web prototype at the same camera resolution and workload. Prefer the simpler implementation if it meets the same visual, privacy and recovery criteria. Keep the mirror available on Windows regardless of shell.

## Reproduce the checks

Both tests use only the Python 3 standard library. Run from the repository root.

```sh
python docs/research/mirror/experiments/windows_display.py
python docs/research/mirror/experiments/windows_layout.py
```

**Next decision.** Define a shared Android and Windows hardware test matrix with explicit pass conditions for delay, detail preservation, sustained operation and recovery. Leave minimum hardware claims open until measured.
