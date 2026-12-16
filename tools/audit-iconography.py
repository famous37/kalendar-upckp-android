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
require(counts["allImages"] <= 457, "Editorial catalogue frozen at 457 artwork records")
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
pinned = total = multi = 0
for date, row in day_map.items():
    n = int(date.replace("-", ""))
    expected = set(row["icon_ids"])
    actual = additional.get(n, set()) | ({fixed[n]} if n in fixed else set())
    require(len(expected) == len(row["icon_ids"]) and expected and expected == actual,
            f"Calendar/Java mismatch {date}: {expected ^ actual}")
    is_pinned = all(icon not in by_id or by_id[icon].get("sha1") for icon in expected)
    require(row["coverage"] == ("source_pinned" if is_pinned else "source_pending"),
            f"Coverage mismatch: {date}")
    pinned += is_pinned
    total += len(expected)
    multi += len(expected) > 1
require(pinned == counts["sourcePinned"], "Source-pinned count mismatch")
for record in records:
    for date in record["dates"]:
        require(date in day_map and record["id"] in day_map[date]["icon_ids"],
                f"Unmapped source {record['id']} {date}")
    for offset in record.get("paschaOffsets", []):
        require(movable.get(offset) == record["id"], f"Unmapped movable source {record['id']}")
print(json.dumps({"dates": len(rows), "images": counts["allImages"], "fixedLinks": total,
                  "multiImageDates": multi, "movableRules": len(movable),
                  "sourcePinned": pinned}, ensure_ascii=False, indent=2))
