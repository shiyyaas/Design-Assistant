# Mirror study 04 — Hands, hair, sleeves, lighting and shadows

16 December 2026 · [Mirror library](README.md) · [Warp experiment](DEFORMATION.md) · [Reproduction instructions](#reproduce-the-checks)

**Decision for the first Android and Windows trials.** Keep an opaque camera frame under the garment. Use the current frame's clothing mask to limit the overlay to the torso. Preserve visible skin and hair. Leave the garment's source lighting alone until a comparison on real clothing demonstrates an improvement. Treat a sleeve crossing the chest as a separate failure case.

A good first demonstration is a printed tee over a plain tee. Raise a bare hand over the logo, pull it away, then repeat in a long-sleeved top. A bare hand can be recognised as skin. The sleeve and the torso can both be labelled clothes. That second crossing reveals a limitation that smoothing alone cannot resolve.

## Finding 1 — the archived renderer covered the replacement shirt

The [old renderer](https://github.com/shiyyaas/Design-Assistant/blob/4ce11522c9ab38a2bf0d90632d88ebb1bbbdecb9/backend/web/mirror.js#L203-L268) builds the right hair and skin mask. It then paints an opaque camera frame over that mask using source-over, clips the result to **clothes** with destination-in and draws it last. That puts the old shirt back over the new one. See the [Canvas compositing illustrations](https://developer.mozilla.org/en-US/docs/Web/API/CanvasRenderingContext2D/globalCompositeOperation) for both operations.

I executed the archived mask and composition functions with a blue camera frame, a red stand-in for the warped texture and six equal-width label regions. The test substitutes a solid patch for mesh rasterisation. It keeps the original clipping pass in the first two rows. Each cell represents the centre pixel of a region.

| Experiment | Background | Hair | Body skin | Face | Clothes | Other |
|---|---|---|---|---|---|---|
| Archived, clipped | Camera | Camera | Camera | Camera | **Camera** | Camera |
| Corrected, clipped | Camera | Camera | Camera | Camera | **Garment** | Camera |
| Archived, clip disabled | Garment | Garment | Garment | Garment | Camera | Garment |
| Corrected, clip disabled | Garment | Camera | Camera | Camera | Garment | Garment |

The correction uses source-in to put the camera inside the restoration mask and removes the subsequent clothes clip from that pass. The last two rows isolate restoration by deliberately disabling garment clipping. They show why painting everywhere and restoring only skin and hair would cover the background and other objects.

**Scope.** This is a Canvas-compatible Node test of opaque interior pixels. It does not establish browser-specific edge behaviour or measure live imagery. The affected browser client was retired. No native renderer was changed.

### Simpler composition for the native trials

Use one blend over the original frame. For hard, mutually exclusive labels, restricting the garment to clothing already protects skin and hair. A second restoration pass is redundant. Keep the garment's own transparency so cutout holes reveal the original camera rather than an empty framebuffer.

```text
camera pixel ──────────────────────────────────────────────┐
warped garment colour → optional light adjustment ────────┤ blend → display
garment alpha × torso support × visible clothing coverage ┘
```

For straight colours in linear light, use `out = camera × (1 − a) + garment × a`. If the texture already contains premultiplied colour, apply its alpha only once. Restrict shading to the garment contribution. A zero-alpha pixel must reproduce the camera. The simplified approach can expose the original shirt through gaps. Ask for a closer silhouette when that happens.

The [archived frame transform](https://github.com/shiyyaas/Design-Assistant/blob/4ce11522c9ab38a2bf0d90632d88ebb1bbbdecb9/backend/web/mirror.js#L241-L249) reflects the video horizontally. The label loop copies the mask in source order. Test an asymmetric raised hand across camera, landmark and mask coordinates before tuning any filter. The flat-colour diagnostic cannot catch a left/right mismatch.

## Finding 2 — a correct mask from the wrong instant still paints skin

I ran the [same MediaPipe model and public photograph as study 02](TRACKING.md#reproduce-the-cpu-experiment). The 1000 × 667 prediction contained 20,411 clothing pixels. I translated the predicted label map to the right, filling the exposed edge with background, and kept the original map as the stale overlay. No new model prediction was made after translation.

| Shift | Old clothing pixels now outside clothing | Of those, now hair or skin | New clothing pixels missed |
|---:|---:|---:|---:|
| 0 px | 0 | 0 | 0 |
| 5 px | 1,179 | 437 | 1,179 |
| 10 px | 2,338 | 855 | 2,338 |
| 20 px | 4,598 | 1,641 | 4,598 |
| 40 px | 8,860 | 2,857 | 8,860 |

At 20 pixels, 22.5% of the previous clothing region falls outside the translated clothing region. This is a sensitivity test on one predicted mask. The counts represent exposed risk before applying torso bounds and texture alpha. They are neither measured skin errors on real video nor a human-labelled accuracy score.

A second, idealised check moves a 40-pixel-wide hand by 20 pixels per frame. A one-frame delay leaves half the hand unprotected and a 20-pixel gap behind it. Two frames leave the entire hand unprotected. At 30 frames per second this corresponds to 600 pixels per second. The calculation assumes the hand stays over an opaque garment.

### Protecting difficult boundaries

| Situation | First treatment to compare | What can still fail |
|---|---|---|
| Bare fingers across a print | Match mask and video timestamps. Use hard skin protection inside the hand. | Fast motion blur can mix fingers and fabric in the same pixel. |
| Hair over a contrasting collar | Refine only uncertain boundary pixels with the aligned camera image. Compare against a hard mask. | A dark printed stripe can attract an edge filter. |
| Sleeve across a chest | Use elbow and wrist locations to flag a crossing. Reduce the overlay locally when ordering is uncertain. | Keeping the real sleeve can reveal the old fabric. Replacing the sleeve requires its own geometry and ordering. |
| Bag strap, scarf or second person | Preserve uncertain regions and suspend replacement if the target becomes ambiguous. | The model's “others” class gives no guaranteed object identity. |
| Tracking loss or switch of camera | Clear cached masks and temporal state. Resume only after reacquiring alignment. | Reusing history can briefly project another person's garment. |

The [Android segmenter API](https://github.com/google-ai-edge/mediapipe/blob/master/mediapipe/tasks/java/com/google/mediapipe/tasks/vision/imagesegmenter/ImageSegmenter.java#L802) can return per-class confidence masks. In this sample, 544 pixels labelled body skin and 1,110 labelled background still had a clothes score above 0.1. The threshold is diagnostic. Those scores express model uncertainty, while optical alpha describes how much of a pixel a surface occupies. Treating the two as identical can produce colour fringes.

## Finding 3 — the old print can masquerade as a shadow

A dark band on a shirt might be ink, a fold or a hand shadow. Approximate diffuse intensity as fabric reflectance times illumination. The same intensity can result from dark fabric in bright light or light fabric in shade. This ambiguity matters because the replacement already contains illumination from its own photograph.

I constructed a 256-sample strip in linear light with a gentle brightness ramp. A dark stripe reduces the base shirt's reflectance from 0.60 to 0.15 over 32 samples. A separate 32-sample shadow reduces illumination by 40%. The replacement is uniform with reflectance 0.50. Each estimator gets the true mean illumination, a favourable simplification.

**Mean absolute error in linear intensity, lower is better.** Flat uses one uniform light value. Direct transfers the original intensity variation. The last two columns apply centred box filters of the indicated radius before transfer.

| Original shirt | Flat | Direct | Radius 16 | Radius 48 |
|---|---:|---:|---:|---:|
| Plain, no shadow | 0.0251 | 0.0000 | 0.0002 | 0.0018 |
| Plain, shadow | 0.0417 | 0.0000 | 0.0108 | 0.0295 |
| Printed, no shadow | 0.0251 | 0.0691 | 0.0606 | 0.0445 |
| Printed, shadow | 0.0417 | 0.0690 | 0.0633 | 0.0586 |

Direct transfer is exact on the plain synthetic surface by construction. On the printed surface, even the widest blur tested leaves more error than flat illumination. This experiment has no specular highlights, noise, white balance changes, real folds or texture shadows on the target. It cannot identify a universal best filter.

### Lighting experiments in order

1. **Reference.** Preserve source colour. Decode the texture and camera into a common linear colour space, blend once and encode for the display. Keep an original-photo comparison accessible.
2. **Broad shading.** Try a bounded neutral brightness adjustment only on a plain, evenly exposed base. Exclude skin, hair, saturated highlights and uncertain edges when estimating light. Normalise filtering by the amount of valid fabric in each neighbourhood. If too little survives, revert to the reference.
3. **Cast shadows.** A lifted hand should not automatically create a dark halo. Direction, separation from the chest and light size affect its shadow. Test a soft contact shadow only with reliable ordering and a light estimate. Compare against no shadow and check for doubled shadows.
4. **Material-specific cases.** Photograph matte cotton, black fabric, a white logo, satin and sequins under diffuse, side and back light. Preserve distinctive colours. If highlights stick to the texture during rotation, label the preview approximate rather than claiming material realism.

## Source review and visual references

### Papers and implementation checks

| Source | What to inspect | Consequence for the mirror |
|---|---|---|
| [Hilsmann and Eisert, Tracking and Retexturing Cloth](https://iphome.hhi.de/hilsmann/papers/hilsmann_mirage2009.pdf) ([DOI](https://doi.org/10.1007/978-3-642-01811-4_9)), section 6 | Their real-time case uses a green shirt with known black curves and interpolates over texture lines to recover shading. | Recreate the plain-shirt control before attempting arbitrary printed clothing. |
| [Jiang et al., Learning Intrinsic Images for Clothing](https://arxiv.org/abs/2111.08521) | CloIntrinsics separates synthetic training data from a real clothing evaluation and considers edges. | Evaluate print edges separately from shadow edges. A mean score can hide damage to a logo. |
| [Lee et al., HR-VITON](https://arxiv.org/html/2206.14180v2), figure 3 and [official implementation](https://github.com/sangyun884/HR-VITON/blob/2715bdd687b3a07b8b8bcb3e44aa5533b28c1f15/test_generator.py#L19-L24) | The optional [occlusion path](https://github.com/sangyun884/HR-VITON/blob/2715bdd687b3a07b8b8bcb3e44aa5533b28c1f15/test_generator.py#L214-L218) attenuates the warped garment mask using selected predicted body classes. | Study the ordering. Its label indices differ from MediaPipe. The [repository](https://github.com/sangyun884/HR-VITON#license) states CC BY-NC 4.0. No code or weights were imported. |
| [Lin et al., recurrent video matting](https://openaccess.thecvf.com/content/WACV2022/html/Lin_Robust_High-Resolution_Video_Matting_With_Temporal_Guidance_WACV_2022_paper.html) and [model forward pass](https://github.com/PeterL1n/RobustVideoMatting/blob/master/model/model.py#L56-L65) | The model returns foreground, alpha and recurrent state. | Temporal state may help hair boundaries. A whole-person matte still includes shirt and hand together. |
| [Zang et al., Product-Level Try-on](https://doi.org/10.1109/IJCNN60899.2024.10650070) | The method considers shading and wrinkles alongside garment characteristics. | Compare static detail examples in the generative study. No live device speed follows from a still image. |

### Engineering blogs and existing solutions

| Demonstration | Transferable idea | Boundary of the evidence |
|---|---|---|
| [Google Meet engineering](https://research.google/blog/background-features-in-google-meet-powered-by-web-ml/) and [MediaPipe guided filter source](https://github.com/google-ai-edge/mediapipe/blob/master/mediapipe/calculators/image/bilateral_filter_calculator.cc#L54-L78) | Refine a low-resolution mask using aligned image edges. | Foreground separation is easier than distinguishing sleeve from torso. |
| [Pixel 6 selfie matting](https://research.google/blog/accurate-alpha-matting-for-portrait-mode-selfies-on-pixel-6/) | Inspect fine hair and partially covered pixels in the examples. | A photograph allows processing time that a live mirror may lack. |
| [Google Portrait Light](https://research.google/blog/portrait-light-enhancing-portrait-lighting-with-machine-learning/) | Compare before/after direction and brightness under simulated light. | The product targets portraits after capture. Fabric reflectance requires separate evaluation. |
| [Snap Lens Studio body normals and depth](https://developers.snap.com/lens-studio/4.55.1/references/templates/object/body/person-normals-and-depth) | The examples distinguish surface orientation for lighting from depth for ordering. | Snap's textures are platform features. Our existing pose result supplies neither dense map. |
| [ARCore Environmental HDR](https://developers.google.com/ar/develop/java/lighting-estimation/developer-guide) | Main light direction and intensity can drive rendering in supported sessions. | Confirm camera and device support. Neither Android front-camera use nor Windows parity can depend on this API. |

The linked visuals are external examples. Only the experiments above were executed here. No vendor app was benchmarked.

## Android and Windows validation plan

Use the [common movement protocol](COMPETITORS.md#first-comparison-protocol) and identical replay clips before comparing live camera paths. Test a phone and a laptop with its internal and USB cameras. Include different skin tones, hair textures, lighting and sleeve colours with permission. Keep clips private and obtain separate consent for publishing examples.

- **Reference labels.** On sampled frames trace hand, hair, sleeve, visible shirt and unrelated objects separately. Mark genuinely ambiguous edges. Have a second reviewer check difficult frames.
- **Mask comparison.** Run matched hard labels, edge refinement and motion-aware history separately. Measure garment intrusion over annotated foreground, missed visible garment, edge flicker after motion alignment and time to recover after a crossing. Report bare hands separately from sleeves.
- **Lighting comparison.** Keep geometry fixed. Randomise source-only, uniform brightness and broad shading previews. Ask which preserves the garment's identity and which appears more naturally lit. Record copied prints and doubled shadows separately.
- **Performance.** Log capture, mask, pose and display timestamps. Report mask age and end-to-end delay at median and 95th percentile, dropped results, GPU memory and thermal behaviour after ten minutes. Compare both platforms independently.
- **Decision.** Keep the simplest method that improves foreground preservation without visibly damaging prints or making movement lag. Disable uncertain shadow transfer if it fails on patterned shirts. A numerical pass threshold still needs wearer and device evidence.

## Reproduce the checks

Run from the repository root. The [Canvas probe](experiments/composite.cjs) requires the archived Git object, Node and an isolated installation of the indicated Canvas package. The [lighting and hand test](experiments/lighting.py) uses only Python's standard library. The [mask probe](experiments/mask.py) uses the backend dependencies and the two public assets from [study 02](TRACKING.md#reproduce-the-cpu-experiment).

```sh
root="$PWD/docs/research/mirror/experiments"
scratch=$(mktemp -d)
npm install --prefix "$scratch" @napi-rs/canvas@0.1.80
NODE_PATH="$scratch/node_modules" node "$root/composite.cjs"
python "$root/lighting.py"
(
  cd "$scratch" || exit 1
  curl -fsSLO https://storage.googleapis.com/mediapipe-assets/pose.jpg
  curl -fsSLO https://storage.googleapis.com/mediapipe-models/image_segmenter/selfie_multiclass_256x256/float32/1/selfie_multiclass_256x256.tflite
  python "$root/mask.py"
)
```

Test environment used Node 24.22.3, Python 3.12 and MediaPipe 1.4.0 on Linux CPU. No production code, personal imagery or model weights are included in this study.
