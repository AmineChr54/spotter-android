"""Builds the looping movement clips in assets/moves from start/end illustrations.

    python tools/make-loops.py <open-exercise-illustrations checkout> <rife-ncnn-vulkan folder> [only these moves ...]

Needs Pillow, numpy and https://github.com/nihui/rife-ncnn-vulkan. Reads moves.txt, lets RIFE
fill the frames between the poses and writes one animated WebP per move. When a limb travels
too far RIFE makes it vanish. Those moves switch between the sharp poses instead.
"""
import json, pathlib, shutil, subprocess, sys, tempfile
from concurrent.futures import ThreadPoolExecutor
import numpy as np
from PIL import Image

SRC = pathlib.Path(sys.argv[1])
RIFE = pathlib.Path(sys.argv[2])
FIXED = pathlib.Path(tempfile.mkdtemp())  # corrected poses
ASSETS = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/assets"
OUT = ASSETS / "moves"
HOLD, MOVE, POSE = 450, 55, 900  # milliseconds
HEIGHT, WIDTH = 480, 640
KEEP = .955  # share of the bright figure that every made-up frame has to keep
# Looked fine to the check, not to the eye.
SWITCH = set("""
barbell-curl bent-over-row biceps-curl cable-curl cable-overhead-triceps-extension chest-supported-dumbbell-row
close-grip-lat-pulldown concentration-curl cross-body-hammer-curl dumbbell-chest-press dumbbell-preacher-curl
dumbbell-romanian-deadlift dumbbell-row dumbbell-shoulder-press ez-bar-curl farmers-walk hammer-curls
incline-bench-press incline-dumbbell-curl incline-dumbbell-press lat-pulldown overhead-press
overhead-triceps-extension plate-front-raise power-clean preacher-curl push-press reverse-grip-lat-pulldown
reverse-pec-deck romanian-deadlift russian-twists seated-dumbbell-curl skull-crushers spider-curl
standing-leg-curl-machine sumo-deadlift thoracic-rotations tricep-pushdowns zottman-curl
""".split())

def between(a, b, out):
    subprocess.run([str(RIFE / "rife-ncnn-vulkan"), "-0", str(a), "-1", str(b), "-o", str(out), "-m", str(RIFE / "rife-v4.6")],
        check=True, capture_output=True)

def fill(a, b, tmp, depth):
    """The frames strictly between two pictures."""
    if depth == 0: return []
    m = tmp / f"{a.stem}{b.stem}.png"
    between(a, b, m)
    return fill(a, m, tmp, depth - 1) + [m] + fill(m, b, tmp, depth - 1)

def figure(path): return int((np.asarray(Image.open(path).convert("L")) > 105).sum())

def loop(slug):
    images = SRC / "images" / slug
    if (FIXED / slug).exists(): images = FIXED / slug
    poses = [images / f"{p}.webp" for p in ("start", "mid", "end") if (images / f"{p}.webp").exists()]
    with tempfile.TemporaryDirectory() as tmp:
        tmp = pathlib.Path(tmp)
        frames = [Image.open(p).convert("RGB") for p in poses]
        w, h = frames[0].size  # the illustrations come in several shapes, keep each one's proportions
        frames = [f.resize((w, h), Image.LANCZOS) for f in frames]
        # Crop the empty studio around the figure, the same box for every pose.
        lit = np.max([np.asarray(f).max(axis=2) for f in frames], axis=0) > 70
        ys, xs = np.where(lit.any(1))[0], np.where(lit.any(0))[0]
        pad = h // 36
        box = (max(xs[0] - pad, 0), max(ys[0] - pad, 0), min(xs[-1] + pad, w), min(ys[-1] + pad, h))
        scale = min(1, HEIGHT / (box[3] - box[1]), WIDTH / (box[2] - box[0]))
        size = (round((box[2] - box[0]) * scale), round((box[3] - box[1]) * scale))
        keys = []
        for name, f in zip("abc", frames):
            f.crop(box).resize(size, Image.LANCZOS).save(tmp / f"{name}.png"); keys.append(tmp / f"{name}.png")
        made, worst = [keys[0]], 1.0
        if slug not in SWITCH:
            for a, b in zip(keys, keys[1:]):
                inner = fill(a, b, tmp, 3)
                floor = min(figure(a), figure(b))
                worst = min([worst] + [figure(p) / floor for p in inner])
                made += inner + [b]
        smooth = slug not in SWITCH and worst >= KEEP
        if not smooth: made = keys
        seq = made + made[-2:0:-1]
        times = [HOLD if p in (keys[0], keys[-1]) else MOVE for p in seq] if smooth else [POSE] * len(seq)
        seq = [Image.open(p).convert("RGB") for p in seq]
        seq[0].save(OUT / f"{slug}.webp", save_all=True, append_images=seq[1:], duration=times, loop=0, quality=72, method=4)
        return slug, smooth, round(worst, 3)

slugs = sorted({l.split()[1] for l in (ASSETS / "moves.txt").read_text().splitlines() if l.strip()})
missing = [s for s in slugs if not (SRC / "images" / s / "end.webp").exists()]
assert not missing, missing
if sys.argv[3:]: slugs = sys.argv[3:]
subprocess.run([sys.executable, str(pathlib.Path(__file__).with_name("fix-seated-leg-curl.py")), str(SRC), str(FIXED / "seated-leg-curl")], check=True)
# Two at a time, they share one graphics card.
with ThreadPoolExecutor(2) as pool:
    done = list(pool.map(loop, slugs))
for slug, smooth, worst in sorted(done, key=lambda d: d[2]): print(worst, "smooth" if smooth else "switch", slug)
print(len(slugs), "loops,", sum((OUT / f"{s}.webp").stat().st_size for s in slugs) // 1024, "KB")
shutil.rmtree(FIXED)
