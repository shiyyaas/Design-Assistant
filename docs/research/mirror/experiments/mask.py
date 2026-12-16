"""Run alongside pose.jpg and selfie_multiclass_256x256.tflite from TRACKING.md."""
import mediapipe as mp
import numpy as np

v = mp.tasks.vision
opts = v.ImageSegmenterOptions(
    base_options=mp.tasks.BaseOptions(model_asset_path='selfie_multiclass_256x256.tflite'),
    output_category_mask=True, output_confidence_masks=True)
with v.ImageSegmenter.create_from_options(opts) as seg:
    result = seg.segment(mp.Image.create_from_file('pose.jpg'))
    labels = result.category_mask.numpy_view().squeeze().copy()
    score = result.confidence_masks[4].numpy_view().squeeze().copy()
    print(seg.labels, labels.shape, np.bincount(labels.ravel()))
    for i in range(6):
        region=labels==i
        print(i, 'clothes score > .1', int((score[region]>.1).sum()))
    # Horizontal translation of an already computed mask, zero outside the frame.
    for shift in [0,5,10,20,40]:
        old=labels==4
        new=np.full_like(labels,0)
        new[:,shift:]=labels[:,:labels.shape[1]-shift]
        print(shift, 'outside', int((old & (new!=4)).sum()),
              'skin/hair', int((old & np.isin(new,[1,2,3])).sum()),
              'missed',int((~old & (new==4)).sum()))
