package org.json;
import org.teavm.jso.JSObject;
import org.teavm.jso.JSBody;
final class NativeJson {
    @JSBody(params={"s"},script="return JSON.parse(s);") static native JSObject parse(String s);
    @JSBody(params={"o","k"},script="var v=o[k];return v!=null&&typeof v==='object'&&!Array.isArray(v)?v:null;") static native JSObject object(JSObject o,String k);
    @JSBody(params={"o","k"},script="var v=o[k];return Array.isArray(v)?v:null;") static native JSObject array(JSObject o,String k);
    @JSBody(params={"o","k"},script="var v=o[k];return typeof v==='string'?v:null;") static native String string(JSObject o,String k);
    @JSBody(params={"o","k"},script="var v=o[k]; return Number.isInteger(v)&&v>=0&&v<=2147483647?v:-1;") static native int nonnegativeInt(JSObject o,String k);
    @JSBody(params={"o","k"},script="return Object.prototype.hasOwnProperty.call(o,k);") static native boolean has(JSObject o,String k);
    @JSBody(params={"o"},script="return Object.keys(o).length;") static native int length(JSObject o);
    @JSBody(params={"o"},script="return Object.keys(o).join('\u001f');") static native String keys(JSObject o);
    @JSBody(script="return [];") static native JSObject newArray();
    @JSBody(params={"a","s"},script="a.push(s);") static native void push(JSObject a,String s);
}
