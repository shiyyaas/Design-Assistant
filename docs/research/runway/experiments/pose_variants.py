"""Run in asset directory according to WALK-11.md. Single-image consistency only."""
from time import perf_counter
from pathlib import Path
import mediapipe as mp
import numpy as np
from PIL import Image

v = mp.tasks.vision
photo = np.asarray(Image.open("pose.jpg").convert("RGB").resize((500, 334)))
images = [mp.Image(image_format=mp.ImageFormat.SRGB, data=a.copy())
          for a in (photo, photo[:, ::-1])]
pairs = np.arange(11, 33).reshape(-1, 2)
ids = pairs.flatten()
swapped = pairs[:, ::-1].flatten()
print(mp.__version__, np.__version__, Image.__version__)
for size in ("lite", "full", "heavy"):
    path = Path(f"pose_landmarker_{size}.task")
    opts = v.PoseLandmarkerOptions(base_options=mp.tasks.BaseOptions(
        model_asset_path=str(path), delegate=mp.tasks.BaseOptions.Delegate.CPU))
    with v.PoseLandmarker.create_from_options(opts) as model:
        a, b = [model.detect(image) for image in images]
        times = []
        for _ in range(30):
            start = perf_counter()
            result = model.detect(images[0])
            times.append((perf_counter() - start) * 1000)
            assert result.pose_landmarks

    def coords(pred, indices):
        return np.array([(pred.pose_landmarks[0][i].x * 500,
                          pred.pose_landmarks[0][i].y * 334) for i in indices])

    mirrored = coords(b, swapped)
    mirrored[:, 0] = 500 - mirrored[:, 0]
    errors = np.linalg.norm(coords(a, ids) - mirrored, axis=1)
    print(size, "median,p95 ms", np.round(np.percentile(times, [50, 95]), 2),
          "median px", round(float(np.median(errors)), 2),
          "max foot px", round(float(max(errors[-6:])), 2))
