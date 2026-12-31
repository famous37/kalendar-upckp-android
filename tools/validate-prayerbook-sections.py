#!/usr/bin/env python3
"""Verify the shared liturgical subpage index against unchanged exact sources."""
from pathlib import Path
import argparse
import hashlib
import json
import re

LANGS = {"uk", "en", "cu", "cu-uk"}
def validate(source: Path, translit: Path, presentation: Path, sections: Path):
    raw = [Path(p).read_bytes() for p in (source, translit, presentation, sections)]
    base, letters, overlay, index = [json.loads(x) for x in raw]
    assert index["version"] == 1
    for n, field in enumerate(("sourceSha256", "translitSha256", "presentationSha256")):
        assert index[field] == hashlib.sha256(raw[n]).hexdigest(), ("Prayer section source mismatch", field)
    assert letters["sourceSha256"] == index["sourceSha256"]
    assert overlay["sourceSha256"] == index["sourceSha256"]
    assert overlay["translitSha256"] == index["translitSha256"]
    entries = {p["id"]: dict(p["languages"]) for p in base["prayers"]}
    for p in letters["prayers"]:
        assert p["id"] in entries and "cu" in entries[p["id"]]
        entries[p["id"]]["cu-uk"] = p
    assert set(entries) == set(index["prayers"]), "Section coverage differs from prayer corpus"
    all_modes = all_sections = raw_blocks = visible_blocks = 0
    for prayer, variants in entries.items():
        mapped = index["prayers"][prayer]
        assert set(mapped) == set(variants) and set(mapped) <= LANGS, prayer
        for language, v in variants.items():
            rows = mapped[language]
            assert isinstance(rows, list) and rows
            changes = overlay["prayers"].get(prayer, {}).get(language, {})
            title = changes.get("title", {}).get("text", v["title"])
            raw_list = v["blocks"]
            shown = {
                i: (b["type"], changes.get("blocks", {}).get(str(i), {}).get("text", b["text"]))
                for i, b in enumerate(raw_list)
            }
            expected_visible = [(i, t, x) for i, (t, x) in shown.items() if x]
            reconstructed = []
            ids, titles, expected_start = set(), set(), 0
            for row in rows:
                assert set(row) == {"id", "title", "titleBlock", "start", "end"}, (prayer, language, row)
                section, caption = row["id"], row["title"]
                start, end, title_block = row["start"], row["end"], row["titleBlock"]
                assert isinstance(section, str) and re.fullmatch(r"[a-z0-9][a-z0-9-]{0,63}", section)
                assert section not in ids and isinstance(caption, str) and caption.strip() and caption not in titles
                assert all(type(n) is int for n in (start, end, title_block))
                assert 0 <= start == expected_start < end <= len(raw_list), (prayer, language, section)
                assert title_block == -1 or start <= title_block < end
                witness = title if title_block == -1 else shown[title_block][1]
                assert caption in witness, ("Section title not found in exact source", prayer, language, section)
                if section == "whole":
                    assert len(rows) == 1 and title_block == -1 and caption == title
                part = [(i, *shown[i]) for i in range(start, end) if shown[i][1]]
                assert part, ("Empty displayed subpage", prayer, language, section)
                reconstructed.extend(part)
                expected_start = end
                ids.add(section); titles.add(caption)
            assert expected_start == len(raw_list) and reconstructed == expected_visible, ("Missing or reordered prayer body", prayer, language)
            if len(rows) == 1:
                assert ids == {"whole"}
            all_modes += 1; all_sections += len(rows); raw_blocks += len(raw_list); visible_blocks += len(reconstructed)
        if "cu-uk" in mapped:
            assert [(r["id"], r["start"], r["end"]) for r in mapped["cu"]] == [
                (r["id"], r["start"], r["end"]) for r in mapped["cu-uk"]
            ], ("CU original and Ukrainian lettering range mismatch", prayer)
    # Canonical liturgical hierarchy must not collapse into arbitrary
    # one-paragraph pages or merge numbered hymn units.
    for prayer in ("akathist-theotokos", "akathist-jesus"):
        expected = [f"{name}-{n}" for n in range(1,13) for name in ("kontakion","ikos")] + ["kontakion-13"]
        assert all([r["id"] for r in rows] == expected for rows in index["prayers"][prayer].values())
    for prayer in ("psalm-50","psalm-22","psalm-26","psalm-90","psalm-102","psalm-130","psalm-142","daily-ephrem","repentance-ephrem"):
        assert all(len(rows) == 1 and rows[0]["id"] == "whole" for rows in index["prayers"][prayer].values())
    print(f"Prayerbook subpages: {len(entries)} prayers, {all_modes} modes, {all_sections} source-derived sections; {raw_blocks} raw and {visible_blocks} displayed blocks exactly covered")
    return {"prayers":len(entries),"modes":all_modes,"sections":all_sections,"rawBlocks":raw_blocks,"visibleBlocks":visible_blocks}

if __name__ == "__main__":
    p = argparse.ArgumentParser()
    for name, filename in (("source","prayerbook.json"),("translit","prayerbook-translit-uk.json"),("presentation","prayerbook-reading-overrides.json"),("sections","prayerbook-sections.json")):
        p.add_argument(name, type=Path, nargs="?", default=Path("app/src/main/assets")/filename)
    a=p.parse_args()
    validate(a.source,a.translit,a.presentation,a.sections)
