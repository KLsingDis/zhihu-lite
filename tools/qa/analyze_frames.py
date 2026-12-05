#!/usr/bin/env python3
"""Analyze an Android screen recording for motion / display regressions.

Requires: av, opencv-python, numpy (already present on this machine).

Examples:
    python tools/qa/analyze_frames.py in.mp4 --out E:/Temp/opencode/zhihu-qa/motion --fps 30
    python tools/qa/analyze_frames.py in.mp4 --out ... --crop 0,1800,1080,2400

Outputs:
    frames/frame_00000.png ...   (optional, --save-frames)
    contact.jpg                  (grid contact sheet, 5 columns)
    metrics.json                 (per-sampled-frame luma/diff/black/white)
    summary.txt                  (human-readable transition list)
"""

from __future__ import annotations

import argparse
import json
from pathlib import Path

import av
import cv2
import numpy as np


def parse_crop(value: str | None) -> tuple[int, int, int, int] | None:
    if not value:
        return None
    parts = [int(x) for x in value.split(",")]
    if len(parts) != 4:
        raise argparse.ArgumentTypeError("crop must be x1,y1,x2,y2")
    return tuple(parts)  # type: ignore[return-value]


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("video")
    parser.add_argument("--out", required=True)
    parser.add_argument("--fps", type=float, default=30.0)
    parser.add_argument("--crop", type=parse_crop)
    parser.add_argument("--save-frames", action="store_true")
    parser.add_argument("--diff-threshold", type=float, default=6.0, help="mean abs diff to mark a transition")
    args = parser.parse_args()

    out = Path(args.out)
    out.mkdir(parents=True, exist_ok=True)
    frames_dir = out / "frames"
    if args.save_frames:
        frames_dir.mkdir(parents=True, exist_ok=True)

    container = av.open(args.video)
    stream = container.streams.video[0]
    stream.thread_type = "AUTO"
    time_base = float(stream.time_base)
    step = 1.0 / args.fps

    metrics: list[dict] = []
    thumbs: list[np.ndarray] = []
    prev_small: np.ndarray | None = None
    next_sample = 0.0

    for frame in container.decode(stream):
        t = float(frame.pts * time_base) if frame.pts is not None else 0.0
        if t + 1e-9 < next_sample:
            continue
        image = frame.to_ndarray(format="rgb24")
        if args.crop:
            x1, y1, x2, y2 = args.crop
            image = image[y1:y2, x1:x2]
        small = cv2.resize(image, (270, 480), interpolation=cv2.INTER_AREA)
        gray = cv2.cvtColor(small, cv2.COLOR_RGB2GRAY)

        mean_luma = float(gray.mean())
        black_ratio = float((gray < 10).mean())
        white_ratio = float((gray > 245).mean())

        if prev_small is None:
            diff = 0.0
            changed = 0.0
        else:
            delta = cv2.absdiff(gray, cv2.cvtColor(prev_small, cv2.COLOR_RGB2GRAY))
            diff = float(delta.mean())
            changed = float((delta > 12).mean())

        idx = len(metrics)
        entry = {
            "index": idx,
            "time": round(t, 4),
            "mean_luma": round(mean_luma, 3),
            "diff": round(diff, 3),
            "changed_ratio": round(changed, 5),
            "black_ratio": round(black_ratio, 5),
            "white_ratio": round(white_ratio, 5),
        }
        metrics.append(entry)

        if args.save_frames:
            cv2.imwrite(str(frames_dir / f"frame_{idx:05d}.png"), cv2.cvtColor(image, cv2.COLOR_RGB2BGR))

        if len(thumbs) < 120:
            thumb = small.copy()
            cv2.putText(
                thumb,
                f"{idx} {t:.2f}s",
                (8, 22),
                cv2.FONT_HERSHEY_SIMPLEX,
                0.55,
                (0, 255, 0),
                1,
                cv2.LINE_AA,
            )
            thumbs.append(cv2.cvtColor(thumb, cv2.COLOR_RGB2BGR))
        prev_small = small
        next_sample += step

    container.close()

    if thumbs:
        cols = 5
        rows = (len(thumbs) + cols - 1) // cols
        h, w, _ = thumbs[0].shape
        sheet = np.zeros((rows * h, cols * w, 3), dtype=np.uint8)
        for i, thumb in enumerate(thumbs):
            r, c = divmod(i, cols)
            sheet[r * h : (r + 1) * h, c * w : (c + 1) * w] = thumb
        cv2.imwrite(str(out / "contact.jpg"), sheet, [int(cv2.IMWRITE_JPEG_QUALITY), 85])

    transitions = [m for m in metrics if m["diff"] >= args.diff_threshold]
    black_frames = [m for m in metrics if m["black_ratio"] > 0.98 and m["time"] > 0.05]
    white_frames = [m for m in metrics if m["white_ratio"] > 0.98 and m["time"] > 0.05]
    duplicates = sum(1 for m in metrics[1:] if m["diff"] < 0.05)

    summary = {
        "video": str(Path(args.video).resolve()),
        "sampled_frames": len(metrics),
        "duration": metrics[-1]["time"] if metrics else 0,
        "fps": args.fps,
        "crop": args.crop,
        "transitions": transitions,
        "black_frames": black_frames,
        "white_frames": white_frames,
        "duplicate_samples": duplicates,
    }
    (out / "metrics.json").write_text(json.dumps(metrics, ensure_ascii=False, indent=1), encoding="utf-8")
    (out / "summary.json").write_text(json.dumps(summary, ensure_ascii=False, indent=2), encoding="utf-8")

    lines = [
        f"video={summary['video']}",
        f"frames={summary['sampled_frames']} duration={summary['duration']:.2f}s",
        f"transitions(>={args.diff_threshold})={len(transitions)}",
    ]
    for m in transitions[:60]:
        lines.append(
            f"  t={m['time']:.2f}s diff={m['diff']:.2f} changed={m['changed_ratio']:.3f} "
            f"luma={m['mean_luma']:.1f} black={m['black_ratio']:.3f} white={m['white_ratio']:.3f}"
        )
    if black_frames:
        lines.append(f"BLACK FRAMES: {[round(m['time'], 2) for m in black_frames[:20]]}")
    if white_frames:
        lines.append(f"WHITE FRAMES: {[round(m['time'], 2) for m in white_frames[:20]]}")
    lines.append(f"duplicate_samples={duplicates}")
    (out / "summary.txt").write_text("\n".join(lines), encoding="utf-8")
    print("\n".join(lines))


if __name__ == "__main__":
    main()
