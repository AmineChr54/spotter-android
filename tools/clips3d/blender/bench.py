from mathutils import Vector as V

top = True


def highlight(x, y, z, arm, leg):
    return (
        (1 - arm)
        * max(0, 1 - ((z - 1.228) / 0.098) ** 2)
        * min(1, max(0, (-y - 0.04) * 14))
    )


camera = V((0, 0.14, 0.586)), V((4, -4.7, 2.1)), 2.59
pelvis = 0.78


def posture(q):
    return V((0, 0, 0.535)), -90, -86, lambda s: V((s * 0.314, -0.372, 0.091))


def scapula(s, q):
    return Z * (0.01 * q)


def equipment(q, P, R):
    benchpad(P, -90, False, 1.14, 0.263)
    for s in (-1, 1):
        p = V((s * 0.51, 0.69, 0))
        t = str(s)
        box("rack" + t, p + Z * 0.62, (0.061, 0.071, 1.24), rubber)
        box("baseRack" + t, p + Z * 0.031 - Y * 0.165, (0.102, 0.67, 0.062))
        box("hook" + t, p + Z * 1.03 - Y * 0.077, (0.062, 0.116, 0.041), steel)
        box("lip" + t, p + Z * 1.051 - Y * 0.126, (0.062, 0.023, 0.06), violet)
    box("rear", V((0, 0.79, 0.055)), (1.05, 0.076, 0.083))


def target(s, q, A, u, l):
    p = V((0, 0.32 + 0.119 * q, 0.69 + 0.384 * q))
    g = p + X * s * 0.362
    t = str(s)
    if s < 0:
        disc("bar", p, X, 0.014, 1.36, steel)
    disc("sleeve" + t, p + X * s * 0.792, X, 0.026, 0.29, steel)
    disc("plate" + t, p + X * s * 0.697, X, 0.195, 0.065, rubber)
    disc("rim" + t, p + X * s * 0.732, X, 0.159, 0.009, dark)
    disc("hub" + t, p + X * s * 0.74, X, 0.068, 0.015, violet)
    return sidegrip(s, g, X, 1, X * s - 0.54 * Y - 0.4 * Z)
