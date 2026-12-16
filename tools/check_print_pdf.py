#!/usr/bin/env python3
"""Offline preflight of actual CalendarPrintPdf exports (no Android build).
Install PyMuPDF. This is structural validation, not liturgical or visual approval.
"""
import argparse
import json
import math
from pathlib import Path

import fitz

SIZES = {"A5": (420, 595), "A4": (595, 842), "A3": (842, 1191),
         "A2": (1191, 1684), "A1": (1684, 2384)}


def inspect(pdf, mode, paper, month, render_dir=None):
    annual = month == 0
    dims = SIZES[paper] if mode == "full" else SIZES[paper][::-1]
    errors, warnings, pages = [], [], []
    with fitz.open(pdf) as doc:
        if not doc.is_pdf or doc.page_count == 0:
            raise ValueError("Expected nonempty PDF")
        expected = (14 if annual else 2) if mode == "flip" else 1 if mode in ("wall", "classic") else None
        if expected is not None and len(doc) != expected:
            errors.append(f"Expected {expected} pages; found {len(doc)}")
        if mode == "full" and len(doc) < 3:
            errors.append("Liturgical calendar lacks cover, content or publication page")
        if render_dir:
            render_dir.mkdir(parents=True, exist_ok=True)
        for i, page in enumerate(doc):
            n = i + 1
            if any(abs(a-b)>1 for a,b in zip((page.rect.width, page.rect.height), dims)):
                errors.append(f"Page {n}: unexpected size {page.rect.width}x{page.rect.height}, expected {dims}")
            images = page.get_image_info()
            count = len(images)
            if mode == "full": wanted = 0
            elif mode == "flip": wanted = 0 if n == len(doc) else 1
            else: wanted = 1
            if count != wanted:
                errors.append(f"Page {n}: expected {wanted} displayed image(s), found {count}")
            dpis = []
            for image in images:
                a,b,c,d,_,_ = image["transform"]
                width, height = math.hypot(a,b), math.hypot(c,d)
                if min(width,height) <= 0:
                    errors.append(f"Page {n}: invalid image transform")
                    continue
                dpi = min(image['width']*72/width, image['height']*72/height)
                dpis.append(round(dpi,2))
                # Intentional print-size policy: 160 dpi for A5, 180 dpi for posters,
                # limited by a bounded pixel budget to keep Android PDF exports portable.
                target = min(160 if mode == 'flip' else 180,
                             (800 if mode == 'flip' else 1400)*72/max(width,height))
                if dpi < target-3:
                    errors.append(f"Page {n}: image effective resolution {dpi:.1f} dpi below target {target:.1f} dpi")
                if not (page.rect + (-1,-1,1,1)).contains(fitz.Rect(image['bbox'])):
                    errors.append(f"Page {n}: image outside page")
            sizes=[]
            outside=0
            for block in page.get_text('dict', flags=fitz.TEXTFLAGS_DICT & ~fitz.TEXT_PRESERVE_IMAGES)['blocks']:
                for line in block.get('lines', []):
                    for span in line['spans']:
                        if not span['text'].strip(): continue
                        sizes.append(span['size'])
                        if not (page.rect + (-1,-1,1,1)).contains(fitz.Rect(span['bbox'])): outside+=1
            if not sizes: errors.append(f"Page {n}: no extractable text")
            if outside: errors.append(f"Page {n}: {outside} text spans outside page")
            if sizes and min(sizes)<8: warnings.append(f"Page {n}: minimum extracted font size {min(sizes):.1f} pt; visually review")
            pages.append({'page':n,'size_pt':[page.rect.width,page.rect.height], 'images':count,'image_dpi':dpis,'min_font_pt':round(min(sizes),2) if sizes else None,'outside_text_spans':outside})
            if render_dir:
                page.get_pixmap(matrix=fitz.Matrix(1.5,1.5),alpha=False).save(render_dir/f'page-{n:04d}.png')
    return {'mode':mode,'paper':paper,'month':month,'passed':not errors,'errors':errors,'warnings':warnings,'pages':pages}


def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument('pdf',type=Path)
    p.add_argument('--mode',choices=('full','flip','wall','classic'),required=True)
    p.add_argument('--paper',choices=SIZES,required=True)
    p.add_argument('--month',type=int,choices=range(13),default=0,help='0=annual, 1-12=single month')
    p.add_argument('--render-dir',type=Path)
    a=p.parse_args()
    result=inspect(a.pdf,a.mode,a.paper,a.month,a.render_dir)
    print(json.dumps(result,ensure_ascii=False,indent=2))
    return 0 if result['passed'] else 1

if __name__=='__main__':
    raise SystemExit(main())
