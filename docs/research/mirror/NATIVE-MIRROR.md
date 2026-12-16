# A native mirror: what the platform actually gives you

Research notes compiled before committing to a native build of the mirror. The
purpose is the same as the walk research: every capability claim in the design
should trace to something written here, and anything that cannot should be
dropped or labelled as a guess.

**Scope.** The shipped clients are Android and Windows
([client plan](../../../apps/README.md)). iOS appears in section 3 only because
the framework and occlusion arguments are easier to see with both platforms side
by side; it is not a target client.

Sources are marked by kind:

- **[R]** research, peer reviewed or vendor documentation with stated behaviour
- **[I]** industry practice, measurements published by practitioners, or
  reproducible reports from shipped apps
- **[A]** my inference from the above

---

## 1. The question

The browser mirror runs MediaPipe in WebAssembly, warps a garment texture with a
JavaScript transform, and composites on a canvas. It works, and it is slow
enough that the result does not read as a mirror.

The question is not "is native faster" — it plainly is. The question is **which
of the mirror's weaknesses native actually fixes**, because that decides whether
the rewrite is worth a different product.

Four candidate weaknesses:

1. latency between moving and seeing the garment move
2. frame rate and resolution
3. the garment not being occluded by a passing arm
4. the garment not looking like fabric

Sections 3 to 7 answer which of those the platform can fix. The short version:
**native fixes 1 and 2, partially fixes 3, and does not fix 4 at all.**

---

## 2. The correction this research forced

Before the research, the argument for native included depth-based occlusion:
"ARKit and ARCore give you depth, so the garment can pass behind your arm."

**That is wrong for a mirror, and it was the strongest argument I had.**

ARKit's body tracking is explicitly defined as tracking "using the rear-facing
camera". [R] `ARBodyTrackingConfiguration` does not support the front camera, a
limitation Apple has not changed since iOS 13, and which Unity's AR Foundation
documents as a hard constraint. [I]

People occlusion (`personSegmentationWithDepth`) is a frame semantic on
`ARWorldTrackingConfiguration`, which is also rear camera. [R] LiDAR depth is
rear-camera hardware. [R]

The same applies on Android: ARCore's Depth API is built for the rear camera.

A mirror faces the user. **So on the camera that matters, neither platform
offers depth.** Occlusion has to be solved a different way, which section 8
covers.

---

## 3. What each platform provides

### 3.1 iOS

| Capability | Front camera | Notes |
| --- | --- | --- |
| `AVCaptureSession` at 60 fps | yes | full control of focus, exposure, white balance |
| Vision body pose | yes | 19 joints; `VNDetectHumanBodyPoseRequest` iOS 14+; the Swift `DetectHumanBodyPoseRequest` iOS 18+ adds hand detection [R] |
| MediaPipe Tasks (pose, segmentation) | yes | GPU/Metal delegate [R] |
| ARKit body tracking | **no** | rear camera only [R] |
| ARKit people occlusion | **no** | rear camera world tracking [R] |
| LiDAR depth | **no** | rear hardware [R] |
| Core ML / Neural Engine | yes | the path that makes inference cheap |

### 3.2 Android

| Capability | Front camera | Notes |
| --- | --- | --- |
| CameraX `Preview` + `ImageAnalysis` | yes | `STRATEGY_KEEP_ONLY_LATEST` |
| Zero-copy GPU buffers | yes | `OUTPUT_IMAGE_FORMAT_PRIVATE` + `HardwareBuffer`, CameraX 1.7.0+ on API 29+, with a per-device capability check [R] |
| MediaPipe Tasks with GPU delegate | yes | falls back to CPU on some Mali/Adreno parts [I] |
| ML Kit pose detection | yes | ~30 fps on Pixel 3XL, stream mode with tracking [R] |
| ARCore depth | **no** | rear camera |

The Android zero-copy path matters more than it looks. Reading camera frames
into CPU memory, converting YUV to RGB, handing them to the model and copying
the result back is where most of the latency in a naive pipeline goes. Keeping
frames as a GPU-sampled `HardwareBuffer` removes the round trip. [R]

---

