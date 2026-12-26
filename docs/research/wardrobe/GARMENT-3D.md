# Wardrobe research 08 — Interactive 3D garment viewer

26 December 2026 · [Wardrobe research](README.md) · [Product blueprint](../../blueprint/PRODUCT.md)

**Product decision.** Shiyas requested a new wardrobe feature: open an individual shirt, pair of trousers or other garment in an interactive 3D viewer, rotate it freely and inspect it from multiple angles. This study recommends a template-based first release, followed by a separately evaluated reconstruction mode. The viewer is not the live Mirror, an avatar, cloth simulation or a body-fitting tool.

**Evidence status.** This is a source review, repository contract inspection and a small arithmetic resource estimate. The device tests, garment fidelity tests and usability thresholds below are proposed, not completed. No 3D assets or model weights have been downloaded or evaluated for this study.

## 1. What the feature adds

A garment has a real source photograph and a transparent cutout. It can additionally have a viewable 3D representation. The user can inspect that representation, return to the original, and still use all ordinary wardrobe features. The 3D object can rotate continuously around the vertical axis, tilt, zoom and pan; provide Front, Back, Side and Reset controls as alternatives to gestures. A rotatable flat photograph alone is not 3D.

Do not make a new destination in bottom navigation. Add a **View in 3D** action to Garment Details and a **Create 3D preview** action if preparation is needed. Keep the original and cutout independently accessible.

### What the repository already supports

- [Garment contract](../../API-CONTRACT.md), [database](../../../backend/app/db.py) and [model](../../../backend/app/models.py): category, original/texture path, six 2D anchors and verification state. There is no 3D mesh, UV texture, depth capture, back-view photograph or reconstruction status in the current contract.
- The [Android and Windows plan](../../../apps/README.md) targets Kotlin/Android on Vivo Y50 (Snapdragon 665, Adreno 610) and Vivo Y30 (Helio P35, PowerVR GE8320, Android 10); WinUI 3 on an i5-4310U/HD 4400 laptop with 12 GB RAM.
- The existing mirror is a separate on-device 2D compositing pipeline. Reuse the wardrobe cutout, not the live camera renderer or its device capability decision. Existing shoulder/waist/hem anchors are two-dimensional; they cannot yield a three-dimensional garment shape or size.
- The hosted service is FastAPI + SQLite with a single user; no accounts or cloud sync in v1. A preview generated on the phone does not imply cross-device sync. The 3D feature must not change this boundary implicitly.

## 2. Existing experiences and interaction references

