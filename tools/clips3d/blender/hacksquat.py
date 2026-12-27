from mathutils import Vector as V

top = True
fabric = 0.19


def highlight(x, y, z, arm, leg):
    return (
        leg * max(0, 1 - ((z - 0.646) / 0.18) ** 2) * min(1, max(0, (-y + 0.025) * 15))
    )


camera = V((0, 0.023, 0.765)), V((5, -2.14, 1.21)), 2.55
deep = True
pelvis = 1.28
F = V((0, -0.585, 0.286))


def shoe_angle(q):
    return -45


def posture(q):
    return (
        F + rx(-45) @ V((0, 0.159, 0.433 + 0.31 * q)),
        -45,
        -33,
        lambda s: F + s * X * 0.174,
    )


def knee_pole(s, q):
    return -Y + X * s * 0.13


def contact(q, P, soles, points):
    return [
        list(rx(45) @ (V(v) - cache["platform"].matrix_world.translation) - Z * 0.034)
        for v in points
    ]


def scapula(s, q):
    return O


def equipment(q, P, R):
    box("platform", F - R @ Z * 0.125, (0.636, 0.545, 0.068), rubber, R)
    box("floor", V((0, 0.04, 0.045)), (0.654, 1.655, 0.09))
    box("pad", P + R @ V((0, 0.141, 0.266)), (0.383, 0.087, 0.8), rubber, R, 0.034)
    box("sled", P + R @ V((0, 0.211, 0.266)), (0.547, 0.071, 0.754), dark, R)
    for s in (-1, 1):
        t = str(s)
        a = F + R @ V((s * 0.253, 0.37, 0.09))
        h = a + R @ Z * 1.251
        rod("guide" + t, a, h, 0.029)
        rod("brace" + t, h, V((h.x, h.y, 0.064)), 0.036, rubber)
        rod(
            "toe" + t,
            F + R @ V((s * 0.238, -0.078, -0.143)),
            V((s * 0.238, -0.66, 0.061)),
            0.04,
        )
        rod("foot" + t, a, V((a.x, a.y, 0.062)), 0.031)
        box(
            "pad" + t,
            P + R @ V((s * 0.163, 0.012, 0.553)),
            (0.131, 0.332, 0.093),
            rubber,
            R,
            0.035,
        )
        p = P + R @ V((s * 0.24, 0.215, 0.419))
        disc("axle" + t, p + X * s * 0.149, X, 0.026, 0.32, steel)
        disc("weight" + t, p + X * s * 0.135, X, 0.173, 0.089, dark)
        disc("ring" + t, p + X * s * 0.183, X, 0.066, 0.015, violet)


def target(s, q, A, u, l):
    r = rx(-45)
    g = A + r @ V((s * 0.035, -0.219, 0.024))
    rod("attach" + str(s), g + r @ Z * 0.075, g + r @ V((0, 0.103, 0.096)), 0.02)
    return sidegrip(s, g, r @ Z, s, X * s * 0.41 - Z)
