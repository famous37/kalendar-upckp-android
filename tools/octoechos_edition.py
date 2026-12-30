"""Reviewed scope for both offline packs, independent of file discovery and UI order."""
from collections import Counter
import re

# All tones have Sunday Matins. Weekday numbers count consecutive days from Monday.
# Each row gives non-canon weekdays, Compline canons, Matins pairs, sections, positions.
TONES = {
    1: (6, 6, 6, 216, 1045),
    2: (6, 6, 6, 216, 1040),
    3: (1, 0, 0, 31, 115),
    4: (0, 0, 0, 24, 93),
    5: (0, 0, 0, 24, 102),
    6: (0, 0, 0, 24, 102),
    7: (0, 0, 0, 24, 97),
    8: (0, 0, 0, 24, 96),
}
BILINGUAL_RECORDS = 2262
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
