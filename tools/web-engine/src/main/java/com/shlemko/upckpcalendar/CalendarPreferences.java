package com.shlemko.upckpcalendar;
final class CalendarPreferences {
 // Browser display preferences are applied after the canonical rows are generated.
 static boolean showDietaryDetails(MainActivity a,ChurchDate day){return true;}
 static boolean churchFirst(MainActivity a){return true;}
 static String dateLabel(MainActivity a,ChurchDate d,boolean church){
   boolean en=d.locale.getLanguage().equals("en");
   return church?(en?"Church date":"Церковна дата"):(en?"Civil date":"Цивільна дата");
 }
}
