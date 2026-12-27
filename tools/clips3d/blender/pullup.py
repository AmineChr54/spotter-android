from mathutils import Vector as V


def highlight(x, y, z, arm, leg):
    return (
        (1 - arm)
        * max(0, 1 - ((z - 1.11) / 0.18) ** 2)
        * min(1, max(0, (y + 0.03) * 14))
        * min(1, max(0, (abs(x) - 0.025) * 11))
    )


camera = V((0, 0, 1.173)), V((2.3, 5, 0.64)), 3.43


def posture(q):
    P = V((0, 0.026 + 0.055 * q, 0.974 + 0.49 * q))
    return P, -3 - 5 * q, 0, lambda s: P + V((s * 0.106, 0.117, -0.75))


def scapula(s, q):
    return V((s * 0.014, 0.012 * q, 0.071 - 0.082 * q))


def contact(q, P, soles, points):
    return [list(V(v) - P + Z * 0.841 - Y * 0.117) for v in points]


def equipment(q, P, R):
    disc("fixed", V((0, -0.074, 2.0)), X, 0.016, 1.45, steel)
    for s in (-1, 1):
        p = V((s * 0.697, -0.074, 0))
        t = str(s)
        box("post" + t, p + Z * 0.999, (0.063, 0.073, 1.998), rubber)
        box("base" + t, p + Z * 0.034, (0.107, 0.826, 0.068))
        disc("joint" + t, p + Z * 2, X, 0.048, 0.08, violet)


def target(s, q, A, u, l):
    return sidegrip(s, V((s * 0.375, -0.074, 2)), X, 1, V((s * 0.4, 0.26, -1)))
