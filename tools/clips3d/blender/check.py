"""Validate the scene samples captured by scene.py and the exported loops."""

import json, sys
from pathlib import Path
import numpy as np
from PIL import Image
import subprocess

for n in sys.argv[1:] or json.loads(
    Path("blender/catalog.json").read_text(encoding="utf-8-sig")
):
    root = Path("work") / n
    data = json.loads((root / "measure.json").read_text())
    samples = data["samples"]
    assert [s["frame"] for s in samples] == list(range(84))
    hands = np.array([s["hands"] for s in samples])
    assert hands.shape == (84, 2)
    soles = np.array([s["soles"] for s in samples])
    drift = np.linalg.norm(soles - soles[0], axis=2).max()
    floor = abs(soles.reshape(84, 2, -1, 3)[:, :, :, 2].min(axis=2)).max()
    delta = samples[-1]["delta"]

    def pixels(i):
        return np.array(Image.open(root / f"{i:03}.png").convert("RGBA"), dtype=int)

    seam = abs(pixels(0) - pixels(83)).max()
    path = Path("out") / (n + ".webp")
    sheet = Image.open(path.with_name(n + "-sheet.png"))
    assert sheet.size == (1280, 720)
    assert np.isfinite(soles).all() and np.isfinite(hands).all()
    assert max(sample["delta"] for sample in samples) > 0.01
    anim = Image.open(path)
    ms = 0
    for i in range(anim.n_frames):
        anim.seek(i)
        anim.load()
        ms += anim.info["duration"]
    assert (
        anim.size == (640, 480)
        and anim.info["loop"] == 0
        and ms == 3500
        and path.stat().st_size < 450000
    )
    meta = json.loads(
        subprocess.check_output(
            [
                "ffprobe",
                "-v",
                "error",
                "-show_streams",
                "-of",
                "json",
                str(path.with_suffix(".mp4")),
            ]
        )
    )["streams"][0]
    assert (meta["width"], meta["height"], meta["r_frame_rate"], meta["nb_frames"]) == (
        640,
        480,
        "24/1",
        "84",
    )
    print(
        f"{n} | 84 frames | hand {hands.max() * 1000:.5f} mm | slide {drift * 1000:.5f} mm | support {floor * 1000:.5f} mm | seam {delta:.8g} scene / {seam} RGBA | {path.stat().st_size} B | {data['seconds']:.1f} s"
    )
    assert (
        hands.max() < 0.01
        and drift < 0.005
        and floor < 0.0001
        and delta < 1e-5
        and seam == 0
    )
