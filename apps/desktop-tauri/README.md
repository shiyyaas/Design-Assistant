# Fashyy for Windows · Tauri preview

This candidate runs alongside WinUI. It uses Tauri 2, React, TypeScript, Vite, Tailwind, Motion, Lucide and a lazy Three.js renderer. The app identity is `com.fashyy.desktop.preview`. The production WinUI and Android workflows remain the release path.

## Review installation

Download the **Fashyy-Tauri-Preview-Setup-x64** artifact from the [Windows preview workflow](https://github.com/shiyyaas/Design-Assistant/actions/workflows/tauri-windows.yml). Extract it, compare the executable SHA-256 with the included checksum and run the per-user NSIS installer. Windows x64 needs WebView2. The installer uses the Microsoft download bootstrapper if the runtime is missing. The preview is unsigned.

Select **Open demo** on the first screen. The **Demo · Inspector** button in the title bar opens every listed frame and each state board. Use Settings to switch themes, change modes or reset the sample collection. The preview workflow sets `VITE_REVIEW=true`. Normal builds omit the demo entry and inspector. No account or connectivity is required to use the demo after installation.

## Architecture

- `src/app.tsx` owns route history, confirmation dialogs, job identity and mode selection. `shell.tsx` owns the title bar, sidebar and shortcuts. `ui.tsx` and `style.css` provide shared controls and theme tokens.
- `wardrobe.tsx`, `mirror.tsx`, `runway.tsx`, `model.tsx` and `modes.tsx` contain the feature views. `viewer.tsx` loads local GLB templates on demand and disposes its renderer when closed.
- `domain.ts` defines records and repository methods. `repository.ts` uses separate IndexedDB collections for Demo, Local and each Hosted URL. The webview stores the selected mode and theme. Rust handles HTTPS, Windows credentials, and restricted API methods. The webview receives no filesystem or shell permission. The fixed camera overlay runs locally.
- The nine garment photos come from the repository's Stitch samples. The runway clip is an animated crop of the Studio Walk image from Stitch. Its observations are illustrative. The shirt comes from the existing Tauri experiment. The original blazer, dress and trousers are simplified geometry. Model selection demonstrates inspection only.

## Windows checklist

All references are Windows frames. The inspector uses the route names below. The five state boards expose conditional previews. Stitch provided HTML and embedded imagery, with empty screenshot fields. Browser screenshots show the implementation. Physical verification requires a Windows machine.

| Stitch frame | Source | Route | Demo | Verification |
|---|---|---|---|---|
| Wardrobe | [node_5351988511033672236](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_5351988511033672236) | `wardrobe` | View | Pending |
| Garment Detail | [node_3951415165143433518](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_3951415165143433518) | `detail` | View | Pending |
| Add Garment | [node_7138734686104276492](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_7138734686104276492) | `import` | View | Pending |
| Import Review | [node_7464893737013317154](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_7464893737013317154) | `review` | View | Pending |
| Garment Processing | [node_16311189045792791081](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_16311189045792791081) | `processing` | View | Pending |
| Edit Garment | [node_11605509062838454206](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_11605509062838454206) | `edit` | View | Pending |
| Anchor Editor | [node_2442170471509092329](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_2442170471509092329) | `anchors` | View | Pending |
| Saved Looks | [node_14828148336065682446](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_14828148336065682446) | `looks` | View | Pending |
| Missing Garment — Saved Look | [node_2095268745401647624](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_2095268745401647624) | `repair` | View | Pending |
| Wardrobe — UI States | [node_445945030480852694](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_445945030480852694) | `wardrobeStates` | State examples | Pending |
| 3D Garment Setup | [node_4998031333916400280](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_4998031333916400280) | `setup` | View | Pending |
| 3D Processing | [node_5044700390649953940](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_5044700390649953940) | `preparing` | View | Pending |
| 3D Garment Viewer | [node_10993571661795829559](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_10993571661795829559) | `viewer` | View | Pending |
| 3D Viewer — UI States | [node_16013501568911778283](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_16013501568911778283) | `viewerStates` | State examples | Pending |
| Runway | [node_13486644086169987866](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_13486644086169987866) | `runway` | View | Pending |
| Upload Runway Video | [node_7426868541395134457](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_7426868541395134457) | `upload` | View | Pending |
| Analysis Progress | [node_12760200561730121066](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_12760200561730121066) | `analysis` | View | Pending |
| Runway Analysis & Review | [node_6321699475442568179](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_6321699475442568179) | `playback` | View | Pending |
| Runway — UI States | [node_14351140441917744197](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_14351140441917744197) | `runwayStates` | State examples | Pending |
| Settings | [node_6301145349687721263](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_6301145349687721263) | `settings` | View | Pending |
| Additional UI States | [node_17444027152844319128](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_17444027152844319128) | `generalStates` | State examples | Pending |
| Mirror — Garment Selection | [node_12971777064148940291](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_12971777064148940291) | `mirror` | View | Pending |
| Mirror — Camera Permission & Device Selection | [node_13563596581076024490](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_13563596581076024490) | `permission` | View | Pending |
| Mirror — Body Tracking Calibration | [node_4433258184675818311](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_4433258184675818311) | `calibration` | View | Pending |
| Live Mirror | [node_16595332009497295438](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_16595332009497295438) | `live` | View | Pending |
| Mirror — UI States | [node_10309099844047400706](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_10309099844047400706) | `mirrorStates` | State examples | Pending |
| Choose Operating Mode | [node_18446338589141207312](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_18446338589141207312) | `choose` | View | Pending |
| Local Setup | [node_3765400259087411588](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_3765400259087411588) | `local` | View | Pending |
| Local Setup Progress | [node_2752367507923917752](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_2752367507923917752) | `download` | View | Pending |
| Connect to Hosted Server | [node_13029657169120611137](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_13029657169120611137) | `hosted` | View | Pending |
| Operating Mode Settings | [node_5906759110696822341](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_5906759110696822341) | `mode` | View | Pending |

## Verification and rollback

The [dedicated workflow](../../.github/workflows/tauri-windows.yml) runs on changes to this app or its workflow and supports manual dispatch. It runs reproducible npm installation, type checking, a Vite build, Chromium-family browser tests and screenshots, Rust tests, NSIS packaging and a packaged process smoke check. The browser review artifact contains screenshots and the HTML test report. Builds run remotely.

On Windows, verify installation, startup, window dragging, snapping, resize, maximize, restore, keyboard shortcuts and close. Check 720×520 through 1920×1080 at 100%, 125% and 150% scaling in both themes. Test import, saved-look repair, offline restart and demo reset. Deny camera permission, switch webcams and leave the preview while permission is pending. Check clip seeking, deletion and retention, and orbit, pan, zoom, fullscreen and fallback on the target GPU. Test Hosted with a disposable server and verify the token stays in Credential Manager.

Remaining gates include real camera tracking, garment reconstruction, the managed Python worker, physical WebView2 and GPU checks, installer upgrade and uninstall, and data migration. Hosted replacement requires API support. The current client reads entire selected files into memory for upload. Job cancellation suppresses late UI results. The server has no cancellation endpoint.

Keep WinUI installed for rollback. Close the preview and open WinUI to return to its original data. The preview reads no legacy files or credentials. Any future migration requires explicit approval and verified copies.
