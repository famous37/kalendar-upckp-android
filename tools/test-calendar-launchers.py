"""Both launcher languages and all widget layouts must survive an upgrade."""
import json
from pathlib import Path
from xml.etree import ElementTree as ET

root = Path(__file__).resolve().parents[1]
main = root / 'app/src/main'
res = main / 'res'
prefix = '{http://schemas.android.com/apk/res/android}'
providers = {m.get(prefix+'resource').split('/')[1]
             for m in ET.parse(main/'AndroidManifest.xml').iter('meta-data')
             if m.get(prefix+'name') == 'android.appwidget.provider'}
assert providers
for folder in ('xml', 'xml-v31'):
    assert providers == {p.stem for p in (res/folder).glob('widget*.xml')}
for name in providers:
    base, modern = [ET.parse(res/f/(name+'.xml')).getroot().attrib
                    for f in ('xml', 'xml-v31')]
    for key in ('targetCellWidth', 'targetCellHeight'):
        assert int(modern.pop(prefix+key)) > 0
    assert modern.pop(prefix+'description').startswith('@string/')
    assert base == modern, name
    for key in ('minWidth', 'minHeight', 'initialLayout', 'resizeMode'):
        assert base[prefix+key]
docs = root/'docs'
cache = (docs/'sw.js').read_text()
variants = []
for locale, filename in [('uk','site.webmanifest'),('en','site-en.webmanifest')]:
    assert '"./'+filename+'"' in cache
    settings = json.loads((docs/filename).read_text())
    assert settings.pop('lang') == locale
    for field in ('name','short_name','description'):
        assert settings.pop(field).strip()
    variants.append(settings)
assert variants[0] == variants[1]
assert variants[0]['id'] == variants[0]['scope'] == variants[0]['start_url'] == './'
print(f'{len(providers)} Android widgets, both API ranges and two PWA languages verified')
