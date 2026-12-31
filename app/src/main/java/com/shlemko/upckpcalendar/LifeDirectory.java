package com.shlemko.upckpcalendar;

import java.util.*;
import org.json.JSONArray;
import org.json.JSONObject;

/** Search the titles only. The article itself is read when the person is selected. */
final class LifeDirectory {
    static final class Entry {
        final String id,title,search,period;
        final JSONArray dates;
        final Set<String> ids;
        Entry(String key,JSONArray data,String aliases,boolean en){
            this(key,Collections.singleton(key),data.optJSONArray(2),data.optString(1),data.optString(3),"","",aliases,en);
        }
        Entry(String key,Collection<String> ids,JSONArray dates,String uk,String english,
                String ukPeriod,String enPeriod,String aliases,boolean en){
            this.id=key;
            this.ids=Collections.unmodifiableSet(new LinkedHashSet<>(ids));
            this.dates=dates;
            title=en?english:uk;
            period=en?enPeriod:ukPeriod;
            search=CalendarIndex.fold(uk+" "+english+" "+ukPeriod+" "+enPeriod+" "+aliases+" "+dates);
        }
        ChurchDate occurrence(MainActivity a,ChurchDate day){
            Map<String,List<Integer>> actual=occurrences(a,day);
            int nearest=-1;
            for(String alias:ids)for(int j:actual.getOrDefault(alias,Collections.emptyList())){
                if(nearest<0||Math.abs(j-day.jdn)<Math.abs(nearest-day.jdn)||
                        Math.abs(j-day.jdn)==Math.abs(nearest-day.jdn)&&j<nearest)nearest=j;
            }
            return nearest<0?null:new ChurchDate(nearest,day.calendarStyle,day.locale);
        }
    }
    // The archival index preserves source dates even when a saint's
    // commemoration is transferred by the calendar. Resolve the current
    // year once from the real day engine, not once per search result.
    private static CalendarData cachedData;
    private static int cachedYear;
    private static CalendarStyle cachedStyle;
    private static Locale cachedLocale;
    private static Map<String,List<Integer>> cachedOccurrences;
    private static synchronized Map<String,List<Integer>> occurrences(MainActivity a,ChurchDate day){
        int year=day.civil[0];
        if(cachedOccurrences!=null&&cachedData==a.data&&cachedYear==year
                &&cachedStyle==day.calendarStyle&&day.locale.equals(cachedLocale))return cachedOccurrences;
        Map<String,List<Integer>> actual=new HashMap<>();
        int start=CalendarMath.gregorianToJdn(year,1,1),end=CalendarMath.gregorianToJdn(year,12,31);
        for(int j=start;j<=end;j++){
            if(!CalendarMath.supported(j))continue;
            ChurchDate date=new ChurchDate(j,day.calendarStyle,day.locale);
            for(String id:LifeLinks.forDay(a,date)){
                actual.computeIfAbsent(id,k->new ArrayList<>()).add(j);
            }
        }
        cachedData=a.data;cachedYear=year;cachedStyle=day.calendarStyle;cachedLocale=day.locale;
        cachedOccurrences=actual;
        return actual;
    }
    static List<Entry> list(MainActivity a){
        JSONObject index=LifeBooks.index(a);
        Map<String,StringBuilder> names=LifeLinks.labels(a);
        boolean en="en".equals(a.date.locale.getLanguage());
        // Archive code is the identity of unchanged aliases. An editorial
        // correction can distinguish two originally conflated saints, so that
        // neither is discarded as a duplicate. Merge all genuine alias dates.
        Map<String,List<String>> groups=new LinkedHashMap<>();
        for(Iterator<String> i=index.keys();i.hasNext();){
            String id=i.next();
            JSONArray data=index.optJSONArray(id);
            if(data==null)continue;
            String identity=LifePeriods.identity(a,id,"#"+data.optString(0));
            groups.computeIfAbsent(identity,x->new ArrayList<>()).add(id);
        }
        List<Entry> result=new ArrayList<>();
        for(List<String> ids:groups.values()){
            // The curated profiles already appear separately in the library.
            if(ids.stream().anyMatch(x->x.startsWith("@")))continue;
            Collections.sort(ids);
            String id=ids.get(0);
            JSONArray data=index.optJSONArray(id);
            Set<String> days=new TreeSet<>();
            StringBuilder aliases=new StringBuilder();
            for(String alias:ids){
                JSONArray dates=index.optJSONArray(alias).optJSONArray(2);
                if(dates!=null)for(int k=0;k<dates.length();k++)days.add(dates.optString(k));
                StringBuilder text=names.get(alias);if(text!=null)aliases.append(' ').append(text);
            }
            result.add(new Entry(id,ids,new JSONArray(days),
                LifePeriods.title(a,id,false,data.optString(1)),LifePeriods.title(a,id,true,data.optString(3)),
                LifePeriods.label(a,id,false),LifePeriods.label(a,id,true),aliases.toString(),en));
        }
        java.text.Collator order=java.text.Collator.getInstance(a.date.locale);
        result.sort((x,y)->order.compare(x.title,y.title));
        return result;
    }
}
