from mathutils import Vector as V


def highlight(x, y, z, arm, leg):
    return (
        arm * max(0, 1 - ((z - 1.164) / 0.138) ** 2) * min(1, max(0, (y + 0.012) * 23))
    )


camera = V((0, 0.062, 0.987)), V((5, -1.77, 1.05)), 3.03
station = 0.883
wheel = V((0, 0.695, 1.823))


def posture(q):
    return (
        V((0, 0.133, 0.82)),
        35 - 1 * q,
        31,
        lambda s: V((s * 0.147, 0.062 + 0.145 * s, 0.091)),
    )


def scapula(s, q):
    return V((s * 0.01, -0.019, 0.025))


def elbow(s, q):
    a = V((0, 0.133, 0.82)) + rx(35 - q) @ V((s * 0.19, 0.003, 0.44)) + scapula(s, q)
    return a + V((s * 0.018, -0.226, 0.1342))


def pole(s, q):
    return V((s * 0.018, -0.226, 0.1342))


def hand(q):
    a = radians(-38 + 91 * q)
    dx = -0.073 + 0.102 * q
    l = sqrt(0.303**2 - dx**2)
    return elbow(1, q) + V((dx, -sin(a) * l, cos(a) * l))


def split(q):
    g = hand(q)
    v = (wheel - V((0, g.y, g.z))).normalized()
    return V((0, g.y, g.z)) + v * sqrt(0.298**2 - g.x**2)


def equipment(q, P, R):
    p = split(q)
    d = (wheel - p).normalized()
    tower(station, 1.91, (wheel - p).length - (wheel - split(0)).length)
    box("floor", V((0, station, 0.038)), (0.6, 0.489, 0.076))
    box(
        "boom",
        V((0, (station + wheel.y) * 0.5, 1.897)),
        (0.08, abs(station - wheel.y) + 0.125, 0.071),
        rubber,
    )
    disc("wheel", wheel, X, 0.068, 0.04, steel)
    rod("Cable", wheel - d * 0.057, p, 0.005, white)
    disc("clip", p, d, 0.019, 0.05, violet)


def target(s, q, A, u, l):
    g = hand(q)
    g.x *= s
    axis = (split(q) - g).normalized()
    rod("cord" + str(s), split(q), g + axis * 0.052, 0.015, rubber)
    ball("knob" + str(s), g - axis * 0.067, (0.055,) * 3, dark)
    return g, pole(s, q), axis, s, disc("rope" + str(s), g, axis, 0.016, 0.119, rubber)
