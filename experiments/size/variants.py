#!/usr/bin/env python3
"""What each removable dependency costs, and whether the pipeline survives it.

Starts from a directory installed with `pip install --target`, makes a
hard-linked copy per experiment (cheap, and deleting a link leaves the base
intact), removes one group of distributions, then runs the real cutout,
category, anchor and runway steps in a fresh interpreter.

    python experiments/size/variants.py --env /tmp/site --backend backend \
        --clip clip.mp4 --json variants.json
"""

import argparse
import json
import os
import shutil
import subprocess
import sys
import time
from pathlib import Path

STEPS: list[tuple[str, list[str]]] = [
    ("jax, jaxlib, sympy", ["jax", "jaxlib", "sympy"]),
    ("sounddevice, sentencepiece", ["sounddevice", "_sounddevice_data", "sentencepiece"]),
    ("matplotlib", ["matplotlib", "mpl_toolkits"]),
    ("scikit-image, networkx", ["skimage", "networkx"]),
    ("pymatting, numba, llvmlite", ["pymatting", "numba", "llvmlite"]),
    ("scipy", ["scipy", "scipy.libs"]),
    ("onnxruntime tools, flatbuffers", ["onnxruntime.tools", "flatbuffers"]),
    ("fontTools, absl, attrs", ["fontTools", "absl", "attr"]),
    ("pooch, tqdm, jsonschema", ["pooch", "tqdm", "jsonschema"]),
    ("Pillow", ["PIL"]),
    ("numpy", ["numpy", "numpy.libs"]),
    ("mediapipe", ["mediapipe"]),
    ("onnxruntime", ["onnxruntime"]),
]

PROBE = """
import json, sys, time
from PIL import Image
from app.anchors import suggest_anchors
from app.category import suggest_category
from app.runway.analyze import analyze

skip_cutout = len(sys.argv) > 3 and sys.argv[3] == "skip-cutout"
report = {}
image = Image.open(sys.argv[1]).convert("RGBA")
if not skip_cutout:
    from app.extraction import ExtractionMode, extract_garment
    start = time.perf_counter()
    cutout = extract_garment(image, ExtractionMode.FLAT)
    report["extract"] = round(time.perf_counter() - start, 3)
start = time.perf_counter()
suggestion = suggest_category(image)
report["category"] = round(time.perf_counter() - start, 3)
report["anchors"] = 0 if skip_cutout else len(suggest_anchors(cutout.texture).model_dump())
start = time.perf_counter()
payload = analyze(__import__("pathlib").Path(sys.argv[2]), None)
report["runway"] = round(time.perf_counter() - start, 3)
report["runway_status"] = payload.get("status")
print(json.dumps(report))
"""


def tree_size(root: Path) -> int:
    total = 0
    for entry in root.rglob("*"):
        try:
            if entry.is_file():
                total += entry.stat().st_size
        except OSError:
            pass
    return total


def hardlink_copy(source: Path, target: Path) -> None:
    if target.exists():
        shutil.rmtree(target)
    shutil.copytree(source, target, copy_function=os.link, symlinks=True)


def remove(site: Path, names: list[str]) -> list[str]:
    removed = []
    for name in names:
        matches = list(site.glob(name)) + list(site.glob(name + "-*.dist-info"))
        for match in matches:
            if match.is_dir():
                shutil.rmtree(match, ignore_errors=True)
            else:
                match.unlink(missing_ok=True)
            removed.append(match.name)
    return removed


