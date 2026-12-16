# Live mirror

[All research](../README.md)

**Both Android and Windows will include the live mirror.** Native implementations remain in research.

1. [Competitor study and visual references](COMPETITORS.md) compares live tracking with generated previews and defines the first cross-platform test.
2. [Body tracking and segmentation](TRACKING.md) compares model outputs and reports a three-resolution CPU experiment.
3. [Garment deformation and cloth simulation](DEFORMATION.md) compares warp methods and tests mesh reversals in 15 cases.
4. [Occlusion, lighting and shadows](OCCLUSION.md) includes a renderer correction, source review and three reproducible experiments.
5. [Generative try-on](GENERATIVE.md) audits still and streaming models, licensing, privacy and garment input preparation.
6. [Android GPU rendering](ANDROID-GPU.md) traces CameraX and MediaPipe and tests queuing and shader uploads.
7. [Windows webcam and GPU rendering](WINDOWS-GPU.md) compares capture paths and tests displayed age, row padding and desktop scaling.
8. [Performance and hardware testing](PERFORMANCE.md) measures CPU costs and tests how to detect frozen, missing and delayed overlays.
9. [Native platform research](NATIVE-MIRROR.md) covers camera access, pose estimation and latency.
10. [Mirror algorithm](MIRROR-ALGORITHM.md) documents the retired browser prototype for future comparison.

**Open question.** Can a native prototype keep the garment aligned during movement on both a target Android phone and a Windows laptop? Measure frame delay, jitter and recovery after tracking loss.
