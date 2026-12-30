"""Check every full-edition pair and produce a reproducible editorial worklist."""
import argparse, re
from calendar_lives import build, encode, load, Path, json

def audit(ua, en):
    files, report = build(ua, en)
    index = json.loads(files['lives-uk/index.json'])
    seen = set()
    issues = []
    count = 0
    for key, (code, title, days, heading) in index.items():
        if code in seen:
            continue
        seen.add(code)
        uk, eng = [json.loads(files['lives-uk/'+p+code+'.json']) for p in ('','en-')]
        if len(' '.join(uk[1:])) < 150:
            issues.append([key,0,'short'])
        for i,(u,e) in enumerate(zip(uk,eng)):
            count += int(i>0)
            if sorted(re.findall(r'\d+',u)) != sorted(re.findall(r'\d+',e)):
                issues.append([key,i,'digits'])
            if re.search(r'\b([a-z]+(?: [a-z]+){2,5}) (?:\1 ){2}',e+' ',re.I):
                issues.append([key,i,'repeat'])
            if re.search(r'\s[,!?]| {2,}|\ufffd',u+' '+e):
                issues.append([key,i,'spacing'])
    return dict(report,paragraphPairs=count,flags=issues)

if __name__=='__main__':
    parser=argparse.ArgumentParser(description=__doc__)
    for name in ('uk','en','report'):
        parser.add_argument(name,type=Path)
    args=parser.parse_args()
    result=audit(load(args.uk),load(args.en))
    args.report.write_text(json.dumps(result,ensure_ascii=False,indent=2)+'\n')
    from collections import Counter
    print(result['paragraphPairs'],Counter(row[2] for row in result['flags']))
