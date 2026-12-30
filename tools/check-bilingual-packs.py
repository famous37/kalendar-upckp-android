"""Fail a preview build if a Scripture or patristic file is missing or mismatched."""
import hashlib
import json
import sys
import zipfile
from pathlib import Path
def check(root):
    paths=['saints-starter.json']
    records=json.loads((root/paths[0]).read_bytes())
    assert records and all(s['uk']['name'] and s['en']['name'] and s['sources'] for s in records)
    for lang in ('uk','en'):
        groups=json.loads((root/f'psalter-{lang}.json').read_bytes())
        readings=json.loads((root/f'readings-{lang}.json').read_bytes())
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
            for path in paths:
                if apk.read('assets/'+path)!=(root/path).read_bytes():raise ValueError('APK asset mismatch '+path)
        print('APK entries verified')
