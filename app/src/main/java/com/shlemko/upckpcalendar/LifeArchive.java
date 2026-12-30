package com.shlemko.upckpcalendar;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.util.JsonReader;
import android.util.JsonWriter;
import android.widget.Toast;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;
import org.json.*;

/** Portable reading copy for the user's devices. No settings, dates or personal data. */
final class LifeArchive {
    private static final ExecutorService IO=Executors.newSingleThreadExecutor();
    static final int SAVE=7430,LOAD=7431;
    private LifeArchive(){}
    static void choose(MainActivity a,boolean save){
        Intent intent=new Intent(save?Intent.ACTION_CREATE_DOCUMENT:Intent.ACTION_OPEN_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_LOCAL_ONLY,true)
                .setType(save?"application/json":"*/*");
        if(save)intent.putExtra(Intent.EXTRA_TITLE,"Lives-UA.json");
        try{a.startActivityForResult(intent,save?SAVE:LOAD);}
        catch(RuntimeException e){message(a,-1);}
    }
    private static void message(MainActivity a,int n){
        if(a.isFinishing()||a.isDestroyed())return;
        boolean en="en".equals(CalendarPreferences.language(a).getLanguage());
        Toast.makeText(a,n<0?(en?"Could not open the collection.":"Не вдалося відкрити збірку."):
                (en?"Lives in this copy · ":"Житій у копії · ")+n,Toast.LENGTH_LONG).show();
    }
    static void result(MainActivity a,int request,int result,Intent intent){
        if(result!=Activity.RESULT_OK||intent==null)return;
        Uri uri=intent.getData();
        if(!CalendarPrint.documentDestination(uri)){message(a,-1);return;}
        Context c=a.getApplicationContext();
        IO.execute(()->{
            try{
                int count=request==SAVE?write(c,uri):read(c,uri);
                a.runOnUiThread(()->message(a,count));
            }catch(Exception error){a.runOnUiThread(()->message(a,-1));}
        });
    }
    private static int write(Context c,Uri uri)throws IOException,JSONException{
        int count=0;
        try(OutputStream out=c.getContentResolver().openOutputStream(uri,"wt")){
            if(out==null)throw new IOException();
            try(JsonWriter json=new JsonWriter(new BufferedWriter(new OutputStreamWriter(out,StandardCharsets.UTF_8)))){
                json.beginObject();
                for(String slug:LifeDownloadWorker.books(c)){
                    JSONArray article=LifeBooks.stored(c,slug);
                    if(article==null)continue;
                    json.name(slug).beginArray();
                    for(int i=0;i<article.length();i++)json.value(article.getString(i));
                    json.endArray();count++;
                }
                json.endObject();
            }
        }
        return count;
    }
    private static int read(Context c,Uri uri)throws IOException,JSONException{
        File dir=new File(c.getCacheDir(),"reading-import");
        if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException();
        Set<String> known=new HashSet<>(LifeDownloadWorker.books(c));
        Map<String,File> staged=new LinkedHashMap<>();
        try{
            try(InputStream input=c.getContentResolver().openInputStream(uri)){
                if(input==null)throw new IOException();
                try(JsonReader json=new JsonReader(new BufferedReader(new InputStreamReader(new Limited(input),StandardCharsets.UTF_8)))){
                    json.beginObject();
                    while(json.hasNext()){
                        String slug=json.nextName();
                        if(!known.remove(slug))throw new IOException();
                        JSONArray entry=new JSONArray();
                        int chars=0;
                        json.beginArray();
                        while(json.hasNext()){
                            if(json.peek()!=android.util.JsonToken.STRING)throw new IOException();
                            String line=json.nextString().trim();
                            chars+=line.length();
                            if(chars>401000||entry.length()>=2500||line.isEmpty()||
                                    line.contains("<")||line.contains("://")||(entry.length()==0&&chars>600))throw new IOException();
                            entry.put(line);
                        }
                        json.endArray();
                        if(entry.length()<2)throw new IOException();
                        File file=File.createTempFile("book-",".tmp",dir);
                        staged.put(slug,file);
                        try(FileOutputStream out=new FileOutputStream(file)){
                            out.write(entry.toString().getBytes(StandardCharsets.UTF_8));
                        }
                    }
                    json.endObject();
                    if(staged.isEmpty()||json.peek()!=android.util.JsonToken.END_DOCUMENT)throw new IOException();
                }
            }
            File shelf=LifeBooks.folder(c);
            if(!shelf.isDirectory()&&!shelf.mkdirs()&&!shelf.isDirectory())throw new IOException();
            for(Map.Entry<String,File> item:staged.entrySet()){
                if(LifeBooks.stored(c,item.getKey())!=null)continue;
                if(!item.getValue().renameTo(LifeBooks.file(c,item.getKey())))throw new IOException();
            }
            return staged.size();
        }finally{
            for(File f:staged.values())if(f.exists()&&!f.delete())f.deleteOnExit();
        }
    }
    private static final class Limited extends FilterInputStream {
        int remaining=48*1024*1024;
        Limited(InputStream stream){super(stream);}
        @Override public int read()throws IOException{
            if(--remaining<0)throw new IOException();
            return super.read();
        }
        @Override public int read(byte[] b,int off,int len)throws IOException{
            if(remaining<=0)throw new IOException();
            int n=super.read(b,off,Math.min(len,remaining));
            if(n>0)remaining-=n;
            return n;
        }
    }
}
