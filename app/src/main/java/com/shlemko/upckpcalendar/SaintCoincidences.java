package com.shlemko.upckpcalendar;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Selected verified Mark-chapter rubrics. Fixed memorials remain unchanged.
 * A plan can contain alternative service days: no local choice is inferred.
 * Source locators and scope: audit/MARK_CHAPTERS.md, stage seven.
 */
final class SaintCoincidences {
    enum Saint {
        HIERARCHS(1,30,"Три святителі","Three Hierarchs"),
        FORERUNNER(2,24,"Знайдення глави Іоана Предтечі","Finding of the head of St John the Baptist"),
        MARTYRS(3,9,"Сорок Севастійських мучеників","Forty Martyrs of Sebaste"),
        GEORGE(4,23,"Великомученик Юрій","Great Martyr George"),
        JOHN(5,8,"Апостол Іоан Богослов","Apostle John the Theologian");
        final int month,day;
        final String uk,en;
        Saint(int m,int d,String u,String e){month=m;day=d;uk=u;en=e;}
        String name(boolean english){return english?en:uk;}
    }
    private SaintCoincidences(){}
    /** Actual possible service offsets, not changes to the menologion. */
    static int[] serviceDays(Saint saint,int f){
        switch(saint){
            case HIERARCHS:
            case FORERUNNER:
                if(f==-57||f==-53||f==-51)return new int[]{f-1};
                if(saint==Saint.FORERUNNER){
                    if(f==-48)return new int[]{-49};
                    if(f>=-47&&f<=-44)return new int[]{-49,-43};
                    if(f==-35)return new int[]{-35,-36};
                }
                break;
            case MARTYRS:
                if(f==-25)return new int[]{-26};
                if(f==-17)return new int[]{-19};
                if(f==-15)return new int[]{-14};
                // First-week transfers follow the Forerunner model in the Menaion.
                if(f==-48)return new int[]{-49};
                if(f>=-47&&f<=-44)return new int[]{-49,-43};
                break;
            case GEORGE:
                if(f>=-2&&f<=0)return new int[]{1};
                break;
            default: break;
        }
        return new int[]{f};
    }
    static boolean contains(int[] values,int n){for(int v:values)if(v==n)return true;return false;}
    static boolean lentenWeekday(int d){
        return d>=-41&&d<=-9&&Math.floorMod(d,7)>=1&&Math.floorMod(d,7)<=5;
    }
    static boolean memorialSaturday(int d){return d==-36||d==-29||d==-22;}
    enum MemorialAppointment { ORDINARY, OMITTED, CONDITIONAL }
    /** The memorial pair is distinct from the ordinary Saturday readings.
     * Use the same replacement condition as the existing Mark-chapter rubrics.
     * If the feast can be served on either of two days, keep both alternatives explicit. */
    static MemorialAppointment memorialAppointment(int j,CalendarStyle style){
        if(style==CalendarStyle.GREGORIAN)return MemorialAppointment.ORDINARY;
        if(LectionaryCycle.meetingOnlyLiturgy(j,style))return MemorialAppointment.OMITTED;
        int p=SundayCycle.nextPascha(j,style),d=j-p;
        if(!memorialSaturday(d))return MemorialAppointment.ORDINARY;
        int y=style.date(j)[0];
        MemorialAppointment result=MemorialAppointment.ORDINARY;
        for(Saint saint:new Saint[]{Saint.FORERUNNER,Saint.MARTYRS}){
            if(!replacesMemorial(saint,d))continue;
            int f=style.jdn(y,saint.month,saint.day)-p;
            int[] days=serviceDays(saint,f);
            if(!contains(days,d))continue;
            if(days.length==1)return MemorialAppointment.OMITTED;
            result=MemorialAppointment.CONDITIONAL;
        }
        return result;
    }
    private static boolean replacesMemorial(Saint saint,int d){
        return memorialSaturday(d)&&(saint==Saint.MARTYRS||saint==Saint.FORERUNNER&&d!=-22);
    }
    static String date(int j,boolean en){
        int[] g=CalendarMath.fromJulianDayGregorian(j);
        return en?String.format(Locale.ROOT,"%04d-%02d-%02d",g[0],g[1],g[2]):String.format(Locale.ROOT,"%02d.%02d.%04d",g[2],g[1],g[0]);
    }
    static List<String> notes(int j,CalendarStyle style,boolean en){
        List<String> out=new ArrayList<>();
        if(style==CalendarStyle.GREGORIAN)return out;
        int y=style.date(j)[0],p=style.pascha(y),d=j-p;
        for(Saint saint:Saint.values()){
            int f=style.jdn(y,saint.month,saint.day)-p;
            int[] days=serviceDays(saint,f);
            if(d!=f&&!contains(days,d))continue;
            boolean different=days.length>1||days[0]!=f;
            List<String> rubrics=rubrics(saint,d,en);
            if(!different&&rubrics.isEmpty())continue;
            out.add(saint.name(en));
            if(days.length>1){
                out.add((en?"Permitted service dates (local choice): ":"Допустимі дати служби (за місцевим уставом): ")+date(p+days[0],en)+" / "+date(p+days[1],en));
                if(d==f&&!contains(days,d))out.add(en?"No festal service on the fixed date in this coincidence.":"При цьому збігу святкова служба в нерухому дату не звершується.");
            }else if(days[0]!=f){
                out.add(d==f?(en?"Service transferred to ":"Службу перенесено на ")+date(p+days[0],en):
                    (en?"Service transferred from ":"Службу перенесено з ")+date(p+f,en));
            }
            if(contains(days,d)){
                if(days.length>1)out.add(en?"The following rubrics apply if this date is selected.":"Наступні приписи застосовуються, якщо обрано цей день.");
                out.addAll(rubrics);
            }
        }
        return out;
    }
    static List<String> rubrics(Saint saint,int d,boolean en){
        List<String> r=new ArrayList<>();
        switch(saint){
            case HIERARCHS:
                if(d==-70||d==-63||d==-56||d==-49)r.add(en?"Combine the Sunday and saint's services with the Triodion.":"Поєднання воскресної служби, Мінеї та Тріоді.");
                break;
            case FORERUNNER:
            case MARTYRS:
                if(d==-43)r.add(en?"Combine with St Theodore the Tyro; Friday Vespers with Presanctified Liturgy and the blessing of kollyva.":"Поєднання зі службою великомученика Феодора Тирона; у п’ятницю вечірня з літургією Ранішеосвячених Дарів та благословенням колива.");
                if(replacesMemorial(saint,d))r.add(en?"Festal service replaces the Triodion memorial service; ordinary Saturday and saint's liturgical readings.":"Святкова служба замінює заупокійну службу Тріоді; на літургії рядові суботні читання та святого.");
                if(lentenWeekday(d)){
                    r.add(en?"Presanctified Liturgy with the saint's Apostle and Gospel; the Typikon also provides an order if it is not celebrated.":"Літургія Ранішеосвячених Дарів з Апостолом і Євангелієм святого; Типікон передбачає також порядок без її звершення.");
                    r.add(en?"At Matins, polyeleos; the fixed service is combined with the Lenten Triodion.":"На утрені полієлей; служба Мінеї поєднується з Постовою Тріоддю.");
                }
                if(d==-42||d==-35||d==-28||(saint==Saint.MARTYRS&&(d==-21||d==-14))){
                    r.add(en?"Sunday Matins Gospel is retained; combine the Sunday, Triodion and saint's services.":"Зберігається воскресне Євангеліє утрені; поєднуються воскресна служба, Тріодь і Мінея.");
                    if(d==-28)r.add(en?"The veneration of the Cross is retained.":"Зберігається поклоніння Хресту.");
                }
                break;
            case GEORGE:
                if(d>=1&&d<=6){
                    r.add(en?"Paschal Vespers with three readings of the saint; no Litia. Matins: polyeleos and Gospel of the saint; canons of Pascha on eight and the martyr on six.":"Пасхальна вечірня з трьома пареміями святого, без литії. Утреня: полієлей і Євангеліє святого; канони Пасхи на вісім, мученика на шість.");
                    r.add(en?"Paschal antiphons; Liturgy readings of the day before the saint.":"Пасхальні антифони; на літургії читання дня перед читаннями святого.");
                }else if(d==7){
                    r.add(en?"Thomas Sunday Matins Gospel: Mt 28:16–20; canons of the feast on eight and the saint on six.":"Євангеліє утрені Фоминої неділі: Мф. 28:16–20; канони свята на вісім, святого на шість.");
                }else if(d==14||d==21||d==28){
                    r.add(en?"Sunday Matins Gospel; canons of Pascha on six, saint on four, Triodion on four. Liturgy: day then saint.":"Воскресне Євангеліє утрені; канони Пасхи на шість, святого на чотири, Тріоді на чотири. Літургія: дня, потім святого.");
                    if(d==28)r.add(en?"The service of Mid-Pentecost is omitted.":"Служба Переполовення опускається.");
                }else if(d==24){
                    r.add(en?"Mid-Pentecost: three readings of the feast and three of the saint; canon proportions 6/4/4; feast then saint at Liturgy.":"Переполовення: три паремії свята і три святого; канони 6/4/4; на літургії спочатку свята, потім святого.");
                }
                break;
            case JOHN:
                if(d==14||d==21||d==28||d==35){
                    r.add(en?"Retain Sunday Matins Gospel; canons of Pascha on six, apostle on four, Triodion on four. Liturgy: day then apostle.":"Зберігається воскресне Євангеліє утрені; канони Пасхи на шість, апостола на чотири, Тріоді на чотири. Літургія: дня, потім апостола.");
                    if(d==28)r.add(en?"The service of Mid-Pentecost is omitted.":"Служба Переполовення опускається.");
                }else if(d==24){
                    r.add(en?"Mid-Pentecost: Matins Gospel of the apostle; canons 4/6/4; Liturgy readings of the feast then apostle.":"Переполовення: Євангеліє утрені апостола; канони 4/6/4; на літургії читання свята, потім апостола.");
                }else if(d==38){
                    r.add(en?"Leave-taking of Pascha: Matins Gospel of the apostle; Liturgy readings of the day then apostle.":"Віддання Пасхи: Євангеліє утрені апостола; на літургії читання дня, потім апостола.");
                }else if(d==39){
                    r.add(en?"Ascension: Matins Gospel of the feast; canons 6/4/4; Liturgy readings of the feast then apostle.":"Вознесіння: Євангеліє утрені свята; канони 6/4/4; на літургії читання свята, потім апостола.");
                }else if(d==42){
                    r.add(en?"Omit the Ascension afterfeast service; combine Sunday, apostle and Fathers. Liturgy readings of the Fathers then apostle.":"Служба післясвята Вознесіння опускається; поєднуються воскресна служба, апостола й отців. На літургії читання отців, потім апостола.");
                }
                break;
        }
        return r;
    }
}
