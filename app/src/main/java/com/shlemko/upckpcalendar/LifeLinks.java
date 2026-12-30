package com.shlemko.upckpcalendar;

import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.view.View;
import android.widget.TextView;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** The index uses an exact calendar label, never a position or a first name.
 * The * section follows commemorations transferred by the calendar engine. */
final class LifeLinks {
    private LifeLinks(){}
    private static JSONObject index;
    static Object find(MainActivity a,ChurchDate date,String label){
        if(index==null){
            try{index=new JSONObject(Artwork.assetText(a,"saint-links.json"));}
            catch(JSONException|IllegalArgumentException unavailable){return null;}
        }
        String key=String.format(Locale.ROOT,"%02d-%02d",date.old[1],date.old[2]);
        JSONObject day=index.optJSONObject(key);
        if(day!=null&&day.has(label))return day.opt(label);
        JSONObject movable=index.optJSONObject("*");
        return movable==null?null:movable.opt(label);
    }
    private static void open(MainActivity a,ChurchDate day,String id){
        JSONArray article=LifeReader.local(a,id);
        if(article!=null)LifeReader.show(a,day,article);
        else ExternalLinks.open(a,id.startsWith("https://")?id:"https://blagovist.info/zhytiia-sviatykh/"+id);
    }
    static void bind(MainActivity a,ChurchDate date,TextView view,String label,boolean heading){
        Object link=find(a,date,label);
        // RecyclerView can reuse a grouped text view for a single name, or for an icon notice.
        view.setOnClickListener(null);
        view.setMovementMethod(null);
        view.setFocusable(link!=null);
        view.setClickable(link!=null);
        view.setLongClickable(false);
        view.setContentDescription(null);
        view.setTextColor(link==null?a.ui.ink:a.ui.accent);
        String display=label.replace("СВЯТИТЕЛЯ МИКОЛАЯ, АРХИЄПИСКОПА МИР ЛIКIЙСЬКИХ, ЧУДОТВОРЦЯ","Святителя Миколая, архиєпископа Мир Лікійських, чудотворця")
                .replace("ПЕРЕНЕСЕННЯ МОЩЕЙ СВЯТИТЕЛЯ I ЧУДОТВОРЦЯ МИКОЛАЯ З МИР ЛIКIЙСЬКИХ У М. БАР","Перенесення мощей святителя і чудотворця Миколая з Мир Лікійських до Барі");
        view.setText(heading?DayAppearance.title(display,date.locale):display);
        if(link instanceof String){
            String id=(String)link;
            view.setOnClickListener(v->open(a,date,id));
            if(LifeReader.local(a,id)==null)view.setContentDescription(label+
                    ("en".equals(date.locale.getLanguage())?", opens in browser":", відкрити у браузері"));
        }else if(link instanceof JSONArray){
            JSONArray cuts=(JSONArray)link;
            SpannableString text=new SpannableString(label);
            for(int i=0;i<cuts.length();i++){
                JSONArray part=cuts.optJSONArray(i);
                if(part==null)continue;
                int start=part.optInt(0,-1);
                int end=i+1<cuts.length()?cuts.optJSONArray(i+1).optInt(0,-1):label.length();
                String id=part.optString(1);
                if(start<0||start>=end||end>label.length()||id.isEmpty())continue;
                text.setSpan(new ClickableSpan(){
                    @Override public void onClick(View v){open(a,date,id);}
                    @Override public void updateDrawState(TextPaint paint){
                        paint.setColor(a.ui.accent);
                        paint.setUnderlineText(true);
                    }
                },start,end,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
            view.setText(text);
            view.setMovementMethod(LinkMovementMethod.getInstance());
        }
    }
}
