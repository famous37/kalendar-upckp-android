package com.shlemko.upckpcalendar;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import org.json.*;

// Run on the JVM with the real calendar and the asset-directory Context adapter.
// The private reading edition is checked separately by calendar_lives.py.
public final class BilingualCalendarLinksAudit {
    private static JSONObject links,editions;

    private static List<String> labels(ChurchDate date,CalendarData.Day record){
        // Mirror LifeLinks.forDay: fixed feast headings are looked up in the
        // index exactly as returned by CalendarData, not as later rendered in UI.
        List<String> result=new ArrayList<>(record.saints);
        String fixed=record.feast.isEmpty()?CommemorationUi.fixedSaint(date):record.feast;
        if(!fixed.isEmpty())result.add(fixed);
        if(!date.movable().isEmpty())result.add(CommemorationUi.movingTitle(date));
        return result;
    }

    private static Set<String> ids(String name,String key){
        Object id=links.optJSONObject(key).opt(name);
        if(id==null)id=links.optJSONObject("*").opt(name);
        TreeSet<String> result=new TreeSet<>();
        if(id instanceof JSONArray){
            JSONArray parts=(JSONArray)id;
            for(int i=0;i<parts.length();i++){
                String v=parts.getJSONArray(i).getString(1);
                String target=editions.optString(v,v);
                result.add(target.isEmpty()?v:target);
            }
        }else if(id instanceof String){
            String v=(String)id;
            if(!v.isEmpty()){
                String target=editions.optString(v,v);
                result.add(target.isEmpty()?v:target);
            }
        }
        return result;
    }

    private static Set<String> targets(ChurchDate date,CalendarData.Day record){
        String key=CalendarData.fixedKey(date.old[1],date.old[2]);
        Set<String> result=new TreeSet<>();
        for(String label:labels(date,record))result.addAll(ids(label,key));
        return result;
    }

    public static void main(String[] args)throws Exception{
        Path root=Path.of(System.getProperty("calendar.assets"));
        links=new JSONObject(Files.readString(root.resolve("saint-links.json")));
        editions=new JSONObject(Files.readString(root.resolve("saint-editions.json")));
        CalendarData data=CalendarData.load(new android.content.Context());
        Set<Integer> feasts=Set.of(106,202,806,815,908,914,1121,1225);
        int days=0,festalLinks=0;
        for(CalendarStyle style:CalendarStyle.values())
            for(int y=2026;y<=2030;y++)
                for(int j=CalendarMath.gregorianToJdn(y,1,1);j<CalendarMath.gregorianToJdn(y+1,1,1);j++){
                    ChurchDate uk=new ChurchDate(j,style,Locale.forLanguageTag("uk-UA"));
                    ChurchDate en=new ChurchDate(j,style,Locale.ENGLISH);
                    CalendarData.Day a=data.localized(uk),b=data.localized(en);
                    Set<String> ut=targets(uk,a),et=targets(en,b);
                    if(!ut.equals(et))throw new AssertionError(style+"/"+j+" "+ut+" != "+et);
                    if(feasts.contains(uk.old[1]*100+uk.old[2])){
                        String key=CalendarData.fixedKey(uk.old[1],uk.old[2]);
                        Set<String> fixedUk=ids(a.feast,key),fixedEn=ids(b.feast,key);
                        if(fixedUk.isEmpty()||!fixedUk.equals(fixedEn))
                            throw new AssertionError("Missing fixed feast link: "+style+"/"+key+" "+a.feast+" / "+b.feast);
                        festalLinks++;
                    }
                    days++;
                }
        if(days!=5478||festalLinks!=120)throw new AssertionError("Coverage: "+days+"/"+festalLinks);
        System.out.println("Bilingual exact article targets: "+days+" dates and styles, "+festalLinks+" fixed feast links.");
    }
}
