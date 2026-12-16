# Mirror study 08 — Can the garment keep up?

16 December 2026 · [Mirror library](README.md) · [Android](ANDROID-GPU.md) · [Windows](WINDOWS-GPU.md)

**Recommendation for both clients.** Keep camera presentation independent of inference. Try a fast pose-driven mesh with a separately scheduled clothing mask. Benchmark hand crossings first. A mask from before the hand moved can paint a shirt over the hand even when the collar follows perfectly. Hardware minimums remain open until physical tests pass.

## Where the time goes

[Google’s MediaPipe benchmarks](https://ai.google.dev/edge/mediapipe/solutions/vision/image_segmenter) report average Pixel 6 task pipeline latency. The page also illustrates what the masks contain.

| Model | CPU ms | GPU ms | Consequence |
|---|---:|---:|---|
| SelfieMulticlass 256² | 217.76 | 71.24 | Separates clothing, skin and hair. Serial GPU calls average about 14 masks/s at best under these conditions. |
| Square SelfieSegmenter | 33.46 | 35.15 | Foreground alone cannot distinguish an arm from a shirt. GPU was slightly slower here. |

At 30 camera frames/s each interval lasts 33.33 ms. The multiclass GPU mean consumes 2.14 intervals before allowing for presentation. Even launching it less frequently leaves each result delayed. At 600 screen pixels/s a 71 ms mismatch moves an edge about 43 pixels. This illustration assumes constant motion and no compensation. It is not a measured Pixel alignment error.

### Experiment A · repeated video input

I ran [the CPU benchmark](experiments/performance_cpu.py) on Linux AMD EPYC 9V74 with a two-CPU quota, Python 3.12, MediaPipe 1.4.0, NumPy 2.5.5 and Pillow 13.0.0. Follow [the asset download steps](TRACKING.md#reproduce-the-cpu-experiment) and run the script by absolute path from that asset directory.

| Phase | Median ms | p95 ms |
|---|---:|---:|
| Pose Landmarker Lite | 15.030 | 20.091 |
| Multiclass segmentation | 123.470 | 157.806 |
| Copy category mask | 0.126 | 0.343 |
| Complete serial pair | 139.208 | 171.126 |

Five warmups preceded 100 timed pairs. **Zero pairs met 33.33 ms.** Segmentation used 88.91% of summed time. Optimising the final array copy alone could save little here. Native GPU readbacks need separate measurement. Total percentiles come from paired samples.

Both tasks ran synchronously in VIDEO mode on the same resized 500 × 334 sample with simulated 30 Hz timestamps and no pacing. Each iteration checked for a pose and clothing pixels outside the timer. MediaPipe warned about square ROI projection without image dimensions. Treat this as timing evidence only. Stationary input favours tracking reuse, and neither camera capture nor display is included. The earlier IMAGE run differs in mode and sample count. Neither run predicts phone or laptop speed.

## Experiment B · when good timing hides a broken mirror

[Run the trace scorer](experiments/performance_trace.py) with Python 3 and no arguments to reproduce these synthetic tests. Each has 600 display ticks at 60 Hz. A new pair normally arrives every other tick, already 50 ms old. The freeze and disappearance each span ticks 240 through 299.

| Scenario | Visible | Pair changes/s¹ | Oldest age p95 ms | Skew p95 ms | Longest hold ms | Bad ticks |
|---|---:|---:|---:|---:|---:|---:|
| Steady | 100% | 30 | 66.67 | 0 | 33.33 | 0% |
| Frozen | 100% | 27 | 566.67 | 0 | 1033.33 | 9.67% |
| Hidden | 90% | 27 | 66.67 | 0 | 33.33 | 10% |
| Mask trails pose by 50 ms | 100% | 30 | 116.67 | 50 | 33.33 | 100% |

¹ Includes the first visible pair after a gap. Either timestamp changing counts. A fast pose can therefore conceal a slow mask in this column. The freeze retains the preceding pair for two extra normal ticks. Of 60 affected ticks, 58 exceed the age limit.

**Proposed screening rule.** During independently labelled in-frame movement, flag a tick if the overlay is absent, either input exceeds 100 ms of age, or the two captures differ by more than 40 ms. Start with at most 5% flagged ticks and no continuous hold or disappearance over 150 ms. Inspect contiguous gaps separately from the scorer’s visible hold metric. These engineering thresholds allow roughly three camera intervals of age and one interval of skew plus tolerance. Validate them against wearer judgement. A delayed pair can still match an equally delayed preview, so also measure absolute delay.

For real traces run `python performance_trace.py trace.csv 60` with the actual fixed refresh rate. Use one file per continuous eligible interval. Include every displayed refresh, including repeats. Times refer to source exposure on a common monotonic clock relative to tick zero. Negative values are valid. Blank both fields only when hidden. Example at 60 Hz follows.

```csv
tick,pose_capture_ms,mask_capture_ms
0,-50,-50
1,-50,-50
2,-16.667,-16.667
3,,
```

The scorer uses nearest-rank percentiles over visible ticks. Disable variable refresh for this test. For variable refresh, weight real presentation intervals by duration instead. Do not assign a newer capture time to an old mask after warping. Score compensated geometry independently against the displayed camera frame.

## Physical test plan

Use the [competitor visuals](COMPETITORS.md#four-visual-references) for motion ideas and the [occlusion tests](OCCLUSION.md) for edge failures. Publisher demos provide no reliable timings. Keep the same printed top, lighting, camera distance and motions across configurations.

| Candidate test cell | What could change the decision |
|---|---|
| Android Galaxy A15 4G and Pixel 6 | Lower-cost baseline and a direct check against Google's device family. Record exact SoC and delegate fallback. |
| Android Snapdragon 8 Gen 2 handset | Compare sustained GPU contention against Pixel under the same camera mode. |
| Windows 11 Intel Iris Xe laptop, internal webcam | Shared memory and low-light exposure. Repeat on battery. |
| Windows 11 hybrid Intel/NVIDIA laptop, USB webcam | Compare same-adapter rendering with a cross-adapter path. Log actual camera format and negotiated rate. |

1. Start at 720p30, fixed 60 Hz display, matched brightness and offline cached assets. Record OS, driver, build, model hashes, power mode and ambient temperature. Measure cold open to first aligned garment separately.
2. Run preview only, pose plus mesh, serial full masks and asynchronous masks. Repeat each three times for 15 minutes, cooling to baseline and rotating order. Compare first and last two minutes per run. Track dropped captures, queue depth, memory growth, power above preview and thermal state.
3. Repeat stillness, lateral reversals, wrist across logo, turn away, exit and return. Label valid intervals independently of detector success. During absence check for ghost garments separately. Time re-entry to stable placement over five consecutive camera frames.
4. Film the wearer and screen together at 240 fps where available. Count frames between physical reversal, preview reversal and garment reversal over 20 events per run. Each frame spans 4.17 ms. Report median and p95 plus camera scan and display uncertainty. Use a consenting test participant, keep recordings local and delete after scoring. Save aggregate timing and anonymous frame IDs.
5. Annotate collar endpoints and wrist overlap on sampled displayed frames. Divide collar error by shoulder width. Count hand crossings with incorrect layer order. Compare against blinded wearer ratings of lag and alignment. Reject speed gains that repeatedly obscure the hand or displace the logo. Publish per-device worst runs alongside medians.

[Roosink et al.](https://pmc.ncbi.nlm.nih.gov/articles/PMC4326499/) studied controlled full-body mirror feedback. A [2022 embodiment study](https://downloads.hci.informatik.uni-wuerzburg.de/2022-ieeevr-hololens-embodiment-preprint.pdf) recorded motion and avatar response with a high-speed camera. Borrow the measurement method. A headset or projected avatar has different perceptual conditions from a phone showing a real camera feed.

### Instrumentation and interpretation

- Android — [Macrobenchmark frame metrics](https://developer.android.com/topic/performance/benchmarking/macrobenchmark-metrics) and [Perfetto FrameTimeline diagrams](https://perfetto.dev/docs/data-sources/frametimeline) help locate missed deadlines. Check SurfaceView coverage before attributing preview delay. Correlate capture IDs with draw events and optical results. Use [power rails](https://developer.android.com/studio/profile/power-profiler) where supported and [thermal headroom](https://developer.android.com/games/optimize/adpf/thermal) at intervals of at least ten seconds.
- Windows — Keep dropped presents in [PresentMon’s GitHub CLI](https://github.com/GameTechDev/PresentMon/blob/main/README-ConsoleApplication.md). Join presents to application frame IDs and source timestamps. Compare windowed presentation paths using [Microsoft’s flip-model guidance](https://devblogs.microsoft.com/directx/dxgi-flip-model/). A present timestamp alone cannot reveal camera exposure time.

## What to try first

Keep only the newest waiting frame per task. Drop superseded results. Compare a fresh pose mesh with and without [mask reprojection](DEFORMATION.md) during lateral movement. When a hand crosses the torso, old pixels cannot reveal a newly visible arm. Suppress uncertain garment regions and count the resulting loss of coverage. If sustained heat rises, remove shadows first, then reduce render resolution. Recheck edges after every change. Restore quality only after sustained recovery to avoid oscillation.

If raw age fails but compensated alignment looks good, run a paired wearer test before relaxing the age threshold. If both fail, benchmark a smaller arm or clothing model before raising hardware requirements. The next evidence needed is a matched phone and laptop trace with optical delay, alignment, coverage and thermal drift. No minimum RAM, GPU or supported-device list follows from these experiments.
