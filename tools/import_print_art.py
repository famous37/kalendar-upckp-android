#!/usr/bin/env python3
"""Validate and import individually approved print artwork without resampling.

Requires Python 3 and Pillow. Check is read-only. --apply copies original bytes
only on test/personal-4.2.2; it never stages, commits, pushes or builds.
"""
import argparse
import hashlib
import json
import re
import shutil
import subprocess
import sys
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
TARGET = ROOT / "app/src/main/assets/print-art"
JAVA = ROOT / "app/src/main/java/com/shlemko/upckpcalendar/PrintArtwork.java"
BRANCH = "test/personal-4.2.2"
FORMATS = {".png": "PNG", ".webp": "WEBP"}


def sha256(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


def subjects():
    match = re.search(r'String\[\]\s+IDS\s*=\s*\{([^}]+)\}', JAVA.read_text(encoding="utf-8"))
    if not match:
        raise ValueError("Cannot read subject identifiers from PrintArtwork.java")
    ids = re.findall(r'"([a-z_]+)"', match.group(1))
    if len(ids) != len(set(ids)) or not ids:
        raise ValueError("Invalid subject list")
    return set(ids)


def validate(path, allowed):
    if path.is_symlink() or not path.is_file():
        raise ValueError(f"{path.name}: expected regular file")
    if path.suffix not in FORMATS or path.stem not in allowed:
        raise ValueError(f"{path.name}: unsupported file name")
    with Image.open(path) as img:
        w, h = img.size
        if img.format != FORMATS[path.suffix]:
            raise ValueError(f"{path.name}: incorrect image format")
        if min(w, h) < 1000 or max(w, h) > 5000 or w * h > 16000000:
            raise ValueError(f"{path.name}: unsupported dimensions {w}x{h}")
        if getattr(img, "n_frames", 1) != 1:
            raise ValueError(f"{path.name}: animated artwork is not allowed")
        img.verify()
    with Image.open(path) as img:
        img.load()
    return {"sha256": sha256(path), "width": w, "height": h}


def scan(folder, allowed):
    result = {}
    for path in sorted(folder.iterdir()):
        if path.suffix.lower() not in FORMATS:
            continue
        if path.stem in result:
            raise ValueError(f"Duplicate artwork: {path.stem}")
        result[path.stem] = (path, validate(path, allowed))
    return result


def run():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("source", type=Path, help="Directory containing original named PNG/WebP files")
    parser.add_argument("--review", type=Path, help="JSON mapping subject to sha256 and approved=true")
    parser.add_argument("--apply", action="store_true", help="Copy approved files; no Git commit")
    parser.add_argument("--require-complete", action="store_true", help="Require every reserved subject")
    args = parser.parse_args()
    allowed = subjects()
    incoming = scan(args.source, allowed)
    if not incoming:
        raise ValueError("No eligible PNG/WebP files")
    existing = scan(TARGET, allowed) if TARGET.is_dir() else {}
    review = json.loads(args.review.read_text(encoding="utf-8")) if args.review else {}
    if not isinstance(review, dict):
        raise ValueError("Review manifest must be an object")
    missing = sorted(allowed - (existing.keys() | incoming.keys()))
    print(json.dumps({
        "reserved": len(allowed),
        "existing": len(existing),
        "incoming": {k: v[1] for k, v in incoming.items()},
        "missing": missing,
    }, ensure_ascii=False, indent=2))
    if args.require_complete and missing:
        raise ValueError("Print artwork collection is incomplete")
    if not args.apply:
        return
    branch = subprocess.check_output(
        ["git", "branch", "--show-current"], cwd=ROOT, text=True
    ).strip()
    if branch != BRANCH:
        raise ValueError(f"Import refused on branch {branch!r}; use {BRANCH}")
    if TARGET.is_symlink() or TARGET.resolve() != TARGET:
        raise ValueError("Unsafe target directory")
    # Validate all approvals and collisions before any write.
    for subject, (path, meta) in incoming.items():
        entry = review.get(subject, {})
        if not isinstance(entry, dict) or entry.get("approved") is not True or entry.get("sha256") != meta["sha256"]:
            raise ValueError(f"{subject}: explicit visual approval for this exact hash is required")
        if subject in existing:
            old, old_meta = existing[subject]
            if old.name != path.name or old_meta["sha256"] != meta["sha256"]:
                raise ValueError(f"{subject}: refuses to replace existing artwork")
    TARGET.mkdir(parents=True, exist_ok=True)
    for subject, (path, meta) in incoming.items():
        if subject in existing:
            continue
        dest = TARGET / path.name
        with path.open("rb") as source, dest.open("xb") as output:
            shutil.copyfileobj(source, output)
        if sha256(dest) != meta["sha256"]:
            raise ValueError(f"{subject}: copied bytes do not match original")
        print(f"Imported {dest.relative_to(ROOT)}")
    print("Import complete. Review changes before committing.")


if __name__ == "__main__":
    try:
        run()
    except (OSError, ValueError, subprocess.CalledProcessError) as exc:
        print(f"ERROR: {exc}", file=sys.stderr)
        sys.exit(1)
