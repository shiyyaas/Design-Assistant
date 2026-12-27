# Fashyy — 3D garment research and implementation plan

**Date:** 26 December 2026 · **Status:** proposed plan; experiments pending  
**Companion:** [3D viewer research](GARMENT-3D.md) · [Wardrobe research](README.md) · [Target clients](../../../apps/README.md)

**Scope update (27 December 2026):** 3D inspection is now a v1 target for Android and Windows. Research/benchmark and implementation selection gates remain open; no tested claims or production implementation are implied.

## Objective

Determine the best practical way for a user to open a shirt, trousers or another owned garment in Fashyy and inspect a real rotatable 3D representation. Evaluate whether photo-conditioned reconstruction creates enough value beyond category templates to justify its computation, fidelity risks and complexity. A viewer is separate from the Android live Mirror and from the runway analyzer.

Target Android first across available device cohorts (Vivo Y50/Y30 are examples, not exclusive targets), then the i5-4310U, HD 4400 Windows companion. Do not assume a cloud GPU, paid third-party service, account system or device sync. Keep the source garment photograph accessible and label unknown geometry.

## Research sequence and deliverables

| Phase | Work | Evidence / deliverable | Decision |
| --- | --- | --- | --- |
| 1. Product discovery | Compare garment CAD, consumer image-to-3D tools, marketplace/product viewers and wardrobe workflows. Record screenshots, source views required, orbit/zoom interaction, outputs, privacy and payment requirements. | Product audit + reference board | Which interaction patterns and input requirements suit personal wardrobes? |
| 2. GitHub and literature audit | Inspect actual repositories, paper, dependencies, example inputs, output assets, pinned revisions, licences of code/weights/datasets/assets, reproducibility and compute requirements. | Repository comparison matrix and shortlisting notes | Reject candidates that cannot be reproduced, have unsuitable rights or lack supported hardware. |
| 3. Data and benchmark | Assemble same 12–24 consented/original garments photographed front/back/side, including plain, printed, long sleeve, trousers and hard cases. Separate observed inputs from held-out reference photos. | Sample manifest, capture guide, test cases and evaluation rubric | Establish fair comparison and ground truth for visible surfaces. |
| 4. Baseline 3D viewer | Author original UV-authored T-shirt and trousers GLBs in Blender; implement isolated viewer spike and test interactions, rendering and cleanup. | Validated GLB fixtures, test harness, frame timing and screenshots | Confirm a real 3D renderer works independently of generating geometry. |
| 5. Texture and reconstruction experiments | Compare fixed UV template, photo-conditioned template mapping, multi-view or deformation and one practical image-to-3D model if compute is available. Keep same input/held-out photos. | Side-by-side images, asset outputs, error/refusal cases and per-method benchmark | Determine the best fidelity/cost trade-off; reject uncertain invented details. |
| 6. Product integration design | Select implementation from evidence, define UI flow, data lifecycle, cache/fallback, and backend changes only if needed. Validate across the available Android cohort and the Windows laptop. | Architecture decision record, UI spec, implementation checklist and acceptance criteria | Approve a bounded v1 and future work before merging production code. |

Do the phases in order; Phase 4 can run independently of expensive Phase 5 generation. Preserve the working Wardrobe/Looks/Mirror/Runway flows. Research and isolated spikes do not modify production client code or release milestones until a decision is agreed.

## Existing products and what to study

