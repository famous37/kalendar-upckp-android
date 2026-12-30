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

# The clickable background must cover the whole host, even on Android 7.
# Keep the icon and padding values aligned with CalendarWidget.render().
expected = {'widget_card', 'widget_icon', 'widget_title', 'widget_date',
            'widget_civil', 'widget_saints'}
for folder, sizes in [('layout', [(26,6), (36,8), (44,10)]),
                      ('layout-v26', [(30,4), (42,6), (60,8)])]:
    for suffix, (icon, padding) in zip(('_compact', '', '_large'), sizes):
        file = res/folder/('widget_calendar'+suffix+'.xml')
        card = ET.parse(file).getroot()
        assert card.tag == 'LinearLayout' and card.get(prefix+'id') == '@+id/widget_card', file
        assert card.get(prefix+'gravity') == 'center_vertical', file
        assert card.get(prefix+'padding') == f'{padding}dp', file
        assert card.get(prefix+'background') == '@drawable/widget_background', file
        nodes = [n for n in card.iter() if n.get(prefix+'id')]
        ids = {n.get(prefix+'id').split('/')[-1]:n for n in nodes}
        assert len(nodes) == len(expected) and set(ids) == expected, file
        for axis in ('layout_width', 'layout_height'):
            assert card.get(prefix+axis) == 'match_parent', file
            assert ids['widget_icon'].get(prefix+axis) == f'{icon}dp', file
        for key in ('widget_date', 'widget_title', 'widget_civil', 'widget_saints'):
            assert ids[key].tag == 'TextView', file
            font = 'sans-serif' if folder == 'layout' else '@font/calendar_serif'
            assert ids[key].get(prefix+'fontFamily') == font, file

# The API 24–25 layer-list is retained. Adaptive definitions must share
# both colour layers and the themed mask, without using the mask as the mark.
colour = ['@drawable/launcher_ground', '@drawable/launcher_mark']
for suffix in ('', '-v26', '-v33'):
    file = res/('mipmap-anydpi'+suffix)/'ic_church_calendar.xml'
    icon = ET.parse(file).getroot()
    assert icon.tag == ('adaptive-icon' if suffix else 'layer-list'), file
    tags = ['background','foreground','monochrome'] if suffix else ['item','item']
    drawables = colour + (['@drawable/launcher_monochrome'] if suffix else [])
    assert [n.tag for n in icon] == tags, file
    assert [n.get(prefix+'drawable') for n in icon] == drawables, file
    for ref in drawables:
        assert (res/(ref[1:]+'.xml')).is_file(), ref
print('Verified 6 widget layouts, full card hit targets and 3 launcher resource variants')
