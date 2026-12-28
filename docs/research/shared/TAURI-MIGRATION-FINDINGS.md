# Windows Tauri migration — preliminary experiment results

**Date:** 28 December 2026. **Baseline:** main at `4f5af206` (includes [research plan](TAURI-MIGRATION-PLAN.md)). **Decision:** continue with Tauri as a candidate; no production switch approved. Existing WinUI, Android and release workflow remain untouched.

## Results and limitations

| Phase | Evidence | Status |
|---|---|---|
| T0 | Source and data layout audit, 31 frames mapped below; existing research reused. | Partial: installed WinUI screenshots and physical baseline pending. |
| T1 | React/Vite/TypeScript, Tailwind integration and Motion; custom title bar, sidebar, sample wardrobe/detail/review. Build and synthetic Chromium UI tests passed. | Partial: original Stitch design comparison, native title bar, DPI and keyboard accessibility pending. |
| T2 | Legacy source audit and read-only synthetic dataset checker; four Python tests pass. | Partial: Rust CRUD, migration/rollback and adversarial Windows tests pending. |
| T3 | Proposed native-controlled worker boundary, no actual worker shipped or tested. | Pending. |
| T4 | Explicit fake-camera start/stop and route exit; all tracks ended. | Partial: no MediaPipe, real tracking, GPU or actual webcam permission test. |
| T5 | Original synthetic shirt GLB loaded and rendered; reset view exercised. | Partial: compare model-viewer, actual GPU performance, context loss and repeated release. |
| T6 | Synthetic MP4 seek to 4 seconds succeeded. | Partial: actual API, codec matrix, retention, large media and playback cancellation pending. |
| T7 | Tauri v2 scaffold with narrow window-control permissions. | Pending: no Rust compilation, WebView2 execution, installer, upgrade or signing. |
| T8 | Provisional recommendation and local handoff below. | Decision gate not passed. |

[Runnable experiment](../../../experiments/desktop-tauri/README.md) · [Raw browser results](../../../experiments/desktop-tauri/browser-results.json).

### Recorded results

Linux, Node 24.24.0, Chromium 158.0.8127.0, synthetic camera, browser-only Vite preview. TypeScript and Vite build passed. Main entry 346.80 kB minified (113.43 kB gzip); separately loaded viewer 647.32 kB (160.67 kB gzip; chunk-size warning). These are JS build output sizes, not total installer or memory measurements. Nine existing debug garment images loaded; search, category filter and refresh worked. At 1366×768, 1440×1024, 900×700, and 720×520, both themes passed horizontal-overflow assertions; automated screenshots generated locally. The GLB first draw reported 41 ms for one software-rendered diagnostic run; not a benchmark. Synthetic video audio/visual quality is irrelevant to real Runway accuracy. Camera fake tracks ended after explicit stop and navigation; no actual hardware was tested. No uncaught browser page errors recorded. The final minor sidebar accessibility label was added after the initial browser probe and typechecked.

No Rust compiler, Windows, WebView2, physical camera, GPU driver/target-device measures or Stitch MCP in this executor. Original Stitch HTML and screenshots were not available live; the repository inventory was used. The spike is an original custom visual approximation, not a claim of Stitch fidelity. Prior source comparison in the plan remains valid as candidate selection work, not a pinned audit of Jan/Spacedrive/Clypra source.

## T0: screen parity checklist

All Windows frame references from [the existing inventory](../../blueprint/UI-INVENTORY.md). This is an experiment coverage map, NOT a production feature checklist. Existing supported behavior remains in native code and must be preserved.

