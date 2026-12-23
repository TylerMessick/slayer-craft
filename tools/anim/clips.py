"""Every Slayer Craft clip, authored as readable keys (see ef_anim.py). X right, Y forward, Z up, metres; 20 ticks = 1 s.
Hands default to the 'body' frame: origin at the chest joint, turning with the hips only."""
from ef_anim import K, S, R, A, L
import math
B = dict(r='body', l='body')
PR, PL = (0.55, -0.6, -0.7), (-0.55, -0.6, -0.7)      # elbows down and out
def cw(d): return (d[1], -d[0], 0.0)                    # edge of a level cut travelling left -> front -> right
def ccw(d): return (-d[1], d[0], 0.0)                   # right -> front -> left
Z0 = S(0, 0, 0)

# chudan: blade level with the enemy's throat, right foot leading
def stance(t, e='inout', **o):
    g = dict(root=R(off=(0, 0, -0.05), yaw=0, lean=0, side=0), torso=S(0, 4, 0), chest=S(-6, 5, 0), head=S(5, -6, 0),
             arm_r=A((0.07, 0.36, -0.10), pole=PR, blade=(-0.10, 0.88, 0.46), edge=(0, 0.45, -0.9)),
             arm_l=A('hilt', pole=PL), leg_r=L((0.14, 0.17, 0), (0.1, 1, 0), 0), leg_l=L((-0.15, -0.20, 0), (-0.25, 1, 0), 0))
    g.update(o)
    return K(t, e, **g)

CLIPS = {}
def clip(name, length, keys, layer='full', **phases):
    CLIPS[name] = dict(layer=layer, length=length, frames=B, phases=phases, keys=keys, loop=phases.pop('loop', False))

# =================================================================== WATER BREATHING
# First Form: Water Surface Slash. Coil at the left hip, then one level cut as flat as still water.
clip('water_1', 20, [
    stance(0),
    K(4, 'out', root=R(off=(0, 0, -0.13), yaw=-22, lean=6), torso=S(-22, 5, 0), chest=S(-30, 6, -4), head=S(44, -8, 0),
      arm_r=A((-0.27, 0.20, -0.16), pole=(0.7, 0.5, -0.4), blade=(-0.72, -0.69, 0.06), edge=(-0.69, 0.72, 0)),
      arm_l=A((-0.33, 0.06, -0.22), pole=(-0.8, -0.6, -0.2)),
      leg_r=L((0.13, 0.12, 0)), leg_l=L((-0.17, -0.22, 0))),
    K(5.2, 'in', torso=S(-19, 5, 0), chest=S(-27, 7, -4)),
    K(6.4, 'lin', root=R(off=(0, 0.02, -0.19), yaw=2, lean=11), torso=S(2, 6, 0), chest=S(4, 7, 0), head=S(-6, -10, 0),
      arm_r=A((0.02, 0.50, 0.04), pole=(0.7, -0.2, -0.6), blade=(-0.12, 0.99, 0.0), edge=cw((-0.12, 0.99))),
      arm_l=A((-0.40, 0.10, -0.12), pole=(-0.8, -0.6, -0.4)),
      leg_r=L((0.16, 0.42, 0)), leg_l=L((-0.18, -0.34, 0.0))),
    K(7.6, 'out', root=R(off=(0, 0.04, -0.21), yaw=22, lean=10), torso=S(20, 5, 0), chest=S(26, 5, 3), head=S(-52, -8, 0),
      arm_r=A((0.52, 0.26, 0.08), pole=(0.3, -0.8, -0.5), blade=(0.97, 0.10, 0.03), edge=cw((0.97, 0.10))),
      arm_l=A((-0.42, -0.14, -0.02), pole=(-0.6, -0.8, -0.3))),
    K(11, 'out3', root=R(off=(0, 0.04, -0.20), yaw=28, lean=8), torso=S(24, 4, 0), chest=S(30, 3, 4), head=S(-64, -6, 0),
      arm_r=A((0.55, 0.06, 0.10), blade=(0.72, -0.68, 0.10), edge=cw((0.72, -0.68))),
      arm_l=A((-0.44, -0.20, 0.02))),
    stance(20),
], windup=5, contact=6, contact_end=9, lock=12)

# Second Form: Water Wheel. Spring off both feet, tuck, and turn over once with the blade fixed at the rim of the wheel.
WB = dict(blade=(0.0, 0.80, 0.60), edge=(0, 0.60, -0.80))
clip('water_2', 26, [
    stance(0),
    K(4, 'out', root=R(off=(0, -0.02, -0.26), lean=16), torso=S(0, 14, 0), chest=S(8, 12, 0), head=S(-6, -34, 0),
      arm_r=A((0.24, -0.04, 0.42), pole=(1, 0.3, 0.0), blade=(0.05, -0.80, 0.55), edge=(0, 0.55, 0.80)),
      arm_l=A('hilt', pole=(-1, 0.3, 0.1)), leg_r=L((0.15, 0.10, 0)), leg_l=L((-0.15, -0.14, 0))),
    K(6, 'in', root=R(off=(0, 0, 0.02), lean=6), torso=S(0, -6, 0), chest=S(0, -10, 0), head=S(0, 4, 0),
      arm_r=A((0.10, 0.12, 0.62), pole=(1, 0.1, -0.2), blade=(0.0, -0.45, 0.89), edge=(0, 0.89, 0.45)),
      leg_r=L((0.13, -0.05, 0.12), (0, 1, 0), 0.6), leg_l=L((-0.13, -0.16, 0.10), (0, 1, 0), 0.6)),
    K(8.5, 'lin', root=R(off=(0, 0, 0.10), lean=95), torso=S(0, 12, 0), chest=S(0, 12, 0), head=S(0, 8, 0),
      arm_r=A((0.05, 0.46, 0.24), pole=(1, -0.1, -0.4), **WB),
      leg_r=L((0.13, 0.20, 0.36), (0, 1, 0.3), 1), leg_l=L((-0.13, 0.12, 0.30), (0, 1, 0.3), 1)),
    K(12, 'lin', root=R(off=(0, 0, 0.12), lean=245), torso=S(0, 16, 0), chest=S(0, 14, 0),
      arm_r=A((0.05, 0.48, 0.20), **WB), leg_r=L((0.13, 0.22, 0.40), None, 1), leg_l=L((-0.13, 0.14, 0.34), None, 1)),
    K(15, 'out', root=R(off=(0, 0.02, -0.18), lean=378), torso=S(0, 14, 0), chest=S(0, 10, 0), head=S(0, -30, 0),
      arm_r=A((0.04, 0.44, -0.22), pole=PR, blade=(0.0, 0.90, -0.42), edge=(0, -0.42, -0.90)),
      leg_r=L((0.15, 0.32, 0), (0, 1, 0), 0), leg_l=L((-0.16, -0.26, 0), (-0.2, 1, 0), 0)),
    K(18, 'out3', root=R(off=(0, 0.02, -0.30), lean=386), torso=S(0, 16, 0), arm_r=A((0.04, 0.40, -0.30), blade=(0.0, 0.86, -0.50))),
    stance(26, root=R(off=(0, 0, -0.05), yaw=0, lean=360, side=0)),
], windup=5, contact=7, contact_end=16, lock=19)

# Third Form: Flowing Dance. Five cuts joined without a stop, the body turning through the middle one.
clip('water_3', 40, [
    stance(0),
    K(3, 'out', root=R(off=(0, 0, -0.08), yaw=18), chest=S(24, -4, 6), torso=S(12, 0, 4), head=S(-40, -2, 0),
      arm_r=A((0.40, 0.02, 0.44), pole=(1, -0.3, -0.3), blade=(0.55, -0.40, 0.73), edge=(0.2, 0.9, 0.35)), arm_l=A((-0.12, 0.34, 0.20), pole=PL)),
    # 1: high right to low left
    K(6.5, 'inout', root=R(off=(0.04, 0, -0.17), yaw=-16, lean=10), torso=S(-14, 8, -6), chest=S(-26, 10, -8), head=S(44, -12, 0),
      arm_r=A((-0.26, 0.38, -0.24), pole=(0.8, 0.1, -0.5), blade=(-0.74, 0.55, -0.38), edge=(-0.45, -0.1, -0.85)),
      arm_l=A((-0.42, -0.04, 0.05), pole=(-0.6, -0.8, 0)), leg_r=L((0.08, 0.34, 0)), leg_l=L((-0.20, -0.26, 0))),
    K(8.5, 'inout', root=R(yaw=-26, lean=8), chest=S(-32, 4, -4),
      arm_r=A((-0.36, 0.16, -0.10), blade=(-0.80, -0.55, -0.20), edge=(-0.40, 0.5, 0.75))),
    # 2: low left, rising to the right
    K(12, 'inout', root=R(off=(-0.04, 0, -0.08), yaw=20, lean=-2), torso=S(14, -4, 6), chest=S(26, -8, 8), head=S(-46, 6, 0),
      arm_r=A((0.42, 0.24, 0.40), pole=(0.8, -0.6, -0.4), blade=(0.70, 0.38, 0.60), edge=(0.55, 0.1, -0.05)),
      arm_l=A((-0.40, 0.10, -0.20), pole=PL), leg_r=L((0.18, -0.10, 0)), leg_l=L((-0.10, 0.30, 0))),
    K(14, 'inout', root=R(yaw=44), arm_r=A((0.50, -0.02, 0.18), blade=(0.86, -0.50, 0.12), edge=cw((0.86, -0.5)))),
    # 3: one full turn, blade level at arm's length, water trailing behind
    K(21, 'inout', root=R(off=(0, 0, -0.18), yaw=360, lean=6), torso=S(18, 4, 0), chest=S(24, 2, 0), head=S(-30, -4, 0),
      arm_r=A((0.52, 0.20, 0.02), pole=(0.4, -0.8, -0.5), blade=(0.96, 0.26, -0.04), edge=cw((0.96, 0.26))),
      arm_l=A((-0.46, -0.06, 0.06), pole=(-0.4, -0.9, 0)), leg_r=L((0.16, 0.30, 0)), leg_l=L((-0.18, -0.28, 0))),
    # 4: returning level cut, right to left
    K(23, 'inout', root=R(yaw=372), arm_r=A((0.50, 0.02, 0.10), blade=(0.80, -0.55, 0.22), edge=ccw((0.8, -0.55)))),
    K(27, 'inout', root=R(off=(0, 0, -0.20), yaw=340, lean=8), torso=S(-16, 6, 0), chest=S(-26, 6, -4), head=S(42, -8, 0),
      arm_r=A((-0.30, 0.38, 0.00), pole=(0.8, 0.2, -0.5), blade=(-0.90, 0.42, -0.05), edge=ccw((-0.9, 0.42))),
      arm_l=A((-0.38, 0.02, -0.26), pole=PL), leg_r=L((0.10, 0.10, 0)), leg_l=L((-0.20, -0.16, 0))),
    # 5: gathered overhead and let fall straight down
    K(30, 'inout', root=R(off=(0, 0, 0.0), yaw=360, lean=-4), torso=S(0, -6, 0), chest=S(0, -8, 0), head=S(0, 2, 0),
      arm_r=A((0.08, 0.10, 0.56), pole=(1, 0.2, 0), blade=(0.0, -0.62, 0.78), edge=(0, 0.78, 0.62)), arm_l=A('hilt', pole=(-1, 0.2, 0)),
      leg_r=L((0.14, 0.24, 0)), leg_l=L((-0.15, -0.20, 0))),
    K(33, 'in', root=R(off=(0, 0.02, -0.24), lean=14), torso=S(0, 12, 0), chest=S(0, 10, 0), head=S(0, -26, 0),
      arm_r=A((0.04, 0.44, -0.26), pole=PR, blade=(0.0, 0.88, -0.46), edge=(0, -0.46, -0.88)), leg_r=L((0.15, 0.44, 0)), leg_l=L((-0.18, -0.34, 0))),
    K(35, 'out3', root=R(off=(0, 0.02, -0.26))),
    stance(40, root=R(off=(0, 0, -0.05), yaw=360, lean=0, side=0)),
], windup=4, contact=5, contact_end=34, lock=35)

# Fourth Form: Striking Tide. Three heavy cuts, each a wave breaking on the same shore.
clip('water_4', 32, [
    stance(0),
    K(4, 'out', root=R(off=(0, -0.03, -0.12), yaw=26, lean=-2), torso=S(20, 0, 4), chest=S(30, -4, 6), head=S(-54, 0, 0),
      arm_r=A((0.36, -0.08, 0.38), pole=(1, -0.1, -0.2), blade=(0.50, -0.66, 0.55), edge=(0.75, 0.62, 0.1)), arm_l=A('hilt', pole=(-0.3, 0.6, -0.8)),
      leg_r=L((0.18, 0.04, 0)), leg_l=L((-0.15, -0.26, 0))),
    K(6.5, 'in', root=R(off=(0, 0.03, -0.24), yaw=-14, lean=12), torso=S(-14, 8, -4), chest=S(-24, 10, -6), head=S(34, -14, 0),
      arm_r=A((-0.18, 0.44, -0.16), pole=(0.8, 0, -0.6), blade=(-0.55, 0.80, -0.22), edge=(-0.72, -0.55, -0.4)),
      leg_r=L((0.14, 0.44, 0)), leg_l=L((-0.20, -0.32, 0))),
    K(8, 'out', root=R(yaw=-30), chest=S(-34, 8, -4), arm_r=A((-0.38, 0.22, -0.18), pole=(0.8, 0.6, -0.4), blade=(-0.92, -0.32, -0.2), edge=(-0.3, 0.9, 0.2))),
    K(11, 'inout', root=R(off=(0, 0, -0.14), yaw=-34, lean=2), torso=S(-20, 2, -2), chest=S(-34, 0, -6), head=S(66, -2, 0),
      arm_r=A((-0.34, 0.06, 0.26), pole=(0.5, 0.8, 0), blade=(-0.58, -0.66, 0.46), edge=(-0.75, 0.66, 0)), leg_l=L((-0.20, -0.10, 0))),
    K(13.5, 'in', root=R(off=(0, 0.03, -0.24), yaw=16, lean=12), torso=S(14, 8, 4), chest=S(24, 10, 6), head=S(-40, -14, 0),
      arm_r=A((0.24, 0.42, -0.12), pole=(0.6, -0.5, -0.7), blade=(0.55, 0.80, -0.22), edge=(0.72, -0.55, -0.4)),
      leg_l=L((-0.14, 0.42, 0)), leg_r=L((0.22, -0.28, 0))),
    K(15, 'out', root=R(yaw=32), chest=S(34, 8, 4), arm_r=A((0.44, 0.16, -0.14), blade=(0.92, -0.32, -0.2), edge=(-0.3, -0.9, 0.2))),
    # third: the whole body winds under it, then the largest wave
    K(19, 'inout', root=R(off=(0, -0.02, -0.02), yaw=8, lean=-8), torso=S(4, -8, 0), chest=S(8, -12, 0), head=S(-12, 10, 0),
      arm_r=A((0.10, -0.02, 0.58), pole=(1, 0.2, 0), blade=(0.05, -0.86, 0.50), edge=(0, 0.50, 0.86)), arm_l=A('hilt', pole=(-1, 0.2, 0)),
      leg_r=L((0.16, 0.10, 0.10)), leg_l=L((-0.16, -0.20, 0))),
    K(21.5, 'in3', root=R(off=(0, 0.04, -0.32), yaw=0, lean=20), torso=S(0, 14, 0), chest=S(0, 14, 0), head=S(0, -38, 0),
      arm_r=A((0.03, 0.46, -0.28), pole=PR, blade=(0.0, 0.82, -0.57), edge=(0, -0.57, -0.82)), leg_r=L((0.16, 0.52, 0)), leg_l=L((-0.20, -0.38, 0))),
    K(25, 'out3', root=R(off=(0, 0.04, -0.34)), arm_r=A((0.03, 0.44, -0.31))),
    stance(32),
], windup=5, contact=6, contact_end=22, lock=26)

# Fifth Form: Blessed Rain After the Drought. No force in it: the blade is lifted, and passes.
clip('water_5', 36, [
    stance(0),
    K(8, 'inout', root=R(off=(0, 0, 0.0)), torso=Z0, chest=S(10, -2, 0), head=S(-8, 6, 0),
      arm_r=A((0.24, 0.20, 0.26), pole=(0.8, -0.2, -0.7), blade=(0.06, -0.06, 1.0), edge=(-0.2, 1, 0)), arm_l=A('hilt', pole=PL),
      leg_r=L((0.11, 0.05, 0)), leg_l=L((-0.11, -0.05, 0))),
    K(12, 'inout', root=R(yaw=12), chest=S(20, -2, 0), head=S(-28, 8, 0),
      arm_r=A((0.40, 0.02, 0.24), pole=(0.8, -0.5, -0.5), blade=(0.80, -0.50, 0.33), edge=ccw((0.8, -0.5)))),
    K(16.5, 'inout', root=R(off=(0, 0.03, -0.07), yaw=-6, lean=3), torso=S(-8, 2, 0), chest=S(-14, 2, 0), head=S(24, 6, 0),
      arm_r=A((-0.10, 0.48, 0.10), pole=(0.8, -0.1, -0.6), blade=(-0.35, 0.93, 0.02), edge=ccw((-0.35, 0.93))), arm_l=A((-0.36, 0.06, -0.24), pole=PL),
      leg_r=L((0.13, 0.36, 0)), leg_l=L((-0.14, -0.20, 0))),
    K(19, 'inout', root=R(yaw=-22), torso=S(-14, 2, 0), chest=S(-26, 0, 0), head=S(48, 8, 0),
      arm_r=A((-0.40, 0.26, 0.10), pole=(0.8, 0.5, -0.4), blade=(-0.97, -0.22, -0.02), edge=ccw((-0.97, -0.22)))),
    # the blade lowers with the rain, head bowed
    K(26, 'inout', root=R(off=(0, 0, -0.02), yaw=-10, lean=2), torso=S(-4, 3, 0), chest=S(-8, 4, 0), head=S(14, 26, 0),
      arm_r=A((0.34, 0.12, -0.30), pole=PR, blade=(0.32, 0.62, -0.72), edge=(0.5, -0.5, -0.3)), arm_l=A((-0.37, 0.04, -0.29), pole=PL)),
    K(30, 'lin'),
    stance(36),
], windup=12, contact=15, contact_end=19, lock=28)

# =================================================================== MIST BREATHING
# Nothing announces a Mist cut: the body is loose, low and already moving when the blade arrives.
def turn(a, b): return tuple(b[i] - a[i] for i in range(3))      # the edge leads the way the blade is travelling

# First Form: Low Clouds, Distant Haze. The blade is drawn back past the ear and the whole body goes in behind the point.
clip('mist_1', 20, [
    stance(0),
    K(3.6, 'out', root=R(off=(0, -0.07, -0.21), yaw=30, lean=6), torso=S(18, 2, 0), chest=S(30, -2, 0), head=S(-74, -4, 0),
      arm_r=A((0.30, -0.18, 0.16), pole=(0.9, -0.5, 0.2), blade=(-0.12, 0.99, -0.04), edge=(0.2, 0, -0.98)),
      arm_l=A((-0.02, 0.50, 0.12), pole=(-0.8, 0, -0.6)), leg_r=L((0.16, 0.04, 0)), leg_l=L((-0.16, -0.36, 0))),
    K(5, 'in', root=R(off=(0, -0.08, -0.23))),
    K(6.4, 'snap', root=R(off=(0, 0.10, -0.31), yaw=-20, lean=25), torso=S(-14, 9, 0), chest=S(-28, 9, 0), head=S(58, -30, 0),
      arm_r=A((0.04, 0.60, 0.10), pole=(0.8, 0, -0.6), blade=(0.03, 1.0, 0.0), edge=(0.1, 0, -1), stretch=1.08),
      arm_l=A((-0.40, -0.30, 0.02), pole=(-0.6, -0.8, 0)), leg_r=L((0.12, 0.60, 0)), leg_l=L((-0.17, -0.50, 0))),
    K(11, 'out3', root=R(off=(0, 0.10, -0.33)), arm_r=A((0.04, 0.58, 0.07), blade=(0.02, 1.0, -0.03), stretch=1.05)),
    stance(20),
], windup=4, contact=6, contact_end=9, lock=12)

# Second Form: Eight-Layered Mist. Seven cuts too close together to count, and one that is not.
_E = [((0.36, 0.06, 0.34), (0.50, -0.30, 0.81)), ((-0.24, 0.38, -0.20), (-0.70, 0.60, -0.38)), ((0.36, 0.36, -0.20), (0.72, 0.62, -0.31)), ((-0.26, 0.24, 0.32), (-0.60, 0.16, 0.78)),
      ((0.44, 0.30, 0.02), (0.88, 0.46, -0.02)), ((-0.32, 0.34, 0.04), (-0.88, 0.46, 0.04)), ((0.34, 0.16, 0.36), (0.52, -0.06, 0.85)), ((-0.24, 0.40, -0.22), (-0.66, 0.62, -0.42))]
def layer(i, t):
    side = 1 if i % 2 == 0 else -1; hand, d = _E[i]; e = turn(_E[i - 1][1], d) if i else (0.3, 0.9, 0.3)
    return K(t, 'inout', root=R(off=(side * 0.02, 0.01 * i, -0.20), yaw=side * 13, lean=11, side=side * 3), torso=S(side * 10, 7, 0), chest=S(side * 22, 7, side * 4), head=S(-side * 42, -20, 0),
             arm_r=A(hand, pole=(0.8, -0.1, -0.5), blade=d, edge=e), arm_l=A((-0.38, 0.02 + side * 0.10, -0.12 - side * 0.06), pole=PL),
             leg_r=L((0.17, 0.30 if side < 0 else 0.20, 0)), leg_l=L((-0.17, -0.30 if side < 0 else -0.22, 0)))
clip('mist_2', 34, [
    stance(0), *[layer(i, 3 + i * 2) for i in range(8)],
    K(18.6, 'out', root=R(off=(0, 0, -0.22), yaw=-30, lean=6), torso=S(-22, 5, 0), chest=S(-34, 4, -4), head=S(74, -10, 0),
      arm_r=A((-0.32, 0.10, -0.08), pole=(0.6, 0.6, -0.4), blade=(-0.70, -0.70, 0.12), edge=(-0.7, 0.7, 0)), arm_l=A((-0.32, 0.18, -0.14), pole=(-0.8, -0.4, -0.3))),
    K(20.4, 'in', root=R(off=(0, 0.05, -0.27), yaw=6, lean=14), torso=S(6, 8, 0), chest=S(10, 8, 0), head=S(-14, -20, 0),
      arm_r=A((0.10, 0.52, 0.02), pole=(0.7, -0.2, -0.6), blade=(0.10, 0.99, 0.0), edge=cw((0.1, 0.99))), arm_l=A((-0.42, -0.04, -0.06), pole=PL), leg_r=L((0.16, 0.46, 0)), leg_l=L((-0.18, -0.36, 0))),
    K(22, 'out', root=R(yaw=30, lean=11), torso=S(22, 5, 0), chest=S(32, 4, 4), head=S(-70, -10, 0),
      arm_r=A((0.54, 0.16, 0.10), pole=(0.3, -0.8, -0.5), blade=(0.93, -0.32, 0.12), edge=cw((0.93, -0.32))), arm_l=A((-0.44, -0.18, 0.02))),
    K(26, 'out3', arm_r=A((0.55, 0.04, 0.12), blade=(0.74, -0.65, 0.14), edge=cw((0.74, -0.65)))),
    stance(34),
], windup=3, contact=4, contact_end=23, lock=27)

# Third Form: Scattering Mist Splash. Two turns that open from the knees to over the head.
clip('mist_3', 28, [
    stance(0),
    K(4, 'out', root=R(off=(0, 0, -0.30), yaw=-34, lean=16), torso=S(-22, 10, 0), chest=S(-32, 8, 0), head=S(78, -26, 0),
      arm_r=A((-0.26, 0.20, -0.30), pole=(0.8, 0.4, -0.3), blade=(-0.78, -0.55, -0.28), edge=(-0.5, 0.8, 0)), arm_l=A((-0.36, 0.10, -0.24), pole=PL), leg_r=L((0.18, 0.22, 0)), leg_l=L((-0.20, -0.22, 0))),
    K(8, 'in', root=R(off=(0, 0, -0.27), yaw=150, lean=8), torso=S(14, 6, 0), chest=S(20, 4, 0), head=S(-30, -8, 0),
      arm_r=A((0.52, 0.22, -0.20), pole=(0.4, -0.8, -0.5), blade=(0.92, 0.34, -0.20), edge=cw((0.92, 0.34))), arm_l=A((-0.46, -0.06, -0.04), pole=(-0.4, -0.9, 0)), leg_r=L((0.20, 0.10, 0)), leg_l=L((-0.20, -0.08, 0))),
    K(12, 'lin', root=R(off=(0, 0, -0.17), yaw=350, lean=3), torso=S(16, 0, 0), chest=S(22, -2, 0), head=S(-34, 0, 0),
      arm_r=A((0.55, 0.18, 0.08), blade=(0.95, 0.28, 0.10), edge=cw((0.95, 0.28))), arm_l=A((-0.48, -0.04, 0.10)), leg_r=L((0.18, 0.16, 0)), leg_l=L((-0.18, -0.12, 0))),
    K(16, 'lin', root=R(off=(0, 0, -0.06), yaw=560, lean=-3), torso=S(16, -5, 4), chest=S(20, -8, 6), head=S(-30, 10, 0),
      arm_r=A((0.44, 0.18, 0.38), pole=(0.6, -0.8, -0.2), blade=(0.80, 0.26, 0.54), edge=cw((0.8, 0.26))), arm_l=A((-0.46, 0.0, 0.18)), leg_r=L((0.14, 0.10, 0)), leg_l=L((-0.14, -0.10, 0))),
    K(20, 'out', root=R(off=(0, 0, -0.14), yaw=704, lean=5), torso=S(12, 3, 0), chest=S(18, 3, 0), head=S(-26, -8, 0),
      arm_r=A((0.50, 0.14, 0.14), pole=(0.4, -0.8, -0.5), blade=(0.90, -0.40, 0.16), edge=cw((0.9, -0.4))), arm_l=A((-0.44, -0.10, 0.02)), leg_r=L((0.17, 0.26, 0)), leg_l=L((-0.18, -0.24, 0))),
    stance(28, root=R(off=(0, 0, -0.05), yaw=720, lean=0, side=0)),
], windup=4, contact=6, contact_end=18, lock=20)

# Fourth Form: Shifting Flow Slash. Folded almost to the ground, drawn as he passes, finished behind you.
clip('mist_4', 26, [
    stance(0),
    K(4, 'out', root=R(off=(0, -0.05, -0.38), yaw=-32, lean=30), torso=S(-22, 12, 0), chest=S(-30, 12, -4), head=S(72, -50, 0),
      arm_r=A((-0.24, 0.20, -0.26), pole=(0.8, 0.5, -0.3), blade=(-0.62, -0.76, -0.16), edge=(-0.7, 0.6, 0)), arm_l=A((-0.32, 0.02, -0.26), pole=(-0.8, -0.6, -0.1)),
      leg_r=L((0.18, 0.34, 0)), leg_l=L((-0.20, -0.30, 0))),
    K(5.2, 'in', root=R(off=(0, -0.05, -0.40))),
    K(6.8, 'snap', root=R(off=(0, 0.08, -0.47), yaw=10, lean=40), torso=S(12, 10, 0), chest=S(20, 8, 0), head=S(-26, -56, 0),
      arm_r=A((0.38, 0.44, 0.00), pole=(0.5, -0.6, -0.5), blade=(0.72, 0.69, 0.02), edge=cw((0.72, 0.69))), arm_l=A((-0.44, -0.28, 0.06), pole=(-0.5, -0.8, 0.2)),
      leg_r=L((0.15, 0.66, 0)), leg_l=L((-0.20, -0.62, 0))),
    K(9.5, 'out', root=R(off=(0, 0.08, -0.48), yaw=26, lean=36), torso=S(20, 8, 0), chest=S(32, 4, 4), head=S(-62, -48, 0),
      arm_r=A((0.56, 0.02, 0.10), pole=(0.3, -0.9, -0.3), blade=(0.80, -0.59, 0.12), edge=cw((0.8, -0.59))), leg_r=L((0.15, 0.62, 0)), leg_l=L((-0.20, -0.66, 0))),
    K(14, 'out3', root=R(off=(0, 0.06, -0.40), yaw=30, lean=24), head=S(-66, -30, 0), arm_r=A((0.52, -0.16, 0.14), blade=(0.52, -0.84, 0.16), edge=cw((0.52, -0.84))), leg_r=L((0.15, 0.48, 0)), leg_l=L((-0.20, -0.48, 0))),
    K(18, 'inout', root=R(off=(0, 0.02, -0.24), yaw=18, lean=10), torso=S(8, 4, 0), chest=S(14, 4, 0), head=S(-34, -12, 0), arm_r=A((0.44, 0.10, -0.24), pole=PR, blade=(0.42, 0.56, -0.71), edge=(0.5, -0.5, -0.4)), arm_l=A((-0.38, 0.02, -0.26), pole=PL), leg_r=L((0.15, 0.26, 0)), leg_l=L((-0.17, -0.28, 0))),
    stance(26),
], windup=5, contact=6, contact_end=11, lock=17)

# Fifth Form: Sea of Clouds and Haze. A run that never straightens up, cutting on every step.
def surge(t, s, hand, d, e, ease='inout', **o):
    g = dict(root=R(off=(s * 0.04, 0, -0.24), yaw=s * 18, lean=20, side=s * 5), torso=S(s * 12, 8, 0), chest=S(s * 24, 8, s * 5), head=S(-s * 50, -34, 0),
             arm_r=A(hand, pole=(0.7, -0.3, -0.5), blade=d, edge=e), arm_l=A((-0.42, -0.06 - s * 0.10, -0.04), pole=(-0.6, -0.8, 0)),
             leg_r=L((0.14, 0.44 if s < 0 else -0.36, 0.0 if s < 0 else 0.05)), leg_l=L((-0.14, -0.40 if s < 0 else 0.42, 0.05 if s < 0 else 0.0)))
    g.update(o); return K(t, ease, **g)
clip('mist_5', 44, [
    stance(0),
    surge(3.4, 1, (0.40, 0.00, 0.30), (0.62, -0.55, 0.56), (0.3, 0.8, 0.4), 'out'),
    surge(7, -1, (-0.28, 0.40, -0.18), (-0.80, 0.54, -0.25), ccw((-0.8, 0.54))),
    surge(11, 1, (0.46, 0.30, 0.18), (0.86, 0.40, 0.32), cw((0.86, 0.4))),
    # one turn on the run, the blade trailing a full circle of haze
    K(17, 'inout', root=R(off=(0, 0, -0.26), yaw=364, lean=16), torso=S(16, 8, 0), chest=S(22, 4, 0), head=S(-36, -22, 0),
      arm_r=A((0.54, 0.16, 0.0), pole=(0.4, -0.8, -0.5), blade=(0.96, 0.27, -0.04), edge=cw((0.96, 0.27))), arm_l=A((-0.46, -0.10, 0.06)), leg_r=L((0.16, 0.34, 0)), leg_l=L((-0.17, -0.32, 0))),
    surge(20, -1, (-0.30, 0.36, 0.06), (-0.88, 0.46, 0.08), ccw((-0.88, 0.46)), root=R(off=(-0.04, 0, -0.25), yaw=342, lean=20, side=-5)),
    surge(24, 1, (0.44, 0.32, -0.16), (0.82, 0.50, -0.27), cw((0.82, 0.5)), root=R(off=(0.04, 0, -0.25), yaw=378, lean=20, side=5)),
    K(27.4, 'out', root=R(off=(0, 0, -0.10), yaw=366, lean=0, side=0), torso=S(6, -6, 0), chest=S(10, -10, 0), head=S(-14, 4, 0),
      arm_r=A((0.12, 0.02, 0.56), pole=(1, 0.2, 0), blade=(0.08, -0.76, 0.64), edge=(0, 0.64, 0.76)), arm_l=A('hilt', pole=(-1, 0.2, 0)), leg_r=L((0.15, 0.10, 0.10)), leg_l=L((-0.16, -0.24, 0))),
    K(30.4, 'in3', root=R(off=(0, 0.06, -0.35), yaw=360, lean=26), torso=S(0, 14, 0), chest=S(0, 14, 0), head=S(0, -46, 0),
      arm_r=A((0.03, 0.48, -0.24), pole=PR, blade=(0.0, 0.88, -0.48), edge=(0, -0.48, -0.88)), leg_r=L((0.15, 0.58, 0)), leg_l=L((-0.19, -0.44, 0))),
    K(35, 'out3', root=R(off=(0, 0.06, -0.37)), arm_r=A((0.03, 0.46, -0.28))),
    stance(44, root=R(off=(0, 0, -0.05), yaw=360, lean=0, side=0)),
], windup=3, contact=5, contact_end=31, lock=36)

