package com.shlemko.upckpcalendar;
import java.util.ArrayList;
import java.util.List;

/** Meeting of the Lord: chapter 48, February 1, 2, 9.
 * Absolute offsets from Pascha; services distinguished from fixed memorial dates.
 * Does not decide local alternatives for the transferred memorial Saturday.
 */
final class MeetingCycle {
    private MeetingCycle(){}
    static int feastDelta(int j,CalendarStyle s){
        int y=s.date(j)[0];
        return s.jdn(y,2,2)-s.pascha(y);
    }
    static int serviceDelta(int f){return f==-48?-49:f;}
    /** Actual service day, which may differ from the fixed memorial date. */
    static boolean serviceDay(int j,CalendarStyle s){
        if(s==CalendarStyle.GREGORIAN)return false;
        int y=s.date(j)[0],p=s.pascha(y),f=s.jdn(y,2,2)-p;
        return j==p+serviceDelta(f);
    }
    /** February 2, Mark chapters: the festal Matins Gospel takes precedence
     * even when the Sunday service is combined with the feast. */
    static boolean festalMatins(int j,CalendarStyle s){return serviceDay(j,s);}
    /** Cheesefare Saturday: feast then ascetic fathers, not the ordinary pair. */
    static boolean feastWithAsceticFathers(int j,CalendarStyle s){
        return serviceDay(j,s)&&j-s.pascha(s.date(j)[0])==-50;
    }
    /** Last service day, including the feast itself when there is no afterfeast. */
    static int endDelta(int f){
        if(f<=-65)return f+7;
        if(f<=-61)return -58;
        if(f<=-57)return -54;
        if(f<=-55)return -52;
        if(f<=-53)return -50;
        return -49;
    }
    static int forefeastDelta(int f){return f==-56?-58:f==-48?Integer.MIN_VALUE:f-1;}
    static boolean cheeseLiturgyException(int f){return f==-53||f==-51;}
    static List<String> notes(int j,CalendarStyle s,boolean en){
        List<String> out=new ArrayList<>();
        if(s==CalendarStyle.GREGORIAN)return out;
        int f=feastDelta(j,s),d=j-s.pascha(s.date(j)[0]);
        if(f>-48)return out;
        int service=serviceDelta(f),end=endDelta(f),pre=forefeastDelta(f);
        if(d==pre)out.add(en?"Forefeast of the Meeting of the Lord.":"Передсвято Стрітення Господнього.");
        if(d==f-1&&f==-56)out.add(en?"The forefeast service was transferred to Friday before Memorial Saturday.":"Службу передсвята перенесено на п’ятницю перед поминальною суботою.");
        if(d==service){
            out.add(en?"Festal service of the Meeting of the Lord.":"Святкова служба Стрітення Господнього.");
            if(f==-48)out.add(en?"Transferred from the first Monday of Lent to Forgiveness Sunday.":"Перенесено з першого понеділка Великого посту на Прощену неділю.");
            if(end==service)out.add(en?"One-day celebration without a separate leave-taking.":"Одноденне святкування без окремого віддання.");
            if(f==-70||f==-63||f==-56||service==-49)
                out.add(en?"Combine the Sunday, Triodion and festal services; Liturgy readings of the day precede those of the feast.":"Поєднуються воскресна служба, Тріодь і Мінея; на літургії спочатку читання дня, потім свята.");
            if(cheeseLiturgyException(f))
                out.add(en?"Liturgy of St John Chrysostom at its usual time, despite the normal aliturgical rule; three prostrations at the end of Vespers, Matins and each Hour.":"Літургія Іоана Золотоустого у звичайний час, попри загальне правило; по три великі поклони наприкінці вечірні, утрені та кожного часу.");
            if(f==-57)out.add(en?"Festal service only; memorial service may be transferred to the preceding Saturday or Meatfare Thursday.":"Лише святкова служба; поминальна служба переноситься на попередню суботу або м’ясопусний четвер.");
            if(f==-50)out.add(en?"Combine the feast with the commemoration of the holy ascetic fathers; festal readings precede those of the fathers.":"Поєднання свята з пам’яттю преподобних отців; читання свята перед читаннями отців.");
        }
        if(f==-48&&d==f)out.add(en?"The festal service was transferred to Forgiveness Sunday; the fixed memorial date remains February 2.":"Святкову службу перенесено на Прощену неділю; нерухома дата пам’яті залишається 2 лютого.");
        if(d>service&&d<end){
            if(d==-57)out.add(en?"Afterfeast hymns omitted today for the memorial service.":"Піснеспіви післясвята сьогодні опускаються заради поминальної служби.");
            else out.add(en?"Afterfeast of the Meeting of the Lord.":"Післясвято Стрітення Господнього.");
        }
        if(d==end&&end>service){
            out.add(en?"Leave-taking of the Meeting of the Lord.":"Віддання Стрітення Господнього.");
            if(d==-54||d==-52)out.add(en?"Combine with the Triodion; ordinary Apostle and Gospel readings of the day.":"Поєднання з Тріоддю; рядові читання Апостола та Євангелія дня.");
            if(d==-50)out.add(en?"Combine with the service of the holy ascetic fathers; readings of the day and fathers.":"Поєднання зі службою преподобних отців; читання дня та отців.");
        }
        if(d==f+7&&end!=d)out.add(en?"The usual February 9 leave-taking date does not apply this year.":"Звичайна дата віддання 9 лютого цього року не застосовується.");
        return out;
    }
}
