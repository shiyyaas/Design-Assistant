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


## Native coverage

| Platform | Stitch frame | Route or state | Implementation |
|---|---|---|---|
| Android | [Wardrobe](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_7535803963396614099) | Clothes | Native · Build passed · device checks pending |
| Android | [Mirror](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_6902806265727041394) | Mirror | Native · Build passed · device checks pending |
| Android | [Garment Detail](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_5993225268468781953) | Detail | Native · Build passed · device checks pending |
| Android | [Add Garment](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_13664342332833666430) | Import | Native · Build passed · device checks pending |
| Android | [Mirror — Camera Permission](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_3385856949882739332) | Permission | Native · Build passed · device checks pending |
| Android | [Live Mirror](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_14738400528398634974) | Live | Demo · Build passed · device checks pending |
| Android | [Anchor Editor](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_5002512945570577359) | Anchors | Native · Build passed · device checks pending |
| Android | [Mirror — UI States](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_16795464825556239582) | MirrorStates | Demo · Build passed · device checks pending |
| Android | [Runway](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_9984980575402523490) | Runs | Native · Build passed · device checks pending |
| Android | [Upload Runway Video](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_9537082424345687212) | Upload | Native · Build passed · device checks pending |
| Android | [Analysis Progress](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_1174752724450621141) | Analysis | Native · Build passed · device checks pending |
| Android | [Runway Analysis & Review](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_5641727060518937128) | Review | Native · Build passed · device checks pending |
| Android | [Runway — UI States](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_7495316122005097488) | RunStates | Native · Build passed · device checks pending |
| Android | [Garment Processing](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_13117836976489363491) | Processing | Native · Build passed · device checks pending |
| Android | [Import Review](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_819908156137989437) | Confirm | Native · Build passed · device checks pending |
| Android | [Saved Looks](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_4233579635741296131) | Looks | Native · Build passed · device checks pending |
| Android | [Look Builder](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_288958887566384231) | Builder | Native · Build passed · device checks pending |
| Android | [Wardrobe — UI States](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_1544969001173591298) | ClosetStates | Native · Build passed · device checks pending |
| Android | [3D Garment Viewer](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_2643577565625495100) | Viewer | Demo · Build passed · device checks pending |
| Android | [3D Garment Setup](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_2587433613080316081) | Setup | Demo · Build passed · device checks pending |
| Android | [3D Processing](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_5828824303318785683) | Preparing | Demo · Build passed · device checks pending |
| Android | [Settings](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_11762223785419451753) | Settings | Native · Build passed · device checks pending |
| Android | [Edit Garment](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_10475190129311563249) | Edit | Native · Build passed · device checks pending |
| Android | [Missing Garment — Saved Look](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_7213500802261912562) | Repair | Native · Build passed · device checks pending |
| Android | [Additional UI States](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_15984264693023376731) | Dialogs | Native · Build passed · device checks pending |
| Windows | [Wardrobe](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_5351988511033672236) | Clothes | Native · Build passed · interactive checks pending |
| Windows | [Garment Detail](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_3951415165143433518) | Detail | Native · Build passed · interactive checks pending |
| Windows | [Add Garment](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_7138734686104276492) | Import | Native · Build passed · interactive checks pending |
| Windows | [Import Review](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_7464893737013317154) | Confirm | Native · Build passed · interactive checks pending |
| Windows | [Garment Processing](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_16311189045792791081) | Processing | Native · Build passed · interactive checks pending |
| Windows | [Edit Garment](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_11605509062838454206) | Edit | Native · Build passed · interactive checks pending |
| Windows | [Anchor Editor](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_2442170471509092329) | Anchors | Native · Build passed · interactive checks pending |
| Windows | [Saved Looks](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_14828148336065682446) | Looks | Native · Build passed · interactive checks pending |
| Windows | [Missing Garment — Saved Look](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_2095268745401647624) | Repair | Native · Build passed · interactive checks pending |
| Windows | [Wardrobe — UI States](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_445945030480852694) | ClosetStates | Native · Build passed · interactive checks pending |
| Windows | [3D Garment Setup](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_4998031333916400280) | Setup | Demo · Build passed · interactive checks pending |
| Windows | [3D Processing](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_5044700390649953940) | Preparing | Demo · Build passed · interactive checks pending |
| Windows | [3D Garment Viewer](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_10993571661795829559) | Viewer | Demo · Build passed · interactive checks pending |
| Windows | [3D Viewer — UI States](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_16013501568911778283) | ViewerStates | Demo · Build passed · interactive checks pending |
| Windows | [Runway](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_13486644086169987866) | Runs | Native · Build passed · interactive checks pending |
| Windows | [Upload Runway Video](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_7426868541395134457) | Upload | Native · Build passed · interactive checks pending |
| Windows | [Analysis Progress](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_12760200561730121066) | Analysis | Native · Build passed · interactive checks pending |
| Windows | [Runway Analysis & Review](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_6321699475442568179) | Review | Native · Build passed · interactive checks pending |
| Windows | [Runway — UI States](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_14351140441917744197) | RunStates | Native · Build passed · interactive checks pending |
| Windows | [Settings](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_6301145349687721263) | Settings | Native · Build passed · interactive checks pending |
| Windows | [Additional UI States](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_17444027152844319128) | Dialogs | Native · Build passed · interactive checks pending |
| Windows | [Mirror — Garment Selection](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_12971777064148940291) | Mirror | Native · Build passed · interactive checks pending |
| Windows | [Mirror — Camera Permission & Device Selection](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_13563596581076024490) | Permission | Native · Build passed · interactive checks pending |
| Windows | [Mirror — Body Tracking Calibration](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_4433258184675818311) | Calibration | Demo · Build passed · interactive checks pending |
| Windows | [Live Mirror](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_16595332009497295438) | Live | Demo · Build passed · interactive checks pending |
| Windows | [Mirror — UI States](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_10309099844047400706) | MirrorStates | Demo · Build passed · interactive checks pending |
| Android | [Choose Operating Mode](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_12257374876413888400) | Choose | Native · Build passed · device checks pending |
| Android | [Local Setup](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_277276523181884503) | Local | Native · Build passed · device checks pending |
| Android | [Local Setup Progress](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_4114478724749122946) | Download | Demo · Build passed · device checks pending |
| Android | [Connect to Hosted Server](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_15915368921390920722) | Hosted | Native · Build passed · device checks pending |
| Android | [Operating Mode Settings](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_4434294544188090628) | Mode | Native · Build passed · device checks pending |
| Windows | [Choose Operating Mode](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_18446338589141207312) | Choose | Native · Build passed · interactive checks pending |
| Windows | [Local Setup](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_3765400259087411588) | Local | Native · Build passed · interactive checks pending |
| Windows | [Local Setup Progress](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_2752367507923917752) | Download | Demo · Build passed · interactive checks pending |
| Windows | [Connect to Hosted Server](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_13029657169120611137) | Hosted | Native · Build passed · interactive checks pending |
| Windows | [Operating Mode Settings](https://stitch.withgoogle.com/projects/18070653611072899440?node-id=node_5906759110696822341) | Mode | Native · Build passed · interactive checks pending |

## Flow and interaction checks before coding

- Wardrobe → Add → Processing → Import Review → Detail → Edit/Anchor Editor; replacement invalidates anchors and derived 3D.
- Wardrobe → Saved Looks → missing-item warning → replace/remove or resolve set; Android-only full builder.
- Detail → 3D Setup → Processing → Viewer → original; cancel/retry, unsupported and missing assets.
- Mirror → garment selection → permissions (webcam choice on desktop) → calibration → live → stop/return; verify tracking lost, multiple people, device unsupported and privacy.
- Runway → Upload → Progress → Review → Library; verify cancellation, seeking, abstention, expiry/deletion.
- Settings accessible without an account; verify destructive confirmations, offline/error/recovery, keyboard/focus, contrast, 200% text and resize.


## Design decisions

Use the actual frame tokens (Inter, JetBrains Mono, black on white, #666 secondary text, #F5F5F5 panels, #E5E5E5 dividers, 8 px corners). Use the capsule on Android and a sidebar on Windows. Product rules take precedence for seven-day retention, single-clip analysis, HTTPS, and missing items in saved looks. Device and model availability must reflect the selected provider.
