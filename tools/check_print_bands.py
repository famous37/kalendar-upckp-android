"""Contours from actual PDF text, measured against actual vector bands and rules.

MuPDF emits Skia's Type3 glyphs as inline paths in SVG. The viewport
calculation below uses those paths (not text extraction boxes, which did
not reveal the short weekday band). Embedded serif outlines are read in
check_print_matrix. Both checks are independent of Android Paint metrics.
"""
import functools
import re
from collections import defaultdict

import fitz
from fontTools.pens.boundsPen import BoundsPen
from fontTools.svgLib.path import parse_path

WEEK_FILL = {(247, 241, 228), (238, 238, 238)}
HEADING_FILL = {(96, 36, 45), (91, 27, 40), (0, 0, 0)}
TEXT_FILL = {(48, 41, 35), (51, 51, 51), (96, 36, 45), (0, 0, 0)}
RULE_STROKE = {(211, 200, 182), (200, 200, 200)}
GOLD_STROKE = {(164, 123, 64), (119, 119, 119)}
PATH = re.compile(r'<path transform="matrix\(([^"]+)\)" d="([^"]+)"([^>]*)/>')
SVG_FILL = re.compile(r' fill="#([a-fA-F0-9]{6})"')


def rgb(value):
    return () if not value else tuple(round(v*255) for v in value)


@functools.lru_cache(maxsize=5000)
def bounds(path):
    pen = BoundsPen(None)
    parse_path(path,pen)
    return pen.bounds


def direct_glyphs(page, gridboxes):
    """Horizontal inline Type3 paths, inspecting only glyphs in active grids."""
    result = []
    for t,path,attrs in PATH.findall(page.get_svg_image(text_as_path=True)):
        fill=SVG_FILL.search(attrs)
        if fill:
            color=tuple(bytes.fromhex(fill[1]))
        elif ' fill=' in attrs:
            continue
        else:
            # MuPDF omits fill for standard SVG black (e.g. mono Sunday).
            color=(0,0,0)
        if color not in TEXT_FILL:
            continue
        a,b,c,d,x,y = (float(v) for v in re.split(r'[, ]+',t))
        if not (abs(b)<.00001 and abs(c)<.00001 and .001<a<.08 and .001<d<.08):
            continue
        if not any(r.x0-.05<=x<=r.x1+.05 and r.y0-.05<=y<=r.y1+.05 for r in gridboxes):
            continue
        box=bounds(path)
        if box:
            result.append((x,y,fitz.Rect(x+a*box[0],y+d*box[1],x+a*box[2],y+d*box[3])))
    return result


def gap(ink, band):
    return min(ink.x0-band.x0, band.x1-ink.x1, ink.y0-band.y0, band.y1-ink.y1)


