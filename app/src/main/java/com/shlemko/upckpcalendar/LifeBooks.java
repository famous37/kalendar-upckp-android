package com.shlemko.upckpcalendar;

import android.content.Context;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.*;

/** User's own offline reading shelf. Reading an installed entry never requires connectivity. */
final class LifeBooks {
    private LifeBooks(){}
    private static Map<String,String> editions;
    static synchronized Map<String,String> editions(Context context)throws JSONException{
        if(editions!=null)return editions;
        JSONObject links=new JSONObject(Artwork.assetText(context,"saint-links.json"));
        JSONObject aliases=new JSONObject(Artwork.assetText(context,"saint-editions.json"));
        Map<String,String> result=new LinkedHashMap<>();
        List<String> dates=new ArrayList<>();
        for(Iterator<String> k=links.keys();k.hasNext();)dates.add(k.next());
        Collections.sort(dates);
        for(String date:dates){
            JSONObject names=links.getJSONObject(date);
            for(Iterator<String> k=names.keys();k.hasNext();){
                Object id=names.get(k.next());
                if(id instanceof JSONArray){
                    JSONArray group=(JSONArray)id;
                    for(int i=0;i<group.length();i++)register(result,aliases,group.getJSONArray(i).getString(1));
                }else register(result,aliases,(String)id);
            }
        }
        editions=Collections.unmodifiableMap(result);
        return editions;
    }
    private static void register(Map<String,String> entries,JSONObject aliases,String key)throws JSONException{
        String slug=aliases.has(key)?aliases.getString(key):key;
        if(slug.isEmpty())return;
        if(slug.length()>210||!slug.matches("[a-z0-9_-]+(/[a-z0-9_-]+)*"))throw new JSONException("article");
        entries.put(key,slug);
    }
    static File folder(Context c){return new File(c.getNoBackupFilesDir(),"lives-uk-v1");}
    static File file(Context c,String slug){
        return new File(folder(c),slug.replace('/','+')+".json");
    }
    static JSONArray stored(Context c,String slug){
        if(slug==null)return null;
        File target=file(c,slug);
        if(!target.isFile())return null;
        try(InputStream in=new FileInputStream(target)){
            JSONArray result=new JSONArray(read(in,2_000_000));
            if(result.length()>1)return result;
        }catch(IOException|JSONException ignored){ /* A subsequent download may repair this entry. */ }
        return null;
    }
    private static String read(InputStream input,int limit)throws IOException{
        ByteArrayOutputStream output=new ByteArrayOutputStream();
        byte[] buffer=new byte[16384];
        for(int n;(n=input.read(buffer))!=-1;){
            if(n>limit-output.size())throw new IOException();
            output.write(buffer,0,n);
        }
        return output.toString("UTF-8");
    }
    static final class SlowDown extends IOException {}
    static JSONArray save(Context c,String slug)throws IOException{
        JSONArray existing=stored(c,slug);
        if(existing!=null)return existing;
        if(slug==null||!slug.matches("[a-z0-9_-]+(/[a-z0-9_-]+)*"))throw new IOException();
        URL url=new URL("https://blagovist.info/zhytiia-sviatykh/"+slug);
        HttpURLConnection request=(HttpURLConnection)url.openConnection();
        request.setInstanceFollowRedirects(false);
        request.setConnectTimeout(12500);request.setReadTimeout(22500);
        request.setRequestProperty("Accept","text/html");
        request.setRequestProperty("User-Agent","UPCKP-Calendar/4.3 (Android; offline reading)");
        JSONArray article;
        try{
            int status=request.getResponseCode();
            if(status==429||status==503)throw new SlowDown();
            if(status!=200||!String.valueOf(request.getContentType()).startsWith("text/html"))throw new IOException();
            try(InputStream stream=request.getInputStream()){
                article=new JSONArray(LifeArticle.paragraphs(read(stream,3_000_000)));
            }
        }finally{request.disconnect();}
        File dir=folder(c);
        if(!dir.isDirectory()&&!dir.mkdirs()&&!dir.isDirectory())throw new IOException();
        File tmp=File.createTempFile("life-",".part",dir);
        try{
            try(FileOutputStream out=new FileOutputStream(tmp)){
                out.write(article.toString().getBytes(StandardCharsets.UTF_8));
                out.getFD().sync();
            }
            if(!tmp.renameTo(file(c,slug)))throw new IOException();
        }finally{if(tmp.exists()&&!tmp.delete())tmp.deleteOnExit();}
        return article;
    }
}
