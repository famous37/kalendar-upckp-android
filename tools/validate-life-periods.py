#!/usr/bin/env python3
"""Verify chronology and reviewed article errata against the exact life-link index.
No claim of historical accuracy is inferred from these mechanical checks."""
import json,csv,sys,re
from pathlib import Path
from collections import Counter

def check(root):
    links=json.loads((root/'saint-links.json').read_text())
    editions=json.loads((root/'saint-editions.json').read_text())
    periods=json.loads((root/'saint-periods.json').read_text())
    errata=json.loads((root/'saint-life-errata.json').read_text())
    keys={editions.get(i,i) or i for date in links.values() for v in date.values()
          for _,i in (v if isinstance(v,list) else [[0,v]])}
    assert set(periods)==keys, (keys-set(periods),set(periods)-keys)
    for k,row in periods.items():
        assert len(row)==3 and all(isinstance(x,str) and x.strip() for x in row),k
        assert not re.search(r'[А-Яа-яІіЇїЄєҐґ]',row[1]),k
        assert re.search(r'[А-Яа-яІіЇїЄєҐґ]|[0-9]',row[0]),k
        assert row[2] in ('range','century','death','event','unknown'),k
        assert all(len(x)<=100 for x in row[:2]),k
    for key,correction in errata.items():
        assert key in keys and set(correction)=={'uk','en'},key
        assert len(correction['uk'])==len(correction['en'])>=2,key
        assert all(isinstance(x,str) and x.strip() for lines in correction.values() for x in lines),key
    return len(keys),Counter(v[2] for v in periods.values()),len(errata)

if __name__=='__main__':
    root=Path(sys.argv[1]) if len(sys.argv)>1 else Path(__file__).resolve().parents[1]/'app/src/main/assets'
    print(check(root))
