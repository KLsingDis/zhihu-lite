#!/usr/bin/env python3
"""Zhihu QA device helper (Windows / PowerShell friendly).

Requires adb (ANDROID_HOME/platform-tools or PATH) and Python 3.9+.

Examples:
    python tools/qa/zhihu_qa.py info
    python tools/qa/zhihu_qa.py dump
    python tools/qa/zhihu_qa.py tap --tag nav_tab_account
    python tools/qa/zhihu_qa.py tap --tag feed_card_more_btn --within-text "AI"
    python tools/qa/zhihu_qa.py screenshot E:/Temp/opencode/zhihu-qa/home.png
    python tools/qa/zhihu_qa.py swipe 540 1800 540 600 400
    python tools/qa/zhihu_qa.py backup E:/Temp/opencode/zhihu-qa/backup
    python tools/qa/zhihu_qa.py settings-snapshot E:/Temp/opencode/zhihu-qa/settings.json
"""

from __future__ import annotations

import argparse
import json
import os
import shutil
import subprocess
import sys
import time
import xml.etree.ElementTree as ET
from pathlib import Path
from typing import Iterable

PACKAGE = "com.klsing.zhihu.lite"
ACTIVITY = "com.github.zly2006.zhihu.MainActivity"
DEVICE_DUMP = "/sdcard/zhihu-qa-dump.xml"
SETTINGS_KEYS = [
    ("system", "font_scale"),
    ("system", "peak_refresh_rate"),
    ("system", "min_refresh_rate"),
    ("global", "animator_duration_scale"),
    ("global", "transition_animation_scale"),
    ("global", "window_animation_scale"),
    ("secure", "ui_night_mode"),
]


def find_adb() -> str:
    explicit = os.environ.get("ADB")
    if explicit and Path(explicit).exists():
        return explicit
    sdk = os.environ.get("ANDROID_HOME") or os.environ.get("ANDROID_SDK_ROOT")
    if sdk:
        candidate = Path(sdk) / "platform-tools" / ("adb.exe" if os.name == "nt" else "adb")
        if candidate.exists():
            return str(candidate)
    found = shutil.which("adb")
    if found:
        return found
    raise SystemExit("adb not found; set ANDROID_HOME or ADB")


ADB = find_adb()


def adb(*args: str, binary: bool = False) -> subprocess.CompletedProcess:
    return subprocess.run(
        [ADB, *args],
        capture_output=True,
        text=not binary,
        encoding=None if binary else "utf-8",
        errors=None if binary else "replace",
    )


def shell(*args: str) -> str:
    result = adb("shell", *args)
    if result.returncode != 0:
        raise SystemExit(f"adb shell failed: {' '.join(args)}\n{result.stderr}")
    return result.stdout


def dump_xml() -> ET.Element:
    # MIUI prints theme noise to stderr; ignore it as long as the dump file exists.
    adb("shell", "uiautomator", "dump", DEVICE_DUMP)
    result = adb("exec-out", "cat", DEVICE_DUMP, binary=True)
    if result.returncode != 0 or not result.stdout:
        raise SystemExit("uiautomator dump failed")
    try:
        return ET.fromstring(result.stdout)
    except ET.ParseError as exc:
        raise SystemExit(f"cannot parse dump: {exc}") from exc


def bounds(node: ET.Element) -> tuple[int, int, int, int] | None:
    raw = node.get("bounds", "")
    try:
        parts = raw.replace("][", ",").strip("[]").split(",")
        return tuple(int(x) for x in parts)  # type: ignore[return-value]
    except (ValueError, TypeError):
        return None


def center(node: ET.Element) -> tuple[int, int]:
    b = bounds(node)
    if not b:
        raise SystemExit("node has no bounds")
    return (b[0] + b[2]) // 2, (b[1] + b[3]) // 2


def tag_of(node: ET.Element) -> str:
    rid = node.get("resource-id", "")
    return rid.rsplit("/", 1)[-1] if rid else ""


def label(node: ET.Element, limit: int = 60) -> str:
    text = (node.get("text") or node.get("content-desc") or "").replace("\n", " ")
    if len(text) > limit:
        text = text[: limit - 1] + "…"
    return text


def subtree_text(node: ET.Element) -> str:
    return " ".join(
        (n.get("text") or "") + " " + (n.get("content-desc") or "") for n in node.iter("node")
    )


def parents_map(root: ET.Element) -> dict[ET.Element, ET.Element]:
    parents: dict[ET.Element, ET.Element] = {}
    for parent in root.iter("node"):
        for child in parent:
            parents[child] = parent
    return parents


