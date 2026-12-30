"""Check a private bilingual edition in Chromium. No network, APK or upload.

Run with Python Playwright and a Chromium installation. Set CHROMIUM_PATH
to select an existing executable. The sole argument is the directory
containing UA.json and EN.json produced by editorial.py.
"""
import json
import os
import subprocess
import sys
import tempfile
from pathlib import Path
from urllib.parse import urlsplit

from playwright.sync_api import sync_playwright

from calendar_lives import ROOT, SHELF, build, encode, load, sha256

PROJECT = Path(__file__).resolve().parents[1]
ORIGIN = "http://localhost:8099"


def expected(edition, order):
    files, stats = build(*(load(edition / name) for name in ("UA.json", "EN.json")))
    index = {key: row[0] for key, row in json.loads(files[SHELF + "index.json"]).items()}
    order.write_bytes(encode(list(index)))
    hashes = {}
    for language, prefix in (("uk", ""), ("en", "en-")):
        rows = [files[SHELF + prefix + code + ".json"] for code in index.values()]
        hashes[language] = sha256(b"[" + b",".join(rows) + b"]").hexdigest()
    return hashes, stats


async_setup = """async () => {
    const [mod, links, editions, uk, en, ids] = await Promise.all([
        import('/life-copy.mjs'),
        ...['links','editions','uk','en','ids'].map(k => fetch('/'+k).then(r => r.json()))
    ]);
    Object.assign(window, {mod, ids, editions, builtin:{uk,en}, aliases:mod.targets(links,editions)});
}"""

exercise_import = """async () => {
    const pair = await fetch('/pair').then(r => r.json());
    await mod.pairedCopy(aliases, pair);
    const [first, second] = aliases.keys();
    for (const cause of ['coverage', 'pair', 'entry']) {
        const bad = {uk:{...pair.uk}, en:{...pair.en}};
        bad.uk[first] = [...bad.uk[first]];
        bad.uk[first][1] += ' Заміна.';
        if (cause === 'coverage') delete bad.en[second];
        if (cause === 'pair') bad.en[second] = pair.uk[second];
        if (cause === 'entry') bad.en[second] = ['<p>', 'Text.'];
        try {
            await mod.pairedCopy(aliases, bad);
            throw Error('Invalid import accepted: ' + cause);
        } catch (err) {
            if (err.message !== cause) throw err;
        }
    }
}"""

read_offline = """async () => {
    if (navigator.onLine) throw Error('Browser is online');
    const result = {};
    for (const language of ['uk','en']) {
        const copy = await mod.localCopy(aliases, null, language);
        if (Object.keys(copy).length !== aliases.size) throw Error('Incomplete copy');
        const shelf = Object.assign(Object.create(null), builtin[language]);
        mod.combine(shelf, copy, aliases);
        if (Object.keys(shelf).length !== ids.length || ids.some(k => !shelf[k]))
            throw Error('Key mismatch');
        const contents = JSON.stringify(ids.map(k => shelf[k]));
        const bytes = await crypto.subtle.digest('SHA-256', new TextEncoder().encode(contents));
        result[language] = {
            sha256: Array.from(new Uint8Array(bytes), b => b.toString(16).padStart(2,'0')).join(''),
            imported: aliases.size,
            distinctImported: new Set(Object.values(copy).map(x => JSON.stringify(x))).size,
            builtIn: ids.filter(k => editions[k] === '').length,
            keys: ids.length
        };
    }
    return result;
}"""


def run(edition, temp, playwright):
    pair, ids = temp / "pair.json", temp / "ids.json"
    hashes, stats = expected(edition, ids)
    subprocess.run([sys.executable, str(PROJECT / "tools/export-paired-lives.py"),
                    str(edition), str(pair)], check=True)
    paths = {
        "/life-copy.mjs": PROJECT / "docs/life-copy.mjs",
        "/uk": ROOT / "saint-lives-uk.json",
        "/en": ROOT / "saint-lives-en.json",
        "/links": ROOT / "saint-links.json",
        "/editions": ROOT / "saint-editions.json",
        "/pair": pair,
        "/ids": ids,
    }

    def serve(route):
        url = route.request.url
        path = urlsplit(url).path
        if url == ORIGIN + "/":
            route.fulfill(body="<!doctype html><title>Offline shelf</title>", content_type="text/html")
        elif url.startswith(ORIGIN + "/") and path in paths:
            mime = "text/javascript" if path.endswith(".mjs") else "application/json"
            route.fulfill(path=str(paths[path]), content_type=mime)
        else:
            route.abort()

    browser = playwright.chromium.launch(executable_path=os.getenv("CHROMIUM_PATH") or None)
    try:
        context = browser.new_context(service_workers="block")
        context.route("**/*", serve)
        page = context.new_page()
        page.goto(ORIGIN + "/")
        page.evaluate(async_setup)
        page.evaluate(exercise_import)
        page.close()
        del paths["/pair"]
        page = context.new_page()
        page.goto(ORIGIN + "/")
        page.evaluate(async_setup)
        context.set_offline(True)
        result = page.evaluate(read_offline)
        for language, digest in hashes.items():
            if result[language]["sha256"] != digest:
                raise ValueError("Offline shelf differs from Android data: " + language)
        print(browser.version, stats, result)
    finally:
        browser.close()


if __name__ == "__main__":
    if len(sys.argv) != 2:
        raise SystemExit("Usage: python3 tools/test-paired-offline.py EDITION")
    with tempfile.TemporaryDirectory() as directory, sync_playwright() as pw:
        run(Path(sys.argv[1]).resolve(), Path(directory), pw)
