from mathutils import Vector as V

camera = V((0, -0.23, 0.99)), V((3.65, 5, 1.15)), 2.99


def highlight(x, y, z, arm, leg):
    return (
        (1 - arm)
        * max(0, 1 - ((z - 1.11) / 0.18) ** 2)
        * min(1, max(0, (y + 0.03) * 14))
        * min(1, max(0, (abs(x) - 0.025) * 11))
    )


def posture(q):
    return (
        V((0, 0, 0.50)),
        -6 - 6 * q,
        -3 - 6 * q,
        lambda s: V((s * 0.16, -0.453, 0.091)),
    )


def scapula(s, q):
    return V((s * 0.015 * (1 - q), 0.018 * q, 0.06 * (1 - q) - 0.014 * q))


def equipment(q, P, R):
    box("Seat", V((0, -0.055, 0.365)), (0.32, 0.33, 0.083), rubber, bev=0.032)
    rod("seat post", V((0, -0.08, 0.04)), V((0, -0.08, 0.34)), 0.046)
    rod("pads", V((0, -0.29, 0.06)), V((0, -0.29, 0.575)), 0.024)
    disc("Knee rollers", V((0, -0.29, 0.575)), X, 0.069, 0.48, rubber)
    box("foot rail", V((0, -0.36, 0.033)), (0.086, 1.08, 0.066), rubber)
    box("crossbar", V((0, -0.79, 0.035)), (0.71, 0.136, 0.07), rubber)
    box("stand", V((0, 0.14, 0.035)), (0.5, 0.103, 0.07), rubber)
    tower(-0.79, 1.85, 0.505 * q)
    box("Overhead", V((0, -0.461, 1.916)), (0.073, 0.82, 0.075), rubber)
    disc("Wheel", V((0, -0.165, 1.838)), X, 0.065, 0.044, steel)
    rod("Top cable", V((0, -0.79, 1.894)), V((0, -0.165, 1.894)), 0.006, white)
    p = V((0, -0.1, 1.512 - 0.505 * q))
    rod("Cable", V((0, -0.1, 1.838)), p + 0.03 * Z, 0.005, white)
    disc("Stop", p + 0.023 * Z, Z, 0.024, 0.044, violet)
    disc("Bar", p, X, 0.014, 0.68, steel)


def target(s, q, A, u, l):
    axis = X * s * cos(0.27) - Z * sin(0.27)
    G = V((s * 0.34, -0.1, 1.512 - 0.505 * q)) + axis * 0.105
    handle = disc("Grip bar" + str(s), G, axis, 0.017, 0.217, rubber)
    disc("Plug" + str(s), G + axis * 0.108, axis, 0.019, 0.012, violet)
    return G, V((s * 0.39, 0.06, -1)), axis, s, handle
