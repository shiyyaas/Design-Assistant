# Wardrobe research 05 — Have I already added this?

16 December 2026 · [Wardrobe guide](README.md) · [Category and background tests](CLASSIFICATION.md)

**Recommendation.** Start with a reminder when the same file is imported twice. For different photos, test a short list of possible matches. Only the owner can confirm that two records describe the same physical garment. Two identical black work shirts might have different wear histories, storage locations or return dates.

## Three questions behind one import

| Question | Useful evidence | Safe action |
|---|---|---|
| Have we seen this file? | SHA-256 of the original bytes within this wardrobe | Reopen the earlier import and offer to select another item from the photo. |
| Is this a copy of a photo? | Perceptual hash or a descriptor trained for copy detection | Show the earlier photo even if it was resized or recompressed. |
| Is this the same garment in another photo? | Similarity between selected garment crops, visible details and owner confirmation | Offer to attach a new photo to an existing item. Keep separate records by default. |

A single photo can show several garments. An exact file match must still allow someone to import the shoes after saving the jacket. Compare selected pieces individually.

## Experiment — colour versus background

I tested the [repository fixture](../../../backend/fixtures/garment.png) against seven controlled inputs. The original on white was the reference. The last two inputs replace the garment RGB values while retaining its alpha mask. They simulate a change in appearance, not independent photos of real clothes.

- **Difference hash** compares neighbouring brightness values in a 9 × 8 grayscale image. Fewer differing bits means a closer match.
- **MobileNet cosine** compares the directions of the existing classifier’s 1,000 output scores before softmax. Higher means closer. This is a cheap baseline using available weights. A dedicated retrieval embedding would require its own test.

| Compared with original on white | Different bits out of 64 | MobileNet cosine |
|---|---:|---:|
| Identical input | 0 | 1.0000 |
| JPEG quality 65 | 0 | 0.9989 |
| Horizontal flip | 1 | 0.9994 |
| Same garment on grey | 9 | 0.9388 |
| Same garment on black | 47 | 0.8583 |
| Solid red fill on white | 0 | 0.8706 |
| Solid blue fill on white | 0 | 0.9704 |

**The blue fill ranked above both unchanged garments on new backgrounds.** Any cosine cutoff that accepts the black-background example also accepts the blue fill. The hash alone cannot even separate the two fills from the reference. This rules out automatic merging with either score on these examples. It gives no population error rate and says nothing about the performance of the untested models below.

## What to compare next

| Candidate | Evidence and proposed role |
|---|---|
| [SSCD](https://github.com/facebookresearch/sscd-copy-detection) | The authors target image copy detection. Evaluate on edited versions of one source photo, separately from new views. |
| [DINOv2](https://github.com/facebookresearch/dinov2) | General visual features. Compare nearest neighbours from standardised garment crops across poses and lighting. |
| [FashionCLIP](https://huggingface.co/patrickjohncyh/fashion-clip) | Fashion product representations. Test whether it retrieves the right item among similar silhouettes and colours. Include worn photos because the training images favour white backgrounds. |
| [DeepFashion2](https://github.com/switchablenorms/DeepFashion2) | Its consumer-to-shop pairs require matching pair IDs and matching positive style numbers. This supports product retrieval research. It cannot tell two owned copies of one product apart. |

For a small wardrobe, start with a direct comparison against each saved vector. A thousand 768-dimensional float32 vectors use about 2.93 MiB before metadata. Record the encoder version and crop method. Compare only compatible vectors and rebuild the index after an encoder change. Search only the current wardrobe and remove derived vectors when their photos are deleted.

## Proposed review interaction

Use the [photo review sheet](../../design.md#2-review-an-outfit-photo) and [Fits and SimpleCloset reference screens](WARDROBE-APPS.md#design-references). Show the new cutout beside a saved piece, with access to the original photos. Keep colours, visible seams and labels easy to inspect.

| New photo | Possible match |
|---|---|
| Navy blazer, partly covered | Navy blazer · added 12 Nov · rail B |
| View original | View saved photos |

**Same item** attaches the new photo while preserving purchase details, wear history and verified mirror anchors. **Different item** creates a separate record and remembers the rejected pair. **Decide later** saves the candidate for review. Allow undo. A pair of identical uniforms must be easy to keep separate.

## Pilot before choosing a model

1. Collect three consented photos of each of 30 physical garments, including similar pairs and identical copies. Use one flat lay, a second background and a worn view. Record identity independently of the photo.
2. Keep ten garments for tuning and twenty for evaluation. Keep lookalike pairs together. In evaluation, index one flat lay per garment and query with the other 40 photos. Repeat with the true item removed to simulate new purchases.
3. Compare the hash, MobileNet baseline, DINOv2 and FashionCLIP on identical crops. Repeat with a fixed neutral background. Evaluate edits of the same photo separately.
4. Report how often the correct garment appears in the first three suggestions, how often new items trigger a false prompt and how many seconds review adds or saves. Report lookalikes separately. Let owners flag visually indistinguishable pairs.
5. Keep the feature optional if reviewing suggestions takes longer than searching manually. Never infer a physical identity from a high similarity score alone.

## Reproduce the table

Use the backend dependencies and [classifier revision](https://github.com/shiyyaas/Design-Assistant/blob/cf319873533c4f5049186aa5dac0a72dd3feac01/backend/app/category.py). Run from the repository root. The first inference may download the model. The script creates no files in the wardrobe.

```sh
cd backend
python - <<'PY'
from app import category as c
from PIL import Image,ImageOps
import numpy as np
from io import BytesIO

model=c._session()
def features(x):
    a=np.asarray(x.convert("L").resize((9,8),Image.Resampling.LANCZOS))
    z=model.run(None,{model.get_inputs()[0].name:c._preprocess(x)})[0][0]
    return a[:,1:]>a[:,:-1],z/np.linalg.norm(z)
g=Image.open("fixtures/garment.png").convert("RGBA")
def on(bg,garment=g):
    x=Image.new("RGB",g.size,bg)
    x.paste(garment,mask=g.getchannel("A"))
    return x
base=on("white")
buf=BytesIO()
base.save(buf,"JPEG",quality=65)
ref,v=features(base)
for name,x in [("same",base),("jpeg",Image.open(buf)),("mirror",ImageOps.mirror(base)),
               ("grey",on("#808080")),("black",on("black")),
               ("red fill",on("white",(180,30,30))),("blue fill",on("white",(30,30,180)))]:
    h,w=features(x)
    print(name,np.count_nonzero(ref!=h),round(float(v@w),4))
PY
```
