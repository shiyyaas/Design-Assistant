"""Synthetic single-worker queues. Integer timestamps in 1/3 milliseconds."""
from collections import deque
from math import ceil
from statistics import median

def simulate(policy, cost):
    pending, ages = deque(), []
    start = finish = None
    for now in range(0, 60000, 100):  # 20 seconds at 30 Hz
        while finish is not None and finish <= now:
            ages.append((finish-start)/3)
            if pending:
                start = pending.popleft()
                finish += cost(start)*3
            else:
                finish = None
        if finish is None:
            start, finish = now, now+cost(now)*3
        elif policy == 'fifo':
            pending.append(now)
        elif policy == 'latest':
            pending.clear()
            pending.append(now)
        elif policy != 'drop':
            raise ValueError(policy)
    # Include completions up to the 20 s boundary. Do not drain after it.
    if finish is not None and finish <= 60000:
        ages.append((finish-start)/3)
    p95 = sorted(ages)[ceil(.95*len(ages))-1]
    return len(ages), round(median(ages),1), round(p95,1)

for name, workload in [('steady',lambda t:22), ('overload',lambda t:45),
                       ('slowdown',lambda t:22 if t<30000 else 45)]:
    for mode in ('fifo','latest','drop'):
        print(name, mode, simulate(mode,workload))