## 4. Measured pose performance

This is the number the whole design hangs on.

**MediaPipe pose landmarker, per-frame inference** [I], measured on shipped
apps:

| Device | Model | Delegate | Per frame | Achievable rate |
| --- | --- | --- | --- | --- |
| iPhone 16 Pro Max (A18 Pro) | full | Metal | 10–20 ms | 30 fps with headroom |
| Pixel 7 (Tensor G2) | full | GPU | 10–20 ms | 30 fps with headroom |
| Redmi Note 12 (Snapdragon 685) | full | GPU | 89 ms | ~11 fps |
| Redmi Note 12 (Snapdragon 685) | full | CPU | 122 ms | ~8 fps |
| Redmi Note 12 (Snapdragon 685) | **lite** | GPU | 63 ms | ~15 fps |
| Redmi Note 12 (Snapdragon 685) | **lite** | CPU | 80 ms | ~12 fps |

ML Kit's bundled pose detector reports ~30 fps on a Pixel 3XL. [R]

The flagship and budget rows come from two different production React Native
MediaPipe plugins. The 10–20 ms flagship figures are reported for pose plus
hands combined; the Redmi Note 12 figures are pose only. They are not one
controlled benchmark, so compare within a device, not across the table.

**The gap between flagship and budget is a factor of six.** A mirror that runs at
30 fps on the developer's phone may run at 11 fps on a mid-range Android. Any
claim of "real time" has to name the device.

Three consequences:

- The product needs a **degradation path**: lite model, lower analysis
  resolution, lower target rate. Not optional.
- MediaPipe resizes input to 256×256 before the landmark model regardless of
  what you hand it, so feeding 1080p into inference is wasted work. [I]
- Tracking mode avoids re-running person detection every frame, which is why
  live-stream mode is materially cheaper than image mode. [R]

---

## 5. Latency budget

The literature on perceptual latency thresholds is almost entirely about
head-mounted displays, and that is a different problem from a body mirror. It is
worth stating the numbers and then stating why they do not transfer.

| Finding | Value | Source |
| --- | --- | --- |
| Latency just-noticeable difference, HMD | 16.6 ms mean | Jerald & Whitton [R] |
| Point of subjective equality, HMD | 38.9 ms mean | Jerald & Whitton [R] |
| Typical modern HMD end-to-end latency | 12–60 ms | Penner et al. 2026 [R] |
| Detection threshold, AR (world-referenced) | 2.8 ms | Penner et al. 2026 [R] |
| Detection threshold, VR (no world reference) | 33.6 ms | Penner et al. 2026 [R] |
| Head-motion perception threshold | ~23 ms at maximum head speed | Yang et al. 2019 [R] |

**Why these do not transfer.** Every one of those studies couples latency to
*head motion*, because a virtual object that lags your head is instantly wrong
against a static world. In a mirror, the user is not moving their head — they
are moving their body, and there is no world-locked reference to betray the
delay. The failure mode is different: the garment lags the body, which reads as
a smear rather than as instability. [A]

So the honest position is that **the threshold for a body mirror is unknown and
probably more forgiving than 33 ms, but it has not been measured**. That is a
research gap, not a settled number. [A]

What can be said with confidence: the budget is roughly 33 ms at 30 fps for a
full frame, and pose inference already spends 10–20 ms of it on a flagship and
63–89 ms on a budget device. On the budget device, 30 fps is arithmetically
impossible with this model. [A]

---

## 6. Warping: how the garment gets onto the body

Native does not change the algorithm, so the algorithm has to be chosen
deliberately.

Thin-plate spline (TPS) is the standard: control points are mapped from the
garment to the body and the surface is interpolated. It appears as the warping
stage in LM-VTON, KF-VTON and the CP-VTON lineage. [R]

The consistent finding is that **TPS alone is not enough for large geometric
changes**. LM-VTON adds landmark constraints because plain TPS distorts long
sleeves and complex patterns. [R] KF-VTON combines TPS with appearance flow to
get both rigidity and flexibility. [R]

For a real-time mirror the practical option is a **structured triangulation
mesh** driven by landmarks, which is what the AAAI 2024 hybrid interactive
network does to reach real-time with acceptable quality. [R]

