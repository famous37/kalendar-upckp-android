package com.shlemko.upckpcalendar;

import android.content.Context;
import java.io.IOException;
import java.util.*;
import org.json.JSONArray;
import org.json.JSONObject;

/** A preflighted immutable collection of the exact offline lives for a print period.
 * No network, no text bundled by the exporter, and no fallback from damaged
 * indexed full articles to summaries. Non-biographical feasts and icon notices
 * remain calendar headings; only indexed article IDs are required here.
 */
final class PrintLives implements CalendarPrintPdf.LifeSource {
    static final class Incomplete extends IOException {
        Incomplete(String message){super(message);}
    }
    private final Map<Integer,List<List<String>>> days;
    private PrintLives(Map<Integer,List<List<String>>> days){
        this.days=Collections.unmodifiableMap(days);
    }
    private static String tr(boolean en,String uk,String english){return en?english:uk;}

    static PrintLives load(Context ctx,CalendarData data,CalendarPrintPdf.Options o)throws IOException{
        if(o.mode!=CalendarPrintPdf.LIVES)throw new IllegalArgumentException("Not a lives edition");
        boolean en=o.en();
        if(!LifeLinks.completeIndex(ctx))throw new Incomplete(tr(en,
            "Пошкоджено реєстр покликань на житія. Повне видання не створено.",
            "The lives link index is damaged. A complete edition cannot be created."));
        JSONObject installed=LifeBooks.index(ctx);
        String[] shelf=ctx.getAssets().list("lives-uk");
        boolean hasShelf=shelf!=null&&shelf.length>0;
        boolean fullShelf=installed.length()==1691;
        if((hasShelf&&!fullShelf&&installed.length()!=42)||(!hasShelf&&installed.length()!=0)
                ||hasShelf&&!validShelf(installed,fullShelf))
            throw new Incomplete(tr(en,"Пошкоджено реєстр встановленої збірки житій. Повне видання не створено.",
                "The installed lives collection index is damaged. A complete edition cannot be created."));
        // An indexed full text must be read from that exact installed edition.
        // Only unindexed entries in a partial edition may use the reviewed
        // built-in full articles, never the starter profiles.
        Map<String,List<String>> cache=new HashMap<>();
        Set<String> missing=new LinkedHashSet<>();
        Map<Integer,List<List<String>>> days=new LinkedHashMap<>();
        ChurchDate firstMissing=null;
        String firstId=null;
        for(int m=o.first();m<=o.last();m++)for(int day=1;day<=CalendarStyle.GREGORIAN.daysInMonth(o.year,m);day++){
            if(Thread.currentThread().isInterrupted())throw new java.util.concurrent.CancellationException();
            ChurchDate date=new ChurchDate(CalendarMath.gregorianToJdn(o.year,m,day),o.style,o.locale);
            Set<String> ids=LifeLinks.forPrintDay(ctx,data,date);
            Set<String> seen=new HashSet<>();
            List<List<String>> articles=new ArrayList<>();
            for(String id:ids){
                if(Thread.currentThread().isInterrupted())throw new java.util.concurrent.CancellationException();
                JSONArray info=installed.optJSONArray(id);
                String identity=LifePeriods.identity(ctx,id,info!=null?"#"+info.optString(0):id);
                // Check every referenced alias before deduplicating it: a
                // corrupted alias or file may not silently disappear.
                List<String> text=cache.get(id);
                if(text==null&&!missing.contains(id)){
                    if(!LifePeriods.valid(ctx,id))throw new Incomplete(tr(en,
                        "Немає перевіреної хронології або поправок до житія: "+label(ctx,date,data,id)+". Повне видання не створено.",
                        "Reviewed chronology or corrections are unavailable for: "+label(ctx,date,data,id)+". A complete edition was not created."));
                    JSONArray value=installed.has(id)?LifeBooks.article(ctx,id,en):
                        fullShelf?null:LifeReader.builtInComplete(ctx,id,en);
                    text=checked(value);
                    if(text!=null)text=checked(LifePeriods.correct(ctx,id,en,value));
                    if(text==null){
                        missing.add(id);
                        if(firstMissing==null){firstMissing=date;firstId=id;}
                    }else{
                        String label=LifePeriods.label(ctx,id,en);
                        if(!label.isEmpty()){
                            List<String> decorated=new ArrayList<>(text);
                            decorated.set(0,text.get(0)+" · "+label);
                            text=Collections.unmodifiableList(decorated);
                        }
                        cache.put(id,text);
                    }
                }
                if(text!=null&&seen.add(identity))articles.add(text);
            }
            days.put(date.jdn,Collections.unmodifiableList(articles));
        }
        if(!missing.isEmpty()){
            // Include the missing count and first exact subject/date so the
            // user can identify the gap. No truncated PDF or silent skips.
            String when=ChurchDate.full(firstMissing.civil,o.locale);
            String subject=label(ctx,firstMissing,data,firstId).trim().replaceFirst("[.]+$","");
            String edition=hasShelf&&LifeBooks.controlSample(ctx)?tr(en,
                "Установлено тестову збірку (42 житія). Для друку повного видання потрібна повна офлайн-збірка. ",
                "This is the control sample (42 lives). Printing a complete edition requires the complete offline collection. "):"";
            throw new Incomplete(edition+tr(en,
                "Кількість відсутніх або пошкоджених житій у встановленій збірці: "+missing.size()+". Перша прогалина: "+when+" · "+subject+". Повне видання не створено.",
                "Missing or damaged lives in the installed collection: "+missing.size()+". First gap: "+when+" · "+subject+". A complete edition was not created."));
        }
        return new PrintLives(days);
    }
    private static boolean validShelf(JSONObject index,boolean full){
        Set<String> codes=new HashSet<>();
        for(Iterator<String> keys=index.keys();keys.hasNext();){
            JSONArray row=index.optJSONArray(keys.next());
            if(row==null||row.length()!=4||!row.optString(0).matches("[0-9]{4}")
                    ||row.optString(1).trim().isEmpty()||row.optString(3).trim().isEmpty()
                    ||row.optJSONArray(2)==null||row.optJSONArray(2).length()==0)return false;
            codes.add(row.optString(0));
        }
        return codes.size()==(full?1675:42);
    }
    private static String label(Context ctx,ChurchDate date,CalendarData data,String id){
        CalendarData.Day record=date.record(data);
        Set<String> names=new LinkedHashSet<>();
        names.add(CommemorationUi.movingTitle(date));
        names.add(record.feast.isEmpty()?CommemorationUi.fixedSaint(date):record.feast);
        names.addAll(record.saints);
        for(String name:names){
            if(name.isEmpty())continue;
            Object link=LifeLinks.find(ctx,date,name);
            if(id.equals(link))return name;
            if(link instanceof JSONArray){
                JSONArray parts=(JSONArray)link;
                for(int i=0;i<parts.length();i++){
                    JSONArray part=parts.optJSONArray(i);
                    if(part!=null&&id.equals(part.optString(1))){
                        int start=part.optInt(0),end=i+1<parts.length()?parts.optJSONArray(i+1).optInt(0):name.length();
                        return start>=0&&end>start&&end<=name.length()?name.substring(start,end).trim():name;
                    }
                }
            }
        }
        return id;
    }
    private static List<String> checked(JSONArray value){
        if(value==null||value.length()<2)return null;
        List<String> text=new ArrayList<>(value.length());
        for(int i=0;i<value.length();i++){
            Object part=value.opt(i);
            if(!(part instanceof String)||((String)part).trim().isEmpty())return null;
            text.add((String)part);
        }
        return Collections.unmodifiableList(text);
    }
    @Override public List<List<String>> articles(ChurchDate date,CalendarData.Day record)throws IOException{
        List<List<String>> articles=days.get(date.jdn);
        if(articles==null)throw new IOException("Date outside preflighted lives period");
        return articles;
    }
}
