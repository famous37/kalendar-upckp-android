"""Bind a development worker's required files to the tested web build."""
import hashlib, json, os, re, base64, sys
from pathlib import Path

root=Path(sys.argv[1]).resolve()
worker=root/'sw.js'
revision=os.environ['DEPLOY_REVISION']
assert re.fullmatch('[0-9a-f]{40}',revision)
src=worker.read_text(encoding='utf8')
assert src.count('__DEPLOY_REVISION__')==src.count('const INTEGRITY = {};')==1
paths=json.loads(re.search(r'^const PRECACHE = (\[.*\]);$',src,re.M).group(1))
assert len(set(paths))==len(paths)
assert {'./index.html','./android-engine.mjs','./calendar.mjs','./prayer-print-data.mjs',
        './data/prayerbook.json','./data/prayerbook-translit-uk.json',
        './data/prayerbook-reading-overrides.json','./data/prayerbook-sections.json',
        './data/prayerbook-rights.md'}<=set(paths)
for lang in ('uk','en'):
    for name in ('psalter','readings','patristic'):
        assert './data/'+name+'-'+lang+'.json' in paths
assert not any('octoechos' in path for path in paths)
manifest={}
for path in paths:
    file=(root/path).resolve()
    assert file.is_relative_to(root) and file.is_file() and file.stat().st_size>0, path
    digest=hashlib.sha256(file.read_bytes()).digest()
    manifest[path]='sha256-'+base64.b64encode(digest).decode('ascii')
src=src.replace('__DEPLOY_REVISION__',revision[:12]).replace('const INTEGRITY = {};',
    'const INTEGRITY = '+json.dumps(manifest,sort_keys=True,separators=(',',':'))+';')
worker.write_text(src,encoding='utf8')
print('Pinned',len(paths),'required web files at',revision[:12])
