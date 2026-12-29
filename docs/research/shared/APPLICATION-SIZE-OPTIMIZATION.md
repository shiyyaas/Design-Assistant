# Application size and runtime optimisation

**Date:** 29 December 2026. **Baseline:** main at `9bf37fb`. **Decision:** no change to the shipping architecture. This study measures where the bytes and the memory go, tests the cheap options, and ranks the expensive ones behind explicit gates.

The Windows app ships a 249 MB installer, a 379 MB portable ZIP and a 1022 MB worker runtime, and the worker peaks at 1.8 GB of resident memory on an 18-second clip. Those four numbers are the subject of this study. Nothing here replaces the working Local-mode design; the options are ordered so that the cheapest and safest can be adopted one at a time.

## Summary

| Question | Answer | Kind |
| --- | --- | --- |
| How big is the download? | 249.0 MiB installer (379.0 MiB portable ZIP), plus 355.0 MiB of model weights the app fetches when Local mode is set up | Measured |
| What fills the worker runtime? | `site-packages` 778.0 MB of 1022.3 MB, plus FFmpeg 210.8 MB | Measured |
| Is the dependency set padded with unused packages? | No. 46 of 60 distributions are imported, and they are 95% of the installed bytes | Measured |
| Can dependencies simply be removed? | Almost none. Every group except `sounddevice`/`sentencepiece` breaks the pipeline at import time | Measured |
| Is there a smaller cutout model? | Yes: `u2netp` is 4.4 MB instead of 167.8 MB, 2.3× faster, mask IoU 0.99 on both fixtures | Measured |
| Is INT8 quantisation worth it? | No, not on CPU here: 42.2 MB but 3.1× slower than the float model | Measured |
| What dominates runtime memory? | The sampled frame list in `analyze._series_for`: 704 MiB peak, 308 MiB if streamed | Measured |
| Biggest single removable component? | The Rembg import chain (`llvmlite`, `numba`, `scipy`, `scikit-image`, …): about 318 MB on Windows, 526 MB on Linux | Measured (Linux), Arithmetic (Windows) |

## 1. What was measured

All runs are on GitHub-hosted runners (`ubuntu-latest`, `windows-latest`, Python 3.13.18), not on a user's machine. Every number below comes from [the `size-research` workflow](../../../.github/workflows/size-research.yml), which uploads its JSON and Markdown output as artifacts.

| Experiment | Script | Platform | Artifact |
| --- | --- | --- | --- |
| Tree audit of the worker runtime | [`audit_tree.py`](../../../experiments/size/audit_tree.py) | Windows | `windows-worker.*`, `windows-site-packages.*` |
| Distribution sizes and import tracing | [`deps_audit.py`](../../../experiments/size/deps_audit.py) | Linux | `deps.*` |
| Remove one dependency group at a time | [`variants.py`](../../../experiments/size/variants.py) | Linux | `variants.*`, `venv-*` |
| Cutout model comparison | [`models_bench.py`](../../../experiments/size/models_bench.py) | Linux | `models.*` |
| Worker startup, requests and memory | [`worker_bench.py`](../../../experiments/size/worker_bench.py) | Linux | `worker.*` |
| Frame retention in the runway step | [`runway_memory.py`](../../../experiments/size/runway_memory.py) | Linux | `runway-memory.*` |
| FFmpeg CLI versus the OpenCV decoder | [`media_probe.py`](../../../experiments/size/media_probe.py) | Linux | `media.*` |

Two caveats apply throughout. The Windows runtime is measured by building it with `pack-worker.ps1`, so it reflects the shipped layout; the dependency and pipeline experiments run on Linux because the backend's behaviour is the same there and the runner is cheaper. Linux and Windows package sizes differ (OpenCV 314.7 MB versus 161.5 MB, for example), so the two are never added together.

## 2. The shipped footprint

### 2.1 Release artifacts

From release run 52522530673 (version `0.0.0-dev.25`), downloaded and measured:

| Artifact | Bytes | MiB |
| --- | ---: | ---: |
| `Fashyy-Setup-x64.exe` (NSIS installer) | 261,052,385 | 249.0 |
| `Fashyy-Windows-x64.zip` (portable) | 397,397,620 | 379.0 |
| Workflow artifact holding both | 624 MB | — |