# Sixth Form: Lunar Dispersing Mist. Over their heads, upside down, scattering cuts like moonlight; then the ground.
def moon(t, yaw, sgn, lean=172):
    return K(t, 'lin', root=R(off=(0, 0, 0.16), yaw=yaw, lean=lean), torso=S(sgn * 18, 8, 0), chest=S(sgn * 26, 8, 0), head=S(-sgn * 20, -22, 0),
             arm_r=A((0.30 if sgn > 0 else -0.16, 0.26, 0.44), pole=(0.8, -0.2, -0.3), blade=((0.72, 0.36, 0.59) if sgn > 0 else (-0.66, 0.46, 0.59)), edge=(cw((0.72, 0.36)) if sgn > 0 else ccw((-0.66, 0.46)))),
             arm_l=A((-0.40, 0.04, 0.16), pole=(-0.8, -0.5, 0)), leg_r=L((0.12, 0.16, 0.30), (0.2, 1, 0), 1), leg_l=L((-0.12, -0.12, 0.16), (-0.2, 1, 0), 1))
clip('mist_6', 36, [
    stance(0),
    K(4, 'out', root=R(off=(0, 0, -0.34), yaw=-14, lean=20), torso=S(-10, 14, 0), chest=S(-14, 12, 0), head=S(24, -40, 0),
      arm_r=A((0.20, 0.10, -0.30), pole=PR, blade=(0.30, -0.70, -0.65), edge=(0.2, 0.7, -0.6)), arm_l=A((-0.36, 0.06, -0.26), pole=PL), leg_r=L((0.17, 0.14, 0)), leg_l=L((-0.17, -0.16, 0))),
    K(6, 'in', root=R(off=(0, 0, 0.06), yaw=10, lean=10), torso=S(6, -10, 0), chest=S(8, -10, 0), head=S(-10, 6, 0),
      arm_r=A((0.26, 0.22, 0.48), pole=(1, -0.2, -0.2), blade=(0.40, 0.25, 0.88), edge=(0, 0.9, -0.3)), leg_r=L((0.13, -0.08, 0.12), (0, 1, 0), 0.7), leg_l=L((-0.13, -0.22, 0.10), (0, 1, 0), 0.7)),
    moon(9, 40, 1, 160), moon(11, 130, -1), moon(13, 220, 1), moon(15, 310, -1), moon(17, 372, 1, 190),
    K(20, 'lin', root=R(off=(0, 0, 0.04), yaw=366, lean=330), torso=S(4, 10, 0), chest=S(6, 10, 0), head=S(-6, -20, 0),
      arm_r=A((0.16, 0.10, 0.54), pole=(1, 0.1, 0), blade=(0.10, -0.60, 0.79), edge=(0, 0.79, 0.6)), leg_r=L((0.15, 0.30, 0.16), (0, 1, 0), 0.6), leg_l=L((-0.15, -0.06, 0.10), (0, 1, 0), 0.6)),
    K(22, 'in', root=R(off=(0, 0.04, -0.40), yaw=360, lean=384), torso=S(0, 16, 0), chest=S(0, 14, 0), head=S(0, -48, 0),
      arm_r=A((0.10, 0.46, -0.30), pole=PR, blade=(0.12, 0.86, -0.50), edge=(0, -0.5, -0.86)), arm_l=A((-0.46, -0.10, 0.04), pole=(-0.6, -0.8, 0.2)), leg_r=L((0.18, 0.46, 0), (0.1, 1, 0), 0), leg_l=L((-0.22, -0.34, 0), (-0.2, 1, 0), 0)),
    K(27, 'out3', root=R(off=(0, 0.04, -0.41))),
    stance(36, root=R(off=(0, 0, -0.05), yaw=360, lean=360, side=0)),
], windup=5, contact=8, contact_end=23, lock=27)

# Seventh Form: Obscuring Clouds. He does not hurry. Each time you find him he is somewhere else.
def drift(t, e='inout', **o):
    g = dict(root=R(off=(0, 0, 0.0), yaw=0, lean=0, side=0), torso=S(0, 0, 0), chest=S(4, 2, 0), head=S(-4, 10, 0),
             arm_r=A((0.37, 0.10, -0.36), pole=PR, blade=(0.24, 0.52, -0.82), edge=(0.3, -0.8, -0.5)), arm_l=A((-0.35, 0.04, -0.36), pole=PL),
             leg_r=L((0.10, 0.04, 0)), leg_l=L((-0.10, -0.06, 0)))
    g.update(o); return K(t, e, **g)
clip('mist_7', 52, [
    stance(0),
    drift(6), drift(10, root=R(off=(0.05, 0, -0.02), side=4), head=S(-8, 12, 6), leg_r=L((0.10, 0.18, 0)), leg_l=L((-0.10, -0.16, 0))),
    K(13, 'out', root=R(off=(0, 0, -0.22), yaw=-30, lean=14), torso=S(-20, 6, 0), chest=S(-32, 4, 0), head=S(70, -18, 0),
      arm_r=A((-0.28, 0.12, 0.02), pole=(0.6, 0.6, -0.4), blade=(-0.66, -0.74, 0.12), edge=(-0.7, 0.7, 0)), arm_l=A((-0.36, 0.08, -0.16), pole=PL), leg_r=L((0.14, 0.30, 0)), leg_l=L((-0.16, -0.30, 0))),
    K(16, 'in', root=R(off=(0, 0.06, -0.26), yaw=24, lean=14), torso=S(18, 6, 0), chest=S(28, 5, 4), head=S(-58, -18, 0),
      arm_r=A((0.52, 0.24, 0.10), pole=(0.3, -0.8, -0.5), blade=(0.96, 0.24, 0.10), edge=cw((0.96, 0.24))), arm_l=A((-0.44, -0.12, 0.0)), leg_r=L((0.16, 0.44, 0)), leg_l=L((-0.17, -0.40, 0))),
    drift(20.5, 'inout', root=R(off=(-0.04, 0, -0.06), yaw=34, lean=2, side=-3), chest=S(16, 0, 0), torso=S(10, 0, 0), head=S(-52, 8, -5), arm_r=A((0.46, 0.02, 0.06), pole=(0.5, -0.8, -0.4), blade=(0.70, -0.70, 0.14), edge=ccw((0.7, -0.7)))),
    K(25, 'in', root=R(off=(0, 0.06, -0.26), yaw=-22, lean=14), torso=S(-16, 6, 0), chest=S(-28, 6, -4), head=S(56, -18, 0),
      arm_r=A((-0.32, 0.36, 0.06), pole=(0.8, 0.2, -0.5), blade=(-0.92, 0.38, 0.06), edge=ccw((-0.92, 0.38))), arm_l=A((-0.40, 0.0, -0.22), pole=PL), leg_r=L((0.16, -0.30, 0)), leg_l=L((-0.14, 0.40, 0))),
    drift(30, 'inout', root=R(off=(0, 0, -0.01), yaw=6, lean=-4), torso=S(4, -5, 0), chest=S(8, -8, 0), head=S(-12, 6, 0), arm_r=A((0.18, 0.02, 0.56), pole=(1, 0.1, 0), blade=(0.24, -0.70, 0.67), edge=(0.2, 0.67, 0.7)), arm_l=A('hilt', pole=(-1, 0.2, 0)),
          leg_r=L((0.12, 0.10, 0)), leg_l=L((-0.12, -0.14, 0))),
    K(33.6, 'lin', root=R(off=(0, 0, 0.0))),
    K(36, 'in3', root=R(off=(0, 0.08, -0.38), yaw=-16, lean=26), torso=S(-12, 14, -4), chest=S(-22, 14, -6), head=S(34, -46, 0),
      arm_r=A((-0.14, 0.46, -0.28), pole=(0.8, 0.1, -0.6), blade=(-0.46, 0.76, -0.46), edge=(-0.55, -0.1, -0.8)), leg_r=L((0.14, 0.60, 0)), leg_l=L((-0.20, -0.46, 0))),
    K(39, 'out', root=R(yaw=-26), arm_r=A((-0.36, 0.22, -0.30), pole=(0.8, 0.5, -0.4), blade=(-0.86, -0.20, -0.46), edge=(-0.3, 0.6, 0.6)), arm_l=A((-0.42, -0.06, -0.10), pole=PL)),
    K(44, 'out3', root=R(off=(0, 0.08, -0.40))),
    stance(52),
], windup=12, contact=13, contact_end=40, lock=43)

# =================================================================== FLAME BREATHING
# Flame does not give ground. Feet wide, hips low, the weight behind every cut; it is wound up in plain sight and then it is already over.
def wide(k=1.0, r=0.0): return dict(leg_r=L((0.20, 0.34 * k + r, 0), (0.25, 1, 0), 0), leg_l=L((-0.21, -0.36 * k + r, 0), (-0.35, 1, 0), 0))

# First Form: Unknowing Fire. Blade hidden behind the right hip, one step nobody can follow, one level cut at the neck.
clip('flame_1', 24, [
    stance(0),
    K(4, 'out', root=R(off=(0, -0.10, -0.30), yaw=34, lean=16), torso=S(20, 8, 4), chest=S(30, 6, 4), head=S(-82, -20, 0),
      arm_r=A((0.40, -0.16, -0.20), pole=(0.9, -0.6, 0.1), blade=(0.52, -0.84, -0.14), edge=ccw((0.52, -0.84))), arm_l=A((0.16, -0.02, -0.22), pole=(-0.4, 0.6, -0.8)),
      leg_r=L((0.20, 0.20, 0), (0.25, 1, 0)), leg_l=L((-0.22, -0.42, 0), (-0.35, 1, 0))),
    K(6, 'in', root=R(off=(0, -0.14, -0.36), yaw=38, lean=22), head=S(-88, -26, 0)),
    K(7.6, 'snap', root=R(off=(0, 0.12, -0.34), yaw=8, lean=26), torso=S(6, 10, 0), chest=S(8, 8, 0), head=S(-20, -34, 0),
      arm_r=A((0.30, 0.50, 0.12), pole=(0.7, -0.4, -0.6), blade=(0.55, 0.83, 0.05), edge=ccw((0.55, 0.83))), arm_l=A('hilt', pole=PL),
      leg_r=L((0.17, 0.66, 0)), leg_l=L((-0.20, -0.58, 0))),
    K(9, 'lin', root=R(off=(0, 0.14, -0.33), yaw=-20, lean=22), torso=S(-16, 8, -3), chest=S(-28, 7, -5), head=S(60, -28, 0),
      arm_r=A((-0.32, 0.40, 0.16), pole=(0.8, 0.2, -0.5), blade=(-0.90, 0.42, 0.10), edge=ccw((-0.90, 0.42))), arm_l=A((-0.44, -0.04, 0.0), pole=(-0.6, -0.8, 0))),
    K(11, 'out', root=R(yaw=-32, lean=17), torso=S(-22, 6, -3), chest=S(-36, 5, -5), head=S(86, -20, 0),
      arm_r=A((-0.44, 0.12, 0.20), pole=(0.8, 0.6, -0.3), blade=(-0.72, -0.67, 0.18), edge=ccw((-0.72, -0.67)))),
    K(15, 'out3', root=R(off=(0, 0.12, -0.35), yaw=-34)),
    stance(24),
], windup=6, contact=7, contact_end=10, lock=14)

# Second Form: Rising Scorching Sun. From the tail guard, almost touching the ground, straight up through everything.
clip('flame_2', 26, [
    stance(0),
    K(5, 'out', root=R(off=(0, -0.04, -0.38), yaw=22, lean=24), torso=S(12, 14, 0), chest=S(20, 14, 0), head=S(-50, -44, 0),
      arm_r=A((0.30, -0.10, -0.36), pole=(0.9, -0.5, 0.0), blade=(0.16, -0.94, -0.30), edge=(0.0, 0.30, -0.95)), arm_l=A('hilt', pole=(-0.4, 0.7, -0.6)), **wide(0.8)),
    K(6.6, 'in', root=R(off=(0, -0.02, -0.41))),
    K(8, 'in', root=R(off=(0, 0.06, -0.28), yaw=6, lean=14), torso=S(4, 6, 0), chest=S(6, 6, 0), head=S(-12, -18, 0),
      arm_r=A((0.10, 0.44, -0.34), pole=(0.8, -0.3, -0.5), blade=(0.05, 0.86, -0.50), edge=(0, 0.50, 0.86)), leg_r=L((0.18, 0.44, 0)), leg_l=L((-0.20, -0.40, 0))),
    K(9.4, 'lin', root=R(off=(0, 0.08, -0.08), yaw=-2, lean=0), torso=S(0, -4, 0), chest=S(-2, -8, 0), head=S(2, 6, 0),
      arm_r=A((0.04, 0.54, 0.22), pole=(0.9, 0, -0.5), blade=(0.0, 0.62, 0.78), edge=(0, -0.78, 0.62))),
    K(11, 'out', root=R(off=(0, 0.06, 0.03), yaw=-6, lean=-9), torso=S(-3, -9, 0), chest=S(-6, -14, 0), head=S(8, 14, 0),
      arm_r=A((0.02, 0.18, 0.64), pole=(1, 0.2, 0), blade=(-0.04, -0.52, 0.85), edge=(0, -0.85, -0.52)), arm_l=A('hilt', pole=(-1, 0.2, 0)), leg_l=L((-0.18, -0.36, 0.05))),
    K(15, 'out3', root=R(off=(0, 0.05, 0.02)), arm_r=A((0.02, 0.10, 0.63), blade=(-0.05, -0.70, 0.71), edge=(0, -0.71, -0.70))),
    stance(26),
], windup=6, contact=7, contact_end=12, lock=16)

# Third Form: Blazing Universe. The blade stands straight up over his head, and the sky comes down with it.
clip('flame_3', 32, [
    stance(0),
    K(6, 'out', root=R(off=(0, -0.05, 0.01), yaw=0, lean=-7), torso=S(0, -7, 0), chest=S(0, -10, 0), head=S(0, 8, 0),
      arm_r=A((0.07, 0.08, 0.62), pole=(1, 0.1, 0.1), blade=(0.0, -0.34, 0.94), edge=(0, 0.94, 0.34)), arm_l=A('hilt', pole=(-1, 0.1, 0.1)), leg_r=L((0.17, 0.20, 0.04)), leg_l=L((-0.18, -0.22, 0))),
    K(9.5, 'in', root=R(off=(0, -0.02, 0.10), lean=-11), arm_r=A((0.07, 0.02, 0.63), blade=(0.0, -0.66, 0.75), edge=(0, 0.75, 0.66)), leg_r=L((0.17, 0.10, 0.26), (0.1, 1, 0.3)), leg_l=L((-0.17, -0.16, 0.08))),
    K(12, 'in3', root=R(off=(0, 0.10, -0.24), lean=18), torso=S(0, 12, 0), chest=S(0, 12, 0), head=S(0, -28, 0),
      arm_r=A((0.04, 0.54, 0.02), pole=PR, blade=(0.0, 0.98, 0.20), edge=(0, 0.20, -0.98)), leg_r=L((0.18, 0.58, 0), (0.2, 1, 0)), leg_l=L((-0.20, -0.44, 0))),
    K(13.2, 'out', root=R(off=(0, 0.12, -0.42), lean=26), torso=S(0, 17, 0), chest=S(0, 16, 0), head=S(0, -48, 0),
      arm_r=A((0.03, 0.46, -0.34), blade=(0.0, 0.80, -0.60), edge=(0, -0.60, -0.80)), leg_l=L((-0.22, -0.48, 0))),
    K(20, 'out3', root=R(off=(0, 0.12, -0.45), lean=27), arm_r=A((0.03, 0.44, -0.37))),
    stance(32),
], windup=8, contact=11, contact_end=15, lock=21)

# Fourth Form: Blooming Flame Undulation. A wheel of fire in front, once round behind, and the wheel again. Nothing gets through it.
clip('flame_4', 40, [
    stance(0),
    K(4, 'out', root=R(off=(0, -0.03, -0.18), yaw=24, lean=4), torso=S(16, 2, 4), chest=S(26, 0, 6), head=S(-60, -4, 0),
      arm_r=A((0.42, 0.04, 0.34), pole=(1, -0.4, -0.1), blade=(0.56, -0.36, 0.75), edge=(0.2, 0.9, 0.3)), arm_l=A((-0.30, 0.22, 0.04), pole=PL), **wide()),
    K(7.5, 'inout', root=R(off=(0, 0.02, -0.26), yaw=-10, lean=10), torso=S(-10, 7, -4), chest=S(-18, 8, -5), head=S(34, -16, 0),
      arm_r=A((-0.20, 0.46, -0.24), pole=(0.8, 0, -0.6), blade=(-0.60, 0.62, -0.50), edge=(-0.62, -0.2, -0.75)), arm_l=A((-0.44, 0.0, 0.02), pole=(-0.6, -0.8, 0))),
    K(10, 'inout', root=R(yaw=-16, lean=4), chest=S(-24, -2, -2), arm_r=A((-0.30, 0.34, 0.28), pole=(0.8, 0.5, -0.2), blade=(-0.60, 0.28, 0.75), edge=(0.1, 0.9, 0.3))),
    K(13, 'inout', root=R(off=(0, 0.02, -0.24), yaw=16, lean=8), torso=S(10, 6, 3), chest=S(18, 6, 5), head=S(-40, -12, 0),
      arm_r=A((0.36, 0.42, -0.18), pole=(0.6, -0.5, -0.6), blade=(0.76, 0.52, -0.40), edge=(0.5, -0.3, -0.8)), arm_l=A((-0.42, 0.06, -0.10), pole=PL)),
    # the whole body goes round once, low, the blade level
    K(16, 'inout', root=R(off=(0, 0, -0.30), yaw=92, lean=8), torso=S(14, 6, 0), chest=S(22, 4, 0), head=S(-34, -10, 0),
      arm_r=A((0.52, 0.20, -0.04), pole=(0.4, -0.8, -0.5), blade=(0.95, 0.30, -0.06), edge=cw((0.95, 0.3))), arm_l=A((-0.46, -0.06, 0.06), pole=(-0.4, -0.9, 0)), leg_r=L((0.20, 0.12, 0)), leg_l=L((-0.20, -0.12, 0))),
    K(21, 'lin', root=R(off=(0, 0, -0.26), yaw=318, lean=6), torso=S(14, 4, 0), chest=S(22, 2, 0), arm_r=A((0.52, 0.18, 0.10), blade=(0.95, 0.28, 0.12), edge=cw((0.95, 0.28)))),
    # and the last petal opens upward
    K(24, 'inout', root=R(off=(0, 0.03, -0.26), yaw=350, lean=12), torso=S(-6, 8, 0), chest=S(-12, 10, 0), head=S(20, -18, 0),
      arm_r=A((-0.16, 0.42, -0.30), pole=(0.8, 0.1, -0.5), blade=(-0.50, 0.60, -0.62), edge=(-0.4, -0.7, -0.5)), arm_l=A('hilt', pole=PL), leg_r=L((0.19, 0.40, 0)), leg_l=L((-0.20, -0.36, 0))),
    K(27.5, 'out', root=R(off=(0, 0.04, -0.10), yaw=374, lean=-3), torso=S(12, -4, 4), chest=S(22, -8, 6), head=S(-40, 6, 0),
      arm_r=A((0.44, 0.26, 0.42), pole=(0.8, -0.6, -0.3), blade=(0.62, 0.30, 0.73), edge=(0.55, 0.3, 0.4)), arm_l=A((-0.42, -0.02, 0.06), pole=(-0.6, -0.8, 0))),
    K(31, 'out3', root=R(yaw=378)),
    stance(40, root=R(off=(0, 0, -0.05), yaw=360, lean=0, side=0)),
], windup=4, contact=6, contact_end=29, lock=32)

# Fifth Form: Flame Tiger. He sinks like an animal about to spring; what springs is not him alone.
def claw(t, s, hand, d, e, ease='inout', **o):
    g = dict(root=R(off=(s * 0.05, 0.04, -0.30), yaw=s * 20, lean=24, side=s * 6), torso=S(s * 13, 9, 0), chest=S(s * 26, 9, s * 6), head=S(-s * 56, -40, 0),
             arm_r=A(hand, pole=(0.7, -0.3, -0.5), blade=d, edge=e), arm_l=A((-0.44, -0.04 - s * 0.10, -0.02), pole=(-0.6, -0.8, 0)),
             leg_r=L((0.18, 0.50 if s < 0 else -0.34, 0.0 if s < 0 else 0.05)), leg_l=L((-0.18, -0.42 if s < 0 else 0.46, 0.05 if s < 0 else 0.0)))
    g.update(o); return K(t, ease, **g)
clip('flame_5', 46, [
    stance(0),
    K(6, 'out', root=R(off=(0, -0.12, -0.40), yaw=30, lean=22), torso=S(18, 10, 4), chest=S(28, 8, 6), head=S(-76, -34, 0),
      arm_r=A((0.38, -0.14, 0.22), pole=(1, -0.4, 0.2), blade=(0.22, -0.90, 0.36), edge=(0.6, 0.4, 0.6)), arm_l=A((-0.10, 0.44, -0.18), pole=(-0.9, 0, -0.4)), leg_r=L((0.21, 0.26, 0), (0.4, 1, 0)), leg_l=L((-0.23, -0.44, 0), (-0.5, 1, 0))),
    K(9, 'in', root=R(off=(0, -0.15, -0.44), lean=26), head=S(-80, -40, 0)),
    claw(11.2, -1, (-0.26, 0.42, -0.22), (-0.76, 0.54, -0.36), (-0.45, -0.1, -0.85), 'snap'),
    claw(13.6, 1, (0.42, 0.34, 0.26), (0.74, 0.40, 0.54), (0.5, 0.2, 0.7)),
    claw(16, -1, (-0.32, 0.36, 0.06), (-0.88, 0.46, 0.08), ccw((-0.88, 0.46))),
    claw(18.4, 1, (0.46, 0.32, -0.14), (0.82, 0.52, -0.24), cw((0.82, 0.52))),
    claw(20.8, -1, (-0.24, 0.40, 0.30), (-0.60, 0.44, 0.66), (-0.4, 0.4, 0.8)),
    # gathered in the air, both hands
    K(24.4, 'inout', root=R(off=(0, 0.02, 0.12), yaw=4, lean=-6, side=0), torso=S(2, -8, 0), chest=S(4, -12, 0), head=S(-6, 6, 0),
      arm_r=A((0.10, 0.0, 0.62), pole=(1, 0.2, 0), blade=(0.06, -0.80, 0.60), edge=(0, 0.60, 0.80)), arm_l=A('hilt', pole=(-1, 0.2, 0)), leg_r=L((0.18, 0.20, 0.34), (0.2, 1, 0.4)), leg_l=L((-0.18, -0.30, 0.18), (-0.2, 1, 0))),
    K(27.6, 'in3', root=R(off=(0, 0.12, -0.42), yaw=0, lean=30), torso=S(0, 16, 0), chest=S(0, 15, 0), head=S(0, -50, 0),
      arm_r=A((0.03, 0.48, -0.30), pole=PR, blade=(0.0, 0.84, -0.54), edge=(0, -0.54, -0.84)), leg_r=L((0.19, 0.64, 0), (0.2, 1, 0)), leg_l=L((-0.22, -0.50, 0))),
    K(34, 'out3', root=R(off=(0, 0.12, -0.45)), arm_r=A((0.03, 0.46, -0.34))),
    stance(46),
], windup=9, contact=10, contact_end=29, lock=36)

# Ninth Form: Rengoku. The stance alone takes longer than most fights. Then there is a burning line where he used to be, and he is at the end of it.
clip('flame_6', 64, [
    stance(0),
    K(7, 'inout', root=R(off=(0, -0.05, -0.12), yaw=30, lean=0), torso=S(18, -2, 0), chest=S(30, -4, 0), head=S(-76, 0, 0),
      arm_r=A((0.34, 0.02, 0.42), pole=(1, -0.3, 0.1), blade=(0.10, -0.14, 0.98), edge=(0, 0.98, 0.14)), arm_l=A((0.18, 0.14, 0.26), pole=(-0.8, 0.5, -0.4)), **wide(0.9)),
    K(13, 'inout', root=R(off=(0, -0.10, -0.30), yaw=38, lean=8), torso=S(22, 4, 2), chest=S(34, 2, 3), head=S(-92, -10, 0),
      arm_r=A((0.38, -0.12, 0.40), pole=(1, -0.4, 0.2), blade=(0.18, -0.52, 0.84), edge=(0.2, 0.84, 0.5)), arm_l=A((0.14, 0.10, 0.24)), **wide(1.15)),
    K(18, 'in', root=R(off=(0, -0.14, -0.36), yaw=42, lean=12), arm_r=A((0.38, -0.18, 0.36), blade=(0.24, -0.72, 0.65), edge=(0.2, 0.65, 0.72))),
    K(20.4, 'snap', root=R(off=(0, 0.14, -0.36), yaw=20, lean=34), torso=S(12, 10, 0), chest=S(16, 10, 0), head=S(-44, -44, 0),
      arm_r=A((0.40, 0.10, 0.34), pole=(1, -0.3, -0.1), blade=(0.40, -0.52, 0.76), edge=(0.3, 0.8, 0.4)), leg_r=L((0.18, 0.70, 0)), leg_l=L((-0.20, -0.64, 0.02))),
    K(25, 'lin', root=R(off=(0, 0.14, -0.38), lean=36), leg_r=L((0.18, -0.46, 0.06)), leg_l=L((-0.18, 0.62, 0))),
    K(28, 'in', root=R(off=(0, 0.14, -0.36), yaw=2, lean=26), torso=S(0, 12, 0), chest=S(0, 12, 0), head=S(0, -36, 0),
      arm_r=A((0.12, 0.52, 0.16), pole=(0.8, -0.2, -0.6), blade=(0.22, 0.90, 0.37), edge=(-0.3, 0.3, -0.9)), arm_l=A('hilt', pole=PL), leg_r=L((0.18, 0.64, 0), (0.2, 1, 0)), leg_l=L((-0.21, -0.48, 0))),
    K(29.6, 'lin', root=R(off=(0, 0.16, -0.44), yaw=-26, lean=24), torso=S(-20, 14, -5), chest=S(-32, 12, -8), head=S(74, -40, 0),
      arm_r=A((-0.32, 0.34, -0.26), pole=(0.8, 0.3, -0.5), blade=(-0.84, 0.30, -0.45), edge=(-0.4, -0.5, -0.75)), arm_l=A((-0.44, -0.06, 0.02), pole=(-0.6, -0.8, 0))),
    K(33, 'out3', root=R(off=(0, 0.16, -0.46), yaw=-36), arm_r=A((-0.46, 0.04, -0.20), pole=(0.8, 0.7, -0.2), blade=(-0.72, -0.62, -0.30), edge=(-0.5, 0.7, -0.4))),
    K(46, 'lin', root=R(off=(0, 0.14, -0.43), yaw=-34)),
    stance(64),
], windup=18, contact=19, contact_end=32, lock=50)

# =================================================================== SWORDSMAN EXTRAS
# blades meet and throw both fighters apart
clip('clash', 12, [
    stance(0),
    K(1.5, 'snap', root=R(off=(0, 0.02, -0.14), lean=10), chest=S(-14, 12, 0), arm_r=A((-0.02, 0.42, 0.10), blade=(-0.45, 0.42, 0.79), edge=(0.2, 0.9, -0.35)),
      leg_r=L((0.15, 0.30, 0)), leg_l=L((-0.17, -0.30, 0))),
    K(4, 'out', root=R(off=(0, -0.02, -0.18), lean=-8), torso=S(8, -8, 0), chest=S(16, -10, 0), head=S(-20, 8, 0),
      arm_r=A((0.26, 0.24, 0.30), blade=(0.35, 0.10, 0.93), edge=(0.2, 0.95, -0.1)), leg_r=L((0.14, 0.10, 0.03)), leg_l=L((-0.18, -0.36, 0))),
    K(7, 'inout', root=R(off=(0, 0, -0.16), lean=2)),
    stance(12),
], contact=1, lock=5)

# katana drawn over the right shoulder (back carry)
clip('draw_back', 12, [
    K(0, arm_r=A((0.38, 0.0, -0.28), pole=PR, blade=(0.2, 0.7, -0.7), edge=(0.2, -0.7, -0.7)), arm_l=A((-0.38, 0.0, -0.28), pole=PL)),
    K(4, 'inout', chest=S(10, -2, 6), head=S(-6, 0, 0), arm_r=A((0.24, -0.10, 0.50), pole=(0.9, 0.4, 0.3), blade=(-0.45, -0.35, -0.82), edge=(0.1, -0.9, 0.3))),
    K(7, 'in', chest=S(4, -4, 0), arm_r=A((0.34, 0.10, 0.62), pole=(1, 0, 0), blade=(0.15, -0.55, 0.82), edge=(0.1, 0.8, 0.5))),
    K(9.5, 'out', chest=S(-6, 5, 0), arm_r=A((0.08, 0.38, 0.0), pole=PR, blade=(-0.08, 0.85, 0.52), edge=(0, 0.5, -0.85)), arm_l=A('hilt', pole=PL)),
    K(12, 'inout', arm_r=A((0.07, 0.36, -0.10), blade=(-0.10, 0.88, 0.46), edge=(0, 0.45, -0.9))),
], layer='upper')

# =================================================================== WATER TEACHER
SLEEVES = dict(arm_r=A((-0.10, 0.27, -0.06), pole=(0.9, -0.3, -0.5)), arm_l=A((0.10, 0.25, -0.03), pole=(-0.9, -0.3, -0.5)))
clip('teacher_idle', 80, [
    K(0, torso=S(0, 1, 0), chest=S(0, 2, 0), head=S(0, 4, 0), **SLEEVES),
    K(40, 'inout', torso=S(0, 0, 0), chest=S(0, -1, 0), head=S(0, 1, 0), arm_r=A((-0.10, 0.27, -0.045)), arm_l=A((0.10, 0.25, -0.015))),
    K(80, 'inout', torso=S(0, 1, 0), chest=S(0, 2, 0), head=S(0, 4, 0), **SLEEVES),
], loop=True)
clip('teacher_bow', 36, [
    K(0, **SLEEVES),
    K(12, 'inout', torso=S(0, 22, 0), chest=S(0, 20, 0), head=S(0, 16, 0), arm_r=A((0.22, 0.10, -0.38), pole=PR), arm_l=A((-0.22, 0.10, -0.38), pole=PL)),
    K(22, 'lin'),
    K(36, 'inout', torso=Z0, chest=Z0, head=Z0, **SLEEVES),
])

# =================================================================== THE DEMON (Shambler): low, forward, all claws
CL, CR = (-0.9, -0.5, 0.2), (0.9, -0.5, 0.2)
def prowl(t, e='inout', **o):
    g = dict(root=R(off=(0, 0, -0.16), yaw=0, lean=16, side=0), torso=S(0, 14, 0), chest=S(0, 12, 0), head=S(0, -34, 0),
             arm_r=A((0.34, 0.26, -0.30), pole=CR), arm_l=A((-0.34, 0.22, -0.34), pole=CL),
             leg_r=L((0.23, 0.12, 0), (0.45, 1, 0)), leg_l=L((-0.23, -0.14, 0), (-0.45, 1, 0)))
    g.update(o); return K(t, e, **g)
