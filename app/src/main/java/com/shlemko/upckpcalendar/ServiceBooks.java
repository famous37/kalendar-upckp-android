package com.shlemko.upckpcalendar;

import java.util.ArrayList;
import java.util.List;

/** Read-only public book indexes. Never derive a service appointment from a link. */
final class ServiceBooks {
    private static final String UK="https://parafia.org.ua/biblioteka/bohosluzhbovi-knyzhky/";
    private static final String EN="https://www.st-sergius.org/services";
    static int suggestedTone(int j,CalendarStyle style){
        return CalendarMath.supported(j)&&HymnCycle.ordinaryMatinsProkeimenon(j,style)?SundayCycle.tone(j,style):0;
    }
    static String title(boolean en){return en?"Liturgical books online":"Богослужбові книги онлайн";}
    static String note(boolean en){
        return en?"All-Saints and the Orthodox Church in America publish separate English editions. Check the date, calendar style and local order before use.":
            "Видання УПЦ КП на сайті «Наша Парафія». Дату, стиль і порядок поєднання служб звірте з приписами своєї парафії.";
    }
    static final class Book {
        final String name,url;
        Book(String name,String url){this.name=name;this.url=url;}
    }
    private static Book book(boolean en,String name,String uk,String part,int index){
        return new Book(en?name:uk,en?EN+index+".html":UK+part+"/");
    }
    static List<Book> list(int j,CalendarStyle style,boolean en){
        List<Book> result=new ArrayList<>();
        if(!CalendarMath.supported(j))return result;
        Book triodion=book(en,"Lenten Triodion","Тріодь Постова","triod-postova",6);
        Book paschal=book(en,"Pentecostarion","Тріодь Квітна","triod-kvitna",5);
        int year=CalendarMath.fromJulianDayGregorian(j)[0],delta=j-style.pascha(year);
        // Sort the book shelf only. Do not apply the Eastern cycle to Gregorian mode.
        if(style!=CalendarStyle.GREGORIAN){
            if(delta>=-70&&delta<0)result.add(triodion);
            if(delta>=0&&delta<=56)result.add(paschal);
        }
        result.add(book(en,"Octoechos","Октоїх","oktojih",2));
        result.add(book(en,"Menaion","Мінея святкова · I","mineya-svyatkova-chastyna-1",4));
        if(!en)result.add(new Book("Мінея святкова · II",UK+"mineya-svyatkova-chastyna-2/"));
        result.add(book(en,"General Menaion","Воскресний Октоїх і Загальна Мінея","voskresnyj-oktojih-i-zahalna-mineya",3));
        if(!result.contains(triodion))result.add(triodion);
        if(!result.contains(paschal))result.add(paschal);
        result.add(en?new Book("Service texts · Orthodox Church in America","https://www.oca.org/liturgics/service-texts"):
            new Book("Служебник · 2012",UK+"sluzhebnyk-2/"));
        return result;
    }
    private ServiceBooks(){}
}
