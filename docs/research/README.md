# Research library

| Topic | What you’ll find |
|---|---|
| [Wardrobe](wardrobe/README.md) | Photo import, five app comparisons, garment extraction, category suggestions, duplicate detection, outfit recommendations, offline storage and interactive 3D garment viewing |
| [Live mirror](mirror/README.md) | Competitor demos, tracking, segmentation, garment deformation, lighting, occlusion, generative try-on and GPU rendering and performance tests for Android and Windows |
| [Runway](runway/README.md) | Walk technique, existing coaches, datasets, pose estimation, calibration, timing, reliability and personalised feedback |
| [Shared research](shared/README.md) | Project-wide research, feasibility and references |
| [Existing local solutions](shared/EXISTING-LOCAL-SOLUTIONS.md) | Comparable apps, native prototypes, research papers and Local/Hosted architecture precedents |
| [Android local challenges](shared/ANDROID-LOCAL-CHALLENGES.md) | Model sizing, streaming, memory, battery/thermal, broader device compatibility and capability gates |
| [Local / hosted operating modes](shared/LOCAL-HOSTED-MODES.md) | Standalone Android and Windows feasibility, existing API audit, mode chooser, privacy, model/decode risks and validation plan |
| [Problem evidence](shared/PROBLEM-EVIDENCE.md) | Published evidence on wardrobe under-use, try-on trust and privacy; what it does and does not establish |
| [Windows Tauri migration research plan](shared/TAURI-MIGRATION-PLAN.md) | Preliminary source review, migration-specific gaps, UI, media, local worker, security, benchmarks, packaging and decision gates |
| [Windows Tauri migration preliminary results](shared/TAURI-MIGRATION-FINDINGS.md) | Isolated browser spike, screen parity inventory, legacy data audit and remaining Windows gates |
| [Application size and runtime optimisation](shared/APPLICATION-SIZE-OPTIMIZATION.md) | Where the 249 MB download and 1022 MB runtime go, which dependencies can actually be removed, cutout model alternatives, runway memory and decode measurements, and ranked options |
| [Evidence index](EVIDENCE.md) | Which claims are measured, simulated, arithmetic or source review, and how to reproduce each |

Each topic has its own reading guide. Keep new studies with their topic and link them from its guide. Separate observations from proposals, cite sources and identify the decision each study informs.

Conventions: **[R]** research or vendor documentation, **[I]** industry
practice or practitioner measurement, **[A]** inference from the above. The two
synthesis documents ([NATIVE-MIRROR](mirror/NATIVE-MIRROR.md),
[WALK-RESEARCH](runway/WALK-RESEARCH.md)) use these tags; the numbered studies
use inline links instead. Every study should end with a command or source that
lets a reader check it, and the [evidence index](EVIDENCE.md) records which kind
of evidence it is.
