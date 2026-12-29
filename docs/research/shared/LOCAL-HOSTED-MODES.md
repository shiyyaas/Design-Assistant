# Fashyy — Local and hosted operating modes: feasibility research

**Date:** 27 December 2026  
**Status:** research proposal, not an implemented feature or approved change to release gates.  
**Evidence:** source review of Fashyy at commit [68b552d](https://github.com/shiyyaas/Design-Assistant/tree/68b552d22985c454b1f63059bb184f2a3eb1e191), upstream documentation and code; arithmetic estimates below. No target-device AI benchmarks or compatibility builds were run for this study.

> **Decision accepted:** The product owner approved Android native local processing and a bundled, app-managed Python/FastAPI Windows worker alongside Hosted mode. See the [authoritative operating-mode decision](../../blueprint/OPERATING-MODES.md). This study remains source-based feasibility research; no new implementation or benchmark is implied.

## 1. Research question

Can Fashyy launch without an account and let the user choose **Local** (standalone, device-owned data and processing) or **Hosted** (connect to a personally operated compatible API), on Android first and Windows second? Can the existing work be preserved while making cloud connectivity optional?

The answer is **yes as a proposed architecture**, but local processing is not yet implemented on Android. A local PC server is already possible and is not the same as standalone phone processing. Storage, execution mode and hardware capability must be explicit. No automatic upload, sync or cloud fallback.

## 2. Current implementation (source review)

| Component | Actual repository state | Consequence |
|---|---|---|
| Service | [FastAPI entry](../../../backend/app/main.py), [Dockerfile](../../../Dockerfile), [compose](../../../docker-compose.yml); Python service and models, port 8000 | Hosted or locally started server is already possible. |
| Data | [SQLite schema](../../../backend/app/db.py) and [config](../../../backend/app/config.py); originals, textures, looks, runs, cleanup queue, files under data directory | Server owns data; no user ID/tenant partition. Docker named volume persists data across normal container recreation. |
| Auth | [Bearer middleware](../../../backend/app/auth.py); optional single token, public health, no account | Entire data namespace available to token holder; never use a common public demo as a multi-user service. |
| Android | [SettingsStore](../../../apps/android/app/src/main/java/com/fashyy/app/SettingsStore.kt), [WardrobeApi](../../../apps/android/app/src/main/java/com/fashyy/app/WardrobeApi.kt), [Gradle](../../../apps/android/app/build.gradle.kts) | Configurable API URL and encrypted token; production requires HTTPS, debug HTTP limited to loopback/emulator. Default URL is a placeholder, not proof of a live deployment. |
| Windows | [AppSettings](../../../apps/desktop/Fashyy.Desktop.Core/AppSettings.cs); default http://127.0.0.1:8000, accepts HTTPS remote only | Can connect to service on same PC, but does not start or distribute it today. |
| Import | [extraction](../../../backend/app/extraction.py), [category](../../../backend/app/category.py), [anchors](../../../backend/app/anchors.py) | Rembg/ONNX background or clothing removal, MobileNetV2 mapping, six silhouette anchors. Requires Python service today. |
| Runway | [ingest](../../../backend/app/runway/ingest.py), [landmarks](../../../backend/app/runway/landmarks.py), [analysis](../../../backend/app/runway/analyze.py), [routes](../../../backend/app/routes/runway.py) | FFmpeg decode, Lite pose in VIDEO mode, numerical feature/event logic, stored result; synchronous request. Retention/cleanup run on startup and accesses, not guaranteed exact wall-clock deletion while stopped. |
| Mirror & 3D | [Mirror research](../mirror/NATIVE-MIRROR.md), [3D plan](../wardrobe/GARMENT-3D-PLAN.md) | Mirror should always remain on-device, independent of selected mode; 3D template generation/viewer also target local operations subject to existing gates. |

[Current API](../../API-CONTRACT.md) lacks a run library listing, true cancellable job endpoints, garment name and photo replacement, 3D persistence and bulk settings actions. Implement and test needed contracts rather than claiming the designed screens are already backed. Existing comparison/reference API is legacy; v1 UI reviews a single clip.

## 3. Distinguish three execution choices

| Criterion | Standalone Local | Personal PC service | Hosted |
|---|---|---|---|
| Location | Android phone itself or same Windows PC | Python API running on another machine on the LAN | User-operated compatible API reachable over HTTPS |
| Internet after preparation | Not required | Not required on trusted LAN (PC/laptop must remain running) | Required if host is remote |
| Data owner | This installation | That personal server | That personal server |
| Existing Python pipeline | Windows can potentially reuse it as managed sidecar; Android must port | Reuse almost all now | Reuse now |
| Work | High on Android, moderate Windows packaging | Low for development, LAN connection/security work for real devices | Existing baseline, deploy and configure |
| Weak device | Can degrade/disable individual capabilities; no silent upload | Offloads inference to laptop | Offloads inference to server |
| User experience | First launch selects local; no connection form | Advanced Hosted/connect option labelled local-network server | First launch asks URL, optional token, test connection |

**Recommendation:** two product choices, Local and Connect to server (Hosted). A LAN personal PC server belongs under the latter, never mislabel it as phone-local. For development use the already working FastAPI on the laptop. Do not require Docker, WSL, a paid GPU, or internet once Local models are ready. The target HP EliteBook (i5-4310U, 12 GB RAM, integrated HD 4400) may lack usable Docker Desktop virtualization; native Windows Python + FFmpeg is a better first spike. Confirm versions and supported wheels on the actual PC. For Android, target broad compatible devices; Vivo Y50 and Y30 are available examples only. Performance is not established. See [cross-device challenges](ANDROID-LOCAL-CHALLENGES.md).

## 4. Android: native pipeline instead of bundling the current server

### Wardrobe and category

- Kotlin/Compose UI -> repository interface -> local Room database and app-private files -> inference service. Use photo picker/selected file URI, copy into owned staging space, inspect dimensions/EXIF, bound decode and run work off UI thread.
- Use [ONNX Runtime Android](https://onnxruntime.ai/docs/tutorials/mobile/) with existing ONNX assets when redistribution is permitted. Start CPU for quantized candidates or XNNPACK for float, benchmark runtime/operator coverage and thread counts. [NNAPI](https://developer.android.com/ndk/guides/neuralnetworks/) is deprecated as of Android 15; it is not the long-term dependency. An accelerator is an experiment, not a guarantee of speed; partition fallback can cost more.
- For flat-lay images compare full U2-Net, lightweight U2-NetP and a manual crop/erase fallback. [Rembg](https://github.com/danielgatis/rembg) lists both models; [original U-2-Net](https://github.com/xuebinqin/U-2-Net) explains saliency, which does not guarantee garment segmentation when multiple objects overlap.
- Worn images: the existing [Rembg clothing session](https://github.com/danielgatis/rembg/blob/main/rembg/sessions/u2net_cloth_seg.py) uses 768×768 inference and distinct apparel classes. Test that exact float model for upper/lower/full parity before optimizing; examine source [cloth-segmentation](https://github.com/levindabhi/cloth-segmentation), including training data/weight rights. Lightweight [MediaPipe SelfieMulticlass](https://developers.google.com/edge/mediapipe/solutions/vision/image_segmenter) has a single clothes class, not independent top/bottom classes; a pose-guided region/crop is an experimental approximation, not a replacement with guaranteed equivalence. [ML Kit Subject Segmentation](https://developers.google.com/ml-kit/vision/subject-segmentation/android) is an optional general foreground comparison, not a garment parser, and its Play-services model must be available before offline use.
- Reimplement resize, channel ordering, normalization, mask selection, alpha crop and six anchor suggestions; compare intermediate tensors, mask IoU and anchors with server outputs. Current worn-path skin-color heuristic can delete skin-toned garments: show flags and allow correction; do not silently erase valid material.
- Reuse MobileNetV2 ONNX and ImageNet mapping (abstain when no garment match). [Microsoft Android example](https://github.com/microsoft/onnxruntime-inference-examples/blob/main/mobile/examples/image_classification/android/README.md) shows the same model family with Java/Kotlin-compatible inference, not our exact accuracy. Keep manual category input. Consider [INT8 quantization](https://onnxruntime.ai/docs/performance/model-optimizations/quantization.html) only after measuring representative calibration data, operators, latency and boundary degradation.
- Room and private asset storage: normalized coordinates, garment source revision and verified status, original and cutout files; move staged data only after successful processing and review. Replacing/deleting source invalidates anchors and derived 3D. Save looks and missing-slot references; respect the same semantics as hosted.

### Runway — most critical portability risk

Current code samples at 15 fps (120 s maximum, API 200 MiB upload cap), caps **width** at 960, and then materializes all frame arrays via `frames = list(sample_frames(path, info))`. This is dangerous even before pose inference on low-memory devices. In portrait orientation height can be much larger than width. Code also creates a fresh MediaPipe VIDEO tracker per clip and stores visibility; v1 standalone mode needs no DTW/reference alignment.

**Arithmetic only**, RGB8 raw frame array storage for 120 s × 15 fps = 1,800 frames; does not include actual process overhead, decoder, model or copies:

| Shape | All frames retained | One frame |
|---|---:|---:|
| 960×540 landscape | 2.61 GiB | 1.48 MiB |
| 960×1706 portrait after current width cap | 8.24 GiB | 4.69 MiB |
| 540×960 portrait long-edge cap | 2.61 GiB | 1.48 MiB |
| 360×640 portrait | 1.16 GiB | 0.66 MiB |

Reproduce with width × height × 3 × 1800 / 2^30 GiB; per-frame MiB is width × height × 3 / 2^20. Even 33 landmarks × 3 float32 values × 1800 ≈ 0.68 MiB before object overhead. Stream frames rather than retaining them.

Suggested port:
1. Read Android content URI via [MediaExtractor](https://developer.android.com/reference/android/media/MediaExtractor) and [MediaCodec](https://developer.android.com/reference/android/media/MediaCodec) or an equivalent proven native decode pipeline. MetadataRetriever is useful for previews/spike only; [timestamp selection is not guaranteed exact](https://developer.android.com/reference/android/media/MediaMetadataRetriever). Support rotation, variable frame rate, nonzero start timestamps, aspect ratio, and unsupported codec errors.
2. Decode incrementally, sample using actual presentation timestamps, cap **long edge**, convert one or two frames at a time, release buffers immediately. Start with equivalent 15 fps cadence; evaluate 10/7.5 fps or smaller resolution as reduced-quality alternatives. If sampling changes, convert event windows, phase windows and minimum frames to seconds and validate; do not reuse 8-frame events blindly. Keep a time map for click-to-seek.
3. Use same Pose Landmarker Lite task via [Google Android Pose guide](https://developers.google.com/edge/mediapipe/solutions/vision/pose_landmarker/android) and [official Compose sample](https://github.com/google-ai-edge/mediapipe-samples/tree/main/examples/pose_landmarker/android). VIDEO mode with increasing timestamps per session, reset between clips; compare CPU/GPU delegates on real hardware. Camera stream mode is separate.
4. Port NumPy calculations (visibility/NaNs, normalization, medians/spread, phase and event heuristics) into pure Kotlin functions tested against Python fixtures. Compare result timestamps and abstention, avoid misleading numeric confidence/stride claims. Do not infer unseen feet; do not show a grade.
5. Persist lightweight results and original video (private file, retention at seven days), replay/seek with existing Media3. Use a cancellable coroutine for in-screen processing; if user expects background completion choose [persistent work](https://developer.android.com/develop/background-work/background-tasks/persistent) and [long-running workers](https://developer.android.com/develop/background-work/background-tasks/persistent/how-to/long-running) with required notifications/OS restrictions; cancellation releases decoder/model and removes partial files. Never guarantee a background worker runs at an exact instant while the OS suspends the app.
6. Also refactor Python server's frame pipeline to streaming (separate testable change, not necessary to select mode). Measure equivalence before changing results. A 120s, 15fps clip entails 1800 inference calls: at a hypothetical 50 ms/call, pose alone costs 90s; 100 ms means 180s. These are arithmetic scenarios, not target latency measurements.

### Mirror and 3D

Do not move live camera frames to hosted backend in either mode. Reuse existing Android measurement spike; release camera on exit, gate supported garment categories/anchors, occlusion and latency on hardware. Keep 3D viewer local using compact GLB and approved template workflow; do not run heavy reconstruction or promise fit from mode selection. Separate model readiness for extraction, pose, mirror segmentation and 3D.

## 5. Windows: reuse before porting

First verify pinned Python + dependencies, FFmpeg and preloaded ONNX/task weights on Windows x64. [MediaPipe Python setup](https://developers.google.com/edge/mediapipe/solutions/setup_python) lists Windows support, which does not prove the exact pins/package can run on this Haswell CPU. Native local service avoids virtualization. Development can already start Uvicorn and use the default loopback URL.

For standalone distribution (user selects Local and does not manually start a server), preferred candidate is managed **per-user sidecar**:
- WinUI 3 launches an installed/bundled native Windows Python worker/API on loopback only, with per-install random token stored securely, health check + process identity, protocol version, conflict detection, shutdown/cancellation and restart; do not accept an unknown process on the default port. Use writable app data outside program files, never include server token in logs or command arguments. Defer LAN binding to an explicitly configured server setup.
- Bundle runtime, required DLLs and FFmpeg/ffprobe, model manifest, licenses/notices. [PyInstaller one-folder](https://pyinstaller.org/en/latest/operating-mode.html) is a distribution candidate; model files/hidden imports/executables must be included explicitly and tested on a clean machine. Prefer one-folder or separate signed installer/ZIP over a giant self-extracting EXE. Confirm binary and weight licences, FFmpeg build configuration and dependent libraries before distributing. No assumption that current release ZIP already includes it.
- Alternative native C# + [ONNX Runtime C#](https://onnxruntime.ai/docs/get-started/with-csharp) plus Media Foundation/verified local MediaPipe integration and SQLite. Simpler process lifecycle but greater rewrite and parity cost; revisit if sidecar is too large/fragile. CPU first; DirectML not assumed available/fast on HD 4400.
- Existing external local FastAPI is fallback **only if explicitly chosen by user** under connection mode, not silently marketed as standalone.

## 6. Proposed shared architecture

```text
First launch / Settings
  ├── Local -> device capability + offline model readiness
  │      ├ Android: native Room + private asset store + Kotlin/ORT/MediaPipe
  │      └ Windows: managed local worker + per-user SQLite/files
  └── Connect to server -> HTTPS URL + optional bearer token -> test/version
         └ Existing FastAPI + server SQLite/files/ML

Shared screen/viewmodel contracts
  GarmentRepository | LookRepository | RunwayRepository | JobHandle
  MediaAssetResolver | CapabilityProvider | ModeStore

Always device-local: Mirror camera pipeline + 3D viewer
```

Use common domain entities/result shapes, not shared Python source or direct HTTP on Android local path. Select repository/provider once for each session; a job captures its provider/mode at creation so switching cannot commit stale output into the new mode. Hosted and local data roots/ID namespaces are isolated. Never merge by ID alone. Define stable job phases queued/running/succeeded/failed/canceled; job cancellation must be honest and prevent late result resurrection. Hosted code currently synchronous: add job status/cancel with worker/cooperative boundaries if real cancellation is required. Do not pretend canceling the HTTP connection stops processing.

### Proposed onboarding UI (additional to existing Stitch inventory)

- **Choose mode**: Local vs Connect to server. Explain where photos/analysis live, disk/model needs, and offline limitations; no login.
- **Local setup/model readiness**: required and optional model packs, available space, download progress/cancel/retry, offline-ready indicator, feature capability/failure. Once verified, open normal Wardrobe; no silent server fallback or telemetry upload.
- **Hosted connection form**: base HTTPS URL, optional private-server token, Test connection, connection/capability error, save; public /healthz alone cannot prove authenticated access. Verify health + authenticated lightweight request (e.g. currently GET /garments with limit=1), then future capability/version endpoint. Handle 401/403, invalid certificate, timeout, incompatible API and no network; do not relax TLS for LAN releases. Tokenless is a local/private development option, not protection for publicly reachable servers.
- **Settings mode management**: current mode, server URL/test/change, model cache/storage usage, retention, export/import (future if not approved). Warn about data separation, pending jobs and mode-specific delete; switch only after explicit confirmation. Do not automatically transfer data. A user-configured hosted server is not automatic cloud sync; no accounts.
- Keep existing 51-frame inventory intact; these are **suggested** additional onboarding screens/states pending design review.

## 7. Privacy, storage, download and backup

- Local must mean no personal photo/video/landmark upload, including automatic fallbacks, crash attachments or analytics. Download models only from pinned allowed URLs, explicit setup, checksum verification, atomic install, size/free-space checks, offline preflight. Never import arbitrary executable model formats; ship validated ONNX/task artifacts, track model/task/pre/post version, source/licence/SHA256.
- [Android app files](https://developer.android.com/training/data-storage/app-specific) and [Room](https://developer.android.com/training/data-storage/room) enable local ownership; app uninstall typically removes private data. [Android Auto Backup](https://developer.android.com/identity/data/autobackup) may back up private files by default: audit existing manifest/backup rules; explicitly exclude garment images, clips, databases, tokens and model/cache paths from cloud backup and unwanted transfer on supported versions; verify on device. Offer deliberate encrypted export/import only after consent and design.
- On Windows keep data under per-user app data with normal OS protections; no system-wide shared wardrobe. A loopback sidecar still needs authentication due to other local processes. Restrict server bind; HTTPS for remote. Do not send token to redirected/different origin; redact logs; use Keystore/Windows Credential Locker. [Android network security guidance](https://developer.android.com/privacy-and-security/security-config). Auth token protects one personal data namespace, not identity or tenancy; access to public shared service is out of v1.
- Retain original clips/results for seven days; expiration hides immediately on open/read, cleanup at startup/periodic work with retries; abandoned jobs cleaned on restart. File and DB deletion must be consistent. Backup/export includes manifest of content, not service tokens; exclude expired clips. Existing Docker volume is persistence, not a backup; if needed consistent SQLite backup + asset manifest and restore test, not copying an actively written DB blindly.
- Existing model sizes in [deployment docs](../../DEPLOYMENT.md) are approximately 168 MB U2-Net, 169 MB cloth parser, 14 MB MobileNetV2, 5.6 MB Pose Lite: about 357 MB of model weights before runtime, segmentation/Mirror/3D assets, cache, workspace, originals and clips. Not APK/installed-size measurement; optional packs and exact measured storage required. Recheck sizes at pinned revisions and weight/data distribution rights separately from code licence.

## 8. Research experiments and acceptance gates

Use the same consented data and results contract in both modes. Retain raw JSON, model hashes, device/OS/ABI, delegates, threads, thermals and scripts; do not commit personal photos/video or weights without rights. Proposed success criteria below are **targets to approve and validate**, not measurements. Existing [product validation](../../blueprint/PRODUCT.md) remains authoritative until updated.

| Experiment | Baseline and variants | Evidence/gate |
|---|---|---|
| E1 — Android model compatibility | ORT full U2-Net/U2-NetP, cloth parser, exact MobileNet, CPU/XNNPACK; optional INT8 | Load all candidates, output shape/tensor parity, peak PSS, elapsed cold/warm, model disk/package size; reject incompatible or OOM. 24 consented flat/worn images across lighting and colors. |
| E2 — Wardrobe fidelity | Same photos/ground-truth masks; Python and Android local | IoU/boundary F1, alpha/anchor difference, category coverage/precision, manual repair rate. Compare original product targets (≥80% import success, ≥90% answered category precision), record per-mode results; no unverified parity claim. |
| E3 — Streaming runway | 15 fps equivalent, lower resolutions/cadences, 10/30/60/120 s portrait/landscape clips | Decode timestamp error, frame/pose coverage, p50/p95 time, peak PSS, thermals and battery; same output fixture/time map. Predeclare max acceptable processing times/heap budget for each phone after pilot. At minimum no OOM/ANR, cancellation works, result seek ≤0.5 s from reviewer mark, abstain on degraded views. |
| E4 — Windows sidecar | Native venv baseline, one-folder bundled candidate, optional C# comparison | Clean Windows 10 x64 laptop install, offline start after assets ready, health/auth, no admin dependency, safe shutdown, no leftover processes; cold start, RAM, disk, extraction/runway timings. |
| E5 — Local vs hosted | Same UI and workflow against personal server and local fixtures | Airplane mode after setup; import, looks, analysis, delete and restart without data network requests; test hosted invalid URL/auth/TLS, unreachable host and cancel. No silent fallback; switch leaves data intact and jobs scoped. |
| E6 — Data lifecycle | Source replacement, deletion, missing garments, expired clip, low disk, crash during job | No dangling references or partial artifacts after restart; verify no automatic media backups or uploads, private token storage, cleanup retry; optional export/restore tests. |
| E7 — Mirror / 3D regression | Both modes on each device | Existing [Mirror gates](../../blueprint/PLAN.md) and [3D research](../wardrobe/GARMENT-3D-PLAN.md) still apply; selection of Local must not bypass hardware limits. |

Run cold/warm at least three repeats per device and condition; do not call a desktop test a phone benchmark. Record explicitly blocked tests when devices aren't available. If a heavy local model fails, offer manual import or unsupported local analysis with an explicit option to configure server; never secretly upload input. Local mode is ready only for independently validated capabilities.

## 9. Implementation sequence (proposed, not a production merge)

1. Freeze API/domain DTOs, audit actual routes, design job/mode capability contracts and add fake providers to Android UI work. Preserve existing hosted path.
2. Android standalone storage/CRUD, model manager and flat-lay ORT proof; compare full and lightweight candidates. Add worn and classifier/anchors only when quality gates pass.
3. Refactor streaming runway in Python, build cross-platform fixtures; Kotlin media decoder/pose/numerical port, compare phase/event/abstention. Benchmark the expanding cross-device cohort and cancellation.
4. Implement mode chooser, hosted form and settings switch, secure storage, no-auto-upload policies and capability UI. Run offline and hosted integration tests.
5. Windows: first native Python/FFmpeg sidecar spike, then packaged lifecycle. UI uses same mode/provider concepts, existing HTTP client for sidecar and hosted. Benchmark target Windows 10 laptop offline.
6. Validate Mirror + 3D independently in both modes; release only capabilities whose gates pass. Export research measurements and update blueprint, API and UI inventory when approved. Preserve dual-client release policy; may ship supported modes incrementally, with clear limitations rather than claiming full standalone support prematurely.

## 10. Research conclusion

The strongest approach is **mode-aware native clients with an optional personal server**, not replacing the already useful Python backend or starting a second web backend on Android. Local Android is the difficult part: native inference, video memory, model size/rights, device performance, storage lifecycle and cancellation. Windows can reuse more Python with a managed loopback service, pending clean packaging tests. For this project, begin with the existing FastAPI and Android UI, build local providers alongside hosted, and prove standalone capabilities before declaring the mode fully offline. No requirement for logins, paid API, public multi-user service or cloud GPU.

## Source shortlist and reproducibility

- [Rembg implementation/models](https://github.com/danielgatis/rembg), [U-2-Net](https://github.com/xuebinqin/U-2-Net), [cloth segmentation](https://github.com/levindabhi/cloth-segmentation), [ORT Android example](https://github.com/microsoft/onnxruntime-inference-examples/tree/main/mobile/examples/image_classification/android), [Google MediaPipe Android pose example](https://github.com/google-ai-edge/mediapipe-samples/tree/main/examples/pose_landmarker/android) — reference code, not assets approved for redistribution. Pin versions and inspect exact licenses and preprocessing.
- [ORT mobile](https://onnxruntime.ai/docs/tutorials/mobile/), [ORT quantization](https://onnxruntime.ai/docs/performance/model-optimizations/quantization.html), [device usability checker](https://onnxruntime.ai/docs/tutorials/mobile/helpers/model-usability-checker.html), [Google NNAPI migration](https://developer.android.com/ndk/guides/neuralnetworks/migration-guide) — runtime candidates and hardware validation.
- [Pose Landmarker](https://developers.google.com/edge/mediapipe/solutions/vision/pose_landmarker/android), [Image Segmenter](https://developers.google.com/edge/mediapipe/solutions/vision/image_segmenter), [MediaExtractor](https://developer.android.com/reference/android/media/MediaExtractor), [MediaMetadataRetriever](https://developer.android.com/reference/android/media/MediaMetadataRetriever) — streaming and model capabilities.
- [Room](https://developer.android.com/training/data-storage/room), [app files](https://developer.android.com/training/data-storage/app-specific), [Auto Backup](https://developer.android.com/identity/data/autobackup), [background work](https://developer.android.com/develop/background-work/background-tasks/persistent), [network security](https://developer.android.com/privacy-and-security/security-config) — device storage, privacy, job behavior.
- [MediaPipe Python Windows](https://developers.google.com/edge/mediapipe/solutions/setup_python), [PyInstaller packaging](https://pyinstaller.org/en/latest/operating-mode.html), [ORT C#](https://onnxruntime.ai/docs/get-started/with-csharp) — Windows feasibility candidates.
- [Application size and runtime optimisation](APPLICATION-SIZE-OPTIMIZATION.md) — measured Windows runtime and installer footprint, dependency attribution, cutout model alternatives and the runway frame-retention measurement that this document's frame-size arithmetic only estimated.
- [Chaquopy](https://github.com/chaquo/chaquopy) is an alternative Android Python bridge, but native package wheels/FFmpeg/MediaPipe compatibility and lifecycle require separate proof; not recommended as the first approach.

Reproduce code audit at the pinned Fashyy commit; inspect `backend/app/runway/analyze.py` and `ingest.py` for the frame retention/size calculation. Run E1–E7 with a pinned manifest and actual devices. Source review and arithmetic do not establish product performance.
