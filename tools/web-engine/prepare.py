#!/usr/bin/env python3
"""Copy exact calendar modules from the pinned Android release for a browser build."""
from pathlib import Path
import shutil, sys, re
root=Path(__file__).resolve().parents[2]
android=Path(sys.argv[1])
src=android/'app/src/main/java/com/shlemko/upckpcalendar'
dest=root/'tools/web-engine/src/main/java/com/shlemko/upckpcalendar'
names="""CalendarMath CalendarStyle ChurchDate CalendarData TextCorrections LiturgicalCalendar FeastNames DayAppearance CommemorationUi FeastIcon Menologion2019 SundayCycle LectionaryCycle FixedLectionary TypikonRules MeetingCycle AnnunciationCycle AnnunciationHolyWeek AnnunciationPaschal SaintCoincidences PsalterCycle ServiceRank LiturgicalDetails""".split()
for name in names:
    path=src/(name+'.java')
    assert path.is_file(),path
    shutil.copyfile(path,dest/path.name)
    if name=='ChurchDate':
        target=dest/path.name
        text=target.read_text(encoding='utf8')
        assert 'Locale.forLanguageTag("uk-UA")' in text
        target.write_text(text.replace('Locale.forLanguageTag("uk-UA")', 'new Locale("uk","UA")'),encoding='utf8')
    if name=='LiturgicalDetails':
        target=dest/path.name
        text=target.read_text(encoding='utf8')
        assert 'private static String fastEnglish(' in text
        target.write_text(text.replace('private static String fastEnglish(', 'static String fastEnglish('),encoding='utf8')
# Keep Android print subject selection; omit only bitmap-loading methods.
source=(src/'PrintArtwork.java').read_text(encoding='utf8')
source=source[:source.index('    private static final String[] FORMATS=')]+'}\n'
source=re.sub(r'^import android\.[^\n]+\n','',source,flags=re.M)
(dest/'PrintArtwork.java').write_text(source,encoding='utf8')
assets=android/'app/src/main/assets'
for file in ['calendar.json','calendar_en_2027.json','lectionary_cycle.json','articles/calendar-en.json','articles/calendar-uk.json']:
    out=root/'docs/data'/file
    out.parent.mkdir(parents=True,exist_ok=True)
    shutil.copyfile(assets/file,out)
# Ensure the website build uses the exact reviewed icon inventory and importer.
shutil.copyfile(android/'tools/historical-art.json',root/'tools/historical-art.json')
shutil.copyfile(android/'tools/import-historical-art.py',root/'tools/import-historical-art.py')
print('Prepared',len(names),'Android calendar modules and exact assets.')
