package com.shlemko.upckpcalendar;

import android.content.Context;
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
    private static volatile JSONObject index;
    private static synchronized JSONObject index(Context ctx){
        if(index==null){
            try{index=new JSONObject(Artwork.assetText(ctx,"saint-links.json"));}
            catch(JSONException|IllegalArgumentException unavailable){return null;}
        }
        return index;
    }
    // Reject a missing/truncated calendar link index before printing a complete
    // collection. All 366 fixed groups and the movable group must be present.
    static boolean completeIndex(Context ctx){
        JSONObject map=index(ctx);
        if(map==null||map.length()!=367)return false;
        java.util.Set<String> ids=new java.util.HashSet<>();
        for(int m=1;m<=12;m++)for(int d=1;d<=CalendarStyle.GREGORIAN.daysInMonth(2028,m);d++)
            if(map.optJSONObject(String.format(Locale.ROOT,"%02d-%02d",m,d))==null)return false;
        if(map.optJSONObject("*")==null)return false;
        for(java.util.Iterator<String> group=map.keys();group.hasNext();){
            JSONObject day=map.optJSONObject(group.next());
            if(day==null)return false;
            for(java.util.Iterator<String> labels=day.keys();labels.hasNext();){
                String label=labels.next();Object v=day.opt(label);
                if(v instanceof String&&!((String)v).isEmpty())ids.add((String)v);
                else if(v instanceof JSONArray&&((JSONArray)v).length()>0){
                    JSONArray cuts=(JSONArray)v;int prev=-1;
                    for(int i=0;i<cuts.length();i++){
                        JSONArray part=cuts.optJSONArray(i);
                        if(part==null||part.length()!=2)return false;
                        int start=part.optInt(0,-1);String id=part.optString(1);
                        if(start<=prev||start>=label.length()||id.isEmpty())return false;
                        prev=start;ids.add(id);
                    }
                }else return false;
            }
        }
        return ids.size()==1691;
    }
    static Object find(Context ctx,ChurchDate date,String label){
        JSONObject index=index(ctx);
        if(index==null)return null;
        String key=String.format(Locale.ROOT,"%02d-%02d",date.old[1],date.old[2]);
        JSONObject day=index.optJSONObject(key);
        if(day!=null&&day.has(label))return day.opt(label);
        // The fixed calendar transfers 29 February commemorations to 28
        // February in common church years; retain the exact original labels
        // and article IDs without assigning leap-day saints every year.
        if(date.old[1]==2&&date.old[2]==28){
            JSONObject leap=index.optJSONObject("02-29");
            // Some legacy aliases also exist in the movable index. They are
            // not movable commemorations: never let a leap-year 28 February
            // query fall through to that alias. An actual fixed-date match
            // above still takes precedence over any transferred entry.
            if(leap!=null&&leap.has(label))
                return date.calendarStyle.leap(date.old[0])?null:leap.opt(label);
        }
        JSONObject movable=index.optJSONObject("*");
        return movable==null?null:movable.opt(label);
    }
    static java.util.Map<String,StringBuilder> labels(MainActivity a){
        if(index==null)find(a,a.date,"");
        java.util.Map<String,StringBuilder> aliases=new java.util.HashMap<>();
        if(index==null)return aliases;
        for(java.util.Iterator<String> d=index.keys();d.hasNext();){
            JSONObject group=index.optJSONObject(d.next());
            if(group==null)continue;
            for(java.util.Iterator<String> k=group.keys();k.hasNext();){
                String label=k.next();
                Object link=group.opt(label);
                if(link instanceof String){
                    aliases.computeIfAbsent((String)link,id->new StringBuilder()).append(' ').append(label);
                }else if(link instanceof JSONArray){
                    JSONArray parts=(JSONArray)link;
                    for(int i=0;i<parts.length();i++){
                        JSONArray part=parts.optJSONArray(i);
                        int start=part.optInt(0),end=i+1<parts.length()?parts.optJSONArray(i+1).optInt(0):label.length();
                        if(start>=0&&end>start&&end<=label.length())
                            aliases.computeIfAbsent(part.optString(1),id->new StringBuilder()).append(' ').append(label,start,end);
                    }
                }
            }
        }
        return aliases;
    }
    static java.util.Set<String> forDay(MainActivity a,ChurchDate date){
        return forDay(a,date,date.record(a.data),false);
    }
    // The print sequence follows the visible day page: moving feast, fixed
    // feast, then the day's other commemorations. The reader's existing
    // directory order is unaffected.
    static java.util.Set<String> forPrintDay(Context ctx,CalendarData data,ChurchDate date){
        return forDay(ctx,date,date.record(data),true);
    }
    private static java.util.Set<String> forDay(Context ctx,ChurchDate date,CalendarData.Day record,boolean headingsFirst){
        java.util.Set<String> names=new java.util.LinkedHashSet<>();
        if(!headingsFirst)names.addAll(record.saints);
        names.add(CommemorationUi.movingTitle(date));
        names.add(record.feast.isEmpty()?CommemorationUi.fixedSaint(date):record.feast);
        if(headingsFirst)names.addAll(record.saints);
        java.util.Set<String> ids=new java.util.LinkedHashSet<>();
        for(String label:names){
            if(label.isEmpty())continue;
            Object value=find(ctx,date,label);
            if(value instanceof String)ids.add((String)value);
            if(value instanceof JSONArray){
                JSONArray parts=(JSONArray)value;
                for(int i=0;i<parts.length();i++){
                    JSONArray part=parts.optJSONArray(i);
                    if(part!=null&&!part.optString(1).isEmpty())ids.add(part.optString(1));
                }
            }
        }
        return ids;
    }
    static boolean same(MainActivity a,ChurchDate date,String first,String second){
        if(first.isEmpty()||second.isEmpty())return false;
        if(first.equals(second))return true;
        Object id=find(a,date,first);
        // Never hide a group just because one member is also in the heading.
        return id instanceof String&&id.equals(find(a,date,second));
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
            view.setOnClickListener(v->LifeReader.open(a,date,id));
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
                    @Override public void onClick(View v){LifeReader.open(a,date,id);}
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
