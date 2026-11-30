package com.shlemko.upckpcalendar;

import android.content.Context;
import android.util.LruCache;
import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONTokener;
import org.mozilla.javascript.Function;
import org.mozilla.javascript.Scriptable;
import org.mozilla.javascript.ScriptableObject;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;

/** Interprets the same offline calendar edition that the website loads. */
final class Edition {
    private static Edition shared;
    private String mode="", paschalion="", language="";
    private final Context app;
    private final Scriptable scope, book, json;
    private final HashSet<String> loaded = new HashSet<>();
    private final LruCache<Integer,JSONObject> days = new LruCache<>(96);
    static synchronized Edition get(Context ctx) {
        if(shared==null)shared=new Edition(ctx.getApplicationContext());
        return shared;
    }
    private static org.mozilla.javascript.Context enter(){
        org.mozilla.javascript.Context cx=org.mozilla.javascript.Context.enter();
        cx.setOptimizationLevel(-1);
        cx.setLanguageVersion(org.mozilla.javascript.Context.VERSION_ES6);
        return cx;
    }
    private InputStreamReader reader(String path) throws IOException {
        return new InputStreamReader(app.getAssets().open("edition/"+path),StandardCharsets.UTF_8);
    }
    private Edition(Context context) {
        app=context;
        org.mozilla.javascript.Context cx=enter();
        try(InputStreamReader src=reader("core.js")) {
            scope=cx.initSafeStandardObjects();
            cx.evaluateReader(scope,src,"core.js",1,null);
            book=(Scriptable)ScriptableObject.getProperty(scope,"CalendarBook");
            json=(Scriptable)ScriptableObject.getProperty(scope,"JSON");
            for(String key:new String[]{"events","saints","names","quotes","hymns","lives","lectionary","source2018","sources","reference2027","localization","modern-plans","english-scripture","english-saints"})
                install(cx,key,key);
        } catch(IOException ex){throw new IllegalStateException("Could not open calendar",ex);}
        finally {org.mozilla.javascript.Context.exit();}
    }
    private void install(org.mozilla.javascript.Context cx,String id,String path) throws IOException {
        try(InputStreamReader src=reader(path+".json")) {
            char[] chunk=new char[8192];
            StringBuilder data=new StringBuilder();
            for(int n;(n=src.read(chunk))!=-1;)data.append(chunk,0,n);
            Object parsed=ScriptableObject.callMethod(cx,json,"parse",new Object[]{data.toString()});
            ScriptableObject.callMethod(cx,book,"install",new Object[]{id,parsed});
        }
    }
    private synchronized Object ask(String action,int n,Object arg) {
        org.mozilla.javascript.Context cx=enter();
        try{
            Function f=(Function)ScriptableObject.getProperty(scope,"calendarDispatch");
            Object out=f.call(cx,scope,scope,new Object[]{action,n,arg});
            return new JSONTokener(org.mozilla.javascript.Context.toString(out)).nextValue();
        }catch(org.json.JSONException ex){throw new IllegalStateException(action,ex);}
        finally{org.mozilla.javascript.Context.exit();}
    }
    private void setMode(String s,String p){
        String lang=app.getSharedPreferences("calendar_settings",0).getString("language","uk");
        if(s.equals(mode)&&p.equals(paschalion)&&lang.equals(language))return;
        ask("configure",0,new JSONArray().put(s).put(p).put(lang).toString());mode=s;paschalion=p;language=lang;days.evictAll();
    }
    private void syncMode(){
        android.content.SharedPreferences prefs=app.getSharedPreferences("calendar_settings",0);
        String s=prefs.getString("calendar_style","julian");
        setMode(s.equals("both")?"julian":s,prefs.getString("paschalion","orthodox"));
    }
    synchronized JSONObject comparison(int jdn){
        syncMode();String previous=mode,p=paschalion;
        try{setMode("revised",p);return (JSONObject)ask("day",jdn,false);}
        finally{setMode(previous,p);}
    }
    synchronized JSONObject day(int jdn,boolean full) {
        syncMode();
        if(full)return (JSONObject)ask("day",jdn,true);
        JSONObject found=days.get(jdn);
        if(found==null){found=(JSONObject)ask("day",jdn,false);days.put(jdn,found);}
        return found;
    }
    synchronized JSONObject readings(int jdn){syncMode();return (JSONObject)ask("readings",jdn,"");}
    synchronized JSONObject year(int y){syncMode();return (JSONObject)ask("year",y,"");}
    synchronized String notify(int jdn,String types){syncMode();return (String)ask("notify",jdn,types);}
    synchronized JSONArray search(int year,String q,String type){syncMode();return (JSONArray)ask("search",year,new JSONArray().put(q).put(type).toString());}
    synchronized String passage(JSONObject row) {
        org.mozilla.javascript.Context cx=enter();
        try{
            syncMode();
            boolean en="en".equals(language);
            JSONArray ranges=row.optJSONArray("ranges");
            for(int i=0;i<ranges.length();i++){
                String code=ranges.optJSONArray(i).optString(0);
                String id=en?code+"@en":code;
                if(!loaded.contains(id)){
                    try{install(cx,id,(en?"english-books/":"bible/")+code);}
                    catch(java.io.FileNotFoundException missing){return "";}
                    loaded.add(id);
                }
            }
            return (String)ask("passage",Integer.parseInt(row.optString("id").substring(1)),"");
        } catch(IOException ex){throw new IllegalStateException("Scripture",ex);}
        finally{org.mozilla.javascript.Context.exit();}
    }
}
