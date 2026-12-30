"""Paired revisions from the complete signed alpha.10-r2 edition."""
from pathlib import Path
import sys
from life_style import apply
from life_typography import polish
from calendar_lives import build,calendar,load,sha256,encode
here=Path(__file__).parent
def revise(source,target):
    ua,en=[load(source/(x+'.json')) for x in ('UA','EN')]
    files,info=build(ua,en)
    if info['sha256']!='b5c5ad80f0b04f4e8a1e12ebdfc04d88119753599962cf859727c1ef8ebb7a40':
        raise ValueError('Expected the unmodified second edition of alpha.10')
    updates={}
    for row in (here/'lives-253.tsv').read_text().splitlines() + (here/'lives-259.tsv').read_text().splitlines():
        n,u,e=row.split('\t')
        a,b=updates.setdefault(n,([],[]))
        a.append(u);b.append(e)
    pairs={}
    for row in (here/'lives-255.tsv').read_text().splitlines():
        n,i,u,e=row.split('\t')
        pairs.setdefault(n,{})[int(i)]=(u,e)
    fixes={}
    for row in (here/'lives-260.tsv').read_text().splitlines():
        n,i,u,e=row.split('\t')
        fixes.setdefault(n,{})[int(i)]=(u,e)
    result={}
    _,aliases,base=calendar()
    calendar_originals=[v for k,v in base.items() if aliases.get(k,k)==""]
    for i in range(info['texts']):
        n=f'{i:04}'
        import json
        u,e=[json.loads(files['lives-uk/'+p+n+'.json']) for p in ('','en-')]
        key=sha256(encode(u)).hexdigest()
        if n in updates:u,e=updates[n]
        elif u in calendar_originals:pass
        else:u,e=map(list,zip(*(apply(n,i,a,b) for i,(a,b) in enumerate(zip(u,e)))))
        for i,(a,b) in pairs.get(n,{}).items():u[i],e[i]=a,b
        if u not in calendar_originals:u,e=map(list,zip(*(polish(n,i,a,b) for i,(a,b) in enumerate(zip(u,e)))))
        for i,(a,b) in fixes.pop(n,{}).items():
            if a!='=':u[i]=a
            e[i]=b
        result[key]=(u,e)
    assert not fixes
    uk={k:result[sha256(encode(v)).hexdigest()][0] for k,v in ua.items()}
    eng={sha256(encode(u)).hexdigest():e for u,e in result.values()}
    full,stats=build(uk,eng)
    assert stats['texts']==1675 and stats['entries']==1691
    target.mkdir(parents=True,exist_ok=True)
    for name,obj in [('UA',uk),('EN',eng)]:
        (target/(name+'.json')).write_bytes(encode(obj))
    print(stats)
if __name__=='__main__':revise(*map(Path,sys.argv[1:]))
