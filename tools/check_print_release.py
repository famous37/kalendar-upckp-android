#!/usr/bin/env python3
"""Single offline preflight for the five annual Ukrainian Julian 2027 exports.
Requires Pillow/PyMuPDF. A passing report never establishes Android provenance
or visual approval. Run on actual exports, not generated fixtures.
"""
import argparse
import hashlib
import json
import re
import unicodedata
from pathlib import Path
from urllib.parse import unquote

import fitz
from check_print_art_identity import assets, EXPECTED, inspect_pdf

ROOT = Path(__file__).resolve().parents[1]
FORMATS = {'liturgical-A5.pdf': ('full', 'A5'), 'flip-A5.pdf': ('flip', 'A5'),
           'wall-A3.pdf': ('wall', 'A3'), 'menologion-A2.pdf': ('classic', 'A2'),
           'menologion-A1.pdf': ('classic', 'A1')}
MONTHS = ('січень', 'лютий', 'березень', 'квітень', 'травень', 'червень',
          'липень', 'серпень', 'вересень', 'жовтень', 'листопад', 'грудень')
SOURCE = re.compile(r'^- Джерело: (.+)\n  Автор / фотограф: (.+)\n  Ліцензія: (.+)\n  URL ліцензії: (.+)\n  Зміни: (.+)$', re.M)


def norm(text):
    return re.sub(r'\s+', '', unicodedata.normalize('NFKC', text)).casefold()


def credit_catalog(text, subject_ids):
    result = {}
    for block in re.split(r'^## ', text, flags=re.M)[1:]:
        subject, _, body = block.partition('\n')
        if subject not in subject_ids:
            continue
        if subject in result:
            raise ValueError('Duplicate credit section: '+subject)
        sources = SOURCE.findall(body)
        if not sources or len(sources) != body.count('- Джерело: '):
            raise ValueError('Incomplete credit section: '+subject)
        result[subject] = [(unquote(url), author, license, license_url) for url, author, license, license_url, _ in sources]
    if set(result) != set(subject_ids):
        raise ValueError('Attribution subjects do not match approved assets')
    return result


def check_credits(text, subjects, entries):
    content = norm(text)
    required = set()
    for subject in subjects:
        for url, author, license, license_url in entries[subject]:
            if not license.startswith('CC BY'):
                continue
            required.update((url.split('/wiki/', 1)[1], author, license, license_url,
                             'https://commons.wikimedia.org/wiki/'))
    errors = ['Missing attribution text: '+x for x in sorted(required) if norm(x) not in content]
    if not required and ('file:' in content or 'commons.wikimedia.org/wiki/' in content):
        errors.append('Unnecessary source paths in public-domain/no-art edition')
    return errors


def check_text(pages, name, entries):
    all_text = '\n'.join(pages)
    content = norm(all_text)
    errors = []
    if '2027' not in content:
        errors.append('Missing year 2027')
    for month in MONTHS:
        if norm(month) not in content:
            errors.append('Missing month: '+month)
    if '\ufffd' in all_text:
        errors.append('Unicode replacement character in extracted text')
    if 'fixture' in content:
        errors.append('Synthetic fixture marker detected')
    if name == 'flip-A5.pdf' and len(pages) == 14:
        for i, month in enumerate(MONTHS, 1):
            if norm(month) not in norm(pages[i]) or '2027' not in norm(pages[i]):
                errors.append(f'Wrong month or year on flip page {i+1}: {month}')
    expected = EXPECTED[name]
    subjects = set(x for page in expected for x in page) if expected is not None else set()
    errors += check_credits(pages[-1] if name == 'flip-A5.pdf' and pages else all_text, subjects, entries)
    return errors


def check_poster_hierarchy(page):
    """Check geometry of the actual title, year and Pascha label on annual posters."""
    errors = []
    title = page.search_for('ПРАВОСЛАВНИЙ КАЛЕНДАР')
    if len(title) != 1 or title[0].y1 > page.rect.height * .12:
        errors.append('Expected one Orthodox Calendar title in the top header')
    elif '2027' not in page.get_text(clip=fitz.Rect(0, 0, page.rect.width, page.rect.height*.12)):
        errors.append('Expected year 2027 in the top header')
    pascha = page.search_for('Пасха Христова')
    images = page.get_image_info()
    if len(pascha) != 1:
        errors.append('Expected exactly one Pascha label on annual poster')
    elif len(images) == 1:
        icon = fitz.Rect(images[0]['bbox'])
        label = pascha[0]
        if label.y0 < icon.y1 or label.y0 - icon.y1 > page.rect.height*.12:
            errors.append('Pascha label must be directly below the central icon')
        if abs((label.x0+label.x1-icon.x0-icon.x1)/2) > icon.width*.55:
            errors.append('Pascha label is outside the icon column')
    return errors


# Measured directly from the user-approved Refined ZIP (annual 2027 Julian).
# Absolute PDF points; tolerance allows Android font metrics and sub-point rounding,
# not a different composition. This is a geometry check, not pixel identity.
REFINED_POSTER = {
    'menologion-A2.pdf': ((717.0,216.1,967.0,552.9),68.0,596.9),
    'menologion-A1.pdf': ((1015.9,314.2,1368.1,789.1),96.3,851.4),
    'wall-A3.pdf': ((485.7,168.0,705.3,464.0),68.0,503.0),
}

