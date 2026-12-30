"""Validate each signed-off pair independently, before packaging the edition."""
from calendar_lives import Path,validate,validate_pair
import csv
root=Path(__file__).resolve().parent
def patches():
    pending={r['id'] for r in csv.DictReader((root.parent/'audit/review-264.tsv').read_text().splitlines(),delimiter='\t') if r['scope']!='article' and 'short' in r['review_hints']}
    result={}
    for path in sorted(root.glob('lives-*.tsv')):
        stage=int(path.stem.split('-')[1])
        if not 265<=stage<=279:continue
        log=(root.parent/'audit'/f'sources-{stage}.md').read_text()
        for row in path.read_text().splitlines():
            n,a,b=row.split('\t')
            if n not in result:
                pending.remove(n)
                if f'| {n} |' not in log:raise ValueError(n)
                result[n]=(stage,[],[])
            k,u,e=result[n]
            if k!=stage:raise ValueError(n)
            u.append(a)
            e.append(b)
    for n,(_,u,e) in result.items():
        validate(u,n)
        validate_pair(u,e,n)
    return result,pending
if __name__=='__main__':
    rows,left=patches()
    print(len(rows),'reviewed,',len(left),'short texts outstanding')
