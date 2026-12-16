# Research notes

## Wardrobe decisions still open

| Question | Read first | What to test |
|---|---|---|
| Can we import an outfit without changing garment details? | [01 · Photo import and reconstruction](WARDROBE.md) | Compare original crops and generated images against the actual garment. |
| Should the app open on a closet or a suggested look? | [02 · Five apps and 15 design references](WARDROBE-APPS.md#design-references) | Try both starting screens with the same casting brief. |

## Research library

Background compiled before building each part of the product. The rule for
every file here is the same: a design decision should trace to something
written down, and a claim that cannot be sourced is labelled as a guess.

- [WARDROBE.md](WARDROBE.md) — outfit photo import, duplicate review and garment fidelity.
- [WARDROBE-APPS.md](WARDROBE-APPS.md) — five wardrobe apps, their interfaces, data needs and a proposed usability study.
- [WALK-RESEARCH.md](WALK-RESEARCH.md) — what a runway walk is, how it is judged,
  what a camera can measure, and how the measured male and female differences
  compare with the perceived ones.
- [NATIVE-MIRROR.md](NATIVE-MIRROR.md) — what iOS and Android can and cannot
  give a live mirror: camera access, pose inference costs, the front-camera
  depth limitation, warping methods and why generative try-on is not real time.
- [MIRROR-ALGORITHM.md](MIRROR-ALGORITHM.md) — the mirror pipeline as
  built: anchors, thin-plate spline, mesh rasterisation, and the
  restore-skin occlusion trick. A reference for future native implementations.
- [RESEARCH.md](RESEARCH.md) — problem analysis, existing solutions, gaps.
- [TECHNICAL_FEASIBILITY.md](TECHNICAL_FEASIBILITY.md) — architecture, per
  feature feasibility, and the alternatives considered and rejected.
- [REFERENCES.md](REFERENCES.md) — sources and verification notes.

Conventions: **[R]** research or vendor documentation, **[I]** industry
practice or practitioner measurement, **[A]** inference from the above.