The installer is the whole worker runtime compressed, roughly 4.1:1. The portable ZIP is larger because it is not as tightly compressed. The model weights are in neither: the app fetches them the first time Local mode is set up (`setupModels` in [`app.tsx`](../../../apps/desktop-tauri/src/app.tsx) calls the worker's `--install-models`, tracked by [`readiness.py`](../../../backend/app/readiness.py)).

### 2.2 The Windows worker runtime

| Part | MB |
| --- | ---: |
| `Lib/` | 792.9 |
| — of which `Lib/site-packages/` | 778.0 |
| `ffmpeg.exe` | 105.5 |
| `ffprobe.exe` | 105.3 |
| `DLLs/` | 12.4 |
| `python313.dll` | 5.9 |
| Interpreter and runtime DLLs | 0.6 |
| **Total** | **1022.3** |

The largest single files are `llvmlite.dll` (114.8 MB), `cv2.pyd` (111.6 MB), `ffmpeg.exe` (105.5 MB), `ffprobe.exe` (105.3 MB), `libmediapipe.dll` (68.9 MB), `opencv_videoio_ffmpeg510_64.dll` (39.3 MB) and the two ONNX Runtime libraries (44.0 MB together).

By directory inside `site-packages`:

| Directory | MB | Used by |
| --- | ---: | --- |
| `cv2/` | 161.5 | Rembg and MediaPipe image I/O |
| `llvmlite/` | 116.2 | Numba, which PyMatting imports for alpha matting |
| `scipy/` + `scipy.libs/` | 127.8 | scikit-image filters inside Rembg |
| `mediapipe/` | 90.3 | Pose landmarker |
| `onnxruntime/` | 52.2 | Cutout, worn cutout, category |
| `numpy/` + `numpy.libs/` | 51.1 | Everything |
| `matplotlib/` | 30.3 | Imported by MediaPipe's Python layer |
| `numba/` | 26.1 | PyMatting |
| `skimage/` | 23.1 | Rembg post-processing |
| `fontTools/` | 19.0 | matplotlib |
| `PIL/` | 15.4 | Upload decoding, cutout output |
| `networkx/` | 15.2 | scikit-image |
| Everything else | 49.8 | FastAPI, Pydantic, Rembg itself, PyMatting |

### 2.3 Model weights

Reported by `python -m app.worker --install-models`, the same files the app downloads:

| Model | Bytes | MiB | Used for |
| --- | ---: | ---: | --- |
| `u2net.onnx` | 175,997,641 | 167.8 | Flat-lay cutout |
| `u2net_cloth_seg.onnx` | 176,194,565 | 168.0 | Worn cutout |
| `mobilenetv2-7.onnx` | 14,246,826 | 13.6 | Category suggestion |
| `pose_landmarker_lite.task` | 5,777,746 | 5.5 | Runway pose |
| `imagenet_classes.txt` | 10,472 | 0.01 | Category labels |
| **Total** | **372,227,250** | **355.0** | |

### 2.4 Frontend assets

`apps/desktop-tauri/public` is 2.0 MB: fonts 1.4 MB, fixtures 0.5 MB, garment images 0.1 MB. The JavaScript bundle is 346.80 kB minified (113.43 kB gzip) for the main entry and 647.32 kB (160.67 kB gzip) for the separately loaded 3D viewer, as recorded in [TAURI-MIGRATION-FINDINGS](TAURI-MIGRATION-FINDINGS.md). The frontend is not where the size is.

## 3. Where the dependency bytes go

### 3.1 Nothing is dead weight

Installed into a clean environment on Linux: 60 distributions, 1112 MB. After running the real pipeline — flat cutout, category suggestion, anchors, runway analysis of the 18-second fixture — **46 distributions had been imported, and those are 1055 MB of the 1112 MB.** The unimported remainder is `onnx` (installed only for the quantisation test), `networkx`, `pip`, `tifffile`, `imageio`, `protobuf` and `ml_dtypes`.

That result is the most important negative finding in this study. Trimming "unused" packages is not available as an optimisation: 95% of the installed bytes are on the import path of code that runs.

### 3.2 Removing a group at a time

`variants.py` copies the environment, deletes one group, and reruns the real pipeline in a fresh interpreter. Removals accumulate down the table.

| Removed | Size MB | Saved MB | Pipeline |
| --- | ---: | ---: | --- |
| — (baseline) | 1081.8 | — | pass, cutout 0.90 s, runway 4.85 s |
| `sounddevice`, `sentencepiece` | 1084.5 | −2.7 | pass |
| `matplotlib` | 1050.8 | 33.7 | fail: `No module named 'matplotlib'` |
| `scikit-image`, `networkx` | 1005.0 | 45.8 | fail: `No module named 'skimage'` |
| `pymatting`, `numba`, `llvmlite` | 800.7 | 204.3 | fail: `No module named 'pymatting'` |
| `scipy` | 668.9 | 131.9 | fail (same import error) |
| `Pillow` | 626.4 | 6.7 | fail: `No module named 'PIL'` |
| `numpy` | 564.7 | 61.6 | fail |
| `mediapipe` | 445.3 | 119.4 | fail |
| `onnxruntime` | 369.1 | 76.2 | fail |

`matplotlib` is required because MediaPipe's Python layer imports it, which is why it survived the earlier pack trim; `pymatting` is required because `import rembg` imports it, even though the app never calls alpha matting. Both are transitive costs of using these libraries as wholes.

The one passing removal is worth nothing: `sounddevice` and `sentencepiece` are already excluded by `pack-worker.ps1`, and the −2.7 MB row is bytecode noise.

### 3.3 What a swap, not a removal, buys

Two options cannot be expressed as deletions because they change a dependency. Both were measured in a virtual environment:

| Environment | site-packages MB | Pipeline | Cutout s | Runway s |
| --- | ---: | --- | ---: | ---: |
| Full requirements | 1092.0 | pass | 1.12 | 5.21 |
| `opencv-python-headless` instead of `opencv-contrib-python` | 951.9 | pass | 1.17 | 4.29 |
| …then the whole Rembg chain uninstalled, cutout skipped | 566.4 | pass (category + runway) | — | 4.38 |

- **Headless OpenCV saves 140.1 MB on Linux** with no behaviour change: the probe still cuts out, classifies, suggests six anchors and analyses the clip. The GUI and `contrib` modules are not used by the worker. A Windows measurement is still needed before quoting a number there.
- **Removing the Rembg chain saves 525.6 MB on Linux** (48% of the environment). Category, anchors and runway still pass; the cutout itself was skipped, so this is a measurement of the *rest* of the app, not proof that a replacement cutout works. See option C3.

## 4. Model weights: measured alternatives

`models_bench.py` runs each Rembg session on two fixtures — the repository's flat-lay PNG and a worn-garment photo — times cold and warm calls, and compares the alpha mask with `u2net` by IoU.

| Model | MB | Warm s | IoU (flat) | IoU (worn) | Mean alpha difference |
| --- | ---: | ---: | ---: | ---: | ---: |
| `u2net` | 167.8 | 0.263 | 1.000 | 1.000 | 0.000 |
| `u2netp` | 4.4 | 0.112 | 0.990 | 0.988 | 0.004 |
| `silueta` | 42.1 | 0.309 | 0.988 | 0.983 | 0.005 |
| `isnet-general-use` | 170.4 | 0.704 | 0.990 | 0.972 | 0.007 |
| `u2net_human_seg` | 167.8 | 0.262 | 0.000 | 0.973 | 0.352 |
| `u2net` INT8 dynamic | 42.2 | 0.808 | 0.989 | 0.982 | 0.005 |

Three conclusions:

1. **`u2netp` is the standout.** 4.4 MB instead of 167.8 MB — a 163 MB saving on the download — 2.3× faster, and IoU 0.99 on both fixtures. Rembg's own documentation warns that `u2net`/`u2netp`/`silueta` give "firmer, blockier edges" than the newer models, so the gate is a visual review on real garments, not the IoU alone.
2. **INT8 dynamic quantisation is a loss here.** Four times smaller, but 3.1× slower on this CPU: ONNX Runtime's dynamic-quantised path does not pay off for a U-shaped convolutional encoder of this size without static calibration. Rejecting it is cheaper than tuning it.
3. **`u2net_human_seg` is the wrong model for flat-lay**, as expected (IoU 0.0001 — it segments a person). It is not an alternative for the flat path.

## 5. Runtime

### 5.1 Startup and the first photo

`worker_bench.py` starts the worker exactly as the desktop app does and drives it over HTTP with the handshake token:

| Stage | Result |
| --- | ---: |
| Start to ready line | 0.85 s |
| Resident memory after handshake | 302 MiB |
| `GET /models` | 0.02 s |
| First cutout (loads `u2net`) | 2.75 s |
| Warm cutout | 0.34 s |
| Runway analysis, 18 s clip, 270 frames | 2.64 s |
| Resident memory after cutout | 939 MiB |
| Peak resident memory | 1803 MiB |
| Data directory after the run | 187 MiB |

Two things follow. The worker holds 302 MiB before it does any work, because `app.main` imports Rembg and ONNX Runtime at start; deferring those imports until the first request would cut both the handshake time and the idle footprint. And the first cutout costs 2.4 s more than a warm one, so a first-run "prepare" step that loads the model is worth its latency.

### 5.2 Frame retention is the memory problem

`analyze._series_for` does `frames = list(sample_frames(path, info))` before pose extraction, so every sampled frame is resident at once. `runway_memory.py` runs the same clip twice in separate processes:

| Pattern | Frames | Peak RSS | Wall time |
| --- | ---: | ---: | ---: |
| List, as today | 270 | 704 MiB | 4.37 s |
| Generator into `extract()` | 270 | 308 MiB | 4.40 s |

Streaming saves **396 MiB on an 18-second clip at no measurable cost in time**. The arithmetic for the 120-second maximum in `ingest.MAX_DURATION_S` is 120 × 15 × 1,555,200 B = 2.80 GB of frame buffers alone, before MediaPipe's per-frame copies — on top of the 1.8 GB peak already observed. This is the highest-value, lowest-risk change in the study: `landmarks.extract` already accepts any iterable, so the change is to pass the generator and collect timestamps alongside it.

### 5.3 Decoding: FFmpeg CLI versus OpenCV

`ingest.py` shells out to `ffprobe` and streams raw frames from `ffmpeg` at 15 fps. Those two binaries are 210.8 MB of the runtime. `media_probe.py` compares that path with `cv2.VideoCapture` on the fixture (h264, 960×540, 24 fps, 18 s):

| | FFmpeg CLI | OpenCV |
| --- | ---: | ---: |
| Metadata | duration, fps, size, codec, frame count | fps, frame count, size, fourcc |
| Frames produced in the probe | 150 (capped) | 432 decoded, 150 kept |
| Time | 0.23 s | 0.20 s |

Mean absolute pixel difference between the two sequences was 3.01 of 255, rising to 4.92 at the last compared frame. That is not decoder disagreement — it is the sampling grid: `round(24/15) = 2` drops every other frame, giving 12 fps instead of the 15 fps that the `fps` filter produces. A swap would need per-frame timestamp selection rather than a fixed step, and a codec matrix test (HEVC, phone HDR, variable frame rate) before it could replace FFmpeg.

## 6. Options

Four families of change are available. They are cumulative, not exclusive, and the order below is the order of increasing risk.

### A. Trim in place

| # | Change | Saving | Kind | Gate |
| --- | --- | --- | --- | --- |
| A1 | Stream frames instead of listing them | 396 MiB peak on an 18 s clip | Measured | Runway results identical on the fixture and on one annotated clip |
| A2 | Defer Rembg/ONNX imports until first use | ~150 MiB idle, faster handshake | Inference from 5.1 | Handshake and first-cutout timing before and after |
| A3 | `opencv-python-headless` | 140.1 MB (Linux) | Measured | Full pipeline probe on Windows |
| A4 | LGPL shared FFmpeg instead of static GPL binaries | 59.5 MB, and a licensing change | Measured component sizes | Codec matrix: every clip format the app accepts |
| A5 | `u2netp` for the flat-lay cutout | 163.4 MB of download, 2.3× faster | Measured | Visual review on 24 consented garments |
| A6 | Ship `u2net_cloth_seg` as an optional pack | 168.0 MB of download for users who never import worn photos | Arithmetic | Confirm the worn path is genuinely optional in the UI |

A3 and A5 together remove 300 MB of the 1022 MB runtime and 163 MB of the first-run download without touching a line of application logic.

### B. Split delivery

Ship a small app and fetch the worker pack, then the models, on first Local-mode use.

| Product | Installer | What is downloaded later | Source |
| --- | ---: | --- | --- |
| Ollama (Windows) | 745 MB to 1.6 GB reported across versions; the docs ask for 4 GB of space for the binaries | Models into `~/.ollama/models` as content-addressed blobs with SHA-256 verification | [docs](https://docs.ollama.com/windows), [install guide](https://llm-workshop.thalhath.org/v3/before-you-start/install-ollama/) |
| Jan | 545 MB (0.8.8, engine bundled) | Models, with SHA-256 and size checks; earlier versions fetched the engine on first run | [changelog](https://www.jan.ai/changelog/2026-10-08-jan-v0.8.5), [download](https://www.jan.ai/download) |
| Upscayl | ~200–400 MB Electron app | ~150 MB of default models on first run | [guide](https://www.linuxfordevices.com/tutorials/how-to-install-upscayl-step-by-step-guide-2025) |
| ComfyUI Desktop | ~200 MB bundle | Builds a local Python environment (~4.85 GB) and downloads models | [FAQ](https://docs.comfy.org/installation/desktop/faq), [V1 announcement](https://blog.comfy.org/p/comfyui-v1-release) |

The precedent is consistent: the installer carries the engine, the models are fetched. Fashyy already does this for models; extending it to the worker pack — the 1022 MB runtime compressed, fetched on the first Local-mode switch — would leave an installer of a few megabytes. The costs are real: Local mode stops working offline after a fresh install, corporate proxies must be handled, and a failed download must be recoverable. This is the right option only if download size is a product requirement, and it should be decided after A1–A6, which reduce the pack itself.

### C. Replace components

| # | Change | Saving | Kind | Risk |
| --- | --- | --- | --- | --- |
| C1 | Decode with OpenCV instead of the FFmpeg binaries | 210.8 MB | Measured feasibility, 5.3 | Codec coverage and frame-rate selection must match |
| C2 | Drop the MediaPipe Python layer for the C API | ~50 MB (`matplotlib` 30.3, `fontTools` 19.0, `absl`, `protobuf`; the wrapper itself is inside `mediapipe/`) | Arithmetic from 2.2 | A ctypes binding to a library with no stable ABI promise |
| C3 | Replace Rembg with a direct ONNX Runtime cutout | 318 MB on Windows, 526 MB on Linux | Measured (Linux, without cutout) | Reimplementing pre/post-processing; must match today's masks |
| C4 | `u2netp` + C3 together | the model shrinks *and* the chain disappears | — | Both gates |

C3 is the only option that removes the largest block of bytes, and it is also the only one that changes what the cutout does. The mask must be compared against today's output (IoU ≥ 0.99 on the fixtures, as A5 was), and the skin-tone guard in `extraction.py` must be preserved. It does not remove `matplotlib`: that requirement comes from MediaPipe's Python layer, not from Rembg, so `matplotlib` stays either way.

### D. Repackaging

Nothing about the packager changes the payload, and the measurements say so:

- PyInstaller `--onefile` unpacks to a temporary directory on every launch: 35.4 s per launch for a pandas probe, against 0.21 s for `--onedir` ([benchmark](https://www.runcell.dev/blog/pyinstaller-vs-nuitka-benchmark)). For a worker that starts with the app, that is disqualifying.
- Nuitka `--standalone` produced *larger* folders than PyInstaller `--onedir` (100.2 MB versus 80.6 MB) for the same script, so compiling is not a size strategy.
- The current one-folder layout plus NSIS already compresses 1022 MB into 249 MB.

The existing choice — one-folder runtime, NSIS installer, portable ZIP — is supported by this evidence. [LOCAL-HOSTED-MODES](LOCAL-HOSTED-MODES.md) reached the same conclusion from documentation alone; this study adds the measurements.

## 7. Licensing

The 210.8 MB of FFmpeg binaries are [gyan.dev](https://www.gyan.dev/ffmpeg/builds/) release builds, and that page states plainly that "all builds are 64-bit, static and licensed as GPLv3". Distributing GPLv3 binaries beside a non-GPL application is a redistribution question that the project has not yet answered. The same page offers a shared build, and [BtbN's LGPL shared build](https://github.com/BtbN/FFmpeg-Builds/releases) is LGPL: measured, the set the worker needs (`ffmpeg.exe`, `ffprobe.exe`, `avcodec`, `avformat`, `avutil`, `avfilter`, `swscale`, `swresample`) is 151.3 MB uncompressed, 59.5 MB less than the static pair, with `avcodec-63.dll` alone at 91.9 MB.

The weights are a separate matter from the code. Rembg is MIT, but its README is explicit that model weights carry their own licences and that the current default, `bria-rmbg` (about 1.02 GB), requires a paid agreement for commercial use. Fashyy pins `u2net` and `u2net_cloth_seg` from U-2-Net and cloth-segmentation; those sources need their own check before redistribution, as [LOCAL-HOSTED-MODES](LOCAL-HOSTED-MODES.md#7-privacy-storage-download-and-backup) already records.

## 8. Recommendation

Adopt in this order. Each item is independent, and each has a gate that must pass first.

1. **A1, stream the frames.** 396 MiB of peak memory for a small change in `_series_for`, no behaviour change. Do this first regardless of what else is decided.
2. **A2, defer the heavy imports.** Measure the handshake and idle footprint before and after; the 302 MiB and 0.85 s figures are the baseline.
3. **A3, headless OpenCV.** 140 MB on Linux, measured; confirm on Windows before quoting it there.
4. **A4, LGPL shared FFmpeg.** Smaller *and* removes the GPLv3 question, provided the codec matrix passes.
5. **A5, trial `u2netp`.** 163 MB of download and a 2.3× faster cutout, gated on a visual review of real garments.
6. **A6, make the worn cutout model optional.** 168 MB for users who never need it.
7. **C3/C4 only with a prototype.** The Rembg-free cutout is where the remaining 318 MB (Windows) lives, but it is a rewrite with a quality gate, not a trim.

Not recommended: INT8 quantisation (see 4), `--onefile` packaging (see D), and any attempt to trim "unused" distributions (3.1).

Projected effect, with the basis of each step stated:

| Stage | Windows runtime | First-run download | Basis |
| --- | ---: | ---: | --- |
| Today | 1022.3 MB | 355.0 MB | Measured |
| + A3, headless OpenCV | ~950 MB | 355.0 MB | `cv2/` is 161.5 MB; the headless wheel measured 55% of the contrib wheel on Linux, so the saving is estimated at ~72 MB |
| + A4, LGPL shared FFmpeg | ~891 MB | 355.0 MB | Measured 59.5 MB difference between the binary sets |
| + A5, `u2netp` | ~891 MB | ~192 MB | Measured 163.4 MB model difference |
| + A6, cloth model optional | ~891 MB | ~24 MB | Measured 168.0 MB model difference |
| + C3, Rembg-free cutout | ~573 MB | ~24 MB | Measured 318 MB of Windows packages in the chain |

The installer follows the runtime at roughly 4.1:1: 249 MB today, and about 140 MB with A3, A4 and C3. A1 and A2 change no size at all; they are runtime improvements.

## 9. Limits

- Nothing here was run on a user's Windows machine. The Windows numbers are from `windows-latest` and the runtime built by `pack-worker.ps1`; the memory figures are from `ubuntu-latest`.
- The pipeline probe is two fixtures and one 18-second clip. IoU 0.99 on two images is evidence of agreement, not proof that `u2netp` is acceptable for every garment.
- Import tracing covers the paths the probe exercises: flat cutout, category, anchors, runway. The worn cutout (`u2net_cloth_seg`) and the erase endpoint were not traced, so their transitive imports are not in the 46-distribution figure.
- The estimated Windows savings for A3 and C3 are arithmetic from the measured per-package sizes, not Windows measurements.
- No Android measurement. The APK and its on-device footprint are a separate question, already scoped in [ANDROID-LOCAL-CHALLENGES](ANDROID-LOCAL-CHALLENGES.md).

## 10. Reproduce

```bash
# everything, on GitHub-hosted runners
gh workflow run size-research.yml
gh run download <run-id> -n size-python-audit
gh run download <run-id> -n size-variants
gh run download <run-id> -n size-venv-variants
gh run download <run-id> -n size-windows-audit

# the memory result on its own, anywhere with the backend installed
python experiments/size/runway_memory.py --backend backend \
  --clip apps/desktop-tauri/public/fixtures/walk.mp4 \
  --models ~/.cache/wardrobe
```

The workflow installs FFmpeg, `libegl1` and the requirements, fetches the models once into a cache, and then runs each script; every script writes JSON beside its Markdown table, so a claim in this document can be traced to a file in the artifact.
