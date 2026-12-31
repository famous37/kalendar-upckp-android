#!/usr/bin/env python3
"""Derive export-only attribution from the verified, immutable quote provenance.

Never infer a licence from an author or accidentally expose the project's
private translation paths.  Existing quote rows and date-selection data stay
unchanged.  The public register URL is already in Sources and Licences.
"""
import argparse
from hashlib import sha256
import json
from pathlib import Path
from urllib.parse import urlparse

ROOT=Path(__file__).resolve().parents[1]
RUNTIME=ROOT/'app/src/main/assets/daily-thoughts.json'
PROVENANCE=ROOT/'audit/daily-thoughts-provenance.json'
REPORT=ROOT/'audit/daily-thoughts-validation.json'
REGISTER=ROOT/'app/src/main/assets/source-register.json'
PUBLIC_REGISTER='https://github.com/famous37/kalendar-upckp-android/blob/dev/calendar-next/audit/daily-thoughts-provenance.json'

def share_attributions(runtime,provenance):
    ids=[row['id'] for row in runtime['quotes']]
    assert ids==[row['id'] for row in provenance['quotes']] and len(ids)==len(set(ids))
    out={}
    for row in provenance['quotes']:
        src=row['source']
        if 'CC BY-SA 4.0' not in src['rights']:
            continue
        if row['batch']=='quotes-own.json' and src.get('repo')=='famous37/patrologia-ua':
            kind,url='project',PUBLIC_REGISTER
        elif row['batch']=='quotes-apostolic.json' and src.get('repo')=='OpenGreekAndLatin/First1KGreek':
            kind,url='perseus',src['url']
            assert urlparse(url).netloc=='beta.perseus.tufts.edu'
        elif row['batch']=='quotes-athanasius.json' and src.get('repo')=='OpenGreekAndLatin/First1KGreek':
            kind,url='ogl',src['url']
            assert url.startswith('https://github.com/OpenGreekAndLatin/First1KGreek/')
        else:
            raise ValueError(f'Unreviewed attributed source kind for {row["id"]}')
        edition=src['edition'].strip()
        assert edition and 'corpus/edition-' not in edition and 'https://' not in edition
        assert url.startswith('https://') and 'famous37/patrologia-ua' not in url
        assert row['id'].strip()
        out[row['id']]={'kind':kind,'edition':edition,'url':url}
    return out

def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--write',action='store_true',help='write derived map and refresh runtime-only audit hash')
    args=parser.parse_args()
    runtime=json.loads(RUNTIME.read_bytes())
    provenance=json.loads(PROVENANCE.read_bytes())
    report=json.loads(REPORT.read_bytes())
    register=json.loads(REGISTER.read_bytes())
    assert any(link['url']==PUBLIC_REGISTER for g in register['groups'] if g['id']=='patristic-daily-thoughts' for link in g['links'])
    expected=share_attributions(runtime,provenance)
    assert expected
    if args.write:
        old_report=report[PROVENANCE.name]
        assert old_report['sha256']==sha256(PROVENANCE.read_bytes()).hexdigest()
        assert old_report['bytes']==PROVENANCE.stat().st_size
        runtime['shareAttributionCount']=len(expected)
        runtime['shareAttributions']=expected
        payload=(json.dumps(runtime,ensure_ascii=False,separators=(',',':'))+'\n').encode()
        RUNTIME.write_bytes(payload)
        report[RUNTIME.name]={'bytes':len(payload),'sha256':sha256(payload).hexdigest()}
        report['validation']=report['validation'].replace('no source URLs/private paths in runtime','no source URLs/private paths in displayed quote fields; verified public share attribution only')
        report['share_attribution_counts']={'total':len(expected),**{k:sum(x['kind']==k for x in expected.values()) for k in ('project','perseus','ogl')}}
        REPORT.write_text(json.dumps(report,ensure_ascii=False,indent=2)+'\n')
    assert runtime['shareAttributionCount']==len(expected)
    assert runtime['shareAttributions']==expected
    assert report['share_attribution_counts']=={'total':len(expected),**{k:sum(x['kind']==k for x in expected.values()) for k in ('project','perseus','ogl')}}
    assert report[RUNTIME.name]['sha256']==sha256(RUNTIME.read_bytes()).hexdigest()
    print(f'{len(expected)} exact CC BY-SA 4.0 export attributions ({report["share_attribution_counts"]}); no private paths.')

if __name__=='__main__':
    main()
