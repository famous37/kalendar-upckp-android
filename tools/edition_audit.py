"""Compare full bilingual books with local source witnesses, without copying them."""
import json, re, sys, unicodedata
from collections import Counter
from pathlib import Path
from calendar_lives import build, load, calendar, encode, sha256
Y=re.compile(r'(?<![\d:,])(\d{3,4})(?!\d)')
def words(text):
    return re.findall(r'[а-яіїєґa-z0-9]+',unicodedata.normalize('NFC',text.lower()))
def run(folder,prepared):
    ua,en=(load(folder/(k+'.json')) for k in ('UA','EN'))
    files,stats=build(ua,en)
    _,aliases,base=calendar()
    revisions=load(Path(__file__).with_name('reading-revisions-uk.json'))
    idx=json.loads(files['lives-uk/index.json'])
    seen=set()
    rows=[]
    for key,(code,title,days,heading) in idx.items():
        if code in seen:continue
        seen.add(code)
        slug=aliases.get(key,key)
        a,b=[json.loads(files['lives-uk/'+p+code+'.json']) for p in ('','en-')]
        f=prepared/slug.replace('/','+') if slug else None
        original=f.read_text().splitlines() if f and f.is_file() else base.get(key,[])
        doc='archive' if f and f.is_file() else 'bundled' if original else 'missing'
        if not original and slug in revisions:
            original=revisions[slug]
            doc='revision'
        ref=' '.join(original[1:])
        uk=' '.join(a[1:])
        eng=' '.join(b[1:])
        source=set(words(ref))
        content=set(words(uk))
        score=round(100*len(source&content)/max(1,len(source|content)))
        numbers=[]
        flags=[]
        for i,(u,e) in enumerate(zip(a,b)):
            if i and Counter(Y.findall(u))!=Counter(Y.findall(e)): numbers.append(i)
            if re.search(r'\b(\w{2,}) +\1\b',u+'\n'+e,re.I):flags.append([i,'repeat'])
            if re.search(r'\b[A-Za-z][а-яіїєґ]{2,}|\b[А-ЯІЇЄҐ][a-z]{2,}',u+'\n'+e):flags.append([i,'mixed'])
            if re.search(r'\b(?:Incas?|incestuous monks?|the department|the holy chapter|the holy cancer|the rector of the desert|the gift of transparency)\b',e,re.I):flags.append([i,'term'])
        rows.append([code,doc,score,len(a)-1,numbers,flags,sorted(set(Y.findall(uk))^set(Y.findall(ref)))])
    stats.update(textsCompared=len(rows),paragraphs=sum(r[3] for r in rows),
      witnesses=dict(Counter(r[1] for r in rows)),numericCandidates=sum(len(r[4]) for r in rows),
      languageCandidates=sum(len(r[5]) for r in rows),sourceNumbers=sum(bool(r[6]) for r in rows))
    return dict(summary=stats,columns=['code','witness','sharedVocabularyPercent','paragraphs','numberPairs','language','sourceNumberDifference'],records=rows)
if __name__=='__main__':
    folder,prepared,dest=map(Path,sys.argv[1:])
    report=run(folder,prepared)
    print(report['summary'])
    dest.write_bytes(encode(report))
