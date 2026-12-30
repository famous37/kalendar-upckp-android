"""Inventory the signed reader edition, distinguishing edits from source checks."""
from pathlib import Path
from calendar_lives import load, build
from collections import defaultdict,Counter
import sys,json,csv
here=Path(__file__).parent
def codes(stage):
    return {s.split('\t')[0] for s in (here/f'lives-{stage}.tsv').read_text().splitlines()}
def report(folder,output):
    files,stats=build(*(load(folder/(x+'.json')) for x in ('UA','EN')))
    dates=defaultdict(set)
    for n,_,d,_ in json.loads(files['lives-uk/index.json']).values():dates[n].update(d)
    whole={n:k for k in (253,259,262) for n in codes(k)}
    whole.update({'0656':263,'1078':260,'0531':260,'0532':260,'0838':260})
    from check_short import patches
    for code,(stage,u,e) in patches()[0].items():
        if [json.loads(files['lives-uk/'+p+code+'.json']) for p in ('','en-')]==[u,e]:
            whole[code]=stage
    arethas=[line.split("\t")[1:] for line in (here/"arethas-271.tsv").read_text().splitlines()]
    if list(map(list,zip(*arethas)))==[json.loads(files["lives-uk/"+p+"0216.json"]) for p in ("","en-")]:
        whole["0216"]=271
    from editorial import revisions,article,passages
    for code,(stage,u,e) in revisions().items():
        if article(files,code)==[u,e]:whole[code]=stage
    partial=codes(255)|codes(260)|{'1562','1600','1610'}
    for n,i,before,after in passages():
        if n not in whole and after in article(files,n)[1][i]:partial.add(n)
    rows=[]
    for n,days in dates.items():
        u,e=[json.loads(files['lives-uk/'+tag+n+'.json']) for tag in ('','en-')]
        stage=whole.get(n,'')
        scope='article' if stage else 'passage' if n in partial else 'pending'
        short=len(' '.join(u[1:]))<300
        flags=[]
        if short:flags.append('short')
        if len(e[0])<len(u[0])*0.45:flags.append('heading')
        if any(len(b)<.55*len(a) or len(b)>1.9*len(a) for a,b in zip(u[1:],e[1:]) if len(a)>90):
            flags.append('length')
        rows.append([n,','.join(sorted(days)),scope,stage,len(u)-1,len(' '.join(u[1:])),','.join(flags)])
    assert len(rows)==stats['texts']
    with output.open('w',encoding='utf-8',newline='') as f:
        w=csv.writer(f,delimiter='\t',lineterminator='\n')
        w.writerow(['id','dates','scope','whole_article_stage','paragraphs','uk_chars','review_hints'])
        w.writerows(sorted(rows))
    print(Counter(r[2] for r in rows),Counter(x for r in rows for x in r[-1].split(',') if x))
if __name__=='__main__':report(*map(Path,sys.argv[1:]))
