#!/usr/bin/env python3
"""Static offline editorial inventory audit. Does not import artwork or build APK."""
import json, re
from pathlib import Path
root = Path(__file__).resolve().parents[1]
def load(path):
    return json.loads((root / path).read_text(encoding="utf-8"))
def require(condition, message):
    if not condition:
        raise SystemExit(message)
inventory = load("tools/iconography-inventory.json")
records = load("tools/historical-art.json")
rows = inventory["dates"]
counts = inventory["counts"]
require(counts["allImages"] <= 249, "Editorial catalogue frozen at 249 artwork records")
by_id = {r["id"]: r for r in records}
require(len(by_id) == len(records) == counts["importRecords"], "Duplicate/missing import IDs")
require(counts["allImages"] == counts["baseImages"] + len(records), "Image count mismatch")
java_dir = root / "app/src/main/java/com/shlemko/upckpcalendar"
feast = (java_dir / "FeastIcon.java").read_text(encoding="utf-8")
art = (java_dir / "Artwork.java").read_text(encoding="utf-8")
movable_java, fixed_java = feast.split("static String fixedForDate", 1)
fixed = {}
for cases, icon in re.findall(r'((?:case \d+:\s*)+)return "([^"]+)"', fixed_java):
    for value in re.findall(r"case (\d+):", cases):
        date = int(value)
        require(date not in fixed, f"Duplicate Java date: {date}")
        fixed[date] = icon
additional = {}
for value, icon in re.findall(r'if\(md==(\d+)\)ids\.add\("([^"]+)"\);', art):
    additional.setdefault(int(value), set()).add(icon)
movable = {}
for value, icon in re.findall(r'case (-?\d+): return "([^"]+)"', movable_java):
    offset = int(value)
    require(offset not in movable, f"Duplicate movable offset: {offset}")
    movable[offset] = icon
day_map = {r["date"]: r for r in rows}
require(len(day_map) == len(rows) == counts["days"] == 366, "Date count mismatch")
pinned = total = multi = covered = 0
base_rows = load("app/src/main/assets/art/credits.json")
base_ids = {r["id"] for r in base_rows if r["id"] not in by_id}
base_ids |= set(load("app/src/main/assets/art/unavailable.json")) - set(by_id)
require(len(base_ids) == counts["baseImages"], "Base count mismatch")
known_ids = base_ids | set(by_id)
require(len(known_ids) == counts["allImages"], "Overlapping IDs")
for date, row in day_map.items():
    n = int(date.replace("-", ""))
    expected = set(row["icon_ids"])
    actual = additional.get(n, set()) | ({fixed[n]} if n in fixed else set())
    require(len(expected) == len(row["icon_ids"]) and expected <= known_ids and expected == actual,
            f"Calendar/Java mismatch {date}: {expected ^ actual}")
    is_pinned = bool(expected) and all(icon not in by_id or by_id[icon].get("sha1") for icon in expected)
    covered += bool(expected)
    require(row["coverage"] == ("no_quality_source" if not expected else "source_pinned" if is_pinned else "source_pending"),
            f"Coverage mismatch: {date}")
    pinned += is_pinned
    total += len(expected)
    multi += len(expected) > 1
require(pinned == counts["sourcePinned"], "Source-pinned count mismatch")
require(covered == counts["covered"] and len(rows) - covered == counts["uncovered"], "Coverage count mismatch")
require(set(movable.values()) <= known_ids, "Unknown movable ID")
for record in records:
    require(record["file"] != "Menaion icon (17 c., TsAK) - July.jpg", "Rejected July menaion")
    dimensions = record.get("crop", [0, 0, record.get("original_width"), record.get("original_height")])[2:]
    if all(v is not None for v in dimensions):
        require(min(dimensions) >= 240 and max(dimensions) >= 400, f"Low-resolution artwork: {record['id']}")
    for date in record["dates"]:
        require(date in day_map and record["id"] in day_map[date]["icon_ids"],
                f"Unmapped source {record['id']} {date}")
    for offset in record.get("paschaOffsets", []):
        require(movable.get(offset) == record["id"], f"Unmapped movable source {record['id']}")
snapshot = load("app/src/androidTest/assets/expected-artwork.json")
require(snapshot == {"count": counts["allImages"], "fixed": {date: row["icon_ids"] for date, row in day_map.items()}, "movable": {str(offset): icon for offset, icon in movable.items()}}, "Android test expectations out of sync")
print(json.dumps({"dates": len(rows), "images": counts["allImages"], "fixedLinks": total,
                  "multiImageDates": multi, "movableRules": len(movable),
                  "sourcePinned": pinned, "covered": covered, "uncovered": len(rows)-covered}, ensure_ascii=False, indent=2))
