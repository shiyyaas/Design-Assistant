"""Run in the study 02 asset directory. VIDEO mode, stationary input, CPU."""
from time import perf_counter_ns
import mediapipe as mp
import numpy as np
from PIL import Image

v = mp.tasks.vision
def cpu(name):
    return mp.tasks.BaseOptions(model_asset_path=name,
                                delegate=mp.tasks.BaseOptions.Delegate.CPU)

frame = mp.Image(image_format=mp.ImageFormat.SRGB,
                 data=np.array(Image.open('pose.jpg').convert('RGB').resize((500,334))))
pose = v.PoseLandmarkerOptions(base_options=cpu('pose_landmarker_lite.task'),
                               running_mode=v.RunningMode.VIDEO)
mask = v.ImageSegmenterOptions(base_options=cpu('selfie_multiclass_256x256.tflite'),
                               running_mode=v.RunningMode.VIDEO,
                               output_category_mask=True, output_confidence_masks=False)
print(mp.__version__, np.__version__, Image.__version__)
samples = []
with v.PoseLandmarker.create_from_options(pose) as p, v.ImageSegmenter.create_from_options(mask) as m:
    for i in range(105):
        stamp = i*1000//30
        start = perf_counter_ns()
        landmarks = p.detect_for_video(frame, stamp)
        middle = perf_counter_ns()
        result = m.segment_for_video(frame, stamp)
        end = perf_counter_ns()
        pixels = result.category_mask.numpy_view().copy()
        copied = perf_counter_ns()
        assert landmarks.pose_landmarks and (pixels == 4).any()
        if i >= 5:
            samples.append([middle-start, end-middle, copied-end, copied-start])
ms = np.array(samples)/1e6
print('pose, segmentation, copy, total (ms)')
print(np.percentile(ms,[50,95],axis=0).round(3))
print('mask share of summed time', round(ms[:,1].sum()/ms[:,3].sum(),4))
print('pairs within 33.33 ms', int((ms[:,3] <= 1000/30).sum()))