| Existing Stitch frame | Native source/state | Spike evidence |
|---|---|---|
| [Wardrobe](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_5351988511033672236) | Wardrobe.cs / Clothes | Browser fixture (partial) |
| [Garment Detail](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_3951415165143433518) | Wardrobe.cs / Detail | Browser fixture (partial) |
| [Add Garment](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_7138734686104276492) | Wardrobe.cs / Import | Not built in spike |
| [Import Review](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_7464893737013317154) | Wardrobe.cs / Confirm | Not built in spike |
| [Garment Processing](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_16311189045792791081) | Wardrobe.cs / Processing | Not built in spike |
| [Edit Garment](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_11605509062838454206) | Wardrobe.cs / Edit | Not built in spike |
| [Anchor Editor](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_2442170471509092329) | Wardrobe.cs / Anchors | Not built in spike |
| [Saved Looks](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_14828148336065682446) | SavedLooks.cs / Looks | Not built in spike |
| [Missing Garment — Saved Look](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_2095268745401647624) | SavedLooks.cs / Repair | Not built in spike |
| [Wardrobe — UI States](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_445945030480852694) | Wardrobe.cs / Catalogue / Edit / confirmation | Not built in spike |
| [3D Garment Setup](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_4998031333916400280) | Model.cs / Setup | Not built in spike |
| [3D Processing](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_5044700390649953940) | Model.cs / Preparing | Not built in spike |
| [3D Garment Viewer](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_10993571661795829559) | Model.cs / Viewer | Browser fixture (partial) |
| [3D Viewer — UI States](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_16013501568911778283) | Model.cs / Model setup / viewer | Not built in spike |
| [Runway](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_13486644086169987866) | Runway.cs / Runs | Not built in spike |
| [Upload Runway Video](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_7426868541395134457) | Runway.cs / Upload | Not built in spike |
| [Analysis Progress](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_12760200561730121066) | Runway.cs / Analysis | Not built in spike |
| [Runway Analysis & Review](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_6321699475442568179) | Runway.cs / Review | Browser fixture (partial) |
| [Runway — UI States](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_14351140441917744197) | Runway.cs / Runway / playback / errors | Not built in spike |
| [Settings](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_6301145349687721263) | Modes.cs / Settings | Theme fixture only |
| [Additional UI States](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_17444027152844319128) | MainWindow / Settings / confirmations / errors | Not built in spike |
| [Mirror — Garment Selection](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_12971777064148940291) | Mirror.cs / Mirror | Not built in spike |
| [Mirror — Camera Permission & Device Selection](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_13563596581076024490) | Mirror.cs / Permission | Camera diagnostic only |
| [Mirror — Body Tracking Calibration](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_4433258184675818311) | Mirror.cs / Calibration | Not built in spike |
| [Live Mirror](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_16595332009497295438) | Mirror.cs / Live | Camera diagnostic only |
| [Mirror — UI States](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_10309099844047400706) | Mirror.cs / Mirror / camera / error states | Not built in spike |
| [Choose Operating Mode](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_18446338589141207312) | Modes.cs / Choose | Not built in spike |
| [Local Setup](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_3765400259087411588) | Modes.cs / Local | Not built in spike |
| [Local Setup Progress](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_2752367507923917752) | Modes.cs / Download | Not built in spike |
| [Connect to Hosted Server](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_13029657169120611137) | Modes.cs / Hosted | Not built in spike |
| [Operating Mode Settings](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_5906759110696822341) | Modes.cs / Mode | Not built in spike |

## T2/T3: migration and backend design

Source of truth: [Modes.cs](../../../apps/desktop/Fashyy.Desktop/Modes.cs), [Wardrobe.cs](../../../apps/desktop/Fashyy.Desktop/Wardrobe.cs), [SavedLooks.cs](../../../apps/desktop/Fashyy.Desktop/SavedLooks.cs), [Runway.cs](../../../apps/desktop/Fashyy.Desktop/Runway.cs), [TokenStore.cs](../../../apps/desktop/Fashyy.Desktop/TokenStore.cs), [ApiClient.cs](../../../apps/desktop/Fashyy.Desktop.Core/ApiClient.cs), [API contract](../../API-CONTRACT.md).

