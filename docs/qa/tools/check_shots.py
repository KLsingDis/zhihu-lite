#!/usr/bin/env python3
"""E7 六页亮暗截图判定器（闸门用）。

判的是内容，不是文件存在：
- 必须恰好 12 张，文件名与约定一致（防拿 12 张任意图凑数）
- 尺寸必须 1080x2400
- 平均亮度不能贴死两头（防全黑/全白/空白页）
- 暗色图近白像素占比 < 6%（防暗色下白底残留）
- 亮色图近黑像素占比 < 6%（防亮色下黑块/黑屏）
- 不许有内容完全相同的两张（防复制粘贴）

用法：python check_shots.py <目录>
退出码 0 = 全过。
"""

import glob
import hashlib
import os
import sys

EXPECTED = [
    "01-home-light.png",
    "02-follow-light.png",
    "03-hotlist-light.png",
    "04-search-light.png",
    "05-settings-light.png",
    "06-article-light.png",
    "07-home-dark.png",
    "08-follow-dark.png",
    "09-hotlist-dark.png",
    "10-search-dark.png",
    "11-settings-dark.png",
    "12-article-dark.png",
]

WIDTH, HEIGHT = 1080, 2400
NEAR_WHITE = 240
NEAR_BLACK = 16
MAX_RATIO = 0.06
MIN_MEAN, MAX_MEAN = 8.0, 250.0


def main() -> int:
    if len(sys.argv) != 2:
        print("用法: python check_shots.py <目录>")
        return 2
    root = sys.argv[1]
    if not os.path.isdir(root):
        print(f"目录不存在: {root}")
        return 1

    try:
        from PIL import Image
    except ImportError:
        print("缺 Pillow，无法判定")
        return 2

    problems = []
    digests = {}

    found = sorted(os.path.basename(p) for p in glob.glob(os.path.join(root, "*.png")))
    if found != EXPECTED:
        missing = [n for n in EXPECTED if n not in found]
        extra = [n for n in found if n not in EXPECTED]
        if missing:
            problems.append(f"缺图: {missing}")
        if extra:
            problems.append(f"多余/命名不符: {extra}")

    for name in EXPECTED:
        path = os.path.join(root, name)
        if not os.path.isfile(path):
            continue
        with open(path, "rb") as fh:
            digests.setdefault(hashlib.sha256(fh.read()).hexdigest(), []).append(name)

        img = Image.open(path).convert("L")
        if img.size != (WIDTH, HEIGHT):
            problems.append(f"{name} 尺寸 {img.size} != {(WIDTH, HEIGHT)}")
            continue

        hist = img.histogram()
        total = WIDTH * HEIGHT
        mean = sum(i * hist[i] for i in range(256)) / total
        white_ratio = sum(hist[NEAR_WHITE:]) / total
        black_ratio = sum(hist[: NEAR_BLACK + 1]) / total

        if not (MIN_MEAN <= mean <= MAX_MEAN):
            problems.append(f"{name} 平均亮度 {mean:.1f} 越界（疑似空白/全黑/全白）")
        if name.endswith("-dark.png") and white_ratio > MAX_RATIO:
            problems.append(f"{name} 暗色图近白占比 {white_ratio:.3f} > {MAX_RATIO}（疑似白底残留）")
        if name.endswith("-light.png") and black_ratio > MAX_RATIO:
            problems.append(f"{name} 亮色图近黑占比 {black_ratio:.3f} > {MAX_RATIO}（疑似黑块）")

    for digest, names in digests.items():
        if len(names) > 1:
            problems.append(f"内容完全相同的图: {names}")

    if problems:
        for p in problems:
            print(f"FAIL {p}")
        return 1

    print("OK 12 张全部通过尺寸/亮度/明暗一致性/去重判定")
    return 0


if __name__ == "__main__":
    sys.exit(main())
