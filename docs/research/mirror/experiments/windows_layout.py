"""Synthetic Direct3D upload and preview-space consistency checks."""
from math import dist

# A one-byte mask has 7 valid columns. Simulate an 8-byte source pitch.
rows = [bytes(row) for row in [[0,1,2,3,4,5,0], [4,2,4,1,5,3,4], [1,4,2,4,3,4,5]]]
source = b''.join(row + bytes([0]) for row in rows)
for pitch in (7,8):
    read = b''.join(source[y*pitch:y*pitch+7] for y in range(3))
    errors = sum((a == 4) != (b == 4) for a,b in zip(read,b''.join(rows)))
    print('pitch',pitch,'clothing errors',errors)
    assert (errors == 0) == (pitch == 8)

# Coordinates use continuous image edges. The view shows the full, reflected frame.
def project(x,y,width,height):
    scale = min(width/1280,height/720)
    return width/2+(640-x)*scale, height/2+(y-360)*scale

for dpi in (1,1.5,2):
    width,height = 800*dpi,600*dpi
    actual = project(320,180,width,height)
    stretched = (.75*width,.25*height)
    logical_only = project(320,180,800,600)
    print('scale',dpi,'position',actual,'stretch error',dist(actual,stretched),
          'ignored DPI error',round(dist(actual,logical_only),1))
    assert actual == (600*dpi,187.5*dpi)
