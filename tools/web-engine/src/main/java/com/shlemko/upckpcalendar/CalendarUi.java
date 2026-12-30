package com.shlemko.upckpcalendar;
import android.widget.*;
final class CalendarUi {
    static final int READING_SP=18, BODY_SP=16;
    int ink=0,accent=1,muted=2;
    // Keep the flat, complete rows used by search, print and historical comparisons.
    boolean psalterLink(MainActivity a,LinearLayout page,ChurchDate date,boolean en){return false;}
    LinearLayout supplement(LinearLayout page,boolean en){return page;}
    static void dayHeader(MainActivity a,LinearLayout body,ChurchDate date){
        boolean en=date.locale.getLanguage().equals("en");
        boolean churchFirst=CalendarPreferences.churchFirst(a);
        int[] primary=date.primaryDate(churchFirst),secondary=date.secondaryDate(churchFirst);
        TextView dateLabel=a.ui.text(date.weekday()+" · "+ChurchDate.full(primary,date.locale),CalendarUi.BODY_SP,a.ui.accent);
        body.addView(dateLabel);
        if(!java.util.Arrays.equals(primary,secondary))
            a.ui.above(body,a.ui.metadata(ChurchDate.full(secondary,date.locale)+" · "+
                CalendarPreferences.dateLabel(a,date,!churchFirst),a.ui.muted),4);
        CalendarData.Day commemorations=date.record(a.data);
        for(String title:CommemorationUi.titles(date,commemorations))
            a.ui.above(body,a.ui.metadata(title,a.ui.ink),4);
        a.ui.above(body,a.ui.metadata(en?"The Hours are names of services. Check start times with your parish.":
            "Часи — назви богослужінь. Час початку уточнюйте в парафії.",a.ui.muted),8);
    }
    LinearLayout page(){return new LinearLayout();}
    TextView text(String s,int size,int color){return new TextView("meta",s);}
    TextView sectionLabel(String s){return new TextView("subheading",s);}
    TextView reading(String s,int size,int color){return new TextView("text",s);}
    TextView metadata(String s,int color){return new TextView("meta",s);}
    TextView link(int icon,String s,String ignored,Runnable action){return new TextView("link",s,action);}
    void above(LinearLayout body,TextView view,int space){body.addView(view);}
    void heading(LinearLayout body,String title){body.addView(new TextView("heading",title));}
    LinearLayout scroll(LinearLayout body){return body;}
}