| Reference | Evidence from publisher | Implication for Fashyy |
| --- | --- | --- |
| [CLO-SET CONNECT 3D dress listing](https://connect.clo-set.com/detail/8dd5aa02b9554deda4d7a0f5dadf47f5) | A garment asset listing has imagery and an explicit 3D viewer action. | Keep photos as the default; open interactive 3D on demand rather than making every grid tile heavy. Do not reuse the listing's asset without an appropriate licence. |
| [Shopify product media](https://help.shopify.com/en/manual/products/product-media) | Product media can include models alongside photos and videos. | Treat 3D as one optional representation of the same garment, not the source of truth. No marketplace, AR shopping or size claim. |
| [Google model-viewer camera demos](https://modelviewer.dev/examples/stagingandcameras/) | Interactive orbit and zoom, camera framing and optional auto-rotation. | Drag to orbit, pinch/wheel to zoom, optional pan, quick named views and Reset. Auto-rotate should default off; user motion is intentional. |
| [Filament glTF viewer Android sample](https://github.com/google/filament/tree/main/android/samples) | Vendor sample loads complex models on Android. | Start from a minimal real device viewer spiked with one licensed garment GLB. It establishes a rendering route, not frame rate on Fashyy phones. |

These are interface and implementation references, not tested product comparisons. Inspect their visual examples and create an original interface and original or explicitly licensed garment meshes.

## 3. Compare methods for obtaining the model

| Method | Input and output | Strength | Limitation | Decision |
| --- | --- | --- | --- | --- |
| Pre-authored garment mesh | Category/subtype + one or more images; fixed UV-authored 3D template with a mapped texture | Repeatable geometry, cheap runtime, no training, known file complexity | Approximate shape; one photo cannot show hidden surfaces, folds, thickness or actual fit | **Start here** |
| Template deformation | Category template + front/back silhouettes, garment-specific landmarks; deformed mesh | More personalised shape while retaining topology | Requires appropriate landmarks and extra photographs; needs constraints to avoid self-intersections; flat-lay dimensions do not establish drape | Next research step if template shape errors are material |
| Multi-view photogrammetry | Many overlapping photos of a stationary garment, stable lighting, known capture setup; reconstructed geometry and texture | More actual surface evidence | Loose fabric moving between photos invalidates correspondences; plain/reflective fabric, hidden interiors and thin surfaces are hard; capture friction and computation | Optional advanced experiment |
| General image-to-3D AI | Segmented image; predicted textured mesh | More varied shapes without authoring every category; works from one view | Guesses unseen details, may merge openings/sleeves or invent patterns; GPU and licensing costs need validation | Experimental, not the first release |
| Garment-specific image-to-3D | Single image + garment template or learned prior; specialised mesh/texture | Literature addresses topology and garment structure directly | Research pipelines are not turnkey mobile features; dependencies, weights, assets, performance and rights must be audited | Future comparative study |

### Published reconstruction research

- Zhu et al., [Deep Fashion3D, ECCV 2020](https://arxiv.org/abs/2003.12753): 2,078 reconstructed models from 563 physical garment instances spanning ten categories. Uses adaptable garment templates and annotated real garments. This is a promising benchmark; dataset use and redistribution rights must be checked before obtaining or bundling any assets.
- [Single-View 3D Garment Reconstruction Using Neural Volumetric Rendering, IEEE Access 2024](https://ieeexplore.ieee.org/document/10477411/): combines predicted views and a volumetric signed-distance representation. A generated view is still an inference, not an observed back or side.
- Sarafianos et al., [Garment3DGen, 3DV 2025](https://nsarafianos.github.io/garment3dgen) ([paper](https://doi.org/10.1109/3DV66043.2025.00131)): uses an image-conditioned 3D target to deform a template while preserving structure, then produces UV textures. Useful direction for later garment-specific work. Do not infer that its research code, models or sample garment meshes are licensed for app distribution or can run on the target phones.
- [TripoSR official repository](https://github.com/VAST-AI-Research/TripoSR) and [model card](https://huggingface.co/stabilityai/TripoSR): general single-image 3D reconstruction; the model card identifies MIT licensing. Authors report sub-second reconstruction on an NVIDIA A100, **not** on the project's budget Android phones or CPU-only environment. No garment-specific fidelity or local latency benchmark has been run here.
- [COLMAP](https://github.com/colmap/colmap): BSD-licensed structure-from-motion and multi-view stereo pipeline, useful for later controlled capture experiments. Feature-poor fabrics and non-rigid motion are risks to evaluate, not a guaranteed reconstruction path.

### Critical distinction: unseen is not reconstructed

Consider two shirts with identical front photos and different back prints. A deterministic algorithm receiving only those front photos receives identical evidence for both shirts. It cannot identify which back is real. Even a convincing generative completion may be false. The same applies to side seams, pockets hidden in the photo, interior construction and fabric thickness.

The v1 viewer should therefore say **Approximate 3D preview** and indicate **Back not photographed** when the user rotates to that side. A missing back can be rendered with a neutral or sampled solid colour, not an invented matching print, seams or logo. If a back photo is later provided, use that evidence as its own texture and update the disclosure. Do not imply physical fit, exact dimensions, material properties, drape or hidden-detail accuracy.

## 4. Recommended implementation architecture

### Stage A — deterministic viewer

Start with two original, low-poly, UV-unwrapped template meshes: a fitted short-sleeve T-shirt and straight-leg trousers. Expand to long-sleeve tops, outerwear, dresses and shoes only when each template passes the same quality checks; a category may contain incompatible silhouettes. Provide a clear template selector/correction rather than stretching a sweatshirt into a T-shirt.

Use a front/back or panel-specific UV atlas, explicitly authored on each mesh. Treat seams, garment openings, inside faces and normals deliberately. Set the source photo/cutout into the observed front UV region using an aspect-preserving crop and landmark-guided affine or piecewise mapping; only accept an aligned fit. Do not apply the front photo to all sides, bake the background into fabric, or silently create stretched/duplicated prints. Mask the projection and fill unmapped UV regions with a neutral material, not transparent holes. Allow the user to align or switch template manually; reject unsuitable cutouts and retain the 2D view. No body or mannequin asset is necessary.

The existing six anchors can optionally seed front texture placement for tops after verification. A trousers template needs its own landmarks (waist, hips and leg boundaries), so do not force upper-body anchors onto it. Viewer eligibility is **separate** from live Mirror eligibility.

```text
Existing wardrobe garment (original + transparent cutout + confirmed category)
  -> select compatible UV template
  -> validate photo and match visible region
  -> user can review/correct alignment
  -> project observed texture onto front UV; fill unobserved panels neutrally
  -> render textured template locally
  -> rotate / tilt / zoom / reset / return to original
```

Prefer shipping shared base GLB meshes and mapping the existing cached textures locally for the first spike. This avoids a new inference service, account, upload or giant per-garment model file. Cache only what is necessary; reuse a template across garments. If portability or runtime material replacement proves difficult, a deterministic CPU preparation step can bake the texture into a garment-specific GLB in an explicit later job. Measure the cost before choosing that option.

### Stage B — better observed geometry and textures

Optional front/back capture: guide the user to lay or hang the same garment unchanged, keep it entirely in frame, use diffuse lighting, and include distinctive details. Confirm these are the same physical item. Add compatible front/back masks and template landmark sets. Retain the original image and both texture versions; explicitly disclose when depth and side geometry remain approximate. Try restrained template deformation with limits on displacement, UV stretching, triangle flips and collisions before using photogrammetry.

### Stage C — AI experiment (not required to make the viewer useful)

Run a single-image model such as TripoSR and one viable garment-specific method on **consented, licensed or original** samples on available hardware. Compare output to the original plus held-out photographed views and template baseline; measure memory, processing duration, mesh validity and texture fidelity. Run generation asynchronously with cancel/retry and a fixed resource budget if a suitable compute environment exists. Reject incompatible or malformed results. Never send a personal garment or worn photo to an external model service without explicit consent for that service.

### Asset format and renderers

- **Shared asset:** use binary glTF 2.0 (.glb) for portable textured meshes. The [glTF specification](https://registry.khronos.org/glTF/specs/2.0/glTF-2.0.html) defines a single-binary container; the [Khronos validator](https://github.com/KhronosGroup/glTF-Validator) checks structure, references and accessor data. It does not establish visual accuracy.
- **Android:** evaluate Google [Filament](https://google.github.io/filament/) and its [gltf-viewer sample](https://github.com/google/filament/tree/main/android/samples/gltf-viewer) in a small Kotlin native screen. GLB/model assets and textures should be local/cached. Stop render callbacks and release scene, asset, camera controls and GPU resources when leaving. Existing Mirror OpenGL ES pipeline remains independent.
- **Windows:** evaluate a bundled [model-viewer](https://github.com/google/model-viewer) component inside the existing WinUI 3 client using [WebView2 local content mapping](https://learn.microsoft.com/en-us/microsoft-edge/webview2/concepts/working-with-local-content?tabs=dotnetcsharp). It supports standard camera interactions. Keep JS, GLB, HDR/environment and textures local; no external CDN dependency, no API tokens inside web content, restrict navigation and file exposure. The i5/HD 4400 graphics driver may fall back to software rendering, so test GPU availability and responsiveness; keep the standard 2D details view as a fallback. Filament or a native Windows renderer is a separate alternative if WebView2 fails the hardware gate.
- **Asset authoring:** manually author the two starter meshes in Blender, with original geometry and licensed materials; export GLB and validate. Use neutral studio lighting and one material where practical. Audit third-party licences at pinned revisions (model-viewer package Apache-2.0, Filament source licence, model weights and template licences independently). Maintain an asset attribution list.

### Proposed extension of the data contract (not implemented)

The existing cutout and mirror contract must remain backwards compatible. For the local first version, derive/cache metadata by garment ID, source image revision/hash, template ID/version and mapping version; settings can record the chosen template. A future persisted representation may be a separate `garment_previews` record keyed to a garment, with fields:

| Field | Purpose |
| --- | --- |
| garment_id | Existing authoritative garment |
| template_id, template_version | Reproducible mesh and UV layout |
| source_revision | Invalidates the preview if the photo/cutout changes |
| method | template, multi_photo_template, reconstructed |
| observed_views | Front only, front + back, or other actually captured views |
| texture/mapping revision, optional model path | Reproducible rendering and cache identity |
| status | not_created, preparing, ready, unsupported, failed |

No API change is needed for the initial client-side experiment beyond fetching the existing cutout. If the team later persists or serves generated assets, add authenticated GET/prepare/delete endpoints via the existing service, document new MIME/size constraints and use job cancellation/idempotent retry. Never overwrite original/cutout data. Re-cropping or changing template/category must invalidate any stale 3D view. Deleting a garment should purge its per-garment derived texture, preview file, job and cache, while preserving common bundled meshes. Cache keys must not expose private file paths. Validate model resource references, reject external URIs and cap decoded dimensions/geometry; do not support arbitrary untrusted GLB imports in the first version.

## 5. UI specification

The viewer is a focused Wardrobe task, not a new primary destination.

| Screen/state | Main content and interaction |
| --- | --- |
| Garment detail | Original/cutout, existing actions and **View in 3D**; if not prepared, **Create 3D preview**. |
| Choose template / align | Garment thumbnail beside appropriate template; select version, adjust front texture placement, preview, confirm. Explain approximation. Skip this screen if an existing compatible mapping is already ready. |
| Preparing | Clear cancellable preparation/loading state; preserve the original and return to details if needed. |
| 3D viewer | Large neutral canvas with single garment, natural lighting and optional soft shadow. Drag/orbit, pinch or wheel to zoom, pan, Front/Back/Side/Reset controls. Original photo accessible, optional auto-rotate (off by default). Compact back action and accessible labels. Hide primary navbar during focused inspection. |
| Unobserved view | Display "Back not photographed" or "Unobserved surface — approximate"; do not fabricate a matching print. |
| Optional add back photo | Explicit capture from photos/camera, review whether the source matches, map the back, regenerate. This is Stage B. |
| Unsupported template / weak photo | Describe category/silhouette/inadequate photo, choose another template/photo or continue in 2D. |
| Loading or renderer failure | Label unavailable, Retry, return to 2D. Do not leave a black canvas. |
| No cached texture offline | Offer reconnect/retry without deleting garment or failing the rest of Wardrobe. |

Reuse the approved editorial Fashyy style, `#136BB3` action accent, native controls, and the floating rounded primary navigation outside focused tasks. A viewer needs geometry, not decorative AI graphics. Provide textual instructions for interaction, keyboard controls on Windows, accessible zoom/reset buttons, and reduced-motion support.

## 6. Resource budget: arithmetic, not device measurements

A texture expands when decoded, even if the downloaded PNG/GLB is small. With RGBA8 (four bytes per pixel), a 1024×1024 texture requires 4 MiB without mip levels; a 2048×2048 texture requires 16 MiB. A full mip chain multiplies that by approximately 4/3: 5.33 MiB versus 21.33 MiB. Two independent 2048 textures with mipmaps would require roughly 42.67 MiB before mesh, render surfaces and other allocations. Actual renderer formats, compression and allocation overhead alter residency. This illustrates why a modest atlas and single-asset scene are preferable on the floor device.

Reproduce the estimate (no libraries required):

```python
for edge in (512, 1024, 2048):
    base = edge * edge * 4
    mip = sum(max(1, edge >> i)**2 * 4 for i in range(edge.bit_length()))
    print(edge, round(base / 2**20, 3), round(mip / 2**20, 3))
```

The [Khronos KTX2 / Basis Universal guidance](https://www.khronos.org/ktx/) describes compressed texture distribution and GPU-compatible transcoding; evaluate KTX2 only after measuring plain GLB/texture behaviour on both target renderers.

**Initial budgets to test:** one mesh at a time, 5k–20k triangles per template, one 1024² atlas where practical, 1–3 MiB target asset download (not assumed), 30 fps median during interaction (33.33 ms frame budget), useful first view in ≤2 s from cache. On the Vivo Y30 and HD 4400, compare 512²/1024² textures, simplified lighting/shadows and rendering only on interaction; if still unusable, retain 2D rather than blocking the wardrobe. These numbers are test targets, not verified capability limits or results.

## 7. Validation plan and milestone gates

### G0 — validate two original GLBs

Create a T-shirt and trousers fixture with documented UV regions and an unmistakable checker/stripe test texture. Verify front, back, side, collar/waist openings, normals, mesh bounds, invalid triangles, and texture orientation. Run the [glTF Validator](https://github.khronos.org/glTF-Validator) locally in the browser, or with its packaged CLI:

```sh
gltf_validator -r shirt.glb
gltf_validator -r trousers.glb
```

Do not upload private source garments to external sites; the validator's documented web tool operates client-side, but original synthetic fixtures suffice. A valid asset is only a format gate; review visual mesh quality separately.

### G1 — viewer and performance

Load same two GLBs on Vivo Y50, Vivo Y30 and Windows i5/HD 4400. Record renderer/GPU and driver, asset sizes, triangle count, texture resolution, cold and cached time to first visible model, p50/p95 interactive frame time, peak memory, dropped frames and resource cleanup. Use repeated rotate/pinch/reset for 60 seconds and a sustained 10-minute run; test low-memory conditions, background/reopen, orientation, corrupt/missing textures and offline cache. Compare at least three runs per device. Report results independently; no extrapolated phone FPS.

### G2 — photo fidelity

Use at least 12 consented or original test garments (six tops and six bottoms across plain/printed/light/dark and different silhouettes). Take front, back and side photos under controlled light, but withhold back/side from front-only preparation. Compare:
1. 2D photo baseline (what users already have).
2. Template + front only.
3. Template + front/back in Stage B.
4. Optional AI output if hardware and licence review pass.

Measure front landmark reprojection error normalized by garment width; report visible silhouette overlap with photos captured at equivalent framing; inspect print/logos, colour, seams, aspect ratio and distortion with a reviewer. Evaluate hidden surface separately. Do not use front image similarity alone as proof of 3D accuracy. Include wrong-category and layered/cropped-photo cases, and report rejected/unsupported items as coverage rather than hiding them.

### G3 — usefulness, privacy and integration

Ask models to find an item, open 3D, inspect front/back, understand what was not photographed, and return to the original. Compare time and success against 2D only. Test keyboard/touch controls and text scaling. Check that at least 8/10 pilot participants complete the inspection without help and correctly recognise that the preview does not establish fit or unseen physical details (proposal). Verify viewer and wardrobe work with offline caches, no new data upload in Stage A, and deletion evicts derived assets. Require no regression to import, Look Builder, live Mirror and Runway; do not condition the basic wardrobe on 3D.

## 8. Recommendation and next decisions

1. Add the 3D viewer as a planned wardrobe feature on Android and evaluate the same viewer on the Windows companion, independently of the Android live-mirror gate.
2. First build a real GLB orbit viewer with two licensed/original templates and an image-to-front-UV mapping. It should show a real rotatable mesh, not a 2D card made to rotate.
3. Only extend garment categories and optional back capture after the performance and fidelity gates. Treat AI reconstruction as future research unless hardware, code/weight/asset licences and reliable results are established.
4. After approving this study, update the formal product, architecture, release plan and design blueprints with an agreed scope. This research edit intentionally does not claim that the implementation or existing release milestones have changed.

To reproduce the source review, open the linked [Filament sample](https://github.com/google/filament/tree/main/android/samples/gltf-viewer), [model-viewer camera examples](https://modelviewer.dev/examples/stagingandcameras/), [glTF validator](https://github.com/KhronosGroup/glTF-Validator), and reconstruction papers above; use the arithmetic snippet for the texture calculation and G0–G3 for future measured evidence.
