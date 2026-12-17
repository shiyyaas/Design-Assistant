# M0 measurement report

Status: **not run**. No Vivo Y50 or Vivo Y30 was attached to the build machine,
so there are no device measurements yet. Fill this in from the trace CSVs and
the notes taken during the protocol.

## Build under test

| Field | Value |
| --- | --- |
| APK | `app-debug.apk`, versionName `0.1.0-m0` |
| Git commit | |
| Analysis width | up to 500 px |
| Models | pose_landmarker_lite, selfie_multiclass_256x256 |

## Devices

| Field | Vivo Y50 (primary) | Vivo Y30 (floor) |
| --- | --- | --- |
| Exact model | | |
| Android build | | |
| ABI | | |
| Delegate shown | | |
| App install time | | |

## Ten-minute run

Run unplugged, at room temperature, with the same framing and garment.

| Metric | Y50 | Y30 | Gate |
| --- | --- | --- | --- |
| Frames | | | |
| Median window FPS | | | Y50 ≥24; Y30 ≥15 on the ladder |
| p50 overlay age | | | — |
| p95 overlay age | | | Y50 ≤100 ms; Y30 ≤150 ms |
| Longest hold | | | Y50 ≤150 ms; Y30 ≤250 ms |
| Holds over threshold | | | — |
| Pose coverage | | | — |
| Mask coverage | | | — |
| Recurring stall | | | Y50 none |
| Crash | | | none |

Trace files:

- Y50: `traces/...`
- Y30: `traces/...`

## Hand and collar trials

| Trial | Y50 result | Y30 result |
| --- | --- | --- |
| Hand over logo, correct layer order / 10 | | |
| Collar drift, share of shoulder width | | |

## Stability

| Check | Y50 | Y30 |
| --- | --- | --- |
| Rotate portrait → landscape → portrait | | |
| Background and foreground | | |
| Front/back camera switch | | |
| Camera released and reacquired | | |
| Switch garment while running | | |

## Decision

Use the blueprint logic:

- [ ] Both pass: ship the mirror on both phones; Y30 starts on the reduced ladder.
- [ ] Y50 passes, Y30 falls short: gate the mirror by measured device capability.
- [ ] Y50 fails: move the mirror to a later Android experiment; ship wardrobe and runway.

Decision and reason:

```
...
```

## Notes

Record thermal behaviour, visible artefacts, and any difference between the
trace and what the reviewer saw. Do not report a frame rate the device could
not hold.
