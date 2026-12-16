#!/usr/bin/env python3
"""Import reviewed historical icons; run manually from repository with Pillow installed.
Original checksums are pinned to Commons file records. No runtime network requests."""
from pathlib import Path
from urllib.request import Request, urlopen
from urllib.parse import urlencode, unquote, urlparse
from hashlib import sha1, sha256
from urllib.error import HTTPError, URLError
from email.utils import parsedate_to_datetime
from datetime import datetime, timezone
import io, json, time, argparse

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("--android-only", action="store_true", help="Do not modify web assets or service worker")
parser.add_argument("--audit-only", action="store_true", help="Verify source and derived bytes without writing app or web assets")
parser.add_argument("--id", action="append", default=[], help="Audit only the specified artwork ID; repeat as needed")
parser.add_argument("--offline", action="store_true", help="Audit only already-cached originals with pinned SHA-1, without network access")
parser.add_argument("--collect-errors", action="store_true", help="Collect per-image quality failures; never write an incomplete catalogue")
args = parser.parse_args()
if (args.id or args.offline) and not args.audit_only:
    parser.error("--id and --offline require --audit-only")
from PIL import Image, ImageOps
from art_budget import encode_webp, require_budget, require_quality_dimensions

root = Path(__file__).resolve().parents[1]
items = json.loads((root / "tools/historical-art.json").read_text(encoding="utf-8"))
inventory = json.loads((root / "tools/iconography-inventory.json").read_text(encoding="utf-8"))
if len(items) != inventory["counts"]["importRecords"] or len({item["id"] for item in items}) != len(items):
    raise SystemExit("Invalid editorial inventory count or duplicate ID")
require_budget(inventory["counts"]["baseImages"] + len(items), 0)
if args.id:
    unknown=set(args.id)-{item["id"] for item in items}
    if unknown:
        parser.error("Unknown artwork IDs: "+", ".join(sorted(unknown)))
    items=[item for item in items if item["id"] in set(args.id)]
destinations = [root / "app/src/main/assets/art"]
if not args.android_only:
    destinations.append(root / "docs/data/art")
destinations = [d for d in destinations if (d / "credits.json").is_file()]
if not destinations:
    raise SystemExit("No artwork catalogues found")
cache = root / ".cache/historical-art"
cache.mkdir(parents=True, exist_ok=True)
def revision_sha1(item):
    minute = item["revision_minute"]
    params = urlencode({"action":"query", "titles":"File:"+item["file"],
        "prop":"imageinfo", "iiprop":"url|sha1|size|timestamp",
        "iilimit":"1", "format":"json", "formatversion":"2"})
    request = Request("https://commons.wikimedia.org/w/api.php?"+params,
        headers={"User-Agent":"UOC-KP-Calendar-art-import/1.2 (https://github.com/famous37/kalendar-upckp-android)"})
    with urlopen(request, timeout=60) as response:
        metadata = json.load(response)
    info = metadata["query"]["pages"][0]["imageinfo"][0]
    if (not info["timestamp"].startswith(minute+":") or
        info["width"] != item["original_width"] or info["height"] != item["original_height"] or
        urlparse(info["url"]).scheme != "https" or urlparse(info["url"]).hostname != "upload.wikimedia.org" or
        unquote(urlparse(info["url"]).path).rsplit("/",1)[-1].replace("_"," ") != item["file"].replace("_"," ")):
        raise SystemExit("Unexpected Commons revision: "+item["id"]+" actual="+json.dumps(info,ensure_ascii=False))
    print("Verified revision", item["id"], info["timestamp"], info["sha1"], flush=True)
    item["url"]=info["url"]
    return info["sha1"]

def download_verified(item):
    expected = item.get("sha1")
    if args.offline:
        if not expected or len(expected)!=40 or any(c not in "0123456789abcdef" for c in expected):
            raise SystemExit("Offline audit requires pinned SHA-1: "+item["id"])
        cached=cache/expected
        if not cached.is_file():
            raise SystemExit("Offline original missing: "+item["id"])
        if cached.stat().st_size>20_000_000:
            raise SystemExit("Offline original exceeds size limit: "+item["id"])
        raw=cached.read_bytes()
        if sha1(raw).hexdigest()!=expected:
            raise SystemExit("Offline SHA-1 mismatch: "+item["id"])
        return raw
    # A pinned, byte-verified original is sufficient even when its URL was
    # not recorded yet. Source dimensions and crop bounds are checked below.
    if expected:
        if len(expected) != 40 or any(c not in "0123456789abcdef" for c in expected):
            raise SystemExit("Invalid checksum: " + item["id"])
        pinned = cache / expected
        if pinned.is_file() and pinned.stat().st_size <= 20_000_000:
            raw = pinned.read_bytes()
            if sha1(raw).hexdigest() == expected:
                return raw
    # New records without a direct URL resolve the reviewed revision first.
    # Where a published checksum is recorded, both checks must agree.
    if not item.get("url") or not expected:
        actual = revision_sha1(item)
        if expected and expected != actual:
            raise SystemExit("Commons SHA-1 does not match reviewed source: "+item["id"])
        expected = actual
    if urlparse(item["url"]).scheme != "https" or urlparse(item["url"]).hostname != "upload.wikimedia.org":
        raise SystemExit("Unexpected source host: "+item["id"])
    if len(expected) != 40 or any(c not in "0123456789abcdef" for c in expected):
        raise SystemExit("Invalid checksum: " + item["id"])
    cached = cache / expected
    if cached.is_file():
        raw = cached.read_bytes()
        if len(raw) <= 20_000_000 and sha1(raw).hexdigest() == expected:
            return raw
        cached.unlink()
    req = Request(item["url"], headers={"User-Agent": "UOC-KP-Calendar-art-import/1.1 (https://github.com/famous37/kalendar-upckp-android)"})
    for attempt in range(5):
        try:
            print("Fetching", item["id"], flush=True)
            with urlopen(req, timeout=60) as response:
                raw = response.read(20_000_001)
            break
        except (HTTPError, URLError, TimeoutError) as exc:
            if isinstance(exc, HTTPError) and exc.code not in (429, 500, 502, 503, 504):
                raise
            if attempt == 4:
                raise
            delay = 60 * (attempt + 1)
            if isinstance(exc, HTTPError):
                retry = exc.headers.get("Retry-After", "")
                try:
                    delay = max(delay, int(retry))
                except ValueError:
                    if retry:
                        try:
                            delay = max(delay, int((parsedate_to_datetime(retry) - datetime.now(timezone.utc)).total_seconds()) + 1)
                        except (TypeError, ValueError):
                            pass
            if delay > 900:
                raise SystemExit("Server requested a long pause; retry the build later.")
            print("Temporary download failure:", item["id"], str(exc), "retry in", delay, "seconds", flush=True)
            time.sleep(delay)
    if len(raw) > 20_000_000 or sha1(raw).hexdigest() != expected:
        raise SystemExit("Unexpected original file: " + item["id"])
    cached.write_bytes(raw)
    time.sleep(2)
    return raw

