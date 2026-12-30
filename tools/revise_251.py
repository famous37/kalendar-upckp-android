"""Paired revisions from the complete signed alpha.10-r2 edition."""
from pathlib import Path
import argparse, json
from life_style import apply
from life_typography import polish
from life_terms import terms
from check_short import patches
from calendar_lives import build,calendar,load,sha256,encode
here=Path(__file__).parent
def revise(source,target,edition=4):
    ua,en=[load(source/(x+'.json')) for x in ('UA','EN')]
    files,info=build(ua,en)
    if info['sha256']!='b5c5ad80f0b04f4e8a1e12ebdfc04d88119753599962cf859727c1ef8ebb7a40':
        raise ValueError('Expected the unmodified second edition of alpha.10')
    updates={}
    for stage in [253,259,262][:edition]:
        for row in (here/f'lives-{stage}.tsv').read_text().splitlines():
            n,u,e=row.split('\t')
            a,b=updates.setdefault(n,([],[]))
            a.append(u)
            b.append(e)
    pairs={}
    for row in (here/'lives-255.tsv').read_text().splitlines():
        n,i,u,e=row.split('\t')
        pairs.setdefault(n,{})[int(i)]=(u,e)
    fixes={}
    for row in ((here/'lives-260.tsv').read_text().splitlines() if edition>=2 else []):
        n,i,u,e=row.split('\t')
        fixes.setdefault(n,{})[int(i)]=(u,e)
    short=patches()[0] if edition>=4 else {}
    if edition>=4:
        for line in (here/"arethas-271.tsv").read_text().splitlines():
            n,a,b=line.split("\t")
            _,u,e=short.setdefault(n,(271,[],[]))
            u.append(a)
            e.append(b)
    result={}
    _,aliases,base=calendar()
    calendar_originals=[v for k,v in base.items() if aliases.get(k,k)==""]
    for i in range(info['texts']):
        n=f'{i:04}'
        u,e=[json.loads(files['lives-uk/'+p+n+'.json']) for p in ('','en-')]
        key=sha256(encode(u)).hexdigest()
        if n in updates:u,e=updates.pop(n)
        elif u in calendar_originals:pass
        else:u,e=map(list,zip(*(apply(n,i,a,b) for i,(a,b) in enumerate(zip(u,e)))))
        for i,(a,b) in pairs.pop(n,{}).items():u[i],e[i]=a,b
        if u not in calendar_originals:u,e=map(list,zip(*(polish(n,i,a,b) for i,(a,b) in enumerate(zip(u,e)))))
        for i,(a,b) in fixes.pop(n,{}).items():
            if a!='=':u[i]=a
            e[i]=b
        if edition>=3 and u not in calendar_originals:
            u,e=map(list,zip(*(terms(n,i,a,b) for i,(a,b) in enumerate(zip(u,e)))))
        if n in short:
            _,u,e=short.pop(n)
        result[key]=(u,e)
    if updates or pairs or fixes or short:raise ValueError("Unapplied editorial corrections")
    uk={k:result[sha256(encode(v)).hexdigest()][0] for k,v in ua.items()}
    eng={sha256(encode(u)).hexdigest():e for u,e in result.values()}
    full,stats=build(uk,eng)
    assert stats['texts']==1675 and stats['entries']==1691
    target.mkdir(parents=True,exist_ok=True)
    for name,obj in [('UA',uk),('EN',eng)]:
        (target/(name+'.json')).write_bytes(encode(obj))
    print(stats)
if __name__=='__main__':
    cli=argparse.ArgumentParser(description=__doc__)
    cli.add_argument('source',type=Path)
    cli.add_argument('target',type=Path)
    cli.add_argument('--edition',type=int,choices=[1,2,3,4],default=4)
    args=cli.parse_args()
    revise(args.source,args.target,args.edition)
