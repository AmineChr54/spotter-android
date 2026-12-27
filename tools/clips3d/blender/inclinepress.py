from mathutils import Vector as V

top = True


def highlight(x, y, z, arm, leg):
    return (
        (1 - arm)
        * max(0, 1 - ((z - 1.228) / 0.098) ** 2)
        * min(1, max(0, (-y - 0.04) * 14))
    )


camera = V((0, 0.026, 0.678)), V((3.7, -5, 1.45)), 2.34
pelvis = 0.78
deep = True


def posture(q):
    return V((0, 0, 0.49)), -60, -53, lambda s: V((s * 0.238, -0.487, 0.091))


def equipment(q, P, R):
    benchpad(P, -60)


def scapula(s, q):
    return Z * 0.015 * q


def target(s, q, A, u, l):
    g = V((s * (0.403 - 0.235 * q), 0.232 + 0.13 * q, 0.881 + 0.4 * q))
    axis = (X - Y * s * 0.26).normalized()
    return g, X * s - 0.54 * Y - 0.4 * Z, axis, 1, dumbbell(s, g, axis)