prepared = []
failures = []
for item in items:
    try:
        if item["license"].startswith("CC BY") and (not item.get("licenseUrl","").startswith("https://creativecommons.org/licenses/") or not item.get("artist_en") or not item.get("artist")):
            raise SystemExit("Incomplete CC attribution: "+item["id"])
        raw = download_verified(item)
        with Image.open(io.BytesIO(raw)) as original:
            if "original_width" in item and original.size != (item["original_width"],item["original_height"]):
                raise SystemExit("Unexpected source dimensions: "+item["id"])
            image = ImageOps.exif_transpose(original).convert("RGB")
            if "crop" in item:
                x,y,w,h = item["crop"]
                if image.size != (item["original_width"],item["original_height"]) or min(x,y)<0 or min(w,h)<=0 or x+w>image.width or y+h>image.height:
                    raise SystemExit("Invalid annotated crop: "+item["id"])
                image = image.crop((x,y,x+w,y+h))
            require_quality_dimensions(image.size, item["id"])
            image, data, quality = encode_webp(image, item)
            require_quality_dimensions(image.size, item["id"])
        credit = {k: item[k] for k in ("id","title","title_en","file","source","artist","license")}
        for key in ("artist_en", "licenseUrl"):
            if key in item: credit[key] = item[key]
        credit.update(width=image.width,height=image.height,webpQuality=quality,webpBytes=len(data),
            changes=("Кадрування; " if "crop" in item else "")+"перетворення на WebP, за потреби зменшення розміру",
            changes_en=("Cropping; " if "crop" in item else "")+"WebP conversion, downscaling if needed",
            sourceSha1=sha1(raw).hexdigest(),derivedSha256=sha256(data).hexdigest())
        with Image.open(io.BytesIO(data)) as check:
            if check.format!="WEBP" or check.size!=(credit["width"],credit["height"]):
                raise SystemExit("Invalid derived image: "+item["id"])
            check.verify()
        prepared.append((credit,data))
    except ValueError as exc:
        if not args.collect_errors:
            raise
        failures.append({"id": item["id"], "error": str(exc)})
        print("Quality rejection:", item["id"], str(exc), flush=True)
if failures:
    print(json.dumps({"prepared": len(prepared), "qualityFailures": failures}, ensure_ascii=False, indent=2), flush=True)
    raise SystemExit("Incomplete artwork catalogue; no resources written")
if args.audit_only:
    print(json.dumps({"verified":len(prepared),"derivedBytes":sum(len(data) for _,data in prepared),"records":[credit for credit,_ in prepared]},ensure_ascii=False,indent=2))
    raise SystemExit(0)
# Check all destinations before changing any application resources.
plans = []
new_ids = {credit["id"] for credit, _ in prepared}
for directory in destinations:
    credits_path = directory / "credits.json"
    existing = json.loads(credits_path.read_text(encoding="utf-8"))
    existing = [row for row in existing if row["id"] not in new_ids and row["id"] != "byzantine_saints"]
    retained = {row["id"] for row in existing}
    if len(retained) != len(existing):
        raise SystemExit("Duplicate retained artwork IDs")
    actual = {path.stem for path in directory.glob("*.webp")}
    if not retained <= actual or actual - retained - new_ids - {"byzantine_saints"}:
        raise SystemExit("Missing or unregistered retained artwork in " + str(directory))
    catalog = existing + [credit for credit, _ in prepared]
    if len(catalog) != inventory["counts"]["allImages"]:
        raise SystemExit("Incomplete artwork catalogue in " + str(directory))
    encoded = (json.dumps(catalog, ensure_ascii=False, indent=2)+"\n").encode("utf-8")
    total = (len(encoded) + sum((directory / (id + ".webp")).stat().st_size for id in retained)
             + sum(len(data) for _, data in prepared))
    require_budget(len(catalog), total)
    print("Artwork budget:", directory, len(catalog), "images,", total, "bytes", flush=True)
    plans.append((directory, credits_path, encoded))
for directory, credits_path, encoded in plans:
    (directory / "byzantine_saints.webp").unlink(missing_ok=True)
    for credit, data in prepared:
        (directory / (credit["id"]+".webp")).write_bytes(data)
    credits_path.write_bytes(encoded)
sw = root / "docs/sw.js"
if not args.android_only and sw.exists() and root / "docs/data/art" in destinations:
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
