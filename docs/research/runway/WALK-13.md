# 13 · Foot contact, cadence and the runway line

16 December 2026 · [Research guide](README.md) · [Placement examples](WALK-02.md)

**Identify which foot arrived, when it arrived and what was visible.** A close pair of ankles can occur while a foot is still swinging. Do not issue a crossover correction from the closest gap anywhere in a video.

## Evidence for contact candidates

[Zeni, Richards and Higginson](https://pmc.ncbi.nlm.nih.gov/articles/PMC2384115/) compared kinematic events with force measurements. Their coordinate approach uses heel and toe displacement relative to the sacrum. In the healthy treadmill subset, 94% of events were within one frame at 60 Hz. Those results used laboratory markers and force references. Video landmarks, changing depth and stage shoes introduce different errors.

The [runway cluster study, Figures 3–4](https://pmc.ncbi.nlm.nih.gov/articles/PMC11207723/) compares ankle separation at manually identified heel contact. It establishes a useful observation instant. The artwork represents group patterns rather than a target for a particular walker.

## Proposed detector to evaluate

1. Use original timestamps, track identity and anatomical side. Split at discontinuities, direction changes and camera cuts. Preserve the unfiltered coordinates for replay.
2. On a side view, test peaks in forward heel displacement relative to the hip midpoint and troughs in trailing toe displacement. Reverse the travel axis for return. A hip midpoint is an approximation to a sacrum marker.
3. Seek agreement with low foot height relative to the visible floor and slowing of the foot in scene coordinates. Keep the first visible contact distinct from full loading. In a front view, forward displacement is mostly depth. Use a manually verified contact or withhold the claim until a front-view method is validated.
4. Attach the last clearly airborne and first visibly contacting frames as a time bracket. If the hem covers both, mark unknown. Never insert the expected opposite foot solely because the sequence should alternate.
5. Retain turns, holds and deliberate accents as separately labelled intervals. A heel-first detector can miss a forefoot arrival. Use a neutral contact label unless the landing type is visible.

## Worked event trace

| Time, seconds | Side | Status |
|---:|---|---|
| 0.00 | Left | Contact |
| 0.48 | Right | Contact |
| 1.00 | Left | Contact |
| 1.50 | Unknown | Occluded |
| 2.02 | Left | Contact |

For the first three events, the two step intervals are 0.48 and 0.52 s. Cadence is 60 × 2 / 1.00 = 120 steps/min. The first left-to-left stride lasts 1.00 s. Keep the later 1.02 s left-to-left elapsed time separate from verified step timing. The hidden event cannot support right-foot placement, alternating-step symmetry or a claim about a missed beat.

For a marked lane, store signed landing positions with left/right identity. Compare the midpoint across successive pairs for drift. Report toe direction separately. Without a visible, calibrated contact, limit feedback to what can be replayed.

## Validation

Start with independent human contact brackets on both views. For a laboratory subset compare with synchronised force or pressure references if available. Match events one-to-one in chronological order on the same side. Report misses, extras, side swaps, median signed bias and p95 absolute error. Show sensitivity at 33, 67 and 100 ms as evaluation windows, not coaching standards. Score hidden intervals separately. Use [Study 10’s timing simulation](WALK-10.md) to separate frame rounding from detector failures.

A useful first result is a correct replay location with explicit uncertainty. Measure cadence only inside uninterrupted verified runs. The current [image feature named stride](../../../backend/app/runway/features.py) measures simultaneous ankle separation and cannot supply a stride duration.