def check_refined_coordinates(page, name):
    expected, title_y, pascha_y = REFINED_POSTER[name]
    errors = []
    images = page.get_image_info()
    if len(images) == 1:
        actual = images[0]['bbox']
        tolerance = page.rect.height * .018
        if any(abs(a-b) > tolerance for a,b in zip(actual, expected)):
            errors.append(f'Refined icon geometry drift: {actual} vs {expected}')
    # Baselines are less renderer-dependent than the full typographic bounds.
    lines = []
    for block in page.get_text('dict', flags=fitz.TEXTFLAGS_DICT & ~fitz.TEXT_PRESERVE_IMAGES)['blocks']:
        for line in block.get('lines', []):
            spans = line['spans']
            if spans:
                lines.append((''.join(s['text'] for s in spans), spans[0]['origin'][1]))
    for phrase, wanted in [('ПРАВОСЛАВНИЙ КАЛЕНДАР', title_y), ('Пасха Христова', pascha_y)]:
        hits = [y for text,y in lines if norm(phrase) in norm(text)]
        if len(hits) != 1 or abs(hits[0]-wanted)>page.rect.height*.025:
            errors.append(f'Refined baseline drift: {phrase}: {hits} vs {wanted}')
    return errors


def inspect_suite(folder, root, render_dir=None, geometry_inspector=None):
    if geometry_inspector is None:
        from check_print_pdf import inspect as geometry_inspector
    catalog, details = assets(root)
    entries = credit_catalog((root/'app/src/main/assets/print-art-attribution.md').read_text(encoding='utf-8'), details)
    files = {}
    for name, (mode, paper) in FORMATS.items():
        path = folder/name
        if not path.is_file():
            files[name] = {'status': 'MISSING', 'passed': False}
            continue
        try:
            geometry = geometry_inspector(path, mode, paper, 0)
            identity = inspect_pdf(path, EXPECTED[name], catalog)
            with fitz.open(path) as doc:
                pages = [p.get_text() for p in doc]
                errors = check_text(pages, name, entries)
                if mode in ('wall', 'classic') and len(doc) == 1:
                    errors += check_poster_hierarchy(doc[0])
                    errors += check_refined_coordinates(doc[0], name)
                content = norm('\n'.join(pages))
                for required in ('Уклав і розробив Василь Шлемко',
                                 'drvasylshlemko@gmail.com',
                                 'drshlemko.com'):
                    if norm(required) not in content:
                        errors.append('Missing publication detail: '+required)
                for unwanted in ('Джерела іконографії', 'commons.wikimedia.org',
                                 'creativecommons.org', 'File:', 'WebP', 'sRGB',
                                 'Репродукції адаптовано'):
                    if norm(unwanted) in content:
                        errors.append('Unwanted technical text: '+unwanted)
                if mode == 'classic':
                    for required in ('ПРАВОСЛАВНИЙ', 'КАЛЕНДАР', 'ПОСТИ',
                                     'Великий піст', 'Петрів піст',
                                     'Успенський піст', 'Різдвяний піст'):
                        if norm(required) not in content:
                            errors.append('Missing traditional poster section: '+required)
                if render_dir:
                    out = render_dir/path.stem
                    out.mkdir(parents=True, exist_ok=True)
                    for i, page in enumerate(doc):
                        scale = min(2, 2400/max(page.rect.width, page.rect.height))
                        page.get_pixmap(matrix=fitz.Matrix(scale, scale), alpha=False).save(out/f'page-{i+1:04d}.png')
            limit = {'full': 3, 'flip': 15, 'wall': 8, 'classic': 8}[mode] * 1024**2
            if path.stat().st_size > limit:
                errors.append(f'PDF size exceeds portable budget: {path.stat().st_size} > {limit} bytes')
            passed = geometry['passed'] and identity['passed'] and not errors
            files[name] = {'status': 'PASS' if passed else 'FAIL', 'passed': passed,
                           'sha256': hashlib.sha256(path.read_bytes()).hexdigest(), 'bytes': path.stat().st_size,
                           'geometry': geometry, 'identity': identity, 'text_errors': errors}
        except Exception as exc:
            files[name] = {'status': 'ERROR', 'passed': False, 'error': str(exc)}
    count = sum(x['passed'] for x in files.values())
    return {'scope': 'Annual 2027 Ukrainian Julian exports only', 'assets_verified': len(details),
            'status': 'PASS' if count == 5 else 'INCOMPLETE_OR_FAILED', 'passed_count': count,
            'required': 5, 'origin': 'NOT_VERIFIED_BY_THIS_TOOL', 'visual_approval': 'REQUIRED', 'files': files}


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument('pdf_dir', type=Path)
    p.add_argument('--repo', type=Path, default=ROOT)
    p.add_argument('--output', type=Path, required=True)
    p.add_argument('--render-dir', type=Path)
    a = p.parse_args()
    if not a.pdf_dir.is_dir():
        p.error('PDF directory does not exist')
    result = inspect_suite(a.pdf_dir, a.repo, a.render_dir)
    a.output.write_text(json.dumps(result, ensure_ascii=False, indent=2)+'\n', encoding='utf-8')
    print(f"{result['status']}: {result['passed_count']}/5; assets {result['assets_verified']}/35; visual review required")
    return 0 if result['status'] == 'PASS' else 1


if __name__ == '__main__':
    raise SystemExit(main())