clip('demon_idle', 48, [
    prowl(0),
    prowl(12, chest=S(4, 15, 3), head=S(-8, -36, 10), arm_r=A((0.36, 0.28, -0.26)), arm_l=A((-0.35, 0.20, -0.30))),
    prowl(24, root=R(off=(0.02, 0, -0.18), lean=17), chest=S(0, 11, 0), head=S(6, -32, -4)),
    prowl(27, 'snap', head=S(16, -30, -22), arm_l=A((-0.33, 0.26, -0.26))),
    prowl(34, head=S(10, -32, -14)),
    prowl(48),
], loop=True)
def step(t, fr, fl, zr, zl, sway, arm, bob):
    return prowl(t, 'inout' if t else 'inout', root=R(off=(sway * 0.03, 0, -0.17 + bob), lean=18, yaw=sway * 7, side=sway * 3), chest=S(-sway * 12, 13, 0), head=S(sway * 6, -36, 0),
                 leg_r=L((0.20, fr, zr), (0.4, 1, 0)), leg_l=L((-0.20, fl, zl), (-0.4, 1, 0)),
                 arm_r=A((0.34, 0.20 + arm * 0.16, -0.28)), arm_l=A((-0.34, 0.20 - arm * 0.16, -0.28)))
clip('demon_walk', 24, [step(0, .30, -.30, 0, 0, 1, -1, 0), step(6, .02, -.06, 0, .14, 0, 0, .03), step(12, -.30, .30, 0, 0, -1, 1, 0),
                        step(18, -.06, .02, .14, 0, 0, 0, .03), step(24, .30, -.30, 0, 0, 1, -1, 0)], loop=True)
def dash(t, fr, fl, zr, zl, s, bob):
    return prowl(t, 'inout', root=R(off=(0, 0, -0.16 + bob), lean=34, yaw=s * 8), torso=S(0, 16, 0), chest=S(-s * 14, 10, 0), head=S(s * 5, -56, 0),
                 leg_r=L((0.14, fr, zr), (0.2, 1, 0)), leg_l=L((-0.14, fl, zl), (-0.2, 1, 0)),
                 arm_r=A((0.44, -0.24 - s * 0.10, -0.06), pole=(0.7, 0.2, 0.7)), arm_l=A((-0.44, -0.24 + s * 0.10, -0.06), pole=(-0.7, 0.2, 0.7)))
clip('demon_run', 12, [dash(0, .40, -.46, 0, .10, 1, 0), dash(3, -.02, -.10, 0, .30, 0, .05), dash(6, -.46, .40, .10, 0, -1, 0),
                       dash(9, -.10, -.02, .30, 0, 0, .05), dash(12, .40, -.46, 0, .10, 1, 0)], loop=True)
# rake: right claw, high to low across the body
clip('demon_rake', 24, [
    prowl(0),
    prowl(8, 'out', root=R(off=(0, -0.05, -0.18), yaw=26, lean=4), torso=S(16, 2, 4), chest=S(30, -4, 8), head=S(-58, -10, 0), arm_r=A((0.44, -0.16, 0.42), pole=(1, -0.2, 0.3)), arm_l=A((-0.26, 0.36, -0.06))),
    prowl(9.5, 'in', root=R(off=(0, -0.05, -0.19), yaw=28, lean=4)),
    prowl(12, 'in', root=R(off=(0, 0.06, -0.26), yaw=-18, lean=24), torso=S(-14, 14, -4), chest=S(-30, 14, -8), head=S(44, -40, 0), arm_r=A((-0.24, 0.46, -0.22), pole=(1, 0.2, 0.2), stretch=1.18), arm_l=A((-0.44, -0.10, -0.10)),
          leg_r=L((0.15, 0.46, 0)), leg_l=L((-0.20, -0.32, 0))),
    prowl(14, 'out', root=R(off=(0, 0.06, -0.27), yaw=-26, lean=24), arm_r=A((-0.36, 0.22, -0.34), stretch=1.0), torso=S(-16, 14, 0), chest=S(-34, 14, -6), head=S(56, -42, 0), leg_r=L((0.15, 0.46, 0)), leg_l=L((-0.20, -0.32, 0))),
    prowl(24),
], windup=9, contact=11, contact_end=13)
# frenzy: left, right, then both claws closing together
clip('demon_frenzy', 40, [
    prowl(0),
    prowl(7, 'out', root=R(yaw=-24, lean=6, off=(0, 0, -0.18)), chest=S(-28, -2, -6), head=S(48, -14, 0), arm_l=A((-0.44, -0.12, 0.36), pole=(-1, -0.2, 0.3)), arm_r=A((0.28, 0.34, -0.10))),
    prowl(10.5, 'in', root=R(yaw=16, lean=22, off=(0, 0.04, -0.24)), chest=S(28, 14, 6), head=S(-40, -38, 0), arm_l=A((0.22, 0.46, -0.20), pole=(-1, 0.2, 0.2), stretch=1.15), arm_r=A((0.46, -0.08, 0.20)), leg_l=L((-0.14, 0.40, 0)), leg_r=L((0.2, -0.28, 0))),
    prowl(13, 'inout', root=R(yaw=26, lean=10, off=(0, 0, -0.2)), chest=S(32, 2, 6), head=S(-54, -20, 0), arm_l=A((0.10, 0.30, -0.30), stretch=1.0), arm_r=A((0.46, -0.16, 0.38), pole=(1, -0.2, 0.3)), leg_l=L((-0.14, 0.30, 0)), leg_r=L((0.2, -0.2, 0))),
    prowl(16.5, 'in', root=R(yaw=-16, lean=24, off=(0, 0.04, -0.25)), chest=S(-28, 14, -6), head=S(40, -40, 0), arm_r=A((-0.24, 0.46, -0.20), pole=(1, 0.2, 0.2), stretch=1.15), arm_l=A((-0.44, -0.06, 0.1)), leg_r=L((0.14, 0.44, 0)), leg_l=L((-0.2, -0.28, 0))),
    prowl(24, 'inout', root=R(yaw=0, lean=-8, off=(0, -0.04, -0.10)), torso=S(0, -8, 0), chest=S(0, -12, 0), head=S(0, 2, 0), arm_r=A((0.54, 0.02, 0.34), pole=(0.6, -0.9, 0), stretch=1.0), arm_l=A((-0.54, 0.02, 0.34), pole=(-0.6, -0.9, 0))),
    prowl(26, 'in'), 
    prowl(26.01, 'lin', root=R(yaw=0, lean=-8, off=(0, -0.04, -0.10)), torso=S(0, -8, 0), chest=S(0, -12, 0), head=S(0, 2, 0), arm_r=A((0.54, 0.02, 0.34), pole=(0.6, -0.9, 0)), arm_l=A((-0.54, 0.02, 0.34), pole=(-0.6, -0.9, 0))),
    prowl(29, 'in', root=R(yaw=0, lean=28, off=(0, 0.08, -0.26)), torso=S(0, 16, 0), chest=S(0, 16, 0), head=S(0, -48, 0), arm_r=A((-0.06, 0.52, -0.06), pole=(1, 0, 0.2), stretch=1.2), arm_l=A((0.06, 0.52, -0.12), pole=(-1, 0, 0.2), stretch=1.2), leg_r=L((0.16, 0.48, 0)), leg_l=L((-0.2, -0.32, 0))),
    prowl(32, 'out', root=R(lean=28, off=(0, 0.08, -0.28)), arm_r=A((0.02, 0.44, -0.22), stretch=1.0), arm_l=A((-0.02, 0.44, -0.28), stretch=1.0), leg_r=L((0.16, 0.48, 0)), leg_l=L((-0.2, -0.32, 0))),
    prowl(40),
], windup=8, contact=9, contact_end=30)
del CLIPS['demon_frenzy']['keys'][7]          # (kept simple: one held antic key, not two)
# pounce: on all fours, then through the air
clip('demon_pounce', 34, [
    prowl(0),
    prowl(9, 'out', root=R(off=(0, -0.10, -0.40), lean=46), torso=S(0, 16, 0), chest=S(0, 10, 0), head=S(0, -66, 0), arm_r=A((0.30, 0.42, -0.30), pole=(1, -0.3, 0.6)), arm_l=A((-0.30, 0.42, -0.30), pole=(-1, -0.3, 0.6)), leg_r=L((0.24, -0.16, 0), (0.7, 1, 0)), leg_l=L((-0.24, -0.20, 0), (-0.7, 1, 0))),
    prowl(12, 'in', root=R(off=(0, -0.12, -0.42), lean=48), torso=S(0, 16, 0), chest=S(0, 10, 0), head=S(0, -66, 0), arm_r=A((0.30, 0.42, -0.28), pole=(1, -0.3, 0.6)), arm_l=A((-0.30, 0.42, -0.28), pole=(-1, -0.3, 0.6)), leg_r=L((0.24, -0.16, 0), (0.7, 1, 0)), leg_l=L((-0.24, -0.20, 0), (-0.7, 1, 0))),
    prowl(15, 'snap', root=R(off=(0, 0, 0.02), lean=58), torso=S(0, -6, 0), chest=S(0, -10, 0), head=S(0, -40, 0), arm_r=A((0.30, 0.30, 0.52), pole=(1, -0.4, 0)), arm_l=A((-0.30, 0.30, 0.52), pole=(-1, -0.4, 0)), leg_r=L((0.14, -0.10, 0.0), (0.2, 1, 0), 1), leg_l=L((-0.14, -0.22, 0.06), (-0.2, 1, 0), 1)),
    prowl(20, 'in', root=R(off=(0, 0.04, -0.22), lean=34), torso=S(0, 18, 0), chest=S(0, 18, 0), head=S(0, -52, 0), arm_r=A((0.12, 0.50, -0.24), pole=(1, 0, 0.2), stretch=1.18), arm_l=A((-0.12, 0.50, -0.24), pole=(-1, 0, 0.2), stretch=1.18), leg_r=L((0.18, 0.20, 0), (0.3, 1, 0), 0), leg_l=L((-0.18, -0.24, 0), (-0.3, 1, 0), 0)),
    prowl(24, 'out', root=R(off=(0, 0.02, -0.34), lean=36), arm_r=A((0.24, 0.40, -0.36), stretch=1.0), arm_l=A((-0.24, 0.40, -0.36), stretch=1.0), leg_r=L((0.2, 0.2, 0), (0.5, 1, 0), 0), leg_l=L((-0.2, -0.24, 0), (-0.5, 1, 0), 0)),
    prowl(34),
], windup=12, contact=14, contact_end=21)
# thrown off by a clash or parry
clip('demon_recoil', 16, [
    prowl(0),
    prowl(2, 'snap', root=R(off=(0, -0.04, -0.12), lean=-16, yaw=14), torso=S(6, -12, 0), chest=S(14, -16, 0), head=S(-10, 10, 8), arm_r=A((0.48, -0.10, 0.42), pole=(0.6, -0.9, 0)), arm_l=A((-0.46, 0.10, 0.10), pole=(-0.6, -0.9, 0)), leg_r=L((0.16, 0.02, 0)), leg_l=L((-0.2, -0.40, 0))),
    prowl(7, 'out', root=R(off=(0, -0.04, -0.20), lean=-8, yaw=10), torso=S(4, -6, 0), chest=S(8, -8, 0), head=S(-8, -4, 4), arm_r=A((0.46, 0.0, 0.10)), leg_l=L((-0.2, -0.40, 0))),
    prowl(16),
], lock=12)
# stance broken: down on one knee, throat open
KNEE = dict(root=R(off=(0, -0.02, -0.40), lean=18, yaw=0), torso=S(0, 14, 0), chest=S(0, 14, 0), head=S(0, -8, 12),
            arm_r=A((0.30, 0.34, -0.52), pole=(0.9, -0.4, 0.4)), arm_l=A((-0.42, 0.02, -0.44), pole=(-0.8, -0.5, 0.2)),
            leg_r=L((0.18, 0.26, 0), (0.3, 1, 0)), leg_l=L((-0.17, -0.44, 0.04), (-0.1, 1, -0.6)))
clip('demon_broken', 64, [
    prowl(0),
    prowl(4, 'snap', root=R(off=(0, -0.06, -0.12), lean=-20), torso=S(0, -14, 0), chest=S(0, -16, 0), head=S(0, 24, 0), arm_r=A((0.52, -0.08, 0.10)), arm_l=A((-0.52, -0.08, 0.04)), leg_l=L((-0.2, -0.36, 0))),
    K(13, 'in', **KNEE),
    K(24, 'inout', root=R(off=(0, -0.02, -0.42)), chest=S(0, 18, 0), head=S(0, 0, 14)),
    K(36, 'inout', root=R(off=(0, -0.02, -0.40)), chest=S(0, 13, 0), head=S(0, -10, 8)),
    K(48, 'inout', root=R(off=(0, -0.02, -0.42)), chest=S(0, 18, 0), head=S(0, 0, 14)),
    prowl(58), prowl(64),
], down=13, up=50)
# neck cut: stands a moment too long, then folds
clip('demon_death', 40, [
    K(0, 'lin', **KNEE),
    K(3, 'snap', root=R(off=(0, -0.02, -0.38), lean=4), torso=S(0, 0, 0), chest=S(10, -6, 0)),
    K(14, 'inout', arm_r=A((0.36, 0.10, -0.40)), arm_l=A((-0.36, 0.10, -0.40))),
    K(24, 'in', root=R(off=(0, 0.10, -0.52), lean=62), torso=S(0, 16, 0), chest=S(0, 14, 0), arm_r=A((0.34, 0.44, -0.10)), arm_l=A((-0.34, 0.40, -0.12)), leg_r=L((0.18, -0.10, 0.02), (0.2, 1, -0.6))),
    K(28, 'back', root=R(off=(0, 0.12, -0.60), lean=76)),
    K(40, 'lin'),
])

# slam (Brute): both fists behind the head, a held breath, then the ground
clip('demon_slam', 40, [
    prowl(0),
    prowl(9, 'out', root=R(off=(0, -0.05, -0.05), lean=-12), torso=S(0, -10, 0), chest=S(0, -16, 0), head=S(0, 14, 0), arm_r=A((0.24, -0.06, 0.60), pole=(1, 0.2, 0.1)), arm_l=A((-0.24, -0.06, 0.60), pole=(-1, 0.2, 0.1)), leg_r=L((0.24, 0.10, 0)), leg_l=L((-0.24, -0.16, 0))),
    prowl(16, 'lin', root=R(off=(0, -0.07, -0.03), lean=-15), torso=S(0, -11, 0), chest=S(0, -18, 0), head=S(0, 18, 0), arm_r=A((0.22, -0.10, 0.60), pole=(1, 0.2, 0.1)), arm_l=A((-0.22, -0.10, 0.60), pole=(-1, 0.2, 0.1)), leg_r=L((0.24, 0.10, 0)), leg_l=L((-0.24, -0.16, 0))),
    prowl(19, 'in3', root=R(off=(0, 0.08, -0.38), lean=40), torso=S(0, 20, 0), chest=S(0, 20, 0), head=S(0, -58, 0), arm_r=A((0.12, 0.48, -0.34), pole=(1, 0, 0.3), stretch=1.15), arm_l=A((-0.12, 0.48, -0.34), pole=(-1, 0, 0.3), stretch=1.15), leg_r=L((0.22, 0.42, 0)), leg_l=L((-0.24, -0.30, 0))),
    prowl(27, 'out', root=R(off=(0, 0.08, -0.40), lean=41), torso=S(0, 20, 0), chest=S(0, 20, 0), head=S(0, -52, 0), arm_r=A((0.13, 0.46, -0.37), stretch=1.0), arm_l=A((-0.13, 0.46, -0.37), stretch=1.0), leg_r=L((0.22, 0.42, 0)), leg_l=L((-0.24, -0.30, 0))),
    prowl(40),
], windup=16, contact=19, contact_end=20)
# leap back: off both hands, out of reach, already coiled
clip('demon_leapback', 16, [
    prowl(0),
    prowl(3, 'out', root=R(off=(0, 0.02, -0.34), lean=34), head=S(0, -52, 0), arm_r=A((0.30, 0.40, -0.36)), arm_l=A((-0.30, 0.40, -0.36))),
    prowl(7, 'snap', root=R(off=(0, -0.04, 0.02), lean=-14), torso=S(0, -8, 0), chest=S(0, -6, 0), head=S(0, 4, 0), arm_r=A((0.50, 0.22, 0.22)), arm_l=A((-0.50, 0.22, 0.22)), leg_r=L((0.18, 0.26, 0.10), (0.2, 1, 0), 1), leg_l=L((-0.18, 0.12, 0.04), (-0.2, 1, 0), 1)),
    prowl(12, 'in', root=R(off=(0, -0.04, -0.36), lean=38), head=S(0, -58, 0), arm_r=A((0.30, 0.40, -0.34)), arm_l=A((-0.32, 0.36, -0.34)), leg_r=L((0.24, 0.06, 0), (0.5, 1, 0), 0), leg_l=L((-0.24, -0.26, 0), (-0.5, 1, 0), 0)),
    prowl(16),
])
# rage: folds in, then opens to the sky
clip('demon_rage', 28, [
    prowl(0),
    prowl(7, 'out', root=R(off=(0, 0, -0.34), lean=40), torso=S(0, 20, 0), chest=S(0, 20, 0), head=S(0, -4, 0), arm_r=A((0.10, 0.30, -0.10), pole=(1, 0, 0)), arm_l=A((-0.10, 0.30, -0.14), pole=(-1, 0, 0))),
    prowl(11, 'snap', root=R(off=(0, -0.04, -0.08), lean=-16), torso=S(0, -14, 0), chest=S(0, -20, 0), head=S(0, -12, 0), arm_r=A((0.52, -0.10, 0.06), pole=(0.4, -1, 0)), arm_l=A((-0.52, -0.10, 0.06), pole=(-0.4, -1, 0))),
    prowl(22, 'lin', root=R(off=(0, -0.05, -0.10), lean=-18), torso=S(0, -15, 0), chest=S(0, -22, 0), head=S(0, -14, 0), arm_r=A((0.53, -0.13, 0.10), pole=(0.4, -1, 0)), arm_l=A((-0.53, -0.13, 0.10), pole=(-0.4, -1, 0)), shake=dict(amp=2.2)),
    prowl(28, shake=dict(amp=0.0)),
])
# the Brute stands up straight and takes its time
def loom(t, e='inout', **o):
    g = dict(root=R(off=(0, 0, -0.06), yaw=0, lean=6, side=0), torso=S(0, 8, 0), chest=S(0, 8, 0), head=S(0, -16, 0),
             arm_r=A((0.46, 0.08, -0.26), pole=(0.9, -0.7, 0.1)), arm_l=A((-0.46, 0.08, -0.26), pole=(-0.9, -0.7, 0.1)),
             leg_r=L((0.22, 0.08, 0), (0.3, 1, 0)), leg_l=L((-0.22, -0.08, 0), (-0.3, 1, 0)))
    g.update(o); return K(t, e, **g)
clip('brute_idle', 60, [loom(0), loom(24, chest=S(3, 3, 0), torso=S(0, 5, 0), head=S(-4, -8, 3), arm_r=A((0.49, 0.06, -0.22)), arm_l=A((-0.49, 0.06, -0.22))), loom(42, head=S(8, -14, -5)), loom(60)], loop=True)
def tramp(t, fr, fl, zr, zl, s, bob):
    return loom(t, 'inout', root=R(off=(s * .05, 0, -0.08 + bob), lean=9, yaw=s * 9, side=s * 5), chest=S(-s * 15, 9, -s * 3), head=S(s * 6, -20, 0), leg_r=L((0.20, fr, zr)), leg_l=L((-0.20, fl, zl)),
                arm_r=A((0.46, 0.08 - s * 0.20, -0.24)), arm_l=A((-0.46, 0.08 + s * 0.20, -0.24)))
clip('brute_walk', 28, [tramp(0, .28, -.28, 0, 0, 1, -.03), tramp(7, .02, -.06, 0, .13, 0, .02), tramp(14, -.28, .28, 0, 0, -1, -.03), tramp(21, -.06, .02, .13, 0, 0, .02), tramp(28, .28, -.28, 0, 0, 1, -.03)], loop=True)
# the Stalker stands bent at the neck, arms hanging past its knees, and never quite holds still
def lurk(t, e='inout', **o):
    g = dict(root=R(off=(0, 0, -0.07), yaw=0, lean=12, side=0), torso=S(0, 14, 0), chest=S(0, 17, 0), head=S(0, -36, 0),
             arm_r=A((0.27, 0.13, -0.52), pole=(0.7, -1, 0)), arm_l=A((-0.27, 0.11, -0.52), pole=(-0.7, -1, 0)),
             leg_r=L((0.13, 0.10, 0), (0.2, 1, 0)), leg_l=L((-0.13, -0.12, 0), (-0.2, 1, 0)))
    g.update(o); return K(t, e, **g)
clip('stalker_idle', 72, [lurk(0), lurk(20, chest=S(3, 19, 2), arm_r=A((0.28, 0.15, -0.51))), lurk(34, root=R(off=(0.02, 0, -0.08), side=2), head=S(2, -34, 4)), lurk(37, 'snap', head=S(6, -32, 26)), lurk(52, head=S(8, -32, 24), arm_l=A((-0.28, 0.14, -0.50))), lurk(55, 'snap', head=S(0, -36, -3)), lurk(72)], loop=True)
def glide(t, fr, fl, zr, zl, s, bob):
    return lurk(t, 'inout', root=R(off=(s * .03, 0, -0.09 + bob), lean=15, yaw=s * 6, side=s * 2), chest=S(-s * 9, 18, 0), head=S(s * 3, -40, 0), leg_r=L((0.12, fr, zr)), leg_l=L((-0.12, fl, zl)),
                arm_r=A((0.27, 0.14 - s * .13, -0.51)), arm_l=A((-0.27, 0.14 + s * .13, -0.51)))
clip('stalker_walk', 26, [glide(0, .34, -.32, 0, 0, 1, -.02), glide(6.5, .03, -.06, 0, .12, 0, .02), glide(13, -.32, .34, 0, 0, -1, -.02), glide(19.5, -.06, .03, .12, 0, 0, .02), glide(26, .34, -.32, 0, 0, 1, -.02)], loop=True)
# at speed it folds forward and lets the arms stream behind it
def streak(t, fr, fl, zr, zl, s, bob):
    return lurk(t, 'inout', root=R(off=(0, 0, -0.14 + bob), lean=38, yaw=s * 7), torso=S(0, 14, 0), chest=S(-s * 12, 10, 0), head=S(s * 5, -56, 0), leg_r=L((0.12, fr, zr), (0.1, 1, 0)), leg_l=L((-0.12, fl, zl), (-0.1, 1, 0)),
                arm_r=A((0.30, -0.44 - s * .05, -0.04 + bob), pole=(0.8, 0.1, -0.5)), arm_l=A((-0.30, -0.44 + s * .05, -0.04 + bob), pole=(-0.8, 0.1, -0.5)))
clip('stalker_run', 11, [streak(0, .46, -.50, 0, .12, 1, 0), streak(2.75, -.02, -.10, 0, .32, 0, .05), streak(5.5, -.50, .46, .12, 0, -1, 0), streak(8.25, -.10, -.02, .32, 0, 0, .05), streak(11, .46, -.50, 0, .12, 1, 0)], loop=True)
# the Howler sways on its feet inside its sleeves, head lolling
def sway(t, e='inout', **o):
    g = dict(root=R(off=(0, 0, -0.05), yaw=0, lean=5, side=0), torso=S(0, 6, 0), chest=S(0, 7, 0), head=S(0, -14, 6),
             arm_r=A((0.24, 0.34, -0.14), pole=(0.9, -0.4, -0.6)), arm_l=A((-0.24, 0.34, -0.14), pole=(-0.9, -0.4, -0.6)),
             leg_r=L((0.14, 0.05, 0), (0.2, 1, 0)), leg_l=L((-0.14, -0.06, 0), (-0.2, 1, 0)))
    g.update(o); return K(t, e, **g)
clip('howler_idle', 64, [sway(0, root=R(off=(.03, 0, -.05), side=3)), sway(16, chest=S(0, 4, 0), head=S(-6, -12, 0), arm_r=A((0.25, 0.35, -0.11)), arm_l=A((-0.25, 0.35, -0.11))), sway(32, root=R(off=(-.03, 0, -.05), side=-3), head=S(-8, -14, -9)), sway(48, chest=S(0, 4, 0), head=S(5, -11, 0), arm_r=A((0.25, 0.35, -0.11)), arm_l=A((-0.25, 0.35, -0.11))), sway(64)], loop=True)
def stagger(t, fr, fl, zr, zl, s, bob):
    return sway(t, 'inout', root=R(off=(s * .05, 0, -0.07 + bob), lean=9, yaw=s * 6, side=s * 5), chest=S(-s * 7, 9, 0), head=S(s * 5, -18, s * 8), leg_r=L((0.13, fr, zr)), leg_l=L((-0.13, fl, zl)),
                arm_r=A((0.24, 0.36 - s * .05, -0.12 + s * .02)), arm_l=A((-0.24, 0.36 + s * .05, -0.12 - s * .02)))
clip('howler_walk', 24, [stagger(0, .27, -.27, 0, 0, 1, -.02), stagger(6, .02, -.06, 0, .11, 0, .02), stagger(12, -.27, .27, 0, 0, -1, -.02), stagger(18, -.06, .02, .11, 0, 0, .02), stagger(24, .27, -.27, 0, 0, 1, -.02)], loop=True)

# =================================================================== FOUR MORE: Lasher, Sinker, Spitter, Gnawer
# the Lasher slouches, hips forward, one shoulder low, and cannot stand still
def slouch(t, e='inout', **o):
    g = dict(root=R(off=(0, .04, -.10), yaw=10, lean=-4, side=3), torso=S(0, 10, 3), chest=S(-6, 20, 4), head=S(-4, -22, 10),
             arm_r=A((.32, .14, -.46), pole=(1, -.6, 0)), arm_l=A((-.34, .24, -.34), pole=(-1, -.5, .1)), leg_r=L((.18, .16, 0), (.4, 1, 0)), leg_l=L((-.18, -.12, 0), (-.5, 1, 0)))
    g.update(o); return K(t, e, **g)
clip('lasher_idle', 64, [slouch(0), slouch(14, root=R(off=(.04, .04, -.12), yaw=8, lean=-2, side=-2), chest=S(-4, 17, 0)), slouch(24, head=S(6, -20, -14)), slouch(28, 'snap', head=S(10, -18, -24)), slouch(42, head=S(10, -20, -22), arm_l=A((-.30, .34, -.16))), slouch(48, 'snap', head=S(-4, -22, 10)), slouch(64)], loop=True)
def saunter(t, fr, fl, zr, zl, s, bob): return slouch(t, 'inout', root=R(off=(s * .06, .04, -.11 + bob), lean=0, yaw=s * 12, side=s * 6), torso=S(0, 10, 0), chest=S(-s * 20, 18, -s * 5), head=S(s * 12, -26, s * 10), leg_r=L((.14, fr, zr)), leg_l=L((-.14, fl, zl)), arm_r=A((.32, .16 - s * .22, -.42)), arm_l=A((-.32, .16 + s * .22, -.42)))
clip('lasher_walk', 22, [saunter(0, .34, -.32, 0, 0, 1, -.02), saunter(5.5, .03, -.06, 0, .11, 0, .02), saunter(11, -.32, .34, 0, 0, -1, -.02), saunter(16.5, -.06, .03, .11, 0, 0, .02), saunter(22, .34, -.32, 0, 0, 1, -.02)], loop=True)
clip('lash', 34, [slouch(0), slouch(9, 'out', root=R(off=(0, -.10, -.14), yaw=0, lean=-18, side=0), torso=S(0, -10, 0), chest=S(0, -16, 0), head=S(0, -16, 0), arm_r=A((.44, -.10, -.10)), arm_l=A((-.44, -.10, -.10)), leg_l=L((-.18, -.30, 0))), slouch(12, 'in', root=R(off=(0, -.12, -.16), yaw=0, lean=-22, side=0), head=S(0, -20, 0)),
    slouch(14, 'snap', root=R(off=(0, .14, -.24), yaw=0, lean=30, side=0), torso=S(0, 12, 0), chest=S(0, 12, 0), head=S(0, -48, 0), arm_r=A((.42, -.30, .10)), arm_l=A((-.42, -.30, .10)), leg_r=L((.18, .40, 0)), leg_l=L((-.18, -.34, 0))), slouch(19, 'lin', root=R(off=(0, .14, -.24), yaw=0, lean=31, side=0), head=S(0, -48, 0)),
    slouch(23, 'inout', root=R(off=(0, -.10, -.18), yaw=0, lean=-12, side=0), torso=S(0, -4, 0), chest=S(0, -8, 0), head=S(0, -12, 0)), slouch(34)])
# the Sinker keeps its hands in its sleeves and does not seem to walk so much as arrive
FOLD = dict(arm_r=A((-.12, .27, -.02), pole=(.9, -.3, -.6)), arm_l=A((.12, .24, .02), pole=(-.9, -.3, -.6)))
def still(t, e='inout', **o):
    g = dict(root=R(off=(0, 0, -.02), yaw=0, lean=0, side=0), torso=S(0, 1, 0), chest=S(0, 1, 0), head=S(0, 6, 0), leg_r=L((.12, .03, 0), (.2, 1, 0), 0), leg_l=L((-.12, -.03, 0), (-.2, 1, 0), 0)) | FOLD
    g.update(o); return K(t, e, **g)
clip('sinker_idle', 80, [still(0), still(30, chest=S(0, -1, 0), head=S(0, 4, 0)), still(44, head=S(0, 5, 18)), still(62, head=S(0, 5, 18)), still(80)], loop=True)
def drift(t, fr, fl, zr, zl, s): return still(t, 'inout', root=R(off=(0, 0, -.05), lean=7, yaw=s * 3), head=S(-s * 3, -2, 0), leg_r=L((.10, fr, zr)), leg_l=L((-.10, fl, zl)))
clip('sinker_walk', 24, [drift(0, .24, -.24, 0, 0, 1), drift(6, .02, -.04, 0, .06, 0), drift(12, -.24, .24, 0, 0, -1), drift(18, -.04, .02, .06, 0, 0), drift(24, .24, -.24, 0, 0, 1)], loop=True)
# straight down, unhurried, looking at you until its eyes go under
def under(t, z, e='lin', **o): return still(t, e, root=R(off=(0, 0, z), lean=0), leg_r=L((.12, .03, z), (.2, 1, 0), 0), leg_l=L((-.12, -.03, z), (-.2, 1, 0), 0), **o)
clip('sink_down', 20, [still(0), under(3, -.10, 'in', head=S(0, 10, 0)), under(8, -.80, head=S(0, 2, 0)), under(13, -1.60, head=S(0, -14, 0)), under(16, -2.30, head=S(0, -20, 0)), under(20, -2.45, head=S(0, -20, 0))])
clip('sink_up', 26, [K(0, root=R(off=(0, 0, -2.3), lean=0), torso=S(0, -4, 0), chest=S(0, -8, 0), head=S(0, 10, 0), arm_r=A((.16, .16, .66), pole=(1, 0, 0)), arm_l=A((-.16, .16, .66), pole=(-1, 0, 0)), leg_r=L((.12, -.02, -2.2), (.2, 1, 0), 0), leg_l=L((-.12, -.08, -2.2), (-.2, 1, 0), 0)),
    K(2, 'lin', root=R(off=(0, 0, -1.7))), K(5, 'snap', root=R(off=(0, 0, .16), lean=-10), torso=S(0, -12, 0), chest=S(0, -16, 0), head=S(0, 14, 0), arm_r=A((.38, .12, .60)), arm_l=A((-.38, .12, .60)), leg_r=L((.16, .06, .20), (.3, 1, 0), 0), leg_l=L((-.16, -.18, .14), (-.3, 1, 0), 0)),
    prowl(11, 'in', root=R(off=(0, .04, -.34), lean=30), arm_r=A((.34, .30, -.34)), arm_l=A((-.34, .30, -.34)), leg_r=L((.2, .2, 0), (.4, 1, 0), 0), leg_l=L((-.2, -.24, 0), (-.4, 1, 0), 0)), still(26)])
