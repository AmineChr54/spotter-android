from PIL import Image, ImageDraw, ImageFilter
from pathlib import Path
import sys, subprocess

n = sys.argv[1]
src = Path("work") / n
dst = Path("out")
frames = []
for i in range(84):
    im = Image.open(src / f"{i:03}.png").convert("RGBA")
    bg = Image.new("RGB", im.size, "#121116")
    bg.paste(im, mask=im.getchannel("A"))
    frames.append(bg)
sheet = Image.new("RGB", (1280, 720))
for i, im in enumerate(frames[::7]):
    sheet.paste(
        im.resize((320, 240), Image.Resampling.LANCZOS), (320 * (i % 4), 240 * (i // 4))
    )
sheet.save(dst / f"{n}-sheet.png")
p = subprocess.Popen(
    [
        "ffmpeg",
        "-loglevel",
        "error",
        "-y",
        "-f",
        "rawvideo",
        "-pix_fmt",
        "rgb24",
        "-s",
        "640x480",
        "-r",
        "24",
        "-i",
        "-",
        "-c:v",
        "libx264",
        "-preset",
        "fast",
        "-crf",
        "15",
        "-pix_fmt",
        "yuv420p",
        "-movflags",
        "+faststart",
        str(dst / f"{n}.mp4"),
    ],
    stdin=subprocess.PIPE,
)
for f in frames:
    p.stdin.write(f.tobytes())
p.stdin.close()
assert p.wait() == 0
path = dst / f"{n}.webp"
for quality in (77, 68, 57, 48, 39, 31, 23, 16):
    frames[0].save(
        path,
        save_all=True,
        append_images=frames[1:],
        duration=[42, 41, 42] * 28,
        loop=0,
        quality=quality,
        method=4,
        minimize_size=True,
    )
    print(n, quality, path.stat().st_size, flush=True)
    if path.stat().st_size < 450000:
        break
else:
    raise RuntimeError("Over budget")
