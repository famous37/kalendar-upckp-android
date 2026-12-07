package com.shlemko.upckpcalendar;

import java.util.ArrayList;
import java.util.List;

/** Movable and local commemorations attested by the UOC-KP printed 2019
 * menologion (Kyiv, 2018). Civil national remembrance dates stay civil.
 * No Android dependency. Dates are rules, not copied 2019 civil dates. */
final class Menologion2019 {
    private Menologion2019() {}
    private static void add(List<String> out,boolean en,String uk,String english) {out.add(en?english:uk);}
    private static int next(int j,int weekday) {return j+1+Math.floorMod(weekday-j-1,7);}
    private static int previous(int j,int weekday) {return j-1-Math.floorMod(j-1-weekday,7);}
    static int nearestSunday(int j) {return j+3-Math.floorMod(j+3-6,7);}
    static int sixCouncilsSunday(int year,CalendarStyle style){return nearestSunday(style.jdn(year,7,16));}
    static int seventhCouncilSunday(int year,CalendarStyle style){return nearestSunday(style.jdn(year,10,11));}
    static List<String> memorials(int j,CalendarStyle style,boolean en) {
        List<String> out=new ArrayList<>();
        int[] civil=CalendarMath.fromJulianDayGregorian(j), old=style.date(j);
        int y=old[0], md=old[1]*100+old[2], delta=j-style.pascha(civil[0]);
        int nativity=style.jdn(y,12,25);
        if(old[1]==1) nativity=style.jdn(y-1,12,25);
        int joseph=LectionaryCycle.nativityKinsmenDay(nativity);
        if(j==previous(nativity,6)-7) add(out,en,"Неділя святих праотців","Sunday of the Holy Forefathers");
        if(j==previous(nativity,6)) add(out,en,"Неділя святих отців перед Різдвом Христовим","Sunday of the Holy Fathers before the Nativity");
        if(j==LectionaryCycle.nativitySaturday(nativity)) add(out,en,"Субота перед Різдвом Христовим","Saturday before the Nativity");
        if(j==next(nativity,5)) add(out,en,"Субота після Різдва Христового","Saturday after the Nativity");
        if(j==joseph) add(out,en,"Прав. Йосифа Обручника, Давида, царя, і Якова, брата Господнього","Righteous Joseph the Betrothed, King David, and James the Brother of the Lord");
        int theophany=style.jdn(y,1,6);
        if(old[1]==12) theophany=style.jdn(y+1,1,6);
        if(j==previous(theophany,5)) add(out,en,"Субота перед Богоявленням","Saturday before Theophany");
        if(j==previous(theophany,6)) add(out,en,"Неділя перед Богоявленням","Sunday before Theophany");
        if(j==next(theophany,5)) {add(out,en,"Субота після Богоявлення","Saturday after Theophany"); add(out,en,"Прп. Пахомія Кенського (ХVI)","Venerable Pachomius of Kens (16th c.)");}
        if(j==next(theophany,6)) add(out,en,"Неділя після Богоявлення","Sunday after Theophany");
        if(j==next(style.jdn(y,4,23),6)) add(out,en,"Львівської ікони Божої Матері","Lviv Icon of the Mother of God");
        if(j==sixCouncilsSunday(y,style)) add(out,en,"Пам’ять свв. отців шістьох Вселенських соборів","Holy Fathers of the Six Ecumenical Councils");
        if(j==seventhCouncilSunday(y,style)) add(out,en,"Пам’ять святих отців VII Вселенського собору (787)","Holy Fathers of the Seventh Ecumenical Council (787)");
        if(j==previous(style.jdn(y,10,26),5)) add(out,en,"Димитрівська поминальна субота","Demetrius Memorial Saturday");
        if(civil[1]==5 && civil[2]>=25 && Math.floorMod(j,7)==6) add(out,en,"Відновлення Михайлівського Золотоверхого собору в м. Києві (2000)","Restoration of St Michael’s Golden-Domed Cathedral in Kyiv (2000)");
        if(civil[1]==4 && civil[2]==26) add(out,en,"Поминання жертв Чорнобильської аварії","Commemoration of the victims of the Chornobyl disaster");
        if(civil[1]==5 && civil[2]==9) add(out,en,"Поминання спочилих воїнів","Commemoration of departed soldiers");
        if(civil[1]==11 && civil[2]>=22 && civil[2]<=28 && Math.floorMod(j,7)==5) add(out,en,"Поминання всіх, в Україні голодом заморених","Commemoration of the victims of the Holodomor in Ukraine");
        // Historical anniversaries use the Gregorian civil date; a name day
        // follows the fixed ecclesiastical commemoration of righteous Philaret.
        if(civil[1]==6&&civil[2]==11) add(out,en,"День упокоєння Патріарха Мстислава (1993)","Anniversary of the repose of Patriarch Mstyslav (1993)");
        if(civil[1]==7&&civil[2]==14) add(out,en,"День упокоєння Патріарха Володимира (1995)","Anniversary of the repose of Patriarch Volodymyr (1995)");
        if(civil[1]==10&&civil[2]==22) add(out,en,"День інтронізації Патріарха Філарета (1995)","Anniversary of the enthronement of Patriarch Filaret (1995)");
        if(md==1201) add(out,en,"День тезоіменитства Патріарха Філарета","Name day of Patriarch Filaret (historical commemorative date)");
        switch(delta) {
            case -52: add(out,en,"Прп. Шіо Мгвимського (VI, Груз.)","Venerable Shio of Mgvime (6th c., Georgia)"); break;
            case -42: add(out,en,"Кіпрської ікони Божої Матері в с. Стромині","Cyprus Icon of the Mother of God in Stromyn"); break;
            case -35: add(out,en,"Собор усіх преподобних отців Києво-Печерських","Synaxis of All Venerable Fathers of the Kyiv Caves"); break;
            case 2: add(out,en,"Іверської та Шуйської ікон Божої Матері","Iveron and Shuya Icons of the Mother of God"); add(out,en,"Прмчч. отців Давидо-Гареджийських (XVII, Груз.)","Venerable Martyr Fathers of David Gareji (17th c., Georgia)"); break;
            case 3: add(out,en,"Собор преподобних отців, що на горі Синай подвизалися","Synaxis of the Venerable Fathers of Mount Sinai"); add(out,en,"Касперівської ікони Божої Матері","Kasperov Icon of the Mother of God"); break;
            case 5: add(out,en,"Ікони Божої Матері «Живоносне джерело»","Life-Giving Spring Icon of the Mother of God"); break;
            case 14: add(out,en,"Свв. жон-мироносиць: Марії Магдалини, Марії Клеопової, Соломії, Іоанни, Марфи і Марії, Сусанни та інших; праведних Йосифа Аримафейського і Никодима","Holy Myrrh-bearing Women: Mary Magdalene, Mary of Clopas, Salome, Joanna, Martha and Mary, Susanna and others; righteous Joseph of Arimathea and Nicodemus"); add(out,en,"Блгв. Тамари, цариці Грузинської","Right-believing Queen Tamar of Georgia"); break;
            case 21: add(out,en,"Перенесення мощей мч. Авраамія Болгарського (1230)","Translation of the relics of Martyr Abraham of Bulgaria (1230)"); add(out,en,"Прав. Тавифи (I)","Righteous Tabitha (1st c.)"); break;
            case 24: add(out,en,"Моздокської та Дубенсько-Красногорської (XVII) ікон Божої Матері","Mozdok and Dubno-Krasnogorsk (17th c.) Icons of the Mother of God"); break;
            case 42: add(out,en,"Челнської ікони Божої Матері","Cheln Icon of the Mother of God"); break;
            case 45: add(out,en,"Прп. Додо Давидо-Гареджийського (596, Груз.)","Venerable Dodo of David Gareji (596, Georgia)"); break;
            case 46: add(out,en,"Прп. Давида Гареджийського (VI–VII, Груз.)","Venerable David of Gareji (6th–7th c., Georgia)"); break;
            case 50: add(out,en,"Тупічевської та Кіпрської ікон Божої Матері","Tupichev and Cyprus Icons of the Mother of God"); break;
            case 56: add(out,en,"Ікон Божої Матері «Пом’якшення злих сердець» (Семистрільна) та «Нерушима Стіна»","Softener of Evil Hearts and Unbreakable Wall Icons of the Mother of God"); break;
            case 61: add(out,en,"Табинської та Курсько-Корінної ікон Божої Матері","Tabyn and Kursk Root Icons of the Mother of God"); break;
            case 63: add(out,en,"Новомучеників та сповідників, які в Україні та в інших землях у XX ст. за Христа і православну віру постраждали","New Martyrs and Confessors who suffered for Christ and the Orthodox faith in Ukraine and other lands in the 20th century"); add(out,en,"Блгв. Оскольда, першомч. Київського (882), у св. хрещенні Миколая","Right-believing Askold, first martyr of Kyiv (882), baptized Nicholas"); add(out,en,"Всіх преподобних і богоносних отців, що на Святій Горі Афонській просяяли","All Venerable and God-bearing Fathers of Mount Athos"); break;
        }
        return out;
    }
}
