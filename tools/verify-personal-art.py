#!/usr/bin/env python3
import io,json,sys,zipfile
from hashlib import sha256
from pathlib import Path
from PIL import Image
from art_budget import profile, require_budget, require_quality_dimensions
root=Path(__file__).resolve().parents[1]
if len(sys.argv)>2: raise SystemExit("Expected a single APK")
archive=zipfile.ZipFile(sys.argv[1]) if len(sys.argv)==2 else None
if archive:
    natives = sorted(name for name in archive.namelist() if name.lower().endswith(".so"))
    print(f"Debug archive: {Path(sys.argv[1]).stat().st_size} bytes; packaged .so: {len(natives)}")
    if natives:
        raise ValueError(f"Native payload requires separate ELF and 16 KB ZIP alignment review: {natives}")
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
assert unavailable == set(["acepsimas_joseph_aithalas","anastasius_antioch","arsenius_tver","basil_ephrem_cherson","chrysanthus_daria","clement_ancyra","cosmas_auxentius","cyrus_john","ephrem_syrian","eustratius_kyiv_caves","gregory_wonderworker_kyiv_caves","hermylus_stratonicus","hypatius_gangra","james_confessor_march24","jeremiah_kyiv_caves","john_egypt_clairvoyant","mark_arethusa","maurice_martyr","nicander_martyr","nikon_kyiv_caves","photios","quadratus_nicomedia","sabinus_martyr","tatiana","thomas_constantinople","titus_presbyter_kyiv_caves","seraphim_sarov","matthew_kyiv_caves"]), "Unexpected artwork exclusion"
assert not ids & unavailable
assert len(rows)==len(ids)==expected-len(unavailable),(len(rows),len(ids),expected,unavailable)
assert names=={i+".webp" for i in ids},(names^{i+".webp" for i in ids})
imported={row["id"]:row for row in json.loads((root/"tools/historical-art.json").read_text(encoding="utf-8"))}
assert set(imported)-unavailable<=ids
pixels={}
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
    # verify() alone can be a no-op for WebP. Actually decode every packaged image.
    with Image.open(io.BytesIO(data)) as im:
        rgba=im.convert("RGBA")
        key=(rgba.size,sha256(rgba.tobytes()).hexdigest())
        if key in pixels:
            raise ValueError(f"Duplicate artwork pixels: {pixels[key]}, {row['id']}")
        pixels[key]=row["id"]
assert {"theodore_tiron","sabbas_sanctified","onuphrius_great"}<=ids
assert ["last_supper","thomas_sunday","circumcision","beheading_john","myrrhbearers","lamentation","olga","barbara","john_damascus","akathist"] and set(["last_supper","thomas_sunday","circumcision","beheading_john","myrrhbearers","lamentation","olga","barbara","john_damascus","akathist"])<=ids
print(f"{len(ids)} verified offline icons; {len(unavailable)} unavailable",flush=True)