# the Spitter stands loose, thumbs in its sash, swaying a little
def paunch(t, e='inout', **o):
    g = dict(root=R(off=(0, .02, -.06), yaw=-8, lean=-3, side=0), torso=S(0, 2, 0), chest=S(6, 8, 0), head=S(4, -4, -5),
             arm_r=A((.30, .12, -.40), pole=(1, -.6, 0)), arm_l=A((-.24, .20, -.34), pole=(-1, -.4, 0)), leg_r=L((.16, .10, 0), (.4, 1, 0)), leg_l=L((-.16, -.08, 0), (-.4, 1, 0)))
    g.update(o); return K(t, e, **g)
clip('spitter_idle', 48, [paunch(0), paunch(12, torso=S(0, -9, 0), chest=S(0, 4, 0), head=S(0, 6, 0)), paunch(24), paunch(28, 'out', chest=S(0, 20, 0), head=S(0, 12, 0)), paunch(32), paunch(48)], loop=True)
def waddle(t, fr, fl, zr, zl, s, bob): return paunch(t, 'inout', root=R(off=(s * .07, .03, -.11 + bob), lean=-4, yaw=s * 10, side=s * 10), chest=S(-s * 8, 10, -s * 6), head=S(-s * 2, 2, -s * 5), leg_r=L((.21, fr, zr)), leg_l=L((-.21, fl, zl)))
clip('spitter_walk', 22, [waddle(0, .20, -.18, 0, 0, 1, -.02), waddle(5.5, .02, -.02, 0, .10, 0, .02), waddle(11, -.18, .20, 0, 0, -1, -.02), waddle(16.5, -.02, .02, .10, 0, 0, .02), waddle(22, .20, -.18, 0, 0, 1, -.02)], loop=True)
clip('spit', 34, [paunch(0), paunch(8, 'out', root=R(off=(0, -.06, -.12), lean=-22), torso=S(0, -14, 0), chest=S(0, -10, 0), head=S(0, -14, 0), arm_r=A((.44, .02, -.06)), arm_l=A((-.44, .02, -.06))), paunch(14, 'inout', root=R(off=(0, -.09, -.14), lean=-27), torso=S(0, -17, 0), chest=S(0, -14, 0), head=S(0, -20, 0), arm_r=A((.46, -.02, .02)), arm_l=A((-.46, -.02, .02))),
    paunch(16.5, 'snap', root=R(off=(0, .12, -.20), lean=26), torso=S(0, 16, 0), chest=S(0, 20, 0), head=S(0, -40, 0), arm_r=A((.40, -.16, .10)), arm_l=A((-.40, -.16, .10))), paunch(22, 'out3', root=R(off=(0, .10, -.20), lean=22), head=S(0, -30, 0)), paunch(34)])
# the Bloater leans back to carry its belly
def sack(t, e='inout', **o):
    g = dict(root=R(off=(0, .03, -.10), yaw=0, lean=-6, side=0), torso=S(0, -4, 0), chest=S(0, 10, 0), head=S(0, 2, 0),
             arm_r=A((.36, .22, -.20), pole=(1, -.5, .1)), arm_l=A((-.36, .22, -.20), pole=(-1, -.5, .1)), leg_r=L((.21, .08, 0), (.6, 1, 0)), leg_l=L((-.21, .0, 0), (-.6, 1, 0)))
    g.update(o); return K(t, e, **g)
clip('bloater_idle', 48, [sack(0), sack(12, torso=S(0, -9, 0), chest=S(0, 4, 0), head=S(0, 6, 0)), sack(24), sack(28, 'out', chest=S(0, 20, 0), head=S(0, 12, 0)), sack(32), sack(48)], loop=True)
def wobble(t, fr, fl, zr, zl, s, bob): return sack(t, 'inout', root=R(off=(s * .07, .03, -.11 + bob), lean=-4, yaw=s * 10, side=s * 10), chest=S(-s * 8, 10, -s * 6), head=S(-s * 2, 2, -s * 5), leg_r=L((.21, fr, zr)), leg_l=L((-.21, fl, zl)))
clip('bloater_walk', 22, [wobble(0, .20, -.18, 0, 0, 1, -.02), wobble(5.5, .02, -.02, 0, .10, 0, .02), wobble(11, -.18, .20, 0, 0, -1, -.02), wobble(16.5, -.02, .02, .10, 0, 0, .02), wobble(22, .20, -.18, 0, 0, 1, -.02)], loop=True)
clip('bloat', 34, [sack(0), sack(8, 'out', root=R(off=(0, -.06, -.12), lean=-22), torso=S(0, -14, 0), chest=S(0, -10, 0), head=S(0, -14, 0), arm_r=A((.44, .02, -.06)), arm_l=A((-.44, .02, -.06))), sack(14, 'inout', root=R(off=(0, -.09, -.14), lean=-27), torso=S(0, -17, 0), chest=S(0, -14, 0), head=S(0, -20, 0), arm_r=A((.46, -.02, .02)), arm_l=A((-.46, -.02, .02))),
    sack(16.5, 'snap', root=R(off=(0, .12, -.20), lean=26), torso=S(0, 16, 0), chest=S(0, 20, 0), head=S(0, -40, 0), arm_r=A((.40, -.16, .10)), arm_l=A((-.40, -.16, .10))), sack(22, 'out3', root=R(off=(0, .10, -.20), lean=22), head=S(0, -30, 0)), sack(34)])
# the Gnawer goes on all fours, and its head is most of it
def scurry(t, e='inout', **o):
    g = dict(root=R(off=(0, -.02, -.30), yaw=0, lean=46, side=0), torso=S(0, 10, 0), chest=S(0, 6, 0), head=S(0, -60, 0),
             arm_r=A((.20, .42, -.40), pole=(1, -.6, .3)), arm_l=A((-.20, .42, -.40), pole=(-1, -.6, .3)), leg_r=L((.19, -.16, 0), (.6, 1, 0), 0), leg_l=L((-.19, -.24, 0), (-.6, 1, 0), 0))
    g.update(o); return K(t, e, **g)
clip('gnawer_idle', 40, [scurry(0), scurry(3, 'snap', head=S(18, -58, 16)), scurry(11, head=S(18, -58, 16)), scurry(13, 'snap', head=S(18, -50, 16)), scurry(15, 'snap', head=S(18, -60, 16)), scurry(24, 'snap', head=S(-20, -58, -14)), scurry(33, head=S(-20, -56, -14)), scurry(40)], loop=True)
def gallop(t, a, l, z): return scurry(t, 'inout', root=R(off=(0, 0, -.30 + z), lean=46 + l), head=S(0, -60 - l, 0), arm_r=A((.17, .40 + a, -.38 + z)), arm_l=A((-.17, .34 + a, -.38 + z)), leg_r=L((.17, -.16 - a, max(0, z))), leg_l=L((-.17, -.24 - a, max(0, z))))
clip('gnawer_run', 9, [gallop(0, .20, -6, .02), gallop(2.5, .02, 4, .10), gallop(4.5, -.22, 10, -.02), gallop(7, .0, 2, .06), gallop(9, .20, -6, .02)], loop=True)
clip('gnaw', 22, [scurry(0), scurry(5, 'out', root=R(off=(0, -.10, -.40), lean=40), head=S(0, -58, 0)), scurry(8, 'snap', root=R(off=(0, .04, .06), lean=52), head=S(0, -84, 0), arm_r=A((.26, .44, .10)), arm_l=A((-.26, .44, .10)), leg_r=L((.14, -.44, .16), (.4, 1, 0), 0), leg_l=L((-.14, -.50, .12), (-.4, 1, 0), 0)),
    scurry(11, 'snap', root=R(off=(0, .08, -.06), lean=56), head=S(0, -44, 0)), scurry(14, 'inout', root=R(off=(0, .0, -.26), lean=44)), scurry(22)])

# =================================================================== LOWER SIX: straight-backed and slow, palms together, until it opens. The other four arms: six_arms.py
def pray(t, e='inout', **o):
    g = dict(root=R(off=(0, 0, -0.03), yaw=0, lean=2, side=0), torso=S(0, 3, 0), chest=S(0, 3, 0), head=S(0, 4, 0),
             arm_r=A((0.055, 0.30, -0.10), pole=(0.9, -0.2, -0.5)), arm_l=A((-0.055, 0.30, -0.10), pole=(-0.9, -0.2, -0.5)),
             leg_r=L((0.13, 0.05, 0), (0.25, 1, 0)), leg_l=L((-0.13, -0.05, 0), (-0.25, 1, 0)))
    g.update(o); return K(t, e, **g)
def poise(t, e='inout', **o):                       # open: low, hands apart, ready
    g = dict(root=R(off=(0, 0, -0.14), yaw=0, lean=12, side=0), torso=S(0, 8, 0), chest=S(0, 8, 0), head=S(0, -22, 0),
             arm_r=A((0.40, 0.30, -0.16), pole=(0.9, -0.4, -0.4)), arm_l=A((-0.40, 0.30, -0.16), pole=(-0.9, -0.4, -0.4)),
             leg_r=L((0.21, 0.14, 0), (0.4, 1, 0)), leg_l=L((-0.21, -0.16, 0), (-0.4, 1, 0)))
    g.update(o); return K(t, e, **g)
clip('six_idle', 80, [pray(0), pray(22, chest=S(0, 1, 0), head=S(0, 7, 3)), pray(40, root=R(off=(0.015, 0, -0.035), lean=3)), pray(46, head=S(0, 2, -12)), pray(62, head=S(0, 3, -11), chest=S(0, 1, 0)), pray(80)], loop=True)
def file_(t, fr, fl, zr, zl, s, bob):
    return poise(t, 'inout', root=R(off=(s * .03, 0, -0.09 + bob), lean=8, yaw=s * 5, side=s * 2), chest=S(-s * 8, 6, 0), head=S(s * 3, -15, 0), leg_r=L((0.14, fr, zr), (0.25, 1, 0)), leg_l=L((-0.14, fl, zl), (-0.25, 1, 0)),
                 arm_r=A((0.38, 0.28 - s * .08, -0.18)), arm_l=A((-0.38, 0.28 + s * .08, -0.18)))
clip('six_walk', 26, [file_(0, .28, -.28, 0, 0, 1, -.02), file_(6.5, .02, -.06, 0, .11, 0, .02), file_(13, -.28, .28, 0, 0, -1, -.02), file_(19.5, -.06, .02, .11, 0, 0, .02), file_(26, .28, -.28, 0, 0, 1, -.02)], loop=True)
def scuttle(t, fr, fl, zr, zl, s, bob):
    return poise(t, 'inout', root=R(off=(0, 0, -0.17 + bob), lean=30, yaw=s * 7), torso=S(0, 12, 0), chest=S(-s * 11, 8, 0), head=S(s * 5, -46, 0), leg_r=L((0.15, fr, zr), (0.2, 1, 0)), leg_l=L((-0.15, fl, zl), (-0.2, 1, 0)),
                 arm_r=A((0.42, 0.20 - s * .12, -0.20)), arm_l=A((-0.42, 0.20 + s * .12, -0.20)))
clip('six_run', 13, [scuttle(0, .42, -.46, 0, .10, 1, 0), scuttle(3.25, -.02, -.10, 0, .30, 0, .05), scuttle(6.5, -.46, .42, .10, 0, -1, 0), scuttle(9.75, -.10, -.02, .30, 0, 0, .05), scuttle(13, .42, -.46, 0, .10, 1, 0)], loop=True)
# six cuts in four beats: right hand, the high pair, left with the low pair, then everything closing
clip('six_fold', 46, [
    poise(0),
    poise(6, 'out', root=R(off=(0, -0.05, -0.14), yaw=24, lean=2), torso=S(14, 0, 0), chest=S(28, -4, 6), head=S(-52, -8, 0), arm_r=A((0.50, -0.18, 0.26), pole=(1, -0.2, 0.3)), arm_l=A((-0.28, 0.36, -0.10))),
    poise(8, 'in', root=R(off=(0, -0.05, -0.15), yaw=26, lean=2)),
    poise(10.5, 'in', root=R(off=(0, 0.05, -0.22), yaw=-14, lean=16), torso=S(-12, 10, 0), chest=S(-26, 10, -6), head=S(40, -30, 0), arm_r=A((-0.22, 0.48, -0.14), pole=(1, 0.2, 0.2), stretch=1.12), arm_l=A((-0.46, -0.06, 0.00)), leg_r=L((0.17, 0.42, 0)), leg_l=L((-0.2, -0.28, 0))),
    poise(14, 'inout', root=R(off=(0, 0.0, -0.10), yaw=0, lean=-4), torso=S(0, -6, 0), chest=S(0, -10, 0), head=S(0, 0, 0), arm_r=A((-0.06, 0.30, -0.20), stretch=1.0), arm_l=A((-0.40, 0.04, -0.06)), leg_r=L((0.17, 0.36, 0)), leg_l=L((-0.2, -0.26, 0))),
    poise(16.5, 'in', root=R(off=(0, 0.06, -0.24), yaw=6, lean=26), torso=S(0, 14, 0), chest=S(0, 14, 0), head=S(-4, -42, 0), arm_r=A((0.26, 0.30, -0.26)), arm_l=A((-0.46, -0.10, 0.10)), leg_r=L((0.17, 0.44, 0)), leg_l=L((-0.2, -0.30, 0))),
    poise(20, 'inout', root=R(off=(0, 0.02, -0.18), yaw=-26, lean=8), torso=S(-14, 2, 0), chest=S(-28, 0, -6), head=S(52, -14, 0), arm_l=A((-0.50, -0.16, 0.20), pole=(-1, -0.2, 0.3)), arm_r=A((0.30, 0.32, -0.16)), leg_r=L((0.18, 0.20, 0)), leg_l=L((-0.18, 0.10, 0))),
    poise(22.5, 'in', root=R(off=(0, 0.08, -0.23), yaw=16, lean=16), torso=S(12, 10, 0), chest=S(26, 10, 6), head=S(-42, -30, 0), arm_l=A((0.22, 0.48, -0.12), pole=(-1, 0.2, 0.2), stretch=1.12), arm_r=A((0.46, -0.04, 0.02)), leg_l=L((-0.16, 0.42, 0)), leg_r=L((0.2, -0.26, 0))),
    poise(27.5, 'out', root=R(off=(0, -0.04, -0.08), yaw=0, lean=-12), torso=S(0, -10, 0), chest=S(0, -16, 0), head=S(0, 8, 0), arm_r=A((0.56, -0.06, 0.22), pole=(0.6, -0.9, 0)), arm_l=A((-0.56, -0.06, 0.22), pole=(-0.6, -0.9, 0), stretch=1.0), leg_l=L((-0.17, 0.24, 0)), leg_r=L((0.2, -0.24, 0))),
    poise(30, 'lin', root=R(off=(0, -0.05, -0.08), yaw=0, lean=-13)),
    poise(32.5, 'in', root=R(off=(0, 0.10, -0.24), yaw=0, lean=24), torso=S(0, 14, 0), chest=S(0, 14, 0), head=S(0, -44, 0), arm_r=A((0.03, 0.54, -0.04), pole=(1, 0, 0.2), stretch=1.15), arm_l=A((-0.03, 0.54, -0.04), pole=(-1, 0, 0.2), stretch=1.15), leg_r=L((0.17, 0.46, 0)), leg_l=L((-0.2, -0.32, 0))),
    poise(36, 'out', root=R(off=(0, 0.10, -0.25), lean=24), arm_r=A((0.05, 0.46, -0.16), stretch=1.0), arm_l=A((-0.05, 0.46, -0.16), stretch=1.0), leg_r=L((0.17, 0.46, 0)), leg_l=L((-0.2, -0.32, 0))),
    poise(46),
], windup=6, contact=9, contact_end=34)
# the grasp: every hand drawn back to the shoulders, then all of them at once
clip('six_grasp', 38, [
    poise(0),
    poise(9, 'out', root=R(off=(0, -0.16, -0.22), lean=-4), torso=S(0, -8, 0), chest=S(0, -10, 0), head=S(0, 0, 0), arm_r=A((0.34, -0.06, 0.02), pole=(0.8, -1, 0.1)), arm_l=A((-0.34, -0.06, 0.02), pole=(-0.8, -1, 0.1)), leg_r=L((0.2, 0.18, 0)), leg_l=L((-0.22, -0.34, 0))),
    poise(14, 'lin', root=R(off=(0, -0.18, -0.24), lean=-6), torso=S(0, -9, 0), chest=S(0, -12, 0), head=S(0, 2, 0), arm_r=A((0.34, -0.10, 0.04), pole=(0.8, -1, 0.1)), arm_l=A((-0.34, -0.10, 0.04), pole=(-0.8, -1, 0.1)), leg_r=L((0.2, 0.18, 0)), leg_l=L((-0.22, -0.34, 0))),
    poise(16.5, 'in', root=R(off=(0, 0.16, -0.22), lean=32), torso=S(0, 14, 0), chest=S(0, 12, 0), head=S(0, -48, 0), arm_r=A((0.12, 0.58, 0.04), pole=(1, 0, 0.1), stretch=1.2), arm_l=A((-0.12, 0.58, 0.04), pole=(-1, 0, 0.1), stretch=1.2), leg_r=L((0.17, 0.52, 0)), leg_l=L((-0.2, -0.36, 0))),
    poise(20, 'out', root=R(off=(0, 0.18, -0.24), lean=34), arm_r=A((0.05, 0.54, -0.02), stretch=1.1), arm_l=A((-0.05, 0.54, -0.02), stretch=1.1), leg_r=L((0.17, 0.52, 0)), leg_l=L((-0.2, -0.36, 0))),
    poise(24, 'snap', root=R(off=(0, 0.06, -0.12), lean=-10), torso=S(0, -10, 0), chest=S(0, -14, 0), head=S(0, 8, 0), arm_r=A((0.42, 0.14, 0.34), stretch=1.0), arm_l=A((-0.42, 0.14, 0.34), stretch=1.0), leg_r=L((0.18, 0.36, 0)), leg_l=L((-0.2, -0.26, 0))),
    poise(38),
], windup=14, contact=15, contact_end=20)
# Blood Demon Art: one clap overhead, then every palm to the ground
clip('six_palms', 44, [
    poise(0),
    poise(8, 'out', root=R(off=(0, -0.04, -0.05), lean=-10), torso=S(0, -8, 0), chest=S(0, -12, 0), head=S(0, 12, 0), arm_r=A((0.05, 0.16, 0.56), pole=(1, 0.1, 0.0)), arm_l=A((-0.05, 0.16, 0.56), pole=(-1, 0.1, 0.0))),
    poise(13, 'lin', root=R(off=(0, -0.05, -0.04), lean=-12), torso=S(0, -9, 0), chest=S(0, -13, 0), head=S(0, 14, 0), arm_r=A((0.04, 0.15, 0.58), pole=(1, 0.1, 0.0)), arm_l=A((-0.04, 0.15, 0.58), pole=(-1, 0.1, 0.0))),
    poise(16, 'in3', root=R(off=(0, 0.06, -0.44), lean=44), torso=S(0, 18, 0), chest=S(0, 18, 0), head=S(0, -64, 0), arm_r=A((0.24, 0.42, -0.42), pole=(1, 0, 0.4), stretch=1.12), arm_l=A((-0.24, 0.42, -0.42), pole=(-1, 0, 0.4), stretch=1.12), leg_r=L((0.24, 0.30, 0), (0.7, 1, 0)), leg_l=L((-0.24, -0.34, 0), (-0.6, 1, 0))),
    poise(32, 'lin', root=R(off=(0, 0.06, -0.45), lean=45), torso=S(0, 18, 0), chest=S(0, 19, 0), head=S(0, -60, 0), arm_r=A((0.24, 0.41, -0.43), stretch=1.12), arm_l=A((-0.24, 0.41, -0.43), stretch=1.12), leg_r=L((0.24, 0.30, 0), (0.7, 1, 0)), leg_l=L((-0.24, -0.34, 0), (-0.6, 1, 0)), shake=dict(amp=0.8)),
    poise(44, arm_r=A((0.40, 0.30, -0.16), stretch=1.0), arm_l=A((-0.40, 0.30, -0.16), stretch=1.0), shake=dict(amp=0.0)),
], windup=13, contact=16, contact_end=17)
# a short call: one hand pressed down on nothing, and the ground answers under your feet
clip('six_call', 26, [
    poise(0),
    poise(6, 'out', root=R(off=(0, -0.02, -0.08), yaw=16, lean=0), torso=S(8, 0, 0), chest=S(16, -4, 0), head=S(-24, -2, 0), arm_r=A((0.30, 0.20, 0.46), pole=(1, -0.2, 0)), arm_l=A((-0.06, 0.32, -0.08))),
    poise(10, 'in', root=R(off=(0, 0.02, -0.18), yaw=-6, lean=14), torso=S(-4, 8, 0), chest=S(-10, 10, 0), head=S(12, -28, 0), arm_r=A((0.16, 0.52, -0.24), pole=(1, 0, 0.2)), arm_l=A((-0.08, 0.30, -0.10))),
    poise(18, 'lin', arm_r=A((0.16, 0.51, -0.27), pole=(1, 0, 0.2)), arm_l=A((-0.08, 0.30, -0.10)), chest=S(-9, 11, 0), head=S(11, -28, 0), root=R(off=(0, 0.02, -0.19), yaw=-6, lean=14)),
    poise(26),
], windup=6, contact=10, contact_end=11)

# =================================================================== THE ROLL: over the right shoulder, blade tucked along the arm, and up on the front foot
def ball_(t, lean, z, e='lin', **o):
    g = dict(root=R(off=(0, 0, z), lean=lean, side=6), torso=S(0, 36, 0), chest=S(4, 32, 0), head=S(0, 38, 0), arm_r=A((0.20, 0.30, -0.16), pole=(1, -0.2, -0.4), blade=(-0.55, -0.62, -0.56), edge=(0.5, 0.2, -0.8)), arm_l=A((-0.18, 0.34, -0.10), pole=(-1, -0.2, -0.3)),
             leg_r=L((0.12, 0.30, 0.42), None, 1), leg_l=L((-0.12, 0.24, 0.34), None, 1))
    g.update(o); return K(t, e, **g)
clip('roll', 14, [
    stance(0),
    ball_(1.8, 44, -.26, 'out', torso=S(0, 14, 0), chest=S(4, 14, 0), head=S(0, 10, 0), leg_r=L((0.14, 0.24, 0), (0.1, 1, 0), 0), leg_l=L((-0.14, -0.34, 0.05), (-0.1, 1, 0), 0.2)),
    ball_(3.6, 124, .22), ball_(5.4, 212, -.34), ball_(7.2, 296, -.50),
    ball_(9, 366, -.34, 'out', torso=S(0, 14, 0), chest=S(-6, 12, 0), head=S(0, -26, 0), arm_r=A((0.36, 0.22, -0.26), pole=(1, -0.4, -0.4), blade=(0.34, 0.80, -0.30), edge=(0.2, -0.4, -0.9)), arm_l=A((-0.34, 0.20, -0.30), pole=(-1, -0.4, -0.4)), leg_r=L((0.15, 0.34, 0), (0.1, 1, 0), 0), leg_l=L((-0.16, -0.30, 0.04), (-0.2, 1, 0), 0)),
    stance(14, root=R(off=(0, 0, -0.05), yaw=0, lean=360, side=0)),
], windup=1, contact=2, contact_end=9)
clip('roll_back', 14, [
    stance(0),
    ball_(1.8, -30, -.36, 'out', torso=S(0, 16, 0), chest=S(4, 18, 0), head=S(0, 20, 0), leg_r=L((0.14, 0.16, 0), (0.1, 1, 0), 0), leg_l=L((-0.14, 0.04, 0), (-0.1, 1, 0), 0)),
    ball_(3.6, -118, -.40), ball_(5.4, -214, .24), ball_(7.2, -300, -.02),
    ball_(9, -356, -.34, 'out', torso=S(0, 12, 0), chest=S(-6, 12, 0), head=S(0, -22, 0), arm_r=A((0.36, 0.22, -0.26), pole=(1, -0.4, -0.4), blade=(0.34, 0.80, -0.30), edge=(0.2, -0.4, -0.9)), arm_l=A((-0.34, 0.20, -0.30), pole=(-1, -0.4, -0.4)), leg_r=L((0.15, 0.30, 0), (0.1, 1, 0), 0), leg_l=L((-0.16, -0.30, 0), (-0.2, 1, 0), 0)),
    stance(14, root=R(off=(0, 0, -0.05), yaw=0, lean=-360, side=0)),
], windup=1, contact=2, contact_end=9)

# =================================================================== THE LOWER MOONS: upright, unhurried, until a hand moves
def calm(t, e='inout', **o):
    g = dict(root=R(off=(0, 0, -0.03), yaw=0, lean=1, side=0), torso=S(0, 2, 0), chest=S(0, 2, 0), head=S(0, -2, 0),
             arm_r=A((0.30, 0.14, -0.36), pole=(0.9, -0.5, -0.2)), arm_l=A((-0.30, 0.14, -0.36), pole=(-0.9, -0.5, -0.2)),
             leg_r=L((0.12, 0.05, 0), (0.25, 1, 0)), leg_l=L((-0.12, -0.05, 0), (-0.25, 1, 0)))
    g.update(o); return K(t, e, **g)
clip('moon_idle', 72, [calm(0), calm(18, chest=S(3, 0, 2), head=S(-5, -4, 9), arm_r=A((0.31, 0.18, -0.33))), calm(36, root=R(off=(0.02, 0, -0.045), lean=2), head=S(4, 0, 2)), calm(54, chest=S(-3, 1, -2), head=S(7, -3, -8), arm_l=A((-0.31, 0.19, -0.32))), calm(72)], loop=True)
def glide(t, fr, fl, zr, zl, s, bob):
    return calm(t, 'inout', root=R(off=(s * .02, 0, -0.05 + bob), lean=5, yaw=s * 4), chest=S(-s * 6, 3, 0), head=S(s * 2, -7, 0), leg_r=L((0.11, fr, zr), (0.2, 1, 0)), leg_l=L((-0.11, fl, zl), (-0.2, 1, 0)), arm_r=A((0.30, 0.10 - s * .10, -0.36)), arm_l=A((-0.30, 0.10 + s * .10, -0.36)))
clip('moon_walk', 26, [glide(0, .28, -.28, 0, 0, 1, -.02), glide(6.5, .02, -.06, 0, .10, 0, .02), glide(13, -.28, .28, 0, 0, -1, -.02), glide(19.5, -.06, .02, .10, 0, 0, .02), glide(26, .28, -.28, 0, 0, 1, -.02)], loop=True)
def rush_(t, fr, fl, zr, zl, s, bob):
    return calm(t, 'inout', root=R(off=(0, 0, -0.13 + bob), lean=30, yaw=s * 6), torso=S(0, 10, 0), chest=S(-s * 9, 6, 0), head=S(s * 4, -42, 0), leg_r=L((0.13, fr, zr), (0.2, 1, 0)), leg_l=L((-0.13, fl, zl), (-0.2, 1, 0)), arm_r=A((0.40, -0.34 - s * .06, -0.10), pole=(0.7, 0.2, 0.7)), arm_l=A((-0.40, -0.34 + s * .06, -0.10), pole=(-0.7, 0.2, 0.7)))
clip('moon_run', 13, [rush_(0, .44, -.48, 0, .10, 1, 0), rush_(3.25, -.02, -.10, 0, .30, 0, .06), rush_(6.5, -.48, .44, .10, 0, -1, 0), rush_(9.75, -.10, -.02, .30, 0, 0, .06), rush_(13, .44, -.48, 0, .10, 1, 0)], loop=True)
# arms crossed tight, then flung wide: whatever was wound round the fingers comes with them
clip('moon_weave', 36, [
    calm(0),
    calm(8, 'out', root=R(off=(0, -0.05, -0.12), yaw=0, lean=8), torso=S(0, 8, 0), chest=S(0, 10, 0), head=S(0, -14, 0), arm_r=A((-0.24, 0.32, 0.02), pole=(1, 0.1, 0.1)), arm_l=A((0.24, 0.28, -0.08), pole=(-1, 0.1, 0.1)), leg_r=L((0.17, 0.20, 0)), leg_l=L((-0.17, -0.20, 0))),
    calm(13, 'lin', root=R(off=(0, -0.07, -0.14), lean=10), arm_r=A((-0.28, 0.30, 0.03), pole=(1, 0.1, 0.1)), arm_l=A((0.28, 0.26, -0.08), pole=(-1, 0.1, 0.1))),
    calm(16, 'in', root=R(off=(0, 0.08, -0.12), lean=-4), torso=S(0, -6, 0), chest=S(0, -12, 0), head=S(0, 4, 0), arm_r=A((0.60, 0.22, 0.16), pole=(0.5, -0.9, -0.2), stretch=1.1), arm_l=A((-0.60, 0.22, 0.16), pole=(-0.5, -0.9, -0.2), stretch=1.1), leg_r=L((0.20, 0.30, 0)), leg_l=L((-0.20, -0.26, 0))),
    calm(24, 'out', root=R(off=(0, 0.08, -0.13), lean=-5), torso=S(0, -6, 0), chest=S(0, -13, 0), head=S(0, 5, 0), arm_r=A((0.62, 0.08, 0.20), stretch=1.05), arm_l=A((-0.62, 0.08, 0.20), stretch=1.05), leg_r=L((0.20, 0.30, 0)), leg_l=L((-0.20, -0.26, 0))),
    calm(36, arm_r=A((0.30, 0.14, -0.36), stretch=1.0), arm_l=A((-0.30, 0.14, -0.36), stretch=1.0)),
], windup=13, contact=16, contact_end=17)
# one hand thrown out, and the whole back into pulling it home
clip('moon_pull', 34, [
    calm(0),
    calm(6, 'out', root=R(off=(0, -0.04, -0.10), yaw=24, lean=2), chest=S(22, -2, 0), head=S(-40, -4, 0), arm_r=A((0.42, -0.20, 0.14), pole=(1, -0.3, 0.2)), arm_l=A((-0.18, 0.34, -0.12))),
    calm(10, 'in', root=R(off=(0, 0.08, -0.15), yaw=-20, lean=16), torso=S(-8, 8, 0), chest=S(-22, 8, 0), head=S(40, -26, 0), arm_r=A((0.04, 0.62, 0.02), pole=(0.8, 0, -0.6), stretch=1.15), arm_l=A((-0.40, -0.06, -0.14)), leg_r=L((0.15, 0.40, 0)), leg_l=L((-0.18, -0.28, 0))),
    calm(16, 'lin', root=R(off=(0, 0.08, -0.16), yaw=-21, lean=16), arm_r=A((0.03, 0.62, 0.03), stretch=1.15), arm_l=A((-0.14, 0.40, -0.06)), leg_r=L((0.15, 0.40, 0)), leg_l=L((-0.18, -0.28, 0))),
    calm(20, 'in', root=R(off=(0, -0.18, -0.24), yaw=30, lean=-10), torso=S(10, -6, 0), chest=S(28, -8, 0), head=S(-48, 4, 0), arm_r=A((0.40, -0.24, 0.02), pole=(1, -0.3, 0), stretch=1.0), arm_l=A((-0.12, 0.16, -0.10)), leg_r=L((0.16, 0.42, 0)), leg_l=L((-0.20, -0.40, 0))),
    calm(26, 'out', root=R(off=(0, -0.18, -0.24), yaw=32, lean=-10), chest=S(28, -8, 0), head=S(-48, 4, 0), arm_r=A((0.42, -0.28, 0.04)), arm_l=A((-0.12, 0.14, -0.12)), leg_r=L((0.16, 0.42, 0)), leg_l=L((-0.20, -0.40, 0))),
    calm(34),
], windup=6, contact=10, contact_end=21)
# both hands high, every finger spread; then two fists brought down and in
clip('moon_cage', 50, [
    calm(0),
    calm(10, 'out', root=R(off=(0, 0, 0.0), lean=-8), torso=S(0, -6, 0), chest=S(0, -10, 0), head=S(0, 14, 0), arm_r=A((0.34, 0.12, 0.60), pole=(1, -0.2, 0)), arm_l=A((-0.34, 0.12, 0.60), pole=(-1, -0.2, 0))),
    calm(34, 'lin', root=R(off=(0, 0, 0.01), lean=-10), torso=S(0, -7, 0), chest=S(0, -12, 0), head=S(0, 15, 0), arm_r=A((0.38, 0.08, 0.62), pole=(1, -0.2, 0)), arm_l=A((-0.38, 0.08, 0.62), pole=(-1, -0.2, 0)), shake=dict(amp=0.5)),
    calm(38, 'in', root=R(off=(0, 0.06, -0.22), lean=20), torso=S(0, 12, 0), chest=S(0, 14, 0), head=S(0, -34, 0), arm_r=A((0.03, 0.36, -0.14), pole=(1, 0, 0.1)), arm_l=A((-0.03, 0.36, -0.14), pole=(-1, 0, 0.1)), leg_r=L((0.18, 0.24, 0)), leg_l=L((-0.18, -0.22, 0)), shake=dict(amp=0.0)),
    calm(44, 'out', root=R(off=(0, 0.06, -0.23), lean=21), torso=S(0, 12, 0), chest=S(0, 14, 0), head=S(0, -34, 0), arm_r=A((0.03, 0.34, -0.18), pole=(1, 0, 0.1)), arm_l=A((-0.03, 0.34, -0.18), pole=(-1, 0, 0.1)), leg_r=L((0.18, 0.24, 0)), leg_l=L((-0.18, -0.22, 0))),
    calm(50),
], windup=10, contact=38, contact_end=39)
def pitch_(t0, s):                                     # an overhand throw with the right (s=1) or left hand, let go four ticks after t0
    a, b = ('arm_r', 'arm_l') if s > 0 else ('arm_l', 'arm_r'); la, lb = ('leg_l', 'leg_r') if s > 0 else ('leg_r', 'leg_l')
    return [calm(t0, 'inout', root=R(off=(0, -0.08, -0.12), yaw=30 * s, lean=-8), torso=S(10 * s, -6, 0), chest=S(28 * s, -8, 0), head=S(-52 * s, 2, 0), **{a: A((s * .44, -.24, .40), pole=(s, -.4, .1)), b: A((-s * .10, .42, .06)), la: L((-s * .14, .30, .05)), lb: L((s * .17, -.26, 0))}),
            calm(t0 + 4, 'in', root=R(off=(0, 0.12, -0.18), yaw=-24 * s, lean=22), torso=S(-10 * s, 10, 0), chest=S(-26 * s, 12, 0), head=S(44 * s, -34, 0), **{a: A((-s * .04, .58, .06), pole=(s, 0, .2), stretch=1.12), b: A((-s * .44, -.10, -.08)), la: L((-s * .13, .44, 0)), lb: L((s * .19, -.30, 0))}),
            calm(t0 + 7, 'out', root=R(off=(0, 0.12, -0.20), yaw=-30 * s, lean=26), torso=S(-12 * s, 12, 0), chest=S(-30 * s, 14, 0), head=S(52 * s, -38, 0), **{a: A((-s * .26, .36, -.26), stretch=1.0), b: A((-s * .44, -.12, -.06)), la: L((-s * .13, .44, 0)), lb: L((s * .19, -.30, 0))})]
