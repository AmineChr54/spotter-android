import bpy as b, bmesh, sys, os, time, json
from pathlib import Path
from math import *
from mathutils import Vector as V, Matrix as M

sys.path.insert(0, str(Path(__file__).parent))
name = sys.argv[sys.argv.index("--") + 1]
ex = __import__(name)
out = Path("work") / name
out.mkdir(exist_ok=True, parents=True)
start = time.monotonic()
b.ops.wm.read_factory_settings(use_empty=True)
sc = b.context.scene
X, Y, Z = map(V, [(1, 0, 0), (0, 1, 0), (0, 0, 1)])
O = V((0, 0, 0))


def rx(a):
    return M.Rotation(radians(a), 3, "X")


def tr(p):
    return M.Translation(p)


def pivot(p, q, r):
    return tr(q) @ r.to_4x4() @ tr(-p)


def sat(x):
    return min(1, max(0, x))


def smooth(x):
    x = sat(x)
    return x * x * (3 - 2 * x)


def color(h):
    return tuple((int(h[i : i + 2], 16) / 255) ** 2.2 for i in (0, 2, 4)) + (1,)


skin = "BB805F"
dark = "242531"
rubber = "353643"
steel = "A6ACBC"
violet = "B495F5"
white = "E4E2EB"


def link(o):
    sc.collection.objects.link(o)
    return o


def mesh(n):
    return link(b.data.objects.new(n, b.data.meshes.new(n)))


cache = {}


def solid(n, kind, p, d, c, r=M.Identity(3), bev=0):
    if n not in cache:
        o = cache[n] = mesh(n)
        bm = bmesh.new()
        if kind == "box":
            bmesh.ops.create_cube(bm, size=1)
        elif kind == "ball":
            bmesh.ops.create_uvsphere(bm, u_segments=20, v_segments=12, radius=0.5)
        else:
            bmesh.ops.create_cone(
                bm, cap_ends=True, segments=40, radius1=0.5, radius2=0.5, depth=1
            )
        for v in bm.verts:
            v.co = V([a * k for a, k in zip(v.co, d)])
        bm.normal_update()
        bm.normal_update()
        bm.to_mesh(o.data)
        bm.free()
        if bev:
            bevel = o.modifiers.new("Round", "BEVEL")
            bevel.width = bev
            bevel.segments = 4
        for f in o.data.polygons:
            f.use_smooth = kind == "ball" or (kind == "rod" and abs(f.normal.z) < 0.1)
        col = o.data.color_attributes.new(
            name="Tint", type="FLOAT_COLOR", domain="POINT"
        )
        col.data.foreach_set("color", color(c) * len(col.data))
        o["size"] = list(d)
    o = cache[n]
    o.matrix_world = (
        tr(p) @ r.to_4x4() @ M.Diagonal([*(a / k for a, k in zip(d, o["size"])), 1])
    )
    return o


def box(n, p, d, c=dark, r=M.Identity(3), bev=0.01):
    return solid(n, "box", p, d, c, r, bev)


def ball(n, p, d, c=skin, r=M.Identity(3)):
    return solid(n, "ball", p, d, c, r)


def rod(n, a, b_, radius, c=steel, bev=0.002):
    v = b_ - a
    return solid(
        n,
        "rod",
        (a + b_) / 2,
        (2 * radius, 2 * radius, v.length),
        c,
        Z.rotation_difference(v).to_matrix(),
        bev,
    )


def disc(n, p, axis, r, w, c):
    return rod(n, p - axis * w / 2, p + axis * w / 2, r, c, min(0.004, w * 0.2))


def ik(a, g, pole, u, l):
    v = g - a
    d = v.length
    v.normalize()
    h = (d * d + u * u - l * l) / (2 * d)
    if d > u + l + 0.00001 or d < abs(u - l):
        raise ValueError((d, u, l))
    return (
        a + v * h + (pole - v * pole.dot(v)).normalized() * sqrt(max(0, u * u - h * h))
    )


with b.data.libraries.load(
    str(Path("source/human_base_meshes_bundle.blend").resolve())
) as (src, dst):
    dst.collections = ["Body Male - Realistic"]
