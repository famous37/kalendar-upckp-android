"""Compare the distributed locale pairs, including interpolation parameters."""
from pathlib import Path
from collections import Counter
from xml.etree import ElementTree as xml
import re

res = Path(__file__).resolve().parents[1] / 'app/src/main/res'
def collect(folder):
    strings = {}
    for file in sorted((res/folder).glob('*.xml')):
        for node in xml.parse(file).getroot():
            if node.tag not in ('string','string-array','plurals') or node.get('translatable') == 'false':
                continue
            key = node.attrib['name']
            assert key not in strings, (folder,key)
            rows = [node] if node.tag=='string' else list(node)
            text = [(row.get('quantity'),''.join(row.itertext()).strip()) for row in rows]
            assert text and all(t for _,t in text), (folder,key)
            strings[key] = (node.tag,text)
    return strings

def signature(resource):
    kind, lines = resource
    return kind, [(key,Counter(re.findall(r'%(?:\d+\$)?[-+# 0,(]*\d*(?:\.\d+)?[a-zA-Z%]',text)))
                  for key,text in lines]

default,en = collect('values'),collect('values-en')
overrides = collect('values-uk')
assert overrides.keys() <= default.keys()
uk = default | overrides
assert uk and uk.keys()==en.keys(), sorted(uk.keys()^en.keys())
for name in uk:
    assert signature(uk[name])==signature(en[name]),name

# The system launcher uses Ukrainian for uk and ru. The latter is a fallback,
# not a third interface language. App-specific locale selection stays bilingual.
assert collect('values-ru')==overrides
for key in ('launcher_name','launcher_personal'):
    assert default[key]==en[key] and uk[key]!=en[key], key
    assert 'Церковний календар' in uk[key][1][0][1]
locales = {entry.get('{http://schemas.android.com/apk/res/android}name')
           for entry in xml.parse(res/'xml/locales.xml').getroot()}
assert locales=={'uk','en'}
print(f'{len(uk)} paired Android resources, format arguments and launcher fallbacks verified')
