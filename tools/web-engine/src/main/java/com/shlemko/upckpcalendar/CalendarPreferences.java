package com.shlemko.upckpcalendar;
final class CalendarPreferences {
 static boolean churchFirst(MainActivity a){return true;}
 static String dateLabel(MainActivity a,ChurchDate d,boolean church){
   boolean en=d.locale.getLanguage().equals("en");
   return church?(en?"Church date":"Церковна дата"):(en?"Civil date":"Цивільна дата");
 }
}
