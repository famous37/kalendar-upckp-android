package com.shlemko.upckpcalendar;

import java.util.List;
import java.util.ArrayList;
import java.util.Locale;
import android.content.Context;

/** Public text only. Keep home-screen summaries independent of the prayer list. */
final class Highlights {
    static List<String> rows(Context c,CalendarData data,ChurchDate d,int kind){
        boolean en="en".equals(d.locale.getLanguage());
        List<String> out=new ArrayList<>();
        int j=d.jdn;CalendarStyle style=d.calendarStyle;
        if(kind==1){
            int left=style.pascha(d.civil[0])==j?0:SundayCycle.nextPascha(j,style)-j;
            out.add(left==0?(en?"Pascha today":"Сьогодні Пасха"):
                    (en?"Days until Pascha · ":"Днів до Пасхи · ")+left);
            if(left>0&&CalendarMath.supported(j+left))out.add(ChurchDate.full(CalendarMath.fromJulianDayGregorian(j+left),d.locale));
        }else if(kind==2){
            String[] week=en?new String[]{"Mon","Tue","Wed","Thu","Fri","Sat","Sun"}:new String[]{"Пн","Вт","Ср","Чт","Пт","Сб","Нд"};
            for(int i=j;i<j+7&&CalendarMath.supported(i);i++){
                ChurchDate next=new ChurchDate(i,style,d.locale);
                String value=next.fasting();
                if(value.equals(LiturgicalCalendar.NO_FAST_MARK)||value.startsWith("Суцільн")||value.startsWith("Святки"))continue;
                out.add(week[Math.floorMod(i,7)]+" "+next.civil[2]+" · "+(en?LiturgicalDetails.fastEnglish(value):value));
            }
            if(out.isEmpty())out.add(en?"No fast marked for the next seven days":"На найближчі сім днів посту не зазначено");
        }else if(kind==3){
            for(int n=j+1;n<=j+100&&out.size()<4&&CalendarMath.supported(n);n++){
                ChurchDate next=new ChurchDate(n,style,d.locale);
                if(next.movable().isEmpty()&&next.record(data).feast.isEmpty())continue;
                List<String> titles=CommemorationUi.titles(next,next.record(data));
                if(titles.isEmpty())continue;
                String title=titles.get(0);
                if(title.equals("Bright Week")||title.equals("Світлий тиждень"))continue;
                out.add(ChurchDate.format(next.civil,d.locale)+" · "+title);
            }
        }else if(kind==4){
            LiturgicalDetails.collect(c,d,new LiturgicalDetails.Sink(){
                public void heading(String title){}
                public void add(String line){
                    if(line.startsWith(en?"Gospel: ":"Євангеліє: ")&&!out.contains(line))out.add(line);
                }
            });
            if(out.isEmpty())out.add(en?"See readings and rubrics for this day":"Див. читання та устав дня");
        }
        return out;
    }
    private Highlights(){}
}
