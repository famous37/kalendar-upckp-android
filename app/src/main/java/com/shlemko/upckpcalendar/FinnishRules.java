package com.shlemko.upckpcalendar;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import static com.shlemko.upckpcalendar.TypikonRules.FastDegree.*;

/** Source-backed reference for Gregorian Paschalion as observed in Finland.
 * The application's Ukrainian menologion remains unchanged. These are the
 * Finnish published fasting marks and general fasting / marriage guidance,
 * not a claim that its local saints, every service rank or every local
 * dispensation have been incorporated. See audit/FINNISH-RULES.md.
 */
final class FinnishRules {
    private FinnishRules(){}

    // Exact positive daily fasting marks in the published 2027 calendar.
    // Generated from date headings at https://ort.fi/kirkkokalenteri/YYYYMMDD/.
    // Missing marks are never interpreted as a permission to break a fast.
    // BEGIN 2027 MARKS
    private static final int[] OIL_2027={105,108,213,214,220,221,224,227,228,306,307,308,309,311,313,314,325,407,409,414,416,428,430,507,512,514,524,531,607,611,614,621,630,702,801,807,808,809,813,814,818,820,829,901,910,914,1006,1022,1115,1122,1124,1129,1213,1215,1220};
    private static final int[] STRICT_2027={113,115,208,209,210,211,212,215,216,217,218,219,222,223,225,226,301,302,303,304,305,310,312,315,316,317,318,319,322,323,324,326,327,526,528,602,604,609,616,618,623,625,707,709,714,716,721,723,728,730,802,803,804,805,810,811,812,825,827,903,915,917,922,924,929,1008,1013,1015,1020,1027,1029,1103,1105,1110,1112,1117,1119,1126,1201,1203,1208,1210,1217,1221,1222,1223,1224};
    private static final int[] FISH_2027={129,321,421,423,505,525,527,529,530,601,603,605,606,608,610,612,613,615,617,619,620,622,624,626,627,628,806,908,1001,1116,1118,1120,1121,1123,1125,1127,1128,1130,1202,1204,1205,1206,1207,1209,1211,1212,1214,1216,1218,1219};
    private static final int[] CHEESE_2027={201,202,203,204,205,206,207};
    private static final int[] ROE_2027={320};
    private static final int[] OIL_ONLY_2027={};
    // END 2027 MARKS
    private static boolean contains(int[] a,int k){return Arrays.binarySearch(a,k)>=0;}
    private static TypikonRules.FastDegree published(int year,int k,int delta){
        if(year==2024&&k==325)return OIL; // Great Monday: oil (wine not specified).
        if((year==2023||year==2024)&&k==1224)return OIL; // explicit oil, wine not stated
        if(year==2026&&k==1224)return STRICT;
        if(year==2025&&k==325||year==2026&&k==325)return FISH;
        if(year!=2027)return null;
        if(k==127)return SPECIAL; // Wednesday, Chrysostom relics; source lacks a fasting mark
        if(contains(CHEESE_2027,k))return CHEESE;
        if(contains(FISH_2027,k))return FISH;
        if(contains(ROE_2027,k))return ROE;
        if(contains(OIL_2027,k)||contains(OIL_ONLY_2027,k))return OIL;
        if(contains(STRICT_2027,k))return delta==-1?HOLY_SATURDAY:STRICT;
        return null;
    }
    static TypikonRules.FastDegree fastingDegree(int j){
        LiturgicalCalendar.FastContext f=new LiturgicalCalendar.FastContext(j,CalendarStyle.GREGORIAN);
        int year=CalendarMath.fromJulianDayGregorian(j)[0], k=f.key,w=f.weekday,d=f.delta;
        TypikonRules.FastDegree actual=published(year,k,d);
        if(actual!=null)return actual;
        // Under the Gregorian Paschalion, Bright Week is free even when
        // Annunciation falls during it, or on Pascha itself.
        if(f.free||k==106||k==1225)return FREE;
        if(f.cheese)return CHEESE;
        if(f.conflict())return SPECIAL;
        if(k==105||k==829||k==914)return OIL;
        if(k==1224)return SPECIAL; // holiday oil permissions demonstrably differ by year
        if(f.lent){
            if(d==-7)return FISH;
            if(d==-8)return ROE;
            if(k==325){
                if(d==-3)return OIL; // verified combined Holy Thursday in 2027
                if(d>=-6)return SPECIAL; // other Holy Week collisions need local annual rule
                return FISH;
            }
            if(d==-1)return HOLY_SATURDAY;
            if(d==-3)return OIL;
            if(d>=-6)return STRICT;
            if(w>=5)return OIL;
            if(d==-17)return OIL;
            if(k==224||k==309)return d>=-41?OIL:SPECIAL;
            return STRICT;
        }
        if(f.dormition){
            if(k==806)return FISH;
            return w>=5?OIL:STRICT;
        }
        if(f.apostles||f.nativity){
            if(k==624||k==1121||k==628)return FISH; // verified annual/local feasts
            // Exact final Nativity-period dispensation varies; do not
            // presume fish merely because it is a weekend.
            if(f.nativity&&k>=1220)return k==1220||w>=5?OIL:STRICT;
            return w>=5?FISH:w==1||w==3?OIL:STRICT;
        }
        if(w!=2&&w!=4)return FREE;
        if(d==24)return FISH; // Mid-Pentecost, corroborated 2025, 2026, 2027.
        if(k==202||k==624||k==629||k==806||k==815||k==908||k==1001||k==1121)
            return FISH;
        if(d>=7&&d<49)return OIL; // ordinary Wednesdays/Fridays in Paschal season, not fish by default
        return STRICT;
    }
    /** Use this label for Finnish mode. The common enum purpose is filtering
     * and shading; its old Slavonic-only roe and wine text is not suitable.
     */
    static String fastingLabel(int j,boolean en){
        int[] date=CalendarMath.fromJulianDayGregorian(j);
        int y=date[0],k=date[1]*100+date[2];
        TypikonRules.FastDegree degree=fastingDegree(j);
        if(y==2027&&k==127)return en?"Wednesday fast; the official calendar does not specify the degree on this commemoration. Confirm locally.":
            "Піст середи; офіційний календар не уточнює ступеня цього дня пам’яти. Звірте в парафії.";
        if(k==1224&&degree==SPECIAL)return en?"Nativity Eve fast; published Finnish calendars differ in oil allowance. Consult the current year’s rubric.":
            "Піст Різдвяного святвечора; фінські календарі різних років по-різному визначають дозвіл олії. Звірте устав поточного року.";
        if(degree==OIL&&(y==2024&&k==325||(y==2023||y==2024)&&k==1224||y==2027&&contains(OIL_ONLY_2027,k)))
            return en?"Fasting food with oil; wine permission is not specified.":"Пісна їжа з олією; щодо вина джерело не уточнює.";
        if(degree==ROE)return en?"Fasting food with oil, wine and fish roe.":"Пісна їжа з олією, вином та рибною ікрою.";
        if(degree==HOLY_SATURDAY)return en?"Great Saturday: oil-free fast.":"Велика субота: піст без олії.";
        if(degree==STRICT)return en?"Oil-free fasting food (no meat, dairy, eggs or fish).":"Пісна їжа без олії, м’яса, молочних продуктів, яєць та риби.";
        return degree.label(en);
    }
    static List<String> weddingReasons(int j,boolean en){
        LiturgicalCalendar.FastContext f=new LiturgicalCalendar.FastContext(j,CalendarStyle.GREGORIAN);
        List<String> result=new ArrayList<>();
        if(f.lent)result.add(f.holyWeek?(en?"Holy Week":"Страсний тиждень"):(en?"Great Lent":"Великий піст"));
        if(f.delta>=0&&f.delta<=6)result.add(en?"Bright Week":"Світла седмиця");
        if(f.dormition)result.add(en?"Dormition Fast (1–14 August)":"Успенський піст (1–14 серпня)");
        if(f.key>=1225||f.key<=106)result.add(en?"Nativity to Theophany, inclusive":"Від Різдва до Богоявлення включно");
        if(f.key==1224)result.add(en?"Nativity Eve (latter Nativity fast)":"Різдвяний святвечір (кінцева частина Різдвяного посту)");
        return result;
    }
    /** No unsupported exact December cutoff or imported UOC-KP weekly
     * prohibition: reported absence of a general ban does not guarantee
     * that a particular Finnish church is available for the sacrament.
     */
    static String weddingAdvisory(int j,boolean en){
        List<String> reasons=weddingReasons(j,en);
        if(!reasons.isEmpty())return (en?"Marriage is not celebrated: ":"Вінчання не звершується: ")+String.join("; ",reasons);
        LiturgicalCalendar.FastContext f=new LiturgicalCalendar.FastContext(j,CalendarStyle.GREGORIAN);
        if(f.nativity)return en?
            "Finnish general guidance excludes the latter part of the Nativity fast, but does not specify its starting date. Confirm with the priest.":
            "Загальна фінська настанова забороняє вінчання в кінцевій частині Різдвяного посту, але не визначає її початкової дати. Узгодьте зі священником.";
        return en?"No prohibition identified in the general Finnish guidance; the day is agreed with the priest.":
            "Загальна фінська настанова не зазначає заборони цього дня; дату узгоджують зі священником.";
    }

