package com.shlemko.upckpcalendar;

import java.util.*;
import org.json.JSONArray;
import org.json.JSONObject;

/** Search the titles only. The article itself is read when the person is selected. */
final class LifeDirectory {
    static final class Entry {
        final String id,title,search;
        final JSONArray dates;
        Entry(String key,JSONArray data,String aliases,boolean en){
            id=key;
            dates=data.optJSONArray(2);
            title=data.optString(en?3:1);
            search=CalendarIndex.fold(data.optString(1)+" "+data.optString(3)+" "+aliases+" "+dates);
        }
        int fixed(ChurchDate day){
            if(dates==null)return -1;
            int first=-1;
            for(int i=0;i<dates.length();i++){
                String key=dates.optString(i);
                if("*".equals(key))continue;
                for(int j:ChurchDate.favoritesInCivilYear(key,day)){
                    if(j==day.jdn)return j;
                    if(first<0||Math.abs(j-day.jdn)<Math.abs(first-day.jdn))first=j;
                }
            }
            return first;
        }
        ChurchDate occurrence(MainActivity a,ChurchDate day){
            int closest=fixed(day);
            // A transferred commemoration may be different in every year and style.
            if(closest!=day.jdn&&dates!=null&&dates.toString().contains("\"*\"")){
                int start=CalendarMath.gregorianToJdn(day.civil[0],1,1);
                int end=CalendarMath.gregorianToJdn(day.civil[0],12,31);
                for(int j=start;j<=end;j++){
                    if(!CalendarMath.supported(j))continue;
                    if(closest>=0&&Math.abs(j-day.jdn)>=Math.abs(closest-day.jdn))continue;
                    ChurchDate d=new ChurchDate(j,day.calendarStyle,day.locale);
                    if(LifeLinks.forDay(a,d).contains(id))closest=j;
                }
            }
            return closest<0?null:new ChurchDate(closest,day.calendarStyle,day.locale);
        }
    }
    static List<Entry> list(MainActivity a){
        JSONObject index=LifeBooks.index(a);
        Set<String> seen=new HashSet<>();
        for(Iterator<String> i=index.keys();i.hasNext();){
            String id=i.next();
            if(id.startsWith("@"))seen.add(index.optJSONArray(id).optString(0));
        }
        Map<String,StringBuilder> names=LifeLinks.labels(a);
        boolean en="en".equals(a.date.locale.getLanguage());
        List<Entry> result=new ArrayList<>();
        for(Iterator<String> i=index.keys();i.hasNext();){
            String id=i.next();
            JSONArray data=index.optJSONArray(id);
            if(data==null||!seen.add(data.optString(0)))continue;
            result.add(new Entry(id,data,names.containsKey(id)?names.get(id).toString():"",en));
        }
        java.text.Collator order=java.text.Collator.getInstance(a.date.locale);
        result.sort((x,y)->order.compare(x.title,y.title));
        return result;
    }
}