**Temporal stability is a named problem, not a polish item.** ReGarSyn exists
because per-frame synthesis jitters, and it adds a recurrent component to fix
it. [R] A mirror that jitters is worse than a mirror that lags, because jitter
is constant and latency only shows when you move. [A]

---

## 7. Generative try-on: not real time, not close

The obvious answer to "make it look like fabric" is a learned try-on model. The
measured numbers rule it out for a live mirror.

| System | Device | Cost | Source |
| --- | --- | --- | --- |
| Mobile-VTON, 1024×768 | Snapdragon 8 Gen 5 NPU | **~80 s per image** | CVPR 2026 [R] |
| PF-AFN, 960×540 | Galaxy S10 | 3.04 s per frame | Kang et al. 2023 [R] |
| PF-AFN, 900-frame video | Galaxy S10 | 57 min, 23.7% of battery | Kang et al. 2023 [R] |
| MIRROR (purpose-built on-device VTO) | Android phones | 20.1× faster than PF-AFN | Kang et al. 2023 [R] |

Even the best on-device diffusion try-on is **80 seconds per frame**. Even a
distilled GAN is 3 seconds per frame. Neither is a mirror.

The MIRROR paper is the closest existing work to this project — on-device video
virtual try-on for mobile shopping — and its conclusion is instructive: it gets
usable results by pairing a lightweight GAN with **non-neural pixel-wise warping
flow from clothes/pose tracking**. The speed comes from the warping, not from
the network. [R]

**Conclusion: photorealistic try-on and real-time mirror are different
products.** A native mirror should be a fast geometric warp with good occlusion
and shading, not a generator. [A]

---

## 8. Occlusion without depth

Since depth is unavailable on the front camera, occlusion has to come from
semantics.

The practical route is **multiclass person segmentation**, which labels each
pixel as hair, body skin, face skin, clothes, or background. The web mirror
already uses `selfie_multiclass_256x256`. [I]

The rule that follows:

- garment pixels where the segmentation says **clothes** → draw the garment
- garment pixels where it says **body skin** (a forearm crossing the torso) →
  **do not draw**, the skin is in front
- garment pixels where it says **hair** → do not draw

This gets the common case — an arm passing in front of the body — right, without
any depth sensor. It does not handle self-occlusion by the garment itself, and
it will mislabel a hand resting on the same colour as the background. [A]

Two supporting points from the literature: the ReGarSyn paper notes that
semantic maps become unreliable where body contours are obscured by loose
garments [R], which is exactly the failure case here; and temporal smoothing of
the mask is needed or the occlusion flickers frame to frame. [A]

---

## 9. Framework: keep the pixels native

Both Flutter and React Native are viable, but only if the camera and GPU work
stays on the native side.

The rule from practitioners is blunt: **never process raw camera frames in Dart
or JavaScript.** A live preview means 30–60 large frames per second, and moving
each across the bridge causes dropped frames, delayed previews and battery
drain. The bridge should carry small commands and small results, not pixels. [I]

Comparative measurements are mixed and device-dependent:

| Study | Finding |
| --- | --- |
| Cross-platform CPU/memory study (ACM) | Native uses least CPU; Flutter between; React Native highest CPU |
| Camera scenario response time | Flutter 1353 ms, native 1533 ms, React Native 1725 ms |
| Janky frames, camera test | Flutter 0.8, React Native 52.6 |

These are small studies on older Android hardware and should not be over-read.
[I] The consistent signal is that native has the lowest overhead and that any
framework adds a layer between the camera and the GPU.

Flutter platform views perform well on iOS. On Android, hybrid composition has a
documented cost on Android 9 and older or underpowered devices. [I]

**Implication:** whatever the outer shell, the mirror view should be a native
surface — `AVCaptureSession` + Metal on iOS, CameraX + OpenGL ES/Vulkan on
Android — with the rest of the app as ordinary UI. [A]

---

## 10. What this means for the design

Decisions that follow from the above:

1. **Drop depth-based occlusion from the pitch.** It is not available on the
   camera a mirror uses. Replace it with multiclass-segmentation occlusion.