clip('moon_throw', 28, [calm(0), *pitch_(8, 1), calm(28)], windup=8, contact=12, contact_end=13)
clip('moon_throws', 52, [calm(0), *pitch_(8, 1), *pitch_(18, -1), *pitch_(28, 1), calm(52)], windup=8, contact=12, contact_end=33)
# up, once round, and the ball leaves the heel like a cannon shot
clip('moon_kick', 40, [
    calm(0),
    calm(7, 'out', root=R(off=(0, -0.04, -0.28), yaw=-24, lean=14), torso=S(-6, 10, 0), chest=S(-14, 8, 0), head=S(30, -22, 0), arm_r=A((0.10, 0.34, 0.14)), arm_l=A((-0.46, 0.02, 0.10)), leg_r=L((0.18, 0.10, 0)), leg_l=L((-0.18, -0.16, 0))),
    calm(12, 'in', root=R(off=(0, 0, 0.34), yaw=120, lean=4), chest=S(16, 0, 0), head=S(-30, -6, 0), arm_r=A((0.52, -0.04, 0.14)), arm_l=A((-0.52, -0.04, 0.14)), leg_r=L((0.16, 0.12, 0.55), None, 1), leg_l=L((-0.12, -0.10, 0.36), None, 1)),
    calm(16, 'lin', root=R(off=(0, 0.04, 0.36), yaw=300, lean=-14, side=10), chest=S(20, -4, 0), head=S(-10, 4, 0), arm_r=A((0.54, -0.14, 0.16)), arm_l=A((-0.50, 0.10, 0.10)), leg_r=L((0.10, 0.74, 0.98), None, 1), leg_l=L((-0.12, -0.12, 0.40), None, 1)),
    calm(20, 'out', root=R(off=(0, 0.04, 0.16), yaw=372, lean=-4), chest=S(10, 0, 0), head=S(-14, -4, 0), arm_r=A((0.50, -0.10, 0.10)), arm_l=A((-0.46, 0.14, 0.04)), leg_r=L((0.14, 0.56, 0.58), None, 1), leg_l=L((-0.12, -0.10, 0.20), None, 1)),
    calm(25, 'in', root=R(off=(0, 0.02, -0.28), yaw=360, lean=18), torso=S(0, 10, 0), chest=S(0, 8, 0), head=S(0, -26, 0), arm_r=A((0.40, 0.16, -0.10)), arm_l=A((-0.40, 0.16, -0.10)), leg_r=L((0.18, 0.24, 0)), leg_l=L((-0.18, -0.20, 0))),
    calm(40, root=R(off=(0, 0, -0.03), yaw=360, lean=1)),
], windup=7, contact=16, contact_end=17)
# an open palm: it finds you, and then it turns
clip('moon_point', 32, [
    calm(0),
    calm(7, 'out', root=R(off=(0, 0.03, -0.09), yaw=-10, lean=6), chest=S(-10, 4, 0), head=S(16, -8, 0), arm_r=A((0.10, 0.62, 0.10), pole=(0.9, -0.2, -0.5), stretch=1.05), arm_l=A((-0.34, 0.02, -0.18)), leg_r=L((0.14, 0.26, 0)), leg_l=L((-0.15, -0.18, 0))),
    calm(12, 'lin', root=R(off=(0, 0.03, -0.10), yaw=-11, lean=6), chest=S(-11, 4, 0), head=S(17, -8, 0), arm_r=A((0.08, 0.62, 0.11), stretch=1.05), arm_l=A((-0.34, 0.02, -0.18)), leg_r=L((0.14, 0.26, 0)), leg_l=L((-0.15, -0.18, 0))),
    calm(15, 'in', root=R(off=(0, 0.0, -0.10), yaw=26, lean=2), torso=S(8, 0, 0), chest=S(24, 0, 0), head=S(-46, -4, 0), arm_r=A((0.66, 0.10, 0.18), pole=(0.3, -0.9, -0.3), stretch=1.05), arm_l=A((-0.30, 0.20, -0.16)), leg_r=L((0.14, 0.26, 0)), leg_l=L((-0.15, -0.18, 0))),
    calm(23, 'out', root=R(off=(0, 0.0, -0.10), yaw=29, lean=2), chest=S(26, 0, 0), head=S(-50, -4, 0), arm_r=A((0.66, 0.0, 0.20), stretch=1.0), arm_l=A((-0.30, 0.20, -0.16)), leg_r=L((0.14, 0.26, 0)), leg_l=L((-0.15, -0.18, 0))),
    calm(32),
], windup=7, contact=15, contact_end=16)
clip('moon_lift', 34, [
    calm(0),
    calm(8, 'out', root=R(off=(0, 0, -0.18), lean=14), torso=S(0, 10, 0), chest=S(0, 10, 0), head=S(0, -26, 0), arm_r=A((0.30, 0.40, -0.44)), arm_l=A((-0.30, 0.40, -0.44)), leg_r=L((0.18, 0.12, 0)), leg_l=L((-0.18, -0.12, 0))),
    calm(13, 'in', root=R(off=(0, 0.02, 0.0), lean=-8), torso=S(0, -6, 0), chest=S(0, -10, 0), head=S(0, 10, 0), arm_r=A((0.28, 0.34, 0.48), pole=(1, -0.2, 0)), arm_l=A((-0.28, 0.34, 0.48), pole=(-1, -0.2, 0))),
    calm(24, 'out', root=R(off=(0, 0.02, 0.0), lean=-9), torso=S(0, -6, 0), chest=S(0, -11, 0), head=S(0, 11, 0), arm_r=A((0.32, 0.30, 0.52), pole=(1, -0.2, 0)), arm_l=A((-0.32, 0.30, 0.52), pole=(-1, -0.2, 0))),
    calm(34),
], windup=8, contact=13, contact_end=14)
# fists: low, square, and already there
def guard_(t, e='inout', **o):
    g = dict(root=R(off=(0, 0, -0.18), yaw=16, lean=10, side=0), torso=S(4, 6, 0), chest=S(8, 6, 0), head=S(-24, -14, 0), arm_r=A((0.24, 0.10, -0.02), pole=(1, -0.6, -0.6)), arm_l=A((-0.12, 0.40, 0.04), pole=(-1, -0.3, -0.6)), leg_r=L((0.17, -0.26, 0), (0.5, 1, 0)), leg_l=L((-0.16, 0.28, 0), (-0.1, 1, 0)))
    g.update(o); return K(t, e, **g)
def punch_(t, s, deep=1.0):
    a, b = ('arm_r', 'arm_l') if s > 0 else ('arm_l', 'arm_r'); la, lb = ('leg_r', 'leg_l') if s > 0 else ('leg_l', 'leg_r')
    return guard_(t, 'in', root=R(off=(0, .10 * deep, -0.20 - .06 * deep), yaw=-22 * s, lean=16), torso=S(-8 * s, 8, 0), chest=S(-22 * s, 8, 0), head=S(42 * s, -22, 0), **{a: A((-s * .02, .66, .06), pole=(s, -.2, -.6), stretch=1.16), b: A((-s * .30, -.10, -.08), pole=(-s, -.8, -.3), stretch=1.0), la: L((s * .15, .30 * deep, 0)), lb: L((-s * .18, -.32 * deep, 0))})
clip('fist_one', 22, [guard_(0), guard_(5, 'out', root=R(off=(0, -0.10, -0.24), yaw=36, lean=4), chest=S(26, 2, 0), head=S(-54, -6, 0), arm_r=A((0.36, -0.24, -0.04), pole=(1, -0.8, -0.2)), arm_l=A((-0.06, 0.46, 0.02))), punch_(8, 1, 1.3), guard_(12, 'out', root=R(off=(0, .14, -0.28), yaw=-26, lean=18), torso=S(-9, 9, 0), chest=S(-24, 9, 0), head=S(48, -24, 0), arm_r=A((-0.02, .64, .04), stretch=1.12), arm_l=A((-0.32, -.12, -.08)), leg_r=L((0.15, 0.38, 0)), leg_l=L((-0.18, -0.40, 0))), guard_(22, arm_r=A((0.24, 0.10, -0.02), stretch=1.0))], windup=5, contact=8, contact_end=11)
clip('fist_rush', 50, [guard_(0), *[punch_(4 + i * 3, 1 if i % 2 == 0 else -1, .7) for i in range(11)], guard_(38.5, 'out', root=R(off=(0, -0.12, -0.26), yaw=40, lean=2), chest=S(28, 0, 0), head=S(-60, -4, 0), arm_r=A((0.38, -0.28, -0.04), pole=(1, -0.8, -0.2), stretch=1.0), arm_l=A((-0.06, 0.46, 0.02), stretch=1.0)), punch_(42, 1, 1.4), guard_(45, 'lin', root=R(off=(0, .14, -0.28), yaw=-26, lean=18), torso=S(-9, 9, 0), chest=S(-24, 9, 0), head=S(48, -24, 0), arm_r=A((-0.02, .64, .04), stretch=1.12), arm_l=A((-0.32, -.12, -.08)), leg_r=L((0.15, 0.40, 0)), leg_l=L((-0.18, -0.42, 0))), guard_(50, arm_r=A((0.24, 0.10, -0.02), stretch=1.0))], windup=4, contact=4, contact_end=43)
# drums: a wide squat, and a palm that comes round to the shoulder like a door slamming
def squat(t, e='inout', **o):
    g = dict(root=R(off=(0, 0, -0.20), yaw=0, lean=8, side=0), torso=S(0, 5, 0), chest=S(0, 5, 0), head=S(0, -14, 0), arm_r=A((0.46, 0.22, -0.12), pole=(1, -0.4, -0.1)), arm_l=A((-0.46, 0.22, -0.12), pole=(-1, -0.4, -0.1)), leg_r=L((0.25, 0.08, 0), (0.6, 1, 0)), leg_l=L((-0.25, -0.06, 0), (-0.6, 1, 0)))
    g.update(o); return K(t, e, **g)
def beat_(t, s):
    a, b = ('arm_r', 'arm_l') if s > 0 else ('arm_l', 'arm_r')
    return [squat(t - 3, 'out', chest=S(12 * s, 2, 0), head=S(-14 * s, -12, 0), **{a: A((s * .62, .12, .26), pole=(s, -.4, .1)), b: A((-s * .48, .20, -.06))}),
            squat(t, 'in', root=R(off=(0, 0, -0.25), yaw=-10 * s, lean=12), chest=S(-16 * s, 8, 0), head=S(20 * s, -20, 0), **{a: A((-s * .12, .26, .22), pole=(s, .2, -.1)), b: A((-s * .48, .16, .0))})]
clip('drum_idle', 48, [squat(0), squat(12, chest=S(4, 7, 3), head=S(-6, -14, 8)), squat(24, root=R(off=(0, 0, -0.23), lean=9)), squat(36, chest=S(-4, 7, -3), head=S(6, -14, -8)), squat(48)], loop=True)
clip('drum_one', 26, [squat(0), *beat_(9, 1), squat(26)], windup=6, contact=9, contact_end=10)
clip('drum_left', 26, [squat(0), *beat_(9, -1), squat(26)], windup=6, contact=9, contact_end=10)
clip('drum_roll', 64, [squat(0), *[k for i in range(5) for k in beat_(9 + i * 6, 1 if i % 2 == 0 else -1)],
    squat(42, 'out', root=R(off=(0, -0.04, -0.06), lean=-10), torso=S(0, -8, 0), chest=S(0, -12, 0), head=S(0, 12, 0), arm_r=A((0.44, -0.04, 0.54), pole=(1, -0.2, 0)), arm_l=A((-0.44, -0.04, 0.54), pole=(-1, -0.2, 0))),
    squat(46, 'in', root=R(off=(0, 0.04, -0.34), lean=26), torso=S(0, 14, 0), chest=S(0, 14, 0), head=S(0, -44, 0), arm_r=A((0.05, 0.30, -0.22), pole=(1, 0.2, 0.2)), arm_l=A((-0.05, 0.30, -0.22), pole=(-1, 0.2, 0.2))),
    squat(54, 'lin', root=R(off=(0, 0.04, -0.35), lean=26), torso=S(0, 14, 0), chest=S(0, 14, 0), head=S(0, -42, 0), arm_r=A((0.05, 0.30, -0.24), pole=(1, 0.2, 0.2)), arm_l=A((-0.05, 0.30, -0.24), pole=(-1, 0.2, 0.2))), squat(64)], windup=6, contact=9, contact_end=47)
# a finger to the lips; then the same hand, open, as if to close your eyes for you
clip('moon_hush', 46, [
    calm(0),
    calm(9, 'inout', root=R(off=(0, 0, -0.05), lean=3), chest=S(4, 4, 0), head=S(-8, 2, 10), arm_r=A((0.05, 0.24, 0.24), pole=(1, 0, -0.5)), arm_l=A((-0.22, 0.24, -0.20))),
    calm(16, 'lin', root=R(off=(0, 0, -0.05), lean=3), chest=S(4, 4, 0), head=S(-8, 4, 13), arm_r=A((0.05, 0.24, 0.25), pole=(1, 0, -0.5)), arm_l=A((-0.22, 0.24, -0.20))),
    calm(21, 'out', root=R(off=(0, 0.05, -0.08), yaw=-6, lean=8), chest=S(-10, 6, 0), head=S(12, -12, 6), arm_r=A((0.12, 0.62, 0.14), pole=(0.9, -0.2, -0.5), stretch=1.05), arm_l=A((-0.34, 0.06, -0.24)), leg_r=L((0.13, 0.22, 0)), leg_l=L((-0.13, -0.16, 0))),
    calm(36, 'lin', root=R(off=(0, 0.05, -0.08), yaw=-6, lean=8), chest=S(-10, 6, 0), head=S(12, -12, 8), arm_r=A((0.14, 0.60, 0.08), pole=(0.9, -0.2, -0.5), stretch=1.05), arm_l=A((-0.34, 0.06, -0.24)), leg_r=L((0.13, 0.22, 0)), leg_l=L((-0.13, -0.16, 0))),
    calm(46, arm_r=A((0.30, 0.14, -0.36), stretch=1.0)),
], windup=16, contact=21, contact_end=22)

# =================================================================== THUNDER BREATHING: still, and then somewhere else
# The blade at home at the left hip: the left hand holds the scabbard at the one offset the game draws it at (see _HL below), so blade and scabbard meet.
_ID = (-0.526, -0.809, -0.263); _IE = (-0.143, -0.222, 0.965)
def iai(t, e='inout', at=(0.02, 0.30, -0.22), out=0, d=_ID, ed=_IE, **o):
    g = dict(root=R(off=(0, -0.05, -0.34), yaw=26, lean=30, side=0), torso=S(8, 14, 0), chest=S(10, 12, 0), head=S(-42, -48, 0),
             arm_r=A(tuple(at[i] - d[i] * out for i in range(3)), pole=(0.9, 0.1, -0.5), blade=d, edge=ed), arm_l=A(tuple(at[i] + d[i] * 0.36 for i in range(3)), pole=(-0.9, -0.5, 0.1), blade=d, edge=ed),
             leg_r=L((0.17, 0.44, 0), (0.2, 1, 0)), leg_l=L((-0.20, -0.46, 0), (-0.4, 1, 0)))
    g.update(o); return K(t, e, **g)
_SD = (-0.45, -0.86, -0.24); _SL = A((-0.30, 0.02, -0.26), pole=(-0.9, -0.5, 0.1), blade=_SD, edge=(-0.12, -0.21, 0.97))          # scabbard pushed back, empty
def drawn(t, e, hand, d, ed, **o):
    g = dict(root=R(off=(0, 0.16, -0.38), yaw=-8, lean=34, side=0), torso=S(-4, 12, 0), chest=S(-6, 10, 0), head=S(12, -50, 0), arm_r=A(hand, pole=(0.7, -0.4, -0.5), blade=d, edge=ed, stretch=1.08), arm_l=_SL,
             leg_r=L((0.15, 0.70, 0), (0.1, 1, 0)), leg_l=L((-0.20, -0.64, 0), (-0.3, 1, 0)))
    g.update(o); return K(t, e, **g)
# First Form: Thunderclap and Flash. A crouch with the blade at home, a breath too long, one draw.
clip('thunder_1', 28, [
    stance(0),
    iai(4.5, 'out', root=R(off=(0, -0.06, -0.30), yaw=28, lean=26)),
    iai(8, 'inout', root=R(off=(0, -0.10, -0.42), yaw=32, lean=38), head=S(-50, -56, 0), shake=dict(amp=1.2)),
    iai(8.8, 'in', out=0.42, root=R(off=(0, 0.06, -0.40), yaw=16, lean=40), head=S(-28, -56, 0), shake=dict(amp=0.0)),
    drawn(9.8, 'lin', (0.10, 0.58, 0.02), (0.10, 0.99, 0.02), cw((0.10, 0.99))),
    drawn(11.2, 'out', (0.52, 0.30, 0.10), (0.93, 0.36, 0.08), cw((0.93, 0.36)), root=R(off=(0, 0.18, -0.40), yaw=22, lean=30), torso=S(16, 8, 0), chest=S(26, 6, 3), head=S(-58, -42, 0)),
    drawn(17, 'out3', (0.56, 0.10, 0.14), (0.80, -0.58, 0.14), cw((0.80, -0.58)), root=R(off=(0, 0.18, -0.42), yaw=28, lean=26), torso=S(20, 6, 0), chest=S(30, 4, 3), head=S(-72, -36, 0)),
    stance(28),
], windup=8, contact=9, contact_end=12, lock=14)
# and again, before the sound of the first one has arrived
clip('thunder_1b', 18, [
    iai(0, out=0.42, root=R(off=(0, 0.0, -0.36), yaw=18, lean=32)),
    iai(1.6, 'out', root=R(off=(0, -0.08, -0.44), yaw=30, lean=40), head=S(-46, -58, 0)),
    iai(2.3, 'in', out=0.42, root=R(off=(0, 0.06, -0.42), yaw=14, lean=42), head=S(-24, -58, 0)),
    drawn(3.2, 'lin', (0.10, 0.58, 0.04), (0.10, 0.99, 0.04), cw((0.10, 0.99))),
    drawn(4.6, 'out', (0.52, 0.30, 0.14), (0.93, 0.36, 0.12), cw((0.93, 0.36)), root=R(off=(0, 0.18, -0.40), yaw=22, lean=32), torso=S(16, 8, 0), chest=S(26, 6, 3), head=S(-58, -44, 0)),
    drawn(9, 'out3', (0.56, 0.12, 0.16), (0.82, -0.55, 0.16), cw((0.82, -0.55)), root=R(off=(0, 0.18, -0.41), yaw=27, lean=28), torso=S(19, 6, 0), chest=S(29, 4, 3), head=S(-70, -38, 0)),
    stance(18),
], windup=2, contact=3, contact_end=6, lock=9)
# Second Form: Rice Spirit. Five cuts in the time of one: he hardly seems to move his feet.
clip('thunder_2', 28, [
    stance(0),
    K(5, 'out', root=R(off=(0, -0.10, -0.34), yaw=26, lean=20), torso=S(16, 8, 0), chest=S(28, 6, 4), head=S(-68, -30, 0),
      arm_r=A((0.44, -0.12, 0.10), pole=(1, -0.5, 0.2), blade=(0.62, -0.76, 0.20), edge=ccw((0.62, -0.76))), arm_l=A((-0.06, 0.40, -0.12), pole=(-0.9, 0, -0.4)), **wide(1.05)),
    K(6.4, 'in', root=R(off=(0, -0.12, -0.38), yaw=30, lean=23), head=S(-74, -34, 0)),
    claw(7.6, -1, (-0.34, 0.36, 0.02), (-0.90, 0.43, 0.02), ccw((-0.90, 0.43)), 'snap'),
    claw(9.0, 1, (0.38, 0.36, 0.30), (0.62, 0.40, 0.67), (0.5, 0.2, 0.7), 'lin'),
    claw(10.4, -1, (-0.22, 0.42, -0.28), (-0.62, 0.62, -0.48), (-0.45, -0.1, -0.85), 'lin'),
    claw(11.8, 1, (0.46, 0.34, -0.06), (0.88, 0.46, -0.10), cw((0.88, 0.46)), 'lin'),
    claw(13.4, -1, (-0.30, 0.38, 0.30), (-0.68, 0.38, 0.62), (-0.4, 0.4, 0.8), 'out'),
    claw(19, -1, (-0.34, 0.30, 0.32), (-0.74, 0.14, 0.66), (-0.4, 0.4, 0.8), 'out3'),
    stance(28),
], windup=6, contact=7, contact_end=14, lock=17)
# Third Form: Thunder Swarm. Round and round the enemy, and a cut from every side of it.
clip('thunder_3', 42, [
    stance(0),
    surge(3.5, 1, (0.42, -0.02, 0.18), (0.70, -0.60, 0.38), (0.3, 0.8, 0.4), 'out'),
    surge(6.5, -1, (-0.32, 0.38, 0.04), (-0.90, 0.43, 0.05), ccw((-0.90, 0.43))),
    surge(9.5, 1, (0.44, 0.32, 0.26), (0.76, 0.40, 0.51), cw((0.76, 0.40))),
    surge(12.5, -1, (-0.26, 0.42, -0.22), (-0.76, 0.56, -0.33), ccw((-0.76, 0.56))),
    surge(15.5, 1, (0.46, 0.32, 0.02), (0.90, 0.43, 0.02), cw((0.90, 0.43))),
    surge(18.5, -1, (-0.28, 0.38, 0.28), (-0.70, 0.40, 0.59), ccw((-0.70, 0.40))),
    surge(21.5, 1, (0.42, 0.36, -0.20), (0.80, 0.50, -0.33), cw((0.80, 0.50))),
    surge(24.5, -1, (-0.32, 0.36, 0.06), (-0.90, 0.42, 0.10), ccw((-0.90, 0.42))),
    K(28, 'out', root=R(off=(0, -0.10, -0.30), yaw=-20, lean=14), torso=S(-16, 6, 0), chest=S(-26, 4, 0), head=S(58, -24, 0),
      arm_r=A((-0.32, 0.12, -0.04), pole=(0.8, 0.6, -0.3), blade=(-0.70, -0.70, 0.10), edge=(0.7, -0.7, 0)), arm_l=A((-0.36, 0.0, -0.18), pole=PL), **wide(1.0)),
    K(30.4, 'snap', root=R(off=(0, 0.12, -0.36), yaw=22, lean=24), torso=S(18, 8, 0), chest=S(28, 8, 3), head=S(-62, -34, 0),
      arm_r=A((0.52, 0.32, 0.10), pole=(0.3, -0.8, -0.5), blade=(0.92, 0.38, 0.08), edge=cw((0.92, 0.38)), stretch=1.06), arm_l=A((-0.44, -0.12, 0.0), pole=(-0.6, -0.8, 0)), leg_r=L((0.18, 0.60, 0)), leg_l=L((-0.20, -0.52, 0))),
    K(35, 'out3', arm_r=A((0.56, 0.12, 0.12), blade=(0.82, -0.56, 0.12), edge=cw((0.82, -0.56)), stretch=1.0)),
    stance(42),
], windup=3, contact=5, contact_end=31, lock=33)
# Fourth Form: Distant Thunder. The blade goes up to fetch it and comes down to let it go. The enemy does not have to be near.
clip('thunder_4', 36, [
    stance(0),
    K(6, 'out', root=R(off=(0, -0.05, -0.02), yaw=4, lean=-8), torso=S(4, -8, 0), chest=S(8, -12, 0), head=S(-12, -8, 0),
      arm_r=A((0.12, 0.14, 0.68), pole=(1, 0.2, 0), blade=(0.0, 0.10, 0.99), edge=(0, 0.99, -0.10)), arm_l=A('hilt', pole=(-1, 0.2, 0)), **wide(0.85)),
    K(10, 'lin', root=R(off=(0, -0.07, 0.0), yaw=6, lean=-11), arm_r=A((0.12, 0.10, 0.70), blade=(0.0, -0.10, 0.99), edge=(0, 0.99, 0.10)), shake=dict(amp=1.4)),
    K(12, 'in3', root=R(off=(0, 0.10, -0.42), yaw=0, lean=30), torso=S(0, 14, 0), chest=S(0, 13, 0), head=S(0, -48, 0),
      arm_r=A((0.03, 0.50, -0.26), pole=PR, blade=(0.0, 0.90, -0.44), edge=(0, -0.44, -0.90)), leg_r=L((0.20, 0.62, 0), (0.2, 1, 0)), leg_l=L((-0.22, -0.50, 0)), shake=dict(amp=0.0)),
    K(22, 'lin', root=R(off=(0, 0.10, -0.44)), arm_r=A((0.03, 0.49, -0.29)), shake=dict(amp=1.8)),
    K(25, 'inout', shake=dict(amp=0.0)),
    stance(36),
], windup=10, contact=11, contact_end=22, lock=23)
# Fifth Form: Heat Lightning. Straight up, off the ground, and it does not stop at the end of the blade.
clip('thunder_5', 30, [
    stance(0),
    K(5, 'out', root=R(off=(0, -0.08, -0.42), yaw=16, lean=32), torso=S(8, 14, 0), chest=S(14, 12, 0), head=S(-36, -46, 0),
      arm_r=A((0.24, 0.04, -0.52), pole=(0.9, -0.6, 0.1), blade=(0.12, -0.93, -0.34), edge=(0, 0.34, -0.93)), arm_l=A((0.06, 0.10, -0.44), pole=(-0.7, 0.3, -0.6)), **wide(1.1)),
    K(7, 'in', root=R(off=(0, -0.08, -0.48), yaw=17, lean=36), head=S(-38, -52, 0)),
    K(8.6, 'snap', root=R(off=(0, 0.08, 0.04), yaw=0, lean=-6), torso=S(0, -8, 0), chest=S(-4, -12, 0), head=S(4, 14, 0),
      arm_r=A((0.10, 0.42, 0.36), pole=(0.9, -0.2, -0.4), blade=(0.02, 0.62, 0.78), edge=(0, -0.78, 0.62), stretch=1.12), arm_l=A((-0.44, -0.10, -0.10), pole=(-0.6, -0.8, 0)),
      leg_r=L((0.13, 0.20, 0.30), (0.1, 1, 0.3), 1), leg_l=L((-0.14, -0.28, 0.06), (-0.2, 1, 0), 1)),
    K(11, 'out', root=R(off=(0, 0.06, 0.10), yaw=-6, lean=-14), chest=S(-8, -16, 0), head=S(10, 24, 0), arm_r=A((0.16, 0.10, 0.70), blade=(0.05, -0.12, 0.99), edge=(0, -0.99, -0.12), stretch=1.06)),
    K(16, 'inout', root=R(off=(0, 0.02, 0.02), lean=-8), arm_r=A((0.20, 0.06, 0.66), blade=(0.08, -0.30, 0.95), edge=(0, -0.95, -0.30), stretch=1.0)),
    K(20, 'in', root=R(off=(0, 0.02, -0.26), yaw=0, lean=10), torso=S(0, 6, 0), chest=S(0, 6, 0), head=S(0, -16, 0), arm_r=A((0.30, 0.30, 0.06), pole=PR, blade=(0.24, 0.90, 0.36), edge=(0, 0.36, -0.9)), leg_r=L((0.16, 0.20, 0), (0.1, 1, 0), 0), leg_l=L((-0.17, -0.22, 0), (-0.25, 1, 0), 0)),
    stance(30),
], windup=7, contact=8, contact_end=11, lock=18)
# Sixth Form: Rumble and Flash. It is gathered on one knee, scattered in the air, and nailed to the ground.
def bolt(t, yaw, s, hand, d, e):
    return K(t, 'lin', root=R(off=(0, 0, 0.16), yaw=yaw, lean=14, side=s * 6), torso=S(s * 16, 4, 0), chest=S(s * 26, 2, s * 5), head=S(-s * 36, -20, 0), arm_r=A(hand, pole=(0.7, -0.4, -0.4), blade=d, edge=e, stretch=1.06), arm_l=A((-0.42, 0.0 - s * .1, 0.12), pole=(-0.7, -0.7, 0)),
             leg_r=L((0.15, 0.12, 0.26), (0.2, 1, 0.2), 1), leg_l=L((-0.16, -0.20, 0.10), (-0.2, 1, 0), 1))
