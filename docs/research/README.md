# Research notes

Background compiled before building each part of the product. The rule for
every file here is the same: a design decision should trace to something
written down, and a claim that cannot be sourced is labelled as a guess.

- [WALK-RESEARCH.md](WALK-RESEARCH.md) — what a runway walk is, how it is judged,
  what a camera can measure, and how the measured male and female differences
  compare with the perceived ones.
- [NATIVE-MIRROR.md](NATIVE-MIRROR.md) — what iOS and Android can and cannot
  give a live mirror: camera access, pose inference costs, the front-camera
  depth limitation, warping methods and why generative try-on is not real time.
- [MIRROR-ALGORITHM.md](MIRROR-ALGORITHM.md) — the mirror pipeline as
  built: anchors, thin-plate spline, mesh rasterisation, and the
  restore-skin occlusion trick. The reference the native ports match.
- [RESEARCH.md](RESEARCH.md) — problem analysis, existing solutions, gaps.
- [TECHNICAL_FEASIBILITY.md](TECHNICAL_FEASIBILITY.md) — architecture, per
  feature feasibility, and the alternatives considered and rejected.
- [REFERENCES.md](REFERENCES.md) — sources and verification notes.

Conventions: **[R]** research or vendor documentation, **[I]** industry
practice or practitioner measurement, **[A]** inference from the above.
