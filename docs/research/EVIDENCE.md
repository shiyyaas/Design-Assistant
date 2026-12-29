# Evidence index

[All research](README.md)

Every claim in this library is one of four kinds. This page records which, so a
reader can tell a measurement from an illustration. It is the companion to
[Results](../RESULTS.md), which reports the end-to-end figures.

| Kind | Meaning |
| --- | --- |
| **Measured** | Recorded from a run on the stated data or hardware, with the command kept. |
| **Simulated** | Produced by a model or synthetic input. Useful for comparing policies; not evidence of device performance. |
| **Arithmetic** | Derived from stated dimensions and rates. |
| **Source review** | Taken from a paper, vendor document, repository or product description. Not reproduced here. |

A study can contain more than one kind. The table lists the artefact that carries
the claim, not the whole document.

## Problem

| Artefact | What it supports | Kind | Run on / input | Reproduce | Reported in |
| --- | --- | --- | --- | --- | --- |
| Problem evidence | Wardrobe under-use is large; privacy and intrusiveness are first-order barriers to try-on; retail try-on reduces returns but measures fit tools, not live mirrors | Source review | Published surveys and field experiments, 2012–2026 | — | [PROBLEM-EVIDENCE](shared/PROBLEM-EVIDENCE.md) |

## Mirror

