#!/usr/bin/env python3
"""Verify approved print assets and identify artwork in actual annual 2027 Julian PDF exports.

Requires Pillow and PyMuPDF for PDF checks. Does not build Android, generate PDFs,
verify Android origin, or replace visual review. Fingerprints are approximate, not
cryptographic proofs of PDF image identity. The asset checks use exact SHA-256.
"""
import argparse
import hashlib
import io
import json
import math
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
CREDIT_SHA = '73cf5f8b076553f46d87007924a10e582294e48b47c382b59da3da458c6a0be4'
MONTH_ART = ('nativity', 'meeting', 'triumph_orthodoxy', 'annunciation', 'pascha',
             'ascension', 'nativity_john_baptist', 'transfiguration', 'nativity_mary',
             'pokrov', 'demetrius', 'presentation')
EXPECTED = {
    'liturgical-A5.pdf': None,  # every page must have no artwork
    'flip-A5.pdf': [('pascha',)] + [(x,) for x in MONTH_ART] + [()],
    'wall-A3.pdf': [('pascha',)],
    'menologion-A2.pdf': [('pascha',)],
    'menologion-A1.pdf': [('pascha',)],
}
MAX_DISTANCE = 0.085
MIN_MARGIN = 0.015


def sha(raw):
    return hashlib.sha256(raw).hexdigest()


def fingerprint(image):
    # White-composite alpha, then grayscale; robust to moderate JPEG compression.
    rgba = image.convert('RGBA')
    white = Image.new('RGBA', rgba.size, 'white')
    white.alpha_composite(rgba)
    reduced = white.convert('L').resize((32, 32), Image.Resampling.LANCZOS)
    return tuple(reduced.tobytes()), image.width / image.height


def distance(a, b):
    return math.sqrt(sum((x-y)**2 for x, y in zip(a[0], b[0])) / len(a[0])) / 255


def classify(probe, catalog):
    scores = sorted((distance(probe, ref), name) for name, ref in catalog.items()
                    if abs(math.log(probe[1] / ref[1])) <= 0.025)
    if not scores:
        return None, None, None
    best, name = scores[0]
    margin = scores[1][0]-best if len(scores) > 1 else 1.0
    accepted = best <= MAX_DISTANCE and margin >= MIN_MARGIN
    return name if accepted else None, round(best, 5), round(margin, 5)


def assets(root):
    approval = json.loads((root/'tools/print_art_approved_35.json').read_text(encoding='utf-8'))
    base = root/'app/src/main/assets'
    folder = base/'print-art'
    if len(approval) != 35 or set(p.stem for p in folder.glob('*.webp')) != set(approval):
        raise ValueError('Approved artwork inventory differs from packaged files')
    if sha((base/'print-art-attribution.md').read_bytes()) != CREDIT_SHA:
        raise ValueError('Attribution SHA-256 mismatch')
    catalog, details = {}, {}
    for name, entry in sorted(approval.items()):
        raw = (folder/(name+'.webp')).read_bytes()
        if entry.get('approved') is not True or sha(raw) != entry.get('sha256'):
            raise ValueError('Artwork SHA-256 mismatch: '+name)
        with Image.open(io.BytesIO(raw)) as image:
            image.load()
            w, h = image.size
            if image.format != 'WEBP' or min(w,h)<1000 or max(w,h)>5000 or w*h>16000000:
                raise ValueError('Invalid print artwork: '+name)
            catalog[name] = fingerprint(image)
        details[name] = {'sha256': sha(raw), 'pixels':[w,h], 'bytes':len(raw),
                         'git_sha1':hashlib.sha1(f'blob {len(raw)}\0'.encode()+raw).hexdigest()}
    return catalog, details


def inspect_pdf(path, expected, catalog):
    import fitz
    errors, pages = [], []
    with fitz.open(path) as doc:
        if not doc.is_pdf or not len(doc):
            raise ValueError('Not a nonempty PDF')
        if expected is None and len(doc)<3:
            errors.append('Liturgical calendar must have at least three pages')
        if expected is not None and len(doc)!=len(expected):
            errors.append(f'Wrong page count: {len(doc)} vs {len(expected)}')
        for index, page in enumerate(doc):
            want = () if expected is None or index>=len(expected) else expected[index]
            images = page.get_image_info(xrefs=True)
            found = []
            for info in images:
                xref = info.get('xref',0)
                if not xref:
                    found.append({'subject':None,'error':'Inline/unresolved image; manual review required'})
                    continue
                with Image.open(io.BytesIO(doc.extract_image(xref)['image'])) as image:
                    subject, score, margin = classify(fingerprint(image), catalog)
                found.append({'subject':subject,'distance':score,'margin':margin})
            actual = tuple(x['subject'] for x in found)
            if actual != want:
                errors.append(f'Page {index+1}: expected {want}, observed {actual}')
            pages.append({'page':index+1,'expected':list(want),'observed':found})
    return {'passed':not errors,'errors':errors,'pages':pages}


def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument('--repo',type=Path,default=ROOT)
    p.add_argument('--pdf-dir',type=Path,help='Actual Android exports; omit for asset-only audit')
    p.add_argument('--output',type=Path,required=True)
    a=p.parse_args()
    catalog, details=assets(a.repo)
    report={'assets_verified':len(details),'assets':details,'pdf_status':'NOT_RUN',
            'scope':'2027 annual Julian editions; structural image identity heuristic only; visual review and Android origin confirmation required'}
    if a.pdf_dir:
        results={}
        for name,expected in EXPECTED.items():
            try:
                results[name]=inspect_pdf(a.pdf_dir/name,expected,catalog)
            except Exception as exc:
                results[name]={'passed':False,'errors':[str(exc)]}
        report['pdfs']=results
        report['pdf_status']='PASS' if all(x['passed'] for x in results.values()) else 'FAIL_OR_MISSING'
    a.output.write_text(json.dumps(report,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
    print(f"Assets: {len(details)}/35; PDF identity: {report['pdf_status']}")
    return 1 if report['pdf_status']=='FAIL_OR_MISSING' else 0


if __name__=='__main__':
    raise SystemExit(main())
