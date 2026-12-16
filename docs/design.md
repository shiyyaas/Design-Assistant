# Screen layouts and interactions

[Design system](../Design.md) · [Wardrobe screenshots](research/wardrobe/WARDROBE-APPS.md#design-references) · [Research library](research/README.md)

> **Superseded.** The approved screen behaviour is in [docs/blueprint/DESIGN.md](blueprint/DESIGN.md). This page is kept as a research sketch.

These layouts are proposals for a first prototype. The walkthrough follows a model preparing for a casting that requires black trousers and closed shoes.

## Navigation

Use three persistent destinations in order — **Wardrobe**, **Mirror**, **Runway**. Wardrobe contains Clothes, Looks and the planner. The editor opens from a garment, saved look or suggestion. Return restores the previous search, scroll position and selection.

On phones, float the labelled navigation above the safe area. On wide screens, move it to a leading sidebar and keep the selected item in a neighbouring pane. In focused editing and full-screen playback, replace navigation with task controls and a clear return action.

## 1. Wardrobe

```text
Wardrobe                          Add
[ Search by item, colour or tag      ]
  Clothes       Looks        Planner

 All    Tops    Bottoms    Shoes    …

 [photo]       [photo]       [photo]
 Blazer        Trousers ✓    Loafers

 [photo]       [photo]       [photo]
 Knit          Shirt         Boots

     ( Wardrobe    Mirror    Runway )
```

Start with three equal columns. Reduce to two when text grows or names become hard to distinguish. On desktop, add columns as space allows and reserve a detail pane once the grid can still show three comfortable columns. Keep the search query visible when filters change.

- **First visit** — show one action, **Add clothes**, with camera and selected photo options. Explain why a photo is needed. Defer any request for a portrait until personal preview.
- **Returning user** — test an optional saved or suggested look above the grid. Let the user dismiss it. The [wardrobe study](research/wardrobe/WARDROBE-APPS.md#next-study-before-choosing-a-design) compares this with opening directly on the grid.
- **No matches** — show active filters and **Clear filters**. Keep the typed query.
- **Item details** — show the original, category, colour and **Style this** first. Expand storage location, loan status, return date and wear history only when requested. Use a named colour alongside each swatch.

## 2. Review an outfit photo

Show the source at the top and a row for each possible garment below. Selecting a row highlights its source region. On desktop, pin the source beside the rows. Each row offers **Add**, **Already own** and **Skip**. A possible duplicate opens a side-by-side comparison before linking.

Keep the save action explicit, for example **Save 3 items**. If detection misses the shoes, offer **Select manually**. Preserve the successful crops when retrying a failed one. A garment may enter the wardrobe before it has enough visible landmarks for the mirror.

## 3. Build a casting look

```text
Back           Casting look        Save
Black trousers · Closed shoes
┌─────────────────────────────────────┐
│         [ivory shirt]               │
│                     [jacket]        │
│       [trousers 🔒]                 │
│                        [loafers]    │
└─────────────────────────────────────┘
 Shoes                    Replace  Undo
 [loafers]    [boots]    [lace-ups]
```

Opening **Style this** on the trousers pins them. Tap the shoes to open a horizontal tray. Replacing them leaves the trousers, shirt and jacket untouched. A visible picker supports search and keyboard selection. Dragging is optional. Offer move, resize and layer controls in the selected piece's menu.

Place the tray beside the board on desktop. Keep Save visible while the board changes. If the wardrobe lacks closed shoes, say **Add closed shoes to complete this look** and allow a draft. Offer **Plan for a date** after saving. Marking the look worn requires a separate action. Cancelling a plan leaves usage statistics unchanged.

## 4. Mirror

Use an edge-to-edge camera view with a compact top group for Back and camera controls. Place the garment strip below the torso. Keep **Stop camera** visible throughout the session. Hide the strip during a full-screen comparison and provide a labelled way to restore it.

Only preview supported pieces. For the casting look, show the shirt or jacket individually and keep the full outfit available in the editor. Label the view **Placement preview** and explain that size and physical fit are unknown.

| Condition | Response |
|---|---|
| Camera permission declined | Return to the saved look with an option to open settings |
| Hidden shoulder or hem | Offer **Review anchors** or **Use another photo** |
| Tracking lost | Fade the garment, retain the live view and show **Step back until both shoulders are visible** |
| Rapidly changing light | Switch controls to a solid backing without changing the camera image |
| Exit or app backgrounded | Release the camera and require an explicit restart |

See [native mirror research](research/mirror/README.md) for the rendering questions behind these states.

## 5. Runway review

Give the clip the largest uninterrupted area. Place the playback bar at the lower edge and timestamped observations below it. On desktop, use a list beside the player. The selected observation and playhead move together. Keep notes on an opaque background.

An example row might read **00:06.4–00:07.1 · More lateral movement than the reference**. Selecting it seeks to the relevant moment and offers replay. Label self-review and reference comparison separately. When feet leave the frame, show **Stride unavailable — feet out of view**. Avoid numeric confidence badges unless validated against human annotations.

Allow the user to attach a saved look to the session without counting a wear automatically. See [runway research](research/runway/README.md).

## Prototype review

1. Import one layered photo, resolve a duplicate and recover a missed item without restarting.
2. Pin the trousers, replace the shoes and undo. Verify the other pieces keep their positions.
3. Compare white and black garments in both themes. Check controls over moving video with transparency disabled and at large text sizes.
4. Complete the same tasks with a keyboard or screen reader. Selection, pinned items and errors must be announced.
5. Stop the camera, return to the original wardrobe filter and reopen the saved look. Cancel tomorrow's plan and check that wear history stays unchanged.