clip('thunder_6', 60, [
    stance(0),
    K(6, 'out', root=R(off=(0, -0.04, -0.46), yaw=8, lean=18), torso=S(4, 10, 0), chest=S(6, 10, 0), head=S(-14, -10, 0),
      arm_r=A((0.10, 0.34, 0.02), pole=(0.9, -0.2, -0.6), blade=(0.0, 0.06, 1.0), edge=(0, 1.0, -0.06)), arm_l=A('hilt', pole=PL), leg_r=L((0.18, 0.34, 0), (0.25, 1, 0)), leg_l=L((-0.17, -0.40, 0.03), (-0.1, 1, -0.6))),
    K(13, 'inout', root=R(off=(0, -0.05, -0.50), lean=22), head=S(-14, 2, 0), arm_r=A((0.10, 0.32, 0.0)), shake=dict(amp=2.0)),
    K(15.5, 'snap', root=R(off=(0, 0, 0.14), yaw=20, lean=-4), torso=S(10, -8, 0), chest=S(20, -10, 0), head=S(-30, -10, 0), arm_r=A((0.44, -0.04, 0.42), pole=(1, -0.2, 0.2), blade=(0.62, -0.50, 0.60), edge=(0.4, 0.6, 0.6)), arm_l=A((-0.30, 0.30, 0.10), pole=(-0.8, 0, -0.3)),
      leg_r=L((0.15, 0.10, 0.30), (0.2, 1, 0.3), 1), leg_l=L((-0.16, -0.24, 0.12), (-0.2, 1, 0), 1), shake=dict(amp=0.0)),
    bolt(18, 70, -1, (-0.32, 0.34, 0.04), (-0.90, 0.43, 0.02), ccw((-0.90, 0.43))), bolt(20.5, 170, 1, (0.46, 0.30, 0.24), (0.80, 0.38, 0.46), cw((0.80, 0.38))), bolt(23, 270, -1, (-0.26, 0.40, -0.20), (-0.74, 0.58, -0.34), ccw((-0.74, 0.58))), bolt(25.5, 360, 1, (0.46, 0.32, 0.04), (0.90, 0.43, 0.06), cw((0.90, 0.43))),
    K(29.5, 'out', root=R(off=(0, 0, 0.20), yaw=360, lean=-12, side=0), torso=S(0, -10, 0), chest=S(0, -16, 0), head=S(0, -14, 0), arm_r=A((0.10, 0.02, 0.68), pole=(1, 0.2, 0), blade=(0.0, 0.20, 0.98), edge=(0, 0.98, -0.20), stretch=1.0), arm_l=A('hilt', pole=(-1, 0.2, 0)), leg_r=L((0.16, 0.06, 0.34), None, 1), leg_l=L((-0.16, -0.30, 0.20), None, 1)),
    K(31.5, 'lin', root=R(off=(0, 0, 0.22), lean=-15), arm_r=A((0.10, 0.0, 0.70), blade=(0.0, 0.05, 1.0), edge=(0, 1.0, -0.05))),
    K(34, 'in3', root=R(off=(0, 0.02, -0.56), yaw=360, lean=30), torso=S(0, 16, 0), chest=S(0, 16, 0), head=S(0, -30, 0), arm_r=A((0.04, 0.44, -0.22), pole=(0.9, -0.2, -0.4), blade=(0.0, 0.22, -0.98), edge=(0, 0.98, 0.22)), arm_l=A('hilt', pole=(-0.9, -0.2, -0.4)),
      leg_r=L((0.20, 0.36, 0), (0.3, 1, 0), 0), leg_l=L((-0.18, -0.42, 0.03), (-0.1, 1, -0.6), 0)),
    K(46, 'lin', root=R(off=(0, 0.02, -0.57)), arm_r=A((0.04, 0.44, -0.24)), shake=dict(amp=1.6)),
    K(49, 'inout', shake=dict(amp=0.0)),
    stance(60, root=R(off=(0, 0, -0.05), yaw=360, lean=0, side=0)),
], windup=14, contact=16, contact_end=44, lock=48)
# =================================================================== INSECT BREATHING: nothing but the point
def _unit(v): l = sum(c * c for c in v) ** .5; return tuple(c / l for c in v)
def stab(t, x, z, out, e='lin', at=(0, 0), **o):
    """One thrust toward (x aside, z up), out: 1 at full reach, 0 drawn back to the shoulder."""
    d = _unit((x * .5, 1, z * .55)); far = (0.05 + x * .16, 0.60, 0.10 + z * .18); near = (0.30 + x * .06, 0.02, 0.16 + z * .08)
    k = out * 1.0; h = tuple(near[i] + (far[i] - near[i]) * k for i in range(3)); s = 1 if out < .5 else -1
    g = dict(root=R(off=(0, .04 * out, -.18), yaw=s * 15, lean=12 + 8 * out), torso=S(s * 10, 6, 0), chest=S(s * 20, 5, 0), head=S(-s * 42, -20, 0), arm_r=A(h, pole=(.85, -.3, -.4), blade=d, edge=(.12, .1, -.98), stretch=1 + .06 * out),
             arm_l=A((-.36, -.02 - .22 * out, .10), pole=(-.7, -.7, 0)), **wide(.95))
    g.update(o); return K(t, e, **g)
def flit(t, x, z, out, e='lin', yaw=0, **o):
    """The same in the air, looking down on it."""
    s = 1 if out < .5 else -1
    return stab(t, x, z - 1.0, out, e, root=R(off=(0, 0, .14), yaw=yaw + s * 12, lean=34, side=x * 9), head=S(-s * 38, -34, 0), leg_r=L((.12, -.12, .30), (.15, 1, .2), 1), leg_l=L((-.13, -.40, .22), (-.15, 1, 0), 1), **o)
# Dance of the Butterfly: Caprice. Up, and then it seems to settle on them, five times.
clip('insect_1', 36, [
    stance(0),
    K(4.5, 'out', root=R(off=(0, -.02, -.34), yaw=20, lean=22), torso=S(10, 8, 0), chest=S(18, 6, 0), head=S(-46, -34, 0), arm_r=A((.32, -.12, .02), pole=(.9, -.5, .2), blade=_unit((-.1, .95, -.2)), edge=(.1, -.2, -.97)), arm_l=A((-.30, .20, -.10), pole=PL), **wide(.7)),
    flit(8, 0, .4, 0, 'out', arm_l=A((-.50, -.05, .34), pole=(-.6, -.7, .2))),
    flit(10, -.3, .2, 0, 'inout'), flit(11, -.5, .1, 1, 'snap'), flit(12.2, .4, .2, 0), flit(13, .6, 0, 1, 'snap'), flit(14.2, -.1, 0, 0), flit(15, -.1, -.4, 1, 'snap'), flit(16.2, -.6, .2, 0), flit(17, -.8, -.1, 1, 'snap'), flit(18.2, .3, .2, 0), flit(19, .1, .2, 1, 'snap'),
    K(23.5, 'inout', root=R(off=(0, .04, -.34), yaw=-14, lean=24), torso=S(-10, 8, 0), chest=S(-18, 6, 0), head=S(40, -32, 0), arm_r=A((.14, .52, -.12), pole=PR, blade=_unit((.1, .9, -.36)), edge=(.1, -.36, -.9)), arm_l=A((-.46, -.24, .14), pole=(-.6, -.8, 0)), leg_r=L((.17, .44, 0), (.2, 1, 0), 0), leg_l=L((-.18, -.44, 0), (-.25, 1, 0), 0)),
    stance(36),
], windup=6, contact=10, contact_end=20, lock=26)
# Dance of the Bee Sting: True Flutter. One stab, and the whole of him is behind it.
clip('insect_2', 26, [
    stance(0),
    K(5, 'out', root=R(off=(0, -.16, -.32), yaw=36, lean=14), torso=S(18, 6, 0), chest=S(30, 2, 0), head=S(-82, -18, 0), arm_r=A((.30, -.30, .12), pole=(.9, -.4, .3), blade=(-.10, .995, -.02), edge=(.1, 0, -.99)), arm_l=A((.0, .54, .12), pole=(-.8, 0, -.6)), leg_r=L((.17, .14, 0)), leg_l=L((-.18, -.52, 0), (-.4, 1, 0))),
    K(6.6, 'in', root=R(off=(0, -.18, -.36), yaw=38, lean=17), shake=dict(amp=.8)),
    K(7.6, 'snap', root=R(off=(0, .20, -.38), yaw=-26, lean=36), torso=S(-16, 10, 0), chest=S(-30, 8, 0), head=S(68, -42, 0), arm_r=A((.03, .64, .12), pole=(.7, -.2, -.6), blade=(.02, 1.0, .02), edge=(.1, 0, -.99), stretch=1.12), arm_l=A((-.36, -.46, .10), pole=(-.5, -.8, .1)), leg_r=L((.13, .76, 0), (.1, 1, 0)), leg_l=L((-.16, -.70, 0), (-.2, 1, 0)), shake=dict(amp=0)),
    K(14, 'out3', root=R(off=(0, .20, -.40), yaw=-24, lean=34), arm_r=A((.03, .62, .10), stretch=1.08)),
    stance(26),
], windup=5, contact=7, contact_end=11, lock=15)
# Dance of the Dragonfly: Compound Eye Hexagon. Six corners, one breath.
_HX = [(math.sin(math.radians(a)), math.cos(math.radians(a))) for a in (0, 120, 240, 60, 180, 300)]
clip('insect_3', 36, [
    stance(0),
    K(6, 'out', root=R(off=(0, -.12, -.24), yaw=28, lean=8), torso=S(14, 2, 0), chest=S(24, 0, 0), head=S(-64, -8, 0), arm_r=A((.32, -.16, .30), pole=(.95, -.1, .3), blade=_unit((-.14, .98, .06)), edge=(.1, .06, -.99)), arm_l=A((-.06, .46, .20), pole=(-.9, 0, -.4)), **wide(1.05)),
    stab(7.2, *_HX[0], 0, 'in'),
    *[q for i, (x, z) in enumerate(_HX) for q in (stab(8 + i * 1.6, x, z, 1, 'snap'), *([stab(8.9 + i * 1.6, *_HX[i + 1], .1)] if i < 5 else []))],
    stab(21, *_HX[5], .92, 'out3'),
    stance(36),
], windup=6, contact=8, contact_end=17, lock=24)
# Dance of the Centipede: Hundred-Legged Zigzag. The bridge shakes under it, and then it comes up from below.
def skit(t, s, **o): return K(t, 'inout', root=R(off=(s * .06, 0, -.36), yaw=s * 22, lean=38, side=-s * 12), torso=S(s * 8, 10, 0), chest=S(s * 12, 8, 0), head=S(-s * 38, -58, 0), arm_r=A((.40, -.26, -.10), pole=(.8, -.5, .4), blade=_unit((.10, -.95, -.10)), edge=(0, .1, -.99)), arm_l=A((-.40, .10, -.24), pole=(-.8, -.4, .2)),
             leg_r=L((.18, .50 if s < 0 else -.44, 0 if s < 0 else .06), (.3, 1, 0)), leg_l=L((-.18, -.44 if s < 0 else .50, .06 if s < 0 else 0), (-.3, 1, 0)))
clip('insect_4', 48, [
    stance(0), *[skit(4 + i * 3, 1 if i % 2 == 0 else -1) for i in range(7)],
    K(25, 'out', root=R(off=(0, -.10, -.52), yaw=30, lean=40), torso=S(14, 14, 0), chest=S(24, 10, 0), head=S(-62, -52, 0), arm_r=A((.32, -.18, -.24), pole=(.9, -.4, .3), blade=_unit((-.06, .96, .22)), edge=(.1, .22, -.96)), arm_l=A((-.02, .42, -.20), pole=(-.8, 0, -.5)), **wide(1.15)),
    K(26.4, 'in', shake=dict(amp=1.0)),
    K(27.6, 'snap', root=R(off=(0, .20, -.14), yaw=-24, lean=10), torso=S(-14, -4, 0), chest=S(-28, -8, 0), head=S(62, 2, 0), arm_r=A((.05, .54, .40), pole=(.7, -.2, -.6), blade=_unit((.02, .84, .54)), edge=(.1, .53, -.83), stretch=1.12), arm_l=A((-.40, -.40, .0), pole=(-.5, -.8, .1)), leg_r=L((.14, .62, 0), (.1, 1, 0)), leg_l=L((-.17, -.58, 0), (-.2, 1, 0)), shake=dict(amp=0)),
    K(34, 'out3', root=R(off=(0, .20, -.16)), arm_r=A((.05, .52, .38), stretch=1.06)),
    stance(48),
], windup=3, contact=6, contact_end=30, lock=37)

# =================================================================== SERPENT BREATHING: the blade is never where the arm says it is
def slip(t, s, hand, d, e, ease='inout', low=.30, **o):
    """Low and sidelong, the trunk leaning into the bend, the wrist a beat behind."""
    g = dict(root=R(off=(s * .07, 0, -low), yaw=s * 24, lean=26, side=-s * 13), torso=S(s * 14, 10, s * 5), chest=S(s * 22, 8, s * 6), head=S(-s * 58, -42, 0), arm_r=A(hand, pole=(.7, -.2, -.6), blade=d, edge=e), arm_l=A((-.40, .10 - s * .16, -.02), pole=(-.6, -.7, -.2)),
             leg_r=L((.17, .46 if s < 0 else -.36, 0 if s < 0 else .05), (.25, 1, 0)), leg_l=L((-.17, -.42 if s < 0 else .44, .05 if s < 0 else 0), (-.3, 1, 0)))
    g.update(o); return K(t, ease, **g)
# First Form: Winding Serpent Slash. Bend, bend, bend, and out of the last bend one level cut.
clip('serpent_1', 32, [
    stance(0),
    slip(3, 1, (.42, -.10, -.02), (.74, -.64, -.20), (.4, .7, .3), 'out'), slip(6, -1, (.34, -.14, -.10), (.50, -.84, -.22), (.3, .8, .2)), slip(9, 1, (.46, -.06, -.04), (.80, -.56, -.20), (.4, .7, .3)),
    slip(12, 1, (.46, -.20, .06), (.70, -.70, .10), ccw((.70, -.70)), low=.38, root=R(off=(.06, -.06, -.38), yaw=42, lean=22, side=-9), chest=S(36, 6, 6), head=S(-88, -34, 0)),
    K(13.6, 'in', root=R(off=(.02, .06, -.36), yaw=14, lean=24), torso=S(6, 10, 0), chest=S(10, 10, 0), head=S(-28, -40, 0), arm_r=A((.26, .52, .02), pole=(.8, -.2, -.6), blade=_unit((.30, .95, .02)), edge=ccw((.30, .95))), arm_l=A((-.42, .06, .04), pole=(-.6, -.7, 0)), leg_r=L((.18, .60, 0)), leg_l=L((-.20, -.50, 0))),
    K(15, 'out', root=R(off=(-.02, .10, -.34), yaw=-26, lean=22), torso=S(-18, 8, 0), chest=S(-32, 6, -3), head=S(74, -34, 0), arm_r=A((-.34, .34, .06), pole=(.6, .3, -.7), blade=_unit((-.92, .38, .06)), edge=ccw((-.92, .38)), stretch=1.06)),
    K(21, 'out3', arm_r=A((-.38, .20, .08), blade=_unit((-.98, .02, .10)), edge=ccw((-.98, .02)), stretch=1.0), root=R(off=(-.02, .10, -.35), yaw=-30, lean=21)),
    stance(32),
], windup=12, contact=13, contact_end=17, lock=20)
# Second Form: Venom Fangs of the Narrow Head. It is behind them before it has started.
clip('serpent_2', 30, [
    stance(0),
    K(3.6, 'out', root=R(off=(0, -.06, -.44), yaw=28, lean=30, side=-8), torso=S(12, 12, 0), chest=S(20, 10, 0), head=S(-58, -48, 0), arm_r=A((.36, -.24, .02), pole=(.9, -.5, .3), blade=_unit((.10, -.98, .08)), edge=(.2, .1, -.97)), arm_l=A((-.20, .36, -.16), pole=(-.8, -.1, -.5)), **wide(1.15)),
    slip(6, 1, (.40, -.24, -.02), (.40, -.91, .06), (.3, .2, -.9), 'lin', low=.40), slip(8.5, 1, (.44, -.12, .10), (.66, -.73, .16), ccw((.66, -.73)), 'lin', low=.36, root=R(off=(.06, 0, -.36), yaw=52, lean=24, side=-16)),
    K(10.2, 'snap', root=R(off=(0, .06, -.10), yaw=-18, lean=12), torso=S(-14, 2, 0), chest=S(-26, 0, -2), head=S(58, -10, 0), arm_r=A((-.20, .46, .40), pole=(.7, .1, -.5), blade=_unit((-.80, .56, .20)), edge=ccw((-.80, .56)), stretch=1.08), arm_l=A((-.42, -.16, .10), pole=(-.6, -.8, 0)), leg_r=L((.16, .46, 0)), leg_l=L((-.18, -.46, 0))),
    K(12, 'out', root=R(off=(0, .06, -.12), yaw=-34, lean=10), chest=S(-36, 0, -3), head=S(84, -8, 0), arm_r=A((-.42, .20, .38), blade=_unit((-.98, -.05, .16)), edge=ccw((-.98, -.05)), stretch=1.03)),
    K(17, 'out3', arm_r=A((-.44, .10, .34), blade=_unit((-.93, -.36, .10)), edge=ccw((-.93, -.36)), stretch=1.0)),
    stance(30),
], windup=4, contact=9, contact_end=13, lock=19)
# Third Form: Coil Choke. Round it, and round it, and every time the ring is smaller.
clip('serpent_3', 48, [
    stance(0),
    slip(3.5, 1, (.44, -.04, .16), (.76, -.58, .30), (.3, .8, .4), 'out'),
    slip(7.5, -1, (-.30, .40, .02), (-.86, .51, .04), ccw((-.86, .51))), slip(11.5, 1, (.46, .30, .22), (.82, .42, .40), cw((.82, .42))), slip(15.5, -1, (-.26, .42, -.20), (-.78, .55, -.30), ccw((-.78, .55))), slip(19.5, 1, (.46, .32, .0), (.90, .43, .0), cw((.90, .43))),
    slip(23.5, -1, (-.30, .38, .26), (-.74, .40, .54), ccw((-.74, .40))), slip(27, 1, (.48, .24, .14), (.88, .32, .34), cw((.88, .32))),
    # and the pull
    K(30, 'in', root=R(off=(0, -.02, -.36), yaw=22, lean=16), torso=S(12, 6, 0), chest=S(20, 4, 0), head=S(-52, -26, 0), arm_r=A((.40, .40, .10), pole=(.8, -.3, -.5), blade=_unit((.76, .64, .10)), edge=ccw((.76, .64))), arm_l=A('hilt', pole=PL), **wide(1.1)),
    K(32, 'snap', root=R(off=(0, -.14, -.46), yaw=-30, lean=4), torso=S(-16, -2, 0), chest=S(-28, -6, 0), head=S(74, 2, 0), arm_r=A((-.22, .02, -.02), pole=(.8, .4, -.4), blade=_unit((-.62, .78, .06)), edge=ccw((-.62, .78))), arm_l=A('hilt', pole=PL), leg_r=L((.22, .30, 0), (.4, 1, 0)), leg_l=L((-.24, -.46, 0), (-.4, 1, 0))),
    K(38, 'out3', root=R(off=(0, -.16, -.48), yaw=-32, lean=3)),
    stance(48),
], windup=3, contact=6, contact_end=33, lock=37)
# Fourth Form: Twin-Headed Reptile. One leap, two heads: they do not come from the same side.
clip('serpent_4', 36, [
    stance(0),
    K(4.5, 'out', root=R(off=(0, -.04, -.44), yaw=0, lean=30), torso=S(0, 12, 0), chest=S(0, 10, 0), head=S(0, -46, 0), arm_r=A((.42, -.22, .0), pole=(.9, -.5, .3), blade=_unit((.40, -.90, .14)), edge=(.2, .2, -.95)), arm_l=A((-.40, .22, -.16), pole=(-.8, -.4, 0)), **wide(1.1)),
    K(8, 'inout', root=R(off=(0, 0, .16), yaw=26, lean=10, side=-10), torso=S(14, 0, 0), chest=S(26, -2, 4), head=S(-66, -8, 0), arm_r=A((.44, -.04, .40), pole=(1, -.1, .2), blade=_unit((.66, -.58, .48)), edge=(.4, .7, .4)), arm_l=A((-.34, .26, .10), pole=(-.8, -.3, 0)), leg_r=L((.14, .16, .34), (.2, 1, .3), 1), leg_l=L((-.15, -.36, .16), (-.2, 1, 0), 1)),
    K(10.4, 'snap', root=R(off=(0, 0, .12), yaw=-16, lean=22, side=8), torso=S(-12, 8, 0), chest=S(-22, 6, -4), head=S(48, -30, 0), arm_r=A((-.26, .40, .08), pole=(.7, .2, -.6), blade=_unit((-.84, .50, -.18)), edge=_unit((-.5, -.84, -.2)), stretch=1.05), arm_l=A((-.44, -.10, .20), pole=(-.6, -.8, 0)), leg_r=L((.14, .34, .16), (.2, 1, .2), 1), leg_l=L((-.15, -.46, .18), (-.2, 1, 0), 1)),
    K(12.6, 'inout', root=R(off=(0, .02, -.20), yaw=-26, lean=20, side=0), arm_r=A((-.40, .10, .34), blade=_unit((-.88, -.16, .44)), edge=(.4, .3, .86), stretch=1.0), leg_r=L((.18, .52, 0), (.2, 1, 0), 0), leg_l=L((-.20, -.46, 0), (-.3, 1, 0), 0)),
    K(15, 'snap', root=R(off=(0, .12, -.38), yaw=24, lean=26), torso=S(16, 10, 0), chest=S(28, 8, 3), head=S(-64, -40, 0), arm_r=A((.46, .32, .04), pole=(.3, -.7, -.6), blade=_unit((.88, .46, -.12)), edge=_unit((.46, -.88, -.1)), stretch=1.06), arm_l=A((-.42, -.16, .04), pole=(-.6, -.8, 0))),
    K(21, 'out3', root=R(off=(0, .12, -.40), yaw=30, lean=23), arm_r=A((.54, .08, .08), blade=_unit((.86, -.50, .06)), edge=cw((.86, -.50)), stretch=1.0)),
    stance(36),
], windup=5, contact=9, contact_end=17, lock=24)
# Fifth Form: Slithering Serpent. Between them, all of them, and the cut comes out the other side.
_SL = [(1, (.46, .26, .10), (.86, .46, .22)), (-1, (-.28, .40, -.12), (-.82, .55, -.16)), (1, (.44, .30, .26), (.74, .42, .53)), (-1, (-.30, .38, .18), (-.80, .44, .40)), (1, (.46, .32, -.12), (.84, .50, -.20)), (-1, (-.30, .38, .02), (-.90, .43, .04))]
clip('serpent_5', 60, [
    stance(0), slip(3, 1, (.42, -.12, .10), (.70, -.68, .20), (.3, .8, .4), 'out', low=.36),
    *[slip(7 + i * 5.6, s, h, _unit(d), ccw(d) if s < 0 else cw(d), low=.36) for i, (s, h, d) in enumerate(_SL)],
    K(39, 'out', root=R(off=(0, -.06, -.46), yaw=-34, lean=24), torso=S(-16, 8, 0), chest=S(-30, 6, 0), head=S(78, -36, 0), arm_r=A((-.34, .10, -.06), pole=(.8, .5, -.3), blade=_unit((-.86, -.50, .06)), edge=_unit((.5, -.86, 0))), arm_l=A((-.42, .02, -.16), pole=PL), **wide(1.15)),
    K(42, 'snap', root=R(off=(0, .08, -.34), yaw=26, lean=18), torso=S(18, 6, 0), chest=S(32, 6, 3), head=S(-74, -28, 0), arm_r=A((.52, .30, .16), pole=(.3, -.7, -.6), blade=_unit((.94, .30, .16)), edge=cw((.94, .30)), stretch=1.07), arm_l=A((-.46, -.14, .06), pole=(-.6, -.8, 0)), leg_r=L((.20, .58, 0)), leg_l=L((-.22, -.50, 0))),
    K(48, 'out3', root=R(off=(0, .08, -.36), yaw=36, lean=16), arm_r=A((.54, .04, .18), blade=_unit((.84, -.52, .14)), edge=cw((.84, -.52)), stretch=1.0)),
    stance(60),
], windup=3, contact=6, contact_end=44, lock=47)

# =================================================================== TRAINING
# Meditation: legs folded, hands resting one in the other, the whole body rising and settling with one long breath. 140 ticks a breath: in for 60, held for 15, out.
def lotus(t, b, e='inout'):
    return K(t, e, root=R(off=(0, -.02, -.60 + .010 * b), yaw=0, lean=0, side=0), torso=S(0, 3 - 4 * b, 0), chest=S(0, 5 - 9 * b, 0), head=S(0, 13 - 7 * b, 0),
             arm_r=A((.085, .235, -.315 + .012 * b), pole=(1, -.35, -.35), blade=(-.92, .36, -.05), edge=(0, .1, -1)), arm_l=A((-.085, .250, -.300 + .012 * b), pole=(-1, -.35, -.35)),
             leg_r=L((-.12, .235, .055), (1, .42, .06), 0), leg_l=L((.13, .330, .055), (-1, .42, .06), 0))
clip('meditate', 140, [lotus(0, 0), lotus(60, 1), lotus(75, 1, 'lin'), lotus(140, 0)], lock=140)
clip('train_end', 12, [stance(0), stance(12)], lock=2)
# The gourd: held to the mouth with both hands. Lungs full, then everything into it: the belly goes in, the shoulders come up, the back bows.
def gourd(t, b, w=0, e='inout'):
    return K(t, e, root=R(off=(0, 0, -.11 - .02 * b), yaw=0, lean=-3 + 9 * b, side=w), torso=S(0, -5 + 13 * b, 0), chest=S(0, -9 + 16 * b, w), head=S(0, 2 - 14 * b, -w),
             arm_r=A((.075, .335, .125 - .02 * b), pole=(1, .0, -.35), blade=_unit((-.10, -.40, .90)), edge=(1, 0, .1)), arm_l=A((-.06, .47, -.20 - .03 * b), pole=(-1, .1, -.3)), **wide(.85))
clip('gourd_blow', 40, [gourd(0, .55), gourd(7, .0), gourd(13, .85, 0, 'out'), gourd(17, .95, 1.2, 'lin'), gourd(21, .9, -1.2, 'lin'), gourd(25, .97, 1.2, 'lin'), gourd(30, .88, -1, 'lin'), gourd(40, .55)], lock=40)
clip('gourd_burst', 26, [
    gourd(0, .9),
    K(3, 'snap', root=R(off=(0, -.06, -.10), lean=-12), torso=S(0, -10, 0), chest=S(0, -14, 0), head=S(0, -12, 0), arm_r=A((.52, .26, .22), pole=(.8, -.6, -.2), blade=(.8, .2, .5)), arm_l=A((-.54, .24, .16), pole=(-.8, -.6, -.2))),
    K(12, 'out3', root=R(off=(0, -.05, -.10), lean=-7), arm_r=A((.46, .16, -.08), pole=PR), arm_l=A((-.46, .14, -.10), pole=PL), chest=S(0, -5, 0), head=S(0, -4, 0)),
    stance(26),
], lock=16)
# The boulder: sword overhead, feet planted, breathing until the arms want to come down by themselves.
def poised(t, b, e='inout'):
    return K(t, e, root=R(off=(0, -.02, -.17 - .015 * b), yaw=0, lean=-3 - 2 * b, side=0), torso=S(0, -5 - 3 * b, 0), chest=S(0, -8 - 5 * b, 0), head=S(0, 8 + 4 * b, 0),
             arm_r=A((.07, .06, .56 + .020 * b), pole=(1, .25, .0), blade=_unit((.03, -.72 - .05 * b, .66)), edge=(0, .66, .72)), arm_l=A('hilt', pole=(-1, .25, .0)),
             leg_r=L((.24, .30, 0), (.35, 1, 0), 0), leg_l=L((-.26, -.30, 0), (-.45, 1, 0), 0))
clip('boulder_ready', 44, [poised(0, 0), poised(20, 1), poised(24, 1, 'lin'), poised(44, 0)], lock=44)
def fell(t, d, e): return K(t, e, root=R(off=(0, .07 + .05 * d, -.34 - .10 * d), yaw=0, lean=20 + 7 * d), torso=S(0, 14 + 4 * d, 0), chest=S(0, 14 + 5 * d, 0), head=S(0, -38 - 8 * d, 0),
             arm_r=A((.03, .49, -.16 - .16 * d), pole=PR, blade=_unit((.0, .93, -.22 - .42 * d)), edge=(0, -.36, -.93)), arm_l=A('hilt', pole=PL), leg_r=L((.22, .48, 0)), leg_l=L((-.26, -.40, 0)))
clip('boulder_cut', 24, [poised(0, 0), poised(2.5, 1.3, 'out'), fell(5, 0, 'snap'), fell(6.5, -.12, 'out'), fell(12, .0, 'out3'), poised(24, 0)], lock=24)
clip('boulder_split', 44, [poised(0, 0), poised(3, 1.7, 'out'), fell(5.4, 1, 'snap'), fell(20, 1.06, 'out3'),
    K(31, 'inout', root=R(off=(0, .03, -.12), lean=4), torso=S(0, 4, 0), chest=S(10, 2, 0), head=S(-6, -6, 0), arm_r=A((.40, .16, -.20), pole=PR, blade=_unit((.42, .62, -.66)), edge=(.5, -.5, -.3)), arm_l=A((-.36, .04, -.26), pole=PL)), stance(44)], lock=34)

# =================================================================== FIRST PERSON
# Seen from the player's own eye: 0.556 above the chest joint, looking along +Y. Only arms and blade are drawn, hips always face forward.
# At rest the blade stands to the right of the crosshair with its flat turned to the eye, so it is seen and the enemy is too.
EDGE = (-0.62, 0.42, -0.62)

# =================================================================== THE CORPS: ready, one step at a time, and the two cuts everybody is taught first
def ready_(t, e='inout', **o):
    g = dict(root=R(off=(0, 0, -0.10), yaw=-14, lean=5, side=0), torso=S(-4, 5, 0), chest=S(-10, 6, 0), head=S(26, -10, 0), arm_r=A((0.10, 0.34, -0.06), pole=PR, blade=(-0.06, 0.74, 0.67), edge=(0, 0.67, -0.74)), arm_l=A('hilt', pole=PL),
             leg_r=L((0.15, 0.22, 0), (0.15, 1, 0), 0), leg_l=L((-0.16, -0.24, 0), (-0.3, 1, 0), 0))
    g.update(o); return K(t, e, **g)
clip('corps_ready', 44, [ready_(0), ready_(22, root=R(off=(0, 0, -0.125), yaw=-14, lean=6), chest=S(-10, 8, 0), arm_r=A((0.10, 0.33, -0.08))), ready_(44)], loop=True)
def step_(t, fr, fl, zr, zl, bob): return ready_(t, 'inout', root=R(off=(0, 0, -0.12 + bob), yaw=-12, lean=7), leg_r=L((0.15, fr, zr), (0.15, 1, 0), 0), leg_l=L((-0.15, fl, zl), (-0.3, 1, 0), 0))
clip('corps_step', 16, [step_(0, .30, -.26, 0, 0, -.02), step_(4, .06, -.10, 0, .08, .015), step_(8, -.10, .16, 0, 0, -.02), step_(12, .08, -.02, .08, 0, .015), step_(16, .30, -.26, 0, 0, -.02)], loop=True)
CUT_A = [ready_(3.2, 'out', root=R(off=(0, -0.03, -0.09), yaw=24, lean=-2), torso=S(16, -2, 4), chest=S(26, -4, 6), head=S(-46, 0, 0), arm_r=A((0.34, 0.0, 0.42), pole=(1, -0.1, -0.2), blade=(0.40, -0.52, 0.75), edge=(0.6, 0.75, 0.25)), leg_r=L((0.17, 0.06, 0)), leg_l=L((-0.15, -0.26, 0))),
    ready_(6.2, 'in', root=R(off=(0, 0.05, -0.21), yaw=-14, lean=13), torso=S(-12, 9, -4), chest=S(-22, 10, -6), head=S(34, -14, 0), arm_r=A((-0.14, 0.46, -0.16), pole=(0.8, 0, -0.6), blade=(-0.45, 0.86, -0.24), edge=(-0.72, -0.5, -0.48)), leg_r=L((0.14, 0.42, 0)), leg_l=L((-0.18, -0.32, 0))),
    ready_(8, 'out', root=R(off=(0, 0.05, -0.22), yaw=-24, lean=12), chest=S(-28, 8, -4), arm_r=A((-0.34, 0.28, -0.20), pole=(0.8, 0.5, -0.4), blade=(-0.90, -0.10, -0.42), edge=(-0.3, 0.9, 0.2)), leg_r=L((0.14, 0.42, 0)), leg_l=L((-0.18, -0.32, 0)))]
