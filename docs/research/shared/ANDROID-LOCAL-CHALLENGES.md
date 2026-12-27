# Fashyy — Android local processing: challenges, mitigations and benchmark protocol

**Updated:** 27 December 2026 · **Status:** source review and engineering proposal; no new device measurements.  
**Companion:** [Local/hosted mode research](LOCAL-HOSTED-MODES.md) · [3D research](../wardrobe/GARMENT-3D-PLAN.md) · [native Mirror](../mirror/NATIVE-MIRROR.md) · [product validation](../../blueprint/PRODUCT.md).

## 1. Objective and device scope

Make standalone Android practical on a broad range of compatible devices, not a particular brand or two phones. **Vivo Y50 and Y30 are available examples, neither the sole target nor a mandatory pass/fail prerequisite.** Add devices as available. The minimum Android OS/ABI and individual ML feature availability must follow supported runtime packages and tests. Current Android production Gradle sets minSdk 29; the older architecture mentions 26. Reconcile only after compatibility audit rather than promise API 26. Device limits do not override honest quality/privacy requirements.

The app should distinguish **core functionality** (wardrobe storage, editing, manual import, saved looks, settings) from **per-feature ML and rendering capabilities** (flat extraction, worn extraction, category suggestions, runway, Mirror, 3D). A phone that cannot run one model should keep the others usable. Local mode does not silently delegate to hosted. Report tested device profiles, not universal compatibility.

## 2. Model size and model selection

Existing four backend weights are documented as ~357 MB total (full U2-Net 168 MB, clothing parser 169 MB, MobileNetV2 14 MB, Pose Lite 5.6 MB). These are repository estimates, not measured APK size or working-set RAM; separately count native runtimes, optional Mirror/3D assets, staging, original photos, clips and temporary copies.

