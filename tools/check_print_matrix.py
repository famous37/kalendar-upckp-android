#!/usr/bin/env python3
"""Audit every page of the actual Android typographic PDF regression matrix."""
import argparse
import calendar
import hashlib
import json
import re
import unicodedata
from collections import Counter
from datetime import date, timedelta
from io import BytesIO
from pathlib import Path

import fitz
from fontTools.pens.boundsPen import BoundsPen
from fontTools.ttLib import TTFont
from PIL import Image, ImageChops, ImageDraw

from check_print_bands import band_report
from check_print_pdf import inspect
from check_print_release import FORMATS, MONTHS

EN = list(calendar.month_name)[1:]
UK_DATES = ('січня', 'лютого', 'березня', 'квітня', 'травня', 'червня', 'липня',
            'серпня', 'вересня', 'жовтня', 'листопада', 'грудня')
UK_WEEK = ('Понеділок', 'Вівторок', 'Середа', 'Четвер', 'П’ятниця', 'Субота', 'Неділя')
RANGES = ('15.03–01.05', '28.06–11.07', '14.08–27.08', '01.01–06.01; 28.11–31.12')
FAST = {'uk': ('Великий піст і Страсний тиждень', 'Петрів піст', 'Успенський піст', 'Різдвяний піст'),
        'en': ('Great Lent and Holy Week', 'Apostles’ Fast', 'Dormition Fast', 'Nativity Fast')}
STYLES = {'julian': ('Юліанський календар', 'Julian calendar'),
          'revised': ('Новоюліанський календар', 'Revised Julian calendar'),
          'gregorian': ('Григоріанський календар', 'Gregorian calendar')}


def cases():
    for lang in ('uk', 'en'):
        for color in ('color', 'mono'):
            for name, (mode, paper) in FORMATS.items():
                yield f'{lang}-{color}-{name}', lang, color, mode, paper, 2027, 0, 'julian', name
    yield 'extra-2028-02-uk-revised-mono-liturgical-A5.pdf', 'uk', 'mono', 'full', 'A5', 2028, 2, 'revised', None
    yield 'extra-2028-02-en-gregorian-color-flip-A5.pdf', 'en', 'color', 'flip', 'A5', 2028, 2, 'gregorian', None
    yield 'extra-2026-12-en-julian-mono-menologion-A2.pdf', 'en', 'mono', 'classic', 'A2', 2026, 12, 'julian', None


def spans(page):
    for block in page.get_text('dict', flags=fitz.TEXTFLAGS_DICT & ~fitz.TEXT_PRESERVE_IMAGES)['blocks']:
        for line in block.get('lines', ()):
            yield from line['spans']


def textnorm(value):
    return re.sub(r'\s+', ' ', unicodedata.normalize('NFKC', value)).strip().casefold()


