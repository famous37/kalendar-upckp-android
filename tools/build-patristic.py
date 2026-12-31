"""Index the public Bibliia 3.2.0 annotations against the *actual* packaged readings.

Run after build-calendar-readings.py:
  python3 tools/build-patristic.py APK app/src/main/assets docs/data [--texts]

Output patristic-{uk,en}.json:
  works[i] = {author,title,edition,source,license,url,asset}
  readings[normalised_reading_key] = [[i,"1:3–5, 1:7",bible_verse_url], ...]
asset is empty unless --texts is requested. Then each matched work is saved
once as a separate UTF-8 JSON array of paragraphs for lazy offline display.
An editorial lemma identifies a work, not a specific paragraph. For Tertullian
only the separately indexed, reviewed commentary context is included.
No arbitrary chapter matches, inferred spans, or provisional links.
Reviewed Jerome excerpts also retain sourceTitle verbatim. Their display title
explains why the passage quoted or discussed extends beyond the heading.
"""
import argparse
from collections import Counter, defaultdict
import hashlib
import json
from pathlib import Path
import re
from urllib.parse import urlsplit
from zipfile import ZipFile

APK_SHA256='0a9a2bad39c9f6eeb7029f4cb9fd5c07e2a02acb8b5dcc816e89bb7098587d6b'
BASE='assets/reader/data/'
READER='https://famous37.github.io/bibliia-upckp-android/#read/'
SOURCES={
    'uk':[('offline-commentaries.json','chrysostom','Святитель Іоан Золотоустий'),
          ('tertullian-commentaries.json','tertullian','Тертуліан')],
    'en':[('fathers-chrysostom.json','chrysostom','St John Chrysostom'),
          ('fathers-jerome.json','jerome','St Jerome of Stridon')],
}
# Hippolytus uses a provisional section-level index under Bibliia 3.2.0.
# Its references must not be presented as verified verse commentary.
def encode(value):
    return json.dumps(value,ensure_ascii=False,separators=(',',':')).encode('utf8')

def correct_transcription(body):
    # NPNF I.13, Galatians I, on vv. 1–3. The source transliteration lost
    # the verb and ends in escaped markup. Restrict this to the checked paragraph.
    # https://whdl.org/sites/default/files/resource/7387091/The%20Commentary%20and%20Homilies%20of%20St%20John%20Chrysostom%20on%20Galatians%20and%20Ephesians.pdf#page=8
    if len(body)<=18 or hashlib.sha256(body[18].encode()).hexdigest()!='8c942f0ed8f4822e6f0630ab264a1f048faa378cb5cedd01e0cc9374163f3d73':
        return body
    result=body.copy()
    result[18]=body[18].replace('because the word Qeoj without','because the word Θεὸς is without').replace(
        'the word Qeoj without','the word Θεὸς without').replace(
        r'apo Qeou Patroj, and not apo tou Qeou>\/', 'ἀπὸ Θεοῦ Πατρός, and not ἀπὸ τοῦ Θεοῦ?')
    return result

def load(apk,path):
    return json.loads(apk.read(BASE+path))

def source_url(value):
    if not isinstance(value,str) or any(ord(c)<32 for c in value):
        return ''
    url=urlsplit(value)
    if (url.scheme=='https' and url.netloc in ('blagovist.info','parafia.org.ua','github.com',
            'www.blagovist.info','www.parafia.org.ua','sophiascriptura.com')):
        if url.netloc!='github.com' or url.path.startswith(('/HistoricalChristianFaith/Writings-Database/',
                                                            '/famous37/tertullian-ua/')):
            return value
    return ''

def locator(apk,prefix,readings):
    """Join by exact book title AND verse label AND text; retain zero-based APK row offsets."""
    catalog=defaultdict(list)
    for b in load(apk,prefix+'catalog.json'):
        if b.get('section')!='app':
            catalog[b['title']].append(b['id'])
    grouped=defaultdict(list)
    for key,(title,verses) in readings.items():
        if len(catalog[title])!=1:
            raise ValueError('Unresolved or ambiguous book title: '+title)
        grouped[catalog[title][0]].append((key,verses))
    index=defaultdict(dict)
    for book,items in grouped.items():
        table={}
        for ch in load(apk,prefix+str(book)+'.json'):
            for position,(v,text) in enumerate(ch['rows']):
                label=str(v).replace('–','-')
                if not re.fullmatch(r'\d+(?:-\d+)?',label):
                    continue
                row=(str(ch['n'])+':'+label,text)
                if row in table:
                    table[row]=None
                else:
                    table[row]=position
        for key,verses in items:
            for label,text in verses:
                position=table.get((label,text))
                if position is None:
                    raise ValueError('Reading does not match the source APK: '+key+' '+label)
                ch,span=label.split(':')
                nums=span.split('-')
                for v in range(int(nums[0]),int(nums[-1])+1):
                    index[book,int(ch),v][key]=position
    return index