    /** Appointed seasonal liturgy, not a promise that every parish
     * celebrates daily. Exact unusual annual combinations stay annual. */
    static String seasonalLiturgy(int j,boolean en){
        LiturgicalCalendar.FastContext f=new LiturgicalCalendar.FastContext(j,CalendarStyle.GREGORIAN);
        int year=CalendarMath.fromJulianDayGregorian(j)[0],d=f.delta,w=f.weekday,k=f.key;
        String basil=en?"Divine Liturgy of St Basil the Great":"Божественна літургія святителя Василія Великого";
        String chrysostom=en?"Divine Liturgy of St John Chrysostom":"Божественна літургія святителя Іоана Золотоустого";
        String vespers=en?", joined to Vespers":", у поєднанні з вечірнею";
        String presanctified=en?"Liturgy of the Presanctified Gifts":"Літургія Ранішосвячених Дарів";
        String none=en?"No Divine Liturgy is appointed.":"Божественна літургія не призначена.";
        String combined=en?"Special festal combination; consult the annual liturgical instructions.":
            "Особливе поєднання святкових служб; звірте за річним богослужбовим уставом.";
        if(year==2027){
            if(k==101)return basil;
            if(k==105||k==1224)return basil+vespers;
            if(k==106||k==1225)return chrysostom;
        }
        if(d>=0&&d<=6)return k==325?combined:chrysostom;
        if(k==325&&f.lent){
            if(d==-3)return basil+vespers;
            if(d>=-6)return combined;
            if(d==-42||d==-35||d==-28||d==-21||d==-14)return basil;
            if(d==-7||d==-8)return combined;
            if(w==5)return chrysostom;
            return chrysostom+vespers;
        }
        if(d==-3||d==-1)return basil+vespers;
        if(d==-2)return none;
        if(d>=-6&&d<=-4)return presanctified;
        if(d==-7||d==-8)return chrysostom;
        if(d==-42||d==-35||d==-28||d==-21||d==-14)return basil;
        if(d>=-48&&d<=-9){
            if(w>=5)return chrysostom;
            if(w==2||w==4||d==-17)return presanctified;
            if(year==2027&&(k==308||k==309)||year==2026&&k==224)return presanctified;
            if(k==224||k==309)return combined;
            return en?"No ordinary Eucharistic Liturgy on this Lenten weekday; festal Presanctified services may be appointed.":
                "Рядову євхаристійну літургію цього великопосного будня не звершують; за святковим уставом можливі Ранішосвячені Дари.";
        }
        if(f.cheese&&(w==2||w==4))return k==202?combined:none;
        return ""; // no blanket daily service assertion outside verified seasons
    }