class FontAudit:
    def __init__(self, doc):
        self.doc = doc
        self.fonts = {}
        self.metrics = {}

    def glyph(self, xref, glyph_id):
        key = xref, glyph_id
        if key not in self.metrics:
            font = self.fonts[xref]
            glyph, glyphs = font.getGlyphOrder()[glyph_id], font.getGlyphSet()
            pen = BoundsPen(glyphs)
            glyphs[glyph].draw(pen)
            unit = font['head'].unitsPerEm
            outline=tuple(v/unit for v in pen.bounds) if pen.bounds else None
            self.metrics[key]=(font['hmtx'][glyph][0]/unit,outline)
        return self.metrics[key]

    def page(self, page, probe, banded):
        embedded = {}
        for xref, ext, _, font, *_ in page.get_fonts():
            if ext != 'ttf':
                continue
            if xref not in self.fonts:
                self.fonts[xref] = TTFont(BytesIO(self.doc.extract_font(xref)[-1]))
            embedded[font.split('+')[-1]] = xref
        pairs, squeezed, touching, misses, examples = 0, 0, 0, 0, {}
        least, gap = None, None
        outlines = []
        for row in page.get_texttrace():
            xref = embedded.get(row['font'].split('+')[-1])
            if xref is None or row['dir'] != (1.0, 0.0):
                continue
            size, chars = row['size'], row['chars']
            txt = ''.join(chr(c[0]) for c in chars)
            rgb=tuple(round(v*255) for v in row['color'])
            if banded and (rgb==(255,255,255) or banded=='classic'):
                for code,g,(x,y),_ in chars:
                    if g<0:
                        continue
                    try:
                        _,edge=self.glyph(xref,g)
                    except IndexError:
                        continue
                    if edge:
                        outlines.append((chr(code),(x,y),fitz.Rect(x+size*edge[0],y-size*edge[3],
                            x+size*edge[2],y-size*edge[1]),rgb))
            is_probe = probe and (txt in RANGES or txt in FAST['uk'] or txt in FAST['en'])
            probe_ratios = []
            for left, right in zip(chars, chars[1:]):
                a, b = chr(left[0]), chr(right[0])
                if not (a.isascii() and a.isdigit() and b.isascii() and b.isdigit()) and not is_probe:
                    continue
                if min(left[1], right[1]) < 0:
                    misses += 1
                    continue
                try:
                    target, ink_l = self.glyph(xref, left[1])
                    _, ink_r = self.glyph(xref, right[1])
                except IndexError:
                    misses += 1
                    continue
                if target <= 0 or abs(right[2][1]-left[2][1]) > .05:
                    continue
                advance = (right[2][0]-left[2][0])/size
                ratio = advance/target
                # Adjacent glyphs from separate placements sometimes share a
                # trace; only contiguous digit runs and exact probe lines count.
                if ratio > 1.25:
                    continue
                if is_probe:
                    probe_ratios.append(ratio)
                if not (a.isascii() and a.isdigit() and b.isascii() and b.isdigit()):
                    continue
                pairs += 1
                least = ratio if least is None else min(least, ratio)
                squeezed += ratio < .94
                if ink_l and ink_r:
                    separation = size*(advance+ink_r[0]-ink_l[2])
                    gap = separation if gap is None else min(gap, separation)
                    touching += separation < -.015
            if is_probe and probe_ratios:
                examples[txt] = {'font': row['font'], 'size_pt': round(size, 3),
                                 'min_actual_over_hmtx': round(min(probe_ratios), 5)}
        return outlines, dict(digit_pairs=pairs, squeezed=squeezed, overlapping_ink=touching,
                    unmapped=misses, min_actual_over_hmtx=None if least is None else round(least, 5),
                    min_digit_ink_gap_pt=None if gap is None else round(gap, 4), probe_lines=examples)


def footer(page, page_spans, lang, mode, i, n):
    pub = mode in ('full', 'flip') and i == n-1
    poster = mode in ('wall', 'classic')
    if pub or poster:
        author_text = 'Уклав і розробив Василь Шлемко' if lang == 'uk' else 'Compiled and designed by Vasyl Shlemko'
        auth = page.search_for(author_text)
        contact = page.search_for('drvasylshlemko@gmail.com')
        if not auth or not contact:
            return 'missing publication/footer line'
        top_a = min(x.y0 for x in auth)
        y_a = max(x.y1 for x in auth)
        top_c = min(x.y0 for x in contact)
        if y_a > top_c + .15:
            return 'author and contact glyph bounds overlap'
        if poster:
            key = page.search_for('Затінення' if lang == 'uk' else 'Shading')
            if not key or max(x.y1 for x in key) > top_a+.15:
                return 'legend and publication glyph bounds overlap'
            author_x0, author_x1 = min(x.x0 for x in auth), max(x.x1 for x in auth)
            key_y = min(x.y0 for x in key)
            if any(rect.width > 1 and s['origin'][1] < min(x.y0 for x in auth)-.5
                   and (rect & fitz.Rect(author_x0, key_y, author_x1, top_a)).get_area() > 2
                   and s['origin'][1] < key_y
                   for s in page_spans if (rect := fitz.Rect(s['bbox']))):
                return 'central poster body crosses footer legend'
    elif mode == 'full' and 0 < i < n-1:
        page_numbers = [s for s in page_spans if s['text'] == str(i+1) and s['origin'][1] > page.rect.height-20]
        if len(page_numbers) != 1 or any(s['bbox'][3] > page_numbers[0]['bbox'][1]+.15 and s not in page_numbers
                                        for s in page_spans if s['text'].strip()):
            return 'booklet body crosses or lacks its footer page number'
    elif mode == 'flip' and i < n-1 and (n == 2 or i > 0):
        legend = [s for s in page_spans if s['origin'][1] > page.rect.height*.94 and s['text'].strip()]
        if not legend:
            return 'missing monthly flip footer legend'
        cutoff = min(s['bbox'][1] for s in legend)
        if any(s['bbox'][3] > cutoff+.15 and s not in legend for s in page_spans if s['text'].strip()):
            return 'monthly content crosses flip footer legend'
    return None