def direct(entry,author):
    if author=='tertullian':
        for r in entry.get('biblicalParallels') or []:
            if r.get('relation')!='commentary' or r.get('evidence')!='explicit-citation':
                continue
            lo,i,hi=(r.get(k) for k in ('contextStart','paragraph','contextEnd'))
            if all(type(n) is int for n in (lo,i,hi)) and 0<=lo<=i<hi<=len(entry['paragraphs']):
                yield r,(lo,hi)
    elif entry.get('referenceSchema')==1:
        ranges=entry.get('verseRanges') or []
        if author=='jerome' and entry.get('id')=='en-jerome-431280addeb09e857353924b':
            # Pinned Philemon closing paragraph: the v25 lemma is genuine.
            # The second paragraph explains the closing blessing and the names
            # of certain correspondents; it is not a commentary on every verse
            # of 1:1–24. The new complete reading exposes an overly broad
            # imported "matched source excerpt" range. Keep the verified v25
            # lemma, and the complete original paragraph array, unchanged.
            expected=[dict(book=85,chapter=1,first=25,last=25,evidence='editorial-lemma',anchor='1:25'),
                      dict(book=85,chapter=1,first=1,last=24,evidence='editorial-lemma',anchor='Matched source excerpt: Commentary on Philemon')]
            if (entry.get('cycleTitle')!='Commentary on Philemon' or entry.get('title')!='1:25'
                    or entry.get('source')!='Historical Christian Faith'
                    or entry.get('edition')!='English translation, Historical Christian Faith'
                    or entry.get('license')!='Public domain'
                    or entry.get('url')!=JEROME_URL+'Commentary%20on%20Philemon.html'
                    or hashlib.sha256(encode(entry['paragraphs'])).hexdigest()!='027317e0f538e64ddc7fc36e6d5bb0658374fc61a444c21a732ff48526c43670'
                    or ranges!=expected):
                raise ValueError('Recheck reviewed Jerome Philemon closing lemma')
            ranges=ranges[:1]
        for r in ranges:
            if r.get('evidence')=='editorial-lemma' and isinstance(r.get('anchor'),str) and r['anchor'].strip():
                yield r,None

def matches(entry,author,index,targets):
    grouped=defaultdict(lambda:defaultdict(dict))
    for r,section in direct(entry,author):
        b,c,first,last=(r.get(k) for k in ('book','chapter','first','last'))
        if not all(type(n) is int for n in (b,c,first,last)) or c<1 or first<1 or last<first:
            continue
        if not any(a<=first<=last<=z for a,z in targets.get(str(b),{}).get(str(c),[])):
            continue
        for v in range(first,last+1):
            for key,position in index.get((b,c,v),{}).items():
                grouped[section][key][c,v]=(b,position)
    return grouped

def labels(points):
    ranges=[]
    for c,v in sorted(points):
        if ranges and ranges[-1][0]==c and ranges[-1][2]+1==v:
            ranges[-1][2]=v
        else:
            ranges.append([c,v,v])
    return ', '.join(f'{c}:{a}'+(f'–{z}' if z!=a else '') for c,a,z in ranges)

def eligible(e,author,lang):
    if (e.get('authorId') not in (None,author) or e.get('editorialStatus') in ('draft','quarantined','provisional')
            or e.get('translation') in ('machine','machine-assisted') or e.get('translationModel')
            or not all(isinstance(e.get(k),str) and e[k].strip() for k in ('id','title','edition','license'))
            or not isinstance(e.get('paragraphs'),list) or not e['paragraphs']
            or not all(isinstance(p,str) and p.strip() for p in e['paragraphs'])):
        return False
    if lang=='uk' and author=='chrysostom':
        return (e.get('language')=='Українська' and e.get('source') in ('Наша Парафія','Благовіст')
                and not e['id'].startswith('historical-'))
    if lang=='en':
        return e.get('language')=='English' and e.get('license')=='Public domain'
    return author=='tertullian' and e.get('language')=='Українська'

JEROME='St Jerome of Stridon'
JEROME_URL=('https://github.com/HistoricalChristianFaith/Writings-Database/blob/'
            '5f4e75335fa5068c76a62834afbf91bd329166a4/Jerome/')
BOUNDARIES=Path(__file__).with_name('data')/'jerome-boundaries.json'

def beyond_heading(title,label):
    """Compare numeric source headings only. A prologue has no verse boundary."""
    heading=re.fullmatch(r'.+ · (?:Matthew )?(\d+):(\d+)[ab]?(?:-(?:(\d+):)?(\d+)[ab]?)?',title)
    if not heading:
        return False
    start=(int(heading[1]),int(heading[2]))
    end=(int(heading[3] or heading[1]),int(heading[4] or heading[2]))
    for span in label.split(', '):
        match=re.fullmatch(r'(\d+):(\d+)(?:–(\d+))?',span)
        if not match:
            raise ValueError('Invalid commentary citation: '+label)
        chapter,first,last=match.groups()
        if (int(chapter),int(first))<start or (int(chapter),int(last or first))>end:
            return True
    return False

