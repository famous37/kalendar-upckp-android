#!/usr/bin/env python3
"""Export exact audited replacement WebPs to a new LOCAL directory outside the repo.
No Android build, no upload, no active catalogue edits, no approval.
Requires network access and Pillow==11.3.0. Run from a trusted local checkout:
  python -m pip install Pillow==11.3.0
  python tools/export-final-review-local.py --output /path/to/new-review-dir
"""
import argparse
import io
import json
import re
import runpy
import sys
import time
from hashlib import sha1, sha256
from pathlib import Path
from urllib.parse import urlparse
import PIL
from PIL import Image, ImageOps

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / "tools"))
from art_budget import encode_webp, require_quality_dimensions


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--output", required=True, type=Path)
    args = parser.parse_args()
    output = args.output.expanduser().resolve()
    if output == ROOT or ROOT in output.parents:
        parser.error("Output must be outside the repository.")
    if output.exists():
        parser.error("Output must be a new, nonexistent directory.")
    if PIL.__version__ != "11.3.0":
        parser.error("Use the audited Pillow version 11.3.0.")
    queue = json.loads((ROOT / "tools/final-replacement-review-queue.json").read_text())
    records = queue["records"]
    if len(records) != 25 or len({r["id"] for r in records}) != 13:
        raise SystemExit("Unexpected candidate inventory; check the current checkpoint.")
    audit = runpy.run_path(str(ROOT / "tools/audit-base-art-originals.py"))
    output.mkdir(parents=True, exist_ok=False)
    results = []
    for i, row in enumerate(records, 1):
        ident = row["id"]
        entry = {"id": ident, "file": row["file"], "sourceSha1": row["sourceSha1"],
                 "expectedDerivedSha256": row["derivedSha256"],
                 "visualApproval": False, "licenseApproval": False}
        try:
            if not re.fullmatch(r"[a-z0-9_]+", ident):
                raise ValueError("Invalid artwork ID")
            if row.get("status") != "technical_pass_pending_visual_and_license_review":
                raise ValueError("Candidate was not technically verified")
            info = audit["commons_info"](row["file"])
            if (info["sha1"] != row["sourceSha1"] or
                info["timestamp"] != row["timestamp"] or
                [info["width"], info["height"]] != row["originalSize"]):
                raise ValueError("Source revision mismatch")
            if urlparse(info["url"]).hostname != "upload.wikimedia.org":
                raise ValueError("Unexpected source host")
            raw = audit["read_https"](info["url"], "upload.wikimedia.org", 20_000_000)
            if len(raw) != row["sourceBytes"] or sha1(raw).hexdigest() != row["sourceSha1"]:
                raise ValueError("Source byte mismatch")
            with Image.open(io.BytesIO(raw)) as im:
                if list(im.size) != row["originalSize"]:
                    raise ValueError("Source geometry mismatch")
                original = ImageOps.exif_transpose(im).convert("RGB")
            candidate, data, quality = encode_webp(original, row)
            require_quality_dimensions(candidate.size, ident)
            if (len(data) != row["webpBytes"] or len(data) > 49152 or
                sha256(data).hexdigest() != row["derivedSha256"] or
                list(candidate.size) != row["size"] or quality != row["webpQuality"]):
                raise ValueError("Encoded bytes differ from audited result; not exported")
            with Image.open(io.BytesIO(data)) as check:
                if check.format != "WEBP" or list(check.size) != row["size"]:
                    raise ValueError("Unexpected decoded geometry")
                check.verify()
            name = f"{i:02d}-{ident}-{row['sourceSha1'][:12]}.webp"
            (output / name).write_bytes(data)
            entry.update(status="exported_exact_audited_webp", filename=name,
                         bytes=len(data), size=list(candidate.size))
        except (OSError, ValueError, KeyError, TypeError) as exc:
            entry.update(status="not_exported", error=str(exc))
        results.append(entry)
        print(json.dumps(entry, ensure_ascii=False), flush=True)
        time.sleep(2)
    manifest = {"scope": "Local visual review only; no approval or publication",
                "candidateCount": len(records),
                "exportedCount": sum(x["status"] == "exported_exact_audited_webp" for x in results),
                "records": results}
    (output / "review-manifest.json").write_text(
        json.dumps(manifest, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    return 0 if manifest["exportedCount"] == len(records) else 1


if __name__ == "__main__":
    raise SystemExit(main())