def ancestor_matches(node: ET.Element, parents: dict[ET.Element, ET.Element], text: str) -> bool:
    current = node
    while current in parents:
        current = parents[current]
        if text in subtree_text(current):
            return True
    return False


def select_nodes(
    root: ET.Element,
    *,
    tag: str | None,
    text: str | None,
    desc: str | None,
    within_text: str | None,
    clickable_only: bool,
) -> list[ET.Element]:
    parents = parents_map(root)
    nodes: list[ET.Element] = []
    for node in root.iter("node"):
        if clickable_only and node.get("clickable") != "true":
            continue
        if tag is not None and tag_of(node) != tag:
            continue
        if text is not None and (node.get("text") or "") != text:
            continue
        if desc is not None and (node.get("content-desc") or "") != desc:
            continue
        if within_text is not None:
            own = subtree_text(node)
            if within_text not in own and not ancestor_matches(node, parents, within_text):
                continue
        nodes.append(node)
    return nodes


def cmd_info(_: argparse.Namespace) -> None:
    props = {
        "model": shell("getprop", "ro.product.model").strip(),
        "android": shell("getprop", "ro.build.version.release").strip(),
        "sdk": shell("getprop", "ro.build.version.sdk").strip(),
        "rom": shell("getprop", "ro.miui.ui.version.name").strip(),
        "size": shell("wm", "size").strip(),
        "density": shell("wm", "density").strip(),
    }
    try:
        props["font_scale"] = shell("settings", "get", "system", "font_scale").strip()
        props["animator_scale"] = shell("settings", "get", "global", "animator_duration_scale").strip()
    except SystemExit:
        pass
    pkg = adb("shell", "dumpsys", "package", PACKAGE).stdout or ""
    for key in ("versionName=", "versionCode="):
        for line in pkg.splitlines():
            if key in line:
                props[key.rstrip("=")] = line.strip()
                break
    print(json.dumps(props, ensure_ascii=False, indent=2))


def cmd_dump(args: argparse.Namespace) -> None:
    root = dump_xml()
    nodes = [
        n
        for n in root.iter("node")
        if n.get("clickable") == "true" or n.get("text") or n.get("content-desc") or tag_of(n)
    ]
    if args.json:
        payload = []
        for i, n in enumerate(nodes):
            payload.append(
                {
                    "index": i,
                    "tag": tag_of(n),
                    "text": n.get("text") or "",
                    "desc": n.get("content-desc") or "",
                    "bounds": n.get("bounds") or "",
                    "clickable": n.get("clickable") == "true",
                }
            )
        print(json.dumps(payload, ensure_ascii=False, indent=2))
        return
    print(f"elements={len(nodes)}")
    for i, n in enumerate(nodes):
        flags = "C" if n.get("clickable") == "true" else "N"
        print(
            f"[{i:3}] [{flags}] tag={tag_of(n) or '-':32} text={label(n)!r:45} bounds={n.get('bounds')}"
        )


def cmd_tap(args: argparse.Namespace) -> None:
    root = dump_xml()
    nodes = select_nodes(
        root,
        tag=args.tag,
        text=args.text,
        desc=args.desc,
        within_text=args.within_text,
        clickable_only=True,
    )
    if not nodes:
        raise SystemExit("no matching clickable node; run dump first")
    if args.index is not None:
        if args.index >= len(nodes):
            raise SystemExit(f"index {args.index} out of range ({len(nodes)} nodes)")
        node = nodes[args.index]
    elif len(nodes) > 1:
        print(f"ambiguous: {len(nodes)} nodes", file=sys.stderr)
        for i, n in enumerate(nodes):
            print(f"  [{i}] tag={tag_of(n)} text={label(n)!r} bounds={n.get('bounds')}", file=sys.stderr)
        raise SystemExit("add --index N")
    else:
        node = nodes[0]
    x, y = center(node)
    result = adb("shell", "input", "tap", str(x), str(y))
    if result.returncode != 0:
        raise SystemExit(result.stderr)
    print(f"tap {x},{y} tag={tag_of(node) or '-'} text={label(node)!r}")


def cmd_screenshot(args: argparse.Namespace) -> None:
    out = Path(args.path)
    out.parent.mkdir(parents=True, exist_ok=True)
    result = adb("exec-out", "screencap", "-p", binary=True)
    if result.returncode != 0:
        raise SystemExit("screencap failed")
    out.write_bytes(result.stdout)
    print(out)


def cmd_swipe(args: argparse.Namespace) -> None:
    adb(
        "shell",
        "input",
        "swipe",
        str(args.x1),
        str(args.y1),
        str(args.x2),
        str(args.y2),
        str(args.duration),
    )
    print("swipe ok")


