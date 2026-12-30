"""Export source labels and short incipits for edition review."""
import json
import sys
from zipfile import ZipFile
from pathlib import Path

def labels(apk,lang):
    prefix='assets/reader/data/'+('en/' if lang=='en' else '')
    result={}
    for book in (28,39,46,59,73,87):
        chapters=json.loads(apk.read(prefix+str(book)+'.json'))
        result[str(book)]=[[str(ch['n']),[str(n) for n,_ in ch['rows']]] for ch in chapters]
        if book==73:
            result['incipits']={str(c['n'])+':'+str(n):' '.join(t.split()[:5])
                    for c in chapters if str(c['n']) in ('14','16')
                    for n,t in c['rows'] if str(n) in ('24','25','26','27') and isinstance(t,str)}
    return result

if __name__ == '__main__':
    with ZipFile(sys.argv[1]) as apk:
        Path(sys.argv[2]).write_text(json.dumps({lang:labels(apk,lang) for lang in ('uk','en')}),encoding='utf-8')
