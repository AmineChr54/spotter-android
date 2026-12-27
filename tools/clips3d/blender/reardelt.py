from mathutils import Vector as V


def highlight(x, y, z, arm, leg):
    return (
        min(1, max(0, (y + 0.026) * 20))
        * arm
        * max(0, 1 - ((z - 1.287) / 0.121) ** 2)
        * min(1, max(0, (abs(x) - 0.154) * 14))
    )


camera = V((0, -0.209, 0.806)), V((2, 5, 1.1)), 2.55
deep = True


def posture(q):
    return V((0, 0, 0.509)), 6, 3, lambda s: V((s * 0.19, -0.483, 0.091))


def scapula(s, q):
    return V((s * 0.006, 0.036 * q - 0.022, 0))


def equipment(q, P, R):
    box("Seat", P - Y * 0.067 - Z * 0.127, (0.32, 0.306, 0.088), rubber, bev=0.031)
    box("pad", P + R @ V((0, -0.169, 0.245)), (0.249, 0.082, 0.35), rubber, R, 0.03)
    box("post", V((0, -0.82, 0.748)), (0.24, 0.176, 1.496))
    box("beam", V((0, -0.417, 1.477)), (0.118, 0.898, 0.078), rubber)
    box("cross", V((0, -0.043, 1.478)), (0.498, 0.096, 0.073), rubber)
    box("floor", V((0, -0.342, 0.038)), (0.087, 1.135, 0.076))
    for i, y in enumerate((-0.8, 0.123)):
        box("base" + str(i), V((0, y, 0.041)), (0.56, 0.112, 0.082), rubber)
    rod("seat post", V((0, -0.072, 0.053)), V((0, -0.072, 0.35)), 0.046)
    rod("pad mount", V((0, -0.82, 0.75)), V((0, -0.249, 0.75)), 0.036)


def target(s, q, A, u, l):
    t = str(s)
    p = V((s * 0.196, -0.043, 1.536))
    a = radians(-5 + 96 * q)
    v = V((s * sin(a), -cos(a), 0))
    h = p + 0.538 * v
    disc("hinge" + t, p, Z, 0.057, 0.063, violet)
    rod("swing" + t, p, h, 0.024)
    rod("lower" + t, h, h - Z * 0.468, 0.022)
    g = h - Z * 0.63
    return (
        g,
        X * s * cos(a) + Y * sin(a) - Z * 0.63,
        Z,
        s,
        disc("grip" + t, g, Z, 0.017, 0.333, rubber),
    )
