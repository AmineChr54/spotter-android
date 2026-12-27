from mathutils import Vector as V

curl = True
fabric = 0.0


def highlight(x, y, z, arm, leg):
    return (
        leg
        * max(0, 1 - ((z - 0.563) / 0.091) ** 2)
        * min(1, max(0, (0.615 - z) / 0.027))
        * min(1, max(0, (y - 0.013) * 19))
    )


camera = V((0, -0.209, 0.713)), V((5, -2.36, 1.31)), 2.22
deep = True
pivot = V((0, -0.41550331, 0.591))


def shoe_angle(q):
    return -81 + 90 * (q if curl else 1 - q)


def ankle(q):
    return pivot - rx(shoe_angle(q)) @ Z * 0.35983607


def posture(q):
    return V((0, 0, 0.591)), -9, -4, lambda s: ankle(q) + s * X * 0.092


def knee_pole(s, q):
    return Z


def scapula(s, q):
    return O


def equipment(q, P, R):
    box("Seat", P + V((0, -0.105, -0.121)), (0.397, 0.436, 0.075), rubber, bev=0.028)
    box("pad", P + R @ V((0, 0.145, 0.266)), (0.36, 0.086, 0.626), rubber, R, 0.031)
    box("stand", V((0, 0, 0.237)), (0.21, 0.172, 0.475))
    box("frame", V((0, -0.16, 0.045)), (0.588, 0.856, 0.09), rubber)
    rod("strut", P + V((0, 0.145, -0.113)), P + R @ V((0, 0.202, 0.455)), 0.035)
    if curl:
        disc("restraint", V((0, -0.282, 0.708)), X, 0.061, 0.437, rubber)
    r = rx(shoe_angle(q))
    a = ankle(q) + r @ V((0, 0.091 if curl else -0.091, 0.084))
    disc("roller", a, X, 0.051, 0.445, rubber)
    s = -1
    p = pivot + X * 0.245 * s
    rod("link", p, a + X * 0.245 * s, 0.029, steel)
    rod("sleeve", a + X * 0.215 * s, a + X * 0.245 * s, 0.023)
    rod("post", p, V((p.x, p.y, 0.079)), 0.036, dark)
    disc("pivot", p, X, 0.088, 0.09, rubber)
    disc("cap", p - 0.052 * X, X, 0.042, 0.016, violet)
    if curl:
        rod("hold", p, V((p.x, -0.282, 0.708)), 0.023)
    for t in (-1, 1):
        rod(
            "side" + str(t),
            V((t * 0.241, -0.05, 0.462)),
            V((t * 0.241, -0.05, 0.618)),
            0.022,
        )


def leg_parts(s, q, B, K, F):
    assert (K - pivot - X * s * 0.092).length < 0.001


def contact(q, P, soles, points):
    r = rx(-shoe_angle(q))
    return [
        list(r @ (V(v) - cache["roller"].matrix_world.translation) + Z * 0.175)
        for v in points
    ]


def target(s, q, A, u, l):
    return sidegrip(s, V((s * 0.241, -0.121, 0.618)), Y, s)