def cmd_key(args: argparse.Namespace) -> None:
    adb("shell", "input", "keyevent", str(args.code))
    print("key ok")


def cmd_launch(_: argparse.Namespace) -> None:
    adb("shell", "am", "force-stop", PACKAGE)
    adb("shell", "am", "start", "-n", f"{PACKAGE}/{ACTIVITY}")
    print("launched")


def cmd_stop(_: argparse.Namespace) -> None:
    adb("shell", "am", "force-stop", PACKAGE)
    print("stopped")


def cmd_backup(args: argparse.Namespace) -> None:
    out = Path(args.dir)
    out.mkdir(parents=True, exist_ok=True)
    result = adb(
        "exec-out",
        "run-as",
        PACKAGE,
        "sh",
        "-c",
        "cd /data/data/%s && tar -cf - files shared_prefs databases 2>/dev/null" % PACKAGE,
        binary=True,
    )
    if result.returncode != 0 or not result.stdout:
        raise SystemExit("backup failed (is the app debuggable?)")
    target = out / time.strftime("app-data-%Y%m%d-%H%M%S.tar")
    target.write_bytes(result.stdout)
    print(f"{target} ({target.stat().st_size} bytes)")


def read_setting(namespace: str, key: str) -> str | None:
    result = adb("shell", "settings", "get", namespace, key)
    value = (result.stdout or "").strip()
    return value if value and value != "null" else None


def cmd_settings_snapshot(args: argparse.Namespace) -> None:
    data = {
        "size": shell("wm", "size").strip(),
        "density": shell("wm", "density").strip(),
        "settings": {f"{ns}:{key}": read_setting(ns, key) for ns, key in SETTINGS_KEYS},
    }
    out = Path(args.path)
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_text(json.dumps(data, ensure_ascii=False, indent=2), encoding="utf-8")
    print(out)


def cmd_settings_restore(args: argparse.Namespace) -> None:
    data = json.loads(Path(args.path).read_text(encoding="utf-8"))
    for compound, value in data.get("settings", {}).items():
        ns, key = compound.split(":", 1)
        if value is None:
            adb("shell", "settings", "delete", ns, key)
        else:
            adb("shell", "settings", "put", ns, key, value)
    size = data.get("size", "")
    density = data.get("density", "")
    if size.startswith("Physical size:"):
        adb("shell", "wm", "size", "reset")
    elif size.startswith("Override size:"):
        adb("shell", "wm", "size", size.split(":", 1)[1].strip())
    if density.startswith("Physical density:"):
        adb("shell", "wm", "density", "reset")
    elif density.startswith("Override density:"):
        adb("shell", "wm", "density", density.split(":", 1)[1].strip())
    print("settings restored")


def build_parser() -> argparse.ArgumentParser:
    parser = argparse.ArgumentParser(description="Zhihu QA device helper")
    sub = parser.add_subparsers(dest="command", required=True)

    p = sub.add_parser("info")
    p.set_defaults(func=cmd_info)

    p = sub.add_parser("dump")
    p.add_argument("--json", action="store_true")
    p.set_defaults(func=cmd_dump)

    p = sub.add_parser("tap")
    p.add_argument("--tag")
    p.add_argument("--text")
    p.add_argument("--desc")
    p.add_argument("--within-text")
    p.add_argument("--index", type=int)
    p.set_defaults(func=cmd_tap)

    p = sub.add_parser("screenshot")
    p.add_argument("path")
    p.set_defaults(func=cmd_screenshot)

    p = sub.add_parser("swipe")
    p.add_argument("x1", type=int)
    p.add_argument("y1", type=int)
    p.add_argument("x2", type=int)
    p.add_argument("y2", type=int)
    p.add_argument("--duration", type=int, default=400)
    p.set_defaults(func=cmd_swipe)

    p = sub.add_parser("key")
    p.add_argument("code")
    p.set_defaults(func=cmd_key)

    p = sub.add_parser("launch")
    p.set_defaults(func=cmd_launch)
    p = sub.add_parser("stop")
    p.set_defaults(func=cmd_stop)

    p = sub.add_parser("backup")
    p.add_argument("dir")
    p.set_defaults(func=cmd_backup)

    p = sub.add_parser("settings-snapshot")
    p.add_argument("path")
    p.set_defaults(func=cmd_settings_snapshot)

    p = sub.add_parser("settings-restore")
    p.add_argument("path")
    p.set_defaults(func=cmd_settings_restore)

    return parser


def main() -> None:
    parser = build_parser()
    args = parser.parse_args()
    args.func(args)


if __name__ == "__main__":
    main()
