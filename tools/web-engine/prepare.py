#!/usr/bin/env python3
"""Copy exact calendar modules from the pinned Android release for a browser build."""
from pathlib import Path
import shutil, sys, re
root=Path(__file__).resolve().parents[2]
android=Path(sys.argv[1])
src=android/'app/src/main/java/com/shlemko/upckpcalendar'
dest=root/'tools/web-engine/src/main/java/com/shlemko/upckpcalendar'
names="""CalendarMath CalendarStyle ChurchDate CalendarData TextCorrections LiturgicalCalendar FeastNames DayAppearance CommemorationUi FeastIcon Menologion2019 SundayCycle LectionaryCycle WinterReferenceReadings FinnishReadings GregorianReferenceReadings FinnishRules FixedLectionary TypikonRules FastingGuidance MeetingCycle AnnunciationCycle AnnunciationHolyWeek AnnunciationPaschal SaintCoincidences PsalterCycle ServiceRank SearchFacets LiturgicalDetails ReadingsPresentation Highlights BibleQuoteCycle BibleQuoteTexts ServiceTexts ServicePlan ServiceBooks RubricGuide CalendarLink ParishDates HymnCycle HymnAccents CommonMenaion MenaionHymns KatavasiaCycle LiturgyChants SundayStichera""".split()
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
        assert 'static String fastEnglish(' in text
        target.write_text(text.replace('private static String fastEnglish(', 'static String fastEnglish('),encoding='utf8')
# Keep Android print subject selection; omit only bitmap-loading methods.
source=(src/'PrintArtwork.java').read_text(encoding='utf8')
source=source[:source.index('    private static final String[] FORMATS=')]+'}\n'
source=re.sub(r'^import android\.[^\n]+\n','',source,flags=re.M)
(dest/'PrintArtwork.java').write_text(source,encoding='utf8')
assets=android/'app/src/main/assets'
for file in ['church-history.json','widget-thoughts.json','daily-thoughts.json','daily-thoughts-rights.md','prayerbook.json','prayerbook-translit-uk.json','prayerbook-reading-overrides.json','prayerbook-sections.json','prayerbook-rights.md','saints-starter.json','saint-links.json','saint-lives-uk.json','saint-lives-en.json','saint-editions.json','saint-periods.json','saint-life-errata.json','calendar.json','calendar_en_2027.json','lectionary_cycle.json','articles/calendar-en.json','articles/calendar-uk.json','source-register.json','print-art-attribution.md','fonts/LICENSE.txt']:
    out=root/'docs/data'/file
    out.parent.mkdir(parents=True,exist_ok=True)
    shutil.copyfile(assets/file,out)
shutil.copyfile(assets/'qr-license.txt',root/'docs/qr-license.txt')
# Ensure the website build uses the exact reviewed icon inventory and importer.
shutil.copyfile(android/'tools/historical-art.json',root/'tools/historical-art.json')
shutil.copyfile(android/'tools/import-historical-art.py',root/'tools/import-historical-art.py')
print('Prepared',len(names),'Android calendar modules and exact assets.')

# Compile the release compositor itself. Only platform graphics, thread
# cancellation and bitmap IO belong to the browser backend.
shutil.copyfile(src/'PrintCredits.java',dest/'PrintCredits.java')
shutil.copyfile(src/'PdfBookNavigation.java',dest/'PdfBookNavigation.java')
feasts=(src/'FeastCalculator.java').read_text().split('    static void show(')[0]
(dest/'FeastCalculator.java').write_text(feasts.replace('import android.view.Gravity;','')+'}\n')
pdf=(src/'CalendarPrintPdf.java').read_text()
pdf=re.sub(r'import android.graphics\.\*;.*?import android.text.TextPaint;',
           'import static com.shlemko.upckpcalendar.WebGraphics.*;',pdf,flags=re.S)
pdf=pdf.replace('if(Thread.currentThread().isInterrupted())throw new java.util.concurrent.CancellationException("Print preview cancelled");','')
pdf=pdf.replace('PrintArtwork.available(ctx,id)','WebGraphics.available(id)')
pdf=pdf.replace('android.util.Log.i(', 'WebGraphics.log(')
pdf=pdf[:pdf.index('        Bitmap source=')]+"""
        float scale=Math.min((width-8)/imageWidth(id),(height-8)/imageHeight(id));
        float bw=imageWidth(id)*scale,bh=imageHeight(id)*scale;
        float l=x+(width-bw)/2,t=top+(height-bh)/2;
        fill(l-3,t-3,l+bw+3,t+bh+3,gold);
        fill(l-1,t-1,l+bw+1,t+bh+1,o.color?0xfffaf6ec:Color.WHITE);
        WebGraphics.imageAt(id,l,t,bw,bh);
        used.add(id);
        return new RectF(l,t,l+bw,t+bh);
    }
    static String subjects(Context ctx,CalendarData data,Options options){
        CalendarPrintPdf p=new CalendarPrintPdf(ctx,data,options);
        if(!options.art)return "";
        if(options.month==0){
            String id=p.paschaArtwork();
            if(id!=null)p.used.add(id);
        }
        if(options.month!=0||options.mode==FLIP)
            for(int m=options.first();m<=options.last();m++){
                String id=p.monthArt(m);
                if(id!=null)p.used.add(id);
            }
        return String.join(",",p.used);
    }
""" +pdf[pdf.index('    private void grid('):]
(dest/'CalendarPrintPdf.java').write_text(pdf)

# Same prayerbook compositor, using the platform PDFKit graphics surface.
prayer=(src/'PrayerPrintPdf.java').read_text(encoding='utf8')
prayer=re.sub(r'import android.graphics\.\*;.*?import android.text.TextPaint;',
              'import static com.shlemko.upckpcalendar.WebGraphics.*;',prayer,flags=re.S)
prayer=prayer.replace('if(Thread.currentThread().isInterrupted())throw new java.util.concurrent.CancellationException("Print preview cancelled");','')
(dest/'PrayerPrintPdf.java').write_text(prayer,encoding='utf8')
