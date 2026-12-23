"""生成陀螺台架的启动图标位图（与矢量前景同一套设计）。

矢量 ic_launcher_foreground.xml 负责 API 26+ 的自适应图标；这里生成
mipmap-*/ic_launcher(.round).webp 作为各密度的兜底/预览位图。

用法：python tools/make_launcher_icons.py <res 目录>
"""
import math
import os
import sys

from PIL import Image, ImageDraw

BG = (11, 18, 32, 255)
GLOW = (16, 26, 44, 255)
RING = (110, 126, 153, 255)
ARC = (255, 193, 94, 255)
NORTH = (255, 90, 90, 255)
SOUTH = (143, 163, 200, 255)
PIVOT = (230, 236, 247, 255)

SIZES = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}


def render(size: int, round_icon: bool) -> Image.Image:
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    u = size / 108.0
    cx = cy = size / 2.0

    # 背景
    if round_icon:
        d.ellipse([0, 0, size - 1, size - 1], fill=BG)
    else:
        d.rounded_rectangle([0, 0, size - 1, size - 1], radius=int(size * 0.21), fill=BG)
    # 中心微光
    d.ellipse([cx - 40 * u, cy - 40 * u, cx + 40 * u, cy + 40 * u], fill=GLOW)

    lw = max(1, int(round(2.4 * u)))
    # 陀螺环
    d.ellipse([cx - 26 * u, cy - 26 * u, cx + 26 * u, cy + 26 * u], outline=RING, width=lw)
    # 两道旋转弧（PIL 的角度：0=3 点方向，顺时针）
    aw = max(1, int(round(3.2 * u)))
    r31 = 31 * u
    d.arc([cx - r31, cy - r31, cx + r31, cy + r31], start=200, end=250, fill=ARC, width=aw)
    d.arc([cx - r31, cy - r31, cx + r31, cy + r31], start=20, end=70, fill=ARC, width=aw)
    # 指北针
    d.polygon([(cx, cy - 23 * u), (cx + 5.6 * u, cy), (cx - 5.6 * u, cy)], fill=NORTH)
    d.polygon([(cx, cy + 23 * u), (cx - 5.6 * u, cy), (cx + 5.6 * u, cy)], fill=SOUTH)
    # 轴心
    d.ellipse([cx - 3.2 * u, cy - 3.2 * u, cx + 3.2 * u, cy + 3.2 * u], fill=PIVOT)
    return img


def main():
    res = sys.argv[1] if len(sys.argv) > 1 else "app/src/main/res"
    for density, size in SIZES.items():
        folder = os.path.join(res, "mipmap-" + density)
        os.makedirs(folder, exist_ok=True)
        for round_icon, name in ((False, "ic_launcher.webp"), (True, "ic_launcher_round.webp")):
            img = render(size, round_icon)
            img.save(os.path.join(folder, name), "WEBP", quality=92, method=6)
            print(f"{folder}/{name}  {size}x{size}")


if __name__ == "__main__":
    main()
