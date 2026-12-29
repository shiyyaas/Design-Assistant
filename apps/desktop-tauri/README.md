# Fashyy for Windows

The official Windows client uses Tauri 2, Rust, React, TypeScript, Vite, Tailwind CSS, Motion, Lucide and lazy Three.js. The [release workflow](../../.github/workflows/release.yml) builds the x64 application remotely. Dispatch it on main with `publish=false` to test without publishing. The same tag version feeds Android and the Windows bundle. The review workflow has its own installer and demo.

## Installation and data

Use the per-user `Fashyy-Setup-x64.exe` or extract `Fashyy-Windows-x64.zip` and run `Fashyy.exe`. Verify SHA-256 hashes first. The installer can download WebView2 when missing. Portable use requires an installed WebView2 runtime. The executable embeds the UI, fonts and model assets. Both distributions share one production profile. Windows builds are unsigned.

| Application | Identity | Storage |
|---|---|---|
| Fashyy | `com.fashyy.windows` | Production profile and credential scope |
| Tauri review | `com.fashyy.desktop.preview` | Existing preview profile with isolated Demo collection |
| Development | `com.fashyy.desktop.dev` | Development WebView2 profile |
| Legacy WinUI | Inno Setup | `%LOCALAPPDATA%/Fashyy` and legacy credential resource |

Production starts with a fresh collection. Reconnect to a Hosted server with its URL and token to retrieve server-side garments and looks. Local names, manual photos, clip history and unseen flags stay with their original application. There is no automatic transfer. Keep the old profiles and use the original app to access them. A future import must preserve timestamps, verify media hashes and resolve missing items before committing a copy.

