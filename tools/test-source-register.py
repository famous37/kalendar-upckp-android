#!/usr/bin/env python3
"""Check the bilingual offline source index against actual source manifests."""
from pathlib import Path
from urllib.parse import urlsplit,unquote
import json,re
root=Path(__file__).resolve().parents[1]
assets=root/'app/src/main/assets'
register=json.loads((assets/'source-register.json').read_text(encoding='utf-8'))
assert register['version']==1
assert {'calendar','finnish','fasting','lives','scripture','patristic-daily-thoughts','prayerbook'}=={group['id'] for group in register['groups']}
def pair(obj,field):
    assert set(obj[field])=={'uk','en'}
    assert all(isinstance(x,str) and x.strip() for x in obj[field].values()),field
def secure(url):
    value=urlsplit(url)
    assert value.scheme=='https' and value.hostname and not value.username and not value.password and not value.port,url
def verify_link(row):
    pair(row,'label'); secure(row['url'])
    branch='https://github.com/famous37/kalendar-upckp-android/blob/dev/calendar-next/'
    if row['url'].startswith(branch):
        assert (root/unquote(row['url'][len(branch):])).is_file(),row['url']
pair(register,'notice')
links=[]
for group in register['groups']:
    pair(group,'title');pair(group,'text')
    for row in group['links']:verify_link(row);links.append(row['url'])
assert len(set(links))==len(links)
for lang in ('en','uk'):
    article=json.loads((assets/f'articles/calendar-{lang}.json').read_text())
    refs=[row['url'] for section in article['sections'] for block in section['blocks'] if block['kind']=='sources' for row in block['links']]
    assert set(refs)<=set(links),(lang,set(refs)-set(links))
# Event/profile sources moved to the central screen; verify every original citation.
history=json.loads((assets/'church-history.json').read_text())
starters=json.loads((assets/'saints-starter.json').read_text())
history_refs=[e['source'] for e in history if 'source' in e]
profile_refs=[r for saint in starters for r in saint['sources']]
profile_refs.extend(e['source'] for saint in starters for e in saint.get('history',[]) if 'source' in e)
assert history_refs and profile_refs
for ref in history_refs+profile_refs:
    assert ref['title'].strip()
    secure(ref['url'])
for row in register['lifeStages']:verify_link(row)
assert {row['url'].rsplit('/',1)[-1] for row in register['lifeStages']}=={p.name for p in (root/'audit').glob('sources-*.md')}
original=(assets/'print-art-attribution.md').read_text()
expected=[]
for section in re.split(r'^## ',original,flags=re.M)[1:]:
    subject=section.splitlines()[0]
    if not re.fullmatch(r'[a-z_]+',subject): continue
    expected.append((subject,re.findall(r'^- Джерело: (.*)\n  Автор / фотограф: (.*)\n  Ліцензія: (.*)\n  URL ліцензії: (.*)$',section,re.M)))
assert len(expected)==len(register['printArt'])==35
count=0
for actual,(subject,rows) in zip(register['printArt'],expected):
    assert actual['id']==subject
    pair(actual,'title')
    assert len(actual['entries'])==len(rows)
    for entry,(url,author,license,license_url) in zip(actual['entries'],rows):
        assert (entry['url'],entry['artist'],entry['license'])==(url,author,license)
        assert entry['licenseUrl']==('' if license_url=='—' else license_url.replace('http://creativecommons.org/','https://creativecommons.org/'))
        secure(entry['url'])
        if entry['licenseUrl']:secure(entry['licenseUrl'])
        pair(entry,'changes')
        count+=1
assert count==36
worker=(root/'docs/sw.js').read_text()
precache=json.loads(re.search(r'^const PRECACHE = (\[.*\]);$',worker,re.M).group(1))
required={'./source-register.mjs','./prayer-print-data.mjs','./data/source-register.json','./data/print-art-attribution.md',
          './data/fonts/LICENSE.txt','./qr-license.txt','./pdfmake-LICENSE.txt','./pdfkit-LICENSE.txt','./pdfjs-LICENSE.txt','./data/daily-thoughts-rights.md','./data/daily-thoughts.json','./data/prayerbook.json','./data/prayerbook-translit-uk.json','./data/prayerbook-reading-overrides.json','./data/prayerbook-sections.json','./data/prayerbook-rights.md'}
assert required<=set(precache)
prepare=(root/'tools/web-engine/prepare.py').read_text()
for path in ('source-register.json','print-art-attribution.md','fonts/LICENSE.txt','qr-license.txt','daily-thoughts-rights.md','daily-thoughts.json','prayerbook.json','prayerbook-translit-uk.json','prayerbook-reading-overrides.json','prayerbook-sections.json','prayerbook-rights.md'):assert path in prepare
android=(root/'app/src/main/java/com/shlemko/upckpcalendar/InfoPages.java').read_text()
assert 'Editorial review is ongoing' not in android
assert 'Триває редакційна перевірка' not in android
assert android.count('SourceRegister.show(a)')==1
register_ui=(root/'app/src/main/java/com/shlemko/upckpcalendar/SourceRegister.java').read_text()
for token in ('this::articleSources','this::historySources','PatristicReader.showSources(a)','IconViewer.showSourceDetails'):
    assert token in register_ui,token
# Actual link functionality and substantive safeguards remain, unlike edition footers.
native=root/'app/src/main/java/com/shlemko/upckpcalendar'
for name,hidden,retained in (
    ('ScriptureReader.java','Updated Brenton English Septuagint','Open chapter in the Bible online'),
    ('PsalterReader.java','Updated Brenton English Septuagint','Open psalm in the Bible online'),
    ('FastingGuidance.java','Sources: the Orthodox Church in America','Do not skip medicines'),
    ('PatristicReader.java','See the source and edition','Open verse in Bible online')
):
    code=(native/name).read_text()
    assert hidden not in code and retained in code,name

assert (assets/'fonts/LICENSE.txt').read_bytes()==(root/'docs/data/fonts/LICENSE.txt').read_bytes()
assert (assets/'qr-license.txt').read_bytes()==(root/'docs/qr-license.txt').read_bytes()
print(len(links),'source links,',len(register['lifeStages']),'stage registers,',count,'print attribution entries, bilingual and offline coverage validated')
