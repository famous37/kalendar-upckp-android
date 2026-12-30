"""Prepare or recover a private reading copy. Never needs a network connection.

The input directory contains one plain UTF-8 file per article, with the title
on line 1 and one paragraph per line. Nested names use "+" as path separator.
The alternative input is the owner's already installed complete APK.
"""
import argparse
from pathlib import Path
from zipfile import ZipFile
from hashlib import sha256
from calendar_lives import SHELF, build, calendar, encode, load, require, unique, verify
import json
import re


def polish(slug, entry):
    """Remove stray note numbers and break very long paragraphs on sentence boundaries."""
    titles = {'prorok-mykhey': 'Пророк Михей Мораститець',
              'prorok_mykhey': 'Пророк Михей, син Іємвлая'}
    fixes = {'Пысля': 'Після', 'Эфес': 'Ефес', 'чудотворыння': 'чудотворіння',
             'силомыць': 'силоміць', 'ымовірно': 'імовірно', 'свыт': 'світ'}
    result = [titles.get(slug, entry[0])]
    for line in entry[1:]:
        for old, new in fixes.items():
            line = line.replace(old, new)
        line = re.sub(r'\[(?:\d{1,3}|\*Вестник Белорусского экзархата[^\]]*)\]', '', line).strip()
        line = re.sub(r' +([.,!?])', r'\1', line)
        line = re.sub(' {2,}', ' ', line)
        while len(line) > 1250:
            cuts = list(re.finditer(r'(?<=[.!?]) (?=[А-ЯІЇЄҐ«])', line[:1150]))
            if not cuts or cuts[-1].start() < 280:
                break
            pos = cuts[-1].start()
            result.append(line[:pos])
            line = line[pos+1:]
        if line and line != result[-1]:
            result.append(line)
    return result


def collect(folder):
    keys, aliases, _ = calendar()
    revisions = load(Path(__file__).with_name('reading-revisions-uk.json'))
    entries = {}
    targets = {aliases.get(k, k) for k in keys} - {''}
    require(revisions.keys() <= targets, 'unknown editorial revision')
    for slug in sorted(targets):
        file = folder / slug.replace('/', '+')
        entry = file.read_text(encoding='utf-8').splitlines() if file.is_file() else []
        if slug in revisions and (slug == 'muchenyk-vlasiy-kesariyskyy' or
                                  len(''.join(entry[1:])) < len(''.join(revisions[slug][1:]))):
            entry = revisions[slug]
        require(entry, 'missing ' + slug)
        entries[slug] = polish(slug, entry)
    # These particular duplicate titles were checked as two commemorations of one life.
    # Different prophets named Micah, or other namesakes, must never be merged by name.
    for prefix in ('Мучениця Агнія (Анна) Римська', 'Преподобні Іоанн і Лонгин Ярензькі', 'Преподобний Анін Халкідонський',
                   'Священномученик Фока, єпископ Синопійський',
                   'Священномученик Олександр, єпископ Єрусалимський'):
        same = [key for key, rows in entries.items() if rows[0].startswith(prefix)]
        if len(same) == 2 and entries[same[0]][0] == entries[same[1]][0]:
            longer = max((entries[key] for key in same), key=lambda rows: (len(''.join(rows)), tuple(rows)))
            for key in same:
                entries[key] = longer
    originals = load(Path(__file__).resolve().parents[1] / 'app/src/main/assets/saint-lives-uk.json')
    for key, source in originals.items():
        slug = aliases.get(key, key)
        if slug and len(''.join(entries[slug][1:])) < 250 and len(''.join(source[1:])) > len(''.join(entries[slug][1:])):
            entries[slug] = source
    return entries


def recover(apk, translations=None):
    keys, aliases, _ = calendar()
    entries = {}
    with ZipFile(apk) as z:
        directory = 'assets/' + SHELF
        index = json.loads(z.read(directory + 'index.json'), object_pairs_hook=unique)
        require(keys.keys() == index.keys(), 'different or incomplete calendar')
        bilingual = any(len(row) == 4 for row in index.values())
        english = {} if bilingual else None
        require(bilingual or translations is None, 'no English copy in this APK')
        for key, row in index.items():
            code, title, _ = row[:3]
            require(len(row) == (4 if bilingual else 3), key)
            article = json.loads(z.read(directory + code + '.json'))
            if bilingual:
                en = json.loads(z.read(directory + 'en-' + code + '.json'))
                english[sha256(encode(article)).hexdigest()] = en
            slug = aliases.get(key, key)
            if slug:
                require(article[0] == title and entries.setdefault(slug, article) == article, key)
    files, _ = build(entries, english)
    verify(apk, files)
    if translations is not None:
        translations.update(english)
    return entries


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    source = parser.add_mutually_exclusive_group(required=True)
    source.add_argument('--folder', type=Path)
    source.add_argument('--apk', type=Path)
    parser.add_argument('--output', type=Path, required=True)
    parser.add_argument('--english-output', type=Path)
    args = parser.parse_args()
    require(not args.english_output or args.apk, 'English recovery needs an APK')
    translations = {} if args.english_output else None
    data = collect(args.folder) if args.folder else recover(args.apk, translations)
    if translations is not None:
        with args.english_output.open('xb') as out:
            out.write(encode(translations))
    _, report = build(data, translations)
    with args.output.open('xb') as out:
        out.write(encode(data))
    print(json.dumps(report))
