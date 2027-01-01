"""Build the reader's searchable bibliography from the project source notes."""
import json
import re
import sys
from pathlib import Path
from urllib.parse import urlsplit

def references(folder):
    seen={}
    for path in sorted(folder.glob('sources-*.md')):
        text=path.read_text(encoding='utf8')
        for m in re.finditer(r'\[([^\]\n]{1,360})\]\(<?(https://[^\s<>()]+(?:\([^\s<>()]*\)[^\s<>()]*)*)>?\)',text):
            name=' '.join(m[1].split()).strip(' *_')
            url=m[2]
            host=urlsplit(url).hostname
            if not name or not host or host=='github.com' or url.lower().endswith(('.tsv','.json','.apk')):
                continue
            host=host[4:] if host.startswith('www.') else host
            if url not in seen or len(name)>len(seen[url][0]):
                seen[url]=[name,host,url]
    return sorted(seen.values(),key=lambda r:(r[0].casefold(),r[1],r[2]))

if __name__=='__main__':
    rows=references(Path(__file__).resolve().parents[1]/'audit')
    if not rows:raise ValueError('Missing sources for the lives')
    target=Path(sys.argv[1])
    target.mkdir(parents=True,exist_ok=True)
    (target/'life-bibliography.json').write_text(json.dumps(rows,ensure_ascii=False,separators=(',',':')),encoding='utf8')
    print(len(rows),'distinct direct sources for the lives')
