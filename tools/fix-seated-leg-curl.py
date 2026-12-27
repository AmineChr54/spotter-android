"""Moves the roller of the seated leg curl from the shins to behind the ankles.

    python tools/fix-seated-leg-curl.py <open-exercise-illustrations checkout> <output folder>

The original illustration shows the pad in front of the shins, which is a leg
extension. Writes corrected start.webp and end.webp; make-loops.py uses them.
"""
import pathlib, sys
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

src = pathlib.Path(sys.argv[1]) / "images/seated-leg-curl"
out = pathlib.Path(sys.argv[2]); out.mkdir(parents=True, exist_ok=True)
load = lambda p: np.asarray(Image.open(src / f"{p}.webp").convert("RGB")).astype(float)
start, end = load("start"), load("end")
H, W = start.shape[:2]
AA = 4

def shape(draw, blur=.6):
    m = Image.new("L", (W * AA, H * AA)); draw(ImageDraw.Draw(m))
    return np.asarray(m.resize((W, H), Image.LANCZOS).filter(ImageFilter.GaussianBlur(blur))).astype(float)[..., None] / 255
def poly(*pts, blur=.6): return shape(lambda d: d.polygon([(x * AA, y * AA) for x, y in pts], fill=255), blur)
def disc(x, y, r, blur=.6): return shape(lambda d: d.ellipse([(x - r) * AA, (y - r) * AA, (x + r) * AA, (y + r) * AA], fill=255), blur)
def mix(a, b, m): return a * (1 - m) + b * m

def heal(img, mask, known):
    """Fills the mask smoothly from the known skin around it."""
    ys, xs = np.where(mask); y0, y1, x0, x1 = ys.min() - 2, ys.max() + 3, xs.min() - 2, xs.max() + 3
    a, m, k = img[y0:y1, x0:x1].copy(), mask[y0:y1, x0:x1], known[y0:y1, x0:x1]
    a[m] = a[k].mean(0); w = (m | k).astype(float)[..., None]
    for _ in range(4000):
        s = n = 0
        for ax, d in ((0, 1), (0, -1), (1, 1), (1, -1)):
            s = s + np.roll(a * w, d, ax); n = n + np.roll(w, d, ax)
        a[m] = (s / np.maximum(n, 1))[m]
    r = img.copy(); r[y0:y1, x0:x1] = a
    return r

yy, xx = np.mgrid[:H, :W]
black = np.array([8., 8., 10.])
def backdrop(img, rows):
    """The studio and the machine's upright, without the levers."""
    b = np.broadcast_to(black, img.shape).copy()
    b[:, 511:536] = img[rows[0]:rows[1], 511:536].mean(0)
    return b
skin = lambda img: img.min(axis=2) > 95

pad = end[570 - 36:570 + 36, 494 - 36:494 + 36].copy()
def roller(img, x, y):
    back = img.copy(); layer = np.zeros_like(img)
    layer[y - 36:y + 36, x - 36:x + 36] = pad
    behind = np.roll(layer, (-7, -13), (0, 1)) * .55
    back = mix(back, behind, disc(x - 13, y - 7, 31.5))
    return mix(back, layer, disc(x, y, 31.5))

# Legs out: bare shin, lever and roller under the ankles.
s, bg = start.copy(), backdrop(start, (625, 645))
shin = [(600, 463), (620, 476), (640, 489), (656, 497), (672, 503), (690, 506), (706, 504), (718, 498), (732, 489)]
gone = disc(695, 491, 38, 0)[..., 0] > .5
below = poly(*shin, (732, 560), (600, 560), blur=0)[..., 0] > .5
s = heal(s, gone & below, skin(start) & ~gone & below)
s = mix(s, bg, poly((536, 413), (571, 413), (572, 388), (735, 400), (735, 487), *shin[::-1], (585, 455), (571, 451), (558, 447), (545, 443), (536, 438)))
s = mix(s, bg, poly((496, 584), (500, 576), (572, 517), (600, 520), (640, 523), (640, 536), (520, 616), (512, 612)))
disk = disc(497, 607, 20.5); keep = start.copy()
bar = np.broadcast_to(np.array([46., 46., 48.]), s.shape)
s = mix(s, bar, poly((497, 596), (664, 555), (668, 577), (497, 620)))
s = mix(s, bar * 1.7, poly((497, 595), (664, 554), (664, 556), (497, 597)))
s = mix(s, keep, disk)
leg = skin(s) & (yy > 440) & (yy < 566) & (xx > 560)
legm = np.asarray(Image.fromarray((leg * 255).astype("uint8")).filter(ImageFilter.GaussianBlur(.7))).astype(float)[..., None] / 255
s = mix(roller(s, 664, 565), s, legm)

# Legs pulled back: bare shin, the roller behind the ankles.
e, bg = end.copy(), backdrop(end, (440, 475))
bg[:, 460:489] = end[:, 392:421]
front = [(496, 480), (488, 508), (478, 535), (473, 555), (473, 570), (477, 583), (483, 594), (492, 604)]
gone = (disc(494, 570, 37, 0)[..., 0] > .5) | (disc(490, 553, 30, 0)[..., 0] > .5)
inside = poly(*front, (492, 630), (425, 630), (425, 480), blur=0)[..., 0] > .5
e = heal(e, gone & inside, skin(end) & ~gone & inside)
e = mix(e, bg, poly(*front, (496, 609), (536, 616), (536, 545), (600, 520), (600, 405), (572, 404), (556, 410), (536, 410), (536, 470), (500, 480)))
leg = skin(e) & (yy > 470) & (yy < 625) & (xx > 405)
legm = np.asarray(Image.fromarray((leg * 255).astype("uint8")).filter(ImageFilter.GaussianBlur(.7))).astype(float)[..., None] / 255
e = mix(roller(e, 404, 562), e, legm)

for name, a in (("start", s), ("end", e)):
    Image.fromarray(a.clip(0, 255).astype("uint8")).save(out / f"{name}.webp", quality=95)
