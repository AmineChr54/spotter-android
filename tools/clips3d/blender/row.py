from mathutils import Vector as V


def highlight(x, y, z, arm, leg):
    return (
        (1 - arm)
        * max(0, 1 - ((z - 1.11) / 0.18) ** 2)
        * min(1, max(0, (y + 0.03) * 14))
        * min(1, max(0, (abs(x) - 0.025) * 11))
    )


camera = V((0, -0.013, 0.65)), V((5, 3.8, 1.98)), 2.23
pelvis = 0.86


def posture(q):
    return V((0, 0.135, 0.779)), 51 - 1 * q, 47, lambda s: V((s * 0.213, 0.433, 0.091))


def scapula(s, q):
    return V((0.03 * s, 0.042 * q - 0.018, 0.032 * q))


def equipment(q, P, R):
    r = rx(51)
    p = P + r @ V((0, -0.168, 0.181))
    box("pad", p, (0.278, 0.08, 0.56), rubber, r, 0.03)
    box("spine", p - r @ Y * 0.061, (0.14, 0.043, 0.55), dark, r)
    for i, y in enumerate((-0.557, 0.147)):
        a = V((0, y, 0.034))
        box("base" + str(i), a, (0.44, 0.078, 0.068), rubber)
        rod(
            "brace" + str(i), a, p + r @ V((0, -0.074, 0.146 * (-1) ** i)), 0.032, steel
        )


def target(s, q, A, u, l):
    g = A + V((s * (0.047 + 0.056 * q), 0.021 + 0.176 * q, -0.558 + 0.323 * q))
    return g, Y + 0.66 * Z + X * s * 0.42, Y, s, dumbbell(s, g, Y)