    // Finnish A/B Vigiliakirja method and modal patterns are attested, but
    // not every numeric daily row of that table is available to us.
    static PsalterCycle.Schedule psalter(int j,boolean en){
        PsalterCycle.Schedule out=new PsalterCycle.Schedule();
        if(!CalendarMath.supported(j))return out;
        LiturgicalCalendar.FastContext f=new LiturgicalCalendar.FastContext(j,CalendarStyle.GREGORIAN);
        int d=f.delta;
        if(d==-1){
            out.notes.add(en?"Matins: kathisma 17 with the Praises.":"Утреня: 17-та кафизма з похвалами.");
            out.readings.add(new PsalterCycle.Reading(en?"Matins":"Утреня",new int[]{17}));
            return out;
        }
        if(d==-3||d==-2||d>=0&&d<=6){
            out.notes.add(en?"No ordinary kathismas are appointed.":"Рядові кафизми не читають.");
            return out;
        }
        if(d>=-6&&d<=-4){
            out.notes.add(en?"In early Holy Week the Psalter is read once, apart from kathisma 17 at Great Saturday Matins. Confirm the appointed daily readings locally.":
                "На початку Страсного тижня Псалтир прочитується один раз, крім 17-ї кафизми на утрені Великої суботи. Розподіл за богослужбами звірте в парафії.");
            if(d==-4&&f.key==324)
                out.notes.add(en?"The verified combined Annunciation eve rubrics omit the evening kathisma.":"За перевіреним уставом поєднаного навечір’я Благовіщення вечірню кафизму пропускають.");
            return out;
        }
        if(d>=-48&&d<=-8){
            if(d>=-20&&d<=-15)out.notes.add(en?"Fifth week: the adjusted Lenten order reads the Psalter twice weekly, including kathisma 18 twice. Confirm local festal combinations.":
                "П’ятий тиждень: за зміненим великопосним порядком Псалтир прочитується двічі на тиждень, 18-та кафизма також двічі. Звірте місцеві святкові поєднання.");
            else out.notes.add(en?"Lenten order: the Psalter is read twice weekly; kathisma 18 at Vespers five days a week, subject to special feasts.":
                "Великопосний порядок: Псалтир прочитується двічі на тиждень, 18-та кафизма на вечірні п’ять днів на тиждень, з урахуванням особливих свят.");
            return out;
        }
        if(d>=-63&&d<=-49)out.notes.add(en?"Two preparatory weeks: the shorter Vigiliakirja pattern A reads the Psalter once weekly.":
            "Два підготовчі тижні: за коротшим порядком А фінської Всенічної книги Псалтир прочитується один раз на тиждень.");
        else out.notes.add(en?"Ordinary Finnish Vigiliakirja patterns A and B: Psalter once weekly; B adds kathisma 18 at five Vespers. The exact daily division is not verified.":
            "Рядові порядки А і Б фінської Всенічної книги: Псалтир один раз на тиждень; за порядком Б — 18-та кафизма на п’ятьох вечірнях. Точний щоденний розподіл не звірено.");
        return out;
    }
}
