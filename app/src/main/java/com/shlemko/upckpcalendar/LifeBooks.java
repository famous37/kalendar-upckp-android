package com.shlemko.upckpcalendar;

import android.content.Context;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Index once, then open one small compressed asset. No filesystem, network or setup. */
final class LifeBooks {
    private LifeBooks(){}
    private static JSONObject index;

    private static String read(Context context,String name)throws IOException {
        try(InputStream in=context.getAssets().open("lives-uk/"+name+".json")){
            byte[] chunk=new byte[8192];
            ByteArrayOutputStream bytes=new ByteArrayOutputStream();
            for(int n;(n=in.read(chunk))!=-1;){
                if(n>2_000_000-bytes.size())throw new IOException("Invalid life");
                bytes.write(chunk,0,n);
            }
            return bytes.toString("UTF-8");
        }
    }

    static synchronized JSONObject index(Context context){
        if(index==null){
            try{index=new JSONObject(read(context,"index"));}
            catch(IOException|JSONException missing){index=new JSONObject();}
        }
        return index;
    }

    /** The generated public/device-control shelf contains exactly 42
     * complete bilingual sample articles. Identify it separately from a
     * full private shelf or an unreadable/otherwise partial installation. */
    static boolean controlSample(Context context){return index(context).length()==42;}
    static String controlSampleLabel(boolean english){
        return english?"Control sample · 42 lives":"Тестова збірка · 42 житія";
    }

    static JSONArray article(Context context,String key,boolean english){
        JSONArray info=index(context).optJSONArray(key);
        if(info==null)return null;
        String code=info.optString(0);
        if(!code.matches("[0-9]{4}"))return null;
        try{
            JSONArray text=new JSONArray(read(context,(english?"en-":"")+code));
            if(text.length()>1&&info.getString(english?3:1).equals(text.getString(0)))return text;
        }catch(IOException|JSONException ignored){ /* Original local accounts remain available. */ }
        return null;
    }
}
