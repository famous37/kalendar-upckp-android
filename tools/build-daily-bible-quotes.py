#!/usr/bin/env python3
"""Generate exact bilingual devotional excerpts from the authorized, pinned Bible.
Usage: build-daily-bible-quotes.py /path/to/Bibliia-UPCKP-3.2.0.apk [--check]
No APK execution, network access, source spelling changes, or inferred numbering.
"""
from pathlib import Path
from zipfile import ZipFile
import argparse, hashlib, json, re

ROOT=Path(__file__).resolve().parents[1]
PIN='0a9a2bad39c9f6eeb7029f4cb9fd5c07e2a02acb8b5dcc816e89bb7098587d6b'
BOOKS={'Ps':(27,'Пс.'),'Prov':(28,'Притч.'),'Isa':(34,'Іс.'),'Mic':(50,'Мих.'),'Hab':(52,'Авв.'),
    'Mt':(61,'Мф.'),'Mk':(62,'Мк.'),'Lk':(59,'Лк.'),'Jn':(60,'Ін.'),'Acts':(87,'Діян.'),
    'Jas':(65,'Як.'),'1Pet':(66,'1 Пет.'),'2Pet':(67,'2 Пет.'),'1Jn':(68,'1 Ін.'),'Rom':(73,'Рим.'),
    '1Cor':(74,'1 Кор.'),'2Cor':(75,'2 Кор.'),'Gal':(76,'Гал.'),'Eph':(77,'Еф.'),'Phil':(78,'Флп.'),
    'Col':(79,'Кол.'),'1Thess':(80,'1 Сол.'),'2Thess':(81,'2 Сол.'),'2Tim':(83,'2 Тим.'),'Heb':(86,'Євр.')}
MONTH_THEMES=['faith','prayer','repentance','hope','love','church','wisdom','light','praise','service','steadfast','prophecy']
def read_text(apk,ref,lang,cache):
    match=re.fullmatch(r'([1-3]?[A-Za-z]+)(\d+):(\d+)(?:-(\d+))?',ref)
    if not match:raise ValueError('Invalid exact reference: '+ref)
    b,c,v,last=match.groups(); c,v=int(c),int(v);last=int(last or v)
    book,uk=BOOKS[b]
    k=b,lang
    if k not in cache:
        prefix='assets/reader/data/'+('en/' if lang=='en' else '')
        chapters=json.loads(apk.read(prefix+str(book)+'.json'))
        cache[k]={int(ch['n']):{str(n):t for n,t in ch['rows'] if str(n).isdigit() and int(n)>0}
                  for ch in chapters}
    # Exact individually numbered source verses only; a missing/combined
    # number fails generation rather than silently interpolating text.
    rows=[cache[k][c][str(n)] for n in range(v,last+1)]
    if any(not isinstance(t,str) or not t.strip() for t in rows):raise ValueError('Empty source verse '+ref)
    text=' '.join(rows)
    label=(b if lang=='en' else uk)+' '+str(c)+':'+str(v)+('–'+str(last) if last!=v else '')
    return label,text,b in {'Ps','Prov','Isa','Mic','Hab'}
def java(s):return json.dumps(s,ensure_ascii=False).replace('\u2028','\\u2028').replace('\u2029','\\u2029')
def generate(path,selection):
    if hashlib.sha256(path.read_bytes()).hexdigest()!=PIN:raise ValueError('Bible APK digest mismatch')
    assert selection['version']==1
    ordinary=selection['ordinary'];assert list(map(len,ordinary))==[31,29,31,30,31,30,31,31,30,31,30,31]
    refs=[(r,t) for month,t in zip(ordinary,MONTH_THEMES) for r in month]
    paschal=selection['paschal'];fixed=selection['fixed']
    for group in (paschal,fixed):
        assert [k for k,_,_ in group]==sorted(set(k for k,_,_ in group))
        refs.extend((r,t) for _,r,t in group)
    assert len(refs)>=366 and len(set(r for r,t in refs))==len(refs)
    cache={};rows=[];seen={'uk':set(),'en':set()}
    with ZipFile(path) as apk:
        for r,theme in refs:
            ul,u,ot=read_text(apk,r,'uk',cache);el,e,_=read_text(apk,r,'en',cache)
            clip=selection['excerpts'].get(r)
            if clip:
                assert clip[0] in u and clip[1] in e,(r,'not exact source substring')
                u,e=clip
            for lang,text in [('uk',u),('en',e)]:
                assert 15<=len(text)<=220,(r,lang,len(text))
                assert text not in seen[lang],(r,lang,'duplicate quotation')
                seen[lang].add(text)
            rows.append([r,ul,el,u,e,theme,'ot' if ot else 'nt','excerpt' if clip else 'verse'])
    out=['package com.shlemko.upckpcalendar;','','/** Generated exact text; tools/build-daily-bible-quotes.py. Do not hand edit. */','final class BibleQuoteTexts {',
         '    static final int ORDINARY_COUNT=366;',
         '    static final int[] PASCHAL={'+','.join(str(k) for k,_,_ in paschal)+'};',
         '    static final int[] FIXED={'+','.join(str(k) for k,_,_ in fixed)+'};',
         '    // canonical reference, Ukrainian reference, English reference, exact source texts, theme, edition, excerpt status',
         '    static final String[][] ROWS={']
    out.extend('        {'+','.join(java(v) for v in row)+'},' for row in rows)
    out.extend(['    };','    private BibleQuoteTexts(){}','}'])
    print(f'{len(rows)} exact bilingual excerpts: 366 ordinary + {len(paschal)} Paschal + {len(fixed)} fixed; '+str(sum(r[6]=='ot' for r in rows))+' Old Testament, '+str(len(selection['excerpts']))+' explicitly marked contiguous excerpts.')
    return '\n'.join(out)+'\n'
def main():
    p=argparse.ArgumentParser();p.add_argument('apk',type=Path);p.add_argument('--check',action='store_true');a=p.parse_args()
    selection=json.loads((ROOT/'tools/daily-bible-selection.json').read_text())
    out=ROOT/'app/src/main/java/com/shlemko/upckpcalendar/BibleQuoteTexts.java'
    value=generate(a.apk,selection)
    if a.check:
        assert out.read_text()==value,'Generated quote text differs from pinned source'
    else:out.write_text(value)
if __name__=='__main__':main()