2. **Target a warp, not a synthesis.** 80 s per frame rules out generative
   try-on. The mirror is a fast, well-shaded, correctly occluded warp.
3. **Reuse the existing models.** `pose_landmarker_lite` and
   `selfie_multiclass_256x256` are the same models the web mirror used (archived
   at commit `4ce1152`, `backend/web/`), so the 33-landmark feature code and the
   segmentation classes carry over from that archive unchanged. This also keeps
   the two implementations comparable.
4. **Ship a degradation path from day one.** Lite model, reduced analysis
   resolution, lower target frame rate, thermal backoff. A mid-range Android
   will otherwise deliver 11 fps and look broken.
5. **Budget latency explicitly.** 33 ms per frame at 30 fps, of which inference
   takes 10–20 ms on a flagship and 63–89 ms on a budget device.
6. **Treat temporal smoothing as a feature, not polish.** Jitter is more
   damaging than latency in a mirror.
7. **Keep the render path native**, whatever the surrounding app is written in.

### What is still unknown

- The perceptual latency threshold for a body mirror, as opposed to an HMD. The
  numbers in section 5 do not transfer, and no study found measures the right
  thing.
- Whether multiclass segmentation occlusion is stable enough at 30 fps to be
  worth shipping, or whether it flickers badly enough to need a temporal filter.
- Real device performance for this specific pipeline. Every number above is
  either a vendor claim or a third party's measurement of a different app. It
  has to be measured on the target phone.

---

## 11. References

### Vendor documentation