- Current data: `%LOCALAPPDATA%/Fashyy`, mode and theme settings; separate `local` directory and hosted datasets keyed by uppercase SHA-256 of the normalized mode string. Garment JSON `.garment`, `.photo` originals, `.name` overrides, `.look` saved looks, `.run` clip name, `.mp4` local clip, `.unseen` flags. JSON field casing follows C# serialization/explicit snake-case attributes. Runway retention uses creation time: copying files without preserving the original creation timestamp silently changes retention.
- Never silently overwrite existing data. Copy a disposable dataset into a distinct Tauri-owned directory, validate IDs, original/photo pairs, case collisions, missing pieces, bytes/hashes, timestamps and retention; preserve missing-look references, never merge Local and Hosted. Commit a migration transaction only after counts and checksums reconcile. Retain old data and WinUI installer for rollback. The included checker only audits synthetic copies and is not a migration tool; reparse points, malformed payload limits, actual Windows filename behavior and atomic writes require separate tests.
- PasswordVault currently uses the Fashyy.Api resource. It is a single credential rather than clearly isolated credentials per hosted endpoint. Do not export it to JSON/JS. Prefer explicit re-entry on migration or a carefully reviewed native scoped transfer; store credentials by normalized hosted origin; never log tokens. Preserve existing HTTPS validation, no embedded credentials/query/fragment, no redirects; dev loopback exceptions must not become production behavior.
- Recommended production boundary: React sends typed, narrow Rust commands. Rust owns path validation, secure file selection and handles, credentials, requests, job cancel and worker lifecycle. No arbitrary file path, URL, command/argument or shell permissions to JS. Native media streaming with range handling, small metadata over IPC; do not encode large files or real-time camera frames into JSON. Restrict and validate content types, size, path traversal/reparse points, and test bad inputs. No remote page/script in privileged webview.
- Managed Local worker: retain Python/FastAPI APIs and existing [Local/Hosted decisions](../../blueprint/OPERATING-MODES.md); package existing pipeline as managed sidecar after its own trials. Bind loopback only, random port/credential controlled by Rust, verified startup/identity and version/health handshake; no token in CLI, persisted settings or browser JS. Graceful cancel/shutdown, bounded timeout and process-tree cleanup on crash or exit. Separate data and models from install directory. Test occupied ports, malicious local callers, missing model/runtime, offline install, corrupt installer and restart. Hosted only sends content through explicitly chosen authenticated HTTPS endpoint; mode changes cancel outstanding work and isolate caches.
- Web-only Mirror first: direct camera to renderer, worker/inference only after actual device test. MediaPipe web `detectForVideo` is synchronous; do not block UI or retain callback-owned buffers. Native capture/inference fallback remains if WebView performance fails. 3D: lazy-load Three.js, measure against model-viewer with same fixtures; gate hardware capabilities and retain original image fallback. Never represent the synthetic GLB as garment reconstruction.

Official follow-up references: [Tauri capabilities](https://v2.tauri.app/security/capabilities/), [sidecars](https://v2.tauri.app/develop/sidecar/), [Windows installer](https://v2.tauri.app/distribute/windows-installer/), [WebView2 permissions](https://learn.microsoft.com/en-us/microsoft-edge/webview2/reference/winrt/microsoft_web_webview2_core/corewebview2permissionkind), [MediaPipe Pose Landmarker web API](https://developers.google.com/edge/api/mediapipe/js/tasks-vision.poselandmarker), [Three.js WebGLRenderer](https://threejs.org/docs/pages/WebGLRenderer).

## Next decision gates

1. On the HP EliteBook and a newer Windows device, run the isolated spike using the README; compare native title bar, keyboard, snap/resize, DPI, screenshots against actual Stitch nodes in local MCP. Measure full process tree against current WinUI rather than shell-only RAM. Run camera/privacy/hardware diagnostics and capture actual GPU traces.
2. Build packaged Tauri test artifact only (not release). Exercise worker lifecycle, migration from disposable WinUI copies and verified API parity. Compare separate JS vs full cold startup, memory, FPS and footprint; test clean-machine WebView2 and installer/offline behavior.
3. If those gates pass, implement all 31 UI frames against Stitch, preserve every real native workflow and explicit demo-only data, then connect production providers. Android stays native. Keep WinUI and existing release until accepted migration, regression and rollback tests pass. No production migration or release triggered here.

Reproduce via the [experiment README](../../../experiments/desktop-tauri/README.md); rerun `npm run build`, `npm test` and the browser probe. Record real Windows results separately; do not substitute Linux results for native gates.
