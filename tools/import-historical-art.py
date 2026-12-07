#!/usr/bin/env python3
"""Import reviewed historical icons; run manually from repository with Pillow installed.
Original checksums are pinned to Commons file records. No runtime network requests."""
from pathlib import Path
from urllib.request import Request, urlopen
from hashlib import sha1
import io, json
from PIL import Image, ImageOps

root = Path(__file__).resolve().parents[1]
items = json.loads((root / "tools/historical-art.json").read_text(encoding="utf-8"))
destinations = [root / "app/src/main/assets/art", root / "docs/data/art"]
destinations = [d for d in destinations if (d / "credits.json").is_file()]
if not destinations:
    raise SystemExit("No artwork catalogues found")
prepared = []
for item in items:
    req = Request(item["url"], headers={"User-Agent": "UOC-KP-Calendar-art-import/1.0 (https://github.com/famous37/kalendar-upckp-android)"})
    with urlopen(req, timeout=45) as response:
        raw = response.read(20_000_001)
    if len(raw) > 20_000_000 or sha1(raw).hexdigest() != item["sha1"]:
        raise SystemExit("Unexpected original file: " + item["id"])
    with Image.open(io.BytesIO(raw)) as original:
        image = ImageOps.exif_transpose(original).convert("RGB")
        image.thumbnail((1600,1600), Image.Resampling.LANCZOS)
        output = io.BytesIO()
        image.save(output, "WEBP", quality=88, method=6)
    credit = {k: item[k] for k in ("id","title","title_en","file","source","artist","license")}
    for key in ("artist_en", "licenseUrl"):
        if key in item: credit[key] = item[key]
    credit.update(width=image.width,height=image.height)
    prepared.append((credit,output.getvalue()))
for directory in destinations:
    credits_path = directory / "credits.json"
    existing = json.loads(credits_path.read_text(encoding="utf-8"))
    new_ids = {credit["id"] for credit, _ in prepared}
    existing = [row for row in existing if row["id"] not in new_ids and row["id"] != "byzantine_saints"]
    (directory / "byzantine_saints.webp").unlink(missing_ok=True)
    for credit, data in prepared:
        (directory / (credit["id"]+".webp")).write_bytes(data)
        existing.append(credit)
    credits_path.write_text(json.dumps(existing,ensure_ascii=False,indent=2)+"\n",encoding="utf-8")
sw = root / "docs/sw.js"
if sw.exists():
    import re
    text = sw.read_text(encoding="utf-8")
    match = re.search(r"const PRECACHE = (\[.*?\]);",text,re.S)
    if match:
        # JavaScript string arrays can use either single or double quotes.
        # Parse literals only (never execute JavaScript), then validate the schema.
        from ast import literal_eval
        paths = literal_eval(match.group(1))
        if not isinstance(paths, list) or not all(isinstance(p, str) for p in paths):
            raise SystemExit("Invalid service worker PRECACHE list")
        for item in items:
            path = "./data/art/" + item["id"] + ".webp"
            if path not in paths: paths.append(path)
        sw.write_text(text[:match.start(1)]+json.dumps(paths)+text[match.end(1):],encoding="utf-8")
print("Imported verified artwork into", *destinations)