| Product | Why inspect | Specific question |
| --- | --- | --- |
| [CLO](https://www.clo3d.com/en/product/clo) / [CLO-SET 3D viewer](https://style.clo-set.com/service/features) | Professional garment construction; publisher describes viewing, rotating and zooming garment files. | How does a standalone garment inspection differ from a fitted or simulated garment? |
| [Style3D Atelier](https://atelier.style3d.com/) | Pattern-based digital apparel authoring and physical simulation. | Which realistic details require actual patterns, fabrics or human modelling instead of a single photograph? |
| [CLO-SET CONNECT](https://connect.clo-set.com/detail/8dd5aa02b9554deda4d7a0f5dadf47f5) and [Shopify product media](https://help.shopify.com/en/manual/products/product-media) | Optional 3D next to original product photos. | How are media types, loading, navigation and viewer controls communicated? |
| [Tripo Studio](https://www.tripo3d.ai/product-doc/studio/getting-started/quick-start) / [Meshy texturing](https://docs.meshy.ai/en/webapp/guides/3d-model/ai-texturing) | Image-conditioned creation, texture editing, model inspection and export. | How much user correction is necessary? Does a generated view preserve real prints and openings or invent them? What are access, cost and privacy constraints? |
| [Google model-viewer examples](https://modelviewer.dev/examples/stagingandcameras/) | Public reference for camera orbit and zoom. | Which viewer controls are necessary on phone and keyboard/mouse? |

These are desk-review targets, not a ranking or a claim of installed-app testing. Do not purchase assets or upload personal photos to these services without user consent. Provider documentation is not evidence of accuracy.

## GitHub shortlist

| Repository / paper | Research purpose | Compute / rights / feasibility check |
| --- | --- | --- |
| [google/filament](https://github.com/google/filament) | Native Android GLB rendering | Run official sample across available Android device profiles; check ABI, GPU backend, release lifecycle and dependency licence. |
| [google/model-viewer](https://github.com/google/model-viewer) | Windows WebView2 viewer candidate | Bundle locally; inspect WebGL/GPU status, orbit/reset, memory, offline behaviour, Apache-2.0 package licence at pinned version. |
| [Khronos glTF-Validator](https://github.com/KhronosGroup/glTF-Validator) | Check geometry and texture package format | Validate all .glb results; separate runtime renderer and visual fidelity checks. |
| [TripoSR](https://github.com/VAST-AI-Research/TripoSR) · [model card](https://huggingface.co/stabilityai/TripoSR) | First general single-image reconstruction comparison | Upstream advertises MIT model licence; verify dependencies, actual runtime and garment fidelity. Published A100 speed is not a CPU/mobile benchmark. |
| [InstantMesh](https://github.com/TencentARC/InstantMesh) | Sparse-view generated-image mesh reconstruction | Inspect Apache-2.0 repository and separate weights/dependencies, GPU/VRAM and texture export. |
| [Garment3DGen](https://github.com/nsarafianos/Garment3DGen) · [paper/project](https://nsarafianos.github.io/garment3dgen) | Most directly relevant template deformation and texture study | Upstream README specifies CUDA 11.8/Python 3.8 and dependencies including nvdiffrast, PyTorch3D and Fashion-CLIP, with generated target meshes from InstantMesh. Its [CC BY-NC 4.0 licence](https://github.com/nsarafianos/Garment3DGen/blob/main/LICENSE.md) is a product-distribution constraint. Reference the research; do not incorporate its code or assets into a commercially oriented release without verifying suitable permissions. |
| [TRELLIS](https://github.com/microsoft/TRELLIS) / [TRELLIS.2](https://github.com/microsoft/TRELLIS.2) | Higher-complexity image-to-3D comparison | Large pretrained models; audit weights, dependencies, GPU requirements and availability before any test. Not assumed to run on the target laptop. |
| [COLMAP](https://github.com/colmap/colmap) | Multi-view photogrammetry experiment | Requires many overlapping observations, stable fabric and background/camera setup; test plain/reflective cloth and missing regions. |
| [Deep Fashion3D](https://arxiv.org/abs/2003.12753) | Garment-specific dataset and prior reconstruction research | Verify access and asset/data permissions, split by physical garment to prevent inflated comparisons. Use original fixtures if rights or data access are unclear. |

For each repository record actual checked-out commit, release/maintenance evidence, instructions, input, output, dependencies, hardware, code/weight/data licence and any blocker. Build/test isolated examples only when dependencies and resources are available; otherwise record **not run**, not a fabricated result. Do not choose by stars.

## Fair technical comparison

Keep A and B as minimum viable alternatives; C and D proceed only if the required data and compute are available.

| Candidate | Input | What it creates | Main risk |
| --- | --- | --- | --- |
| A: original UV template | Category + front cutout | Real mesh with known front texture and neutral unknown back | Generic silhouette |
| B: template + front/back | Two captures + panel mapping | Real mesh with two observed textures, optional constrained deformation | Mapping alignment and incorrect side shape |
| C: general image-to-3D | Same front cutout | Predicted 3D mesh and texture | Hallucinated backs, collapsed garment openings, GPU/latency |
| D: garment-specific or multi-view | Template + image(s), or many stationary garment views | Reconstructed/deformed mesh and UVs | CUDA requirements, capture friction, topology/licence complexity |

Use 2D original photo as the control. For every variant record source photos used, hidden reference views, status/coverage, front colour and print preservation, silhouette overlap where comparable, landmark error normalized by garment width, opening/topology defects, non-manifold/invalid geometry, unseen-surface disclosure, model size, preparation time and peak CPU/GPU memory. On devices record frame-time median and p95, cache load and first render, dropped frames and resource cleanup. Blind-review garment identity and note user correction time; do not score fashion or fit.

Use at least 12 garments, three repeated performance trials per device, held-out back/side photos, consistent camera/lighting for evaluation, and separate rows for refusals. For real dimensions/geometry accuracy, require independently measured geometry or an appropriate ground-truth 3D reference; 2D reprojection alone cannot prove 3D correctness. Report sample count, environments, failure examples, command/config and raw measurements. A no-GPU experiment blocker is a valid result.

## Selection and implementation gate

Hard gates before ranking: rights compatible with chosen release scope, valid usable GLB on the renderer, no unsupported quality claim, deterministic deletion/cache behaviour, fallback to the original, no regression to wardrobe/mirror. Benchmark targets inherited from [GARMENT-3D.md](GARMENT-3D.md): a cached first view within 2 s, 30 fps median interaction target, single compact asset and useful real-device responsiveness. These are goals, not current results. If a phone cannot support the viewer, allow 2D without losing wardrobe access.

After passing hard gates, weight proposed decision criteria (not measured scores): visible fidelity 30%, device performance and memory 25%, user capture/correction effort 20%, reproducibility and maintenance 15%, unknown-view honesty 10%. Compare candidate quality against the simpler baseline. The AI route only wins if observed benefits justify the compute, licence and accuracy risks.

**Suggested implementation order (provisional):**
1. Shared original GLB templates in separate research fixture directory; native Android viewer and Windows viewer experiment.
2. Photo-to-front UV alignment from existing wardrobe cutout, explicit unknown back material, original image toggle.
3. Optional additional back capture or limited template deformation after baseline testing.
4. Only then evaluate integrating a model-generated GLB pathway. Keep any expensive job cancellable and optional; do not require internet for a cached model.
5. Add **View in 3D** to Garment Details; no extra navbar destination. Viewer has drag, zoom, tilt, front/back/side/reset and back-to-photo actions. Show source/provenance, unsupported/error state and user correction. Maintain separate preview/mirror eligibility.
6. Add proposed preview metadata/caching or API extension only when justified: garment ID, source revision, template/model version, method, observed views, status. Evict derived files on delete or edit. No account requirement.

## Main limitations to resolve

- Single-image unseen geometry, fabric and print cannot be verified; a convincing generated back can still be wrong.
- Need garment-specific silhouette matching, sleeves, neck/waist openings, UV seams, graphics and texture scale preservation.
- Target laptop's integrated GPU and budget Androids cannot be assumed capable of deep 3D inference. Rendering and generation must be benchmarked separately.
- Codes, models, meshes and datasets have separate licences; noncommercial research assets cannot automatically become distributable product assets.
- Plain, translucent, reflective, layered or moving clothes are difficult for multi-view reconstruction; source photograph artefacts can map onto the mesh.
- Preserve privacy, minimise remote processing and retain 2D/offline pathways; do not claim fit, physical drape, dimensions or runway 3D analysis from a wardrobe preview.

## Planned repository outputs

Keep all research under the existing Wardrobe research library and link results from its guide. Suggested new artefacts are a product/SDK comparison, GitHub capability/licence matrix, experiment manifest, scoped sample fixture assets with permissions, per-device benchmark CSVs and final decision report. A later implementation spike belongs in an isolated branch/folder, not the released app until the research gates pass. Add only tested measurements to RESULTS.md and record their evidence type in EVIDENCE.md. Formal product/design/architecture/step plan now records the approved target; update implementation details only after the research gate selects a renderer and preparation method.

**Current recommendation:** template plus photo mapping is a practical baseline (not a predetermined winner). The research succeeds when it establishes the best feasible candidate on actual hardware, shows where it fails, and supports a reproducible implementation decision.