1. Apple, *ARBodyTrackingConfiguration* — rear-facing camera only.
   [Documentation](https://developer.apple.com/documentation/arkit/arbodytrackingconfiguration)
2. Apple, *Occluding virtual content with people* — `personSegmentationWithDepth`,
   A12 and later.
   [Documentation](https://developer.apple.com/documentation/arkit/occluding-virtual-content-with-people)
3. Apple, *Capturing Body Motion in 3D* — A12 and later, rear camera.
   [Documentation](https://developer.apple.com/documentation/arkit/capturing-body-motion-in-3d)
4. Apple WWDC20 session 10611, *Explore ARKit 4* — LiDAR `sceneDepth` at 60 Hz.
   [Session](https://developer.apple.com/videos/play/wwdc2020/10611/)
5. Apple, *alwaysDiscardsLateVideoFrames* — drops late frames instead of
   building a backlog, as the live-video sample does when it reuses a single
   request. [Documentation](https://developer.apple.com/documentation/avfoundation/avcapturevideodataoutput/alwaysdiscardslatevideoframes)
6. Apple, *Detecting Human Body Poses in Images* — 19 joints from iOS 14; the
   Swift `DetectHumanBodyPoseRequest` adds hands from iOS 18.
   [Documentation](https://developer.apple.com/documentation/vision/detecting-human-body-poses-in-images)
7. Google, *Pose landmark detection guide, iOS and Android* — live-stream mode,
   tracking, frame dropping, async delegates.
   [Guide](https://ai.google.dev/edge/mediapipe/solutions/vision/pose_landmarker)
8. Google, *ML Kit pose detection, Android* — ~30 fps on Pixel 3XL, stream mode.
   [Guide](https://developers.google.com/ml-kit/vision/pose-detection/android)
9. Android, *Image analysis (CameraX)* — `STRATEGY_KEEP_ONLY_LATEST`, frame
   budget, `OUTPUT_IMAGE_FORMAT_PRIVATE` zero-copy buffers, CameraX 1.7.0.
   [Guide](https://developer.android.com/media/camera/camerax/analyze)
10. Flutter, *Platform views* — hybrid composition cost on older Android.
    [Documentation](https://docs.flutter.dev/platform-integration/android/platform-views)

### Research

11. Jerald & Whitton, *Relating Scene-Motion Thresholds to Latency Thresholds
    for Head-Mounted Displays* — JND 16.6 ms, PSE 38.9 ms.
    [Paper](https://pmc.ncbi.nlm.nih.gov/articles/PMC3095496/)
12. Penner et al., *Perceptual Requirements for Low-Latency Head-Mounted
    Displays*, ACM 2026 — 2.8 ms AR, 33.6 ms VR detection thresholds.
    [DOI](https://doi.org/10.1145/3811335) ·
    [arXiv](https://arxiv.org/abs/2603.15796)
13. Yang, Zhang & Yu, *Perceptual Tolerance to Motion-To-Photon Latency*, 2019 —
    ~23 ms at maximum head speed.
    [DOI](https://doi.org/10.1109/pcs48520.2019.8954518)
14. Kang et al., *MIRROR: Towards Generalizable On-Device Video Virtual Try-On for
    Mobile Shopping*, IMWUT 2023 — PF-AFN 3.04 s/frame, 23.7% battery per video;
    MIRROR 20.1× faster. [DOI](https://doi.org/10.1145/3631420)
15. Wan et al., *Mobile-VTON: High-Fidelity On-Device Virtual Try-On*, CVPR 2026 —
    80 s per 1024×768 frame on a Snapdragon 8 Gen 5 NPU, 2.84 GB memory.
    [Paper](https://openaccess.thecvf.com/content/CVPR2026/papers/Wan_Mobile-VTON_High-Fidelity_On-Device_Virtual_Try-On_CVPR_2026_paper.pdf) ·
    [Deployment details](https://openaccess.thecvf.com/content/CVPR2026/supplemental/Wan_Mobile-VTON_High-Fidelity_On-Device_CVPR_2026_supplemental.pdf) ·
    [arXiv](https://arxiv.org/abs/2603.00947)
16. Waqas, Jeon & Lee, *Virtual Try-On: Real-Time Interactive Hybrid Network with
    High-Fidelity*, AAAI 2024 — structured triangulation mesh warping for real
    time. [DOI](https://doi.org/10.1609/aaai.v38i21.30585)
17. Wang et al., *Toward Characteristic-Preserving Image-based Virtual Try-On
    Network* (CP-VTON), ECCV 2018 — the TPS-warp lineage named in section 6.
    [Paper](https://openaccess.thecvf.com/content_ECCV_2018/html/Bochao_Wang_Toward_Characteristic-Preserving_Image-based_ECCV_2018_paper.html)
18. Liu et al., *Toward Realistic Virtual Try-on Through Landmark Guided Shape
    Matching* (LM-VTON), AAAI 2021 — TPS insufficient for large geometric change.
    [DOI](https://doi.org/10.1609/aaai.v35i3.16309)
19. Wu et al., *KF-VTON: Keypoints-Driven Flow Based Virtual Try-On Network*,
    ACM TOMM 2024 — TPS combined with appearance flow.
    [DOI](https://doi.org/10.1145/3673903)
20. Wu, Shen & Igarashi, *Real-Time Per-Garment Virtual Try-On with Temporal
    Consistency for Loose-Fitting Garments* (ReGarSyn), 2025 — jitter as a named
    problem; semantic maps unreliable under loose garments.
    [DOI](https://doi.org/10.1111/cgf.70272) ·
    [arXiv](https://arxiv.org/abs/2506.12348)

### Practitioner measurements

21. React Native pose detection plugin, *Performance* — per-frame timings for a
    Redmi Note 12, lite vs full model, and the 256×256 input note.
    [Documentation](https://khalid999devs.github.io/react-native-pose-detection/performance)
22. React Native MediaPipe pose plugin, *Validation* — ~10–20 ms per frame for
    pose plus hands on iPhone 16 Pro Max and Pixel 7.
    [Repository](https://github.com/munishbp/react-native-mediapipe-pose-plugin)
23. *Evaluating the performance of Android based Cross-Platform App Development
    Frameworks*, ACM — CPU, memory and camera response time across native,
    Flutter and React Native. [Paper](https://doi.org/10.1145/3442555.3442561)
24. *React Native vs. Flutter: A performance comparison between cross-platform
    mobile application development frameworks*, DiVA — janky-frame counts in the
    camera test. [Thesis](https://www.diva-portal.org/smash/get/diva2:1768521/FULLTEXT01.pdf)