body = link(max(dst.collections[0].all_objects, key=lambda o: len(o.data.vertices)))
body.location = O
body.modifiers.clear()
body.vertex_groups.clear()
bm = bmesh.new()
bm.from_mesh(body.data)
bmesh.ops.delete(
    bm,
    geom=[
        v for v in bm.verts if (abs(v.co.x) > 0.28 and v.co.z < 0.862) or v.co.z < 0.079
    ],
    context="VERTS",
)
# Extra edge loops give cloth and hair a narrow, continuous boundary.
for z0, slope in [(0.625, 0), (0.956, 0), (1.605, 0.35)]:
    for offset in (-0.004, 0.004):
        bmesh.ops.bisect_plane(
            bm,
            geom=list(bm.verts) + list(bm.edges) + list(bm.faces),
            plane_co=(0, 0, z0 + offset),
            plane_no=(0, slope, 1),
            dist=0.0002,
        )
bm.to_mesh(body.data)
bm.free()
for f in body.data.polygons:
    f.use_smooth = True
rig = link(b.data.objects.new("Athlete", b.data.armatures.new("Skeleton")))
b.context.view_layer.objects.active = rig
b.ops.object.mode_set(mode="EDIT")


def bone(n, a, end, parent=None):
    e = rig.data.edit_bones.new(n)
    e.head = a
    e.tail = end
    if parent:
        e.parent = rig.data.edit_bones[parent]
    body.vertex_groups.new(name=n)


H = Z * 0.86
bone("hips", H, H + 0.1 * Z)
bone("spine", H + 0.1 * Z, 1.22 * Z, "hips")
bone("chest", 1.22 * Z, 1.4 * Z, "spine")
bone("neck", 1.4 * Z, 1.47 * Z, "chest")
bone("head", 1.47 * Z, 1.67 * Z, "neck")


def rest(s):
    return (
        V((s * 0.19, 0.003, 1.30)),
        V((s * 0.303, 0.005, 1.062)),
        V((s * 0.38, -0.068, 0.868)),
        V((s * 0.092, 0, 0.86)),
        V((s * 0.135, 0.015, 0.447)),
        V((s * 0.17, 0.054, 0.091)),
    )


for s in (-1, 1):
    t = str(s)
    a, e, w, h, k, f = rest(s)
    bone("clav" + t, 1.31 * Z, a, "chest")
    bone("arm" + t, a, e, "clav" + t)
    bone("fore" + t, e, w, "arm" + t)
    bone("hand" + t, w, w - 0.08 * Z, "fore" + t)
    bone("thigh" + t, h, k, "hips")
    bone("shin" + t, k, f, "thigh" + t)
    bone("foot" + t, f, f - 0.15 * Y, "shin" + t)
b.ops.object.mode_set(mode="OBJECT")
mod = body.modifiers.new("Skin", "ARMATURE")
mod.object = rig
mod.use_deform_preserve_volume = True
relax = body.modifiers.new("Joint smoothing", "SMOOTH")
relax.factor = 0.55
relax.iterations = 3
sub = body.modifiers.new("Finish", "SUBSURF")
sub.render_levels = 1
me = body.data
col = me.color_attributes.new(name="Tint", type="FLOAT_COLOR", domain="POINT")
base = []
glow = []
for v in me.vertices:
    x, y, z = v.co
    s = 1 if x > 0 else -1
    t = str(s)
    x = abs(x)
    a, e, w, h, k, f = rest(s)
    arm = (
        smooth((x - 0.125) / 0.115) * smooth((1.44 - z) / 0.12)
        if z >= 1.19
        else float(x > 0.181 + max(0, 1.12 - z) * 0.32)
    )
    if z < 0.82:
        arm = 0
    leg = (1 - arm) * smooth((0.965 - z) / 0.2) * smooth((x + 0.005) / 0.075)
    if getattr(ex, "deep", False) and z < 0.94:
        leg = (
            (1 - arm)
            * smooth((0.932 - z) / 0.156)
            * max(smooth((x + 0.005) / 0.07), smooth((0.822 - z) / 0.08))
        )
    knee = smooth((0.53 - z) / 0.16)
    elbow = smooth(((v.co - e).dot((w - e).normalized()) + 0.073) / 0.146)
    shoulder = smooth((z - 1.23) / 0.17) * 0.48
    torso = 1 - arm - leg
    weights = {
        "arm" + t: arm * (1 - elbow) * (1 - shoulder),
        "clav" + t: arm * shoulder,
        "fore" + t: arm * elbow,
        "thigh" + t: leg * (1 - knee),
        "shin" + t: leg * knee,
    }
    levels = [
        1,
        smooth((z - 0.84) / 0.18),
        smooth((z - 1.08) / 0.19),
        smooth((z - 1.34) / 0.09),
        smooth((z - 1.41) / 0.09),
        0,
    ]
    for i, n in enumerate(["hips", "spine", "chest", "neck", "head"]):
        weights[n] = torso * (levels[i] - levels[i + 1])
    for n, q in weights.items():
        if q > 0:
            body.vertex_groups[n].add([v.index], q, "REPLACE")
    c = skin
    if not arm and 0.625 < z < 0.956:
        c = dark if z > 0.925 else "383948"
        v.co.y = (y + 0.01) * 1.12 - 0.01
        v.co.x *= 1.06
        if z < 0.66:
            v.co.x *= 1.04
    if z > 1.605 - y * 0.35:
        c = "33262B"
    if arm and z > 1.06:
        v.co.y *= 1 + 0.09 * sin(pi * sat((z - 1.06) / 0.32))
    if arm and z > 1.17:
        taper = arm * exp(-(((z - 1.28) / 0.10) ** 2))
        v.co.y *= 1 - 0.14 * taper
        v.co.x -= s * 0.013 * taper
    base.append(color(c))
    g = ex.highlight(x * s, y, z, arm, leg)
    if not arm and 0.625 < z < 0.956:
        g = getattr(ex, "fabric", 0) * smooth((0.895 - z) / 0.08)
    glow.append(g)
