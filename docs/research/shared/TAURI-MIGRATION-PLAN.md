# Fashyy — Windows Tauri migration: research scoping and execution plan

**Status:** proposed research plan; source review completed, experiments not started.  
**Baseline:** `cb9e944ad592671a394b12cbd2c29c8a16d7b97f`, regular release [v0.1.5](https://github.com/shiyyaas/Design-Assistant/releases/tag/v0.1.5).  
**Date:** 28 December 2026.  
**Decision boundary:** investigate a Windows-only migration from WinUI 3 to Tauri 2 + React/Vite/TypeScript + Tailwind + Framer Motion (Motion for React). Keep Android Kotlin/Compose and the existing Python/FastAPI service. Do not change production code, remove the WinUI app, switch release workflows or mark any capability validated on the basis of this plan.

## 1. Why research this

The owner wants a custom fashion-app interface that matches their Stitch designs rather than default Windows styling. A Tauri web frontend could reuse the design structure and assets more naturally while retaining an installed Windows application. But switching the shell introduces new boundaries for camera capture, GPU acceleration, media files, Python sidecar lifecycle, security and packaging. UI fidelity alone does not demonstrate that Local mode, Mirror or 3D will work on the target hardware.

### Existing work reviewed — do not repeat

| Existing evidence | What it already answers | Migration-specific gap |
| --- | --- | --- |
| [Research library](../README.md), [evidence index](../EVIDENCE.md), [technical feasibility](TECHNICAL_FEASIBILITY.md), [UI research](UI-UX-RESEARCH.md) | Earlier browser pipeline and product UX scope | How to translate the owner's Stitch designs into a packaged Tauri UI and prove fidelity |
| [Operating-mode research](LOCAL-HOSTED-MODES.md) and [accepted decision](../../blueprint/OPERATING-MODES.md) | Android native Local, Windows managed Python worker, HTTPS Hosted, isolation and privacy | Rust process ownership, secure IPC, actual packaged sidecar startup and resource location |
| [Windows GPU study](../mirror/WINDOWS-GPU.md), [performance](../mirror/PERFORMANCE.md), [Mirror algorithm](../mirror/MIRROR-ALGORITHM.md) | Capture, queue policy, mask alignment, stale-overlay measurement, native vs WebView2 candidate | Measure actual Tauri WebView2 camera, WASM/GL execution and native-preview fallback on Windows |
| [3D plan](../wardrobe/GARMENT-3D-PLAN.md) | GLB fixture, viewer candidates, texture/reconstruction tradeoffs and gates | Compare Three.js vs already-shortlisted model-viewer in Tauri; do not restart reconstruction research |
| [API contract](../../API-CONTRACT.md), [architecture](../../blueprint/ARCHITECTURE.md), [progress](../../blueprint/PROGRESS.md) | Existing service, application contracts, test and release gates | Tauri adapter parity, migration from current per-user files and credential storage, installer continuity |

The current native clients include manual Local catalogues, Hosted processing, fixed camera-overlay previews and procedural 3D demos. The Windows managed worker, real tracking and garment reconstruction are pending. The current release is a working build baseline, not proof that those pending features exist. Keep old binaries and data available as a rollback route.

## 2. Preliminary source review: what is established, what is not

| Source checked | Established by source | Research implication |
| --- | --- | --- |
| [Tauri frontend configuration](https://v2.tauri.app/start/frontend/) and [architecture](https://v2.tauri.app/concept/architecture/) | Vite SPA is a documented path; Rust core and web frontend have separate responsibilities. | Start with React/Vite static assets; no SSR, separate web server or CDN is required for the UI. |
| [WebView versions](https://v2.tauri.app/reference/webview-versions/) and [prerequisites](https://v2.tauri.app/start/prerequisites/) | Windows uses the installed WebView2 runtime. Development needs Windows build tools and Rust. | Do not assume the GPU, browser features or initial installation is identical on all Windows devices. |
| [Window customization](https://v2.tauri.app/learn/window-customization/) | Custom decorations/titlebars and window sizing are supported. | Validate drag, minimize/maximize/restore, close, snap, keyboard, DPI and accessibility if removing native chrome. |
| [External binaries](https://v2.tauri.app/develop/sidecar/) | Tauri can distribute Python-based servers as sidecars. | This is a packaging facility, not automatic safe process management or evidence that the current ML dependencies bundle correctly. |
| [Process model](https://v2.tauri.app/concept/process-model/) and [capabilities](https://v2.tauri.app/security/capabilities/) | Privileged native operations can be separated from WebView code and restricted. | Keep secrets/native file access in Rust; audit each exposed command and capability; do not give the UI arbitrary shell access. |
| [WebView2 permission kinds](https://learn.microsoft.com/en-us/microsoft-edge/webview2/reference/winrt/microsoft_web_webview2_core/corewebview2permissionkind) and [Google's web pose sample](https://github.com/google-ai-edge/mediapipe-samples/tree/main/examples/pose_landmarker/js) | Camera permission and web pose runtime exist separately. | Must verify the actual packaged Tauri origin, permission behavior, selection, worker, GPU and real frame latency; browser demo success is not enough. |
| [Three.js WebGLRenderer](https://threejs.org/docs/pages/WebGLRenderer) and [GLTFLoader](https://threejs.org/docs/pages/GLTFLoader.html) | Current Three.js renderer requires WebGL 2; glTF loader supports 3D asset ingestion. | Test actual hardware acceleration, context loss, decoder bundling and disposal, not theoretical API support. |
| [Windows installer](https://v2.tauri.app/distribute/windows-installer/) and [Tauri WebDriver](https://tauri.app/develop/tests/webdriver/example/) | Tauri can package Windows installers with WebView2 acquisition choices and has native-app test paths. | Compare NSIS and existing Inno distribution; test clean/offline environments and actual packaged UI, not only a Chromium dev server. |

**Source review conclusion:** Tauri 2 with the proposed web stack is a credible candidate. There is no measured performance advantage over WinUI yet. In particular, an OS webview avoids shipping its own Chromium runtime, but it does not guarantee low RAM, GPU acceleration, a small total installer after bundling ML models, or real-time tracking. No framework decision is presented as a measured result.

## 3. Existing products and relevant GitHub implementation candidates

Review actual source at a pinned revision, not just stars or marketing descriptions. These are architecture references, not UI templates to copy and not Fashyy benchmarks.

| Candidate | Question to investigate |
| --- | --- |
| [Jan](https://github.com/janhq/jan), [Rust manifest](https://github.com/janhq/jan/blob/main/src-tauri/Cargo.toml), [contribution guide](https://github.com/janhq/jan/blob/main/CONTRIBUTING.md) | How does a shipped local AI desktop app separate React, Rust, model readiness, engine lifecycle and optional remote services? |
| [Spacedrive](https://github.com/spacedriveapp/spacedrive), [pinned React UI reference](https://github.com/spacedriveapp/spacedrive/blob/main/docs/native/ui-reference/README.md) | Study earlier Tauri file/catalogue handling, image thumbnails, custom shell and the documented comparison with a later native client. Do not assume its current primary client still uses Tauri. |
| [Clypra](https://github.com/AIs1m0n3/Clypra-video) | Smaller React/Tauri video-editor candidate; inspect FFmpeg integration, large media playback/import and timeline responsiveness. README claims need verification. |
| [Tauri](https://github.com/tauri-apps/tauri), [plugins workspace](https://github.com/tauri-apps/plugins-workspace), [MediaPipe samples](https://github.com/google-ai-edge/mediapipe-samples), [model-viewer](https://github.com/google/model-viewer), [Three.js](https://github.com/mrdoob/three.js) | Prefer official runnable examples for shell, dialog/filesystem, HTTP/sidecar, camera/vision and GLB renderer; pin actual versions and licenses. |
| Fashyy's archived browser implementation (commit `4ce1152`, `backend/web/`), current `apps/desktop/`, `backend/` and earlier research fixtures | Strongest parity references: recover reusable contracts/algorithms/assets from our own code before writing replacements. Inspect the existing browser algorithm's known failures before reusing it. |

For each shortlisted repository record commit, maintenance state, supported OS, license (including assets and weights), build/test reproduction, actual code path, performance evidence if any, and what Fashyy can learn. Reject unbuildable or unsupported dependencies; do not import copied proprietary UI or unreviewed code. Verify the specific code license before reuse.

## 4. Research execution plan (dependency order)

Work in an isolated research branch/directory, suggested `experiments/tauri-windows/` or `apps/desktop-tauri-spike/`. Keep the running WinUI app and canonical workflows unchanged. The steps below describe work to be performed, not work already done.

| Phase | Priority | Main questions and experiments | Outputs and decision gate |
| --- | --- | --- | --- |
| T0 — Baseline and inventory | Critical | Record actual v0.1.5 behavior and latest working tree; map all 31 Windows Stitch frames and routes using the [UI inventory](../../blueprint/UI-INVENTORY.md), plus dialogs/states. Audit existing desktop data files, API DTOs, credentials, release payload and previous browser code. Verify what is implemented vs simulated. | Baseline manifest, screenshot/route parity matrix, gap list, target machine specs. No migration before preservation plan. |
| T1 — Shell and visual design | Critical | Build a minimal Tauri/Vite/React spike: Wardrobe, detail and a dense review screen from Stitch; custom titlebar, sidebar, theme tokens, reduced-motion animation. Test 1366×768 and 1440×1024, narrow window, 100/125/150% DPI, light/dark, keyboard/focus. Compare app screenshots against Stitch using fixed viewport and same assets. Review original Stitch image provenance; use approved originals or clearly licensed fallback. | Real installed-window screenshots and UI report; confirm no inaccessible controls or clipped content, common component system and no accidental system-like shell. |
| T2 — File/data and app security | Critical | Compare narrow Rust commands (preferred candidate) vs scoped plugins/direct frontend fetch for CRUD, user-selected file handles, thumbnails/video, authenticated requests and look repair. Check CSP, scopes, redirects, traversal, path normalization, file size validation, data isolation, credential storage and deletion. Use legacy files only from a disposable copy. | Contract parity matrix, abuse-case tests, migration/rollback ADR draft. No data loss, token exposure or broad file/shell access. |
| T3 — Managed Local worker and Hosted | Critical | Reuse E4–E6 in the [Local/Hosted study](LOCAL-HOSTED-MODES.md#8-research-experiments-and-acceptance-gates). Compare current Python venv baseline with packaged one-folder worker (and one-file only if justified), bundle FFmpeg, versioned model packs. Test health, identity, random loopback credential, occupied port, restart/cancel, crash and process tree shutdown. Compare Rust-controlled HTTP proxy to carefully scoped alternative. Test explicit HTTPS remote connection, invalid cert/token, offline and job switching. | Packaged worker prototype, footprint/timing logs, identical golden fixture/API results, offline and clean-machine tests. Validate per-user data preservation; no admin, installed Python/Docker, local network exposure or orphan service. |
| T4 — Live Mirror | Critical risk; start narrow spike after T1 in parallel with T2/T3 where practical | Compare (A) web-only camera + MediaPipe Tasks Vision WASM + WebGL/canvas composition, CPU/GPU delegates only if available, vs (B) native camera/inference/render path with Tauri control UI, vs WinUI/native baseline at identical workloads. First fixed overlay, then pose, mask, full pipeline and phase timings; reuse Windows GPU fixtures and latency trace. Never route live frames via FastAPI or JSON/base64 IPC; send only control/metadata across bridge. | Actual packaged-camera test, raw traces, privacy/network trace, failure catalog, runtime selection. If full Mirror fails, profile downgrade or preserve native preview as isolated optional runtime; do not claim supported tracking. |
| T5 — 3D garment inspection | High | Reuse [existing 3D plan](../wardrobe/GARMENT-3D-PLAN.md). Compare Three.js and model-viewer on the same original GLB shirt/trousers, local assets, orbit/zoom/pan/presets and 2D fallback. Measure first draw, frame time, GPU/CPU, memory after reopen, GL context loss. No reconstruction inference required to test viewer. | Renderer choice, GLB validation, screenshots, trace and explicit fallback. Generation remains its existing separate research gate. |
| T6 — Runway/large media and app quality | High | Reuse exact existing Runway API/fixtures. Test MP4/MOV compatibility, authenticated media playback/seek/range, local original playback, ffmpeg normalization only if needed, loop/replay, unseen flags, timestamp mapping, abstention, streaming import/cancel and 7-day deletion. Test 120s clips and low-disk/error conditions, keyboard/a11y and repeated route switches. | Playback/seek and API parity, supported codec matrix, cache lifecycle, demo vs real contract and quality checklist. |
| T7 — Distribution and regression | Critical release gate | Compare Tauri NSIS per-user installer vs current Inno wrapper; preserve release artifact names, portable semantics (no hidden system prerequisites), F icon, startup and app identity. Test with WebView2 present/absent, network available/offline, clean Windows 10/11, install/upgrade/uninstall and data retention. Measure complete bundle including Python/FFmpeg/model packs separately. Verify signed Android APK unaffected and one publish job. Test native executable with real UI smoke and WebDriver; avoid privileged test automation endpoints in release. | Candidate artifact-only CI build, install logs, hashes, compatibility and migration/rollback report. No release tag or workflow replacement yet. |
| T8 — Recommendation and implementation handoff | Final | Compare candidate and fallback using evidence below; make accepted architecture change only after review. | Decision record, architecture/PLAN/PROGRESS/README updates, prioritized migration plan, Codex CLI implementation prompt and release cutover checklist. If no viable path, report blocker and retain current release. |

## 5. Hardware and experimental protocol

- Primary device: actual HP EliteBook 840 G1 (i5-4310U, Intel HD 4400, 12 GB RAM, SSD) from project scope. Record real OS build, driver, available RAM, power mode, camera identity/cadence, WebView2 version, GPU vs software rendering and runtime versions. Test Windows 10/11 and a more recent integrated-GPU machine if available; do not make fixed model allowlists.
- Use the same consented/original fixtures, camera resolution, model/weight hashes, thread settings and functional workloads for each candidate. Run cold/warm at least three times per scenario, compare p50 and p95, keep raw traces. Do a 10-minute sustained run and repeated open/close cycles. No private media or secrets in committed logs.
- Measure total app process tree, including WebView2 renderer and GPU process, Python worker and any external decoder; do not compare Tauri shell-only memory to WinUI with inference.
- Record separately: cold window first paint, ready-to-interact, UI p95 frame interval, idle/peak memory, CPU/GPU utilization, package/install size, import/analysis time, model disk and startup, crash/recovery, frame IDs and displayed overlay age.
- Existing Windows research deliberately has no verified FPS promise. Establish a **proposed** acceptance budget before comparison. Candidate goals for a pilot: 60 Hz UI where possible, ≥30 fps 3D median interaction (existing 3D plan), Mirror full ≥24 fps and p95 displayed age ≤100 ms; reduced ≥15 fps and ≤150 ms. These mirror numbers are provisional starting points adapted from Android budgets, **not** prior Windows results. Validate alignment, occlusion, hidden stale overlays and CPU/thermal stability; if reduced fails, report unsupported on that profile. No performance assertion without device evidence.
- For PNG reviews: same theme, data, viewport and DPI; measure key layout deviations, use image diffs as supporting evidence not the only metric. Human review of readability and accessibility required. Every screen must have a route or demo entry point, with loading/error/permission/empty/success states; sample data stays separate from Local and Hosted. Android sample/demo work is a separate task and may proceed without migration.
- Run prerecorded fixture tests independently of live camera; exercise camera deny, busy, disconnect, switch, minimize, lock, suspend/reopen and release. Verify no outbound camera pixels even when Hosted is active. Record blocked physical/clean-machine tests honestly.

## 6. Acceptance and selection

Hard requirements before replacing the production Windows app:

1. Correct original Stitch-aligned custom UI; all required workflows and important state screens reachable, including isolated demo data. Preserve current supported behavior.
2. Local/Hosted isolation and data/credential safety; no accidental transfer, broad native access, broken retention or destructive upgrade; rollback validated on copies. Keep real tokens out of frontend storage; use scoped native credential store. No remote JS content in privileged WebView.
3. Packaged shell launches on target and clean Windows machines, with no developer tools or manual service startup; installer/portable prerequisites declared. Worker must pass its own gate before advertising automated Local.
4. Webcam privacy and teardown; per-device Mirror and 3D feature gating remain independent of shell selection. A failed web-only benchmark does not justify dropping the product's native Mirror research.
5. Existing Android native app and signed artifact preserved. CI, single release publish flow, both clients and checksums preserved.
6. Approved migration and fallback plan before deleting or archiving the existing WinUI implementation.

Suggested score for candidates that pass applicable hard gates (proposed, no scores yet): UI fidelity and maintainability 30%, interactive performance and device compatibility 25%, media/AI integration 20%, packaging and data migration 15%, testing/reproducibility 10%. Compare Tauri web-only, Tauri plus native helper where justified, and the present WinUI baseline. Electron is only a contingency comparison if WebView2 restrictions prove fundamental; do not expand scope to a new framework without a specific failed gate.

## 7. Deliverables to commit as research progresses

- This scoping document plus pinned-source comparison table and reproduction scripts.
- Actual Windows screenshots, anonymized benchmark CSV/JSON, environment manifest, feature flags and test logs; link evidence in [EVIDENCE](../EVIDENCE.md).
- Update existing Windows GPU, Local/Hosted and 3D studies with incremental measured evidence rather than duplicating algorithms or prior results.
- Final migration ADR and step plan update only after decision; retain old WinUI release and safe rollback path.
- Explicitly list unverified gates and any limitations (Windows installer signing, model licensing, WebView2 prerequisites, older GPU compatibility, etc.).

**Immediate next action:** T0 then T1 shell fidelity spike and a T4 minimal camera/worker capability spike on the actual Windows laptop. The shell is a promising direction, but no production migration or performance claim is approved by this research plan alone.
