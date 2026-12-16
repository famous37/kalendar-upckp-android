#!/usr/bin/env python3
import io,json,sys,zipfile
from pathlib import Path
from PIL import Image
root=Path(__file__).resolve().parents[1]
if len(sys.argv)>2: raise SystemExit("Expected a single APK")
archive=zipfile.ZipFile(sys.argv[1]) if len(sys.argv)==2 else None
prefix="assets/art/"
directory=root/"app/src/main/assets/art"
def read(name): return archive.read(prefix+name) if archive else (directory/name).read_bytes()
names={n[len(prefix):] for n in archive.namelist() if n.startswith(prefix) and n.endswith(".webp")} if archive else {p.name for p in directory.glob("*.webp")}
rows=json.loads(read("credits.json"))
ids={r["id"] for r in rows}
expected=json.loads((root/"tools/iconography-inventory.json").read_text(encoding="utf-8"))["counts"]["allImages"]
assert len(rows)==len(ids)==expected,(len(rows),len(ids),expected)
assert names=={i+".webp" for i in ids},(names^{i+".webp" for i in ids})
for row in rows:
    assert row["source"].startswith("https://") and row["license"]
    with Image.open(io.BytesIO(read(row["id"]+".webp"))) as im:
        assert im.format=="WEBP" and im.size==(row["width"],row["height"]),row["id"]
        im.verify()
assert {"theodore_tiron","sabbas_sanctified","onuphrius_great"}<=ids
assert ["last_supper","thomas_sunday","circumcision","beheading_john","myrrhbearers","lamentation","olga","barbara","john_damascus","akathist"] and set(["last_supper","thomas_sunday","circumcision","beheading_john","myrrhbearers","lamentation","olga","barbara","john_damascus","akathist"])<=ids
print(f"{len(ids)}/{expected} complete verified offline icons",flush=True)
