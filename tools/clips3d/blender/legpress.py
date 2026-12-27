from mathutils import Vector as V

top = True
pelvis = 1.72
fabric = 0.19


def highlight(x, y, z, arm, leg):
    return (
        leg * max(0, 1 - ((z - 0.646) / 0.18) ** 2) * min(1, max(0, (-y + 0.025) * 15))
    )


camera = V((0, -0.08, 0.656)), V((5, 1.65, 1.29)), 2.29


def shoe_angle(q):
    return -135


def ankle(q):
    return V((0, 0, 0.354)) + rx(45) @ Z * (0.536 + 0.228 * q)


def posture(q):
    return V((0, 0, 0.354)), -46, -32, lambda s: ankle(q) + s * X * 0.17


def knee_pole(s, q):
    return Z + X * s * 0.045


def scapula(s, q):
    return O


def equipment(q, P, R):
    r = rx(45)
    u = r @ Z
    box("seat", P - Z * 0.118 - Y * 0.068, (0.38, 0.266, 0.084), rubber, bev=0.025)
    box("pad", P + R @ V((0, 0.145, 0.35)), (0.365, 0.09, 0.849), rubber, R, 0.031)
    box("base", V((0, -0.06, 0.042)), (0.62, 1.61, 0.084))
    rod("back support", V((0, 0.58, 0.076)), V((0, 0.54, 0.69)), 0.044)
    p = ankle(q) + u * 0.12
    box("sled", p, (0.64, 0.473, 0.058), rubber, r, 0.012)
    for s in (-1, 1):
        t = str(s)
        b_ = V((s * 0.314, -0.046, 0.102))
        rod("guide" + t, b_, b_ + u * 1.319, 0.031)
        rod(
            "rail foot" + t,
            b_ + u * 1.303,
            V((s * 0.314, -0.818, 0.055)),
            0.029,
            rubber,
        )
        a = p + s * X * 0.317 - r @ Y * 0.207
        disc("axle" + t, a + X * s * 0.119, X, 0.029, 0.285, steel)
        disc("weight" + t, a + X * s * 0.104, X, 0.176, 0.085, dark)
        disc("mark" + t, a + X * s * 0.15, X, 0.069, 0.012, violet)
        rod(
            "grip post" + t,
            V((s * 0.264, -0.065, 0.07)),
            V((s * 0.264, -0.065, 0.359)),
            0.021,
        )


def contact(q, P, soles, points):
    sled = cache["sled"]
    return [
        list(rx(135) @ (V(v) - sled.matrix_world.translation) - Z * 0.029)
        for v in points
    ]


def target(s, q, A, u, l):
    return sidegrip(s, V((s * 0.264, -0.135, 0.359)), Y, s, Y + X * s * 0.6)


deep = True