For rollback, close Tauri and reopen the existing WinUI installation or use the [historical v0.1.5 Windows package](https://github.com/shiyyaas/Design-Assistant/releases/tag/v0.1.5). The production installer uses a separate directory and Start Menu folder. Leave the optional data-removal checkbox clear when uninstalling. Never substitute the preview database for production storage.

## Local processing

Local mode processes photos and clips on this PC. The installer carries a worker runtime under `worker/`: a private Python, the Fashyy backend, its wheels and FFmpeg. Nothing is installed system-wide and no admin rights are needed.

The Rust shell starts `worker/python.exe -m app.worker` once per launch with `--parent-pid`, receives one handshake line with the loopback port and a per-launch bearer token, and restarts or stops it with the app. The worker binds `127.0.0.1` only and writes to `%LOCALAPPDATA%\Fashyy\worker`: its own SQLite database, the model cache and temporary uploads. Settings and Local setup read `GET /models`; **Download models** runs `POST /models/install` once and shows per-model progress. Processing models are about 370 MB and are downloaded after installation, so first use needs a connection and later use does not.

Local imports, photo replacements and runway clips go through the worker. Only the original photo, the cutout and the analysis are kept in the app profile; the worker's copies are deleted as soon as the app reads them. Without the worker runtime, or before the models are installed, Local mode still records garments and clips by hand and says so instead of pretending to process them.

`scripts/pack-worker.ps1` builds the runtime and runs the worker self test; CI runs it on every push, and the release build refuses to package without it.

## Review installation

Download the latest **Fashyy-Tauri-Preview-Setup-x64** artifact from the [review workflow](https://github.com/shiyyaas/Design-Assistant/actions/workflows/tauri-windows.yml).

Select **Open Demo Mode** on the first screen or in Settings. A **Demo Mode** label stays in the title bar while it is active, and **Demo · Inspector** opens every listed frame and each state board. Settings holds **Reset Demo Data** and **Exit Demo Mode**; exiting restores the operating mode and server address you were using. Demo records use their own IndexedDB database, so the sample collection never mixes with Local or Hosted data and never contacts a server. The preview workflow sets `VITE_REVIEW=true` for the separate preview identity; the production build includes the same demo. No account or connectivity is required to use the demo after installation.

## Architecture

- `src/app.tsx` owns route history, confirmation dialogs, job identity and mode selection. `shell.tsx` owns the title bar, sidebar and shortcuts. `ui.tsx` and `style.css` provide shared controls and theme tokens.
- `wardrobe.tsx`, `mirror.tsx`, `runway.tsx`, `model.tsx` and `modes.tsx` contain the feature views. `viewer.tsx` loads local GLB templates on demand and disposes its renderer when closed.
- `domain.ts` defines records and repository methods. `repository.ts` uses separate IndexedDB collections for Demo, Local and each Hosted URL. The webview stores the selected mode and theme. Rust handles HTTPS, Windows credentials, and restricted API methods. The webview receives no filesystem or shell permission. The fixed camera overlay runs locally.
- The nine garment photos come from the repository's Stitch samples. The runway clip is an animated crop of the Studio Walk image from Stitch. Its observations are illustrative. The shirt comes from the existing Tauri experiment. The original blazer, dress and trousers are simplified geometry. Model selection demonstrates inspection only.

## Windows checklist

The 31 references matched the repository inventory in order. I reviewed the browser captures against the HTML layout, content and styling. The candidate uses the 36 px title bar, 224 px sidebar, monochrome Inter and JetBrains Mono styling, 8 px corners and a 24 px content inset. Narrow windows collapse the navigation and stack panels. State boards are interactive scenario menus. The garment inspector opens detail directly. The approved desktop scope excludes a new Look Builder. Manual Local setup and retention use the product constraints even where the designs show AI readiness or additional retention choices.

All references are Windows frames. The inspector uses the route names below. The five state boards expose conditional previews. Stitch provided HTML and embedded imagery, with empty screenshot fields. Browser screenshots show the implementation. Physical verification requires a Windows machine.

| Stitch frame | Source | Route | Demo | Verification |
|---|---|---|---|---|
| Wardrobe | [node_5351988511033672236](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_5351988511033672236) | `wardrobe` | View | Browser capture · Windows pending |
| Garment Detail | [node_3951415165143433518](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_3951415165143433518) | `detail` | View | Browser capture · Windows pending |
| Add Garment | [node_7138734686104276492](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_7138734686104276492) | `import` | View | Browser capture · Windows pending |
| Import Review | [node_7464893737013317154](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_7464893737013317154) | `review` | View | Browser capture · Windows pending |
| Garment Processing | [node_16311189045792791081](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_16311189045792791081) | `processing` | View | Browser capture · Windows pending |
| Edit Garment | [node_11605509062838454206](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_11605509062838454206) | `edit` | View | Browser capture · Windows pending |
| Anchor Editor | [node_2442170471509092329](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_2442170471509092329) | `anchors` | View | Browser capture · Windows pending |
| Saved Looks | [node_14828148336065682446](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_14828148336065682446) | `looks` | View | Browser capture · Windows pending |
| Missing Garment — Saved Look | [node_2095268745401647624](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_2095268745401647624) | `repair` | View | Browser capture · Windows pending |
| Wardrobe — UI States | [node_445945030480852694](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_445945030480852694) | `wardrobeStates` | State examples | Browser capture · Windows pending |
| 3D Garment Setup | [node_4998031333916400280](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_4998031333916400280) | `setup` | View | Browser capture · Windows pending |
| 3D Processing | [node_5044700390649953940](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_5044700390649953940) | `preparing` | View | Browser capture · Windows pending |
| 3D Garment Viewer | [node_10993571661795829559](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_10993571661795829559) | `viewer` | View | Browser capture · Windows pending |
| 3D Viewer — UI States | [node_16013501568911778283](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_16013501568911778283) | `viewerStates` | State examples | Browser capture · Windows pending |
| Runway | [node_13486644086169987866](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_13486644086169987866) | `runway` | View | Browser capture · Windows pending |
| Upload Runway Video | [node_7426868541395134457](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_7426868541395134457) | `upload` | View | Browser capture · Windows pending |
| Analysis Progress | [node_12760200561730121066](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_12760200561730121066) | `analysis` | View | Browser capture · Windows pending |
| Runway Analysis & Review | [node_6321699475442568179](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_6321699475442568179) | `playback` | View | Browser capture · Windows pending |
| Runway — UI States | [node_14351140441917744197](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_14351140441917744197) | `runwayStates` | State examples | Browser capture · Windows pending |
| Settings | [node_6301145349687721263](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_6301145349687721263) | `settings` | View | Browser capture · Windows pending |
| Additional UI States | [node_17444027152844319128](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_17444027152844319128) | `generalStates` | State examples | Browser capture · Windows pending |
| Mirror — Garment Selection | [node_12971777064148940291](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_12971777064148940291) | `mirror` | View | Browser capture · Windows pending |
| Mirror — Camera Permission & Device Selection | [node_13563596581076024490](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_13563596581076024490) | `permission` | View | Browser capture · Windows pending |
| Mirror — Body Tracking Calibration | [node_4433258184675818311](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_4433258184675818311) | `calibration` | View | Browser capture · Windows pending |
| Live Mirror | [node_16595332009497295438](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_16595332009497295438) | `live` | View | Browser capture · Windows pending |
| Mirror — UI States | [node_10309099844047400706](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_10309099844047400706) | `mirrorStates` | State examples | Browser capture · Windows pending |
| Choose Operating Mode | [node_18446338589141207312](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_18446338589141207312) | `choose` | View | Browser capture · Windows pending |
| Local Setup | [node_3765400259087411588](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_3765400259087411588) | `local` | View | Browser capture · Windows pending |
| Local Setup Progress | [node_2752367507923917752](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_2752367507923917752) | `download` | View | Browser capture · Windows pending |
| Connect to Hosted Server | [node_13029657169120611137](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_13029657169120611137) | `hosted` | View | Browser capture · Windows pending |
| Operating Mode Settings | [node_5906759110696822341](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_5906759110696822341) | `mode` | View | Browser capture · Windows pending |

## Verification and rollback

[Browser evidence](https://github.com/shiyyaas/Design-Assistant/actions/runs/52308864138) for `e6bcce3` includes 31 frame captures and six dark wardrobe captures. The nine Playwright tests exercised all inspector entries, filters, editing, isolated storage, repair, theme changes, connection validation, playback, fake-camera cleanup, four GLBs, keyboard anchors, cancellation and reset. They do not establish live server compatibility, actual webcam access, physical DPI behavior or GPU performance.

The historical [preview run](https://github.com/shiyyaas/Design-Assistant/actions/runs/52308864138) passed type checking, the Vite build, one Rust test, the x64 Tauri build and NSIS packaging. The packaged executable stayed running for eight seconds. This earlier run did not exercise installation. The [browser artifact](https://github.com/shiyyaas/Design-Assistant/actions/runs/52308864138/artifacts/18056970087) includes screenshots and the Playwright report.

The [dedicated workflow](../../.github/workflows/tauri-windows.yml) runs on changes to this app or its workflow and supports manual dispatch. It runs reproducible npm installation, type checking, a Vite build, Chromium-family browser tests and screenshots, Rust tests, NSIS packaging and a packaged process smoke check. The browser review artifact contains screenshots and the HTML test report. Builds run remotely.

On Windows, verify installation, startup, window dragging, snapping, resize, maximize, restore, keyboard shortcuts and close. Check 720×520 through 1920×1080 at 100%, 125% and 150% scaling in both themes. Test import, saved-look repair, offline restart and demo reset. Deny camera permission, switch webcams and leave the preview while permission is pending. Check clip seeking, deletion and retention, and orbit, pan, zoom, fullscreen and fallback on the target GPU. Test Hosted with a disposable server and verify the token stays in Credential Manager.

Remaining gates include real camera tracking, garment reconstruction, the managed Python worker, physical WebView2 and GPU checks, installer upgrade and uninstall, and data migration. Hosted replacement requires API support. The current client reads entire selected files into memory for upload. Job cancellation suppresses late UI results. The server has no cancellation endpoint.