body.shape_key_add(name="Basis")
flex = body.shape_key_add(name="Contraction")
for i, q in enumerate(glow):
    if q:
        flex.data[i].co += me.vertices[i].normal * (0.004 * q)


if hasattr(ex, "back_offset"):
    back_key = body.shape_key_add(name="Braced back")
    for pt in back_key.data:
        pt.co.y += ex.back_offset(*pt.co)


def pose(n, m):
    pb = rig.pose.bones[n]
    par = pb.parent
    target = m @ pb.bone.matrix_local
    pb.matrix_basis = (
        pb.bone.convert_local_to_pose(
            target,
            pb.bone.matrix_local,
            parent_matrix=transforms[par.name] @ par.bone.matrix_local,
            parent_matrix_local=par.bone.matrix_local,
            invert=True,
        )
        if par
        else pb.bone.matrix_local.inverted() @ target
    )
    transforms[n] = m


def segment(a, e, A, E):
    r = (e - a).rotation_difference(E - A).to_matrix()
    m = pivot(a, A, r)
    return m


def grip(t, g, d, axis, flip):
    axis = axis.normalized()
    normal = axis.cross(d).normalized() * flip
    u = normal.cross(axis) * flip
    r = M((axis, normal * flip, u)).transposed()
    palm = ball(
        "Palm" + t, g - 0.031 * d + 0.021 * normal, (0.089, 0.052, 0.105), skin, r
    )
    ball("Wrist" + t, g - 0.071 * d, (0.061, 0.053, 0.094), skin, r)
    for i in range(4):
        p = g + (i - 1.5) * 0.020 * axis
        for j, ang in enumerate((0.42, 1.34, 2.29, 3.06)):
            v = normal * cos(ang) + u * sin(ang)
            ball(
                "Grip" + t + str(i) + str(j),
                p + v * 0.025,
                (0.022, 0.021, 0.033),
                skin,
                r @ rx(-flip * degrees(ang)),
            )
    ball(
        "Thumb" + t,
        g - 0.015 * u - 0.023 * normal + axis * 0.022,
        (0.065, 0.029, 0.035),
        skin,
        r,
    )
    return palm


