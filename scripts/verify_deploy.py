#!/usr/bin/env python3
"""Check a running deployment end to end.

    python scripts/verify_deploy.py https://your-app.hf.space
    python scripts/verify_deploy.py https://your-app.hf.space --video clip.mp4

Exercises the paths a user touches: the pages, a garment upload through
segmentation, the texture that the mirror reads, and deletion. With --video it
also runs the analyzer.

Uses only the standard library, so it works on a machine with nothing installed.
Exits non-zero if anything fails, which makes it usable as a smoke test.
"""

import argparse
import json
import sys
import time
import uuid
from pathlib import Path
from urllib.error import HTTPError, URLError
from urllib.request import Request, urlopen

FIXTURE = Path(__file__).resolve().parent.parent / "backend" / "fixtures" / "garment.png"


def call(url, method="GET", data=None, headers=None, timeout=300):
    request = Request(url, data=data, method=method, headers=headers or {})
    started = time.time()
    try:
        with urlopen(request, timeout=timeout) as response:
            return response.status, response.read(), time.time() - started
    except HTTPError as error:
        return error.code, error.read(), time.time() - started
    except URLError as error:
        return 0, str(error.reason).encode(), time.time() - started


def multipart(path, fields=None):
    boundary = "----verify" + uuid.uuid4().hex
    chunks = []
    for name, value in (fields or {}).items():
        chunks.append(
            f'--{boundary}\r\nContent-Disposition: form-data; name="{name}"\r\n\r\n{value}\r\n'.encode()
        )
    chunks.append(
        f'--{boundary}\r\nContent-Disposition: form-data; name="file"; '
        f'filename="{path.name}"\r\nContent-Type: application/octet-stream\r\n\r\n'.encode()
    )
    chunks.append(path.read_bytes())
    chunks.append(f"\r\n--{boundary}--\r\n".encode())
    return b"".join(chunks), {"Content-Type": f"multipart/form-data; boundary={boundary}"}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("url", help="base URL of the deployment")
    parser.add_argument("--video", help="a walking clip to send to the analyzer")
    args = parser.parse_args()
    base = args.url.rstrip("/")

    results = []

    def record(name, ok, detail):
        results.append(ok)
        print(f"  {'PASS' if ok else 'FAIL'}  {name:<24} {detail}")

    print(f"Checking {base}\n")

    status, body, took = call(base + "/healthz")
    record("health", status == 200 and b'"ok"' in body, f"{status} in {took:.1f}s")

    for page in ("/", "/runway.html", "/mirror.html"):
        status, body, took = call(base + page)
        record(f"page {page}", status == 200 and len(body) > 500, f"{status}, {len(body)} bytes")

    if not FIXTURE.exists():
        print(f"\nCannot find {FIXTURE}, so upload checks are skipped.")
        sys.exit(1)

    payload, headers = multipart(FIXTURE, {"mode": "flat"})
    status, body, took = call(base + "/garments", "POST", payload, headers)
    garment_id = None
    if status == 201:
        try:
            garment = json.loads(body)["garment"]
            garment_id = garment["id"]
            anchored = bool(garment.get("anchors"))
        except (KeyError, ValueError):
            anchored = False
    else:
        anchored = False
    record("upload garment", garment_id is not None and anchored, f"{status} in {took:.1f}s")

    if garment_id:
        status, body, took = call(base + f"/garments/{garment_id}/texture")
        record("texture", status == 200 and len(body) > 1000, f"{status}, {len(body)} bytes")

        status, _, took = call(base + f"/garments/{garment_id}", "DELETE")
        record("delete garment", status == 204, f"{status}")

    if args.video:
        path = Path(args.video)
        payload, headers = multipart(path)
        status, body, took = call(base + "/runway/analyze", "POST", payload, headers, timeout=900)
        detail = f"{status} in {took:.1f}s"
        ok = status == 200
        if ok:
            try:
                data = json.loads(body)
                detail += f", {data.get('status')}"
                if data.get("status") == "ok":
                    detail += f", {len(data.get('events', []))} events"
            except ValueError:
                ok = False
        record("runway analyze", ok, detail)

    passed = sum(results)
    print(f"\n{passed}/{len(results)} checks passed")
    sys.exit(0 if passed == len(results) else 1)


if __name__ == "__main__":
    main()
