#!/usr/bin/env python3
"""Validate the frozen runtime/provenance pair and the editorial audit."""
from collections import Counter
from hashlib import sha256
import json, re, unicodedata, runpy
from pathlib import Path

ROOT=Path(__file__).resolve().parents[1]
runtime=ROOT/'app/src/main/assets/daily-thoughts.json'
provenance=ROOT/'audit/daily-thoughts-provenance.json'
report=json.loads((ROOT/'audit/daily-thoughts-validation.json').read_bytes())
a=json.loads(runtime.read_bytes());p=json.loads(provenance.read_bytes())
assert a['version']==p['version']==1
quotes=a['quotes'];sources=p['quotes']
assert len(quotes)==len(sources)==report['distinct_quotes']>=366
for f in (runtime,provenance):
    expected=report[f.name]
    assert expected['bytes']==f.stat().st_size
    assert expected['sha256']==sha256(f.read_bytes()).hexdigest()
def norm(v):
    return re.sub(r'[^\w]+','',unicodedata.normalize('NFKC',v).casefold())
for field in ('id','uk','en'):
    values=[norm(row[field]) for row in quotes]
    assert len(values)==len(set(values)),field
assert [x['id'] for x in quotes]==[x['id'] for x in sources]
for q,s in zip(quotes,sources):
    assert set(q)=={'id','authorUk','authorEn','workUk','workEn','uk','en','tags'}
    for k in ('authorUk','authorEn','workUk','workEn','uk','en'):
        assert q[k].strip() and not re.search(r'https?://|corpus/edition-',q[k]),(q['id'],k)
    assert q['tags'] and len(q['tags'])==len(set(q['tags']))
    src=s['source']
    assert s['reference'].strip()
    assert all(isinstance(src.get(k),str) and src[k].strip() for k in ('edition','section','rights')),(q['id'],src)
    assert src.get('url','').startswith('https://') or (src.get('repo') and src.get('path') and src.get('sha'))
    if 'sha' in src:assert re.fullmatch(r'[a-f0-9]{40}|[a-f0-9]{64}',src['sha']),(q['id'],src['sha'])
authors=Counter(q['authorEn'] for q in quotes)
periods=a['authorPeriods']
assert set(periods)==set(authors)
for pair in periods.values():
    assert len(pair)==2 and all(isinstance(x,str) and x.strip() and not re.search(r'https?://',x) for x in pair)

themes=Counter(tag for q in quotes for tag in q['tags'])
assert len(authors)>=15
assert themes==report['theme_counts']
for feast in ('nativity','theophany','annunciation','presentation','transfiguration','dormition','cross','resurrection','ascension','pentecost'):
    assert themes[feast]>0,feast
assert len(report['authors'])==len(authors)
assert all(authors[x['en']]==x['count'] for x in report['authors'])
derive=runpy.run_path(str(ROOT/'tools/build-daily-thought-share-attributions.py'))['share_attributions']
expected=derive(a,p)
assert a['shareAttributionCount']==len(expected)
assert a['shareAttributions']==expected
assert report['share_attribution_counts']=={'total':len(expected),**dict(Counter(row['kind'] for row in expected.values()))}
print(f'{len(expected)} exact CC BY-SA export-only attributions; displayed quote fields remain clean.')
print(f'{len(quotes)} unique bilingual quotations, {len(authors)} authors, {len(themes)} verified theme tags; runtime and provenance hashes agree.')
