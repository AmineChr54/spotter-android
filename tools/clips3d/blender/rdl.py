from mathutils import Vector as V

camera = V((0, 0.04, 0.84)), V((5, -2.25, 0.94)), 2.59


def highlight(x, y, z, arm, leg):
    return (
        leg * max(0, 1 - ((z - 0.633) / 0.156) ** 2) * min(1, max(0, (y - 0.005) * 16))
    )


def posture(q):
    bend = 1 - q
    return (
        V(
            (
                0,
                0.04 + 0.271 * bend,
                0.091
                + sqrt(
                    0.41550331**2
                    + 0.35983607**2
                    + 2 * 0.41550331 * 0.35983607 * cos(radians(15 + 4 * bend))
                    - 0.047**2
                    - (-0.005 + 0.271 * bend) ** 2
                ),
            )
        ),
        73 * bend,
        71 * bend,
        lambda s: V((s * 0.139, 0.045, 0.091)),
    )


def scapula(s, q):
    # Retract in the chest frame so the shoulders stay packed through the hinge.
    return rx(66 * (1 - q)) @ V((s * 0.014, 0.014 - 0.01 * q, -0.006))


def thoracic(q):
    return -7 * (1 - q)


def back_offset(x, y, z):
    from math import exp

    if z < 0.86 or z > 1.49 or y < 0:
        return 0
    # Match the lumbar and thoracic profile without flattening the lateral ribs.
    mid = max(0, min(1, (0.221 - abs(x)) / 0.066))
    posterior = min(1, y / 0.067)
    return (
        mid
        * posterior
        * (
            0.028 * exp(-(((z - 1.024) / 0.104) ** 2))
            - 0.018 * exp(-(((z - 1.383) / 0.05) ** 2))
            + 0.016 * exp(-(((z - 1.165) / 0.075) ** 2))
            - 0.010 * exp(-(((z - 1.318) / 0.069) ** 2))
            - 0.027 * exp(-(((z - 1.246) / 0.116) ** 2))
        )
    )


def equipment(q, P, R):
    pass


def target(s, q, A, u, l):
    y = -0.123 + 0.146 * (1 - q) ** 0.94
    z = A.z - sqrt((u + l - 0.0006) ** 2 - (A.y - y) ** 2 - (0.234 - abs(A.x)) ** 2)
    p = V((0, y, z))
    g = p + X * (s * 0.234)
    t = str(s)
    if s < 0:
        disc("Shaft", p, X, 0.014, 1.37, steel)
    handle = disc("Knurl" + t, g, X, 0.0146, 0.138, "9095A4")
    disc("Collar" + t, p + X * (s * 0.645), X, 0.046, 0.048, steel)
    disc("Sleeve" + t, p + X * (s * 0.825), X, 0.027, 0.325, steel)
    for i in range(2):
        c = p + X * s * (0.699 + i * 0.061)
        n = t + str(i)
        disc("Plate" + n, c, X, 0.207, 0.059, rubber)
        disc("Inset" + n, c + X * s * 0.03, X, 0.179, 0.005, dark)
        disc("Ring" + n, c + X * s * 0.033, X, 0.102, 0.006, violet)
        disc("Hub" + n, c + X * s * 0.036, X, 0.086, 0.009, rubber)
    disc("Lock" + t, p + X * s * 0.814, X, 0.044, 0.032, steel)
    return g, Y + X * s * 0.2, X, 1, handle


fabric = 0.16
pelvis = 0.96


def neck_shift(q):
    return 0.023 * (1 - q)
