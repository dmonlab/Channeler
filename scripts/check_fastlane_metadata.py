#!/usr/bin/env python3
"""Validate Fastlane metadata against F-Droid's limits."""

from __future__ import annotations

import argparse
import re
import struct
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
METADATA_DIR = ROOT / "fastlane/metadata/android/en-US"
GRADLE_FILE = ROOT / "app/build.gradle.kts"
IMAGE_EXTENSIONS = {".png", ".jpg", ".jpeg"}


def text_length(path: Path) -> int:
    return len(path.read_text(encoding="utf-8").rstrip("\n"))


def png_dimensions(path: Path) -> tuple[int, int] | None:
    data = path.read_bytes()[:24]
    if len(data) < 24 or data[:8] != b"\x89PNG\r\n\x1a\n":
        return None
    width, height = struct.unpack(">II", data[16:24])
    return width, height


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument(
        "--allow-missing-graphics",
        action="store_true",
        help="Do not fail when feature graphic / phone screenshots are not supplied yet.",
    )
    args = parser.parse_args()

    errors: list[str] = []
    warnings: list[str] = []

    def check_text(name: str, max_length: int, no_trailing_period: bool = False) -> None:
        path = METADATA_DIR / name
        if not path.is_file():
            errors.append(f"missing {path.relative_to(ROOT)}")
            return
        text = path.read_text(encoding="utf-8").rstrip("\n")
        if not text.strip():
            errors.append(f"{path.relative_to(ROOT)} is empty")
            return
        length = len(text)
        if length > max_length:
            errors.append(
                f"{path.relative_to(ROOT)} is {length} characters (limit: {max_length})"
            )
        if no_trailing_period and text.endswith("."):
            errors.append(f"{path.relative_to(ROOT)} must not end with a period")

    check_text("title.txt", 50)
    check_text("short_description.txt", 80, no_trailing_period=True)
    check_text("full_description.txt", 4000)

    gradle_text = GRADLE_FILE.read_text(encoding="utf-8")
    code_match = re.search(r"^\s*versionCode\s*=\s*(\d+)\s*$", gradle_text, re.MULTILINE)
    if not code_match:
        errors.append(f"could not read versionCode from {GRADLE_FILE.relative_to(ROOT)}")
    else:
        current_version_code = code_match.group(1)
        changelog_dir = METADATA_DIR / "changelogs"
        for path in sorted(changelog_dir.glob("*.txt")):
            if not path.stem.isdigit():
                errors.append(
                    f"{path.relative_to(ROOT)} must be named after a numeric versionCode"
                )
                continue
            length = text_length(path)
            if length > 500:
                errors.append(
                    f"{path.relative_to(ROOT)} is {length} characters (limit: 500)"
                )
        current_changelog = changelog_dir / f"{current_version_code}.txt"
        if not current_changelog.is_file():
            errors.append(
                f"missing changelog for versionCode {current_version_code}: "
                f"{current_changelog.relative_to(ROOT)}"
            )
        elif not current_changelog.read_text(encoding="utf-8").strip():
            errors.append(f"{current_changelog.relative_to(ROOT)} is empty")

    images_dir = METADATA_DIR / "images"
    icon = images_dir / "icon.png"
    if not icon.is_file():
        errors.append(f"missing {icon.relative_to(ROOT)}")
    else:
        dimensions = png_dimensions(icon)
        if dimensions != (512, 512):
            errors.append(
                f"{icon.relative_to(ROOT)} must be a 512x512 PNG (got {dimensions})"
            )

    graphics_errors: list[str] = []
    feature_candidates = [
        images_dir / f"featureGraphic{ext}" for ext in (".png", ".jpg", ".jpeg")
    ]
    feature = next((p for p in feature_candidates if p.is_file()), None)
    if feature is None:
        graphics_errors.append(
            f"missing {images_dir.relative_to(ROOT)}/featureGraphic.png (1024x500)"
        )
    elif feature.suffix.lower() == ".png":
        dimensions = png_dimensions(feature)
        if dimensions != (1024, 500):
            graphics_errors.append(
                f"{feature.relative_to(ROOT)} must be a 1024x500 PNG (got {dimensions})"
            )

    screenshots_dir = images_dir / "phoneScreenshots"
    screenshots = (
        sorted(
            p
            for p in screenshots_dir.glob("*")
            if p.is_file() and p.suffix.lower() in IMAGE_EXTENSIONS
        )
        if screenshots_dir.is_dir()
        else []
    )
    if len(screenshots) < 4:
        warnings.append(
            f"{screenshots_dir.relative_to(ROOT)} has {len(screenshots)} screenshots; "
            "listing screenshots are currently optional"
        )

    if args.allow_missing_graphics:
        warnings.extend(graphics_errors)
    else:
        errors.extend(graphics_errors)

    for warning in warnings:
        print(f"WARNING: {warning}")
    for error in errors:
        print(f"ERROR: {error}", file=sys.stderr)

    if errors:
        return 1
    print(
        f"Fastlane metadata OK (current versionCode {code_match.group(1) if code_match else '?'})"
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
