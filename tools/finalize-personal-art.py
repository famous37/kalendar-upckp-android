#!/usr/bin/env python3
"""Materialize the reviewed offline collection, without building or publishing an app."""
import io
import json
import runpy
import shutil
import subprocess
import sys
import tempfile
import time
from hashlib import sha1, sha256
from pathlib import Path
from PIL import Image, ImageOps
from art_budget import encode_webp, profile, require_budget, require_quality_dimensions

ROOT = Path(__file__).resolve().parents[1]
ART = ROOT / "app/src/main/assets/art"
TOOLS = ROOT / "tools"
HALFTONE = {"maurice_martyr", "titus_presbyter_kyiv_caves"}
MOVABLE = {"palm", "pascha", "ascension", "pentecost", "all_saints"}

def read(name):
    return json.loads((TOOLS / name).read_text(encoding="utf-8"))

def dump(path, value):
    path.write_text(json.dumps(value, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")

def require(value, message):
    if not value:
        raise ValueError(message)

def credit(row, image, data, quality, source_hash):
    item = {k: row[k] for k in ("id", "title", "title_en", "file", "source", "artist", "artist_en", "license", "licenseUrl") if k in row}
    item.update(width=image.width, height=image.height, webpQuality=quality,
                webpBytes=len(data), sourceSha1=source_hash, derivedSha256=sha256(data).hexdigest(),
                changes=("Кадрування; " if row.get("crop") else "") + "адаптація зображення для видання",
                changes_en=("Cropping; " if row.get("crop") else "") + "image adaptation for this edition")
    return item

def store(folder, row, image, data, quality, source_hash, expected=None):
    require_quality_dimensions(image.size, row["id"])
    require(len(data) <= profile(row)[2], "Image exceeds budget: " + row["id"])
    require(68 <= quality <= 84, "Unexpected quality")
    if expected:
        require(sha256(data).hexdigest() == expected, "Audited derivative mismatch: " + row["id"])
    with Image.open(io.BytesIO(data)) as decoded:
        require(decoded.format == "WEBP" and decoded.size == image.size, "Invalid WebP")
        decoded.load()
    (folder / (row["id"] + ".webp")).write_bytes(data)
    return credit(row, image, data, quality, source_hash)

def main():
    inventory = read("iconography-inventory.json")
    historical = read("historical-art.json")
    imported_ids = {x["id"] for x in historical}
    existing = json.loads((ART / "credits.json").read_text(encoding="utf-8"))
    base = {x["id"]: x for x in existing if x["id"] not in imported_ids}
    queue = {x["file"]: x for x in read("final-replacement-review-queue.json")["records"]}
    review = read("final-encoded-webp-visual-review.json")
    selected = {x["id"]: queue[x["file"]] for x in review["records"] if x["editorialDisposition"].startswith("preferred")}
    # Prefer the independently documented CC0 museum print for Pamphilus.
    selected["pamphilus_caesarea"] = queue["St. Pamphilus and St. Porphyrius, Martyrs Met DP890981.jpg"]
    require(len(selected) == 13 and len(base) == 20 and len(imported_ids) == 229, "Unexpected inventory")
    meta = {}
    for filename in ("replacement-art-candidates.json", "cross-replacement-candidates.json",
                     "basil-replacement-candidates.json", "remaining-art-replacement-candidates.json",
                     "final-seven-replacement-candidates.json", "final-three-replacement-candidates.json",
                     "final-provenance-followup.json", "cassian-provenance-followup.json"):
        for row in read(filename)["records"]:
            meta[row["file"]] = row
    fallback = {
        "basil": ("Невідомий іконописець, XIX ст. · Чачерський історико-етнографічний музей", "Unknown icon painter, 19th century · Chachersk Historical and Ethnographic Museum"),
        "john_theologian": ("Невідомий іконописець · Греція, XVI ст.", "Unknown icon painter · Greece, 16th century"),
        "theodosius_cenobiarch": ("Невідомий іконописець · XVIII ст.", "Unknown icon painter · 18th century"),
        "maximus_confessor": ("Строгановська школа · початок XVII ст.", "Stroganov school · early 17th century"),
    }
    audit = runpy.run_path(str(TOOLS / "audit-base-art-originals.py"))
    def original(file, digest, size=None, url=None):
        if url is None:
            info = audit["commons_info"](file)
            require(info["sha1"] == digest, "Source revision changed: " + file)
            url = info["url"]
            size = info["size"]
        raw = audit["read_https"](url, "upload.wikimedia.org", 20_000_000)
        require(sha1(raw).hexdigest() == digest and (size is None or len(raw) == size), "Source mismatch: " + file)
        time.sleep(2)
        with Image.open(io.BytesIO(raw)) as im:
            return ImageOps.exif_transpose(im).convert("RGB")
    ordinary = [row for row in historical if row["id"] not in selected and row["id"] not in HALFTONE and row["id"] != "anthony_great"]
    require(len(ordinary) == 215, "Unexpected standard import count")
    with tempfile.TemporaryDirectory(prefix="personal-art-") as tmp:
        stage = Path(tmp)
        st = stage / "tools"; st.mkdir()
        folder = stage / "app/src/main/assets/art"; folder.mkdir(parents=True)
        for name in ("import-historical-art.py", "art_budget.py"):
            shutil.copy2(TOOLS / name, st / name)
        dump(st / "historical-art.json", ordinary)
        dump(st / "iconography-inventory.json", {"counts": {"baseImages": 0, "importRecords": len(ordinary), "allImages": len(ordinary)}})
        dump(folder / "credits.json", [])
        subprocess.run([sys.executable, "-u", str(st / "import-historical-art.py"), "--android-only"], check=True)
        credits = json.loads((folder / "credits.json").read_text(encoding="utf-8"))
        require(len(credits) == 215, "Ordinary import incomplete")
        historical_by_id = {x["id"]: x for x in historical}
        # Reproduce the visually reviewed replacements without rerunning searches.
        for ident, x in selected.items():
            m = meta[x["file"]]
            row = dict(historical_by_id.get(ident, base.get(ident, {})))
            for key in ("crop", "url", "editorial_note", "revision_minute", "sha1", "original_width", "original_height"):
                row.pop(key, None)
            art, art_en = fallback.get(ident, ("Невідомий автор", "Unknown artist"))
            license = m["license"]
            require(license in {"CC0 1.0", "Public Domain Mark 1.0"}, "Unexpected replacement licence")
            row.update(id=ident, file=x["file"], source=m["source"], artist=m.get("artist", art),
                       artist_en=m.get("artist_en", art_en), license=license,
                       licenseUrl="https://creativecommons.org/publicdomain/zero/1.0/" if license == "CC0 1.0" else "https://creativecommons.org/publicdomain/mark/1.0/",
                       sha1=x["sourceSha1"], url=x["sourceUrl"], revision_minute=x["timestamp"][:16],
                       original_width=x["originalSize"][0], original_height=x["originalSize"][1],
                       editorial_note="Відібране історичне зображення з відкритого джерела; атрибуцію збережено.")
            image = original(x["file"], x["sourceSha1"], x["sourceBytes"], x["sourceUrl"])
            require(list(image.size) == x["originalSize"], "Original dimensions differ")
            im, data, quality = encode_webp(image, row)
            require(list(im.size) == x["size"] and quality == x["webpQuality"] and len(data) == x["webpBytes"], "Replacement differs from reviewed file: " + ident)
            credits.append(store(folder, row, im, data, quality, x["sourceSha1"], x["derivedSha256"]))
            if ident in imported_ids:
                historical_by_id[ident] = row
            print("Imported reviewed replacement", ident, flush=True)
        # Same previously verified base originals, at the already established size budget.
        for x in read("base-art-originals-audit-result.json")["records"]:
            ident = x["id"]
            if ident in selected:
                continue
            row = dict(base[ident])
            if ident in MOVABLE:
                row["paschaOffsets"] = [0]
            image = original(row["file"], x["sourceSha1"], x["sourceBytes"])
            im, data, quality = encode_webp(image, row)
            require(list(im.size) == x["candidateSize"] and quality == x["candidateQuality"] and len(data) == x["candidateBytes"], "Base derivative differs: " + ident)
            credits.append(store(folder, row, im, data, quality, x["sourceSha1"], x["candidateSha256"]))
            print("Imported base artwork", ident, flush=True)
        # Anthony already passed a separate cwebp profile; preserve its exact parameters.
        row = historical_by_id["anthony_great"]
        trial = next(x for x in read("targeted-art-encoding-result.json")["records"] if x["id"] == row["id"])
        best = trial["bestCandidates"][0]
        im = original(row["file"], row["sha1"], url=row.get("url"))
        im.thumbnail((max(best["size"]), max(best["size"])), Image.Resampling.LANCZOS)
        require(list(im.size) == best["size"], "Anthony dimensions differ")
        src, dst = stage / "anthony.png", stage / "anthony.webp"
        im.save(src)
        subprocess.run(["cwebp", "-quiet", "-preset", best["preset"], "-q", str(best["quality"]), "-m", "6", "-sns", str(best["sns"]), str(src), "-o", str(dst)], check=True)
        credits.append(store(folder, row, im, dst.read_bytes(), best["quality"], row["sha1"], best["sha256"]))
        # The two binary halftone plates need a distinct resampling kernel.
        # Reuse the reviewed, pinned WebP files instead of re-encoding them
        # with Lanczos; fail before changing any assets if their identity differs.
        audit_file = ROOT / "audit/personal-february-screen-plates-2026-12-17.json"
        pinned = json.loads(audit_file.read_text(encoding="utf-8"))["records"]
        require({r["id"] for r in pinned} == HALFTONE, "February plate registry mismatch")
        existing_by_id = {r["id"]: r for r in existing}
        for record in pinned:
            ident = record["id"]
            current = existing_by_id[ident]
            row = historical_by_id[ident]
            require(row["sha1"] == current["sourceSha1"] == record["sourceSha1"], "Changed source: " + ident)
            raw = (ART / (ident + ".webp")).read_bytes()
            require(current["derivedSha256"] == record["derivedSha256"] == sha256(raw).hexdigest(),
                    "Unreviewed plate: " + ident)
            require(len(raw) == current["webpBytes"] == record["webpBytes"] <= profile(row)[2],
                    "February plate size changed: " + ident)
            require_quality_dimensions(record["size"], ident)
            (folder / (ident + ".webp")).write_bytes(raw)
            credits.append(current)
        credits.sort(key=lambda x: x["id"])
        ids = {x["id"] for x in credits}
        require(len(credits) == len(ids) == 249 and ids == (imported_ids | set(base)), "Incomplete staged collection")
        require({p.stem for p in folder.glob("*.webp")} == ids, "Staged files mismatch")
        dump(folder / "credits.json", credits)
        dump(folder / "unavailable.json", [])
        require_budget(len(credits), sum(p.stat().st_size for p in folder.iterdir() if p.is_file()))
        # Only after the complete available collection passes validation, write active assets.
        for p in ART.glob("*.webp"):
            if p.stem not in ids:
                p.unlink()
        for p in folder.iterdir():
            if p.is_file():
                shutil.copy2(p, ART / p.name)
        dump(TOOLS / "historical-art.json", [historical_by_id[x["id"]] for x in historical])
        # Keep editorial date mappings intact; only refresh the source-status bookkeeping.
        for day in inventory["dates"]:
            planned = day["icon_ids"]
            pinned = bool(planned) and all(i not in historical_by_id or historical_by_id[i].get("sha1") for i in planned)
            day["coverage"] = "no_quality_source" if not planned else "source_pinned" if pinned else "source_pending"
        inventory["counts"]["sourcePinned"] = sum(day["coverage"] == "source_pinned" for day in inventory["dates"])
        dump(TOOLS / "iconography-inventory.json", inventory)
        print("Imported all 249 offline artworks.", flush=True)

if __name__ == "__main__":
    main()
