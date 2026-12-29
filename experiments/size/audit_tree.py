#!/usr/bin/env python3
"""Size breakdown of a directory tree.

Reports per-child sizes, the largest files and identical-file groups, so a
bundle can be ranked by what actually costs bytes. Used on the packaged worker
runtime and on Python environment directories.

    python experiments/size/audit_tree.py worker-dist --json audit.json
"""

import argparse
import hashlib
import json
from pathlib import Path


def file_size(path: Path) -> int:
    try:
        return path.stat().st_size if path.is_file() else 0
    except OSError:
        return 0


def tree_size(path: Path) -> int:
    if path.is_file():
        return file_size(path)
    total = 0
    for entry in path.rglob("*"):
        total += file_size(entry)
    return total


def children(root: Path) -> list[dict]:
    rows = []
    for entry in sorted(root.iterdir()):
        rows.append({"name": entry.name, "bytes": tree_size(entry), "dir": entry.is_dir()})
    return sorted(rows, key=lambda row: row["bytes"], reverse=True)


def largest(root: Path, count: int) -> list[dict]:
    files = [(file_size(p), p) for p in root.rglob("*") if p.is_file()]
    files.sort(reverse=True)
    return [{"path": str(p.relative_to(root)), "bytes": size} for size, p in files[:count]]


def digest(path: Path) -> str:
    sha = hashlib.sha256()
    with path.open("rb") as handle:
        for block in iter(lambda: handle.read(1 << 20), b""):
            sha.update(block)
    return sha.hexdigest()


def duplicates(root: Path, minimum: int) -> list[dict]:
    by_size: dict[int, list[Path]] = {}
    for path in root.rglob("*"):
        if path.is_file():
            size = file_size(path)
            if size >= minimum:
                by_size.setdefault(size, []).append(path)
    groups = []
    for size, paths in by_size.items():
        if len(paths) < 2:
            continue
        by_hash: dict[str, list[Path]] = {}
        for path in paths:
            by_hash.setdefault(digest(path), []).append(path)
        for hash_value, same in by_hash.items():
            if len(same) > 1:
                groups.append(
                    {
                        "bytes_each": size,
                        "wasted": size * (len(same) - 1),
                        "hash": hash_value[:16],
                        "paths": [str(p.relative_to(root)) for p in sorted(same)],
                    }
                )
    return sorted(groups, key=lambda group: group["wasted"], reverse=True)


def mb(value: int) -> str:
    return f"{value / 1_048_576:.1f}"


def report(root: Path, top: int, duplicate_minimum: int) -> dict:
    data = {
        "root": str(root),
        "total_bytes": tree_size(root),
        "children": children(root),
        "largest": largest(root, top),
        "duplicates": duplicates(root, duplicate_minimum),
    }
    print(f"# {root}")
    print(f"\nTotal: {mb(data['total_bytes'])} MB\n")
    print("| Entry | MB |")
    print("| --- | ---: |")
    for row in data["children"][:40]:
        print(f"| {row['name']}{'/' if row['dir'] else ''} | {mb(row['bytes'])} |")
    print("\n| File | MB |")
    print("| --- | ---: |")
    for row in data["largest"]:
        print(f"| {row['path']} | {mb(row['bytes'])} |")
    if data["duplicates"]:
        print("\nIdentical files (wasted space):\n")
        print("| Group | Each MB | Wasted MB |")
        print("| --- | ---: | ---: |")
        for group in data["duplicates"][:20]:
            print(f"| {group['paths'][0]} | {mb(group['bytes_each'])} | {mb(group['wasted'])} |")
    return data


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("root", type=Path)
    parser.add_argument("--json", type=Path, default=None)
    parser.add_argument("--top", type=int, default=40)
    parser.add_argument("--duplicate-minimum", type=int, default=1_000_000)
    args = parser.parse_args()
    data = report(args.root.resolve(), args.top, args.duplicate_minimum)
    if args.json:
        args.json.write_text(json.dumps(data, indent=2))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
