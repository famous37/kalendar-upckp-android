"""Fail a preview build if a Scripture or patristic file is missing or mismatched."""
import hashlib
import json
import sys
import zipfile
from pathlib import Path
def check(root):
    paths=['saints-starter.json','saint-links.json','saint-lives-uk.json','saint-lives-en.json','saint-editions.json','saint-periods.json','saint-life-errata.json','widget-thoughts.json','daily-thoughts.json','daily-thoughts-rights.md','church-history.json','prayerbook.json','prayerbook-rights.md','prayerbook-translit-uk.json','prayerbook-reading-overrides.json','prayerbook-sections.json']
    import runpy
    runpy.run_path(str(Path(__file__).with_name('validate-life-periods.py')))['check'](root)
    # Include the exact reviewed prayerbook, its licence notice, and its source
    # boundaries in both the pre-build and the future explicitly authorised APK checks.
    project=Path(__file__).resolve().parents[1]
    # The daily patristic share licence is part of the frozen offline corpus.
    # Validate its source manifest, then require exact runtime and notice bytes
    # in every checked source/web directory and (below) in the packaged APK.
    runpy.run_path(str(project/'tools/test-daily-thought-sources.py'))
    for name in ('daily-thoughts.json','daily-thoughts-rights.md'):
        assert (root/name).read_bytes()==(project/'app/src/main/assets'/name).read_bytes(), 'Daily quotation asset mismatch: '+name
    runpy.run_path(str(project/'tools/validate-prayerbook.py'))['validate'](
        root/'prayerbook.json',project/'audit/prayerbook-provenance.json')
    runpy.run_path(str(project/'tools/validate-prayerbook-translit.py'))['validate'](
        root/'prayerbook.json',root/'prayerbook-translit-uk.json',project/'audit/prayerbook-translit-provenance.json')
    runpy.run_path(str(project/'tools/validate-prayerbook-presentation.py'))['validate'](
        root/'prayerbook.json',root/'prayerbook-translit-uk.json',root/'prayerbook-reading-overrides.json')
    runpy.run_path(str(project/'tools/validate-prayerbook-sections.py'))['validate'](
        root/'prayerbook.json',root/'prayerbook-translit-uk.json',
        root/'prayerbook-reading-overrides.json',root/'prayerbook-sections.json')
    assert (root/'prayerbook-sections.json').read_bytes()==(project/'app/src/main/assets/prayerbook-sections.json').read_bytes(), 'Prayerbook sections mismatch'
    assert (root/'prayerbook-reading-overrides.json').read_bytes()==(project/'app/src/main/assets/prayerbook-reading-overrides.json').read_bytes(), 'Prayerbook presentation mismatch'
    assert (root/'prayerbook-rights.md').read_bytes()==(project/'app/src/main/assets/prayerbook-rights.md').read_bytes(), 'Prayerbook rights notice mismatch'
    stories = [json.loads((root/f'saint-lives-{lang}.json').read_bytes()) for lang in ('uk','en')]
    assert stories[0].keys() == stories[1].keys()
    for key, uk in stories[0].items():
        en = stories[1][key]
        assert len(uk) == len(en) and all(s.strip() for s in uk + en), key
    history=json.loads((root/'church-history.json').read_bytes())
    assert len(history)>=14 and all(e['uk'] and e['en'] and e['source']['url'].startswith('https://') for e in history)
    records=json.loads((root/paths[0]).read_bytes())
    assert records and all(s['uk']['name'] and s['en']['name'] and s['sources'] for s in records)
    for lang in ('uk','en'):
        if (root/f'octoechos-{lang}.json').exists():
            raise ValueError('Unexpected legacy Octoechos data in '+str(root))
        groups=json.loads((root/f'psalter-{lang}.json').read_bytes())
        readings=json.loads((root/f'readings-{lang}.json').read_bytes())
        contexts=readings.pop('$chapters')
        assert set(readings)<=set(contexts)
        for key,entry in contexts.items():
            book,title,chapters,gaps,note=entry[:5]
            assert type(book) is int and 0<=book<1000 and title and chapters
            assert all(type(n) is int and 0<n<1000 for n in chapters)
            if key in readings:
                assert not gaps and not note and len(entry)==5
                assert title==readings[key][0]
                assert chapters==list(dict.fromkeys(int(v.split(':')[0]) for v,t in readings[key][1]))
            else:
                assert len(entry) in (6,7,8) and len(entry[5])==len(chapters)
                if len(entry)==6:
                    # Finnish reference can cross a verified omission in the
                    # pinned English LXX/NT edition. The complete available
                    # chapters remain offline; no invented passage.
                    proven={'1Kgs7:51,8:1,3-7,9-11':['7:51'], 'Prov10:31-32,11:1-12':['11:4'],
                            'Dan3:46-88':['3:67–70'], 'Lk17:1-24:3':['17:36'],
                            'Lk17:26-37,18:8':['17:36']}
                    assert lang=='en' and key in proven and gaps==proven[key] and not note
                if len(entry)==8:
                    assert lang=='en' and entry[6] is None and entry[7][0]=='YLT'
                    assert all(v and t for v,t in entry[7][1])
                if len(entry)==7:
                    label,verses=entry[6]
                    assert (book,label) in [(73,'14:19–26'),(46,'4:12–21')]
                    assert len(verses)==(8 if book==73 else 10)
                assert all(rows and all(len(r)==2 and isinstance(r[1],str) for r in rows) for rows in entry[5])
        annotations=json.loads((root/f'patristic-{lang}.json').read_bytes())
        assert len(groups)==20 and [n for group in groups for n,lines in group if lines]==list(range(1,151))
        assert all(len(row)==2 for group in groups for n,lines in group for row in lines)
        assert set(annotations['readings'])<=set(readings)
        assert len(annotations['readings'])>100
        paths.extend(f'{name}-{lang}.json' for name in ('psalter','readings','patristic'))
        for key,entries in annotations['readings'].items():
            for idx,label,link in entries:
                work=annotations['works'][idx]
                assert label and link.startswith('https://') and work['author'] and work['title'] and work['license']
                assert work['asset'].startswith(f'patristic-{lang}/') and '..' not in work['asset']
                paths.append(work['asset'])
        if lang=='en':
            galatians=[w for w in annotations['works'] if w['title']=='Commentary on Galatians · Chapter I.']
            assert galatians
            paragraph=json.loads((root/galatians[0]['asset']).read_bytes())[18]
            assert 'ἀπὸ τοῦ Θεοῦ?' in paragraph and 'Qeou' not in paragraph
        print(lang,len(readings),'references',len(annotations['readings']),'commented')
    digest=hashlib.sha256()
    for name in sorted(set(paths)):
        content=(root/name).read_bytes()
        assert len(content)>2
        digest.update(name.encode()+b'\0'+hashlib.sha256(content).digest())
    print('Shared offline resources',len(set(paths)),digest.hexdigest())
    return set(paths)
if __name__=='__main__':
    root=Path(sys.argv[1])
    paths=check(root)
    if len(sys.argv)>2:
        with zipfile.ZipFile(sys.argv[2]) as apk:
            assert not any(entry.startswith('assets/octoechos-') for entry in apk.namelist())
            for path in paths:
                if apk.read('assets/'+path)!=(root/path).read_bytes():raise ValueError('APK asset mismatch '+path)
        print('APK entries verified')
