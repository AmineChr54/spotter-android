"""Builds the looping movement clips in assets/moves from start/end illustrations.

    python tools/make-loops.py <open-exercise-illustrations checkout>

Needs ffmpeg, Pillow and numpy. Reads moves.txt, fills the frames between the
poses with ffmpeg's motion interpolation and writes one animated WebP per move.
"""
import json, pathlib, shutil, subprocess, sys, tempfile
from concurrent.futures import ThreadPoolExecutor
import numpy as np
from PIL import Image

SRC = pathlib.Path(sys.argv[1])
FIXED = pathlib.Path(tempfile.mkdtemp())  # corrected poses
ASSETS = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/assets"
OUT = ASSETS / "moves"
STEPS = 8          # frames per movement phase
HOLD, MOVE = 450, 55  # milliseconds

def loop(slug):
    images = SRC / "images" / slug
    if (FIXED / slug).exists(): images = FIXED / slug
    poses = [images / f"{p}.webp" for p in ("start", "mid", "end") if (images / f"{p}.webp").exists()]
    with tempfile.TemporaryDirectory() as tmp:
        tmp = pathlib.Path(tmp)
        frames = [Image.open(p).convert("RGB") for p in poses]
        w, h = frames[0].size  # the illustrations come in several shapes, keep each one's proportions
        w, h = round(w * 512 / h), 512
        frames = [f.resize((w, h), Image.LANCZOS) for f in frames]
        # Crop the empty studio around the figure, the same box for every pose.
        lit = np.max([np.asarray(f).max(axis=2) for f in frames], axis=0) > 70
        ys, xs = np.where(lit.any(1))[0], np.where(lit.any(0))[0]
        box = (max(xs[0] - 14, 0), max(ys[0] - 14, 0), min(xs[-1] + 14, w), min(ys[-1] + 14, h))
        box = (box[0], box[1], box[2] - (box[2] - box[0]) % 2, box[3] - (box[3] - box[1]) % 2)
        for i, f in enumerate(frames + frames[-1:]):
            f.crop(box).save(tmp / f"p{i}.png")
        subprocess.run(["ffmpeg", "-v", "error", "-threads", "1", "-framerate", "1", "-i", str(tmp / "p%d.png"), "-vf",
            f"minterpolate=fps={STEPS}:mi_mode=mci:mc_mode=aobmc:me_mode=bidir:me=umh:search_param=64:vsbmc=1:scd=none",
            str(tmp / "f%03d.png")], check=True)
        n = STEPS * (len(poses) - 1)
        made = [Image.open(p).convert("RGB") for p in sorted(tmp.glob("f*.png"))[:n]]
        made[0] = Image.open(tmp / "p0.png").convert("RGB")
        made.append(Image.open(tmp / f"p{len(poses)-1}.png").convert("RGB"))
        seq = made + made[-2:0:-1]
        times = [HOLD if i in (0, len(made) - 1) else MOVE for i in range(len(seq))]
        scale = min(1, 300 / made[0].height, 400 / made[0].width)
        size = (round(made[0].width * scale), round(made[0].height * scale))
        seq = [f.resize(size, Image.LANCZOS) for f in seq]
        seq[0].save(OUT / f"{slug}.webp", save_all=True, append_images=seq[1:], duration=times, loop=0, quality=62, method=4)

slugs = sorted({l.split()[1] for l in (ASSETS / "moves.txt").read_text().splitlines() if l.strip()})
missing = [s for s in slugs if not (SRC / "images" / s / "end.webp").exists()]
assert not missing, missing
subprocess.run([sys.executable, str(pathlib.Path(__file__).with_name("fix-seated-leg-curl.py")), str(SRC), str(FIXED / "seated-leg-curl")], check=True)
with ThreadPoolExecutor(8) as pool:
    list(pool.map(loop, slugs))
print(len(slugs), "loops,", sum((OUT / f"{s}.webp").stat().st_size for s in slugs) // 1024, "KB")
shutil.rmtree(FIXED)
