from mathutils import Vector as V

camera = V((0, -0.074, 0.832)), V((3.75, -5, 0.81)), 2.54


def highlight(x, y, z, arm, leg):
    return (
        arm * max(0, 1 - ((z - 1.153) / 0.152) ** 2) * min(1, max(0, (0.025 - y) * 18))
    )


def posture(q):
    return V((0, 0.027, 0.86)), -1.7 * q, -3 * q, lambda s: V((s * 0.156, 0.037, 0.091))


def equipment(q, P, R):
    pass


def scapula(s, q):
    return V((s * 0.01, -0.013 * q, 0.004 * q))


def target(s, q, A, u, l):
    a = radians(12 + 117 * q)
    e = A + V((s * 0.092, -0.041 * q, -sqrt(u * u - 0.092**2 - (0.041 * q) ** 2)))
    g = e + V((0, -sin(a), -cos(a))) * l
    axis = V((0, -cos(a), sin(a)))
    return g, e - A, axis, -s, dumbbell(s, g, axis)
