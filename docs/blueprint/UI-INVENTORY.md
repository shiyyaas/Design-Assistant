# Fashyy — Stitch UI inventory and handoff

The [Stitch project](https://stitch.withgoogle.com/projects/18070653611072899440) returned **30 Android and 31 Windows frames**. All 61 HTML references were retrieved through MCP, including the ten mode frames. The screenshot fields were empty. The 390 and 1440 px widths are references for responsive layouts. State boards map to conditional views and dialogs within the associated flows.

## Confirmed design and scope decisions

| Area | V1 |
|---|---|
| Android navigation | Floating rounded iOS-inspired capsule: Wardrobe, Mirror, Runway; settings reached separately. Focused tasks hide main navigation. |
| Windows navigation | Collapsible sidebar: Wardrobe, Mirror, Runway; Settings anchored separately at the bottom. |
| Wardrobe | Import/processing/review, detail, name/category edits, replace photo, anchors, delete. Cancel jobs and preserve recoverable input. |
| Looks | Saved looks on both; full Look Builder Android only. Missing alert, replace/remove individual pieces or resolve entire set. |
| 3D | Setup, processing, interactive standalone garment viewer; approximate template/GLB baseline; unsupported/failure fallback; optional back photo when supported. Both platforms, gated by validation. No fit or drape prediction. |
| Mirror | Android camera and Windows webcam; Windows device selection/calibration. Local processing; permission only on entry; stop on exit; capability gate on each target. Supported garment categories only. |
| Runway | One-clip analysis, timeline/seek, evidence and uncertainty; no arbitrary scores; cancellation, retention, delete. Session comparison deferred. |
| Settings | Theme, privacy, storage, seven-day runway retention, data deletion, licenses/version; no login/account/profile or cloud sync. |
| Backend | Extend as necessary; running contract remains authoritative until changes are implemented/tested. |


## Official Windows Tauri application

See the [Tauri checklist](../../apps/desktop-tauri/README.md#windows-checklist) for the separate React routes, state previews and verification. The original Windows entries below describe the legacy WinUI implementation.

## Native coverage

The CI results refer to commit `5d6bc03` and cover builds and automated tests. See [progress](PROGRESS.md) for artifact links.

| Platform | Stitch frame | Native component or state | Provider and dependency | Verification |
|---|---|---|---|---|
| Android | [Wardrobe](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_7535803963396614099) | Wardrobe / Clothes | Hosted garments · manual Local | Build passed · device checks pending |
| Android | [Mirror](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_6902806265727041394) | Mirror / Mirror | Native camera · fixed overlay · tracking pending | Build passed · device checks pending |
| Android | [Garment Detail](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_5993225268468781953) | Wardrobe / Detail | Hosted garments · manual Local | Build passed · device checks pending |
| Android | [Add Garment](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_13664342332833666430) | Wardrobe / Import | Hosted garments · manual Local | Build passed · device checks pending |
| Android | [Mirror — Camera Permission](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_3385856949882739332) | Mirror / Permission | Native camera · fixed overlay · tracking pending | Build passed · device checks pending |
| Android | [Live Mirror](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_14738400528398634974) | Mirror / Live | Native camera · fixed overlay · tracking pending | Build passed · device checks pending |
| Android | [Anchor Editor](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_5002512945570577359) | Edit / Anchors | Hosted garments · manual Local | Build passed · device checks pending |
| Android | [Mirror — UI States](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_16795464825556239582) | Mirror / Mirror / camera / error states | Native camera · fixed overlay · tracking pending | Build passed · device checks pending |
| Android | [Runway](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_9984980575402523490) | RunwayScreen / Runs | Hosted analysis · local playback | Build passed · device checks pending |
| Android | [Upload Runway Video](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_9537082424345687212) | RunwayScreen / Upload | Hosted analysis · local playback | Build passed · device checks pending |
| Android | [Analysis Progress](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_1174752724450621141) | RunwayScreen / Analysis | Hosted analysis · local playback | Build passed · device checks pending |
| Android | [Runway Analysis & Review](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_5641727060518937128) | RunwayScreen / Review | Hosted analysis · local playback | Build passed · device checks pending |
| Android | [Runway — UI States](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_7495316122005097488) | RunwayScreen / Runway / playback / errors | Hosted analysis · local playback | Build passed · device checks pending |
| Android | [Garment Processing](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_13117836976489363491) | Wardrobe / Processing | Hosted garments · manual Local | Build passed · device checks pending |
| Android | [Import Review](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_819908156137989437) | Edit / Confirm | Hosted garments · manual Local | Build passed · device checks pending |
| Android | [Saved Looks](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_4233579635741296131) | Looks / Looks | Hosted Looks · local records | Build passed · device checks pending |
| Android | [Look Builder](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_288958887566384231) | Looks / Builder | Hosted Looks · local records | Build passed · device checks pending |
| Android | [Wardrobe — UI States](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_1544969001173591298) | Wardrobe / Catalogue / Edit / confirmation | Hosted garments · manual Local | Build passed · device checks pending |
| Android | [3D Garment Viewer](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_2643577565625495100) | ModelScreen / Viewer | Procedural demo · photo fallback | Build passed · device checks pending |
| Android | [3D Garment Setup](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_2587433613080316081) | ModelScreen / Setup | Procedural demo · photo fallback | Build passed · device checks pending |
| Android | [3D Processing](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_5828824303318785683) | ModelScreen / Preparing | Procedural demo · photo fallback | Build passed · device checks pending |
| Android | [Settings](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_11762223785419451753) | Modes / Settings | Device preferences and readiness | Build passed · device checks pending |
| Android | [Edit Garment](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_10475190129311563249) | Edit / Edit | Hosted garments · manual Local | Build passed · device checks pending |
| Android | [Missing Garment — Saved Look](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_7213500802261912562) | Looks / Repair | Hosted Looks · local records | Build passed · device checks pending |
| Android | [Additional UI States](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_15984264693023376731) | WardrobeApp / Settings / confirmations / errors | Client state and confirmations | Build passed · device checks pending |
| Windows | [Wardrobe](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_5351988511033672236) | Wardrobe.cs / Clothes | Hosted garments · manual Local | Build passed · interactive checks pending |
| Windows | [Garment Detail](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_3951415165143433518) | Wardrobe.cs / Detail | Hosted garments · manual Local | Build passed · interactive checks pending |
| Windows | [Add Garment](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_7138734686104276492) | Wardrobe.cs / Import | Hosted garments · manual Local | Build passed · interactive checks pending |
| Windows | [Import Review](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_7464893737013317154) | Wardrobe.cs / Confirm | Hosted garments · manual Local | Build passed · interactive checks pending |
| Windows | [Garment Processing](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_16311189045792791081) | Wardrobe.cs / Processing | Hosted garments · manual Local | Build passed · interactive checks pending |
| Windows | [Edit Garment](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_11605509062838454206) | Wardrobe.cs / Edit | Hosted garments · manual Local | Build passed · interactive checks pending |
| Windows | [Anchor Editor](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_2442170471509092329) | Wardrobe.cs / Anchors | Hosted garments · manual Local | Build passed · interactive checks pending |
| Windows | [Saved Looks](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_14828148336065682446) | SavedLooks.cs / Looks | Hosted Looks · local records | Build passed · interactive checks pending |
| Windows | [Missing Garment — Saved Look](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_2095268745401647624) | SavedLooks.cs / Repair | Hosted Looks · local records | Build passed · interactive checks pending |
| Windows | [Wardrobe — UI States](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_445945030480852694) | Wardrobe.cs / Catalogue / Edit / confirmation | Hosted garments · manual Local | Build passed · interactive checks pending |
| Windows | [3D Garment Setup](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_4998031333916400280) | Model.cs / Setup | Procedural demo · photo fallback | Build passed · interactive checks pending |
| Windows | [3D Processing](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_5044700390649953940) | Model.cs / Preparing | Procedural demo · photo fallback | Build passed · interactive checks pending |
| Windows | [3D Garment Viewer](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_10993571661795829559) | Model.cs / Viewer | Procedural demo · photo fallback | Build passed · interactive checks pending |
| Windows | [3D Viewer — UI States](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_16013501568911778283) | Model.cs / Model setup / viewer | Procedural demo · photo fallback | Build passed · interactive checks pending |
| Windows | [Runway](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_13486644086169987866) | Runway.cs / Runs | Hosted analysis · local playback | Build passed · interactive checks pending |
| Windows | [Upload Runway Video](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_7426868541395134457) | Runway.cs / Upload | Hosted analysis · local playback | Build passed · interactive checks pending |
| Windows | [Analysis Progress](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_12760200561730121066) | Runway.cs / Analysis | Hosted analysis · local playback | Build passed · interactive checks pending |
| Windows | [Runway Analysis & Review](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_6321699475442568179) | Runway.cs / Review | Hosted analysis · local playback | Build passed · interactive checks pending |
| Windows | [Runway — UI States](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_14351140441917744197) | Runway.cs / Runway / playback / errors | Hosted analysis · local playback | Build passed · interactive checks pending |
| Windows | [Settings](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_6301145349687721263) | Modes.cs / Settings | Device preferences and readiness | Build passed · interactive checks pending |
| Windows | [Additional UI States](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_17444027152844319128) | MainWindow / Settings / confirmations / errors | Client state and confirmations | Build passed · interactive checks pending |
| Windows | [Mirror — Garment Selection](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_12971777064148940291) | Mirror.cs / Mirror | Native camera · fixed overlay · tracking pending | Build passed · interactive checks pending |
| Windows | [Mirror — Camera Permission & Device Selection](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_13563596581076024490) | Mirror.cs / Permission | Native camera · fixed overlay · tracking pending | Build passed · interactive checks pending |
| Windows | [Mirror — Body Tracking Calibration](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_4433258184675818311) | Mirror.cs / Calibration | Native camera · fixed overlay · tracking pending | Build passed · interactive checks pending |
| Windows | [Live Mirror](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_16595332009497295438) | Mirror.cs / Live | Native camera · fixed overlay · tracking pending | Build passed · interactive checks pending |
| Windows | [Mirror — UI States](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_10309099844047400706) | Mirror.cs / Mirror / camera / error states | Native camera · fixed overlay · tracking pending | Build passed · interactive checks pending |
| Android | [Choose Operating Mode](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_12257374876413888400) | Modes / Choose | Device preferences and readiness | Build passed · device checks pending |
| Android | [Local Setup](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_277276523181884503) | Modes / Local | Device preferences and readiness | Build passed · device checks pending |
| Android | [Local Setup Progress](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_4114478724749122946) | Modes / Download | Development simulation | Build passed · device checks pending |
| Android | [Connect to Hosted Server](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_15915368921390920722) | Modes / Hosted | HTTPS and token storage | Build passed · device checks pending |
| Android | [Operating Mode Settings](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_4434294544188090628) | Modes / Mode | Device preferences and readiness | Build passed · device checks pending |
| Windows | [Choose Operating Mode](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_18446338589141207312) | Modes.cs / Choose | Device preferences and readiness | Build passed · interactive checks pending |
| Windows | [Local Setup](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_3765400259087411588) | Modes.cs / Local | Device preferences and readiness | Build passed · interactive checks pending |
| Windows | [Local Setup Progress](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_2752367507923917752) | Modes.cs / Download | Development simulation | Build passed · interactive checks pending |
| Windows | [Connect to Hosted Server](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_13029657169120611137) | Modes.cs / Hosted | HTTPS and token storage | Build passed · interactive checks pending |
| Windows | [Operating Mode Settings](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_5906759110696822341) | Modes.cs / Mode | Device preferences and readiness | Build passed · interactive checks pending |

## Flow and interaction checks before coding

- Wardrobe → Add → Processing → Import Review → Detail → Edit/Anchor Editor; replacement invalidates anchors and derived 3D.
- Wardrobe → Saved Looks → missing-item warning → replace/remove or resolve set; Android-only full builder.
- Detail → 3D Setup → Processing → Viewer → original; cancel/retry, unsupported and missing assets.
- Mirror → garment selection → permissions (webcam choice on desktop) → calibration → live → stop/return; verify tracking lost, multiple people, device unsupported and privacy.
- Runway → Upload → Progress → Review → Library; verify cancellation, seeking, abstention, expiry/deletion.
- Settings accessible without an account; verify destructive confirmations, offline/error/recovery, keyboard/focus, contrast, 200% text and resize.


## Remaining verification and gaps

The inventory maps each frame to a code path. State boards cover several scenarios. In particular, the camera flows provide permission, unavailable-device and recovery states. Automated alignment, low-light, tracking-loss and reduced-performance feedback need a tracking provider. 3D demos support rotation, zoom and original photos. Source texture mapping and additional views require the preparation provider. Hosted replacement and cancellation require new service endpoints. Windows still needs a visual and keyboard pass across window sizes. Android needs the planned Vivo Y30 check.

## Design decisions

Use the actual frame tokens (Inter, JetBrains Mono, black on white, #666 secondary text, #F5F5F5 panels, #E5E5E5 dividers, 8 px corners). Use the capsule on Android and a sidebar on Windows. Product rules take precedence for seven-day retention, single-clip analysis, HTTPS, and missing items in saved looks. Device and model availability must reflect the selected provider.