clip('sword_one', 18, [ready_(0), *CUT_A, ready_(18)], windup=3, contact=5, contact_end=8, lock=12)
clip('sword_two', 28, [ready_(0), *CUT_A,
    ready_(12, 'inout', root=R(off=(0, 0.0, -0.16), yaw=-30, lean=6), torso=S(-16, 6, -2), chest=S(-30, 4, -4), head=S(58, -8, 0), arm_r=A((-0.36, 0.14, -0.10), pole=(0.6, 0.7, -0.2), blade=(-0.80, -0.58, -0.12), edge=ccw((-0.8, -0.58))), arm_l=A((-0.38, 0.10, -0.24), pole=PL), leg_r=L((0.14, 0.34, 0)), leg_l=L((-0.18, -0.18, 0))),
    ready_(15.8, 'in', root=R(off=(0, 0.05, -0.18), yaw=16, lean=9), torso=S(14, 4, 2), chest=S(24, 4, 4), head=S(-44, -8, 0), arm_r=A((0.30, 0.44, 0.10), pole=(0.6, -0.5, -0.6), blade=(0.62, 0.78, 0.10), edge=cw((0.62, 0.78))), arm_l=A((-0.40, -0.02, -0.12), pole=PL), leg_r=L((0.18, 0.02, 0)), leg_l=L((-0.12, 0.34, 0))),
    ready_(18.5, 'out3', root=R(off=(0, 0.05, -0.18), yaw=26, lean=8), chest=S(30, 3, 4), head=S(-56, -6, 0), arm_r=A((0.52, 0.10, 0.12), blade=(0.86, -0.50, 0.08), edge=cw((0.86, -0.5))), arm_l=A((-0.42, -0.10, -0.06), pole=PL), leg_r=L((0.18, 0.02, 0)), leg_l=L((-0.12, 0.34, 0))), ready_(28)], windup=3, contact=5, contact_end=17, lock=22)

# =================================================================== THE KING'S BLOOD. It takes him by the throat, folds him to the ground, holds him there, and stands him up as something else
clip('blood_turn', 72, [calm(0),
    calm(5, 'out', root=R(off=(0, 0.02, -0.12), lean=14), torso=S(0, 12, 0), chest=S(0, 12, 0), head=S(0, -30, 0), arm_r=A((0.06, 0.20, 0.22), pole=(1, 0, -0.4)), arm_l=A((-0.06, 0.20, 0.18), pole=(-1, 0, -0.4)), leg_r=L((0.16, 0.10, 0)), leg_l=L((-0.16, -0.10, 0))),
    calm(13, 'in', root=R(off=(0, 0.06, -0.42), lean=30), torso=S(0, 18, 0), chest=S(0, 18, 0), head=S(0, 6, 0), arm_r=A((0.10, 0.26, 0.02), pole=(1, 0, -0.4)), arm_l=A((-0.10, 0.44, -0.46), pole=(-1, 0, -0.2)), leg_r=L((0.18, 0.28, 0), (0.2, 1, 0), 0), leg_l=L((-0.16, -0.42, 0.10), (-0.2, 1, 0), 0.6)),
    calm(20, 'lin', root=R(off=(0, 0.06, -0.46), lean=34), torso=S(0, 20, 0), chest=S(0, 20, 0), head=S(0, 10, 0), arm_r=A((0.26, 0.44, -0.50), pole=(1, 0, 0)), arm_l=A((-0.26, 0.44, -0.50), pole=(-1, 0, 0)), leg_r=L((0.18, 0.24, 0), (0.2, 1, 0), 0), leg_l=L((-0.16, -0.42, 0.10), (-0.2, 1, 0), 0.6), shake=dict(amp=1.0)),
    calm(38, 'lin', root=R(off=(0, 0.06, -0.48), lean=38), torso=S(0, 24, 0), chest=S(0, 22, 0), head=S(0, 16, 0), arm_r=A((0.24, 0.46, -0.52), pole=(1, 0, 0)), arm_l=A((-0.24, 0.46, -0.52), pole=(-1, 0, 0)), leg_r=L((0.18, 0.24, 0), (0.2, 1, 0), 0), leg_l=L((-0.16, -0.42, 0.10), (-0.2, 1, 0), 0.6), shake=dict(amp=2.6)),
    calm(43, 'snap', root=R(off=(0, -0.04, -0.04), lean=-16), torso=S(0, -14, 0), chest=S(0, -20, 0), head=S(0, 24, 0), arm_r=A((0.56, 0.02, 0.10), pole=(0.4, -1, 0)), arm_l=A((-0.56, 0.02, 0.10), pole=(-0.4, -1, 0)), leg_r=L((0.20, 0.08, 0)), leg_l=L((-0.20, -0.10, 0)), shake=dict(amp=0.0)),
    calm(56, 'lin', root=R(off=(0, -0.05, -0.05), lean=-18), torso=S(0, -15, 0), chest=S(0, -21, 0), head=S(0, 26, 0), arm_r=A((0.57, 0.0, 0.14), pole=(0.4, -1, 0)), arm_l=A((-0.57, 0.0, 0.14), pole=(-0.4, -1, 0)), leg_r=L((0.20, 0.08, 0)), leg_l=L((-0.20, -0.10, 0)), shake=dict(amp=1.2)),
    calm(72, shake=dict(amp=0.0))])
# ---- Thorn: he throws, he tears the ground, he plants, he opens his arms
clip('thorn_1', 26, [calm(0),
    calm(4.5, 'out', root=R(off=(0, -0.04, -0.12), yaw=34, lean=4), torso=S(14, 2, 0), chest=S(30, 0, 0), head=S(-56, -4, 0), arm_r=A((0.52, -0.22, 0.10), pole=(0.8, -0.6, 0.2)), arm_l=A((-0.16, 0.36, 0.02)), leg_r=L((0.18, -0.10, 0)), leg_l=L((-0.14, 0.22, 0))),
    calm(8, 'snap', root=R(off=(0, 0.08, -0.17), yaw=-26, lean=15), torso=S(-12, 8, 0), chest=S(-28, 8, 0), head=S(48, -18, 0), arm_r=A((-0.16, 0.62, 0.06), pole=(0.7, 0, -0.7), stretch=1.15), arm_l=A((-0.46, -0.14, 0.0)), leg_r=L((0.14, 0.40, 0)), leg_l=L((-0.18, -0.26, 0))),
    calm(14, 'out3', root=R(off=(0, 0.08, -0.17), yaw=-36, lean=14), chest=S(-34, 6, 0), head=S(58, -16, 0), arm_r=A((-0.44, 0.42, 0.02), stretch=1.05), arm_l=A((-0.46, -0.18, 0.04)), leg_r=L((0.14, 0.40, 0)), leg_l=L((-0.18, -0.26, 0))), calm(26, arm_r=A((0.30, 0.14, -0.36), stretch=1.0))], windup=5, contact=8, contact_end=10, lock=17)
clip('thorn_2', 30, [calm(0),
    calm(5, 'out', root=R(off=(0, -0.02, 0.0), lean=-8), torso=S(0, -8, 0), chest=S(0, -8, 0), head=S(0, 8, 0), arm_r=A((0.26, 0.08, 0.56), pole=(1, 0.2, 0)), arm_l=A((-0.26, 0.08, 0.56), pole=(-1, 0.2, 0)), leg_r=L((0.15, 0.12, 0.06)), leg_l=L((-0.15, -0.14, 0))),
    calm(8, 'in3', root=R(off=(0, 0.08, -0.46), lean=30), torso=S(0, 18, 0), chest=S(0, 18, 0), head=S(0, -48, 0), arm_r=A((0.14, 0.48, -0.62), pole=(1, 0, 0), stretch=1.1), arm_l=A((-0.14, 0.48, -0.62), pole=(-1, 0, 0), stretch=1.1), leg_r=L((0.18, 0.44, 0)), leg_l=L((-0.20, -0.34, 0))),
    calm(18, 'lin', root=R(off=(0, 0.08, -0.47), lean=31), torso=S(0, 18, 0), chest=S(0, 18, 0), head=S(0, -48, 0), arm_r=A((0.14, 0.48, -0.63), pole=(1, 0, 0), stretch=1.1), arm_l=A((-0.14, 0.48, -0.63), pole=(-1, 0, 0), stretch=1.1), leg_r=L((0.18, 0.44, 0)), leg_l=L((-0.20, -0.34, 0)), shake=dict(amp=1.0)), calm(30, arm_r=A((0.30, 0.14, -0.36), stretch=1.0), arm_l=A((-0.30, 0.14, -0.36), stretch=1.0), shake=dict(amp=0.0))], windup=5, contact=8, contact_end=9, lock=20)
clip('thorn_3', 32, [calm(0),
    calm(6, 'out', root=R(off=(0, -0.05, -0.10), yaw=18, lean=-4), chest=S(18, -4, 0), head=S(-32, 0, 0), arm_r=A((0.36, -0.16, 0.36), pole=(1, -0.3, 0.2)), arm_l=A((-0.12, 0.50, 0.14), pole=(-0.8, 0, -0.6)), leg_r=L((0.17, -0.16, 0)), leg_l=L((-0.14, 0.18, 0))),
    calm(9, 'snap', root=R(off=(0, 0.07, -0.14), yaw=-18, lean=12), torso=S(-8, 6, 0), chest=S(-20, 8, 0), head=S(36, -16, 0), arm_r=A((0.06, 0.64, 0.16), pole=(0.8, 0, -0.6), stretch=1.12), arm_l=A((-0.40, -0.10, -0.12)), leg_r=L((0.14, 0.38, 0)), leg_l=L((-0.17, -0.24, 0))),
    calm(16, 'lin', root=R(off=(0, 0.06, -0.13), yaw=-16, lean=10), chest=S(-18, 6, 0), head=S(32, -14, 0), arm_r=A((0.08, 0.60, 0.14), stretch=1.1), arm_l=A((-0.38, -0.06, -0.14)), leg_r=L((0.14, 0.38, 0)), leg_l=L((-0.17, -0.24, 0))),
    calm(21, 'in', root=R(off=(0, 0.02, -0.12), yaw=-8, lean=6), chest=S(-8, 4, 0), head=S(14, -8, 0), arm_r=A((0.10, 0.40, 0.10), pole=(0.9, 0, -0.5), stretch=1.0), arm_l=A((-0.32, 0.06, -0.20)), leg_r=L((0.14, 0.38, 0)), leg_l=L((-0.17, -0.24, 0))), calm(32)], windup=6, contact=9, contact_end=10, lock=21)
OPEN = dict(root=R(off=(0, 0.0, -0.02), lean=-10), torso=S(0, -8, 0), chest=S(0, -14, 0), head=S(0, 14, 0), leg_r=L((0.20, 0.10, 0)), leg_l=L((-0.20, -0.12, 0)))
clip('thorn_4', 48, [calm(0),
    calm(9, 'inout', root=R(off=(0, 0, -0.22), lean=18), torso=S(0, 14, 0), chest=S(0, 14, 0), head=S(0, -18, 0), arm_r=A((-0.18, 0.28, 0.0), pole=(1, 0, 0)), arm_l=A((0.18, 0.26, -0.06), pole=(-1, 0, 0)), leg_r=L((0.18, 0.12, 0)), leg_l=L((-0.18, -0.14, 0))),
    calm(14, 'snap', arm_r=A((0.56, 0.12, 0.36), pole=(0.4, -0.9, -0.2), stretch=1.08), arm_l=A((-0.56, 0.12, 0.36), pole=(-0.4, -0.9, -0.2), stretch=1.08), **OPEN),
    calm(32, 'lin', arm_r=A((0.54, 0.10, 0.42), pole=(0.4, -0.9, -0.2), stretch=1.06), arm_l=A((-0.54, 0.10, 0.42), pole=(-0.4, -0.9, -0.2), stretch=1.06), **OPEN), calm(48, arm_r=A((0.30, 0.14, -0.36), stretch=1.0), arm_l=A((-0.30, 0.14, -0.36), stretch=1.0))], windup=9, contact=14, contact_end=15, lock=32)
# ---- Shadow: he lifts it, he sinks into it, he lets it go, he puts out the lamps
clip('shadow_1', 26, [calm(0),
    calm(4, 'out', root=R(off=(0, 0.02, -0.16), yaw=-12, lean=12), torso=S(-4, 8, 0), chest=S(-10, 10, 0), head=S(20, -24, 0), arm_r=A((0.16, 0.44, -0.40), pole=(1, 0, -0.2)), arm_l=A((-0.32, 0.0, -0.20)), leg_r=L((0.15, 0.26, 0)), leg_l=L((-0.16, -0.18, 0))),
    calm(10, 'in', root=R(off=(0, 0.0, -0.06), yaw=6, lean=-2), chest=S(8, -4, 0), head=S(-12, -2, 0), arm_r=A((0.20, 0.48, 0.34), pole=(1, -0.2, -0.3)), arm_l=A((-0.34, 0.04, -0.22)), leg_r=L((0.15, 0.26, 0)), leg_l=L((-0.16, -0.18, 0))),
    calm(17, 'lin', root=R(off=(0, 0.0, -0.06), yaw=8, lean=-2), chest=S(9, -4, 0), head=S(-14, -2, 0), arm_r=A((0.18, 0.42, 0.32), pole=(1, -0.2, -0.3)), arm_l=A((-0.34, 0.04, -0.22)), leg_r=L((0.15, 0.26, 0)), leg_l=L((-0.16, -0.18, 0)), shake=dict(amp=.6)), calm(26, shake=dict(amp=0.0))], windup=4, contact=10, contact_end=11, lock=17)
SUNK = lambda t, z, e='in', **o: calm(t, e, root=R(off=(0, 0, z), lean=4), leg_r=L((0.12, 0.05, z), (0.25, 1, 0)), leg_l=L((-0.12, -0.05, z), (-0.25, 1, 0)), **o)
clip('shadow_2', 30, [calm(0), SUNK(2, -.20, 'out'), SUNK(6, -2.1, 'in', head=S(0, -8, 0)), SUNK(7, -2.0, 'lin', arm_r=A((0.30, -0.10, 0.40), pole=(1, -0.2, 0.2))),
    calm(10, 'out', root=R(off=(0, 0.0, 0.06), yaw=30, lean=-4), torso=S(10, -4, 0), chest=S(24, -6, 0), head=S(-44, 0, 0), arm_r=A((0.46, -0.16, 0.44), pole=(1, -0.4, 0.2)), arm_l=A((-0.20, 0.36, 0.0)), leg_r=L((0.16, 0.0, 0)), leg_l=L((-0.14, 0.10, 0))),
    calm(12.5, 'snap', root=R(off=(0, 0.10, -0.24), yaw=-30, lean=22), torso=S(-14, 12, 0), chest=S(-30, 12, 0), head=S(54, -30, 0), arm_r=A((-0.24, 0.50, -0.20), pole=(0.7, 0.1, -0.6), stretch=1.1), arm_l=A((-0.46, -0.16, 0.06)), leg_r=L((0.15, 0.44, 0)), leg_l=L((-0.20, -0.32, 0))),
    calm(19, 'out3', root=R(off=(0, 0.10, -0.24), yaw=-38, lean=20), chest=S(-34, 10, 0), head=S(62, -28, 0), arm_r=A((-0.44, 0.22, -0.26), stretch=1.0), arm_l=A((-0.46, -0.18, 0.08)), leg_r=L((0.15, 0.44, 0)), leg_l=L((-0.20, -0.32, 0))), calm(30)], windup=6, contact=12, contact_end=14, lock=24)
clip('shadow_3', 44, [calm(0),
    calm(6, 'out', root=R(off=(0, -0.04, -0.10), lean=-6), chest=S(0, -8, 0), head=S(0, -4, 0), arm_r=A((0.36, -0.10, -0.10), pole=(1, -0.6, 0)), arm_l=A((-0.36, -0.10, -0.10), pole=(-1, -0.6, 0)), leg_r=L((0.18, 0.16, 0)), leg_l=L((-0.18, -0.16, 0))),
    calm(9, 'snap', root=R(off=(0, 0.04, -0.13), lean=6), chest=S(0, 4, 0), head=S(0, -14, 0), arm_r=A((0.24, 0.58, 0.02), pole=(1, -0.3, -0.4)), arm_l=A((-0.24, 0.58, 0.02), pole=(-1, -0.3, -0.4)), leg_r=L((0.18, 0.20, 0)), leg_l=L((-0.18, -0.20, 0))),
    calm(32, 'lin', root=R(off=(0, 0.05, -0.14), lean=7), chest=S(0, 5, 0), head=S(0, -15, 0), arm_r=A((0.26, 0.58, 0.05), pole=(1, -0.3, -0.4)), arm_l=A((-0.26, 0.58, 0.05), pole=(-1, -0.3, -0.4)), leg_r=L((0.18, 0.20, 0)), leg_l=L((-0.18, -0.20, 0)), shake=dict(amp=1.4)),
    calm(36, 'snap', root=R(off=(0, 0.10, -0.18), lean=16), chest=S(0, 10, 0), head=S(0, -24, 0), arm_r=A((0.10, 0.66, 0.06), pole=(1, -0.3, -0.4), stretch=1.1), arm_l=A((-0.10, 0.66, 0.06), pole=(-1, -0.3, -0.4), stretch=1.1), leg_r=L((0.16, 0.40, 0)), leg_l=L((-0.18, -0.26, 0)), shake=dict(amp=0.0)), calm(44, arm_r=A((0.30, 0.14, -0.36), stretch=1.0), arm_l=A((-0.30, 0.14, -0.36), stretch=1.0))], windup=6, contact=9, contact_end=37, lock=34)
clip('shadow_4', 48, [calm(0),
    calm(8, 'inout', root=R(off=(0, 0, -0.03), lean=-3), chest=S(0, -4, 0), head=S(0, 8, 0), arm_r=A((0.22, 0.24, 0.62), pole=(1, 0, 0)), arm_l=A((-0.22, 0.24, 0.62), pole=(-1, 0, 0))),
    calm(14, 'in3', root=R(off=(0, 0.02, -0.18), lean=10), torso=S(0, 6, 0), chest=S(0, 8, 0), head=S(0, -24, 0), arm_r=A((0.36, 0.26, -0.52), pole=(1, -0.4, 0)), arm_l=A((-0.36, 0.26, -0.52), pole=(-1, -0.4, 0)), leg_r=L((0.18, 0.12, 0)), leg_l=L((-0.18, -0.14, 0))),
    calm(32, 'lin', root=R(off=(0, 0.02, -0.18), lean=10), torso=S(0, 6, 0), chest=S(0, 8, 0), head=S(0, -26, 0), arm_r=A((0.38, 0.26, -0.50), pole=(1, -0.4, 0)), arm_l=A((-0.38, 0.26, -0.50), pole=(-1, -0.4, 0)), leg_r=L((0.18, 0.12, 0)), leg_l=L((-0.18, -0.14, 0))), calm(48)], windup=8, contact=14, contact_end=15, lock=32)

def fp(t, e='inout', **o):
    g = dict(root=R(off=(0, 0, 0), yaw=0, lean=0, side=0), torso=Z0, chest=Z0, head=Z0, arm_r=A((0.27, 0.45, 0.15), pole=(0.9, -0.2, -0.8), blade=(-0.09, 0.64, 0.76), edge=EDGE), arm_l=A((-0.02, 0.36, 0.0), pole=(-0.9, -0.2, -0.8)))
    g.update(o); return K(t, e, **g)
AR = lambda hand, blade, edge=None, pole=(0.9, -0.2, -0.8): A(hand, pole=pole, blade=blade, edge=edge)
clip('fp_idle', 60, [fp(0), fp(30, arm_r=AR((0.272, 0.45, 0.138), (-0.085, 0.655, 0.75), EDGE)), fp(60)], loop=True)
def fw(t, x, z): return fp(t, arm_r=AR((0.27 + x, 0.45, 0.15 + z), (-0.09 - x * .5, 0.64 - z, 0.76), EDGE))
clip('fp_walk', 20, [fw(0, .018, -.012), fw(5, 0, .012), fw(10, -.018, -.012), fw(15, 0, .012), fw(20, .018, -.012)], loop=True)
def fr(t, x, z): return fp(t, arm_r=AR((0.33 + x, 0.40, 0.11 + z), (-0.34, 0.66, 0.67), EDGE), arm_l=A((-0.36, 0.30 - x * 4, 0.02 - z), pole=(-0.8, -0.8, -0.4)))
clip('fp_run', 12, [fr(0, .025, -.01), fr(3, 0, .03), fr(6, -.025, -.01), fr(9, 0, .03), fr(12, .025, -.01)], loop=True)
clip('fp_guard', 40, [fp(0, arm_r=AR((0.27, 0.42, 0.33), (-0.94, 0.12, 0.30), (0.1, 0.9, 0.2))), fp(20, arm_r=AR((0.27, 0.42, 0.322), (-0.94, 0.12, 0.30), (0.1, 0.9, 0.2))), fp(40, arm_r=AR((0.27, 0.42, 0.33), (-0.94, 0.12, 0.30), (0.1, 0.9, 0.2)))], loop=True)
clip('fp_draw', 10, [fp(0, arm_r=AR((0.10, 0.20, -0.20), (-0.80, -0.50, -0.20), (-0.3, 0.8, -0.5)), arm_l=A((-0.24, 0.16, -0.16), pole=PL)), fp(5, 'in', arm_r=AR((0.36, 0.42, 0.24), (0.62, 0.70, 0.35), cw((0.6, 0.7))), arm_l=A((-0.30, 0.20, -0.06), pole=PL)), fp(10, 'out3')])
# a plain cut, for when Epic Fight's battle mode is off
clip('fp_swing', 8, [fp(0), fp(2, 'out', arm_r=AR((0.34, 0.40, 0.30), (0.36, 0.0, 0.93), (0.1, 0.95, 0.1)), arm_l=A((-0.42, 0.04, -0.28), pole=PL)), fp(4.5, 'in', arm_r=AR((-0.10, 0.52, 0.15), (-0.62, 0.74, 0.26), (-0.5, -0.3, -0.8))), fp(8, 'inout')])
clip('fp_roll', 12, [fp(0), fp(3, 'out', arm_r=AR((0.20, 0.34, 0.16), (-0.86, 0.34, 0.38), (0.3, 0.9, 0.0)), arm_l=A((-0.24, 0.42, 0.10), pole=PL)), fp(7, 'lin', arm_r=AR((0.24, 0.30, 0.10), (-0.80, 0.10, 0.58), (0.1, 0.95, 0.0)), arm_l=A((-0.26, 0.40, 0.06), pole=PL)), fp(12, 'out3')])
# the two arts and the turning, from the eye: empty hands come up into the picture and do what the body does
def bare(t, e, r, l, **o): return fp(t, e, arm_r=A(r, pole=(0.8, -0.3, -0.9), blade=(-0.35, 0.65, 0.68), edge=(0, 0.7, -0.7)), arm_l=A(l, pole=(-0.8, -0.3, -0.9)), **o)
LOW_R, LOW_L = (0.34, 0.36, -0.10), (-0.34, 0.36, -0.10)
clip('fp_thorn_1', 26, [fp(0), bare(4.5, 'out', LOW_R, (-0.44, 0.22, 0.20)), bare(8, 'snap', LOW_R, (0.06, 0.60, 0.16)), bare(14, 'out3', LOW_R, (0.20, 0.52, 0.10)), fp(26)])
clip('fp_thorn_2', 30, [fp(0), bare(5, 'out', LOW_R, (-0.20, 0.40, 0.46)), bare(8, 'in', LOW_R, (-0.10, 0.56, -0.02)), bare(18, 'lin', LOW_R, (-0.10, 0.56, -0.04)), fp(30)])
clip('fp_thorn_3', 32, [fp(0), bare(6, 'out', LOW_R, (-0.36, 0.24, 0.30)), bare(9, 'snap', LOW_R, (-0.06, 0.66, 0.22)), bare(16, 'lin', LOW_R, (-0.06, 0.62, 0.21)), bare(21, 'in', LOW_R, (-0.08, 0.46, 0.18)), fp(32)])
clip('fp_thorn_4', 48, [fp(0), bare(9, 'inout', (0.10, 0.42, 0.10), (-0.10, 0.42, 0.08)), bare(14, 'snap', (0.44, 0.46, 0.26), (-0.44, 0.46, 0.26)), bare(32, 'lin', (0.42, 0.46, 0.30), (-0.42, 0.46, 0.30)), fp(48)])
clip('fp_shadow_1', 26, [fp(0), bare(4, 'out', LOW_R, (-0.14, 0.46, -0.06)), bare(10, 'in', LOW_R, (-0.14, 0.52, 0.28)), bare(17, 'lin', LOW_R, (-0.14, 0.48, 0.27)), fp(26)])
clip('fp_shadow_2', 30, [fp(0), bare(6, 'in', (0.30, 0.40, -0.50), (-0.30, 0.40, -0.50)), bare(10, 'out', LOW_R, (-0.40, 0.30, 0.34)), bare(12.5, 'snap', LOW_R, (0.10, 0.56, 0.12)), fp(30)])
clip('fp_shadow_3', 44, [fp(0), bare(6, 'out', (0.34, 0.26, 0.0), (-0.34, 0.26, 0.0)), bare(9, 'snap', (0.30, 0.56, 0.16), (-0.24, 0.60, 0.18)), bare(32, 'lin', (0.31, 0.56, 0.18), (-0.25, 0.60, 0.20)), bare(36, 'snap', (0.22, 0.62, 0.18), (-0.12, 0.66, 0.20)), fp(44)])
clip('fp_shadow_4', 48, [fp(0), bare(8, 'inout', (0.26, 0.42, 0.44), (-0.26, 0.42, 0.44)), bare(14, 'in3', (0.34, 0.44, 0.0), (-0.34, 0.44, 0.0)), bare(32, 'lin', (0.34, 0.44, 0.02), (-0.34, 0.44, 0.02)), fp(48)])
# free left hand, for a torch or shield
clip('fp_free', 2, [fp(0, arm_l=A((-0.31, 0.46, 0.20), pole=(-0.8, -0.4, -0.8), blade=(0.12, 0.25, 0.96))), fp(2)], loop=True)
# In the cuts the hands stay low and the blade leans up into view; the free arm keeps out of the picture.
HL = A((-0.42, 0.04, -0.28), pole=PL)
PD = (0.6, 0.0, -1.0)
def cut(t, e, hand, blade, edge, **o): return fp(t, e, arm_r=AR(hand, blade, edge, PD), **({'arm_l': HL} | o))
UP = ((0.24, 0.40, 0.36), (-0.10, -0.22, 0.97), (0, 0.97, 0.22)); MID = ((0.10, 0.54, 0.22), (-0.07, 0.78, 0.62), (0, 0.62, -0.78)); DOWN = ((0.08, 0.52, 0.12), (-0.07, 0.97, 0.20), (0, 0.20, -0.97))
clip('fp_water_1', 20, [fp(0), cut(4, 'out', (-0.22, 0.42, 0.19), (-0.70, 0.45, 0.55), ccw((-0.7, 0.45))), cut(5.2, 'in', (-0.24, 0.40, 0.19), (-0.76, 0.36, 0.54), (0.36, 0.76, 0)),
    cut(6.4, 'lin', (0.02, 0.54, 0.19), (-0.22, 0.86, 0.46), cw((-0.22, 0.86))), cut(7.6, 'out', (0.32, 0.48, 0.19), (0.62, 0.66, 0.43), cw((0.62, 0.66))), cut(11.5, 'out3', (0.40, 0.42, 0.18), (0.74, 0.50, 0.45), cw((0.74, 0.5))), fp(20)], contact=6)
# Second Form: the wheel, twice past the eye
clip('fp_water_2', 26, [fp(0), cut(4.5, 'out', *UP), cut(7, 'in', *MID), cut(9, 'lin', *DOWN), cut(11.5, 'inout', *UP), cut(14, 'in', *MID), cut(16, 'out', *DOWN), cut(19, 'out3', (0.08, 0.51, 0.10), (-0.07, 0.98, 0.17), (0, 0.17, -0.98)), fp(26)], contact=7)
# Epic Fight's own cuts, seen from the eye: wound up by tick 5, through the target on 6 to 9, then followed out. FirstPerson.java stretches them over the real attack.
clip('fp_cut_left', 16, [fp(0), cut(4, 'out', (0.36, 0.42, 0.28), (0.52, 0.18, 0.84), ccw((0.6, 0.4))), cut(5.5, 'in', (0.36, 0.44, 0.27), (0.58, 0.28, 0.77), ccw((0.6, 0.4))), cut(7.2, 'lin', (0.04, 0.56, 0.20), (-0.12, 0.88, 0.46), ccw((-0.12, 0.88))), cut(9, 'out', (-0.20, 0.48, 0.15), (-0.72, 0.60, 0.36), ccw((-0.72, 0.6))), cut(11, 'out3', (-0.26, 0.44, 0.14), (-0.80, 0.46, 0.38), ccw((-0.8, 0.46))), fp(16)])
clip('fp_cut_right', 16, [fp(0), cut(4, 'out', (-0.22, 0.42, 0.24), (-0.60, 0.22, 0.77), (0.4, 0.8, 0)), cut(5.5, 'in', (-0.24, 0.42, 0.23), (-0.68, 0.30, 0.67), (0.4, 0.8, 0)), cut(7.2, 'lin', (0.04, 0.56, 0.20), (0.02, 0.88, 0.47), cw((0.02, 0.88))), cut(9, 'out', (0.34, 0.48, 0.18), (0.68, 0.62, 0.40), cw((0.68, 0.62))), cut(11, 'out3', (0.40, 0.42, 0.18), (0.76, 0.48, 0.44), cw((0.76, 0.48))), fp(16)])
clip('fp_cut_down', 16, [fp(0), cut(4.5, 'out', *UP), cut(5.5, 'in', *UP), cut(7.2, 'in', *MID), cut(8.8, 'lin', *DOWN), cut(11, 'out3', (0.08, 0.51, 0.10), (-0.07, 0.98, 0.17), (0, 0.17, -0.98)), fp(16)])
clip('fp_cut_up', 16, [fp(0), cut(4.5, 'out', (-0.12, 0.42, 0.06), (-0.62, 0.74, 0.12), (0, 0.2, 0.97)), cut(5.5, 'in', (-0.12, 0.42, 0.06), (-0.62, 0.74, 0.12), (0, 0.2, 0.97)), cut(7.2, 'lin', (0.06, 0.55, 0.20), (-0.02, 0.84, 0.54), (0, -0.54, 0.84)), cut(9, 'out', (0.26, 0.46, 0.34), (0.34, 0.16, 0.92), (0, -0.9, 0.2)), cut(11, 'out3', (0.28, 0.42, 0.36), (0.38, 0.0, 0.92), (0, -0.9, 0.1)), fp(16)])
clip('fp_cut_thrust', 16, [fp(0), cut(4.5, 'out', (0.24, 0.26, 0.20), (-0.16, 0.96, 0.24), (0, 0.24, -0.96)), cut(5.5, 'in', (0.24, 0.25, 0.20), (-0.16, 0.96, 0.24), (0, 0.24, -0.96)), cut(7.2, 'snap', (0.08, 0.64, 0.22), (-0.06, 0.98, 0.20), (0, 0.2, -0.98)), cut(10, 'out3', (0.08, 0.64, 0.22), (-0.06, 0.98, 0.20), (0, 0.2, -0.98)), fp(16)])
# Third Form: five cuts, each beginning where the last one ended
RH = ((0.36, 0.40, 0.30), (0.42, 0.10, 0.90), (0.2, 0.9, 0.1)); LL = ((-0.18, 0.50, 0.14), (-0.72, 0.64, 0.24), (-0.4, -0.1, -0.85)); RR = ((0.38, 0.44, 0.18), (0.72, 0.52, 0.45), cw((0.72, 0.52))); LR = ((-0.24, 0.42, 0.19), (-0.74, 0.44, 0.50), (0.4, 0.8, 0))
clip('fp_water_3', 40, [fp(0), cut(3, 'out', *RH), cut(6.5, 'inout', *LL), cut(8.5, 'out', (-0.24, 0.46, 0.13), (-0.80, 0.52, 0.28), (0.3, 0.3, 0.85)), cut(12, 'inout', (0.28, 0.48, 0.28), (0.40, 0.42, 0.81), (0.5, 0.1, 0.6)), cut(14, 'out', *RR),
    cut(15.5, 'inout', *LR), cut(18, 'inout', (0.02, 0.54, 0.20), (-0.20, 0.86, 0.46), cw((-0.2, 0.86))), cut(21, 'inout', *RR), cut(23, 'out', (0.40, 0.42, 0.20), (0.78, 0.40, 0.48), ccw((0.78, 0.4))), cut(25, 'inout', (0.06, 0.54, 0.20), (-0.02, 0.88, 0.47), ccw((-0.02, 0.88))), cut(27, 'inout', (-0.22, 0.46, 0.18), (-0.74, 0.50, 0.44), ccw((-0.74, 0.5))),
    cut(30, 'inout', *UP), cut(32, 'in', *MID), cut(33.5, 'lin', *DOWN), cut(35, 'out3', (0.08, 0.51, 0.10), (-0.07, 0.98, 0.17), (0, 0.17, -0.98)), fp(40)], contact=5)
