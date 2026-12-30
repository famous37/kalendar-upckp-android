"""Build the Android reading shelf, or compare the *signed APK* to its input copy.

Only the application and tests go in version control. Keep the personal copy outside
the checkout. The CI sample uses the project's own stories, never invented lives.
"""
import argparse
from datetime import date, timedelta
from hashlib import sha256
import json
from pathlib import Path
import re
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parents[1] / 'app/src/main/assets'
SHARED = ['saint-links.json', 'saint-editions.json', 'saint-lives-uk.json', 'saints-starter.json']
SHELF = 'lives-uk/'
UNWANTED = re.compile(r'<[a-z!/]|https?://|www\.|\[/?su_|ще в розробці|javascript:|'
                      r'[\x00-\x1f\ufffd]|(?:показати|читати) далі\s*$', re.I)


def require(ok, reason):
    if not ok:
        raise ValueError(reason)


def unique(items):
    result = dict(items)
    require(len(result) == len(items), 'duplicate key in source')
    return result


def load(path):
    return json.loads(path.read_bytes(), object_pairs_hook=unique)


def encode(value):
    return json.dumps(value, ensure_ascii=False, separators=(',', ':')).encode('utf-8')


def validate(article, key):
    require(isinstance(article, list) and 2 <= len(article) <= 2500, key)
    for line in article:
        require(isinstance(line, str) and line and line.strip() == line and not UNWANTED.search(line), key)
    require(len(article[0]) <= 600 and re.search('[А-Яа-яІіЇїЄєҐґ]', article[0]), key)
    body = ' '.join(article[1:])
    require(45 <= len(body) <= 400000 and re.search('[А-Яа-яІіЇїЄєҐґ]', body), key)
    require(len(encode(article)) <= 2_000_000, key)
    require(all(a != b for a, b in zip(article, article[1:])), key)


def calendar():
    links, editions, original, _ = (load(ROOT / name) for name in SHARED)
    days = {(date(2024, 1, 1) + timedelta(days=i)).strftime('%m-%d') for i in range(366)}
    require(set(links) == days | {'*'}, 'missing calendar day')
    keys = {}
    for day, rows in links.items():
        require(rows, day)
        for label, value in rows.items():
            previous = -1
            for start, key in ([[0, value]] if isinstance(value, str) else value):
                require(previous < start < len(label.encode('utf-16le')) // 2, day)
                require(previous != -1 or start == 0, day)
                previous = start
                keys.setdefault(key, set()).add(day)
    require(set(editions) <= keys.keys() and original.keys() <= keys.keys(), 'unknown reading')
    for key in keys:
        if not editions.get(key, key):
            require(key in original, 'no local reading for ' + key)
    return keys, editions, original


def validate_pair(uk, en, key):
    require(isinstance(en, list) and len(en) == len(uk), 'paragraphs: ' + key)
    for line in en:
        require(isinstance(line, str) and line.strip() == line and line and not UNWANTED.search(line)
                and not re.search('[А-Яа-яІіЇїЄєҐґ]', line), 'English text: ' + key)
    require(len(en[0]) <= 600 and re.search('[A-Za-z]', en[0]), 'English title: ' + key)
    require(re.search('[a-zA-Z]', ' '.join(en[1:])) and len(encode(en)) <= 2_000_000, key)


def build(archive, english=None, *, baseline=None):
    keys, editions, original = calendar()
    if baseline is not None:
        require(archive is not None and english is not None and
                set(baseline) <= {k for k in original if editions.get(k) == ''},
                'invalid bundled baseline')
        original = {**original, **baseline}
    targets = {editions.get(key, key) for key in keys} - {''}
    if archive is not None:
        require(isinstance(archive, dict), 'personal reading copy must be an object')
        require(targets == archive.keys(),
                f'{len(targets - archive.keys())} missing, {len(archive.keys() - targets)} unknown')
    if archive is None:
        require(english is None, 'custom translations require the full source')
        sample = load(ROOT / 'saint-lives-en.json')
        require(sample.keys() == original.keys(), 'unpaired stories')
        english = {sha256(encode(v)).hexdigest(): sample[k] for k, v in original.items()}
    files, index, codes = {}, {}, {}
    for key in sorted(keys):
        slug = editions.get(key, key)
        if archive is None and key not in original:
            continue
        article = archive[slug] if archive is not None and slug else original[key]
        validate(article, key)
        content = encode(article)
        # Bind translations to the actual source, not to an ordinal that changes with sorting.
        digest = sha256(content).hexdigest()
        if english is not None:
            require(digest in english, 'missing or stale translation: ' + key)
            validate_pair(article, english[digest], key)
        if digest not in codes:
            code = f'{len(codes):04d}'
            codes[digest] = code
            files[SHELF + code + '.json'] = content
            if english is not None:
                files[SHELF + 'en-' + code + '.json'] = encode(english[digest])
        index[key] = [codes[digest], article[0], sorted(keys[key])]
        if english is not None:
            index[key].append(english[digest][0])
    require(english is None or codes.keys() == english.keys(), 'unexpected translations')
    require(archive is None or index.keys() == keys.keys(), 'incomplete reading shelf')
    files[SHELF + 'index.json'] = encode(index)
    full_dates = sum(all(k in index for k, days in keys.items() if d in days)
                     for d in set().union(*keys.values()) - {'*'})
    require(archive is None or full_dates == 366, 'incomplete calendar')
    return files, dict(entries=len(index), texts=len(codes), completeDates=full_dates,
                       sha256=sha256(b''.join(files.values())).hexdigest())


def verify(apk, files):
    with ZipFile(apk) as z:
        require(len(set(z.namelist())) == len(z.namelist()), 'duplicate APK member')
        for name in SHARED:
            require(z.read('assets/' + name) == (ROOT / name).read_bytes(), name)
        actual = {n[7:] for n in z.namelist() if n.startswith('assets/' + SHELF)}
        require(files.keys() == actual, 'missing or unexpected asset in APK')
        for name, expected in files.items():
            require(z.read('assets/' + name) == expected, name)
        require(z.testzip() is None, 'APK CRC failure')


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    source = parser.add_mutually_exclusive_group(required=True)
    source.add_argument('--archive', type=Path)
    parser.add_argument('--english', type=Path)
    source.add_argument('--ci-sample', action='store_true', help='exercise asset reading with local stories only')
    destination = parser.add_mutually_exclusive_group(required=True)
    destination.add_argument('--output', type=Path)
    destination.add_argument('--verify', type=Path)
    args = parser.parse_args()
    files, report = build(load(args.archive) if args.archive else None, load(args.english) if args.english else None)
    if args.verify:
        verify(args.verify, files)
    else:
        target = args.output / SHELF
        require(not target.exists() or not any(target.iterdir()), 'use an empty output directory')
        target.mkdir(parents=True, exist_ok=True)
        for name, content in files.items():
            (args.output / name).write_bytes(content)
    print(json.dumps(report))