def contact_sheet(thumbs, folder, name, start):
    cols, rows = 6, (len(thumbs)+5)//6
    board = Image.new('RGB', (cols*202, rows*156), '#eae6de')
    draw = ImageDraw.Draw(board)
    for i, thumb in enumerate(thumbs):
        x, y = (i%cols)*202, (i//cols)*156
        draw.text((x+7,y+2), f'{start+i}', fill='#211917')
        board.paste(thumb, (x+(202-thumb.width)//2,y+15))
    board.save(folder/f'{name}-{start:03d}.jpg', quality=86, optimize=True)


def audit(path, case, contact_dir):
    name, lang, color, mode, paper, year, month, style, _ = case
    result = inspect(path, mode, paper, month)
    errors = result['errors']
    result['sha256'] = hashlib.sha256(path.read_bytes()).hexdigest()
    result['year'], result['style'], result['locale'], result['palette'] = year, style, lang, color
    result['pages_checked'] = 0
    result['date_cells_checked'] = 0
    bands=dict(month_ribbons=0,small_panel_headers=0,weekday_bands=0,date_grid_cells=0,
               date_grid_glyphs=0,classic_date_table_rules=0,min_title_gap_pt=float('inf'),
               min_weekday_gap_pt=float('inf'),min_date_cell_gap_pt=float('inf'))
    months = [month] if month else range(1, 13)
    days = [date(year, m, d) for m in months for d in range(1, calendar.monthrange(year, m)[1]+1)]
    names = MONTHS if lang == 'uk' else EN
    copies = []
    page_text = []
    with fitz.open(path) as doc:
        fonts = FontAudit(doc)
        for i, page in enumerate(doc):
            text, sp = page.get_text(), list(spans(page))
            page_text.append(text)
            outlines,stats=fonts.page(page,i==len(doc)-1,mode)
            result['pages'][i]['glyphs']=stats
            for reason in band_report(page,mode,outlines,contact_dir,Path(name).stem,bands):
                errors.append(f'p{i+1}: {reason}')
            if stats['squeezed'] or stats['overlapping_ink']:
                errors.append(f'p{i+1}: {stats["squeezed"]} compressed and {stats["overlapping_ink"]} touching embedded-font digit pairs')
            if any(x in text for x in ('\ufffd', '\ufffc')):
                errors.append(f'p{i+1}: unextractable glyph or replacement character')
            foot = footer(page, sp, lang, mode, i, len(doc))
            if foot:
                errors.append(f'p{i+1}: {foot}')
            if mode == 'flip' and i != len(doc)-1 and (month or i):
                m = month or i
                actual = [int(s['text']) for s in sp if re.fullmatch(r'\d{1,2}', s['text'].strip()) and
                          s['size'] >= 13.5 and 90 < s['origin'][1] < 300]
                if actual != list(range(1,calendar.monthrange(year,m)[1]+1)) or names[m-1].casefold() not in textnorm(text[:100]):
                    errors.append(f'p{i+1}: wrong month or day order, got {actual}')
                result['date_cells_checked'] += len(actual)
            if mode == 'wall':
                actual = [int(s['text']) for s in sp if re.fullmatch(r'\d{1,2}', s['text'].strip()) and s['size'] >= 13.5]
                if actual != [d.day for d in days]:
                    errors.append(f'p{i+1}: wall date cells do not match calendar ({len(actual)})')
                result['date_cells_checked'] += len(actual)
            scale = 380/max(page.rect.width, page.rect.height)
            pix = page.get_pixmap(matrix=fitz.Matrix(scale,scale), colorspace=fitz.csRGB, alpha=False)
            im = Image.frombytes('RGB', (pix.width,pix.height),pix.samples)
            if im.convert('L').getextrema()[0] >= 245:
                errors.append(f'p{i+1}: blank raster')
            if color == 'mono':
                r,g,b = im.split()
                if max(ImageChops.difference(r,g).getextrema()[1],ImageChops.difference(r,b).getextrema()[1]) > 2:
                    errors.append(f'p{i+1}: colored ink in monochrome export')
            if contact_dir:
                im.thumbnail((189,133),Image.Resampling.LANCZOS)
                copies.append(im)
                if len(copies) == 48 or i == len(doc)-1:
                    contact_sheet(copies,contact_dir,Path(name).stem,i+2-len(copies))
                    copies.clear()
                if mode == 'flip' and i == len(doc)-1:
                    clip = fitz.Rect(page.rect.width*.15,page.rect.height*.29,page.rect.width*.85,page.rect.height*.74)
                    page.get_pixmap(matrix=fitz.Matrix(3,3),clip=clip,alpha=False).save(contact_dir/f'{Path(name).stem}-fasts.png')
            result['pages_checked'] += 1
    text = '\n'.join(page_text)
    want_periods=1 if month else 12
    # Standalone classic sheets deliberately split a month into blocks of
    # eleven days, each with its own identically named ribbon.
    want_ribbons=(len(days)+10)//11 if month and mode=='classic' else want_periods
    if bands['month_ribbons']!=want_ribbons:
        errors.append(f'Expected {want_ribbons} inspected month ribbons; got {bands["month_ribbons"]}')
    if mode in ('flip','wall'):
        if bands['weekday_bands']!=want_periods or bands['date_grid_cells']!=len(days):
            errors.append(f'Incomplete geometric month-grid audit: {bands["weekday_bands"]} bands, {bands["date_grid_cells"]} day cells')
    if mode=='classic' and bands['classic_date_table_rules']<want_periods:
        errors.append('Incomplete classic table rule audit')
    result['band_geometry']={k:None if v==float('inf') else round(v,4) for k,v in bands.items()}
    if mode == 'full':
        weekdays = list(calendar.day_name) if lang == 'en' else UK_WEEK
        want = [f'{d.day} {(EN if lang == "en" else UK_DATES)[d.month-1]} {year} · {weekdays[d.weekday()]}' for d in days]
        actual = [line for line in text.splitlines() if re.fullmatch(
            r'\d{1,2} \S+ '+str(year)+r' · (?:'+'|'.join(weekdays)+')',line)]
        if actual != want:
            errors.append(f'Wrong daily heading order or count ({len(actual)}/{len(want)}); '
                          f'missing {[x for x in want if x not in actual][:8]}')
        result['date_cells_checked'] = len(actual)
    if mode == 'classic':
        actual = [(int(x), y) for x,y in re.findall(r'^(\d{1,2})\s+\((\d{1,2}\.\d{1,2})\)',text,re.M)]
        want = [(d.day, f'{(d-timedelta(days=13)).day}.{(d-timedelta(days=13)).month}') for d in days]
        if Counter(actual) != Counter(want):
            errors.append(f'Wrong Julian day pairs ({len(actual)}/{len(want)}); missing {list((Counter(want)-Counter(actual)).items())[:8]}')
        result['date_cells_checked'] = len(actual)
    content = textnorm(text)
    if str(year) not in content or textnorm(STYLES[style][lang == 'en']) not in content:
        errors.append('Year or calendar style missing')
    if month and mode == 'flip' and style == 'gregorian' and 'small dates:' in content:
        errors.append('Single month advertises secondary dates that are not present')
    if any(textnorm(names[m-1]) not in content for m in months):
        errors.append('Civil month label missing')
    if year == 2027:
        if any(date_ not in content for date_ in RANGES):
            errors.append('Missing exact 2027 fasting interval')
        expected_pascha = '2 травня 2027' if lang == 'uk' else '2 May 2027'
        if not re.search(r'(?:пасха христова|pascha)\s*[:·]\s*'+textnorm(expected_pascha),content):
            # Posters mark the feast without repeating the year in its caption.
            if mode not in ('wall','classic') or not re.search(r'(?:пасха христова|pascha)\s*[:·]\s*'+r' '.join(textnorm(expected_pascha).split()[:-1]),content):
                errors.append('2027 Pascha caption mismatch')
        if mode in ('full','flip'):
            measured = result['pages'][-1]['glyphs']['probe_lines']
            if not set(RANGES+FAST[lang]).issubset(measured):
                errors.append('Missing measured embedded-font fasting label or interval')
            elif any(measured[value]['min_actual_over_hmtx'] < .92 for value in RANGES):
                errors.append('2027 fasting dates more than 8% compressed')
    normalized = content.replace('червоним —', 'друком —').replace('чорним —','друком —')
    normalized = normalized.replace('red: sundays','ink: sundays').replace('black: sundays','ink: sundays')
    result['semantic_text_sha256'] = hashlib.sha256(normalized.encode()).hexdigest()
    result['embedded_digit_pairs'] = sum(p['glyphs']['digit_pairs'] for p in result['pages'])
    result['passed'] = not errors
    return result


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('golden',type=Path,nargs='?')
    parser.add_argument('extended',type=Path,nargs='?')
    parser.add_argument('--output',type=Path)
    parser.add_argument('--contact-dir',type=Path)
    parser.add_argument('--only-golden',action='store_true')
    parser.add_argument('--names',action='store_true',help='exact allowlist for ADB extended transfer')
    args = parser.parse_args()
    if args.names:
        print('\n'.join(c[0] for c in cases() if c[1:3] != ('uk','color') or c[-1] is None))
        return 0
    if not (args.golden and args.output and (args.extended or args.only_golden)):
        parser.error('Provide PDF directories and --output')
    if args.contact_dir:
        args.contact_dir.mkdir(parents=True, exist_ok=True)
    results = {}
    for case in cases():
        name,lang,color,*_,original = case
        golden = (lang,color) == ('uk','color') and original is not None
        if args.only_golden and not golden:
            continue
        path = args.golden/original if golden else args.extended/name
        try:
            results[name] = audit(path,case,args.contact_dir)
        except Exception as exc:
            results[name] = {'passed':False,'errors':[str(exc)]}
    parity = []
    if not args.only_golden:
        for lang in ('uk','en'):
            for name in FORMATS:
                one, two = (results[f'{lang}-{color}-{name}'].get('semantic_text_sha256') for color in ('color','mono'))
                if not one or one != two:
                    parity.append(f'{lang}-{name}: color/mono text differs beyond print legend')
    summary = dict(files=sum(r['passed'] for r in results.values()), expected=len(results),
                  pages=sum(r.get('pages_checked',0) for r in results.values()),
                  civil_date_cells=sum(r.get('date_cells_checked',0) for r in results.values()),
                  embedded_digit_pairs=sum(r.get('embedded_digit_pairs',0) for r in results.values()),
                  month_ribbons=sum(r.get('band_geometry',{}).get('month_ribbons',0) for r in results.values()),
                  weekday_bands=sum(r.get('band_geometry',{}).get('weekday_bands',0) for r in results.values()),
                  date_grid_cells=sum(r.get('band_geometry',{}).get('date_grid_cells',0) for r in results.values()),
                  classic_date_table_rules=sum(r.get('band_geometry',{}).get('classic_date_table_rules',0) for r in results.values()),
                  parity_errors=parity)
    for n,r in results.items():
        print(n,r.get('pages_checked',0),'PASS' if r['passed'] else json.dumps(r['errors'][:12],ensure_ascii=False))
    print(json.dumps(summary,ensure_ascii=False))
    args.output.parent.mkdir(parents=True, exist_ok=True)
    args.output.write_text(json.dumps({'summary':summary,'files':results},ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
    return 0 if summary['files'] == summary['expected'] and not parity else 1


if __name__ == '__main__':
    raise SystemExit(main())
