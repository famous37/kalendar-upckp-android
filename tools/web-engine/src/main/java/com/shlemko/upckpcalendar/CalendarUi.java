package com.shlemko.upckpcalendar;
import android.widget.*;
final class CalendarUi {
    static final int READING_SP=18, BODY_SP=16;
    int ink=0,accent=1,muted=2;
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
