"""Measure category suggestion accuracy and abstention on a held-out set.

Usage:
    python scripts/evaluate_category.py --parquet test-00000-of-00001.parquet
    python scripts/evaluate_category.py --dir photos --labels labels.csv

The parquet form expects the fashiolabs/flatlay-to-model-pairs layout, whose
`category` column is one of top, bottom or full.
"""

import argparse
import io
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT / "backend"))

from PIL import Image  # noqa: E402

from app.category import suggest_category  # noqa: E402

EXPECTED = {"top": "tops", "bottom": "bottoms", "full": "dresses"}


def evaluate(samples: list[tuple[str, Image.Image, str]]) -> int:
    answered = correct = 0
    print("| Item | Expected | Suggested | Confidence | Outcome |")
    print("| --- | --- | --- | --- | --- |")

    for name, image, expected in samples:
        suggestion = suggest_category(image)
        if suggestion is None:
            outcome = "abstained"
        else:
            answered += 1
            category, confidence = suggestion
            hit = category.value == expected
            correct += hit
            outcome = "correct" if hit else "**wrong**"
        shown = f"{suggestion[0].value} @ {suggestion[1]:.2f}" if suggestion else "—"
        print(f"| {name} | {expected} | {shown} | {outcome} |")

    total = len(samples)
    print()
    print(f"- Items: {total}")
    print(f"- Answered: {answered} ({answered / total:.0%})")
    print(f"- Abstained: {total - answered} ({(total - answered) / total:.0%})")
    if answered:
        print(f"- Accuracy when it answers: {correct}/{answered} ({correct / answered:.0%})")
    print(f"- Accuracy across all items: {correct}/{total} ({correct / total:.0%})")
    return 0


def from_parquet(path: Path) -> list[tuple[str, Image.Image, str]]:
    import pyarrow.parquet as pq

    samples = []
    for row in pq.read_table(path).to_pylist():
        expected = EXPECTED.get(row["category"])
        if expected is None:
            continue
        image = Image.open(io.BytesIO(row["start"]["bytes"])).convert("RGB")
        samples.append((row["id"], image, expected))
    return samples


def from_directory(directory: Path, labels: Path) -> list[tuple[str, Image.Image, str]]:
    mapping = {}
    for line in labels.read_text().splitlines()[1:]:
        if not line.strip():
            continue
        name, expected = line.split(",")[:2]
        mapping[name.strip()] = expected.strip()
    samples = []
    for name, expected in mapping.items():
        path = directory / name
        if path.exists():
            samples.append((name, Image.open(path).convert("RGB"), expected))
    return samples


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--parquet", type=Path)
    parser.add_argument("--dir", type=Path)
    parser.add_argument("--labels", type=Path)
    args = parser.parse_args()

    if args.parquet:
        samples = from_parquet(args.parquet)
    elif args.dir and args.labels:
        samples = from_directory(args.dir, args.labels)
    else:
        parser.error("give --parquet, or --dir with --labels")
        return 2

    if not samples:
        print("No labelled samples found.")
        return 1
    return evaluate(samples)


if __name__ == "__main__":
    raise SystemExit(main())
