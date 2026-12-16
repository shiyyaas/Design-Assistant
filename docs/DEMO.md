> **Stale.** This script was written for the browser client, which has been
> removed now that the product is two native apps. Rewrite it once the
> Android and desktop clients exist. The wardrobe and runway sections still
> describe behaviour that has not changed; the mirror section does not.

# Demonstration script

Roughly seven minutes. Each section has a fallback for when the live path fails.

## Before the room fills

1. Start the server and open the wardrobe page.
2. Warm every model: upload one flat-lay, one worn photograph, one clip.
3. Open the mirror on the phone and confirm the camera prompt appears once.
4. Keep the fallback recordings open in another tab.

## 1. The problem (40 s)

Show the commercial application clip. Point out the two things that were
measured: it stalls for up to 0.3 s during movement, and 59% of its frames are
duplicates. Those two numbers are the reason the mirror has a stall budget.

## 2. Wardrobe (2 min)

- Upload a flat-lay. The garment is cut out, cropped and given six anchors.
- Point at the anchors and say where they are wrong: the shoulders sit at the
  sleeve tip, which is why the editor exists.
- Drag the shoulder handles onto the seam and save.
- Filter by "Needs anchors" to show the review queue.
- Upload a worn photograph and show the skin exclusion flag.

Fallback: if extraction fails live, open the pre-loaded wardrobe.

## 3. Runway analyzer (2 min)

- Analyse a full-body walk against a reference.
- Click an event; the video seeks to that moment.
- Then analyse a waist-up clip and let it refuse. Say why the refusal matters:
  a system that always answers is not measurable.

Fallback: the recorded analysis, including the refusal.

## 4. Mirror (2 min)

- Start the camera, select a garment, and move.
- Point at the fps overlay.
- Step out of frame to show the notice.

Fallback: the recording, and be explicit that it is a recording.

## 5. What is not done (30 s)

Say it plainly:

- No evaluation against hand-drawn masks yet.
- Event thresholds are provisional and uncalibrated.
- The mirror has not been timed on the phone used for this demonstration, if
  that is true at the time.
