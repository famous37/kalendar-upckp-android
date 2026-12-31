#!/usr/bin/env python3
"""Validate the reading-only prayerbook overlay against exact, unchanged assets."""
from pathlib import Path
import argparse
import hashlib
import json

LANGUAGES = {"uk", "en", "cu", "cu-uk"}

def validate(source: Path, translit: Path, presentation: Path):
    raw, derived = source.read_bytes(), translit.read_bytes()
    base, letters, overlay = json.loads(raw), json.loads(derived), json.loads(presentation.read_bytes())
    assert overlay["version"] == 1
    assert overlay["sourceSha256"] == hashlib.sha256(raw).hexdigest(), "Prayer presentation source mismatch"
    assert overlay["translitSha256"] == hashlib.sha256(derived).hexdigest(), "Prayer presentation lettering mismatch"
    assert letters["sourceSha256"] == overlay["sourceSha256"], "Lettering source mismatch"
    entries = {p["id"]: dict(p["languages"]) for p in base["prayers"]}
    for p in letters["prayers"]:
        assert p["id"] in entries and "cu" in entries[p["id"]]
        entries[p["id"]]["cu-uk"] = p
    assert isinstance(overlay["prayers"], dict)
    title_count = block_count = 0
    for key, rows in overlay["prayers"].items():
        assert key in entries and isinstance(rows, dict) and rows, ("Invalid prayer presentation ID", key)
        for language, changes in rows.items():
            assert language in LANGUAGES and language in entries[key], ("Invalid prayer language", key, language)
            assert isinstance(changes, dict) and changes and set(changes) <= {"title", "blocks"}, (key, language)
            variant = entries[key][language]
            if "title" in changes:
                title = changes["title"]
                assert isinstance(title, dict) and set(title) == {"source", "text"}
                assert title["source"] == variant["title"] and isinstance(title["text"], str) and title["text"].strip()
                assert title["source"] != title["text"]
                title_count += 1
            blocks = changes.get("blocks", {})
            assert isinstance(blocks, dict)
            for index, item in blocks.items():
                assert index.isascii() and index.isdecimal() and index == str(int(index)), (key, language, index)
                assert 0 <= int(index) < len(variant["blocks"]), (key, language, index)
                block = variant["blocks"][int(index)]
                assert block["type"] in {"rubric", "heading"}, ("Immutable prayer block", key, language, index)
                assert isinstance(item, dict) and set(item) == {"source", "text"}
                assert item["source"] == block["text"] and isinstance(item["text"], str)
                assert item["source"] != item["text"]
                block_count += 1
    # Canonical body paragraphs remain outside the override surface.
    modes = sum(len(v) for v in entries.values())
    genuine = sum(b["type"] == "text" for v in entries.values() for e in v.values() for b in e["blocks"])
    print(f"Prayerbook presentation: {modes} modes, {title_count} title changes, {block_count} exact rubric/heading changes; {genuine} immutable prayer blocks")
    return {"modes": modes, "titles": title_count, "rubrics": block_count, "prayerBlocks": genuine}

if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("source", type=Path, nargs="?", default=Path("app/src/main/assets/prayerbook.json"))
    parser.add_argument("translit", type=Path, nargs="?", default=Path("app/src/main/assets/prayerbook-translit-uk.json"))
    parser.add_argument("presentation", type=Path, nargs="?", default=Path("app/src/main/assets/prayerbook-reading-overrides.json"))
    args = parser.parse_args()
    validate(args.source, args.translit, args.presentation)
