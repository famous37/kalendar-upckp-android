package org.json;
import org.teavm.jso.JSObject;
public final class JSONArray {
    final JSObject raw;
    public JSONArray(){this(NativeJson.newArray());}
    JSONArray(JSObject raw){this.raw=raw;}
    public int length(){return NativeJson.length(raw);}
    public JSONObject getJSONObject(int i){return new JSONObject(NativeJson.object(raw,Integer.toString(i)));}
    public JSONArray getJSONArray(int i){JSONArray a=optJSONArray(i);if(a==null)throw new JSONException("Missing array "+i);return a;}
    public JSONArray optJSONArray(int i){JSObject a=NativeJson.array(raw,Integer.toString(i));return a==null?null:new JSONArray(a);}
    public String getString(int i){String s=NativeJson.string(raw,Integer.toString(i));if(s==null)throw new JSONException("Missing string "+i);return s;}
    public String optString(int i){String s=NativeJson.string(raw,Integer.toString(i));return s==null?"":s;}
    public JSONArray put(String s){NativeJson.push(raw,s);return this;}
}
