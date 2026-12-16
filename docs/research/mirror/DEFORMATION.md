# Mirror study 03 — How should a shirt move?

16 December 2026 · [Mirror guide](README.md) · [Tracking study](TRACKING.md)

**Recommendation for Android and Windows.** Test a six-anchor thin-plate spline (TPS) on a 20 × 28 grid alongside the original 10 × 14 grid. Check for local reversals before drawing. Start with a front-facing fitted top. Treat loose fabric, independent sleeve motion and simulated folds as separate experiments.

A wearer can rotate a shoulder without moving the waist. A single rotated rectangle cannot follow both. A smooth warp can bend the print between them, but the camera still supplies no view of the hidden side of the shirt. This distinction determines which defects more triangles can fix.

## What the competing methods need

| Method | Inputs and useful behaviour | Limitation for personal wardrobes |
|---|---|---|
| Similarity transform | Two shoulders give a position, scale and rotation. Useful as a cheap control. | The entire texture moves together. A sideways hip shift leaves the hem behind. |
| Piecewise affine mesh | Connect corresponding control points and interpolate inside triangles. Separate sleeve regions could follow elbow landmarks. | Sparse control points can kink a printed line. Sleeves need garment-specific attachments and foreground ordering. |
| Thin-plate spline | Fit a smooth mapping from screen anchors to source texture coordinates. Sample it at mesh vertices for GPU rendering. | The surface can fold over itself. The shoulder and hip points provide no independent sleeve or fabric dynamics. |
| Learned warp and synthesis | [CP-VTON](https://openaccess.thecvf.com/content_ECCV_2018/html/Bochao_Wang_Toward_Characteristic-Preserving_Image-based_ECCV_2018_paper.html) learns a TPS transformation. [VITON-HD](https://openaccess.thecvf.com/content/CVPR2021/html/Choi_VITON-HD_High-Resolution_Virtual_Try-On_via_Misalignment-Aware_Normalization_CVPR_2021_paper.html) addresses misalignment during image synthesis. | Their image results do not establish live latency, temporal consistency or exact preservation of a logo. |
| Simulated cloth | [XPBD](https://doi.org/10.1145/2994258.2994272) addresses how time step and iteration count affect constraint stiffness. A garment experiment would need a rest mesh, attachments, stretch and bend parameters, body collisions and time stepping. | A wardrobe PNG and six points do not specify fabric properties, seams, back panels or body geometry. A plausible animated fold cannot establish fit. |

**Visual references.** Compare the [VITON-HD examples](https://github.com/shadow2496/VITON-HD) with [Snap's cloth simulation template](https://developers.snap.com/lens-studio/4.55.1/references/templates/interactive/cloth-simulation). Look at printed details in the first and how an authored mesh is prepared in the second. For our [mirror screen](../../design.md#4-mirror), use a striped shirt and an asymmetric logo so skew and reflection are easy to see.

## Experiment — when does a finer mesh help?

I ran the [archived JavaScript solver](https://github.com/shiyyaas/Design-Assistant/blob/4ce11522c9ab38a2bf0d90632d88ebb1bbbdecb9/backend/web/tps.js) with the [original hem extrapolation and 20-pixel bounds padding](https://github.com/shiyyaas/Design-Assistant/blob/4ce11522c9ab38a2bf0d90632d88ebb1bbbdecb9/backend/web/mirror.js#L108-L167). The synthetic texture uses the neutral torso as its coordinate system. Each row varies horizontal shoulder separation, vertical offset of each shoulder in opposite directions and horizontal hip shift, all in pixels. The last row deliberately stresses the solver. These are inputs to a numerical test, not measured human poses.

For each triangle, compare the exact TPS at its centre of mass with the average of the three mapped vertex coordinates. The table reports the largest sampled difference in texture pixels. A reversed triangle has the opposite winding in texture space relative to this unreflected test layout.

| Separation / offset / shift | 10 × 14 · 280 triangles | 20 × 28 · 1,120 | 40 × 56 · 4,480 |
|---|---:|---:|---:|
| 240 / 0 / 0 | 0.000 | 0.000 | 0.000 |
| 200 / 25 / 40 | 0.643 | 0.201 | 0.063 |
| 120 / 35 / 60 | 3.093 | 0.855 | 0.255 |
| 60 / 45 / 90 | 6.311 | 2.327 | 0.786 |
| 20 / 45 / 90 | 9.754 | 3.217 | 1.064 |
| Reversals in last row | 11 of 280 | 44 of 1,120 | 201 of 4,480 |

The middle grid reduced the third case from 3.093 to 0.855 pixels at four times the triangle count. The most extreme case still had about 4% reversed triangles at every density. A finer grid can reproduce an invalid warp more precisely.

These checks cover the padded rectangle, including areas that might be transparent or masked. Triangle counts are not visible area percentages. Centroid samples do not bound every pixel's error. No camera, device GPU, actual fabric, dynamic solver or human judgement was involved.

## What the renderer should do

1. Apply preview mirroring once. Establish the expected winding from a valid reference layout, since a deliberate global reflection can change every sign.
2. Reject non-finite coordinates and collapsed anchor layouts. Compare signed areas against the expected orientation. Inspect the visible garment region separately from padding.
3. If visible triangles fold, fade the overlay and ask the wearer to face the camera. Keep the video live. Do not freeze an old shirt over a moving body.
4. For mild shoulder movement, compare printed-line bending and hem drift with the two-shoulder baseline. If the sleeve slides while the torso is stable, test sleeve anchors before adding more torso triangles.
5. For a loose hem, first test one authored asset with a pinned shoulder line and gravity. Compare motion after a stop with recorded fabric. Keep this optional until its preparation cost and device performance are known.

## Device decision

Use the [common motion sequence](COMPETITORS.md#first-comparison-protocol) with identical anchor tracks on Android and Windows. Compare 10 × 14 and 20 × 28, then try 40 × 56 only where visible error persists. Measure mesh update and GPU draw time separately, recording 95th percentile frame time, visible reversals, logo drift and recovery. Hold the segmentation mask fixed for the geometry comparison. Repeat with live masks to expose interactions with hand occlusion.

Choose the smallest grid that passes the print and alignment review on each platform. The shared requirement is a trustworthy preview. The two devices can use different grid densities.

## Reproduce all 15 cases

From a repository checkout containing the historical commit, run the following with Node.js. Tested with Node 24.22.3. The archived source and test are written to a temporary directory.

```sh
work=$(mktemp -d)
git show 4ce11522c9ab38a2bf0d90632d88ebb1bbbdecb9:backend/web/tps.js > "$work/tps03.mjs"
cat > "$work/test03.mjs" <<'JS'
import {solveTPS,mapPoint,buildMesh} from './tps03.mjs';
function torso(width,tilt=0,shift=0){
  const s=[[300-width/2,100-tilt],[300+width/2,100+tilt]];
  const h=[[210+shift,360],[390+shift,360]];
  return [...s,...h,...h.map(([x,y],i)=>
    [x+.15*(x-s[i][0]), y+.6*(y-s[i][1])])];
}
const texture=torso(240);
for(const args of [[240],[200,25,40],[120,35,60],[60,45,90],[20,45,90]]){
  const p=torso(...args), t=solveTPS(p,texture);
  const [x,y]=[0,1].map(i=>p.map(a=>a[i]));
  const box={minX:Math.min(...x)-20,maxX:Math.max(...x)+20,
             minY:Math.min(...y)-20,maxY:Math.max(...y)+20};
  for(const k of [1,2,4]){
    const {vertices,triangles}=buildMesh(t,box,10*k,14*k);
    let reversed=0;
    const errors=triangles.map(ids=>{
      const [a,b,c]=ids.map(i=>vertices[i]);
      if((b.tx-a.tx)*(c.ty-a.ty)-(c.tx-a.tx)*(b.ty-a.ty)<0) reversed++;
      const avg=f=>(a[f]+b[f]+c[f])/3;
      const [u,v]=mapPoint(t,avg('x'),avg('y'));
      return Math.hypot(u-avg('tx'),v-avg('ty'));
    });
    console.log(args,k,reversed,Math.max(...errors).toFixed(3));
  }
}
JS
node "$work/test03.mjs"
```
