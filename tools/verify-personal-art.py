#!/usr/bin/env python3
import io,json,sys,zipfile
from hashlib import sha256
from pathlib import Path
from PIL import Image
from art_budget import profile, require_budget, require_quality_dimensions
root=Path(__file__).resolve().parents[1]
if len(sys.argv)>2: raise SystemExit("Expected a single APK")
archive=zipfile.ZipFile(sys.argv[1]) if len(sys.argv)==2 else None
prefix="assets/art/"
directory=root/"app/src/main/assets/art"
def read(name): return archive.read(prefix+name) if archive else (directory/name).read_bytes()
names={n[len(prefix):] for n in archive.namelist() if n.startswith(prefix) and n.endswith(".webp")} if archive else {p.name for p in directory.glob("*.webp")}
catalog_bytes=read("credits.json")
rows=json.loads(catalog_bytes)
require_budget(len(rows), len(catalog_bytes)+sum(len(read(name)) for name in names))
ids={r["id"] for r in rows}
expected=json.loads((root/"tools/iconography-inventory.json").read_text(encoding="utf-8"))["counts"]["allImages"]
try:
    unavailable=set(json.loads(read("unavailable.json")))
except (FileNotFoundError, KeyError):
    unavailable=set()
assert unavailable <= {"maurice_martyr","titus_presbyter_kyiv_caves"},unavailable
assert not ids & unavailable
assert len(rows)==len(ids)==expected-len(unavailable),(len(rows),len(ids),expected,unavailable)
assert names=={i+".webp" for i in ids},(names^{i+".webp" for i in ids})
imported={row["id"]:row for row in json.loads((root/"tools/historical-art.json").read_text(encoding="utf-8"))}
assert set(imported)-unavailable<=ids
for row in rows:
    assert row["source"].startswith("https://") and row["license"]
    data=read(row["id"]+".webp")
    if row["id"] in imported:
        item=imported[row["id"]]
        assert row["source"]==item["source"] and row["license"]==item["license"],row["id"]
        assert len(row["sourceSha1"])==40 and all(c in "0123456789abcdef" for c in row["sourceSha1"]),row["id"]
        if item.get("sha1"):
            assert row["sourceSha1"]==item["sha1"],row["id"]
        assert row["derivedSha256"]==sha256(data).hexdigest(),row["id"]
        maximum, minimum, byte_cap = profile(item)
        assert len(data)<=byte_cap and max(row["width"],row["height"])<=maximum,row["id"]
        assert row["webpBytes"]==len(data) and 68<=row["webpQuality"]<=84,row["id"]
        require_quality_dimensions((row["width"],row["height"]),row["id"])
        assert row["changes"] and row["changes_en"],row["id"]
    if row["license"].startswith("CC BY"):
        assert row["licenseUrl"].startswith("https://creativecommons.org/licenses/"),row["id"]
        assert row["artist"] and row["artist_en"] and row["changes"] and row["changes_en"],row["id"]
    with Image.open(io.BytesIO(data)) as im:
        assert im.format=="WEBP" and im.size==(row["width"],row["height"]),row["id"]
        im.verify()
assert {"theodore_tiron","sabbas_sanctified","onuphrius_great"}<=ids
assert ["last_supper","thomas_sunday","circumcision","beheading_john","myrrhbearers","lamentation","olga","barbara","john_damascus","akathist"] and set(["last_supper","thomas_sunday","circumcision","beheading_john","myrrhbearers","lamentation","olga","barbara","john_damascus","akathist"])<=ids
print(f"{len(ids)} verified offline icons; {len(unavailable)} unavailable",flush=True)
