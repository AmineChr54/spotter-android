"""Builds the looping movement clips in assets/moves from start/end illustrations.

    python tools/make-loops.py <open-exercise-illustrations checkout> <rife-ncnn-vulkan folder> [only these moves ...]

Needs Pillow, numpy and https://github.com/nihui/rife-ncnn-vulkan. Reads moves.txt, lets RIFE
fill the frames between the poses and writes one animated WebP per move. When a limb travels
too far RIFE makes it vanish, so only the moves in SMOOTH get such frames. The others switch
between the sharp poses, and holds are a single picture.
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
# Checked by eye: here every made-up frame keeps all limbs.
SMOOTH = set("""
arm-crossovers band-lateral-walk band-pull-apart barbell-glute-bridge barbell-step-up bench-dip bench-press
bodyweight-good-mornings bodyweight-squat box-squat cable-crunch cable-internal-rotation cable-shrug
chest-press-machine chin-up crunches decline-push-up dumbbell-floor-press dumbbell-shrug dumbbell-squat
face-pulls flutter-kicks good-morning hack-squat handstand-push-up hip-thrusts incline-push-up inverted-row
kettlebell-goblet-squat leg-press leg-press-calf-raise machine-abdominal-crunch machine-row
machine-triceps-extension neutral-grip-pull-up overhead-squat pallof-press plate-loaded-incline-chest-press
pull-up push-up reverse-crunch scap-pulls scap-push-ups seated-cable-row seated-calf-raise-machine
shoulder-press-machine shrugs smith-machine-bench-press smith-machine-bent-over-row smith-machine-calf-raise
smith-machine-incline-press smith-machine-overhead-press smith-machine-romanian-deadlift smith-machine-squat
squat standing-cable-chest-press standing-calf-raise-machine trap-bar-deadlift wide-push-up wrist-roller
zercher-squat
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

def loop(slug):
    images = SRC / "images" / slug
    if (FIXED / slug).exists(): images = FIXED / slug
    poses = [images / f"{p}.webp" for p in ("hold", "start", "mid", "end") if (images / f"{p}.webp").exists()]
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
        smooth, made = slug in SMOOTH, keys
        if smooth:
            made = keys[:1]
            for a, b in zip(keys, keys[1:]): made = made + fill(a, b, tmp, 3) + [b]
        seq = made + made[-2:0:-1]
        times = [HOLD if p in (keys[0], keys[-1]) else MOVE for p in seq] if smooth else [POSE] * len(seq)
        seq = [Image.open(p).convert("RGB") for p in seq]
        seq[0].save(OUT / f"{slug}.webp", save_all=True, append_images=seq[1:], duration=times, loop=0, quality=72, method=4)

slugs = sorted({l.split()[1] for name in ("moves.txt", "similar.txt") for l in (ASSETS / name).read_text().splitlines() if l.strip()})
# The 3d- clips are rendered in Blender.
slugs = [s for s in slugs if not s.startswith("3d-")]
missing = [s for s in slugs if not (SRC / "images" / s).is_dir()]
assert not missing, missing
if sys.argv[3:]: slugs = sys.argv[3:]
subprocess.run([sys.executable, str(pathlib.Path(__file__).with_name("fix-seated-leg-curl.py")), str(SRC), str(FIXED / "seated-leg-curl")], check=True)
# Two at a time, they share one graphics card.
with ThreadPoolExecutor(2) as pool:
    list(pool.map(loop, slugs))
print(len(slugs), "loops,", sum((OUT / f"{s}.webp").stat().st_size for s in slugs) // 1024, "KB")
shutil.rmtree(FIXED)
