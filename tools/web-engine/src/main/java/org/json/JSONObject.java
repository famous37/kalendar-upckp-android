package org.json;
import java.util.Arrays;
import java.util.Iterator;
import org.teavm.jso.JSObject;
public final class JSONObject {
    final JSObject raw;
    public JSONObject(String s){this(NativeJson.parse(s));}
    JSONObject(JSObject raw){if(raw==null)throw new JSONException("Missing object");this.raw=raw;}
    public JSONObject getJSONObject(String k){return new JSONObject(NativeJson.object(raw,k));}
    public JSONArray getJSONArray(String k){JSONArray a=optJSONArray(k);if(a==null)throw new JSONException("Missing array "+k);return a;}
    public JSONArray optJSONArray(String k){JSObject a=NativeJson.array(raw,k);return a==null?null:new JSONArray(a);}
    public String getString(String k){String s=NativeJson.string(raw,k);if(s==null)throw new JSONException("Missing string "+k);return s;}
    public int getNonnegativeInt(String k){int n=NativeJson.nonnegativeInt(raw,k);if(n<0)throw new JSONException("Invalid nonnegative integer "+k);return n;}
    public String optString(String k){return optString(k,"");}
    public String optString(String k,String fallback){String s=NativeJson.string(raw,k);return s==null?fallback:s;}
    public Iterator<String> keys(){String s=NativeJson.keys(raw);return Arrays.asList(s.isEmpty()?new String[0]:s.split("\u001f")).iterator();}
    public boolean has(String k){return NativeJson.has(raw,k);}
    public int length(){return NativeJson.length(raw);}
}
