"""Compile offline Bible readings from the author's verified bilingual Bible APK.

Usage: python3 tools/build-calendar-readings.py APK SHA256SUMS.txt app/src/main/assets docs/data
Use --calendar <Android checkout> when run from a separate website checkout.
This only reads the existing publication's book JSONs. No executable APK code is run.
"""
import argparse
import hashlib
import json
import re
from pathlib import Path
from zipfile import ZipFile

BOOKS = {
    'Gen':0,'Ex':1,'Num':3,'Josh':6,'Judg':7,'1Kgs':11,'2Kgs':12,'Job':26,
    'Prov':28,'Isa':34,'Jer':35,'Bar':38,'Ezek':39,'Dan':40,'Joel':46,
    'Jonah':49,'Mic':50,'Zeph':53,'Zech':55,'Mt':61,'Mk':62,'Lk':59,'Jn':60,
    'Acts':87,'Jas':65,'1Pet':66,'2Pet':67,'1Jn':68,'2Jn':69,'3Jn':70,
    'Jude':71,'Rom':73,'1Cor':74,'2Cor':75,'Gal':76,'Eph':77,'Phil':78,
    'Col':79,'1Thess':80,'2Thess':81,'1Tim':82,'2Tim':83,'Tit':84,'Heb':86,
}
# Additional references assembled at runtime from separate book names and verses.
ASSEMBLED = '''Mt 24:3-35
Mt 24:36-26:2
Mt 26:6-16
Acts 1:12-17,21-26
Acts 2:14-21
Acts 2:22-36
Jn 1:18-28
Lk 24:12-35
Jn 1:35-51'''
SPAN = r'(?:(\d+):)?(\d+)(?:-(?:(\d+):)?(\d+))?'
VERSE = r'\d+(?:-\d+)?'
REFERENCE = re.compile(r'(?<![a-zA-Z0-9])([123]?\s*[A-Z][a-zA-Z]+)\s+'
                       r'(\d+:\d+(?:-(?:\d+:)?\d+)?'
                       r'(?:[,;]\s*(?:\d+:)?\d+(?:-(?:\d+:)?\d+)?(?!\d|\s*[A-Za-z]))*'
                       r'|1-4\b)')

def discover(root):
    source=root/'app/src/main/java/com/shlemko/upckpcalendar'
    names='LectionaryCycle LiturgicalDetails FixedLectionary AnnunciationHolyWeek AnnunciationPaschal AnnunciationCycle MeetingCycle SaintCoincidences SundayCycle'
    full='\n'.join((source/(name+'.java')).read_text(encoding='utf8') for name in names.split())
    local=dict(re.findall(r'\{"([1-3]?[A-Za-z]+)","([1-4]? ?[А-Яа-яіІєЄїЇґҐ]+\.)"\}',full))
    if not set(BOOKS) <= set(local):
        raise ValueError('Missing Ukrainian Bible book names: '+str(set(BOOKS)-set(local)))
    lectionary=(root/'app/src/main/assets/lectionary_cycle.json').read_text(encoding='utf8')
    refs=set()
    for m in REFERENCE.finditer((full+'\n'+lectionary+'\n'+ASSEMBLED).replace('–','-')):
        book=re.sub(r'\s+','',m[1])
        if book in BOOKS: refs.add((book,re.sub(r'\s+','',m[2])))
    if len(refs)<850:
        raise ValueError('Incomplete lectionary inventory: '+str(len(refs)))
    return sorted(refs),local

def chapters(rows):
    result={}
    for chapter in rows:
        current=[]
        for label,text in chapter['rows']:
            label=str(label).replace('–','-')
            m=re.fullmatch(r'(\d+)(?:-(\d+))?',label)
            if m and isinstance(text,str) and text.strip():
                current.append((int(m[1]),int(m[2] or m[1]),label,text))
        result[int(chapter['n'])]=current
    return result

def extract(data,numbers):
    # Never widen a cut through a merged source verse or silently skip a gap.
    if numbers=='1-4':
        if any(not data.get(n) for n in range(1,5)): return []
        numbers=f'1:1-4:{data[4][-1][1]}'
    chapter=None
    out=[]
    for piece in re.split('[,;]',numbers):
        m=re.fullmatch(SPAN,piece)
        if not m: return []
        first=int(m[1]) if m[1] else chapter
        if not first: return []
        chapter=int(m[3] or first)
        if chapter<first: return []
        for ch in range(first,chapter+1):
            rows=data.get(ch)
            if not rows:return []
            start=int(m[2]) if ch==first else 1
            last=int(m[4] or m[2]) if ch==chapter else rows[-1][1]
            if last<start:return []
            next_verse=start
            for low,high,label,text in rows:
                if low>last or high<start:continue
                if low!=next_verse or high>last:return []
                out.append([str(ch)+':'+label,text])
                next_verse=high+1
            if next_verse!=last+1:return []
    return out

def compile_pack(apk,refs,local,lang):
    prefix='assets/reader/data/'+('en/' if lang=='en' else '')
    catalog={b['id']:b for b in json.loads(apk.read(prefix+'catalog.json'))}
    index,missing={},[]
    for book,id_ in BOOKS.items():
        meta=catalog[id_]
        data=chapters(json.loads(apk.read(prefix+str(id_)+'.json')))
        if len(data)!=meta['count']:raise ValueError('Book length mismatch: '+book)
        alias=book if lang=='en' else re.sub(r'[. ]','',local[book])
        for name,numbers in refs:
            if name!=book:continue
            verses=extract(data,numbers)
            if not verses:
                missing.append(name+' '+numbers)
                continue
            # Each asset contains the same source labels and original order.
            index[alias+numbers]=[meta['title'],verses]
    for key in (['Jn1:1-17','Acts1:12-17,21-26','Mt28:16-20'] if lang=='en' else
                ['Ін1:1-17','Діян1:12-17,21-26','Мф28:16-20']):
        if key not in index:raise ValueError('Failed mandatory passage '+key)
    print(lang, len(index), 'exact book references out of',len(refs),'source numbering exceptions',missing)
    if len(index)<len(refs)*0.85: raise ValueError('Unexpected source verse coverage')
    return json.dumps(index,ensure_ascii=False,separators=(',',':')).encode()

def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('apk',type=Path)
    parser.add_argument('checksums',type=Path)
    parser.add_argument('outputs',nargs='+',type=Path)
    parser.add_argument('--calendar',type=Path,default=Path('.'))
    a=parser.parse_args()
    expected=[row[0] for line in a.checksums.read_text().splitlines()
              if len(row:=line.split())==2 and row[1].lstrip('*')==a.apk.name]
    if expected!=[hashlib.sha256(a.apk.read_bytes()).hexdigest()]:
        raise ValueError('Unexpected Bible APK digest')
    refs,local=discover(a.calendar)
    with ZipFile(a.apk) as apk:
        packs={lang:compile_pack(apk,refs,local,lang) for lang in ('uk','en')}
    for directory in a.outputs:
        directory.mkdir(parents=True,exist_ok=True)
        for lang,data in packs.items():
            (directory/f'readings-{lang}.json').write_bytes(data)

if __name__=='__main__':
    main()
