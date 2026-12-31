package com.shlemko.upckpcalendar;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.Locale;

/**
 * Exact published Finnish Orthodox citation rows, separate from the UOC-KP
 * fixed menologion and computable Byzantine cycle. Only Scripture references
 * and their documented service appointments are stored, not copied Bible text.
 */
final class FinnishReadings {
    private FinnishReadings(){}
    static String key(int j){
        int[] d=CalendarMath.fromJulianDayGregorian(j);
        return String.format(Locale.ROOT,"%04d-%02d-%02d",d[0],d[1],d[2]);
    }
    static JSONArray at(JSONObject corpus,int j) throws JSONException{
        return corpus.has("finnishPublished")?corpus.getJSONObject("finnishPublished").optJSONArray(key(j)):null;
    }
    static int office(String label){
        switch(label){
            case "Liturgy": return LiturgicalDetails.Sink.LITURGY;
            case "Matins": return LiturgicalDetails.Sink.MATINS;
            case "Vespers": return LiturgicalDetails.Sink.VESPERS;
            case "First Hour": case "Third Hour": case "Sixth Hour": case "Ninth Hour":
                return LiturgicalDetails.Sink.HOURS;
            case "Other": return LiturgicalDetails.Sink.OTHER;
            default: throw new IllegalArgumentException("Unknown Finnish calendar office: "+label);
        }
    }
    static String heading(String label,boolean en){
        if(en)return label.equals("Other")?"Other readings":label;
        switch(label){
            case "Liturgy": return "Літургія";
            case "Matins": return "Утреня";
            case "Vespers": return "Вечірня";
            case "First Hour": return "Перший час";
            case "Third Hour": return "Третій час";
            case "Sixth Hour": return "Шостий час";
            case "Ninth Hour": return "Дев’ятий час";
            default: return "Інші читання";
        }
    }
    static void validate(JSONObject data) throws JSONException {
        if(!data.has("finnishPublished"))return;
        JSONObject published=data.getJSONObject("finnishPublished");
        if(data.has("finnishNumbering")){
            JSONObject mapped=data.getJSONObject("finnishNumbering");
            java.util.Iterator<String> keys=mapped.keys();
            while(keys.hasNext()){
                JSONArray row=mapped.getJSONArray(keys.next());
                if(row.length()!=2||row.getString(0).trim().isEmpty()||row.getString(1).trim().isEmpty())
                    throw new JSONException("Invalid Finnish reference equivalence");
            }
        }
        java.util.Iterator<String> dates=published.keys();
        while(dates.hasNext()){
            String day=dates.next();
            if(!day.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}"))
                throw new JSONException("Invalid Finnish calendar key: "+day);
            String[] parts=day.split("-");
            int y=Integer.parseInt(parts[0]),m=Integer.parseInt(parts[1]),d=Integer.parseInt(parts[2]);
            if(m<1||m>12||d<1||d>CalendarStyle.GREGORIAN.daysInMonth(y,m))
                throw new JSONException("Invalid Finnish calendar date: "+day);
            JSONArray rows=published.getJSONArray(day);
            if(rows.length()==0)throw new JSONException("Empty Finnish reading day: "+day);
            for(int i=0;i<rows.length();i++){
                JSONArray row=rows.getJSONArray(i);
                if(row.length()!=2||row.getString(1).trim().isEmpty())
                    throw new JSONException("Invalid Finnish reading row: "+day);
                office(row.getString(0));
            }
        }
    }
    // Local Biblical numbering is not always identical to Finnish KR92.
    // Source references remain intact in the registry; only proven equivalences
    // are applied for the displayed/linked edition.
    static String localizedReference(JSONObject corpus,String ref,boolean en)throws JSONException{
        JSONArray mapped=corpus.has("finnishNumbering")?corpus.getJSONObject("finnishNumbering").optJSONArray(ref):null;
        return LectionaryCycle.localize(mapped==null?ref:mapped.getString(en?1:0),en);
    }
    static void render(JSONObject corpus,JSONArray rows,LiturgicalDetails.Sink sink,boolean en) throws JSONException {
        String previous="";
        for(int i=0;i<rows.length();i++){
            JSONArray row=rows.getJSONArray(i);
            String label=row.getString(0);
            if(!label.equals(previous)){
                sink.heading(heading(label,en));
                sink.office(office(label));
                previous=label;
            }
            sink.add(localizedReference(corpus,row.getString(1),en));
        }
    }
}