def probe(
    env: Path,
    backend: Path,
    fixture: Path,
    clip: Path,
    models: Path,
    python: str | None = None,
    skip_cutout: bool = False,
) -> dict:
    environment = dict(os.environ)
    environment["PYTHONPATH"] = os.pathsep.join([str(env), str(backend)])
    environment["U2NET_HOME"] = str(models / "u2net")
    environment["WARDROBE_MODEL_CACHE"] = str(models)
    environment["OMP_NUM_THREADS"] = "2"
    start = time.perf_counter()
    run = subprocess.run(
        [python or sys.executable, "-c", PROBE, str(fixture), str(clip), "skip-cutout" if skip_cutout else "full"],
        capture_output=True,
        text=True,
        env=environment,
        timeout=900,
    )
    elapsed = round(time.perf_counter() - start, 2)
    output = run.stdout.strip().splitlines()
    result = json.loads(output[-1]) if run.returncode == 0 and output else None
    error = None
    if run.returncode != 0:
        lines = [line for line in run.stderr.strip().splitlines() if line.strip()]
        error = lines[-1] if lines else "failed"
    return {"ok": run.returncode == 0, "seconds": elapsed, "result": result, "error": error}


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--env", type=Path, required=True, help="site-packages installed with pip --target")
    parser.add_argument("--backend", type=Path, default=Path("backend"))
    parser.add_argument("--fixture", type=Path, default=Path("backend/fixtures/garment.png"))
    parser.add_argument("--clip", type=Path, required=True)
    parser.add_argument("--models", type=Path, required=True, help="model cache with u2net/ and the rest")
    parser.add_argument("--work", type=Path, default=Path("variant-work"))
    parser.add_argument("--json", type=Path, default=None)
    parser.add_argument("--single", metavar="LABEL", default=None, help="measure one environment only")
    parser.add_argument("--python", default=None, help="interpreter that owns --env, for a virtual environment")
    parser.add_argument("--skip-cutout", action="store_true", help="leave the rembg cutout out of the probe")
    args = parser.parse_args()

    base = args.env.resolve()
    base_bytes = tree_size(base)

    if args.single:
        outcome = probe(
            base, args.backend.resolve(), args.fixture, args.clip, args.models,
            args.python, args.skip_cutout,
        )
        print("| Variant | Size MB | Pipeline | Extract s | Runway s |")
        print("| --- | ---: | --- | ---: | ---: |")
        result = outcome["result"] or {}
        print(
            f"| {args.single} | {base_bytes / 1_048_576:.1f} | "
            f"{'pass' if outcome['ok'] else 'fail: ' + str(outcome['error'])} | "
            f"{result.get('extract', '-')} | {result.get('runway', '-')} |"
        )
        if args.json:
            args.json.write_text(json.dumps({"single": args.single, "bytes": base_bytes, **outcome}, indent=2))
        return 0
    work = args.work.resolve()
    work.mkdir(parents=True, exist_ok=True)

    rows = [
        {
            "variant": "baseline (installed requirements)",
            "removed": [],
            "bytes": base_bytes,
            "saved_bytes": 0,
            **probe(base, args.backend.resolve(), args.fixture, args.clip, args.models),
        }
    ]
    cumulative = work / "cumulative"
    hardlink_copy(base, cumulative)
    running = base_bytes
    for label, names in STEPS:
        removed = remove(cumulative, names)
        if not removed:
            continue
        size = tree_size(cumulative)
        outcome = probe(cumulative, args.backend.resolve(), args.fixture, args.clip, args.models)
        rows.append(
            {
                "variant": label,
                "removed": removed,
                "bytes": size,
                "saved_bytes": running - size,
                **outcome,
            }
        )
        if not outcome["ok"]:
            # Keep the removal: the next row then shows what else can go on top
            # of a broken state, which is why the row is marked failed.
            pass
        running = size

    data = {"baseline_bytes": base_bytes, "rows": rows}

    green = [row for row in rows if row["ok"]]
    if len(green) > 1:
        recommended: list[str] = []
        for row in green[1:]:
            recommended.extend(row["removed"])
        final = work / "recommended"
        hardlink_copy(base, final)
        remove(final, recommended)
        size = tree_size(final)
        outcome = probe(final, args.backend.resolve(), args.fixture, args.clip, args.models)
        rows.append(
            {
                "variant": "recommended set (all removals that passed)",
                "removed": recommended,
                "bytes": size,
                "saved_bytes": base_bytes - size,
                **outcome,
            }
        )
        data["recommended"] = {
            "removed": recommended,
            "bytes": size,
            "saved_bytes": base_bytes - size,
            "ok": outcome["ok"],
            "result": outcome["result"],
        }
    print("| Variant | Removed | Size MB | Saved MB | Pipeline | Extract s | Runway s |")
    print("| --- | --- | ---: | ---: | --- | ---: | ---: |")
    for row in rows:
        result = row.get("result") or {}
        print(
            "| {variant} | {count} paths | {size:.1f} | {saved:.1f} | {ok} | {extract} | {runway} |".format(
                variant=row["variant"],
                count=len(row["removed"]),
                size=row["bytes"] / 1_048_576,
                saved=row["saved_bytes"] / 1_048_576,
                ok="pass" if row["ok"] else f"**fail**: {row['error']}",
                extract=result.get("extract", "-"),
                runway=result.get("runway", "-"),
            )
        )
    if args.json:
        args.json.write_text(json.dumps(data, indent=2))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
