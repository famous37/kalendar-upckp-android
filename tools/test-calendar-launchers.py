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
    preview=modern.pop(prefix+'previewLayout',None)
    if preview:
        assert (res/(preview[1:]+'.xml')).is_file(),name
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
    # Both languages must offer identical launch targets with localized labels.
    shortcuts = settings['shortcuts']
    labels = {'uk': ['Місяць','Пошук','Молитовник','Вибране'],
              'en': ['Month','Search','Prayer book','Saved']}
    assert [shortcut.pop('name') for shortcut in shortcuts] == labels[locale]
    assert [shortcut['url'] for shortcut in shortcuts] == ['./#month','./#search','./#prayerbook','./#saved']
    variants.append(settings)
assert variants[0] == variants[1]
assert variants[0]['id'] == variants[0]['scope'] == variants[0]['start_url'] == './'
print(f'{len(providers)} Android widgets, both API ranges and two PWA languages verified')

# The clickable background must cover the full host on every API. Default
# dimensions are legacy fallbacks of the responsive DayWidgetLayout tiers.
# The compact tier fits a short row; tall cards put the header and fitted art
# above a full-width body so commemorations do not lose the icon's width.
expected = {'widget_card', 'widget_icon', 'widget_title', 'widget_date',
            'widget_civil', 'widget_saints'}
tiers = (
    ('_compact', 28, 4, 5, 2, 18, 14, 'horizontal', 'center_vertical'),
    ('',         40, 6, 8, 3, 21, 15, 'vertical',   'top'),
    ('_large',   56, 8, 8, 3, 26, 17, 'vertical',   'top'),
)
for folder in ('layout', 'layout-v26'):
    for suffix, icon, padding, gap, body_gap, date_size, body_size, orientation, gravity in tiers:
        file = res/folder/('widget_calendar'+suffix+'.xml')
        card = ET.parse(file).getroot()
        compact = suffix == '_compact'
        assert card.tag == 'LinearLayout' and card.get(prefix+'id') == '@+id/widget_card', file
        assert card.get(prefix+'orientation') == orientation, file
        assert card.get(prefix+'gravity') == gravity, file
        assert card.get(prefix+'padding') == f'{padding}dp', file
        assert card.get(prefix+'background') == '@drawable/widget_background', file
        nodes = [n for n in card.iter() if n.get(prefix+'id')]
        ids = {n.get(prefix+'id').split('/')[-1]:n for n in nodes}
        assert len(nodes) == len(expected) and set(ids) == expected, file
        for axis in ('layout_width', 'layout_height'):
            assert card.get(prefix+axis) == 'match_parent', file
            assert ids['widget_icon'].get(prefix+axis) == f'{icon}dp', file
        art, body = ids['widget_icon'], ids['widget_saints']
        assert art.get(prefix+'scaleType') == 'fitCenter', file
        assert art.get(prefix+'layout_marginEnd' if compact else prefix+'layout_marginStart') == f'{gap}dp', file
        assert art.get(prefix+'importantForAccessibility') == 'no', file
        assert body.get(prefix+'layout_marginTop') == f'{body_gap}dp', file
        assert int(body.get(prefix+'maxLines')) >= 10, file
        # The actual header text column has the remaining width, never
        # overlap with art. Noncompact body is a direct full-width card child.
        header = card if compact else list(card)[0]
        assert header.get(prefix+'orientation') == 'horizontal', file
        if not compact:
            assert header.get(prefix+'layout_width') == 'match_parent', file
            assert body in list(card), file
        children = list(header)
        column = children[1] if compact else children[0]
        assert children[0 if compact else 1] is art, file
        assert column.get(prefix+'orientation') == 'vertical', file
        assert column.get(prefix+'layout_width') == '0dp' and column.get(prefix+'layout_weight') == '1', file
        assert ids['widget_date'] in list(column), file
        for key in ('widget_date', 'widget_title', 'widget_civil', 'widget_saints'):
            node = ids[key]
            assert node.tag == 'TextView', file
            font = '@font/calendar_serif' if folder == 'layout-v26' and key == 'widget_date' else 'sans-serif'
            assert node.get(prefix+'fontFamily') == font, file
            assert node.get(prefix+'layout_width') == 'match_parent', file
            assert node.get(prefix+'layout_height') == 'wrap_content', file
            assert node.get(prefix+'breakStrategy') == 'simple', file
        assert ids['widget_date'].get(prefix+'textSize') == f'{date_size}sp', file
        assert ids['widget_date'].get(prefix+'textStyle') == 'bold', file
        assert body.get(prefix+'textSize') == f'{body_size}sp', file
        for key in ('widget_title', 'widget_civil'):
            assert ids[key].get(prefix+'visibility') == ('gone' if compact else 'visible'), file

# The XML fallbacks above must remain in step with runtime geometry. Actual
# responsive dimensions are tested by DayWidgetLayoutTest over width/height
# combinations; check here that the Android widget uses that same plan.
java = main/'java/com/shlemko/upckpcalendar'
geometry = (java/'DayWidgetLayout.java').read_text()
assert 'padding=compact?4:large?8:6;' in geometry
assert 'gap=compact?5:8;bodyGap=compact?2:3;' in geometry
assert 'fixed=compact?28:large?56:40;' in geometry
renderer = (java/'CalendarWidget.java').read_text()
assert 'WidgetStyle.updateSized(c,manager,id,defaultW,defaultH,' in renderer
assert 'DayWidgetLayout.of(width,height,' in renderer
assert 'views.setViewPadding(R.id.widget_card,pad,pad,pad,pad)' in renderer
assert 'views.setViewLayoutWidth(R.id.widget_icon,plan.icon,' in renderer
assert 'views.setViewLayoutHeight(R.id.widget_icon,plan.icon,' in renderer
assert 'views.setViewVisibility(R.id.widget_icon,art?' in renderer
assert 'views.setTextViewTextSize(R.id.widget_date,' in renderer
assert 'views.setTextViewTextSize(R.id.widget_saints,' in renderer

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

# Devotional quote cards must be one centered visual group, not two views
# separated by a weighted body and a fixed bottom source.
for name,body,source in [('widget_quote','widget_highlight_body','widget_highlight_footer'),
                         ('widget_thought','widget_thought_excerpt','widget_thought_source'),
                         ('widget_thought_title_only','widget_thought_excerpt','widget_thought_source')]:
    card=ET.parse(res/'layout'/(name+'.xml')).getroot()
    assert card.get(prefix+'gravity')=='center_vertical'
    ids={n.get(prefix+'id','').split('/')[-1]:n for n in card.iter()}
    for key in (body,source):
        node=ids[key]
        assert node.get(prefix+'layout_height')=='wrap_content' and prefix+'layout_weight' not in node.attrib
        assert node.get(prefix+'textStyle','normal')!='bold'
    assert ids[source].get(prefix+'layout_marginTop')=='3dp'
for name,kind in [('widget_bible_quote_info','bible'),('widget_next_gospel','gospel'),('widget_thought_info','fathers')]:
    info=ET.parse(res/'xml-v31'/(name+'.xml')).getroot()
    assert int(info.get(prefix+'minWidth')[:-2])<=180
    assert int(info.get(prefix+'minHeight')[:-2])<=104
    assert info.get(prefix+'previewLayout')=='@layout/widget_quote_preview_'+kind
print('Grouped quotation layouts, compact picker defaults and exact preview layouts verified')
