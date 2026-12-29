#!/usr/bin/env python3
"""Compare cutout models on the same fixtures, including an INT8 variant.

Every candidate is scored against the model the application uses today
(`u2net`) so a smaller model can be judged on mask agreement, not only size.

    python experiments/size/models_bench.py --fixtures backend/fixtures/garment.png \
        --models ~/.u2net --json models.json
"""

import argparse
import json
import statistics
import time
from pathlib import Path

import numpy as np
from PIL import Image

CANDIDATES = ["u2net", "u2netp", "silueta", "isnet-general-use", "u2net_human_seg"]
U2NET_MEAN = (0.485, 0.456, 0.406)
U2NET_STD = (0.229, 0.224, 0.225)
U2NET_SIZE = (320, 320)


def model_path(session, models: Path, candidate: str) -> Path | None:
    """rembg keeps the weight path on the session, but the attribute moved."""
    for attribute in ("u2net_path", "model_path", "path"):
        value = getattr(session, attribute, None)
        if value:
            return Path(value)
    for pattern in (f"{candidate}.onnx", f"{candidate}*.onnx"):
        matches = list(models.rglob(pattern))
        if matches:
            return matches[0]
    return None


def mask_of(data: Image.Image, session) -> Image.Image:
    from rembg import remove

    return remove(data, session=session, only_mask=True).convert("L")


def timed_mask(image: Image.Image, session, repeats: int) -> tuple[Image.Image, list[float]]:
    first = time.perf_counter()
    mask = mask_of(image, session)
    cold = time.perf_counter() - first
    times = []
    for _ in range(repeats):
        start = time.perf_counter()
        mask = mask_of(image, session)
        times.append(time.perf_counter() - start)
    return mask, [cold, statistics.median(times)]


def agreement(reference: np.ndarray, candidate: np.ndarray) -> dict:
    ref = reference > 127
    cand = candidate > 127
    union = np.logical_or(ref, cand).sum()
    inter = np.logical_and(ref, cand).sum()
    return {
        "iou": round(float(inter / union), 4) if union else 1.0,
        "mean_abs_alpha": round(float(np.abs(reference.astype(np.int16) - candidate.astype(np.int16)).mean()) / 255, 4),
        "coverage": round(float(cand.mean()), 4),
        "reference_coverage": round(float(ref.mean()), 4),
    }


def normalize(image: Image.Image) -> np.ndarray:
    small = image.convert("RGB").resize(U2NET_SIZE, Image.Resampling.LANCZOS)
    array = np.asarray(small, dtype=np.float32) / 255.0
    array = (array - np.array(U2NET_MEAN, dtype=np.float32)) / np.array(U2NET_STD, dtype=np.float32)
    return array.transpose(2, 0, 1)[None, ...]


def ort_mask(path: Path, image: Image.Image) -> tuple[Image.Image, float]:
    import onnxruntime as ort

    session = ort.InferenceSession(str(path), providers=["CPUExecutionProvider"])
    feed = {session.get_inputs()[0].name: normalize(image)}
    start = time.perf_counter()
    outputs = session.run(None, feed)
    elapsed = time.perf_counter() - start
    prediction = outputs[0][:, 0, :, :]
    low, high = float(prediction.min()), float(prediction.max())
    scaled = (prediction - low) / (high - low) if high > low else prediction
    mask = Image.fromarray((scaled[0] * 255).astype(np.uint8)).resize(image.size, Image.Resampling.BICUBIC)
    return mask, elapsed