def review_jerome(pack,digests):
    """Verify the 3.2.0 exceptions after the exact APK join. Never create a link."""
    reviews=json.loads(BOUNDARIES.read_bytes())
    found=defaultdict(dict)
    for key,rows in pack['readings'].items():
        for i,label,url in rows:
            work=pack['works'][i]
            if work['author']!=JEROME or not beyond_heading(work['title'],label):
                continue
            if key in found[i]:
                raise ValueError('Duplicate Jerome link: '+key)
            found[i][key]=(label,url)
    updates=[]
    for i,links in found.items():
        work=pack['works'][i]
        title=work['title']
        review=reviews.pop(title,None)
        expected_url=JEROME_URL+title.split(' · ')[0].replace(' ','%20')+'.html'
        if (not review or work['url']!=expected_url or work['source']!='Historical Christian Faith'
                or work['edition']!='English translation, Historical Christian Faith'
                or work['license']!='Public domain' or digests.get(i)!=review['sha256']):
            raise ValueError('Unreviewed Jerome source or heading: '+title)
        approved={k:(label,READER+location+'?lang=en') for k,(label,location) in review['links'].items()}
        if links!=approved:
            raise ValueError('Recheck Jerome citation boundaries: '+title)
        updates.append((work,title,review['note']))
    if reviews:
        raise ValueError('Missing reviewed Jerome citations: '+', '.join(reviews))
    for work,title,note in updates:
        work['sourceTitle']=title
        work['title']=f'{title} ({note})'
    return len(updates),sum(map(len,found.values()))

def build(apk,lang,readings,texts=False):
    prefix='en/' if lang=='en' else ''
    index=locator(apk,prefix,readings)
    targets=load(apk,prefix+'reference-targets.json')['books']
    works,links,assets=[],defaultdict(list),{}
    jerome_digests={}
    for filename,author,display in SOURCES[lang]:
        pack=load(apk,prefix+filename)
        if pack.get('schema')!=1 or pack.get('authorId')!=author:
            raise ValueError('Unexpected commentary source: '+filename)
        for e in pack['entries']:
            if not eligible(e,author,lang):
                continue
            for context,places in matches(e,author,index,targets).items():
                body=e['paragraphs'] if context is None else e['paragraphs'][slice(*context)]
                title=' · '.join(str(x) for x in (e.get('cycleTitle'),e.get('title')) if x)
                edition=' · '.join(str(x) for x in (e.get('volume'),e.get('edition'),e.get('translator')) if x)
                identifier=len(works)
                asset=''
                if texts or author=='jerome':
                    data=encode(correct_transcription(body) if lang=="en" and author=="chrysostom" else body)
                    digest=hashlib.sha256(data).hexdigest()
                    if author=='jerome':
                        jerome_digests[identifier]=digest
                if texts:
                    asset=f'patristic-{lang}/'+digest[:24]+'.json'
                    assets[asset]=data
                works.append(dict(author=display,title=title,edition=edition,source=str(e.get('source') or ''),
                                  license=e['license'],url=source_url(e.get('url')),asset=asset))
                for key,points in places.items():
                    c,v=min(points)
                    book,row=points[c,v]
                    links[key].append([identifier,labels(points),f'{READER}{book}/{c}/{row}?lang={lang}'])
    pack={'version':1,'works':works,'readings':dict(links)}
    if lang=='en':
        excerpts,count=review_jerome(pack,jerome_digests)
        print('Jerome · verified wider citations',count,'in',excerpts,'excerpts')
    return pack,assets

def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('apk',type=Path)
    parser.add_argument('outputs',nargs='+',type=Path)
    parser.add_argument('--texts',action='store_true',help='Include matched works for lazy offline reading')
    args=parser.parse_args()
    with args.apk.open('rb') as f:
        digest=hashlib.sha256()
        for chunk in iter(lambda:f.read(1024*1024),b''):
            digest.update(chunk)
        if digest.hexdigest()!=APK_SHA256:
            raise ValueError('Expected the verified public Bible 3.2.0 APK')
    with ZipFile(args.apk) as apk:
        for lang in ('uk','en'):
            data=(args.outputs[0]/f'readings-{lang}.json').read_bytes()
            for root in args.outputs[1:]:
                if (root/f'readings-{lang}.json').read_bytes()!=data:
                    raise ValueError('Different Android and browser reading packs')
            readings=json.loads(data)
            readings.pop('$chapters',None)  # navigation metadata has no verses
            pack,assets=build(apk,lang,readings,args.texts)
            if not pack['readings']:
                raise ValueError('No eligible commentary matches for '+lang)
            print(lang,'matched readings',len(pack['readings']),'attributed works',
                  dict(Counter(w['author'] for w in pack['works'])),'text bytes',sum(map(len,assets.values())))
            for root in args.outputs:
                for file,content in assets.items():
                    (root/file).parent.mkdir(exist_ok=True)
                    (root/file).write_bytes(content)
                (root/f'patristic-{lang}.json').write_bytes(encode(pack))

if __name__=='__main__':
    main()
