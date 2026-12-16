#!/usr/bin/env python3
"""List distinct editorial sources and optionally seed verified local originals."""
import argparse
import hashlib
import json
from pathlib import Path
from PIL import Image

MAX_BYTES = 20_000_000
ROOT = Path(__file__).resolve().parents[1]


def load_sources(root):
    records = json.loads((root / 'tools/historical-art.json').read_text(encoding='utf-8'))
    queue = json.loads((root / 'tools/iconography-review-queue.json').read_text(encoding='utf-8'))['entries']
    groups = {}
    for item in records:
        key = item['file'].replace('_', ' ')
        row = groups.setdefault(key, {'file': item['file'], 'source': item['source'], 'ids': [], 'candidate': False})
        row['ids'].append(item['id'])
        for field in ('sha1', 'url', 'revision_minute', 'original_width', 'original_height'):
            value = item.get(field)
            if value is not None:
                if field in row and row[field] != value:
                    raise ValueError(f'Conflicting {field}: {key}')
                row[field] = value
    candidates = [row for row in queue if len(row.get('affected_ids', [])) == 32]
    if len(candidates) != 1:
        raise ValueError('Expected one replacement candidate for 32 July fragments')
    july = candidates[0]
    if not set(july['affected_ids']) <= {item['id'] for item in records}:
        raise ValueError('Unknown July replacement ID')
    groups['__july_replacement__'] = {'file': july['original_url'].rsplit('/', 1)[-1],
        'source': july['source'], 'url': july['original_url'], 'sha1': july['sha1'],
        'original_width': july['original_width'], 'original_height': july['original_height'],
        'original_bytes': july['original_bytes'], 'ids': july['affected_ids'], 'candidate': True}
    return list(groups.values())


def verified(data, row):
    if not row.get('sha1') or len(data) > MAX_BYTES or hashlib.sha1(data).hexdigest() != row['sha1']:
        return False
    if 'original_bytes' in row and len(data) != row['original_bytes']:
        return False
    import io
    try:
        with Image.open(io.BytesIO(data)) as im:
            if 'original_width' in row and im.size != (row['original_width'], row['original_height']):
                return False
            im.verify()
    except (OSError, ValueError, Image.DecompressionBombError):
        return False
    return True


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--seed', type=Path, help='Directory containing original files; only pinned, verified bytes enter cache')
    args = parser.parse_args()
    rows = load_sources(ROOT)
    cache = ROOT / '.cache/historical-art'
    known = {}
    for row in rows:
        if row.get('sha1'):
            known.setdefault(row['sha1'], []).append(row)
    seeded = 0
    if args.seed:
        if not args.seed.is_dir():
            parser.error('--seed must be an existing directory')
        cache.mkdir(parents=True, exist_ok=True)
        for path in sorted(args.seed.iterdir()):
            if not path.is_file() or path.is_symlink() or path.stat().st_size > MAX_BYTES:
                continue
            data = path.read_bytes()
            digest = hashlib.sha1(data).hexdigest()
            if digest in known and all(verified(data, row) for row in known[digest]):
                (cache / digest).write_bytes(data)
                seeded += 1
    for row in rows:
        digest = row.get('sha1')
        path = cache / digest if digest else None
        row['state'] = ('missing_checksum' if not digest else 'verified_cache'
            if path.is_file() and path.stat().st_size <= MAX_BYTES and verified(path.read_bytes(), row)
            else 'missing_or_invalid_cache')
    active = [row for row in rows if not row['candidate']]
    print(json.dumps({'active_sources': len(active), 'active_records': sum(len(row['ids']) for row in active),
        'sources_without_sha1': sum(not row.get('sha1') for row in active),
        'verified_cached_sources': sum(row['state'] == 'verified_cache' for row in active),
        'seeded_files': seeded, 'sources': rows}, ensure_ascii=False, indent=2))


if __name__ == '__main__':
    main()
