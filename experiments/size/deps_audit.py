#!/usr/bin/env python3
"""Which installed distributions the worker actually uses, and what they cost.

Declared requirements say what may be imported; this script records what *is*
imported while the real pipeline runs (cutout, category, anchors and a runway
clip), so a dependency can be removed on evidence rather than on a guess.

    python experiments/size/deps_audit.py --backend backend --clip clip.mp4 --json deps.json
"""

import argparse
import importlib.metadata as metadata
import json
import sys
import time
import traceback
from pathlib import Path


def installed() -> list[dict]:
    rows = []
    for dist in metadata.distributions():
        name = dist.metadata["Name"]
        if not name:
            continue
        total = 0
        for entry in dist.files or []:
            try:
                total += dist.locate_file(entry).stat().st_size
            except OSError:
                pass
        rows.append(
            {
                "name": name,
                "version": dist.version,
                "bytes": total,
                "requires": sorted(set(dist.requires or [])),
            }
        )
    return sorted(rows, key=lambda row: row["bytes"], reverse=True)


def imported_distributions(modules: set[str]) -> set[str]:
    top_level = {module.split(".")[0] for module in modules}
    mapping = metadata.packages_distributions()
    found = set()
    for name in top_level:
        found.update(mapping.get(name, []))
    return found


def run_pipeline(backend: Path, clip: Path | None) -> dict:
    sys.path.insert(0, str(backend))
    from PIL import Image

    from app.anchors import suggest_anchors
    from app.category import suggest_category
    from app.extraction import ExtractionMode, extract_garment
    from app.runway.analyze import analyze

    steps = {}
    fixture = backend / "fixtures" / "garment.png"
    image = Image.open(fixture).convert("RGBA")

    start = time.perf_counter()
    result = extract_garment(image, ExtractionMode.FLAT)
    steps["extract_flat"] = round(time.perf_counter() - start, 3)

    start = time.perf_counter()
    suggestion = suggest_category(image)
    steps["category"] = round(time.perf_counter() - start, 3)

    start = time.perf_counter()
    anchors = suggest_anchors(result.texture)
    steps["anchors"] = round(time.perf_counter() - start, 3)

    outcome = {"category": suggestion[0].value if suggestion else None, "anchors": len(anchors.model_dump())}
    if clip:
        start = time.perf_counter()
        payload = analyze(clip, None)
        steps["runway"] = round(time.perf_counter() - start, 3)
        outcome["runway"] = {"status": payload.get("status"), "events": len(payload.get("events") or [])}
    return {"steps": steps, "outcome": outcome}


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--backend", type=Path, default=Path("backend"))
    parser.add_argument("--clip", type=Path, default=None)
    parser.add_argument("--json", type=Path, default=None)
    args = parser.parse_args()

    before = set(sys.modules)
    error = None
    pipeline = {}
    try:
        pipeline = run_pipeline(args.backend.resolve(), args.clip)
    except Exception:
        error = traceback.format_exc()
    used_modules = set(sys.modules) - before
    used = imported_distributions(used_modules)

    rows = installed()
    for row in rows:
        row["imported"] = row["name"] in used
    unused = [row for row in rows if not row["imported"]]
    data = {
        "python": sys.version,
        "installed_total_bytes": sum(row["bytes"] for row in rows),
        "used_total_bytes": sum(row["bytes"] for row in rows if row["imported"]),
        "pipeline": pipeline,
        "error": error,
        "distributions": rows,
        "unused": unused,
        "top_level_modules": sorted({module.split(".")[0] for module in used_modules}),
    }

    print(f"Installed {len(rows)} distributions, {data['installed_total_bytes'] / 1_048_576:.0f} MB")
    print(f"Imported during the pipeline: {len(rows) - len(unused)}, {data['used_total_bytes'] / 1_048_576:.0f} MB")
    print("\n| Distribution | MB | Imported |")
    print("| --- | ---: | --- |")
    for row in rows:
        print(f"| {row['name']} {row['version']} | {row['bytes'] / 1_048_576:.1f} | {'yes' if row['imported'] else '**no**'} |")
    print("\nNot imported by any pipeline step:\n")
    for row in unused:
        print(f"- {row['name']} {row['version']}: {row['bytes'] / 1_048_576:.1f} MB")
    if error:
        print("\nPipeline error:\n" + error)
    if args.json:
        args.json.write_text(json.dumps(data, indent=2))
    return 0 if error is None else 1


if __name__ == "__main__":
    raise SystemExit(main())