def shoe(t, F, r):
    # Longitudinal cross sections run from the toe box to the heel.
    for layer in range(2):
        n = ("Trainer" if layer else "Sole") + t
        if n not in cache:
            ob = cache[n] = mesh(n)
            verts = []
            faces = []
            for j, (y, w, h, lift) in enumerate(
                [
                    (-0.202, 0.013, 0.038, 0.019),
                    (-0.19, 0.042, 0.055, 0.009),
                    (-0.154, 0.06, 0.073, 0),
                    (-0.11, 0.061, 0.084, 0),
                    (-0.075, 0.054, 0.107, 0),
                    (-0.034, 0.051, 0.129, 0.003),
                    (0.019, 0.052, 0.134, 0),
                    (0.05, 0.047, 0.12, 0),
                    (0.069, 0.024, 0.094, 0.007),
                    (0.072, 0.009, 0.081, 0.013),
                ]
            ):
                for i in range(16):
                    a = i * pi / 8
                    curve = lambda x: copysign(abs(x) ** 0.57, x)
                    bottom = lift + (0.021 if layer else 0)
                    top = h if layer else lift + 0.026
                    verts.append(
                        (
                            w * curve(cos(a)) * (0.96 if layer else 1),
                            y,
                            bottom
                            + (top - bottom) * (0.5 + 0.5 * curve(sin(a)))
                            - 0.091,
                        )
                    )
                    if j:
                        k = j * 16 + i
                        l = j * 16 + (i + 1) % 16
                        faces.append((k - 16, k, l, l - 16))
            faces.extend([tuple(range(16)), tuple(reversed(range(144, 160)))])
            ob.data.from_pydata(verts, [], faces)
            for face in ob.data.polygons:
                face.use_smooth = True
            col_ = ob.data.color_attributes.new(
                name="Tint", type="FLOAT_COLOR", domain="POINT"
            )
            col_.data.foreach_set(
                "color", color(rubber if layer else white) * len(verts)
            )
        ob = cache[n]
        ob.matrix_world = tr(F) @ r.to_4x4()
        if not layer:
            sole = ob
    for i in range(4):
        ball(
            "lace" + t + str(i),
            F + r @ V((0, -0.061 - 0.016 * i, 0.028 - 0.010 * i)),
            (0.071, 0.011, 0.011),
            violet,
            r,
        )
    ball("cuff" + t, F + r @ V((0, 0, 0.005)), (0.096, 0.109, 0.092), dark, r)
    return sole


def animate(i):
    global transforms
    transforms = {}
    phase = i / 24
    q = smooth((phase - 0.125) / 1.0) - smooth((phase - (32 / 24)) / 2)
    if getattr(ex, "top", False):
        q = 1 - smooth((phase - 0.125) / 2) + smooth((phase - (56 / 24)) / 1)
    if name in ("curl", "pulldown", "rdl"):
        q = smooth((phase - 0.125) / 1) - smooth((phase - 1.333333) / 2)
    else:
        q = round(q, 10)
    if hasattr(ex, "back_offset"):
        back_key.value = 1 - q
    flex.value = q
    col.data.foreach_set("color", (colors + diff * (0.26 + 0.64 * q)).ravel())
    me.update()
    P, angle, head, feet = ex.posture(q)
    R = rx(angle)
    m = pivot(H, P, R)
    pose("hips", pivot(H, P, rx(angle * getattr(ex, "pelvis", 0.48))))
    pose("spine", m)
    chest = m
    if hasattr(ex, "thoracic"):
        hinge = Z * 1.225
        chest = pivot(hinge, m @ hinge, rx(angle + ex.thoracic(q)))
    pose("chest", chest)
    mh = pivot(Z * 1.41, chest @ (Z * 1.41), rx(head))
    if hasattr(ex, "neck_shift"):
        mh = tr(R @ Y * ex.neck_shift(q)) @ mh
    pose("neck", mh)
    pose("head", mh)
    for s in (-1, 1):
        ball(
            "eye" + str(s),
            mh @ V((0.033 * s, -0.122, 1.574)),
            (0.025, 0.025, 0.025),
            "6C4840",
        )
    ex.equipment(q, P, R)
    checks = []
    soles = []
    for s in (-1, 1):
        t = str(s)
        a, e, w, h, k, f = rest(s)
        A = chest @ a + ex.scapula(s, q)
        F = feet(s)
        B = P + s * 0.092 * X
        K = ik(
            B,
            F,
            ex.knee_pole(s, q) if hasattr(ex, "knee_pole") else -Y + X * s * 0.06,
            (h - k).length,
            (k - f).length,
        )
        if getattr(ex, "deep", False):
            bend = rx(degrees(atan2((K - B).y, -(K - B).z)))
            align = (bend @ (k - h)).rotation_difference(K - B).to_matrix()
            pose("thigh" + t, pivot(h, B, align @ bend))
        else:
            pose("thigh" + t, segment(h, k, B, K))
        pose("shin" + t, segment(k, f, K, F))
        pose("foot" + t, tr(F - f))
        r = rx(ex.shoe_angle(q) if hasattr(ex, "shoe_angle") else 0)
        soles.append(shoe(t, F, r))
        if hasattr(ex, "leg_parts"):
            ex.leg_parts(s, q, B, K, F)
        u = (a - e).length
        l = (e - w).length + 0.083
        G, pole, axis, flip, handle = ex.target(s, q, A, u, l)
        E = ik(A, G, pole, u, l)
        d = (G - E).normalized()
        W = G - 0.083 * d
        pose("clav" + t, tr(A - chest @ a) @ chest)
        pose("arm" + t, segment(a, e, A, E))
        pose("fore" + t, segment(e, w, E, W))
        pose("hand" + t, segment(w, w - 0.08 * Z, W, G))
        palm = grip(t, G, d, axis, flip)
        if handle:
            checks.append((t, handle, palm, d, axis, flip))
    b.context.view_layer.update()

    def endpoint(n):
        bone = rig.pose.bones[n]
        return bone.tail.copy()

    errors = []
    for t, handle, palm, d, axis, flip in checks:
        center = (
            palm.matrix_world.translation
            + 0.031 * d
            - 0.021 * axis.cross(d).normalized() * flip
        )
        errors.append(
            max(
                (center - handle.matrix_world.translation).length,
                (
                    endpoint("fore" + t) + 0.083 * d - handle.matrix_world.translation
                ).length,
            )
        )
    dg = b.context.evaluated_depsgraph_get()
    import numpy as np

    verts = body.evaluated_get(dg).data.vertices
    data = np.empty(len(verts) * 3, dtype=np.float32)
    verts.foreach_get("co", data)
    points = [
        list(o.matrix_world @ v.co)
        for o in soles
        for v in o.data.vertices
        if name != "curl" or v.index in (44, 60, 76, 108, 124)
    ]
    if hasattr(ex, "contact"):
        points = ex.contact(q, P, soles, points)
    state = np.concatenate(
        [
            data,
            np.array(
                [list(row) for ob in cache.values() for row in ob.matrix_world]
            ).flatten(),
        ]
    )
    return errors, points, state


