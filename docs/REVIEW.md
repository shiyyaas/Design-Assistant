# Review checklist

Work through this before submission. Each line is something that has broken
once, or would break in front of an examiner.

## Correctness

- [ ] `pytest` passes from a clean checkout.
- [ ] `/healthz` returns `{"status":"ok","db":"ok"}`.
- [ ] Upload a flat-lay, confirm the cutout is cropped to the garment and the
      background is gone.
- [ ] Upload a worn photograph, confirm the forearm is not part of the cutout.
      If it is, use the erase endpoint and check the anchors are re-suggested.
- [ ] Confirm shoulder anchors land near the shoulder seam. On a sleeved
      garment the automatic suggestion lands at the sleeve tip, so this needs a
      manual correction and the corrected anchors must survive a reload.
- [ ] Delete a garment and confirm both the record and both files are gone.
- [ ] Analyse a full-body clip and confirm events carry timestamps that seek
      the video to the right moment.
- [ ] Analyse a waist-up clip and confirm the analyzer refuses rather than
      producing confident nonsense.

## The mirror

- [ ] Served over HTTPS, or from `localhost`.
- [ ] Camera permission granted on the phone that will be used for the demo.
- [ ] The garment replaces the shirt, and hair, face and hands remain visible.
- [ ] The fps overlay reads above 20 and the worst frame is under 100 ms.
- [ ] Walking out of frame shows the notice instead of a frozen last pose.

## Presentation

- [ ] Models are warm: no download happens during the demonstration.
- [ ] A recorded fallback video exists for each of the three features.
- [ ] The demo machine's network is not required by the mirror, but is required
      by the wardrobe and analyzer.
- [ ] The numbers quoted in the report match `docs/RESULTS.md`.

## Honesty

- [ ] Every measured figure is labelled with what it was measured on.
- [ ] Unmeasured claims are described as targets.
- [ ] Limitations named in the report match the ones named in the code.