| Task | Candidate | Strength and limitation |
|---|---|---|
| Flat garment extraction | U2-NetP first experiment vs current full U2-Net | [Original U-2-Net repository](https://github.com/xuebinqin/U-2-Net) reports **4.7 MB vs 176.3 MB** for its PyTorch checkpoints; ~37.5× smaller by file size. This is not measured ONNX size, speed, or garment accuracy. [Rembg](https://github.com/danielgatis/rembg) supplies ONNX candidates. Small salient-object models can miss thin sleeves, patterned edges and multiple objects. |
| Worn garment cutout | Exact current U2Net clothing parser first; lightweight MediaPipe multiclass experiment | [Clothing parser](https://github.com/danielgatis/rembg/blob/main/rembg/sessions/u2net_cloth_seg.py) handles upper/lower/full garment classes, input 768×768. [MediaPipe selfie multiclass](https://developers.google.com/edge/mediapipe/solutions/vision/image_segmenter) has one clothing class, so pose-guided crop plus manual review is a possible reduced feature, not equivalent replacement. |
| Category suggestion | Current MobileNetV2 ONNX, smaller/quantized variants | Exact preprocessing and labels first. General ImageNet classifier is not a wardrobe taxonomy; retain manual correction and abstention. |
| Runway pose | MediaPipe Pose Landmarker Lite (Full/Heavy candidates for quality study) | [Official model guide](https://developers.google.com/edge/mediapipe/solutions/vision/pose_landmarker) supports video and 33 landmarks. Larger variants may improve visibility or degrade processing time; evaluate rather than infer. |
| Mirror | Pose Lite + selfie multiclass + GPU warp from existing research | Real-time pipeline is harder than still images. Independent latency, masking and recovery gate. |
| 3D | Template-based GLB, original photograph fallback | Local rendering/texture mapping, not deep image-to-mesh or cloth simulation. Independent GPU/memory gate. |

**Mitigation:** keep a small core APK and feature-specific downloadable, versioned packs; let owner choose optional worn extraction/3D packs. An offline-ready indicator appears only when required assets exist and validate. An offline first install without downloaded packs offers manual import, not misleading AI. Bundle redistribution-approved baseline assets when reasonable; verify runtime and model weights licences, hashes, exact bytes, free space plus temporary-download headroom; support cancel/retry, atomic install, eviction and model version rollback. Show actual download/storage estimates, no unconditional 357 MB claim.

**Optimization order:** benchmark same float model first, then U2-NetP, input sizing and CPU versus XNNPACK; [ORT quantization](https://onnxruntime.ai/docs/performance/model-optimizations/quantization.html) can reduce 32-bit weight payload approximately fourfold when applicable, but not automatically peak memory or latency. Evaluate INT8 static calibration using representative garment images, edge quality and unsupported operators. [ORT mobile](https://onnxruntime.ai/docs/tutorials/mobile/) notes accelerator effectiveness depends on device/operators; [NNAPI is deprecated on Android 15](https://developer.android.com/ndk/guides/neuralnetworks/). Avoid making NNAPI or a particular GPU a requirement. Use [XNNPACK](https://onnxruntime.ai/docs/execution-providers/Xnnpack-ExecutionProvider.html) and CPU as trial candidates; test configurations (1/2/4 threads, provider and fallback) under the same workload.

## 3. RAM and process death — design for bounded memory

Android's advertised RAM is not the application's usable heap. [ActivityManager](https://developer.android.com/reference/android/app/ActivityManager) exposes approximate memory class and runtime memory/low-RAM signals, not a guarantee of safe native allocations. [Android low-memory guidance](https://developer.android.com/topic/performance/issues/lmk) explains that the system can kill processes when memory is constrained.

### Image arithmetic

A single 12 MP RGBA bitmap (4000×3000×4) needs **45.8 MiB** of raw pixels; 40 MP (server's current decoded image ceiling) needs **152.6 MiB** for one RGBA copy. Three such buffers need 137.3 or 457.8 MiB, before native model activations and UI textures. A 768×768 RGB FP32 input tensor alone is 6.75 MiB; tiny inputs do not prove low working-set memory. Never decode full-resolution images into several independent copies. Read dimensions and EXIF first, downsample to a measured bound, preserve aspect ratio, keep source on disk, crop mask in bounded tiles/scanlines as needed, avoid whole-image float32 RGBA copies. Preserve source fidelity in final cutout only at an approved resolution.

### Video arithmetic

Current Python `_series_for` materializes all sampled RGB frames. For a two-minute clip at 15 fps, current width-only cap produces ~2.61 GiB for 960×540 or ~8.24 GiB for 960×1706 portrait; this excludes all other allocations. Retain a maximum of one/two working frames, bounded decoder buffers and compact landmarks. At 540×960 a pair of RGB frames is ~2.97 MiB, plus decoder/inference buffers. 1,800 × 33 × 3 float32 landmark components ≈ 0.68 MiB excluding data structure overhead. The ratio is a raw-data calculation, not measured process peak.

**Mitigation:** do not rely on `largeHeap`; process one heavy job at a time, release ORT tensors, MediaPipe images, codec buffers and GL resources in finally blocks; selectively close a model session before starting a different heavy pipeline. Limit thumbnail/image cache, bound worker queues, observe memory/thermal signals and persist staged job state. On app process death, reconcile interrupted jobs and clean orphan files; never mark as success without complete artifact transaction. Keep user inputs until explicit deletion or known expiry. Avoid main-thread file/model work; Android [ANR guidance](https://developer.android.com/topic/performance/vitals/anr) describes input timeouts. Keep cancel/back responsive.

**Measure:** [adb dumpsys meminfo](https://developer.android.com/tools/dumpsys#meminfo), Perfetto/native/managed heap traces; measure baseline and peak PSS plus Java/native/graphics components through import, repeated clips, Mirror/3D transitions, and idle after cleanup. A snapshot can miss a short spike; instrument phase-level samples. Test low-storage and application-kill recovery. No fixed RAM number alone is the gate.

## 4. Runway analysis time, codecs and evidence

Current 15fps × 120s = 1,800 samples; inference-only arithmetic (not benchmark):

| Per-sample pose time | 15 fps sampling | 10 fps sampling | 7.5 fps sampling |
|---|---:|---:|---:|
| 25 ms | 45 s | 30 s | 22.5 s |
| 50 ms | 90 s | 60 s | 45 s |
| 100 ms | 180 s | 120 s | 90 s |

Decode, pre/postprocessing, memory copies and thermal throttling add cost; batching or tracking may change per-frame time. Lower sampling is potentially faster but risks missing short events. Use streaming MediaExtractor/MediaCodec, timestamps from presentation time, actual rotation/aspect correction, bounded long edge. Prefer H.264 MP4 baseline; probe codecs and actual decoder availability at runtime ([Android media formats](https://developer.android.com/media/platform/supported-formats)). Verify HEVC, variable-frame-rate, portrait and corrupt files where supported. Use MediaMetadataRetriever only for thumbnails/quick spike, not precise event timing. Preserve actual timestamp mapping to Media3 playback. Avoid computing segmentation masks for pose-only analysis unless needed.

Start with exact Lite/task and 15 fps parity. Trial 10/7.5 fps only if frozen evaluator preserves event quality; convert hardcoded frame windows/thresholds to durations, maintain missing observations, compare valid-fraction, onset/end and abstention before enablement. Show real stages/readable progress (decode, pose, observations, save), not invented percentages. Shorter clip option (e.g. 30 s) is an explicit reduced-mode UX, not silent truncation. Keep single-clip analysis and no scoring. Existing [Android MediaPipe sample](https://github.com/google-ai-edge/mediapipe-samples/tree/main/examples/pose_landmarker/android) demonstrates poses from gallery videos but does not validate our runway algorithm. Reuse pure Kotlin feature logic with Python golden fixtures. Fix streaming in server too as a separately tested change.

For Local tasks use a foreground coroutine/worker policy with real progress and cancel; preserve deliberate task semantics on background/restart and respect [WorkManager constraints](https://developer.android.com/develop/background-work/background-tasks/persistent). On aborted job, release resource handles, remove staging files, keep original if user wants retry. Do not auto-send to host.

## 5. Thermal and battery implications

A series of small inference tasks may be fine while 10 minutes of camera + segmentation, decoder or GL rendering can reduce clocks. No universal thermal or battery result from a desktop benchmark. [Android Thermal API](https://developer.android.com/games/optimize/adpf/thermal) and [PowerManager](https://developer.android.com/reference/android/os/PowerManager) expose status (API 29+) and headroom (API 30+, may be unavailable/NaN). Use supported callbacks; respect OS restrictions and never bypass throttling. On moderate status reduce task threads/quality or schedule successive image operations; on severe or worse pause/cancel safely, clear stale mirror overlay and explain. Resume with hysteresis after recovery; no random model toggling mid-run. For runway, a reduced sampling policy must be selected and recorded at job start or rerun with a different profile, not silently alter evidence mid-clip.

Battery comparison protocol: fixed brightness, battery state range, same input/clip, ambient conditions and starting thermal level, same foreground/background behavior, airplane mode for Local, separately measure Hosted network mode. Run ≥3 repetitions and an idle control of equal duration, record elapsed time, battery charge delta if supported and thermal trend. [BatteryManager](https://developer.android.com/reference/android/os/BatteryManager) offers charge/current counters but devices can omit or vary reporting; integer percentage is too coarse for a short inference. Report unsupported counters, not fake mAh. If supported charge difference in µAh / 1000 = mAh (whole-device, idle control comparison, not model energy). [Android Power Profiler](https://developer.android.com/studio/profile/power-profiler) power rail detail depends on hardware (Pixel ODPM, not every phone); external meter or supported device instrumentation is optional. Avoid overnight runs; test sustained workloads at normal use, then stop on thermal warnings.

## 6. Live Mirror and 3D interaction

Existing Mirror requirement is to keep camera frames local; do not attempt image-generation every frame. At 30fps frame interval is 33.3 ms; 24fps 41.7 ms, 15fps 66.7 ms. The [Google multiclass selfie segmenter task benchmark](https://developers.google.com/edge/mediapipe/solutions/vision/image_segmenter) reports ~218ms CPU and ~71ms GPU on Pixel 6, not our hardware; that single segmentation workload itself exceeds a 30fps budget. Pipeline must decouple display and analysis, avoid unbounded queues, match frame identities and mask/pose times, never overlay delayed artifacts indefinitely. Reuse previous [Mirror performance/occlusion research](../mirror/PERFORMANCE.md). Reduced-frequency analysis with smoothing and safe freshness gate; drop outdated results, fade when evidence lost, stop camera on background, keep foreground hands. Do not claim 30fps inference if only preview renders at 30fps. Respect existing full/reduced latency and occlusion criteria across all tested devices.

3D needs compact GLB templates, bounded textures, release renderer on close and LRU cache. RGBA 1024² texture ≈4 MiB; 2048² ≈16 MiB plus mipmaps, staging and GPU copies (arithmetic). Do not load full-resolution photos as textures; keep original photo separate. Test low-memory devices, texture resolution, GPU backends, first render, p95 frame time, orbit/reset, asset cleanup, and approximation/unseen disclosure. Rendering and generating models are different capabilities; no physical fit promise.

## 7. Compatibility beyond the initial phones

| Cohort (not a fixed allowlist or RAM cutoff) | Characteristics to include | Test |
|---|---|---|
| Entry-level | Lower available memory, slower CPU/ISP/GPU, older supported OS | Manual fallback, lightweight models, bounded decoder, no crash; explicit unsupported features |
| Mid-range | Multiple SoC/GPU vendors, different CPU/driver scheduling | Standard import/runway/mirror/3D; thermal sustained and parity |
| High-capability | More recent processors/GPU, modern Android | Standard and optional higher quality; no regression |
| Compatibility | API floor, latest available OS, security updates, arm64, other ABI only if native packs support it; 4 KB and 16 KB page-size devices | Install, runtime loading, native dependency alignment, offline model readiness and permission handling |
| Device form factors/camera | Different orientation, front/rear camera, aspect, low light, codecs, tablets if practical | Responsive UI, camera consent/release, timestamp/rotation/seek and quality |

The Y50/Y30 are two candidate samples; record exact variant/RAM, Android build, ABI, page size, hardware codecs, runtime/model versions, power state and thermal baseline. Recruit other available phones across cohorts and GPU vendors: e.g., Snapdragon/Adreno, MediaTek with Mali/PowerVR, Samsung Exynos/Google Tensor where accessible. Emulators are useful for layout/API smoke tests but cannot prove real thermal/camera/ML performance. Do not claim coverage for untested cohorts; add evidence as access grows.

Native ORT/MediaPipe/3D SDKs include native libraries. Android 15+ supports [16 KB memory page sizes](https://developer.android.com/guide/practices/page-sizes); verify ELF/APK alignment and test representative page-size environment for every packaged ABI/runtime. Use [Build.SUPPORTED_ABIS](https://developer.android.com/reference/android/os/Build#SUPPORTED_ABIS), not manufacturer name. Verify API-min and Gradle/NDK versions against pinned SDKs; no unsupported 32-bit compatibility promise. Keep CPU fallback unless model/operators cannot run. Capability keys: hardware/OS + app/runtime/model build fingerprint, warm/cold memory state, measured profile; invalidate on app/model/OS update, recheck after memory/thermal failure. No permanent phone-model blacklist; allow retry under changed conditions; decline only the affected feature with explanation.

## 8. Proposed research test matrix

These gates are proposals and diagnostic targets, not measured performance. Finalize absolute time/memory budgets using pilot rather than selecting them solely from old phones.

| Experiment | Workload and candidates | Evidence / preliminary pass |
|---|---|---|
| C1 model sizes | Full vs lite vs quantized; model pack install/update/interrupted download/offline | Exact bytes/hash, APK/installed delta, disk space and warm peak; no corrupted pack, no silent network use; licence audit before distribution |
| C2 garment accuracy | ≥24 consented representative photos, flat/worn, patterns, skin tones, sleeves, backgrounds; full vs lite/manual | Annotated mask IoU/boundary F1, category precision/coverage, anchor review burden, import success; existing targets ≥80% import success and ≥90% answered category precision. Report each cohort/model separately. |
| C3 memory | 12 MP + high-resolution image inputs, 10/30/60/120s landscape and portrait clips, repeated 5 jobs/3D transitions | Peak PSS and components by phase; no OOM/ANR; post-cleanup stabilizes and cancellation/restart passes. Pilot-derived headroom based on device, not marketed RAM. |
| C4 runway | Same short/full/low-visibility clips against Python oracle; 15 vs 10/7.5 fps, long-edge choices, CPU/GPU | Time-to-result, per-stage p50/p95, coverage/event timing and abstention; agreed ≤0.5s reviewer timestamp error; no unsupported claims or silent truncation. Include VFR and orientation tests. |
| C5 battery/heat | Repeated import/analysis, 10-minute window for realistic Mirror sustained session (stop on severe), idle control | Starting/end thermal state, charge delta if available, throughput drift, safe pause/reduced mode, no frozen overlay or unbounded queue. No absolute mAh claim without supported equipment. |
| C6 runtime package | OS/API/ABI/page size/native libs, permissions, real device CPU fallback | App installs/launches, local provider capability probe, model failure only blocks affected feature; no ABI/page size crash on supported targets. |
| C7 privacy & modes | Airplane mode after download, no account; switch with pending job, wrong HTTPS/token/LAN | No private media uploads in local, separation intact, token never logged, no late commits; explicit server setup for hosted. |
| C8 accessibility/lifecycle | Main UI progress/cancel/back, process kill, low disk, repeated mode switches | Zero stale result, no stuck UI or deleted original before confirmation; keyboard/accessibility as applicable. |

Run 3 cold/warm repeats per configuration at minimum, expand repetitions for percentile estimates (do not report p95 from only 3 trials as robust). Use larger annotated clips for validity; record sample count, confidence/uncertainty, failures, not just successful averages. Compare paired configurations on each device, with same clip and ambient conditions. Store evidence in RESULTS/EVIDENCE only after running. Suggested CSV fields: device alias, SoC/GPU/ABI/API/page size, app commit, runtime/model/hash, dimensions, sample count, requested/actual fps, delegate/thread count, elapsed/phase ms, peak PSS, drop/abort, thermal initial/end/peak, charge delta or unavailable, quality metrics, mode, error/fallback reason, run ID. No private media, device serial, token, or identifying telemetry in public GitHub.

## 9. Implementation decision to take after research

1. Preserve existing hosted API, build shared Android UI/domain interfaces.
2. Implement local storage, manual import and model readiness first.
3. Prove flat-lay extraction with small candidate and classification; benchmark across available phones, then decide whether advanced worn parsing is practical per profile. No forced download of all models.
4. Fix streaming backend; implement native streaming Runway + golden result tests and optional validated reduced profile.
5. Add independently gated Mirror and template-based 3D features; profile sustained sessions separately.
6. Confirm safe Local/Hosted onboarding and accurate capabilities before claiming fully offline. Use broader tester pool as available, not a two-phone universal rule.

**Bottom line:** full local mode is a feasible target with substantial Android engineering. The biggest risk is not simply the size of the models; it is the total working set, pixel/frame pipeline, sustained thermals, correctness and platform compatibility. No hardware capability or performance claim is established until tested.

## Sources and reproduction

Sources linked inline are upstream code/official documentation reviewed on the stated date, not Fashyy measurements. Compare model weights via pinned SHA-256/byte counts; repeat memory calculations as width × height × bytes per pixel × count / 2^20 (MiB) or / 2^30 (GiB). Reproduce inference-only time scenarios as sample count × assumed ms / 1000. Use the [existing operating-mode study](LOCAL-HOSTED-MODES.md) for current implementation source references; use C1–C8 with recorded device profiles for measured results.
