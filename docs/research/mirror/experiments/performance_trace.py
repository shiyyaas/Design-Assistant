"""Score one continuous eligible interval at fixed refresh. No arguments runs fixtures."""
import csv
import math
import sys


def score(rows, hz):
    if not math.isfinite(hz) or hz <= 0:
        raise ValueError("invalid refresh")
    ages, skews = [], []
    previous = None
    updates = bad = run = longest = count = 0
    for i, (tick, pose, mask) in enumerate(rows):
        if int(tick) != i:
            raise ValueError("include every refresh starting at zero")
        count += 1
        if pose == mask == "":
            previous = None
            run = 0
            bad += 1
            continue
        pair = float(pose), float(mask)
        now = i * 1000 / hz
        if any(not math.isfinite(x) or x > now + 1e-6 for x in pair):
            raise ValueError("invalid capture time")
        age = now - min(pair)
        skew = abs(pair[0] - pair[1])
        ages.append(age)
        skews.append(skew)
        bad += age > 100 + 1e-6 or skew > 40 + 1e-6
        if pair != previous:
            updates += 1
            run = 0
        run += 1
        longest = max(longest, run)
        previous = pair
    if not count:
        raise ValueError("empty interval")

    def p95(values):
        return round(sorted(values)[math.ceil(.95 * len(values)) - 1], 2) if values else None

    return dict(visible_pct=round(100 * len(ages) / count, 2),
                pairs_per_s=round(updates * hz / count, 2),
                age95=p95(ages), skew95=p95(skews),
                hold_ms=round(longest * 1000 / hz, 2),
                bad_pct=round(100 * bad / count, 2))


def fixture(case):
    for i in range(600):
        if case == "hidden" and 240 <= i < 300:
            yield i, "", ""
            continue
        source = 238 if case == "freeze" and 240 <= i < 300 else i - i % 2
        pose = source * 1000 / 60 - 50
        yield i, pose, pose - (50 if case == "late" else 0)


if __name__ == "__main__":
    if len(sys.argv) == 1:
        for case in ("steady", "freeze", "hidden", "late"):
            result = score(fixture(case), 60)
            print(case, result)
            assert result["bad_pct"] == dict(steady=0, freeze=9.67, hidden=10, late=100)[case]
    else:
        with open(sys.argv[1], newline="") as stream:
            rows = csv.reader(stream)
            if next(rows) != ["tick", "pose_capture_ms", "mask_capture_ms"]:
                raise ValueError("unexpected header")
            print(score(rows, float(sys.argv[2])))