| Artefact | What it supports | Kind | Run on / input | Reproduce | Reported in |
| --- | --- | --- | --- | --- | --- |
| Resolution comparison | 500 px analysis width keeps mask agreement and saves time on one still | Measured | MediaPipe 1.4.0, Python 3.12, AMD EPYC 9V74, one 1000×667 still, 20 timed calls | Inline snippet | [TRACKING](mirror/TRACKING.md#measured-resolution-experiment) |
| Mesh density test | A finer grid reduces sampled error but can reproduce an invalid warp more precisely | Simulated | Archived JS solver, synthetic torso, 15 input cases | Inline snippet, commit `4ce1152` | [DEFORMATION](mirror/DEFORMATION.md#experiment--when-does-a-finer-mesh-help) |
| Compositing check | The archived renderer painted the old shirt over the replacement | Simulated | Canvas-compatible Node test, flat label regions | `experiments/composite.cjs` | [OCCLUSION](mirror/OCCLUSION.md#finding-1--the-archived-renderer-covered-the-replacement-shirt) |
| Mask-shift sensitivity | A stale mask exposes clothing pixels that are now skin or hair | Simulated | One predicted mask, translated 5–40 px | `experiments/mask.py` | [OCCLUSION](mirror/OCCLUSION.md#finding-2--a-correct-mask-from-the-wrong-instant-still-paints-skin) |
| Lighting estimators | Direct transfer is exact on a plain synthetic surface and worse on a printed one | Simulated | 256-sample strip, no specular, noise or real folds | `experiments/lighting.py` | [OCCLUSION](mirror/OCCLUSION.md#finding-3--the-old-print-can-masquerade-as-a-shadow) |
| Garment input preparation | RGB conversion drops alpha; stretching changes width-to-height by 12.35% | Measured | Repository fixture, Pillow | `experiments/tryon_inputs.py` | [GENERATIVE](mirror/GENERATIVE.md#input-experiment--distortion-before-inference) |
| Streaming try-on figures | Published latency and throughput of WearAct, LiveVVT and Mobile-VTON | Source review | Authors' reported results | — | [GENERATIVE](mirror/GENERATIVE.md#streaming-evidence--read-the-timer-before-the-headline) |
| Inference queue policies | A replaceable waiting frame keeps result age low under overload | Simulated | 600 frames at 30 Hz; 22 and 45 ms service times are invented | `experiments/android_queue.py` | [ANDROID-GPU](mirror/ANDROID-GPU.md#experiment-a--what-should-happen-when-inference-falls-behind) |
| Mask upload alignment | `GL_UNPACK_ALIGNMENT = 4` corrupts 6 of 21 bytes of a 7-wide mask | Measured | Offscreen GLES 3.2 on Mesa llvmpipe, synthetic 7×3 map | `experiments/android_mask.py` | [ANDROID-GPU](mirror/ANDROID-GPU.md#experiment-b--a-six-pixel-error-in-a-21-pixel-mask) |
| Display-age policies | The slower policy gains completions while showing older results | Simulated | 600 captures at 30 Hz; 22, 45 and 65 ms work times are invented | `experiments/windows_display.py` | [WINDOWS-GPU](mirror/WINDOWS-GPU.md#experiment-a--measure-the-result-that-is-still-on-screen) |
| Row pitch and DPI | Reading a padded row at 7 bytes misclassifies 7 of 21 pixels; scale errors reach 628.6 px | Arithmetic | Synthetic 7×3 map, 1280×720 → 800×600 panel | `experiments/windows_layout.py` | [WINDOWS-GPU](mirror/WINDOWS-GPU.md#experiment-b--why-a-correctly-tracked-collar-can-move) |
| CPU pipeline cost | Pose + segmentation median 139.2 ms; zero pairs met 33.33 ms | Measured | AMD EPYC 9V74, 2-CPU quota, MediaPipe 1.4.0, 100 pairs | `experiments/performance_cpu.py` | [PERFORMANCE](mirror/PERFORMANCE.md#experiment-a--repeated-video-input) |
| Trace scoring | A frozen or hidden overlay is detectable from tick-level timestamps | Simulated | 600 ticks at 60 Hz | `experiments/performance_trace.py` | [PERFORMANCE](mirror/PERFORMANCE.md#experiment-b--when-good-timing-hides-a-broken-mirror) |
| Platform capability tables | Front-camera pose, segmentation and depth availability | Source review | Apple, Google and Android documentation; practitioner measurements | — | [NATIVE-MIRROR](mirror/NATIVE-MIRROR.md) |

## Wardrobe

| Artefact | What it supports | Kind | Run on / input | Reproduce | Reported in |
| --- | --- | --- | --- | --- | --- |
| Reference app review | An outfit import flow that keeps source crops for review | Source review | Code and workflow at commit `75352bb` | — | [WARDROBE](wardrobe/WARDROBE.md) |
| Five-app comparison | Fifteen screens and five interaction patterns to test | Source review | 45 US App Store screenshots, 50 review entries per app | — | [WARDROBE-APPS](wardrobe/WARDROBE-APPS.md) |
| Cloth-seg palette | `cc="full"` keeps only class 3; `attire` keeps 1, 2 and 3 | Code inspection | rembg 2.0.93 | Inline snippet | [EXTRACTION](wardrobe/EXTRACTION.md) |
| Skin-removal guard | A 36% skin-toned stripe is kept; 35% is removed | Simulated | 15 synthetic swatches | Inline snippet | [EXTRACTION](wardrobe/EXTRACTION.md#the-cleanup-step-can-erase-actual-fabric) |
| Keyword map | Index 264 (corgi) and 474 (cardigan) both map to Tops | Measured on label list; scores simulated | 1,000 ImageNet labels | Inline snippet | [CLASSIFICATION](wardrobe/CLASSIFICATION.md#two-checks-on-the-existing-classifier) |
| Background sensitivity | The top ImageNet class changes with the backdrop; all three abstain | Measured | Repository fixture, MobileNetV2 | Inline snippet | [CLASSIFICATION](wardrobe/CLASSIFICATION.md#2-the-background-changes-the-top-prediction) |
| Duplicate features | A solid blue fill can outrank an unchanged garment on a new background | Measured | Repository fixture, seven variants | Inline snippet | [DUPLICATES](wardrobe/DUPLICATES.md#experiment--colour-versus-background) |
| Outfit selection | Pins and availability change the winner; the unrestricted pick breaks the brief | Simulated | 3 × 3 × 4 synthetic wardrobe | Inline snippet | [OUTFITS](wardrobe/OUTFITS.md#reproducible-check--when-preference-overrides-the-brief) |
| Deletion failure | A file-removal error leaves two files and a 404 on retry | Measured under injected fault | Temporary database, patched `Path.unlink` | Inline snippet | [STORAGE](wardrobe/STORAGE.md#finding-1--a-failed-deletion-can-leave-files-behind) |
| Sync bookkeeping | Revision checks reject a stale edit and cleanup survives a reopen | Simulated | Local SQLite revision model | Inline snippet | [STORAGE](wardrobe/STORAGE.md#finding-2--stale-edits-and-cleanup-retries) |
| 3D garment viewer approach | Template viewer versus reconstruction; interactive GLB renderers; unseen surfaces remain inferred | Source review | Vendor docs, reconstruction papers, repository contract | Source links and proposed G0–G3 | [GARMENT-3D](wardrobe/GARMENT-3D.md) |
| Texture residency estimate | 1024² RGBA8 with mipmaps ~5.33 MiB; 2048² ~21.33 MiB, before renderer overhead | Arithmetic | Calculated from texture dimensions | Inline Python snippet | [GARMENT-3D](wardrobe/GARMENT-3D.md#6-resource-budget-arithmetic-not-device-measurements) |

## Runway

| Artefact | What it supports | Kind | Run on / input | Reproduce | Reported in |
| --- | --- | --- | --- | --- | --- |
| Literature and norms | Five gait clusters; leg crossing declined; trunk obliquity 3.3° | Source review | 42 cited sources, including Kobayashi et al. 2024 | — | [WALK-RESEARCH](runway/WALK-RESEARCH.md) |
| Analyzer on stock clips | Turn detection at 16.7 s; abstention at 0.497 visibility | Measured | Three Mixkit clips, MediaPipe | `scripts/measure.py`, `POST /runway/analyze` | [RESULTS §Runway](../RESULTS.md#runway-analyzer) |
| Category suggestion | 3 of 8 answered, all three correct, 5 abstained | Measured | 8 synthetic pairs from `flatlay-to-model-pairs` | `scripts/evaluate_category.py` | [RESULTS §Category](../RESULTS.md#category-suggestion) |
| TPS and DTW checks | Identity solves exactly; DTW recovers a 0.25 offset | Measured ad hoc | Not committed | No script in the repository | [RESULTS §Numerical](../RESULTS.md#numerical-checks) |

## Known gaps

These are the claims the library does **not** yet support. They are listed so the
report can name them rather than let a reader infer them.

- **No primary user research.** Secondary evidence is collected in
  [PROBLEM-EVIDENCE.md](shared/PROBLEM-EVIDENCE.md); interviews and task sessions
  with models and coaches are still needed. The App Store review is also
  secondary evidence.
- **No mirror device trace.** Every mirror performance number is a CPU
  measurement, a simulation or a third party's figure. None was measured on the
  target phone or laptop.
- **Uncommitted numerical checks.** The TPS and DTW figures in
  `RESULTS.md` were produced ad hoc; the repository has no test or script for
  them. The backend suite covers feature geometry, not alignment.
- **Small evaluation sets.** Category accuracy rests on eight synthetic items;
  runway events have not been compared with instructor annotations.
- **Provisional thresholds.** The event thresholds in
  `backend/app/runway/analyze.py` are uncalibrated except for `lean` and `sway`.

The backend suite currently contains 24 tests; all pass.

## Local / hosted mode research

| Artefact | What it supports | Kind | Run on / input | Reproduce | Reported in |
| --- | --- | --- | --- | --- | --- |
| Existing service and native client audit | Local PC/hosted API works as architectural baseline; standalone Android port and managed Windows service pending | Source review | Fashyy commit `68b552d`; upstream runtime docs | Inspect linked source and run E1–E7 | [LOCAL-HOSTED-MODES](shared/LOCAL-HOSTED-MODES.md) |
| Frame storage calculation | Current 15 fps, 120 s frame materialization can retain 2.61 GiB landscape or 8.24 GiB portrait RGB bytes; not process memory measurement | Arithmetic | 1,800 RGB frames at 960×540 / 960×1706 | width × height × 3 × 1800 / 2^30 | [Runway portability risk](shared/LOCAL-HOSTED-MODES.md#runway--most-critical-portability-risk) |
| Android local challenge protocol | Model checkpoints vs download sizes; bounded memory, sampling cost, thermal and ABI/page-size compatibility | Source review + arithmetic | Upstream vendor docs and repository code only | [C1–C8](shared/ANDROID-LOCAL-CHALLENGES.md#8-proposed-research-test-matrix), no device runs | [ANDROID-LOCAL-CHALLENGES](shared/ANDROID-LOCAL-CHALLENGES.md) |
| Existing local solutions comparison | Comparable implementations and vendor/research limitations; external model weight, timing and memory figures are not Fashyy benchmarks | Source review | Public docs, repositories, store listings and academic papers; 27 Dec 2026 | [Shortlist and source links](shared/EXISTING-LOCAL-SOLUTIONS.md#5-implementation-shortlist-and-follow-up-experiments); C1–C8 pending | [EXISTING-LOCAL-SOLUTIONS](shared/EXISTING-LOCAL-SOLUTIONS.md) |

## Windows Tauri migration research

| Artefact | What it supports | Kind | Run on / input | Reproduce | Reported in |
| --- | --- | --- | --- | --- | --- |
| Tauri migration scoping | Tauri React/Vite, WebView2, custom chrome, sidecars and scoped capabilities are documented candidates; existing Fashyy algorithm and mode research reused | Source review + proposed plan (no device measurements) | Fashyy commit `cb9e944`, upstream Tauri/Microsoft/Google/Three.js documentation and candidate repositories | Linked sources and T0–T8 experiment plan; all runtime gates pending | [TAURI-MIGRATION-PLAN](shared/TAURI-MIGRATION-PLAN.md) |
| Tauri browser research spike | Build, nine sample garments, both themes at four viewports, synthetic GLB/video/camera teardown; no native Windows performance claims | Browser test + synthetic fixture | Linux Chromium 158.0.8127.0; fake camera, software GL | [Experiment README](../../experiments/desktop-tauri/README.md), [raw results](../../experiments/desktop-tauri/browser-results.json) | [TAURI-MIGRATION-FINDINGS](shared/TAURI-MIGRATION-FINDINGS.md) |
| Legacy dataset checker | Four copy-fixture tests; no real migration or credential reads | Synthetic test and source audit | Python on Linux | `npm test` in experiment | [TAURI-MIGRATION-FINDINGS](shared/TAURI-MIGRATION-FINDINGS.md) |

## Application size and runtime

| Artefact | What it supports | Kind | Run on / input | Reproduce | Reported in |
| --- | --- | --- | --- | --- | --- |
| Worker runtime audit | 1022.3 MB unpacked runtime: 778.0 MB `site-packages`, 210.8 MB FFmpeg, 12.4 MB DLLs; per-directory and per-file breakdown | Measured | `windows-latest`, Python 3.13.18, runtime built by `pack-worker.ps1` | `experiments/size/audit_tree.py`, `size-windows-audit` artifact | [APPLICATION-SIZE-OPTIMIZATION](shared/APPLICATION-SIZE-OPTIMIZATION.md#22-the-windows-worker-runtime) |
| Release artifact sizes | 249.0 MiB installer, 379.0 MiB portable ZIP, 4.11:1 compression of the runtime | Measured | Release run 52522530673, downloaded artifact | Download `fashyy-windows` artifact | [APPLICATION-SIZE-OPTIMIZATION](shared/APPLICATION-SIZE-OPTIMIZATION.md#21-release-artifacts) |
| Distribution and import audit | 46 of 60 distributions imported, 1055 MB of 1112 MB; no meaningful dead weight | Measured | `ubuntu-latest`, flat cutout + category + anchors + runway on the 18 s fixture | `experiments/size/deps_audit.py`, `size-python-audit` artifact | [APPLICATION-SIZE-OPTIMIZATION](shared/APPLICATION-SIZE-OPTIMIZATION.md#31-nothing-is-dead-weight) |
| Dependency removal sweep | Every group except `sounddevice`/`sentencepiece` breaks the pipeline at import; `matplotlib` and `pymatting` are transitive requirements of MediaPipe and Rembg | Measured | `ubuntu-latest`, cumulative removals from a `pip --target` install | `experiments/size/variants.py`, `size-variants` artifact | [APPLICATION-SIZE-OPTIMIZATION](shared/APPLICATION-SIZE-OPTIMIZATION.md#32-removing-a-group-at-a-time) |
| Headless OpenCV and Rembg-free environments | Headless OpenCV saves 140.1 MB with the full pipeline passing; removing the Rembg chain saves 525.6 MB with category, anchors and runway still passing (cutout skipped) | Measured | `ubuntu-latest`, Python 3.13 venv | `experiments/size/variants.py --python`, `size-venv-variants` artifact | [APPLICATION-SIZE-OPTIMIZATION](shared/APPLICATION-SIZE-OPTIMIZATION.md#33-what-a-swap-not-a-removal-buys) |
| Cutout model comparison | `u2netp` 4.4 MB, 2.3× faster, IoU 0.99 against `u2net`; INT8 dynamic 42.2 MB but 3.1× slower; `u2net_human_seg` unusable for flat-lay | Measured | `ubuntu-latest`, two fixtures, warm calls | `experiments/size/models_bench.py`, `models.*` | [APPLICATION-SIZE-OPTIMIZATION](shared/APPLICATION-SIZE-OPTIMIZATION.md#4-model-weights-measured-alternatives) |
| Worker startup and memory | Handshake 0.85 s, 302 MiB idle, first cutout 2.75 s, warm 0.34 s, 1803 MiB peak on an 18 s clip | Measured | `ubuntu-latest`, worker started as the app starts it | `experiments/size/worker_bench.py`, `worker.*` | [APPLICATION-SIZE-OPTIMIZATION](shared/APPLICATION-SIZE-OPTIMIZATION.md#51-startup-and-the-first-photo) |
| Frame retention | Listing frames peaks at 704 MiB against 308 MiB streamed, at equal wall time; 2.80 GB of buffers for a 120 s clip | Measured | `ubuntu-latest`, 18 s fixture, 270 frames, separate processes | `experiments/size/runway_memory.py`, `runway-memory.*` | [APPLICATION-SIZE-OPTIMIZATION](shared/APPLICATION-SIZE-OPTIMIZATION.md#52-frame-retention-is-the-memory-problem) |
| Decoder comparison | OpenCV decodes the fixture in 0.20 s against 0.23 s for the FFmpeg CLI; sequences differ by 3.01/255 because the sampling grid changes | Measured | `ubuntu-latest`, h264 960×540 24 fps 18 s fixture | `experiments/size/media_probe.py`, `media.*` | [APPLICATION-SIZE-OPTIMIZATION](shared/APPLICATION-SIZE-OPTIMIZATION.md#53-decoding-ffmpeg-cli-versus-opencv) |
| LGPL shared FFmpeg | The needed LGPL set is 151.3 MB against 210.8 MB of static GPLv3 binaries; gyan.dev states all its builds are GPLv3 | Measured + source review | BtbN `ffmpeg-n9.1-latest-win64-lgpl-shared-9.1.zip`, extracted locally | `ls -l` on the extracted `bin/` | [APPLICATION-SIZE-OPTIMIZATION](shared/APPLICATION-SIZE-OPTIMIZATION.md#7-licensing) |
| Comparable product delivery | Ollama, Jan, Upscayl and ComfyUI all keep the engine in the installer and fetch models afterwards | Source review | Vendor docs, changelogs and release listings, 29 Dec 2026 | Linked sources | [APPLICATION-SIZE-OPTIMIZATION](shared/APPLICATION-SIZE-OPTIMIZATION.md#b-split-delivery) |
| Packaging tool behaviour | PyInstaller `--onefile` unpacks per launch (35.4 s against 0.21 s); Nuitka standalone folders are larger than PyInstaller `--onedir` | Source review | Third-party benchmark on macOS, Python 3.13 | Linked benchmark | [APPLICATION-SIZE-OPTIMIZATION](shared/APPLICATION-SIZE-OPTIMIZATION.md#d-repackaging) |
| Trimmed-runtime projection | Windows savings for headless OpenCV and the Rembg-free cutout, and the resulting installer estimate | Arithmetic | Measured per-package sizes from the Windows audit | Sum of the `site-packages` table | [APPLICATION-SIZE-OPTIMIZATION](shared/APPLICATION-SIZE-OPTIMIZATION.md#8-recommendation) |
