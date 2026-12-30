"""Extract the Septuagint-numbered Psalter from the pinned bilingual Bible.
Kathisma boundaries: https://churchmotherofgod.org/terminologies/kathisma/
Do not resplit source verses or insert titles into the Bible text.
"""
from pathlib import Path
import hashlib, json, sys, zipfile
END=(8,16,23,31,36,45,54,63,69,76,84,90,100,104,108,117,118,133,142,150)
def group(psalms):
    assert sorted(k for k in psalms if k<=150)==list(range(1,151))
    first=1
    sections=[]
    for end in END:
        sections.append([[n,psalms[n]] for n in range(first,end+1)])
        first=end+1
    assert len(sections)==20 and sections[16][0][0]==118
    return sections
def extract(apk,lang):
    prefix='assets/reader/data/'+('en/' if lang=='en' else '')
    books={b['id']:b for b in json.loads(apk.read(prefix+'catalog.json'))}
    meta=books[27]
    print(lang,'Psalter metadata',meta['title'],meta['count'],flush=True)
    assert 150<=int(meta['count'])<=151, 'Check Psalter ID'
    chapters=json.loads(apk.read(prefix+'27.json'))
    psalms={int(c['n']):c['rows'] for c in chapters}
    assert len(psalms)==len(chapters)
    print(lang,'PS 118/119 row counts',len(psalms[118]),len(psalms[119]),flush=True)
    if len(psalms[118])<170 or len(psalms[119])>15: raise ValueError('Not Septuagint Psalm numbering')
    for n,rows in psalms.items():
        assert rows and all(len(row)==2 and isinstance(row[1],str) for row in rows),n
    return json.dumps(group(psalms),separators=(',',':'),ensure_ascii=False).encode('utf-8')
if __name__=='__main__':
    path=Path(sys.argv[1])
    if hashlib.sha256(path.read_bytes()).hexdigest()!='0a9a2bad39c9f6eeb7029f4cb9fd5c07e2a02acb8b5dcc816e89bb7098587d6b':
        raise ValueError('Unexpected Bible APK')
    with zipfile.ZipFile(path) as apk:
        for lang in ('uk','en'):
            data=extract(apk,lang)
            for root in sys.argv[2:]:
                (Path(root)/f'psalter-{lang}.json').write_bytes(data)