def band_report(page, mode, embedded_inks, contact_dir, label, summary):
    errors=[]
    draws=page.get_drawings()
    bands=[]
    heads=[]
    rules=[]
    gold=[]
    for el in draws:
        r=el['rect']
        fill=rgb(el.get('fill'))
        line=rgb(el.get('color'))
        if r.height<.08 and r.width>6:
            if line in RULE_STROKE:
                rules.append(r)
            if line in GOLD_STROKE:
                gold.append(r)
        if r.width<50 or r.width<r.height*3 or r.height<6 or r.height>60:
            continue
        if fill in WEEK_FILL and r.width>100:
            bands.append(r)
        if fill in HEADING_FILL:
            heads.append(r)
    found=[]
    for r in heads:
        white=[(ch,box) for ch,origin,box,color in embedded_inks if color==(255,255,255)
               and r.x0<=origin[0]<=r.x1 and r.y0<=origin[1]<=r.y1]
        if not white:
            continue
        wording=''.join(ch for ch,_ in white)
        month= 'Α' in wording and 'Ω' in wording
        inset=[l.y0 for l in gold if abs(l.x0-r.x0-2)<.25 and abs(l.x1-r.x1+2)<.25
               and r.y0<l.y0<r.y1]
        y0,y1=r.y0,r.y1
        if month:
            summary['month_ribbons']+=1
            found.append(r)
            if len(inset)!=2:
                errors.append(f'Month ribbon {wording} lacks two intact edging rules ({len(inset)})')
            else:
                y0,y1=min(inset)+.25,max(inset)-.25
        else:
            summary['small_panel_headers']+=1
        least=min(gap(box,fitz.Rect(r.x0,y0,r.x1,y1)) for _,box in white)
        summary['min_title_gap_pt']=min(summary['min_title_gap_pt'],least)
        if least<.35:
            errors.append(f'{wording} has only {least:.2f} pt to its painted boundary or edging')
    periods=[]
    for r in bands:
        cw=r.width/7
        next_row=min((v.y0 for v in bands if abs(r.x0-v.x0)<.30 and v.y0>r.y0),default=page.rect.y1)
        rows=sorted(set(round(v.y0,2) for v in rules if r.y1+.5<v.y0<next_row-.5 and
                        r.x0-.25<v.x0<r.x1 and r.x0<v.x1<r.x1+.25 and abs(v.width-cw)<.18))
        if len(rows) not in (4,5,6):
            errors.append(f'Unexpected grid lines ({len(rows)}) at {r}')
            continue
        periods.append((r,rows))
    if periods:
        paths=direct_glyphs(page,[fitz.Rect(r.x0,r.y0,r.x1,rows[-1]) for r,rows in periods])
        for band,edges in periods:
            summary['weekday_bands']+=1
            cw=band.width/7
            cols=defaultdict(list)
            for x,y,r in paths:
                if band.x0<=x<band.x1 and band.y0<=y<=band.y1:
                    cols[int((x-band.x0)/cw)].append(r)
            if len(cols)!=7 or sum(map(len,cols.values())) not in (14,21):
                errors.append(f'Weekday outlines incomplete at {band}: {list(map(len,cols.values()))}')
            for c, ink in cols.items():
                area=fitz.Rect(band.x0+c*cw,band.y0,band.x0+(c+1)*cw,band.y1-.25)
                least=min(gap(box,area) for box in ink)
                summary['min_weekday_gap_pt']=min(summary['min_weekday_gap_pt'],least)
                if least<.85:
                    errors.append(f'Weekday column {c+1} has {least:.2f} pt to its band at {band.y0:.2f}')
            start=band.y1
            for end in edges:
                for c in range(7):
                    area=fitz.Rect(band.x0+c*cw,start+.25,band.x0+(c+1)*cw,end-.25)
                    relevant=[(y,r) for x,y,r in paths if area.x0<=x<area.x1 and start<y<=end]
                    if not relevant:
                        continue
                    summary['date_grid_cells']+=1
                    summary['date_grid_glyphs']+=len(relevant)
                    least=min(gap(r,area) for _,r in relevant)
                    summary['min_date_cell_gap_pt']=min(summary['min_date_cell_gap_pt'],least)
                    if least<.18:
                        errors.append(f'Grid column {c+1} at {start:.2f}: ink {least:.2f} pt from the cell rule')
                    for a,(y1,r1) in enumerate(relevant):
                        for y2,r2 in relevant[a+1:]:
                            if abs(y1-y2)>.6 and (r1&r2).get_area()>.10:
                                errors.append(f'Grid column {c+1} at {start:.2f}: ink of two rows overlaps')
                start=end
            if contact_dir and mode=='wall':
                month_label=''.join(ch for ch,(x,y),r,color in embedded_inks
                  if color==(255,255,255) and band.x0<=x<=band.x1 and band.y0-38<=y<=band.y0)
                if any(m in month_label.upper() for m in ('ЛИПЕНЬ','ВЕРЕСЕНЬ','JULY','SEPTEMBER')):
                    page.get_pixmap(matrix=fitz.Matrix(3,3),clip=band+(-2,-34,2,33),alpha=False).save(
                        contact_dir/f'{label}-{round(band.y0)}-weekday-band.png')
    if mode=='classic':
        for r in found:
            next_y=min((v.y0 for v in found if abs(v.x0-r.x0)<.30 and v.y0>r.y0),default=page.rect.y1)
            body_rules=[y.y0 for y in rules if r.y1+.25<y.y0<next_y-.25 and
                        abs(y.x0-r.x0)<.20 and abs(y.x1-r.x1)<.20]
            if not body_rules:
                errors.append(f'Month table has no body rules at {r}')
            for yy in body_rules:
                summary['classic_date_table_rules']+=1
                for ch,(x,y),box,color in embedded_inks:
                    if not (r.x0<x<r.x1 and r.y1<y<next_y and abs(y-yy)<25):
                        continue
                    if box.y0<yy-.2 and box.y1>yy+.2:
                        errors.append(f'Embedded letter {ch} crosses a table line at {yy:.2f}')
                        break
    return errors
