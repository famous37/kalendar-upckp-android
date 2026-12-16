#!/usr/bin/env python3
"""Read-only audit of existing Android base artwork against Commons originals.

Outputs metadata, verified hashes and in-memory compression trial results.
Never changes application assets, uploads images, or approves a license.
"""
import io
import json
import re
import time
from hashlib import sha1, sha256
from pathlib import Path
from urllib.parse import urlencode, urlparse, unquote
from urllib.request import Request, urlopen
from PIL import Image, ImageOps, ImageChops, ImageStat
from art_budget import encode_webp, profile, require_quality_dimensions

ROOT = Path(__file__).resolve().parents[1]
ART = ROOT / "app/src/main/assets/art"
MAX_BYTES = 20_000_000
UA = "UOC-KP-Calendar-base-art-audit/1.0 (https://github.com/famous37/kalendar-upckp-android)"
MOVABLE = {"palm", "pascha", "ascension", "pentecost", "all_saints"}


def normalized(name):
    return unquote(name).replace("_", " ").strip()


def read_https(url, host, limit):
    parsed = urlparse(url)
    if parsed.scheme != "https" or parsed.hostname != host:
        raise ValueError("Unexpected URL: " + url)
    with urlopen(Request(url, headers={"User-Agent": UA}), timeout=60) as response:
        final = urlparse(response.geturl())
        if final.scheme != "https" or final.hostname != host:
            raise ValueError("Unexpected redirect host")
        data = response.read(limit + 1)
    if len(data) > limit:
        raise ValueError("Response exceeds byte limit")
    return data


def commons_info(filename):
    query = urlencode({"action": "query", "titles": "File:" + filename,
                       "prop": "imageinfo", "iiprop": "url|sha1|size|timestamp|extmetadata",
                       "iilimit": 1, "format": "json", "formatversion": 2})
    reply = json.loads(read_https("https://commons.wikimedia.org/w/api.php?" + query,
                                  "commons.wikimedia.org", 2_000_000))
    page, = reply["query"]["pages"]
    if page.get("missing") or normalized(page["title"]) != "File:" + normalized(filename):
        raise ValueError("Source title missing or differs from registered file")
    info, = page["imageinfo"]
    if not re.fullmatch("[0-9a-f]{40}", info["sha1"]):
        raise ValueError("Invalid published SHA-1")
    if normalized(urlparse(info["url"]).path.rsplit("/", 1)[-1]) != normalized(filename):
        raise ValueError("Source filename mismatch")
    return info


def comparison(original, bundled):
    # Diagnostic only: geometric mismatch or large RGB error can indicate a crop,
    # changed revision or different artwork. Never auto-approve visual identity.
    ratio_error = abs((original.width / original.height) /
                      (bundled.width / bundled.height) - 1)
    a = original.resize((96, 96), Image.Resampling.LANCZOS)
    b = bundled.resize((96, 96), Image.Resampling.LANCZOS)
    mae = sum(ImageStat.Stat(ImageChops.difference(a, b)).mean) / 3
    return {"aspectRatioRelativeError": round(ratio_error, 5),
            "thumbnailMeanAbsoluteError": round(mae, 3),
            "visualReviewRequired": True}


def audit_one(row, previous):
    artwork_id = row["id"]
    if not re.fullmatch("[a-z0-9_]+", artwork_id):
        raise ValueError("Invalid artwork ID")
    base = (ART / (artwork_id + ".webp")).read_bytes()
    with Image.open(io.BytesIO(base)) as im:
        if im.format != "WEBP" or im.size != (row["width"], row["height"]):
            raise ValueError("Bundled WebP format or dimension mismatch")
        bundled = im.convert("RGB")
    require_quality_dimensions(bundled.size, artwork_id)
    info = commons_info(row["file"])
    ext = info.get("extmetadata", {})
    metadata = {k: ext[k].get("value") for k in
                ("LicenseShortName", "LicenseUrl", "Artist", "Credit", "AttributionRequired",
                 "Copyrighted", "UsageTerms", "Restrictions") if k in ext}
    result = {"id": artwork_id, "source": row["source"], "registeredLicense": row["license"],
              "reviewStatus": previous.get("status", "unreviewed"),
              "commonsMetadata": metadata, "sourceRevision": info["timestamp"],
              "publishedSha1": info["sha1"], "sourceSize": [info["width"], info["height"]],
              "sourceBytes": info["size"], "bundledBytes": len(base),
              "bundledSha256": sha256(base).hexdigest()}
    pinned = previous.get("publishedSha1")
    if pinned and pinned != info["sha1"]:
        result["status"] = "recorded_revision_mismatch"
        return result
    if info["size"] > MAX_BYTES:
        result["status"] = "source_exceeds_download_limit"
        return result
    raw = read_https(info["url"], "upload.wikimedia.org", MAX_BYTES)
    if len(raw) != info["size"] or sha1(raw).hexdigest() != info["sha1"]:
        raise ValueError("Original byte count or checksum mismatch")
    with Image.open(io.BytesIO(raw)) as im:
        if im.size != (info["width"], info["height"]):
            raise ValueError("Original dimensions mismatch")
        original = ImageOps.exif_transpose(im).convert("RGB")
    require_quality_dimensions(original.size, artwork_id)
    result.update(sourceSha1=sha1(raw).hexdigest(), comparison=comparison(original, bundled))
    item = {"id": artwork_id, "paschaOffsets": [0] if artwork_id in MOVABLE else []}
    result["byteCap"] = profile(item)[2]
    try:
        image, data, quality = encode_webp(original, item)
        require_quality_dimensions(image.size, artwork_id)
        with Image.open(io.BytesIO(data)) as im:
            if im.format != "WEBP" or im.size != image.size:
                raise ValueError("Candidate WebP format/dimension mismatch")
            im.verify()
        result.update(candidateSize=list(image.size), candidateBytes=len(data),
                      candidateSha256=sha256(data).hexdigest(), candidateQuality=quality,
                      status="candidate_pending_visual_and_license_review")
    except ValueError as exc:
        result.update(status="compression_rejected", error=str(exc))
    return result


def main():
    imported = {x["id"] for x in json.loads((ROOT / "tools/historical-art.json").read_text())}
    credits = json.loads((ART / "credits.json").read_text())
    rows = [x for x in credits if x["id"] not in imported]
    previous = {x["id"]: x for x in json.loads(
        (ROOT / "tools/base-art-license-review.json").read_text())["records"]}
    if len(rows) != 20 or len({x["id"] for x in rows}) != 20 or set(previous) != {x["id"] for x in rows}:
        raise SystemExit("Unexpected base inventory")
    reports = []
    for row in rows:
        try:
            result = audit_one(row, previous[row["id"]])
        except (OSError, ValueError, KeyError, TypeError) as exc:
            result = {"id": row["id"], "status": "audit_failed", "error": str(exc)}
        reports.append(result)
        print(json.dumps(result, ensure_ascii=False), flush=True)
        time.sleep(2)
    complete = sum(x["status"] == "candidate_pending_visual_and_license_review" for x in reports)
    print(json.dumps({"baseRecords": len(rows), "candidateCount": complete,
                      "visualAndLicenseApproval": False, "assetsWritten": 0,
                      "candidateBytes": sum(x.get("candidateBytes", 0) for x in reports)},
                     ensure_ascii=False), flush=True)
    return 0 if complete == len(rows) else 1


if __name__ == "__main__":
    raise SystemExit(main())
