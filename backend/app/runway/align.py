from dataclasses import dataclass

import warnings

import numpy as np


@dataclass
class Alignment:
    cost: float
    path: list[tuple[int, int]]
    deltas: np.ndarray  # (len(path), F) signed difference, query minus reference


def _cost_matrix(query: np.ndarray, reference: np.ndarray) -> np.ndarray:
    """Masked Euclidean distance; features missing on either side are ignored."""
    difference = query[:, None, :] - reference[None, :, :]
    distance = np.abs(difference)
    with warnings.catch_warnings():
        warnings.simplefilter("ignore", RuntimeWarning)
        cost = np.nanmean(distance, axis=2)
    cost[np.isnan(cost)] = np.inf
    return cost


def align(
    query: np.ndarray,
    reference: np.ndarray,
    *,
    band_ratio: float = 0.25,
) -> Alignment | None:
    """Banded dynamic time warping between two feature series."""
    n, m = len(query), len(reference)
    if n == 0 or m == 0:
        return None

    cost = _cost_matrix(query, reference)
    band = max(1, int(round(band_ratio * max(n, m))))

    accumulated = np.full((n, m), np.inf)
    back = np.zeros((n, m), dtype=np.int8)

    for i in range(n):
        low = max(0, int(i * m / n) - band)
        high = min(m - 1, int(i * m / n) + band)
        for j in range(low, high + 1):
            step = cost[i, j]
            if not np.isfinite(step):
                continue
            if i == 0 and j == 0:
                accumulated[i, j] = step
                continue
            options = (
                (accumulated[i - 1, j] if i else np.inf),
                (accumulated[i, j - 1] if j else np.inf),
                (accumulated[i - 1, j - 1] if i and j else np.inf),
            )
            choice = int(np.argmin(options))
            best = options[choice]
            if not np.isfinite(best):
                continue
            accumulated[i, j] = best + step
            back[i, j] = choice

    if not np.isfinite(accumulated[n - 1, m - 1]):
        return None

    path: list[tuple[int, int]] = []
    i, j = n - 1, m - 1
    while True:
        path.append((i, j))
        if i == 0 and j == 0:
            break
        step = back[i, j]
        if step == 0:
            i -= 1
        elif step == 1:
            j -= 1
        else:
            i, j = i - 1, j - 1
        if i < 0 or j < 0:
            break
    path.reverse()

    deltas = np.array([query[i] - reference[j] for i, j in path])
    return Alignment(cost=float(accumulated[n - 1, m - 1]), path=path, deltas=deltas)
