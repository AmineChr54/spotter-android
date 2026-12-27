from mathutils import Vector as V

camera = V((0, -0.191, 0.654)), V((4, -3.65, 1.64)), 2.078
deep = True


def highlight(x, y, z, arm, leg):
    return (
        arm * max(0, 1 - ((z - 1.17) / 0.127) ** 2) * min(1, max(0, (0.014 - y) * 24))
    )


def posture(q):
    return V((0, 0, 0.512)), 16 - q, 12, lambda s: V((s * 0.193, -0.408, 0.091))


def scapula(s, q):
    return V((0, -0.017, 0))


def equipment(q, P, R):
    box("Seat", P - Y * 0.048 - Z * 0.124, (0.29, 0.257, 0.081), rubber, bev=0.03)
    r = rx(-51)
    box("pad", V((0, -0.218, 0.742)), (0.527, 0.079, 0.32), rubber, r, 0.029)
    box("base", V((0, -0.158, 0.032)), (0.084, 0.707, 0.064))
    for j, y in enumerate((-0.291, 0.121)):
        box("foot" + str(j), V((0, y, 0.034)), (0.234, 0.078, 0.068), rubber)
    rod("seat", V((0, 0, 0.05)), V((0, 0, 0.363)), 0.032)
    rod("pad mount", V((0, -0.226, 0.06)), V((0, -0.187, 0.706)), 0.039)


def target(s, q, A, u, l):
    t = str(s)
    e = A + V((s * 0.008, -0.205, -sqrt(u * u - 0.205**2 - 0.008**2)))
    a = radians(64 + 104 * q)
    g = e + V((0, -l * sin(a), -l * cos(a)))
    p = g - X * g.x
    if s < 0:
        disc("shaft", p, X, 0.014, 0.95, steel)
    c = p + X * s * 0.367
    disc("weight" + t, c, X, 0.117, 0.052, rubber)
    disc("inset" + t, c + X * s * 0.029, X, 0.094, 0.009, dark)
    disc("badge" + t, c + X * s * 0.035, X, 0.043, 0.007, violet)
    disc("clamp" + t, c + X * s * 0.059, X, 0.028, 0.071, steel)
    return sidegrip(s, g, X, -1, e - A)
