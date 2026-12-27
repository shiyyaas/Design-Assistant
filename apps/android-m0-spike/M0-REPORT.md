# M0 measurement report

Status: **not run**. No physical Android device measurements have been recorded yet. Fill this in from the trace CSVs and
the notes taken during the protocol.

## Build under test

| Field | Value |
| --- | --- |
| APK | `app-debug.apk`, versionName `0.1.0-m0` |
| Git commit | |
| Analysis width | up to 500 px |
| Models | pose_landmarker_lite, selfie_multiclass_256x256 |

## Devices

Repeat or extend the device columns as new hardware becomes available. Vivo Y50/Y30 may be included, but are not mandatory or exclusive.

| Field | Device A | Device B |
| --- | --- | --- |
| Exact model | | |
| Android build | | |
| ABI | | |
| Delegate shown | | |
| App install time | | |

## Ten-minute run

Run unplugged, at room temperature, with the same framing and garment.

| Metric | Device A | Device B | Gate |
| --- | --- | --- | --- |
| Frames | | | |
| Median window FPS | | | Full ≥24; reduced ≥15 on the ladder |
| p50 overlay age | | | — |
| p95 overlay age | | | Full ≤100 ms; reduced ≤150 ms |
| Longest hold | | | Full ≤150 ms; reduced ≤250 ms |
| Holds over threshold | | | — |
| Pose coverage | | | — |
| Mask coverage | | | — |
| Recurring stall | | | Full none |
| Crash | | | none |

Trace files:

- Device A: `traces/...`
- Device B: `traces/...`

## Hand and collar trials

| Trial | Device A result | Device B result |
| --- | --- | --- |
| Hand over logo, correct layer order / 10 | | |
| Collar drift, share of shoulder width | | |

## Stability

| Check | Device A | Device B |
| --- | --- | --- |
| Rotate portrait → landscape → portrait | | |
| Background and foreground | | |
| Front/back camera switch | | |
| Camera released and reacquired | | |
| Switch garment while running | | |

## Decision

Use the blueprint logic:

Repeat the decision for each tested device/runtime profile:

- [ ] Full-profile gate passes: eligible for full Mirror after occlusion and integration validation.
- [ ] Reduced-profile gate passes: eligible for the reduced Mirror profile after validation.
- [ ] Neither passes: disable Mirror for that profile, retain other supported features.
- [ ] Not tested: compatibility remains unverified; do not claim support.

A failure on one device does not defer Mirror globally. See the [cross-device protocol](../../docs/research/shared/ANDROID-LOCAL-CHALLENGES.md).

Decision and reason:

```
...
```

## Notes

Record thermal behaviour, visible artefacts, and any difference between the
trace and what the reviewer saw. Do not report a frame rate the device could
not hold.
