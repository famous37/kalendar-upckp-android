"""Create the two browser shelf files from the exact signed-release source."""
import json
from pathlib import Path
from runpy import run_path
from tempfile import TemporaryDirectory

ROOT = Path(__file__).resolve().parents[1]
data = ROOT / "docs/data"
unpack = run_path(str(ROOT / "tools/unpack-430.py"))["install"]
def write(name, entries):
    (data / name).write_text(json.dumps(entries, ensure_ascii=False, separators=(",", ":")), encoding="utf-8")

with TemporaryDirectory() as tmp:
    unpack(ROOT / "distribution/430/shelf.xz", Path(tmp))
    shelf = Path(tmp) / "lives-uk"
    index = json.loads((shelf / "index.json").read_bytes())
    codes = sorted(set(x[0] for x in index.values()))
    links = json.loads((data / "saint-links.json").read_bytes())
    ids = set()
    for day, entries in links.items():
        for target in entries.values():
            for name in ([k for _, k in target] if isinstance(target, list) else [target]):
                ids.add(index[name][0])
                assert day in index[name][2] or '*' in index[name][2], (day, name)
    assert len(codes) == len(ids) == 1675 and len(links) >= 367
    for language, prefix, title in (("uk", "", 1), ("en", "en-", 3)):
        books = {k: json.loads((shelf / (prefix + k + ".json")).read_bytes()) for k in codes}
        for entry in index.values():
            book = books[entry[0]]
            assert book[0] == entry[title] and any(x.strip() for x in book[1:])
        write(f"lives-{language}.json", books)
    write("lives-index.json", index)
    print(f"Browser shelf: {len(codes)} bilingual lives and {len(index)} keys. All reachable.")
