"""Idealised one-dimensional mask and linear-light tests. Python 3, no packages."""
from statistics import mean

# A 40 px hand moves across a 320 px surface at 20 px/frame.
def hand(frame):
    return set(range(20*frame, 20*frame+40))

for lag in (0, 1, 2):
    now = hand(5)
    delayed = hand(5-lag)
    print('lag', lag, 'painted hand %', 100*len(now-delayed)/len(now),
          'stale hole px', len(delayed-now))

# A flat new fabric lit by a linear illumination ramp and a moving shadow.
# Give every estimator the true mean illumination, making the comparison generous.
N = 256
def experiment(stripe, shadow):
    light = [(0.7 + 0.2*i/(N-1)) * (0.6 if shadow and 144 <= i < 176 else 1)
             for i in range(N)]
    observation = [v * (0.15 if stripe and 64 <= i < 96 else 0.6)
                   for i,v in enumerate(light)]
    def blur(radius):
        return [mean(observation[max(0,i-radius):i+radius+1]) for i in range(N)]
    def evaluate(signal):
        scale = mean(light)/mean(signal)
        errors = [abs(0.5*(s*scale-v)) for s,v in zip(signal,light)]
        return round(mean(errors),4)
    print(stripe, shadow, [evaluate(s) for s in ([1]*N, observation, blur(16), blur(48))])

for stripe in (False,True):
    for shadow in (False,True):
        experiment(stripe,shadow)
