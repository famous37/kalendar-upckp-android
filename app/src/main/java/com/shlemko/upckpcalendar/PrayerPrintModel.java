package com.shlemko.upckpcalendar;

import android.content.Context;
import java.io.IOException;
import java.util.*;

/** Native model adapter: never use reader language fallback for an export.
 * A source without an explicit sharing grant is not a printable edition. */
final class PrayerPrintModel {
    private PrayerPrintModel(){}
    static final class Unavailable extends IOException{
        Unavailable(String message){super(message);}
    }
    static PrayerPrintPdf.Edition load(Context c,String mode,String prayerId,String sectionId)throws Exception{
        PrayerBookCorpus corpus=PrayerBookCorpus.load(c);
        PrayerBookTranslit translit=null;
        try{translit=PrayerBookTranslit.load(c,corpus);}catch(Exception unavailable){
            if(PrayerBookPresentation.LETTERING.equals(mode))throw new Unavailable("Church Slavonic in Ukrainian lettering is unavailable");
        }
        PrayerBookPresentation presentation=PrayerBookPresentation.load(c,corpus,translit);
        PrayerBookSections sections=PrayerBookSections.load(c,corpus,translit,presentation);
        return build(corpus,translit,presentation,sections,mode,prayerId,sectionId);
    }
    // Source-only tests use the exact parsed audited assets without Android.
    static PrayerPrintPdf.Edition build(PrayerBookCorpus corpus,PrayerBookTranslit translit,
            PrayerBookPresentation presentation,PrayerBookSections sections,
            String mode,String prayerId,String sectionId)throws IOException{
        boolean lettering=PrayerBookPresentation.LETTERING.equals(mode),en="en".equals(mode);
        String sourceLanguage=lettering?"cu":mode;
        if(!PrayerBookCorpus.language(sourceLanguage)||lettering&&translit==null)
            throw new Unavailable("Unavailable prayer language");
        if(prayerId==null)prayerId="";if(sectionId==null)sectionId="";
        if(prayerId.isEmpty()&&!sectionId.isEmpty())throw new Unavailable("Missing prayer identity");
        List<PrayerPrintPdf.Group> groups=new ArrayList<>();
        LinkedHashSet<String> bibliography=new LinkedHashSet<>();
        Set<String> licenses=new LinkedHashSet<>();
        boolean cc=false;
        for(PrayerBookCorpus.Category category:corpus.categories){
            List<PrayerPrintPdf.Entry> entries=new ArrayList<>();
            for(PrayerBookCorpus.Prayer prayer:corpus.prayers){
                if(!category.id.equals(prayer.category)||!prayerId.isEmpty()&&!prayer.id.equals(prayerId))continue;
                PrayerBookCorpus.Variant variant=prayer.in(sourceLanguage);
                // A requested full book may not quietly replace, omit, or
                // synthesize a prayer missing from this language edition.
                if(variant==null)throw new Unavailable("Prayer unavailable in selected language: "+prayer.id);
                if(!variant.source.shareable)throw new Unavailable("Prayer source does not permit export: "+prayer.id);
                PrayerBookPresentation.Reading reading=presentation.reading(prayer.id,mode);
                if(reading==null)throw new Unavailable("Prayer presentation unavailable: "+prayer.id);
                List<PrayerBookSections.Section> original=sections.sections(prayer.id,mode);
                if(original.isEmpty())throw new Unavailable("Prayer sections unavailable: "+prayer.id);
                List<PrayerPrintPdf.Section> selected=new ArrayList<>();
                List<PrayerBookCorpus.Block> actual=new ArrayList<>();
                for(PrayerBookSections.Section section:original){
                    if(!sectionId.isEmpty()&&!section.id.equals(sectionId))continue;
                    List<PrayerPrintPdf.Block> blocks=new ArrayList<>();
                    for(PrayerBookCorpus.Block block:section.blocks){
                        blocks.add(new PrayerPrintPdf.Block(block.type,block.text));actual.add(block);
                    }
                    selected.add(new PrayerPrintPdf.Section(section.id,section.title,blocks));
                }
                if(selected.isEmpty())throw new Unavailable("Selected prayer part unavailable in this language: "+prayer.id);
                if(sectionId.isEmpty()&&!actual.equals(reading.blocks))
                    throw new Unavailable("Prayer section text does not match its verified edition");
                entries.add(new PrayerPrintPdf.Entry(prayer.id,reading.title,selected));
                PrayerBookCorpus.Source source=variant.source;
                bibliography.add(edition(source,en));
                if(!source.license.isEmpty()){
                    if(source.license.contains("CC BY-SA 4.0")&&source.license.contains("5667455")
                            &&source.license.contains("Wikisource contributors"))cc=true;
                    else licenses.add(source.license); // preserve full MIT text verbatim
                }
            }
            if(!entries.isEmpty())groups.add(new PrayerPrintPdf.Group(category.id,category.title(en),entries));
        }
        if(groups.isEmpty())throw new Unavailable("Selected prayer unavailable");
        List<String> credits=new ArrayList<>(bibliography);
        if(lettering)credits.add("Церковнослов’янський текст українськими літерами: транслітерація, не переклад."+
            (cc?" Похідне від CC BY-SA 4.0 джерело зберігає цю ліцензію.":""));
        if(cc){credits.add(PrayerPrintPdf.WIKI_ATTRIBUTION);credits.add(PrayerPrintPdf.CC_LICENSE);}
        credits.addAll(licenses);
        return new PrayerPrintPdf.Edition(mode,en,groups,credits);
    }
    /** The approved historical editions, not an inventory of each prayer's
     * locator. Detailed witnesses, methods and rights remain in the app's
     * source register; exact required digital-transcription licenses follow. */
    private static String edition(PrayerBookCorpus.Source source,boolean en){
        String t=source.title,e=source.edition;
        if(e.contains("1917"))return en?
            "A. Herashchenko. Church Slavonic and Ukrainian Prayer Book. Poltava, 1917.":
            "А. Геращенко. Молитовник церковнослов’янською та українською мовами. Полтава, 1917.";
        if(e.contains("1893"))return en?
            "Prayer Book. Synodal Press, St Petersburg, 1893.":
            "Молитвослов. Синодальна друкарня, Санкт-Петербург, 1893.";
        if(e.contains("1978"))return en?
            "Augmented Psalter. Moscow, 1978. Ponomar digital edition.":
            "Псалтир з послідуванням. Москва, 1978. Цифрове видання Ponomar.";
        if(e.contains("1991"))return en?"Horologion. Moscow, 1991. Ponomar.":"Часослов. Москва, 1991. Ponomar.";
        if(e.contains("1992"))return en?"Pentecostarion. Moscow, 1992. Ponomar.":"Квітна Тріодь. Москва, 1992. Ponomar.";
        if(e.contains("1891"))return "G. V. Shann. Euchology: A Manual of Prayers of the Holy Orthodox Church. Kidderminster, 1891.";
        if(e.contains("1906"))return "I. F. Hapgood. Service Book of the Holy Orthodox-Catholic Apostolic (Greco-Russian) Church. Boston / New York, 1906.";
        if(t.contains("Bibliia-UPCKP"))return "L. C. L. Brenton. Septuagint translation, 1851; Bibliia-UPCKP, updated Psalter, v3.2.0.";
        return t+" · "+e;
    }
}
