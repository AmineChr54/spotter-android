from mathutils import Vector as V

camera = V((-0.055, -0.05, 0.934)), V((2.1, -6, 1.05)), 2.84


def highlight(x, y, z, arm, leg):
    return (
        arm * max(0, 1 - ((z - 1.287) / 0.121) ** 2) * min(1, max(0, (x - 0.154) * 14))
    )


def posture(q):
    return V((0, 0.025, 0.86)), 2 + 2 * q, 1, lambda s: V((s * 0.157, 0.041, 0.091))


def scapula(s, q):
    return V((s * 0.012, 0, 0.041 * q if s > 0 else 0))


def hand(q):
    angle = radians(-5 + 94 * q)
    return V(
        (0.202 + 0.513 * sin(angle), -0.204, 1.297 + 0.04 * q - 0.513 * cos(angle))
    )


def equipment(q, P, R):
    g = hand(q)
    wheel = V((-0.481, -0.204, 0.154))
    box("Sill", V((-0.779, -0.204, 0.052)), (0.48, 0.16, 0.056), rubber)
    rise = (g - wheel).length - (hand(0) - wheel).length
    tower(-0.204, 1.742, rise)
    for n, o in cache.items():
        if n.startswith(("Rail", "Guide", "Top", "Plate", "Stack")):
            o.location.x -= 0.779
    for s in (-1, 1):
        box(
            "Base" + str(s),
            V((-0.779 + s * 0.209, -0.204, 0.035)),
            (0.092, 0.58, 0.07),
            rubber,
        )
    disc("Swivel", wheel, Y, 0.064, 0.04, steel)
    disc("Axle", wheel, Y, 0.024, 0.052, violet)
    rod("Mount", wheel, wheel - 0.12 * X, 0.034, rubber)
    d = (wheel - g).normalized()
    rod("Cable", wheel - d * 0.054, g + d * 0.103, 0.005, white)
    for s in (-1, 1):
        rod("Strap" + str(s), g + s * 0.072 * Y, g + d * 0.103, 0.009, rubber)
    disc("Stop", g + d * 0.109, d, 0.02, 0.035, violet)


def target(s, q, A, u, l):
    if s < 0:
        g = V((-0.489, -0.147, 1.12))
        rod("Bracket", g - 0.1 * Z, g - 0.1 * Z - 0.057 * Y - 0.08 * X, 0.017)
        return g, V((-0.24, 0.4, -1)), Z, -1, disc("Support", g, Z, 0.017, 0.217, dark)
    g = hand(q)
    return g, V((0, 1, 0.07)), Y, 1, disc("Handle", g, Y, 0.016, 0.155, steel)
