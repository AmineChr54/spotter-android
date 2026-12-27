from mathutils import Vector as V

camera = V((0, -0.055, 0.621)), V((4, -2.4, 0.85)), 2.08


def highlight(x, y, z, arm, leg):
    return (
        arm * max(0, 1 - ((z - 1.17) / 0.127) ** 2) * min(1, max(0, (0.005 - y) * 24))
    )


def posture(q):
    return (
        V((0, 0, 0.49)),
        -31 + q * 0.9,
        -16 + q * 3,
        lambda s: V((s * 0.18, -0.46, 0.091)),
    )


def scapula(s, q):
    return V((s * 0.012, -0.008 * q, 0.004 * q))


def equipment(q, P, R):
    box("Seat", V((0, -0.125, 0.365)), (0.314, 0.33, 0.083), rubber, bev=0.032)
    r = rx(-31)
    box("Pad", P + r @ V((0, 0.144, 0.334)), (0.303, 0.085, 0.85), rubber, r, 0.031)
    box("Pad edge", P + r @ V((0, 0.19, 0.334)), (0.28, 0.023, 0.82), dark, r)
    for i, y in enumerate((-0.29, 0.46)):
        box("Base" + str(i), V((0, y, 0.033)), (0.49, 0.08, 0.066), rubber)
        rod("brace" + str(i), V((0, y, 0.05)), V((0, -0.08, 0.332)), 0.034, steel)
    rod("strut", V((0, 0.46, 0.05)), V((0, 0.34, 0.692)), 0.028, steel)


def target(s, q, A, u, l):
    ang = radians(12 + 124 * q)
    G = (
        A
        + V((s * 0.111, -0.021 * q, -sqrt(u * u - 0.111**2 - (0.021 * q) ** 2)))
        + l * V((0, -sin(ang), -cos(ang)))
    )
    t = str(s)
    handle = disc("Bar" + t, G, X, 0.016, 0.17, steel)
    for j in (-1, 1):
        p = G + X * j * 0.105
        n = t + str(j)
        disc("Bell" + n, p, X, 0.093, 0.057, rubber)
        disc("Lip" + n, p + X * j * 0.03, X, 0.077, 0.007, dark)
        disc("Ring" + n, p + X * j * 0.034, X, 0.036, 0.005, violet)
        disc("Cap" + n, p + X * j * 0.039, X, 0.024, 0.009, steel)
    return G, V((s * 0.22, cos(ang * 0.5), -sin(ang * 0.5))), X, -1, handle
