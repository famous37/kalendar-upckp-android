"""Apply bilingual revisions to the verified r4 dictionaries. No Android build."""
from pathlib import Path
from life_centuries import style
from calendar_lives import build, encode, load, sha256, validate, validate_pair
import csv,json,sys
root=Path(__file__).resolve().parent
def revisions():
    prior={r['id']:r for r in csv.DictReader((root.parent/'audit/review-271.tsv').read_text().splitlines(),delimiter='\t')}
    # Permit a second edition of short notices without counting them twice.
    short={n for n,r in prior.items() if 'short' in r['review_hints'].split(',')}
    patches={}
    for f in sorted(root.glob('reviewed-*.tsv')):
        stage=int(f.stem.split('-')[1])
        sources=(root.parent/'audit'/f'sources-{stage}.md').read_text()
        for line in f.read_text().splitlines():
            n,u,e=line.split('\t')
            k,a,b=patches.setdefault(n,(stage,[],[]))
            if k!=stage or (prior[n]['scope']=='article' and not (stage>=295 and n in short)) or f'| {n} |' not in sources:
                raise ValueError(n)
            a.append(u)
            b.append(e)
    for n,(_,u,e) in patches.items():
        validate(u,n)
        validate_pair(u,e,n)
    return patches

def article(files,n):
    return [json.loads(files['lives-uk/'+p+n+'.json']) for p in ('','en-')]

def passages():
    for path in sorted(root.glob('passages-*.tsv')):
        for row in path.read_text().splitlines():
            n,i,before,after=row.split('\t')
            yield n,int(i),before,after

def apply(source,target):
    ua,en=[load(source/(x+'.json')) for x in ('UA','EN')]
    # r4 predates the revision of locally bundled stories. Only the input
    # uses their earlier wording. The output must match the installed assets.
    files,stats=build(ua,en,baseline=load(root/'bundled-r4.json'))
    if stats['sha256']!='240f1eb8648f3d9a492dc096ecb3b2e34ecebb20d5270dd65d31acb088278304':
        raise ValueError('Expected r4 as input')
    patches=revisions()
    whole=set(patches)
    for n,i,before,after in passages():
        if n in whole:continue
        if n not in patches:patches[n]=(None,*article(files,n))
        e=patches[n][2]
        if e[i].count(before)!=1 or before==after:raise ValueError((n,i))
        e[i]=e[i].replace(before,after)
    styled={}
    for i in range(stats['texts']):
        n=f'{i:04}'
        if n in whole:continue
        u,e=patches[n][1:] if n in patches else article(files,n)
        new=[style(p) for p in e]
        if e!=new:
            styled[n]=[j for j,(a,b) in enumerate(zip(e,new)) if a!=b]
            patches[n]=(None,u,new)
    change={}
    for n,(_,u,e) in patches.items():
        a,b=article(files,n)
        change[encode(a)]=u
        del en[sha256(encode(a)).hexdigest()]
        en[sha256(encode(u)).hexdigest()]=e
    ua={k:change.get(encode(v),v) for k,v in ua.items()}
    final,summary=build(ua,en)
    if summary['texts']!=1675 or summary['entries']!=1691 or summary['completeDates']!=366:
        raise ValueError(summary)
    for i in range(summary['texts']):
        n=f'{i:04}'
        expected=list(patches[n][1:]) if n in patches else article(files,n)
        if article(final,n)!=expected:raise ValueError(n)
    target.mkdir(exist_ok=True,parents=True)
    for name,obj in [('UA',ua),('EN',en)]:
        (target/(name+'.json')).write_bytes(encode(obj))
    (target/'centuries.json').write_bytes(encode(styled))
    print(len(styled),sum(map(len,styled.values())),len(patches),summary)
if __name__=='__main__':apply(*map(Path,sys.argv[1:]))
