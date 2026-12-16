#!/usr/bin/env python3
"""Import the approved 35-subject ZIP into a local test-branch checkout.

Default: validate only. --apply uses the existing reviewed artwork importer.
No network access, Git staging, commit, push, or Android build.
"""
import argparse
import hashlib
import json
import re
import subprocess
import sys
import tempfile
import zipfile
from pathlib import Path

from import_print_art import ROOT, BRANCH, TARGET, scan, subjects

APPROVAL = ROOT / "tools/print_art_approved_35.json"
ZIP_SHA = "45a21023247fdffa3edd81da5aebf26cbf827fca0af1b4418e8ac064de9d53c0"
CREDITS_SHA = "73cf5f8b076553f46d87007924a10e582294e48b47c382b59da3da458c6a0be4"
CREDITS_NAME = "calendar_artwork_attribution_35.md"
CREDITS_TARGET = TARGET.parent / "print-art-attribution.md"


def digest(raw):
    return hashlib.sha256(raw).hexdigest()


def run():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("archive", type=Path)
    parser.add_argument("--apply", action="store_true")
    args = parser.parse_args()
    if args.apply:
        branch = subprocess.check_output(
            ["git", "branch", "--show-current"], cwd=ROOT, text=True
        ).strip()
        if branch != BRANCH:
            raise ValueError(f"Refusing branch {branch!r}; expected {BRANCH}")
    if args.archive.stat().st_size > 80_000_000:
        raise ValueError("Archive exceeds approved size limit")
    raw = args.archive.read_bytes()
    if digest(raw) != ZIP_SHA:
        raise ValueError("Archive is not the exact approved ZIP")
    approval = json.loads(APPROVAL.read_text(encoding="utf-8"))
    allowed = subjects()
    if len(allowed) != 35 or set(approval) != allowed:
        raise ValueError("Approval does not cover the exact 35 subjects")
    for subject, entry in approval.items():
        if entry.get("approved") is not True or not re.fullmatch(
            r"[0-9a-f]{64}", entry.get("sha256", "")
        ):
            raise ValueError(f"Invalid approval: {subject}")

    from io import BytesIO
    with tempfile.TemporaryDirectory(prefix="calendar-print-") as td:
        incoming = Path(td)
        with zipfile.ZipFile(BytesIO(raw)) as archive:
            names = archive.namelist()
            if len(names) != len(set(names)):
                raise ValueError("Duplicate ZIP entries")
            expected = {f"print-art/{subject}.webp" for subject in allowed}
            if {name for name in names if name.startswith("print-art/")} != expected:
                raise ValueError("Unexpected or missing artwork entries")
            packaged = json.loads(archive.read("calendar_print_art_approved.json"))
            if packaged != approval:
                raise ValueError("Packaged approvals differ from repository approvals")
            credits = archive.read(CREDITS_NAME)
            if digest(credits) != CREDITS_SHA:
                raise ValueError("Attribution register checksum mismatch")
            for subject in sorted(allowed):
                data = archive.read(f"print-art/{subject}.webp")
                if digest(data) != approval[subject]["sha256"]:
                    raise ValueError(f"Artwork checksum mismatch: {subject}")
                (incoming / f"{subject}.webp").write_bytes(data)

        validated = scan(incoming, allowed)
        if set(validated) != allowed:
            raise ValueError("Artwork validation failed")
        if CREDITS_TARGET.is_symlink() or CREDITS_TARGET.resolve() != CREDITS_TARGET:
            raise ValueError("Unsafe attribution destination")
        if CREDITS_TARGET.exists() and digest(CREDITS_TARGET.read_bytes()) != CREDITS_SHA:
            raise ValueError("Refusing to replace existing attribution")
        existing = scan(TARGET, allowed) if TARGET.is_dir() else {}
        for subject, (path, meta) in existing.items():
            if path.suffix != ".webp" or meta["sha256"] != approval[subject]["sha256"]:
                raise ValueError(f"Refusing to replace existing artwork: {subject}")
        print(f"Validated {len(validated)}/35 exact artwork hashes and attribution.")
        command = [sys.executable, str(ROOT / "tools/import_print_art.py"),
                   str(incoming), "--review", str(APPROVAL), "--require-complete"]
        if args.apply:
            command.append("--apply")
        subprocess.run(command, cwd=ROOT, check=True)
        if args.apply:
            if not CREDITS_TARGET.exists():
                with CREDITS_TARGET.open("xb") as output:
                    output.write(credits)
            if digest(CREDITS_TARGET.read_bytes()) != CREDITS_SHA:
                raise ValueError("Attribution copy mismatch")
            installed = scan(TARGET, allowed)
            if set(installed) != allowed or any(
                meta["sha256"] != approval[subject]["sha256"]
                for subject, (_, meta) in installed.items()
            ):
                raise ValueError("Installed collection failed verification")
            print("Installed 35/35 artwork files and attribution; no Git or build actions.")
        else:
            print("Validation only; repository assets unchanged.")


if __name__ == "__main__":
    try:
        run()
    except (OSError, ValueError, KeyError, zipfile.BadZipFile,
            subprocess.CalledProcessError) as exc:
        print(f"ERROR: {exc}", file=sys.stderr)
        sys.exit(1)
