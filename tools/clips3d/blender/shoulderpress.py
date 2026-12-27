from mathutils import Vector as V

top = True


def highlight(x, y, z, arm, leg):
    return (
        arm
        * max(0, 1 - ((z - 1.287) / 0.121) ** 2)
        * min(1, max(0, (abs(x) - 0.154) * 14))
    )


camera = V((0, -0.076, 0.79)), V((2.35, -5, 1.05)), 2.55
deep = True


def posture(q):
    return V((0, 0, 0.49)), -9, -3, lambda s: V((s * 0.19, -0.48, 0.091))


def equipment(q, P, R):
    benchpad(P, -9, True, 0.69, 0.27)


def scapula(s, q):
    return Z * 0.055 * q


def target(s, q, A, u, l):
    g = V((s * (0.437 - 0.259 * q), -0.112 + 0.138 * q, 1.105 + 0.436 * q))
    axis = (X - Y * s * 0.23).normalized()
    return g, X * s - 0.41 * Y - 0.7 * Z, axis, 1, dumbbell(s, g, axis)
