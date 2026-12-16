"""Simulated visible age at every refresh. Units are 1/3 ms."""
from math import ceil
from statistics import median

def test(refresh, policy, service_ms, phase=0):
    pending = active = visible = None
    changes = 0
    ages = []
    # Camera at 30 Hz. Process completion, arrival, then display on ties.
    for now in range(60000):
        if active and active[1] == now:
            visible = active[0]
            changes += 1
            active = None
        if now % 100 == 0 and (active is None or policy == 'latest'):
            pending = now
        if active is None and pending is not None:
            active = pending, now + service_ms*3
            pending = None
        if now % (3000 // refresh) == phase and visible is not None:
            ages.append((now-visible)/3)
    return (changes, round(median(ages), 1),
            round(sorted(ages)[ceil(len(ages)*.95)-1], 1),
            round(100*sum(age > 100 for age in ages)/len(ages), 1))

for cost in (22, 45, 65):
    for policy in ('drop', 'latest'):
        for hz in (60, 120):
            print(cost, policy, hz, test(hz, policy, cost))

# Vary the first display tick in 1/3 ms increments across one refresh period.
for cost in (45,65):
    for policy in ('drop','latest'):
        for hz in (60,120):
            p95s = [test(hz,policy,cost,p)[2] for p in range(3000//hz)]
            print('p95 range',cost,policy,hz,min(p95s),max(p95s))
