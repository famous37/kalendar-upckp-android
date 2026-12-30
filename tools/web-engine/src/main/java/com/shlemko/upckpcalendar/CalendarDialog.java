package com.shlemko.upckpcalendar;
import android.widget.LinearLayout;
final class CalendarDialog {
    static void read(MainActivity a,String title,LinearLayout rows){a.result=rows;}
    static void message(MainActivity a,String title,String message){a.guidance=message;}
}
