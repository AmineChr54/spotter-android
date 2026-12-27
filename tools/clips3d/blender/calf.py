from mathutils import Vector as V

camera = V((0, -0.303, 0.675)), V((5, -2.36, 1.128)), 2.115
deep = True


def highlight(x, y, z, arm, leg):
    return (
        leg * max(0, 1 - ((z - 0.321) / 0.144) ** 2) * min(1, max(0, (y - 0.021) * 18))
    )


def shoe_angle(q):
    return -11 + 37 * q


def ankle(q):
    return V((0, -0.588, 0.151)) + rx(shoe_angle(q)) @ V((0, 0.154, 0.091))


def posture(q):
    return V((0, 0, 0.605)), 12 - q * 3, 11, lambda s: ankle(q) + s * X * 0.12


def scapula(s, q):
    return O


def pad(q):
    k = ik(
        V((0.092, 0, 0.605)),
        ankle(q) + X * 0.12,
        -Y + X * 0.06,
        0.415503309,
        0.359836074,
    )
    return V((0, -0.333, 0.605 + 0.8 * (k.z - 0.605) + 0.112))


def contact(q, P, soles, points):
    return [
        list(
            o.matrix_world @ o.data.vertices[44].co
            - cache["step"].matrix_world.translation
            - Z * 0.028
        )
        for o in soles
    ]


def equipment(q, P, R):
    box("Seat", P - Y * 0.059 - Z * 0.125, (0.326, 0.297, 0.083), rubber, bev=0.025)
    box("stand", V((0, 0, 0.227)), (0.17, 0.145, 0.454))
    box("floor", V((0, -0.32, 0.031)), (0.112, 0.982, 0.062))
    box("foot", V((0, 0.089, 0.03)), (0.531, 0.089, 0.06))
    box("step", V((0, -0.588, 0.123)), (0.413, 0.076, 0.056), rubber)
    box("block", V((0, -0.588, 0.063)), (0.374, 0.073, 0.092))
    p = pad(q)
    box("cushion", p, (0.371, 0.138, 0.096), rubber, bev=0.034)
    a = p + Z * 0.096
    rod("arm", a, a - Y * 0.411, 0.033)
    rod("bearing", a - Y * 0.411, V((0, -0.744, 0.065)), 0.03, rubber)
    rod("slider", V((0, -0.744, 0.044)), V((0, -0.744, 0.592)), 0.042, dark)
    c = a - Y * 0.337
    disc("axle", c, X, 0.024, 0.601, steel)
    for s in (-1, 1):
        t = str(s)
        disc("weight" + t, c + s * 0.167 * X, X, 0.133, 0.079, dark)
        disc("ring" + t, c + s * 0.211 * X, X, 0.071, 0.011, violet)
        rod("post" + t, a, a + X * s * 0.094, 0.015)


def target(s, q, A, u, l):
    return sidegrip(s, pad(q) + Z * 0.096 + X * s * 0.147, X, 1, Y + X * s * 0.53)
