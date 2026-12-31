package com.shlemko.upckpcalendar;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Selected verified Mark-chapter rubrics. Fixed memorials remain unchanged.
 * A plan can contain alternative service days: no local choice is inferred.
 * Source locators and scope: audit/MARK_CHAPTERS.md, stages seven and eight.
 */
final class SaintCoincidences {
    enum Saint {
        HIERARCHS(1,30,"Три святителі","Three Hierarchs"),
        FORERUNNER(2,24,"Знайдення глави Іоана Предтечі","Finding of the head of St John the Baptist"),
        MARTYRS(3,9,"Сорок Севастійських мучеників","Forty Martyrs of Sebaste"),
        GEORGE(4,23,"Великомученик Юрій","Great Martyr George"),
        JOHN(5,8,"Апостол Іоан Богослов","Apostle John the Theologian"),
        CONSTANTINE_HELEN(5,21,"Рівноапостольні Константин і Єлена","Saints Constantine and Helen, Equal to the Apostles"),
        THIRD_FINDING(5,25,"Третє знайдення глави Іоана Предтечі","Third Finding of the Head of St John the Baptist");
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
            case THIRD_FINDING:
                // Typikon, 25 May, notes 2–3 and Mark chapter 2. The first
                // Mark chapter concerns the leave-takings, not a transfer.
                if(f==48||f==49)return new int[]{46};
                if(f==50)return new int[]{51}; // Tuesday Matins, see FixedLectionary.conditional
                if(f==56)return new int[]{54};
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
        // Typikon, March 25–26: on the third/fourth Lenten Saturday
        // Annunciation replaces all Eucharistic readings; its leave-taking
        // combines the ordinary pair with that of the feast, not the memorial.
        int key=LectionaryCycle.fixedKey(j,style);
        if((d==-29||d==-22)&&(key==325||key==326))return MemorialAppointment.OMITTED;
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
        int[] fixed=style.date(j);
        int y=fixed[0],p=style.pascha(y),d=j-p;
        int key=fixed[1]*100+fixed[2];
        if(TypikonRules.markChapter(key,d)==TypikonRules.MarkChapter.THEOPHANY_LEAVETAKING){
            out.add(en?"Leave-taking of Theophany · Typikon, 14 January":"Віддання Богоявлення · Типікон, 14 січня");
            out.add(d==-70?(en?
                "Sunday of the Publican and the Pharisee. At Matins, the Sunday Gospel. Canons of the Resurrection on four, the Triodion on four and both festal canons on six in all.":
                "Неділя про митаря і фарисея. На утрені воскресне Євангеліє. Канон воскресний на чотири, Тріоді на чотири, обидва канони свята разом на шість."):
                (en?"On a Sunday before the Triodion, the Sunday Gospel at Matins. Canons of the Resurrection on four, the Theotokos on two and both festal canons on eight in all.":
                "У неділю перед початком Тріоді на утрені воскресне Євангеліє. Канон воскресний на чотири, Богородиці на два, обидва канони свята разом на вісім."));
            out.add(en?"At the Liturgy, the Sunday Epistle and Gospel.":"На літургії недільні Апостол і Євангеліє.");
        }
        // These are dated UOC-KP examples of applying the 25 May model.
        // They never create a new service date or override a Sunday rubric.
        if((key==114||key==921)&&d%7!=0){
            out.add(en?"UOC-KP calendar, 2018 · Example of the 25 May Mark chapter":"Календар УПЦ КП на 2018 рік · Приклад застосування Маркової глави 25 травня");
            out.add(key==114?(en?
                "For the leave-taking of Theophany the calendar advised moving St Nina’s service to another day. Where it was kept on the same day, the two services were combined.":
                "На віддання Богоявлення календар радив перенести службу рівноапостольної Ніни на інший день. Там, де її служили того самого дня, служби поєднували."):
                (en?"For the leave-taking of the Exaltation of the Cross the calendar described how to combine the feast with the finding of the relics of St Demetrius of Rostov.":
                "На віддання Воздвиження Хреста календар подавав порядок поєднання свята зі службою знайдення мощей святителя Димитрія Ростовського."));
            String proper=key==114?"рівноапостольної Ніни":"святителя Димитрія";
            out.add(en?"In this example, six festal stichera and four of the saint at Vespers. At Matins, the polyeleos and the saint’s Gospel. Confirm this year’s arrangement locally.":
                "У цьому прикладі на вечірні шість стихир свята і чотири "+proper+". На утрені полієлей і Євангеліє "+proper+". Порядок на цей рік звірте в парафії.");
        }
        for(Saint saint:Saint.values()){
            int f=style.jdn(y,saint.month,saint.day)-p;
            int[] days=serviceDays(saint,f);
            if(d!=f&&!contains(days,d))continue;
            boolean different=days.length>1||days[0]!=f;
            List<String> rubrics=rubrics(saint,d,en);
            if(!different&&rubrics.isEmpty())continue;
            out.add(saint.name(en));
            if(saint==Saint.THIRD_FINDING&&different){
                out.add(thirdFindingTransfer(f,en));
                out.add((en?"Fixed commemoration · ":"Нерухома пам’ять · ")+date(p+f,en)+
                        (f==50?(en?" · Tuesday Matins · ":" · утреня у вівторок · "):
                        (en?" · Service according to the Typikon · ":" · служба за Типіконом · "))+date(p+days[0],en)+
                        (en?" (civil dates)":" (цивільні дати)"));
            }else if(days.length>1){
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
    private static String thirdFindingTransfer(int f,boolean en){
        switch(f){
            case 48: return en?"The Saturday of Souls before Pentecost retains its memorial service. The Forerunner’s service moves to the preceding Thursday.":
                "У Троїцьку суботу зберігається заупокійна служба. Службу Предтечі переносять на попередній четвер.";
            case 49: return en?"When the commemoration falls on Pentecost, the Forerunner’s service moves to the preceding Thursday.":
                "Коли пам’ять припадає на П’ятдесятницю, службу Предтечі переносять на попередній четвер.";
            case 50: return en?"On Monday of the Holy Spirit the Typikon directs that the Forerunner be commemorated at Tuesday Matins with the feast. Confirm the Liturgy readings locally.":
                "При збігу з Днем Святого Духа Типікон приписує співати службу Предтечі на утрені вівторка разом зі святковою. Читання літургії звірте в парафії.";
            case 56: return en?"When the commemoration falls on All Saints’ Sunday, the Forerunner’s service moves to the preceding Friday.":
                "Коли пам’ять припадає на неділю Всіх святих, службу Предтечі переносять на попередню п’ятницю.";
            default: throw new IllegalArgumentException("Unknown Third Finding transfer");
        }
    }
    static List<String> rubrics(Saint saint,int d,boolean en){
        List<String> r=new ArrayList<>();
        switch(saint){
            case HIERARCHS:
                if(d==-70||d==-63||d==-56){
                    r.add(d==-56?(en?"Meatfare Sunday. At Great Vespers, three stichera of the Resurrection, four of the Triodion and three of the Hierarchs.":
                        "Неділя м’ясопусна. На великій вечірні три воскресні стихири, чотири Тріоді та три святителів."):
                        (en?"At Great Vespers, three stichera of the Resurrection, three of the Triodion and four of the Hierarchs.":
                        "На великій вечірні три воскресні стихири, три Тріоді та чотири святителів."));
                    r.add(en?"At Matins, the polyeleos of the Hierarchs and the Sunday Gospel. At the Liturgy, the readings of the day followed by those of the Hierarchs.":
                        "На утрені полієлей святителів і воскресне Євангеліє. На літургії спершу читання дня, потім святителів.");
                }
                break;
            case FORERUNNER:
            case MARTYRS:
                if(saint==Saint.FORERUNNER&&(d==-56||d==-49)){
                    r.add(d==-56?(en?"Meatfare Sunday. Canons of the Resurrection on four, the Triodion on six and the Forerunner on four.":
                        "Неділя м’ясопусна. Канон воскресний на чотири, Тріоді на шість, Предтечі на чотири."):
                        (en?"Cheesefare Sunday. Canons of the Resurrection on four, the Theotokos on two, the Triodion on four and the Forerunner on four.":
                        "Неділя сиропусна. Канон воскресний на чотири, Богородиці на два, Тріоді на чотири, Предтечі на чотири."));
                    r.add(en?"At Matins, the Sunday Gospel. At the Liturgy, the readings of the day followed by those of the Forerunner.":
                        "На утрені воскресне Євангеліє. На літургії спершу читання дня, потім Предтечі.");
                }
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
            case CONSTANTINE_HELEN:
                if(d==39||d==42){
                    r.add(en?"The entry for 21 May refers to the order for St John the Theologian on 8 May. This applies to the saints, not to the icon commemorated on the same date.":
                        "Під 21 травня Типікон відсилає до порядку служби Іоана Богослова 8 травня. Ця вказівка стосується рівноапостольних. Пам’ять ікони того ж дня розглядають окремо.");
                    if(d==39)r.add(en?"Ascension. At Matins, the Gospel of the feast. The first festal canon is sung on six, the saints’ canon on four and the second festal canon on four. At the Liturgy, the feast precedes the saints.":
                        "Вознесіння. На утрені Євангеліє свята. Перший канон свята на шість, рівноапостольних на чотири, другий канон свята на чотири. На літургії спершу читання свята, потім рівноапостольних.");
                    else r.add(fathersSunday(saint,en));
                }
                break;
            case THIRD_FINDING:
                if(d==39){
                    r.add(en?"Ascension. The 25 May entry gives no specific order for this coincidence. Confirm the Forerunner’s service date and readings locally.":
                        "Вознесіння. Під 25 травня немає окремої вказівки для такого збігу. Дату служби й читання Предтечі звірте в парафії.");
                }else if(d==42){
                    r.add(en?"At Great Vespers, three stichera of the Resurrection, three of the Forerunner and four of the Fathers. Readings of the Fathers precede those of the Forerunner.":
                        "На великій вечірні три воскресні стихири, три Предтечі та чотири отців. Спершу паремії отців, потім Предтечі.");
                    r.add(fathersSunday(saint,en));
                }else if(d==47||d==55){
                    r.add(d==47?(en?"Leave-taking of the Ascension on Friday.":"Віддання Вознесіння у п’ятницю."):
                        (en?"Leave-taking of Pentecost on Saturday.":"Віддання П’ятдесятниці в суботу."));
                    r.add(en?"Combine the services. At Vespers, three readings of the Forerunner. At Matins, the polyeleos and the Forerunner’s Gospel. At the Liturgy, the readings of the day followed by those of the Forerunner.":
                        "Служби поєднуються. На вечірні три паремії Предтечі. На утрені полієлей і Євангеліє Предтечі. На літургії спершу читання дня, потім Предтечі.");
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
                    r.add(fathersSunday(saint,en));
                }
                break;
        }
        return r;
    }
    /** 8 May is the explicit model for both 21 and 25 May on the Sunday of the Fathers. */
    private static String fathersSunday(Saint saint,boolean en){
        String who=saint==Saint.JOHN?(en?"the apostle":"апостола"):
                saint==Saint.THIRD_FINDING?(en?"the Forerunner":"Предтечі"):(en?"the saints":"рівноапостольних");
        return en?"Sunday of the Fathers. Omit the service of the Ascension afterfeast. At Matins, the Sunday Gospel. At the Liturgy, the readings of the Fathers followed by those of "+who+".":
                "Неділя святих отців. Службу післясвята Вознесіння опускають. На утрені воскресне Євангеліє. На літургії спершу читання отців, потім "+who+".";
    }
}