def quantize(source: Path, target: Path) -> None:
    from onnxruntime.quantization import QuantType, quantize_dynamic

    quantize_dynamic(str(source), str(target), weight_type=QuantType.QUInt8)


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--fixtures", type=Path, nargs="+", required=True)
    parser.add_argument("--models", type=Path, required=True, help="U2NET_HOME containing u2net.onnx")
    parser.add_argument("--repeats", type=int, default=3)
    parser.add_argument("--json", type=Path, default=None)
    args = parser.parse_args()

    import os

    os.environ["U2NET_HOME"] = str(args.models)
    from rembg import new_session

    report = {"fixtures": {}, "models": {}}
    reference_masks: dict[str, np.ndarray] = {}
    images = {path.name: Image.open(path) for path in args.fixtures}

    for name, image in images.items():
        session = new_session("u2net")
        mask, times = timed_mask(image, session, args.repeats)
        reference_masks[name] = np.asarray(mask)
        report["fixtures"][name] = {"size": list(image.size), "cold": round(times[0], 3), "warm": round(times[1], 3)}

    for candidate in CANDIDATES:
        entry = {"path": None, "bytes": 0, "fixtures": {}}
        try:
            session = new_session(candidate)
            path = model_path(session, args.models, candidate)
            if path:
                entry["path"] = str(path)
                entry["bytes"] = Path(path).stat().st_size
            for name, image in images.items():
                mask, times = timed_mask(image, session, args.repeats)
                entry["fixtures"][name] = {
                    "cold": round(times[0], 3),
                    "warm": round(times[1], 3),
                    **agreement(reference_masks[name], np.asarray(mask)),
                }
        except Exception as error:  # a candidate may fail to download or load
            entry["error"] = f"{type(error).__name__}: {error}"
        report["models"][candidate] = entry

    matches = list(args.models.rglob("u2net.onnx"))
    source = matches[0] if matches else args.models / "u2net.onnx"
    if source.exists():
        target = args.models / "u2net_int8.onnx"
        entry = {"path": str(target), "bytes": 0, "fixtures": {}}
        try:
            start = time.perf_counter()
            quantize(source, target)
            entry["quantize_seconds"] = round(time.perf_counter() - start, 2)
            entry["bytes"] = target.stat().st_size
            fp32_masks = {}
            for name, image in images.items():
                fp32_mask, _ = ort_mask(source, image)
                fp32_masks[name] = np.asarray(fp32_mask)
            for name, image in images.items():
                int8_mask, elapsed = ort_mask(target, image)
                warm = []
                for _ in range(args.repeats):
                    _, step = ort_mask(target, image)
                    warm.append(step)
                fp32_warm = []
                for _ in range(args.repeats):
                    _, step = ort_mask(source, image)
                    fp32_warm.append(step)
                entry["fixtures"][name] = {
                    "int8_warm": round(statistics.median(warm), 3),
                    "fp32_warm": round(statistics.median(fp32_warm), 3),
                    "fp32_vs_rembg": agreement(reference_masks[name], fp32_masks[name]),
                    "int8_vs_fp32": agreement(fp32_masks[name], np.asarray(int8_mask)),
                    "int8_vs_rembg": agreement(reference_masks[name], np.asarray(int8_mask)),
                }
        except Exception as error:
            entry["error"] = f"{type(error).__name__}: {error}"
        report["models"]["u2net-int8-dynamic"] = entry

    print("| Model | MB | Fixture | Cold s | Warm s | IoU vs u2net | Alpha diff |")
    print("| --- | ---: | --- | ---: | ---: | ---: | ---: |")
    for name, entry in report["models"].items():
        for fixture, values in entry["fixtures"].items():
            print(
                "| {name} | {mb:.1f} | {fixture} | {cold} | {warm} | {iou} | {diff} |".format(
                    name=name,
                    mb=entry["bytes"] / 1_048_576,
                    fixture=fixture,
                    cold=values.get("cold", values.get("fp32_warm", "-")),
                    warm=values.get("warm", values.get("int8_warm", "-")),
                    iou=values.get("iou", values.get("int8_vs_fp32", {}).get("iou", "-")),
                    diff=values.get("mean_abs_alpha", values.get("int8_vs_fp32", {}).get("mean_abs_alpha", "-")),
                )
            )
        if entry.get("error"):
            print(f"| {name} | - | error | - | - | - | {entry['error']} |")
    if args.json:
        args.json.write_text(json.dumps(report, indent=2))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
