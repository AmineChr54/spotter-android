from mathutils import Vector as V

top = True


def highlight(x, y, z, arm, leg):
    return (
        (1 - arm)
        * max(0, 1 - ((z - 1.228) / 0.098) ** 2)
        * min(1, max(0, (-y - 0.04) * 14))
    )


camera = V((0, 0.109, 0.791)), V((4.8, -4.21, 1.68)), 2.68
deep = True


def posture(q):
    return V((0, 0, 0.49)), -36, -29, lambda s: V((s * 0.19, -0.49, 0.091))


def scapula(s, q):
    return Z * 0.015 * q - Y * 0.01 * q


def equipment(q, P, R):
    benchpad(P, -36)
    box("floor", V((0, 0.29, 0.032)), (0.112, 1.298, 0.064))
    box("beam", V((0, 0.78, 0.041)), (1.09, 0.121, 0.082), rubber)


def target(s, q, A, u, l):
    t = str(s)
    p = V((s * 0.507, 0.78, 1.41))
    box("upright" + t, p - Z * 0.689, (0.076, 0.089, 1.378), rubber)
    disc("pivot" + t, p, X, 0.069, 0.116, steel)
    a = p + rx(-24 * q) @ V((0, -0.729, -0.446))
    rod("lever" + t, p, a, 0.037, rubber)
    g = a - X * s * 0.171
    disc("gripbar" + t, g + X * s * 0.085, X, 0.017, 0.24, steel)
    c = a.lerp(p, 0.46)
    disc("horn" + t, c + X * s * 0.172, X, 0.027, 0.338, steel)
    disc("plate" + t, c + X * s * 0.122, X, 0.178, 0.098, dark)
    disc("inset" + t, c + X * s * 0.174, X, 0.14, 0.012, rubber)
    disc("hub" + t, c + X * s * 0.188, X, 0.047, 0.018, violet)
    return sidegrip(s, g, X, 1, X * s - 0.32 * Y - 0.95 * Z)
