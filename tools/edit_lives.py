"""Apply paired editorial changes to the personal alpha.9 archive, outside git."""
import sys
from calendar_lives import load, build, encode, sha256, Path, calendar
here=Path(__file__).resolve().parent
def edit(ua,en):
    _,editions,original=calendar()
    updates={k:(ut,et,u,e) for k,date,ut,et,u,e in (line.split('\t') for line in (here/'commemorations.tsv').read_text().splitlines())}
    assert len(updates)==12 and updates.keys()<=ua.keys()
    uk,eng={},{}
    def pair(key,article):
        a=list(article)
        b=list(en[sha256(encode(a)).hexdigest()])
        if key in updates:
            ut,et,u,e=updates[key]
            a,b=[ut,u],[et,e]
        digest=sha256(encode(a)).hexdigest()
        assert eng.setdefault(digest,b)==b
        return a
    for k,v in ua.items():
        uk[k]=pair(k,v)
    for k,v in original.items():
        if editions.get(k,k)=='': pair(k,v)
    return uk,eng
if __name__=='__main__':
    source,target=map(Path,sys.argv[1:])
    uk,en=edit(load(source/'UA.json'),load(source/'EN.json'))
    print(build(uk,en)[1])
    target.mkdir(parents=True,exist_ok=True)
    for name,obj in [('UA',uk),('EN',en)]:
        (target/(name+'.json')).write_bytes(encode(obj))