sc.render.engine = "BLENDER_WORKBENCH"
sh = sc.display.shading
sh.light = "STUDIO"
sh.color_type = "VERTEX"
sh.studio_light = "paint.sl"
sh.show_specular_highlight = True
sh.show_cavity = True
sh.cavity_type = "BOTH"
sh.curvature_ridge_factor = 0.65
sh.curvature_valley_factor = 1.2
sc.display.render_aa = "5"
sc.render.film_transparent = True
sc.view_settings.view_transform = "Standard"
sc.render.resolution_x = 640
sc.render.resolution_y = 480
sc.render.resolution_percentage = 100
cam = link(b.data.objects.new("Camera", b.data.cameras.new("Ortho")))
sc.camera = cam
center, pos, width = ex.camera
cam.data.type = "ORTHO"
cam.data.ortho_scale = width
cam.location = center + pos
cam.rotation_euler = (-pos).to_track_quat("-Z", "Y").to_euler()
sc.render.image_settings.file_format = "PNG"
sc.render.image_settings.color_mode = "RGBA"
sc.render.image_settings.compression = 10
import numpy as np


def tower(y, height, rise):
    for s in (-1, 1):
        box(
            "Rail" + str(s),
            V((s * 0.217, y, height / 2)),
            (0.06, 0.074, height),
            rubber,
        )
        rod(
            "Guide" + str(s), V((s * 0.105, y, 0.045)), V((s * 0.105, y, height)), 0.012
        )
    box("Top", V((0, y, height)), (0.502, 0.106, 0.085), dark)
    for i in range(13):
        z = 0.103 + i * 0.042 + (rise if i >= 7 else 0)
        box(
            "Plate" + str(i),
            V((0, y, z)),
            (0.339, 0.142, 0.04),
            rubber if i != 7 else violet,
            bev=0.006,
        )
    rod("Stack cable", V((0, y, 0.628 + rise)), V((0, y, height)), 0.006, steel)


