"""Prepare or recover a private reading copy. Never needs a network connection.

The input directory contains one plain UTF-8 file per article, with the title
on line 1 and one paragraph per line. Nested names use "+" as path separator.
The alternative input is the owner's already installed complete APK.
"""
import argparse
from pathlib import Path
from zipfile import ZipFile
from calendar_lives import SHELF, build, calendar, encode, load, require, unique, verify
import json


def collect(folder):
    keys, aliases, _ = calendar()
    revisions = load(Path(__file__).with_name('reading-revisions-uk.json'))
    entries = {}
    targets = {aliases.get(k, k) for k in keys} - {''}
    require(revisions.keys() <= targets, 'unknown editorial revision')
    for slug in sorted(targets):
        file = folder / slug.replace('/', '+')
        entry = file.read_text(encoding='utf-8').splitlines() if file.is_file() else []
        if slug in revisions and len(''.join(entry[1:])) < len(''.join(revisions[slug][1:])):
            entry = revisions[slug]
        require(entry, 'missing ' + slug)
        entries[slug] = entry
    return entries


def recover(apk):
    keys, aliases, _ = calendar()
    entries = {}
    with ZipFile(apk) as z:
        directory = 'assets/' + SHELF
        index = json.loads(z.read(directory + 'index.json'), object_pairs_hook=unique)
        require(keys.keys() == index.keys(), 'different or incomplete calendar')
        for key, (code, title, _) in index.items():
            slug = aliases.get(key, key)
            if slug:
                article = json.loads(z.read(directory + code + '.json'))
                require(article[0] == title and entries.setdefault(slug, article) == article, key)
    files, _ = build(entries)
    verify(apk, files)
    return entries


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    source = parser.add_mutually_exclusive_group(required=True)
    source.add_argument('--folder', type=Path)
    source.add_argument('--apk', type=Path)
    parser.add_argument('--output', type=Path, required=True)
    args = parser.parse_args()
    data = collect(args.folder) if args.folder else recover(args.apk)
    _, report = build(data)
    with args.output.open('xb') as out:
        out.write(encode(data))
    print(json.dumps(report))
