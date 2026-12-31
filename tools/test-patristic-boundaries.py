"""Repeat the Jerome review on a generated pack or a previous unlabelled preview."""
from collections import Counter
from copy import deepcopy
import hashlib
import json
from pathlib import Path
import re
import runpy
import sys

builder=runpy.run_path(str(Path(__file__).with_name('build-patristic.py')))
review=builder['review_jerome']
outside=builder['beyond_heading']
root=Path(sys.argv[1]) if len(sys.argv)>1 else Path('docs/data')
pack=json.loads((root/'patristic-en.json').read_bytes())
readings=json.loads((root/'readings-en.json').read_bytes())
approved=json.loads(builder['BOUNDARIES'].read_bytes())
raw=deepcopy(pack)
digests={}
totals=Counter()
keys=set()
for i,w in enumerate(raw['works']):
    if w['author']!=builder['JEROME']:
        continue
    title=w['title']=w.pop('sourceTitle',w['title'])
    content=(root/w['asset']).read_bytes()
    digests[i]=hashlib.sha256(content).hexdigest()
    assert digests[i][:24]==Path(w['asset']).stem
    if title not in approved:
        continue
    item=approved[title]
    assert item['paragraphs'] and all(1<=p<=len(json.loads(content)) for p in item['paragraphs'])
    totals[item['kind']]+=len(item['links'])
    for key,(label,path) in item['links'].items():
        keys.add(key)
        book,chapter,offset=map(int,path.split('/'))
        assert readings['$chapters'][key][0]==book
        assert outside(title,label)
        verses={v for v,text in readings[key][1] if text}
        c,a,b=re.fullmatch(r'(\d+):(\d+)(?:–(\d+))?',label).groups()
        assert chapter==int(c) and offset>=0
        assert all(f'{c}:{v}' in verses for v in range(int(a),int(b or a)+1))
assert totals=={'quotation':14,'discussion':9} and len(keys)==18
assert not outside('Commentary on Galatians · 4:29-5:1a','4:29–30, 5:1')
assert outside('Commentary on Galatians · 4:29-5:1a','5:2')
checked=deepcopy(raw)
assert review(checked,digests)==(17,23)
assert checked['readings']==raw['readings']
assert (len(checked['works']),len(checked['readings']),sum(map(len,checked['readings'].values())))==(824,575,1717)
# Stage 386: the corrected local lectionary extends Matthew 18:1–11 and
# restores the fourth memorial Saturday. Verify the precise commentary
# entries, not merely the new aggregate count.
# The new complete Finnish reference to Philemon must retain Jerome's
# genuine closing lemma, not the erroneous imported all-chapter range.
phlm=next(i for i,w in enumerate(raw['works']) if w['title']=='Commentary on Philemon · 1:25')
assert digests[phlm]=='027317e0f538e64ddc7fc36e6d5bb0658374fc61a444c21a732ff48526c43670'
assert readings['$chapters']['Phlm1:1-25'][0]==85
assert [v for v,t in readings['Phlm1:1-25'][1]]==[f'1:{i}' for i in range(1,26)]
assert [r for r in checked['readings']['Phlm1:1-25'] if r[0]==phlm]==[
    [phlm,'1:25','https://famous37.github.io/bibliia-upckp-android/#read/85/1/24?lang=en']]
assert 'sourceTitle' not in checked['works'][phlm]
assert not outside(checked['works'][phlm]['title'],'1:25')
assert 'Mt18:7-11' not in checked['readings']
new_mt={checked['works'][r[0]]['title']:r[1] for r in checked['readings']['Mt18:1-11']}
assert new_mt=={'Commentary on Matthew · Matthew 18':'18:1–10',
                'Homilies on Matthew · Homily 58':'18:1–3, 18:5–6',
                'Homilies on Matthew · Homily 59':'18:7, 18:10'}
assert [(checked['works'][r[0]]['title'],r[1]) for r in checked['readings']['1Cor15:47-57']]==[
    ('Homilies on 1 Corinthians · Homily 42','15:47, 15:51–53, 15:55, 15:57')]
for src,dst in zip(raw['works'],checked['works']):
    if src['title'] in approved:
        assert dst==dict(src,sourceTitle=src['title'],title=src['title']+' ('+approved[src['title']]['note']+')')
    else:
        assert src==dst
if pack!=raw:
    assert checked==pack
else:
    print('Checking a previous preview in memory')
idx=next(i for i,w in enumerate(raw['works']) if w['title']=='Commentary on Galatians · 5:18')
for change in ('text','edition','title','range','locator','missing'):
    case=deepcopy(raw)
    hashes=digests.copy()
    rows=case['readings']['Gal4:4-7']
    row=next(r for r in rows if r[0]==idx)
    if change=='text':hashes[idx]='0'*64
    if change=='edition':case['works'][idx]['edition']='Other edition'
    if change=='title':case['works'][idx]['title']='Commentary on Galatians · 4:4-5'
    if change=='range':row[1]='4:4–6'
    if change=='locator':row[2]=row[2].replace('/4/3?', '/4/4?')
    if change=='missing':rows.remove(row)
    try:review(case,hashes)
    except ValueError:pass
    else:raise AssertionError('Accepted an unreviewed change to '+change)
    assert all('sourceTitle' not in w for w in case['works'])
print('Jerome verified · 17 excerpts · 23 wider links · 18 readings · 1,717 English links including exact Philemon closing lemma and source-corrected references verified')