# Fourth Form: left, right, and the sea
clip('fp_water_4', 32, [fp(0), cut(4, 'out', *RH), cut(6.5, 'in', (-0.02, 0.54, 0.18), (-0.36, 0.82, 0.44), (-0.6, -0.4, -0.7)), cut(8, 'out', *LL), cut(11, 'inout', (-0.20, 0.42, 0.28), (-0.44, 0.10, 0.89), (-0.2, 0.9, 0)), cut(13.5, 'in', (0.16, 0.54, 0.18), (0.36, 0.82, 0.44), (0.6, -0.4, -0.7)), cut(15, 'out', (0.32, 0.50, 0.14), (0.72, 0.64, 0.24), (0.4, -0.1, -0.85)),
    cut(19, 'inout', *UP), cut(20.8, 'in', *MID), cut(21.8, 'lin', *DOWN), cut(25, 'out3', (0.08, 0.51, 0.08), (-0.07, 0.99, 0.13), (0, 0.13, -0.99)), fp(32)], contact=6)
# Fifth Form: raised like a prayer, then a slow line from right to left
clip('fp_water_5', 36, [fp(0), fp(8, 'inout', arm_r=AR((0.10, 0.44, 0.20), (0.0, 0.12, 0.99), (0, 0.99, -0.12))), cut(12, 'inout', (0.36, 0.42, 0.20), (0.70, 0.46, 0.55), ccw((0.7, 0.46))), cut(16.5, 'inout', (0.04, 0.54, 0.20), (-0.10, 0.88, 0.47), ccw((-0.1, 0.88))),
    cut(19, 'inout', (-0.24, 0.46, 0.18), (-0.72, 0.52, 0.46), ccw((-0.72, 0.52))), cut(26, 'inout', (0.20, 0.44, 0.10), (0.06, 0.96, 0.26), (0.2, 0.2, -0.95)), cut(30, 'lin', (0.20, 0.44, 0.10), (0.06, 0.96, 0.26), (0.2, 0.2, -0.95)), fp(36)], contact=15)

# ---- the sheath, from the eye. The scabbard is drawn from the left hand at the offset both hands have in fp_sheath, so wherever the
# right hand meets that offset the blade is inside it. Epic Fight's own sheath attacks do the same with the whole body.
_D = (-0.905, 0.335, -0.262); _E = (-0.20, 0.21, 0.957); _HR = (0.10, 0.56, 0.215); _HL = tuple(_HR[i] + _D[i] * 0.36 for i in range(3))
def along(h, k, off=(0, 0, 0)): return tuple(h[i] + _D[i] * k + off[i] for i in range(3))
def saya(k=0, off=(0, 0, 0)): return A(along(_HL, k, off), pole=(-0.8, -0.3, -0.7), blade=_D, edge=_E)
def inn(t, e='inout', out=0, back=0, off=(0, 0, 0)): return fp(t, e, arm_r=AR(along(_HR, -out, off), _D, _E, PD), arm_l=saya(back, off))
clip('fp_sheath', 60, [inn(0), inn(30, off=(0.004, -0.008, -0.010)), inn(60)], loop=True)
clip('fp_sheathe', 11, [inn(0, out=0.50, back=0.34), inn(3, out=0.50, back=0.34), inn(8.5, 'inout'), inn(11)])
_LOW = dict(arm_l=saya(0.16, (-0.10, -0.16, -0.10)))
clip('fp_iai', 16, [inn(0, out=0.50, back=0.34), inn(1.8, 'out'), inn(5.4, 'inout', off=(-0.03, -0.05, -0.02)), inn(6.2, 'in', out=0.46, back=0.22, off=(-0.02, -0.03, -0.01)),
    fp(7.2, 'lin', arm_r=AR((0.10, 0.56, 0.20), (0.06, 0.88, 0.47), cw((0.06, 0.88)), PD), **_LOW), fp(8.6, 'out', arm_r=AR((0.37, 0.45, 0.18), (0.70, 0.55, 0.45), cw((0.70, 0.55)), PD), **_LOW),
    fp(11, 'out3', arm_r=AR((0.40, 0.42, 0.18), (0.75, 0.48, 0.45), cw((0.75, 0.48)), PD), **_LOW), fp(16, arm_l=saya(0.16, (-0.22, -0.30, -0.30)))])

# ---- Mist, from the eye
def pc(t, e, pose, **o): return cut(t, e, *pose, **o)
BACK = ((0.30, 0.24, 0.24), (-0.16, 0.97, 0.16), (0.2, 0, -0.98)); POINT = ((0.07, 0.68, 0.22), (-0.05, 0.99, 0.12), (0.1, 0, -1))
clip('fp_mist_1', 20, [fp(0), pc(3.6, 'out', BACK, arm_l=A((-0.10, 0.54, 0.12), pole=(-0.8, 0, -0.6))), pc(5, 'in', BACK), pc(6.4, 'snap', POINT), cut(11, 'out3', (0.08, 0.64, 0.20), (-0.05, 0.98, 0.16), (0.1, 0, -1)), fp(20)], contact=6)
LU = ((-0.16, 0.44, 0.30), (-0.52, 0.26, 0.81), (-0.4, 0.5, 0)); RL = ((0.34, 0.48, 0.12), (0.66, 0.70, 0.28), (0.4, -0.2, -0.8))
_F = [RH, LL, RL, LU, RR, LR, RH, LL]
clip('fp_mist_2', 34, [fp(0), *[cut(3 + i * 2, 'inout', q[0], q[1], turn(_F[i - 1][1], q[1]) if i else (0.2, 0.9, 0.1)) for i, q in enumerate(_F)], pc(18.6, 'out', ((-0.24, 0.40, 0.20), (-0.74, 0.34, 0.58), (0.4, 0.8, 0))), cut(20.4, 'in', (0.04, 0.56, 0.20), (-0.04, 0.88, 0.47), cw((-0.04, 0.88))),
    pc(22, 'out', RR), cut(26, 'out3', (0.40, 0.42, 0.18), (0.76, 0.46, 0.46), cw((0.76, 0.46))), fp(34)], contact=4)
clip('fp_mist_3', 28, [fp(0), cut(4, 'out', (-0.24, 0.40, 0.08), (-0.80, 0.42, 0.42), (0.4, 0.8, 0)), cut(6, 'in', (0.02, 0.56, 0.12), (-0.10, 0.93, 0.35), cw((-0.1, 0.93))), cut(8, 'out', (0.38, 0.44, 0.13), (0.78, 0.50, 0.38), cw((0.78, 0.5))), cut(10, 'inout', (-0.22, 0.44, 0.20), (-0.76, 0.42, 0.50), (0.4, 0.8, 0)),
    cut(12, 'lin', (0.08, 0.56, 0.22), (0.02, 0.86, 0.51), cw((0.02, 0.86))), cut(14, 'inout', (-0.20, 0.44, 0.28), (-0.68, 0.36, 0.64), (0.4, 0.8, 0)), cut(16, 'lin', (0.14, 0.54, 0.30), (0.20, 0.72, 0.66), cw((0.2, 0.72))), cut(20, 'out3', (0.40, 0.42, 0.24), (0.74, 0.40, 0.54), cw((0.74, 0.4))), fp(28)], contact=6)
clip('fp_mist_4', 26, [fp(0), cut(4, 'out', (-0.24, 0.38, 0.12), (-0.86, 0.30, 0.40), (0.3, 0.8, 0)), cut(5.2, 'in', (-0.26, 0.37, 0.12), (-0.88, 0.24, 0.40), (0.3, 0.8, 0)), cut(6.8, 'snap', (0.20, 0.56, 0.16), (0.30, 0.86, 0.40), cw((0.3, 0.86))), cut(9.5, 'out', (0.42, 0.40, 0.18), (0.84, 0.38, 0.38), cw((0.84, 0.38))),
    cut(14, 'out3', (0.38, 0.42, 0.19), (0.72, 0.46, 0.52), cw((0.72, 0.46))), fp(26)], contact=6)
clip('fp_mist_5', 44, [fp(0), pc(3.4, 'out', RH), pc(7, 'inout', LL), cut(11, 'inout', (0.36, 0.44, 0.24), (0.66, 0.44, 0.60), (0.5, 0.1, 0.6)), pc(13, 'inout', LR), cut(15.4, 'inout', (0.04, 0.55, 0.20), (-0.06, 0.87, 0.48), cw((-0.06, 0.87))), pc(17, 'out', RR), pc(20, 'inout', ((-0.24, 0.46, 0.18), (-0.78, 0.46, 0.42), ccw((-0.78, 0.46)))),
    pc(24, 'inout', RL), pc(27.4, 'inout', UP), pc(29.4, 'in', MID), pc(30.6, 'lin', DOWN), cut(35, 'out3', (0.08, 0.51, 0.09), (-0.07, 0.98, 0.16), (0, 0.16, -0.98)), fp(44)], contact=5)
clip('fp_mist_6', 36, [fp(0), cut(4, 'out', (0.26, 0.38, 0.06), (0.30, 0.90, 0.30), (0.2, 0.3, -0.9)), pc(6.5, 'inout', UP), *[cut(8.5 + i * 2, 'inout', *((-0.18, 0.52, 0.12), (-0.62, 0.76, 0.20), (-0.5, -0.2, -0.8)) if i % 2 == 0 else ((0.34, 0.48, 0.16), (0.58, 0.76, 0.28), (0.5, -0.2, -0.8))) for i in range(5)],
    pc(20, 'inout', UP), pc(21.4, 'in', MID), pc(22.4, 'lin', DOWN), cut(27, 'out3', (0.08, 0.51, 0.09), (-0.07, 0.98, 0.16), (0, 0.16, -0.98)), fp(36)], contact=8)
clip('fp_mist_7', 52, [fp(0), cut(7, 'inout', (0.36, 0.40, 0.10), (0.30, 0.76, 0.58), (0.6, 0.2, -0.6)), cut(10, 'inout', (0.35, 0.40, 0.09), (0.26, 0.78, 0.57), (0.6, 0.2, -0.6)), cut(13, 'out', (-0.24, 0.40, 0.19), (-0.76, 0.34, 0.55), (0.4, 0.8, 0)), cut(15, 'in', (0.06, 0.56, 0.20), (0.02, 0.88, 0.47), cw((0.02, 0.88))), pc(16.4, 'out', RR),
    cut(21, 'inout', (0.40, 0.40, 0.24), (0.70, 0.34, 0.62), ccw((0.7, 0.34))), cut(24, 'in', (0.0, 0.56, 0.20), (-0.18, 0.86, 0.47), ccw((-0.18, 0.86))), cut(25.6, 'out', (-0.24, 0.46, 0.18), (-0.78, 0.46, 0.42), ccw((-0.78, 0.46))),
    pc(30, 'inout', ((0.32, 0.40, 0.34), (0.30, -0.06, 0.95), (0, 0.95, 0.1))), pc(33.6, 'lin', ((0.32, 0.40, 0.35), (0.31, -0.08, 0.95), (0, 0.95, 0.1))), cut(35.4, 'in3', (0.06, 0.55, 0.20), (-0.16, 0.86, 0.48), (-0.4, -0.4, -0.8)), cut(37.5, 'out', *LL), cut(44, 'out3', (-0.20, 0.50, 0.12), (-0.74, 0.63, 0.22), (-0.4, -0.1, -0.85)), fp(52)], contact=13)
# ---- Flame, from the eye: the same poses, larger and held longer
TAIL = ((0.36, 0.34, 0.06), (0.60, 0.72, 0.34), ccw((0.6, 0.72))); LEFT = ((-0.24, 0.46, 0.19), (-0.76, 0.46, 0.46), ccw((-0.76, 0.46)))
clip('fp_flame_1', 24, [fp(0), pc(4, 'out', TAIL), pc(6, 'in', ((0.38, 0.32, 0.05), (0.66, 0.66, 0.35), ccw((0.66, 0.66)))), cut(7.6, 'snap', (0.10, 0.56, 0.20), (0.06, 0.88, 0.47), ccw((0.06, 0.88))), pc(9, 'lin', LEFT), cut(12, 'out3', (-0.28, 0.42, 0.19), (-0.82, 0.32, 0.48), ccw((-0.82, 0.32))), fp(24)], contact=7)
LOW = ((0.20, 0.36, 0.02), (0.10, 0.98, 0.10), (0, 0.10, 0.99)); RISE = ((0.10, 0.55, 0.20), (-0.02, 0.84, 0.54), (0, -0.54, 0.84)); TOP = ((0.24, 0.42, 0.37), (0.02, -0.10, 0.99), (0, -0.99, -0.10))
clip('fp_flame_2', 26, [fp(0), pc(5, 'out', LOW), pc(6.6, 'in', ((0.20, 0.34, 0.0), (0.11, 0.99, 0.06), (0, 0.06, 0.99))), pc(8.8, 'lin', RISE), pc(11, 'out', TOP), cut(15, 'out3', (0.25, 0.40, 0.38), (0.03, -0.20, 0.98), (0, -0.98, -0.20)), fp(26)], contact=7)
clip('fp_flame_3', 32, [fp(0), pc(6, 'out', UP), cut(9.5, 'in', (0.25, 0.36, 0.37), (-0.10, -0.40, 0.91), (0, 0.91, 0.40)), pc(11.6, 'in', MID), pc(12.8, 'lin', DOWN), cut(20, 'out3', (0.08, 0.50, 0.06), (-0.07, 0.99, 0.10), (0, 0.10, -0.99)), fp(32)], contact=11)
clip('fp_flame_4', 40, [fp(0), pc(4, 'out', RH), pc(7.5, 'inout', LL), pc(10, 'inout', LU), pc(13, 'inout', RL), pc(15, 'inout', LR), cut(17, 'inout', (0.04, 0.55, 0.20), (-0.04, 0.87, 0.48), cw((-0.04, 0.87))), pc(19, 'out', RR), pc(21.5, 'inout', LL), pc(24, 'inout', ((-0.10, 0.46, 0.08), (-0.56, 0.80, 0.18), (-0.1, -0.2, 0.97))),
    cut(27.5, 'out', (0.30, 0.46, 0.32), (0.44, 0.28, 0.85), (0.4, -0.6, 0.5)), cut(31, 'out3', (0.32, 0.43, 0.34), (0.50, 0.16, 0.85), (0.4, -0.7, 0.4)), fp(40)], contact=6)
clip('fp_flame_5', 46, [fp(0), pc(6, 'out', ((0.34, 0.28, 0.26), (0.24, 0.36, 0.90), (0.5, 0.6, -0.4))), pc(9, 'in', ((0.35, 0.25, 0.25), (0.28, 0.30, 0.91), (0.5, 0.6, -0.4))), pc(11.2, 'snap', LL), cut(13.6, 'inout', (0.34, 0.46, 0.28), (0.56, 0.40, 0.72), (0.5, 0.1, 0.6)), pc(16, 'inout', LEFT), pc(18.4, 'inout', RL), pc(20.8, 'inout', LU),
    pc(24.4, 'inout', UP), pc(26.6, 'in', MID), pc(27.8, 'lin', DOWN), cut(34, 'out3', (0.08, 0.50, 0.06), (-0.07, 0.99, 0.10), (0, 0.10, -0.99)), fp(46)], contact=10)
clip('fp_flame_6', 64, [fp(0), cut(7, 'inout', (0.32, 0.40, 0.28), (0.04, 0.10, 0.99), (0, 0.99, -0.1)), cut(13, 'inout', (0.36, 0.34, 0.31), (0.12, -0.12, 0.99), (0.1, 0.98, 0.12)), cut(18, 'in', (0.37, 0.30, 0.31), (0.16, -0.24, 0.96), (0.1, 0.96, 0.24)), cut(25, 'lin', (0.36, 0.34, 0.31), (0.20, -0.10, 0.97), (0.1, 0.97, 0.1)),
    cut(28, 'in', (0.12, 0.55, 0.22), (0.10, 0.84, 0.53), (-0.5, 0.3, -0.7)), pc(29.6, 'lin', LL), cut(33, 'out3', (-0.24, 0.46, 0.12), (-0.84, 0.48, 0.24), (-0.4, -0.2, -0.8)), cut(46, 'lin', (-0.23, 0.46, 0.12), (-0.83, 0.50, 0.24), (-0.4, -0.2, -0.8)), fp(64)], contact=19)

# ---- Thunder, from the eye: the blade is at home until it is not
_IN = dict(off=(0.0, 0.0, 0.02))
clip('fp_thunder_1', 28, [fp(0), inn(3.6, 'out', out=0.42, back=0.20), inn(5.4, 'inout', off=(0, 0, 0.03)), inn(8, 'inout', off=(0, -0.02, 0.02)), inn(8.8, 'in', out=0.44, back=0.20, **_IN),
    fp(9.8, 'lin', arm_r=AR((0.10, 0.57, 0.20), (0.04, 0.89, 0.46), cw((0.04, 0.89)), PD), **_LOW), fp(11.2, 'out', arm_r=AR((0.38, 0.45, 0.18), (0.74, 0.52, 0.43), cw((0.74, 0.52)), PD), **_LOW), fp(17, 'out3', arm_r=AR((0.41, 0.41, 0.17), (0.80, 0.42, 0.43), cw((0.80, 0.42)), PD), **_LOW), fp(28)], contact=9)
clip('fp_thunder_1b', 18, [inn(0, out=0.46, back=0.26), inn(1.6, 'out', off=(0, -0.02, 0.02)), inn(2.3, 'in', out=0.44, back=0.20, **_IN),
    fp(3.2, 'lin', arm_r=AR((0.10, 0.57, 0.20), (0.04, 0.89, 0.46), cw((0.04, 0.89)), PD), **_LOW), fp(4.6, 'out', arm_r=AR((0.38, 0.45, 0.18), (0.74, 0.52, 0.43), cw((0.74, 0.52)), PD), **_LOW), fp(9, 'out3', arm_r=AR((0.41, 0.41, 0.17), (0.80, 0.42, 0.43), cw((0.80, 0.42)), PD), **_LOW), fp(18)], contact=3)
clip('fp_thunder_2', 28, [fp(0), pc(5, 'out', TAIL), pc(6.4, 'in', ((0.38, 0.32, 0.05), (0.66, 0.66, 0.35), ccw((0.66, 0.66)))), pc(7.6, 'snap', LEFT), pc(9, 'lin', RH), pc(10.4, 'lin', LL), pc(11.8, 'lin', RR), pc(13.4, 'out', LU), cut(19, 'out3', (-0.18, 0.42, 0.31), (-0.58, 0.20, 0.79), (-0.4, 0.5, 0)), fp(28)], contact=7)
clip('fp_thunder_3', 42, [fp(0), pc(3.5, 'out', RH), *[pc(6.5 + i * 3, 'inout', q) for i, q in enumerate((LEFT, RH, LL, RR, LU, RL, LEFT))], cut(28, 'out', (-0.25, 0.38, 0.19), (-0.80, 0.28, 0.53), (0.4, 0.8, 0)), cut(29.4, 'in', (0.04, 0.56, 0.20), (-0.02, 0.88, 0.47), cw((-0.02, 0.88))), pc(30.6, 'out', RR), cut(35, 'out3', (0.41, 0.41, 0.18), (0.78, 0.44, 0.45), cw((0.78, 0.44))), fp(42)], contact=5)
clip('fp_thunder_4', 36, [fp(0), pc(6, 'out', ((0.20, 0.42, 0.36), (-0.06, 0.10, 0.99), (0, 0.99, -0.10))), pc(10, 'lin', UP), pc(11.4, 'in', MID), pc(12.4, 'lin', DOWN), cut(22, 'lin', (0.08, 0.50, 0.07), (-0.07, 0.99, 0.11), (0, 0.11, -0.99)), fp(36)], contact=11)
clip('fp_thunder_5', 30, [fp(0), pc(5, 'out', LOW), pc(7, 'in', ((0.20, 0.34, 0.0), (0.11, 0.99, 0.06), (0, 0.06, 0.99))), pc(8.6, 'snap', RISE), pc(11, 'out', TOP), cut(17, 'inout', (0.25, 0.40, 0.38), (0.03, -0.20, 0.98), (0, -0.98, -0.20)), fp(30)], contact=8)
clip('fp_thunder_6', 60, [fp(0), cut(6, 'out', (0.12, 0.46, 0.14), (0.0, 0.10, 0.99), (0, 0.99, -0.1)), cut(13, 'inout', (0.12, 0.45, 0.12), (0.0, 0.08, 1.0), (0, 0.99, -0.1)), pc(15.5, 'out', RH), pc(18, 'lin', LL), pc(20.5, 'lin', RH), pc(23, 'lin', LL), pc(25.5, 'lin', RR), pc(29.5, 'inout', UP), pc(31.5, 'lin', UP),
    cut(34, 'in3', (0.10, 0.50, 0.12), (-0.04, 0.52, -0.85), (0, 0.85, 0.5)), cut(46, 'lin', (0.10, 0.50, 0.10), (-0.04, 0.50, -0.86), (0, 0.86, 0.5)), fp(60)], contact=16)

# ---- Insect, from the eye: the blade lies back along the arm, and then the point is out there
_BK = ((0.27, 0.30, 0.16), (-0.06, 0.96, 0.26), (0.2, 0.2, -0.96))
def fs(t, x, z, out, e='lin', **o):
    d = _unit((x * .30 - .05, 1, z * .30 + .16)); a, b = _BK[0], (0.10 + x * .16, 0.66, 0.22 + z * .13)
    return cut(t, e, tuple(a[i] + (b[i] - a[i]) * out for i in range(3)), d, (.15, .15, -.97), arm_l=A((-0.34, 0.24 - .06 * out, 0.02), pole=(-0.8, -0.8, -0.4)), **o)
clip('fp_insect_1', 36, [fp(0), fs(4.5, 0, -.3, 0, 'out'), fs(8, 0, .3, .05, 'out'), fs(10, -.4, 0, 0, 'inout'), fs(11, -.6, -.2, 1, 'snap'), fs(12.2, .4, 0, .1), fs(13, .7, -.3, 1, 'snap'), fs(14.2, 0, 0, .1), fs(15, -.1, -.8, 1, 'snap'), fs(16.2, -.5, 0, .1), fs(17, -.9, -.4, 1, 'snap'), fs(18.2, .2, 0, .1), fs(19, .1, -.1, 1, 'snap'), fs(24, .1, -.3, .75, 'out3'), fp(36)], contact=10)
clip('fp_insect_2', 26, [fp(0), fs(5, .2, -.2, -.25, 'out'), fs(6.6, .2, -.2, -.35, 'in'), fs(7.6, -.1, 0, 1.12, 'snap'), fs(14, -.1, 0, 1.02, 'out3'), fp(26)], contact=7)
clip('fp_insect_3', 36, [fp(0), fs(6, 0, .2, -.15, 'out'), fs(7.2, 0, 1, 0, 'in'), *[q for i, (x, z) in enumerate(_HX) for q in (fs(8 + i * 1.6, x, z, 1, 'snap'), *([fs(8.9 + i * 1.6, *_HX[i + 1], .3)] if i < 5 else []))], fs(21, *_HX[5], .9, 'out3'), fp(36)], contact=8)
clip('fp_insect_4', 48, [fp(0), *[cut(4 + i * 3, 'inout', (.36 + (.05 if i % 2 else -.05), .34, .06), _unit((.34 if i % 2 else .16, .92, .10)), (.1, .1, -.98), arm_l=A((-0.36, 0.30, -.04), pole=(-0.8, -0.8, -0.4))) for i in range(7)], fs(25, .1, -1.1, -.1, 'out'), fs(26.4, .1, -1.2, -.2, 'in'), fs(27.6, -.1, 1.0, 1.10, 'snap'), fs(34, -.1, .9, 1.0, 'out3'), fp(48)], contact=6)

# ---- Serpent, from the eye: it comes in from the edges and never straight
_SO = dict(arm_l=A((-0.36, 0.28, 0.0), pole=(-0.8, -0.8, -0.4)))
def fz(t, s, z=0, e='inout'): return cut(t, e, (.30 + .10 * s, .38, .10 + z), _unit((.34 * s + .20, .86, .30 + z)), (.2 * s, .3, -.9), **_SO)
clip('fp_serpent_1', 32, [fp(0), fz(3, 1, 0, 'out'), fz(6, -1, .04), fz(9, 1), pc(12, 'out', TAIL), cut(13.6, 'in', (.08, .56, .17), _unit((.02, .90, .42)), ccw((.02, .90))), pc(15, 'out', LEFT), cut(21, 'out3', (-.24, .42, .20), _unit((-.80, .32, .50)), ccw((-.80, .32))), fp(32)], contact=13)
clip('fp_serpent_2', 30, [fp(0), cut(3.6, 'out', (.38, .28, .02), _unit((.36, .92, .12)), (.2, .1, -.97), **_SO), fz(6, 1.3), pc(8.5, 'inout', TAIL), cut(10.2, 'snap', (-.06, .52, .30), _unit((-.44, .72, .54)), ccw((-.44, .72))), cut(12, 'out', (-.26, .42, .30), _unit((-.80, .34, .50)), ccw((-.80, .34))), cut(17, 'out3', (-.27, .40, .28), _unit((-.82, .24, .52)), ccw((-.82, .24))), fp(30)], contact=9)
clip('fp_serpent_3', 48, [fp(0), pc(3.5, 'out', RH), *[pc(7.5 + i * 4, 'inout', q) for i, q in enumerate((LEFT, RH, LL, RR, LU))], pc(27, 'inout', RL), cut(30, 'in', (.32, .48, .20), _unit((.50, .72, .48)), ccw((.50, .72))), cut(32, 'snap', (.0, .34, .06), _unit((-.46, .80, .38)), ccw((-.46, .80))), cut(38, 'out3', (-.01, .33, .05), _unit((-.48, .78, .38)), ccw((-.48, .78))), fp(48)], contact=6)
clip('fp_serpent_4', 36, [fp(0), cut(4.5, 'out', (.40, .30, .02), _unit((.40, .88, .16)), (.2, .2, -.95), **_SO), pc(8, 'inout', RH), pc(10.4, 'snap', LL), pc(12.6, 'inout', LU), pc(15, 'snap', RR), cut(21, 'out3', (.41, .41, .16), _unit((.80, .42, .43)), cw((.80, .42))), fp(36)], contact=9)
clip('fp_serpent_5', 60, [fp(0), fz(3, 1, 0, 'out'), *[pc(7 + i * 5.6, 'inout', q) for i, q in enumerate((RR, LL, RH, LEFT, RL, LU))], cut(39, 'out', (-.24, .36, .12), _unit((-.78, .40, .40)), (.4, .8, 0)), cut(40.6, 'in', (.04, .57, .19), _unit((-.02, .90, .44)), cw((-.02, .90))), pc(42, 'out', RR), cut(48, 'out3', (.41, .41, .18), _unit((.80, .42, .43)), cw((.80, .42))), fp(60)], contact=6)

# ---- the boulder, from the eye
clip('fp_boulder_ready', 44, [cut(0, 'inout', (.13, .40, .40), _unit((-.04, -.30, .95)), (0, .95, .3), arm_l=A((.02, .38, .30), pole=(-.9, -.2, -.6))), cut(22, 'inout', (.13, .38, .425), _unit((-.04, -.38, .92)), (0, .92, .38), arm_l=A((.02, .36, .325), pole=(-.9, -.2, -.6))), cut(44, 'inout', (.13, .40, .40), _unit((-.04, -.30, .95)), (0, .95, .3), arm_l=A((.02, .38, .30), pole=(-.9, -.2, -.6)))], loop=True)
_BH = dict(arm_l=A((-.02, .46, .02), pole=(-.9, -.2, -.8)))
clip('fp_boulder_cut', 24, [cut(0, 'inout', (.13, .40, .40), _unit((-.04, -.30, .95)), (0, .95, .3), arm_l=A((.02, .38, .30), pole=(-.9, -.2, -.6))), cut(2.6, 'out', (.13, .34, .45), _unit((-.04, -.52, .85)), (0, .85, .52)), cut(4.2, 'in', *MID, **_BH), cut(5.2, 'lin', *DOWN, **_BH), cut(11, 'out3', (.08, .52, .13), _unit((-.07, .96, .24)), (0, .24, -.96), **_BH), cut(24, 'inout', (.13, .40, .40), _unit((-.04, -.30, .95)), (0, .95, .3), arm_l=A((.02, .38, .30), pole=(-.9, -.2, -.6)))])
clip('fp_boulder_split', 44, [cut(0, 'inout', (.13, .40, .40), _unit((-.04, -.30, .95)), (0, .95, .3), arm_l=A((.02, .38, .30), pole=(-.9, -.2, -.6))), cut(3, 'out', (.13, .32, .47), _unit((-.04, -.62, .78)), (0, .78, .62)), cut(4.6, 'in', *MID, **_BH), cut(5.6, 'lin', (.08, .53, .06), _unit((-.07, .99, .04)), (0, .04, -.99), **_BH), cut(22, 'out3', (.08, .52, .05), _unit((-.07, .99, .02)), (0, .02, -.99), **_BH), fp(44)])

# ---- the gourd, from the eye: held up by the neck, or in front of the face with its belly away
def fg(t, x=0, z=0): return fp(t, arm_r=A((.30 + x, .50, .06 + z), pole=(.9, -.2, -.8), blade=_unit((-.16, .10, .98)), edge=(1, 0, .1)), arm_l=A((-.36, .20, -.30), pole=PL))
clip('fp_gourd_hold', 60, [fg(0), fg(30, .004, .012), fg(60)], loop=True)
def fb(t, b, w=0): return fp(t, 'lin', arm_r=A((.10 + w, .47 - .03 * b, .23 - .02 * b), pole=(1, -.1, -.6), blade=_unit((-.12, -.92, .30)), edge=(1, 0, .1)), arm_l=A((-.15 + w, .62 - .03 * b, .10 - .02 * b), pole=(-1, -.1, -.6)))
clip('fp_gourd_blow', 40, [fb(0, .55), fb(7, 0), fb(13, .9), fb(17, 1, .006), fb(21, .9, -.006), fb(25, 1, .006), fb(30, .85, -.005), fb(40, .55)], loop=True)

for _n in ('moon_idle', 'moon_walk', 'moon_run', 'drum_idle', 'bloater_idle', 'bloater_walk', 'lasher_idle', 'lasher_walk', 'sinker_idle', 'sinker_walk', 'spitter_idle', 'spitter_walk', 'gnawer_idle', 'gnawer_run', 'brute_idle', 'brute_walk', 'stalker_idle', 'stalker_walk', 'stalker_run', 'howler_idle', 'howler_walk'): CLIPS[_n]['layer'] = 'living'
for _n in ('teacher_idle', 'demon_idle', 'demon_walk', 'demon_run'): CLIPS[_n]['layer'] = 'living'
