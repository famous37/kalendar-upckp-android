"""Compile offline Bible readings from the author's verified bilingual Bible APK.

Usage: python3 tools/build-calendar-readings.py APK SHA256SUMS.txt app/src/main/assets docs/data
Use --calendar <Android checkout> when run from a separate website checkout.
This only reads the existing publication's book JSONs. No executable APK code is run.
The reserved $chapters index maps a reference to [book ID, book title, chapter
numbers, absent labels, verified doxology note, optional complete source chapters,
optional [edition numbering, passage with original labels], optional [YLT, comparison verses]].
Only exact passages are exposed at top level as [title, verses].
"""
import argparse
import hashlib
import json
import re
from pathlib import Path
from zipfile import ZipFile

BOOKS = {
    'Gen':0,'Ex':1,'Lev':2,'Num':3,'Deut':4,'Ruth':8,'1Sam':9,'2Sam':10,'1Chr':13,'2Chr':14,'Ps':27,'Song':30,'Wis':31,'Sir':32,'Hos':45,'Amos':47,'Obad':48,'Nah':51,'Hab':52,'Hag':54,'Mal':56,'Josh':6,'Judg':7,'1Kgs':11,'2Kgs':12,'Job':26,
    'Prov':28,'Isa':34,'Jer':35,'Bar':38,'Ezek':39,'Dan':40,'Joel':46,
    'Jonah':49,'Mic':50,'Zeph':53,'Zech':55,'Mt':61,'Mk':62,'Lk':59,'Jn':60,
    'Acts':87,'Jas':65,'1Pet':66,'2Pet':67,'1Jn':68,'2Jn':69,'3Jn':70,
    'Jude':71,'Rom':73,'1Cor':74,'2Cor':75,'Gal':76,'Eph':77,'Phil':78,
    'Col':79,'1Thess':80,'2Thess':81,'1Tim':82,'2Tim':83,'Tit':84,'Phlm':85,'Heb':86,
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
    names='LectionaryCycle LiturgicalDetails GregorianReferenceReadings FixedLectionary AnnunciationHolyWeek AnnunciationPaschal AnnunciationCycle MeetingCycle SaintCoincidences SundayCycle'
    full='\n'.join((source/(name+'.java')).read_text(encoding='utf8') for name in names.split())
    local=dict(re.findall(r'\{"([1-3]?[A-Za-z]+)","([1-4]? ?[А-Яа-яіІєЄїЇґҐ]+\.)"\}',full))
    if not set(BOOKS) <= set(local):
        raise ValueError('Missing Ukrainian Bible book names: '+str(set(BOOKS)-set(local)))
    data=json.loads((root/'app/src/main/assets/lectionary_cycle.json').read_text(encoding='utf8'))
    lectionary=json.dumps({k:v for k,v in data.items() if k not in ('finnishPublished','finnishNumbering')},ensure_ascii=False)
    refs=set()
    for m in REFERENCE.finditer((full+'\n'+lectionary+'\n'+ASSEMBLED).replace('–','-')):
        book=re.sub(r'\s+','',m[1])
        if book in BOOKS: refs.add((book,re.sub(r'\s+','',m[2])))
    if len(refs)<850:
        raise ValueError('Incomplete lectionary inventory: '+str(len(refs)))
    return sorted(refs),local

def finnish_refs(root,lang):
    data=json.loads((root/'app/src/main/assets/lectionary_cycle.json').read_text(encoding='utf8'))
    published=data.get('finnishPublished',{})
    mapping=data.get('finnishNumbering',{})
    refs=set()
    for rows in published.values():
        for office,source in rows:
            ref=mapping.get(source,[source,source])[lang=='en']
            match=REFERENCE.fullmatch(ref)
            if not match or (book:=re.sub(r'\s+','',match[1])) not in BOOKS:
                raise ValueError('Unparsed Finnish reading '+source+' -> '+ref)
            refs.add((book,re.sub(r'\s+','',match[2])))
    return refs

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

def requested_spans(data,numbers):
    """Produce the exact requested chapter, first and last labels, in order."""
    if numbers=='1-4':
        if any(not data.get(n) for n in range(1,5)):return []
        numbers=f'1:1-4:{data[4][-1][1]}'
    chapter=None
    spans=[]
    for piece in re.split('[,;]',numbers):
        m=re.fullmatch(SPAN,piece)
        if not m:return []
        first=int(m[1]) if m[1] else chapter
        if not first:return []
        chapter=int(m[3] or first)
        if chapter<first:return []
        for ch in range(first,chapter+1):
            rows=data.get(ch)
            if not rows:return []
            start=int(m[2]) if ch==first else 1
            last=int(m[4] or m[2]) if ch==chapter else rows[-1][1]
            if start<1 or last<start:return []
            spans.append((ch,start,last))
    return spans

def extract(data,numbers):
    # Never widen a cut through a merged source verse or silently skip a gap.
    out=[]
    for ch,start,last in requested_spans(data,numbers):
        next_verse=start
        for low,high,label,text in data[ch]:
            if low>last or high<start:continue
            if low!=next_verse or high>last:return []
            out.append([str(ch)+':'+label,text])
            next_verse=high+1
        if next_verse!=last+1:return []
    return out

def chapter_context(data,numbers,book,title,lang):
    # Links remain available even when no exact reading can be rendered.
    # A cut through a merged row is not an absent number.
    spans=requested_spans(data,numbers)
    if not spans:raise ValueError('Invalid source chapters: '+title+' '+numbers)
    chapters=list(dict.fromkeys(c for c,_,_ in spans))
    gaps=[]
    for ch,start,last in spans:
        labels={v for lo,hi,_,_ in data[ch] for v in range(lo,hi+1)}
        for n in range(start,last+1):
            if n in labels:continue
            if gaps and gaps[-1][0]==ch and gaps[-1][2]==n-1:
                gaps[-1][2]=n
            else:
                gaps.append([ch,n,n])
    absent=[f'{c}:{x}'+(f'–{z}' if z>x else '') for c,x,z in gaps]
    entry=[book,title,chapters,absent,False]
    # Both pinned editions print the doxology here. Confirm the source before
    # displaying a note. Never change the lectionary citation or substitute rows.
    if book==73 and numbers=='14:19-23,16:25-27' and absent==['16:25–27']:
        incipits=(('Now to him that is','but now is manifested','to the only wise God') if lang=='en' else
                  ('Тому ж, Хто може вас','але яка нині явлена і','Єдиному премудрому Богові'))
        rows=extract(data,'14:24-26')
        if len(rows)==3 and all(' '.join(t.split()).startswith(prefix) for (_,t),prefix in zip(rows,incipits)):
            entry[4]=True
    return entry

def parallel_passage(data,numbers,entry,lang):
    """Verified alternate numbering only. Keep exact matches and annotations separate.
    Romans 16:25–27, NET textual note on the doxology after 14:23
    https://classic.net.bible.org/passage.php?passage=Rom+16%3A25-27
    Joel 3:1, ESV footnote and Brenton 4:12–21
    https://www.biblegateway.com/passage/?search=Joel+3&version=ESV
    https://ebible.org/eng-Brenton/JOL04.htm
    """
    if entry[0]==73 and numbers=='14:19-23,16:25-27' and entry[4]:
        rows=extract(data,'14:19-26')
        if len(rows)==8:return ['14:19–26',rows]
    if (entry[0]==46 and numbers=='3:12-21' and lang=='en' and entry[3]==['3:12–21']
            and set(data)=={1,2,3,4} and len(data[3])==5 and len(data[4])==21):
        rows=extract(data,'4:12-21')
        if (len(rows)==10 and 'valley' in rows[0][1].lower() and 'blood' in rows[-1][1].lower()):
            return ['4:12–21',rows]
    return None

def compile_pack(apk,refs,local,lang):
    prefix='assets/reader/data/'+('en/' if lang=='en' else '')
    catalog={b['id']:b for b in json.loads(apk.read(prefix+'catalog.json'))}
    index,missing,contexts={},[],{}
    for book,id_ in BOOKS.items():
        meta=catalog[id_]
        source=json.loads(apk.read(prefix+str(id_)+'.json'))
        complete={int(c['n']):c['rows'] for c in source}
        data=chapters(source)
        if len(data)!=meta['count']:raise ValueError('Book length mismatch: '+book)
        alias=book if lang=='en' else re.sub(r'[. ]','',local[book])
        for name,numbers in refs:
            if name!=book:continue
            contexts[alias+numbers]=chapter_context(data,numbers,id_,meta['title'],lang)
            verses=extract(data,numbers)
            if not verses:
                missing.append(name+' '+numbers)
                # Full source chapters are available separately, only on demand.
                # They are context, never a partial passage or a commentary key.
                entry=contexts[alias+numbers]
                entry.append([complete[n] for n in entry[2]])
                parallel=parallel_passage(data,numbers,entry,lang)
                if parallel:entry.append(parallel)
                continue
            # Each asset contains the same source labels and original order.
            index[alias+numbers]=[meta['title'],verses]
    for key in (['Jn1:1-17','Acts1:12-17,21-26','Mt28:16-20'] if lang=='en' else
                ['Ін1:1-17','Діян1:12-17,21-26','Мф28:16-20']):
        if key not in index:raise ValueError('Failed mandatory passage '+key)
    print(lang, len(index), 'exact book references out of',len(refs),'source numbering exceptions',missing)
    if len(index)<len(refs)*0.85: raise ValueError('Unexpected source verse coverage')
    if len(contexts)!=len(refs):raise ValueError('Ambiguous chapter index')
    if lang=='en':
        import runpy
        comparison=runpy.run_path(str(Path(__file__).with_name('check-ylt.py')))['check']()
        for key,rows in comparison.items():
            if key in index or len(contexts[key])!=6:
                raise ValueError('Recheck alternate edition coverage for '+key)
            contexts[key].extend([None,['YLT',rows]])
    index['$chapters']=contexts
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
        packs={lang:compile_pack(apk,sorted(set(refs)|finnish_refs(a.calendar,lang)),local,lang) for lang in ('uk','en')}
    for directory in a.outputs:
        directory.mkdir(parents=True,exist_ok=True)
        for lang,data in packs.items():
            (directory/f'readings-{lang}.json').write_bytes(data)

if __name__=='__main__':
    main()