def dumbbell(s, g, axis):
    t = str(s)
    handle = disc("shaft" + t, g, axis, 0.016, 0.165, steel)
    for j in (-1, 1):
        p = g + axis * 0.107 * j
        n = t + str(j)
        disc("bell" + n, p, axis, 0.095, 0.058, rubber)
        disc("edge" + n, p + axis * 0.031 * j, axis, 0.078, 0.007, dark)
        disc("badge" + n, p + axis * 0.035 * j, axis, 0.038, 0.006, violet)
        disc("plug" + n, p + axis * 0.039 * j, axis, 0.025, 0.008, steel)
    return handle


def benchpad(P, angle, seat=True, length=0.84, offset=0.335):
    r = rx(angle)
    if seat:
        box(
            "seat", P + V((0, -0.116, -0.127)), (0.318, 0.325, 0.081), rubber, bev=0.033
        )
    p = P + r @ V((0, 0.143, offset))
    box("pad", p, (0.298, 0.084, length), rubber, r, 0.031)
    box("frame", p + r @ Y * 0.063, (0.135, 0.045, length - 0.055), dark, r)
    for j in (-1, 1):
        a = p + r @ V((0, 0.084, 0.257 * j))
        b_ = V((0, P.y + (0.31 if j < 0 else max(0.35, a.y - P.y)) * j, 0.032))
        box("base" + str(j), b_, (0.485, 0.083, 0.064), rubber)
        rod("brace" + str(j), b_, a, 0.033, steel)


def fixed(q):
    return V((0, 0.025, 0.86)), 0, 0, lambda s: V((s * 0.154, 0.041, 0.091))


def seated(q):
    return V((0, 0, 0.49)), -6, -2, lambda s: V((s * 0.17, -0.47, 0.091))


def sidegrip(s, g, axis=Y, flip=1, pole=None):
    return (
        g,
        pole if pole is not None else Y + X * 0.22 * s,
        axis,
        flip,
        disc("grip" + str(s), g, axis, 0.016, 0.15, rubber),
    )


# Expose the scene construction helpers to the exercise module.
ex.__dict__.update(
    {
        k: globals()[k]
        for k in "benchpad fixed seated dumbbell sidegrip M ik X Y Z O rx box ball rod disc tower cache dark rubber steel violet white radians sin cos sqrt".split()
    }
)
colors = np.asarray(base, dtype=np.float32)
diff = (np.asarray(color("C9A1FF"), dtype=np.float32) - colors) * np.asarray(
    glow, dtype=np.float32
)[:, None]
samples = []
first = None
audit = "audit" in sys.argv
indices = (
    range(84)
    if audit
    else [int(i) for i in sys.argv[sys.argv.index("--") + 2 :]] or range(84)
)
machine = []
# Warm up Workbench so the first still uses the same shading as the last.
animate(0)
if not audit:
    b.ops.render.render()
from shutil import copyfile

rendered = {}
for i in indices:
    err, feet_, state = animate(i)
    if first is None:
        first = state
    samples.append(
        dict(frame=i, hands=err, soles=feet_, delta=float(abs(state - first).max()))
    )
    if "Cable" in cache:
        cable = cache["Cable"]
        length = (cable.matrix_world.to_3x3() @ Z).length * cable["size"][2]
        machine.append([length, cache["Plate7"].matrix_world.translation.z])
    if audit:
        continue
    sc.render.filepath = str((out / f"{i:03}.png").resolve())
    key = (state.tobytes(), flex.value)
    if key in rendered and i != 83:
        copyfile(rendered[key], sc.render.filepath)
    else:
        b.ops.render.render(write_still=True)
        rendered[key] = sc.render.filepath
    print("FRAME", i, max(err), time.monotonic() - start, flush=True)
if audit:
    old = json.loads((out / "measure.json").read_text())["samples"]
    assert old == samples, "Scene samples changed. Re-render before checking."
    print("Verified all samples", name)
    if machine:
        changes = np.array(machine) - machine[0]
        mismatch = abs(changes[:, 0] - changes[:, 1]).max()
        print(
            "Cable travel mm",
            changes[:, 0].max() * 1000,
            "stack error mm",
            mismatch * 1000,
        )
        assert mismatch < 0.00001
elif len(samples) == 84:
    (out / "measure.json").write_text(
        json.dumps(dict(seconds=time.monotonic() - start, samples=samples))
    )
