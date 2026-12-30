"""Reviewed scope for both offline packs, independent of file discovery and UI order."""
from collections import Counter
import re

# All tones have Sunday Matins. Weekday numbers count consecutive days from Monday.
# Each row gives non-canon weekdays, Compline canons, Matins pairs, sections, positions.
TONES = {
    1: (6, 6, 6, 216, 1045),
    2: (6, 6, 6, 216, 1040),
    3: (6, 6, 6, 216, 1032),
    4: (6, 6, 6, 216, 1046),
    5: (6, 4, 0, 102, 457),
    6: (0, 0, 0, 24, 102),
    7: (0, 0, 0, 24, 97),
    8: (0, 0, 0, 24, 96),
}
BILINGUAL_RECORDS = 4113
WEEKDAYS = ('monday','tuesday','wednesday','thursday','friday','saturday')
SUNDAY = ('first_resurrection','cross_resurrection','theotokos')
MATINS = (('penitential','angels'), ('penitential_tuesday','forerunner_tuesday'),
          ('cross_wednesday','theotokos_wednesday'), ('apostles_thursday','nicholas_thursday'),
          ('cross_friday','theotokos_friday'), ('saints_saturday','departed_saturday'))
COMPLINE = tuple('theotokos_supplicatory'+('_'+day if i else '') for i,day in enumerate(WEEKDAYS))


def expected_books():
    result = {}
    for tone,(week,evening,morning,_,_) in TONES.items():
        for key in SUNDAY:
            result[key,tone] = 1
        for keys,count in ((WEEKDAYS,week),(COMPLINE,evening),(MATINS,morning)):
            assert 0 <= count <= 6
            for day,entry in enumerate(keys[:count],2):
                for key in (entry if isinstance(entry,tuple) else (entry,)):
                    result[key,tone] = day
    return result


def verify_shape(pack):
    expected = expected_books()
    assert len(pack) == len(expected)
    assert {(b['key'],b['tone']):b['day'] for b in pack} == expected
    sections,positions = Counter(),Counter()
    for b in pack:
        tone = b['tone']
        sections[tone] += len(b['groups'])
        positions[tone] += sum(len(rows) for _,rows in b['groups'])
    for tone,(_,_,_,groups,total) in TONES.items():
        assert (sections[tone],positions[tone]) == (groups,total), (tone, sections[tone], positions[tone])


def check_translation(row):
    # These are reading translations. Incipits and comparison notes remain in the corpus.
    for lang,required,other in [('uk',r'[А-Яа-яІіЇїЄєҐґ]',r'[A-Za-z]'),
                                ('en',r'[A-Za-z]',r'[А-Яа-яІіЇїЄєҐґ]')]:
        text = row[lang]
        assert isinstance(text,str) and text.strip() == text and re.search(required,text),row['id']
        assert not re.search(other,text),row['id']
        assert not re.search(r'[\x00-\x1f\u00ad\u200b\ufffd]',text),row['id']


def weekday_positions(data):
    # Read the two Matins canons ode by ode, as in the source.
    if 'sections' in data:
        for section in data['sections']:
            yield from section['hymns']
        return
    for group in zip(*(c['odes'] for c in data.get('canons',[data])), strict=True):
        for ode in group:
            yield ode['irmos']
            yield from ode['hymns']
        if data['service']=='compline' and group[0]['ode']==6:
            yield from data['interludes'][0]['hymns']


def check_weekday_positions(data, covered=None):
    # The hymn file spans both sides of the two canon files. Distinct entries
    # can share a translation but must never occupy the same witness line.
    if covered is None:
        covered=set()
    previous = None
    for row in weekday_positions(data):
        line = row['source_line']
        assert type(line) is int and line>0 and row['source_incipit'].strip(), line
        # A single hymn can span two source lines (e.g. Tone 4 Saturday,
        # Vespers, 50–51). Reserve the whole span across all files for this day.
        end = row.get('source_end_line',line)
        assert type(end) is int and line<=end, (line,end)
        if previous:
            assert line>previous.get('source_end_line',previous['source_line']), (data['source_url'],line)
        for n in range(line,end+1):
            locator=(data['source_url'],n)
            assert locator not in covered, locator
            covered.add(locator)
        cue = row.get('rubric')
        assert cue in (None,'if_no_menaion','if_no_menaion_stichera',
                       'repeat_preceding_sticheron','repeat_preceding_sessional_hymn',
                       'same_irmos_as_preceding_canon'), (line,cue)
        # A repeat may itself be inside a conditional set (Tone 4, Friday).
        repeated=('repeat_preceding_sticheron','repeat_preceding_sessional_hymn')
        if 'repeat' in row:
            assert row['repeat'] in repeated and cue not in repeated, line
            assert previous and previous.get('rubric')==cue, line
        if cue in repeated or 'repeat' in row:
            assert previous and row['ref']==previous.get('ref',previous.get('id')), line
            assert row['kind']==previous['kind'], line
            assert row['source_incipit']==previous['source_incipit'], line
        previous = row
