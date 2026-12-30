package com.shlemko.upckpcalendar;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.JsonReader;
import android.util.JsonToken;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.StringReader;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Local-only, user-selected JSON files. No network, private file cache or persistent URI grants. */
public final class LocalBackup {
    private static final String PERSONAL="entries_v1", SAVED="favorite_old_dates";
    private static final ExecutorService IO=Executors.newSingleThreadExecutor();
    private static final Handler MAIN=new Handler(Looper.getMainLooper());
    private LocalBackup(){}

    private static String string(JsonReader in) throws IOException {
        if(in.peek()!=JsonToken.STRING)throw new IOException();
        return in.nextString();
    }
    private static int integer(JsonReader in) throws IOException {
        if(in.peek()!=JsonToken.NUMBER)throw new IOException();
        return Integer.parseInt(in.nextString());
    }
    private static List<PersonalEntry> entries(JsonReader in) throws IOException{
        List<PersonalEntry> records=new ArrayList<>();
        in.beginArray();
        while(in.hasNext()){
            if(records.size()>=PersonalEntry.LIMIT)throw new IOException();
            String id=null,type=null,name=null,saint=null,style=null;
            int jdn=-1;
            Set<String> fields=new HashSet<>();
            in.beginObject();
            while(in.hasNext()){
                String k=in.nextName();
                if(!fields.add(k))throw new IOException();
                switch(k){
                    case "id":id=string(in);break;
                    case "type":type=string(in);break;
                    case "name":name=string(in);break;
                    case "saint":saint=string(in);break;
                    case "style":style=string(in);break;
                    case "jdn":jdn=integer(in);break;
                    default:throw new IOException();
                }
            }
            in.endObject();
            int index=Arrays.asList(BackupData.STYLES).indexOf(style);
            if(fields.size()!=6||index<0||name.length()>PersonalEntry.NAME_LIMIT||saint.length()>PersonalEntry.SAINT_LIMIT)
                throw new IOException();
            records.add(new PersonalEntry(id,type,name,saint,jdn,CalendarStyle.of(index)));
        }
        in.endArray();
        return records;
    }
    private static BackupData decode(byte[] bytes) throws IOException {
        if(bytes.length==0||bytes.length>BackupData.MAX_BYTES)throw new IOException();
        String json=StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
        List<PersonalEntry> list=null;
        List<String> keys=new ArrayList<>();
        try(JsonReader in=new JsonReader(new StringReader(json))){
            Set<String> fields=new HashSet<>();
            in.beginObject();
            while(in.hasNext()){
                String k=in.nextName();
                if(!fields.add(k))throw new IOException();
                switch(k){
                    case "format":if(!BackupData.FORMAT.equals(string(in)))throw new IOException();break;
                    case "version":if(integer(in)!=1)throw new IOException();break;
                    case "entries":list=entries(in);break;
                    case "favourites":
                        in.beginArray();
                        while(in.hasNext()){
                            if(keys.size()>=BackupData.MAX_KEYS)throw new IOException();
                            keys.add(string(in));
                        }
                        in.endArray();break;
                    default:throw new IOException();
                }
            }
            in.endObject();
            if(in.peek()!=JsonToken.END_DOCUMENT||fields.size()!=4||list==null)throw new IOException();
            return new BackupData(list,keys);
        }
    }
    private static JSONArray serialise(BackupData data)throws JSONException{
        JSONArray array=new JSONArray();
        for(PersonalEntry e:data.entries)array.put(new JSONObject().put("id",e.id).put("type",e.type)
            .put("name",e.name).put("saint",e.saint).put("jdn",e.jdn).put("style",BackupData.STYLES[e.style.ordinal()]));
        return array;
    }
    private static byte[] encode(BackupData data)throws JSONException,IOException{
        byte[] bytes=new JSONObject().put("format",BackupData.FORMAT).put("version",1)
                .put("entries",serialise(data)).put("favourites",new JSONArray(data.favourites))
                .toString().getBytes(StandardCharsets.UTF_8);
        if(bytes.length>BackupData.MAX_BYTES)throw new IOException();
        return bytes;
    }
    private static final class Snapshot {
        final SharedPreferences prefs;
        final String raw;
        final Set<String> keys;
        Snapshot(MainActivity a){
            prefs=a.getSharedPreferences("calendar_personal",Context.MODE_PRIVATE);
            raw=prefs.getString(PERSONAL,"[]");
            keys=new HashSet<>(a.favorites());
        }
        BackupData read()throws IOException{
            if(raw==null||raw.length()>BackupData.MAX_BYTES)throw new IOException();
            try(JsonReader in=new JsonReader(new StringReader(raw))){
                List<PersonalEntry> records=entries(in);
                if(in.peek()!=JsonToken.END_DOCUMENT)throw new IOException();
                return new BackupData(records,keys);
            }
        }
        boolean current(MainActivity a){
            return raw.equals(prefs.getString(PERSONAL,"[]"))&&keys.equals(a.favorites());
        }
    }
    private static void secure(CalendarDialog d){
        d.dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        d.show();
    }
    private static boolean english(MainActivity a){return "en".equals(a.date.locale.getLanguage());}
    private static boolean active(MainActivity a){return !a.isFinishing()&&!a.isDestroyed()&&a.date!=null;}
    private static void failure(MainActivity a,boolean en){
        if(active(a))Toast.makeText(a,en?"Could not read or save the backup. Check the file, permissions and available space.":
            "Не вдалося прочитати або зберегти копію. Перевірте файл, дозволи й вільне місце.",Toast.LENGTH_LONG).show();
    }
    static void show(MainActivity a){
        boolean en=english(a);
        CalendarUi ui=a.ui;
        LinearLayout body=ui.page();
        CalendarDialog dialog=new CalendarDialog(a,en?"Local backup":"Резервна копія",ui.scroll(body));
        ui.heading(body,en?"Prayer list, name days and favourites":"Пом’яник, іменини та вибране");
        ui.above(body,ui.body(en?"This JSON file contains names and dates in plain text. Save it to a private folder on your device. Anyone with the file can read it.":
                "Файл JSON містить імена й дати у відкритому вигляді. Збережіть його у приватній теці на пристрої. Кожен, хто має файл, зможе його прочитати.",ui.ink),10);
        ui.above(body,ui.button(en?"Save a copy":"Зберегти копію",()->{
            if(Picker.launch(a,true))dialog.dismiss();
        }),16);
        ui.above(body,ui.metadata(en?"Review the additions before restoring. Existing entries are kept. Maximum file size 2 MiB.":
                "Перед відновленням перегляньте доповнення. Наявні записи збережуться. Розмір файлу до 2 МіБ.",ui.muted),20);
        ui.above(body,ui.button(en?"Choose a backup":"Вибрати копію",()->{
            if(Picker.launch(a,false))dialog.dismiss();
        }),8);
        secure(dialog);
    }
    private static void preview(MainActivity a,Snapshot local,BackupData.Merge changes,String json){
        if(!active(a))return;
        boolean en=english(a);
        CalendarUi ui=a.ui;
        LinearLayout body=ui.page();
        CalendarDialog sheet=new CalendarDialog(a,en?"Review additions":"Перегляд доповнень",ui.scroll(body));
        ui.heading(body,(en?"New entries · ":"Нових записів · ")+changes.added);
        int count=changes.combined.entries.size();
        for(int i=count-changes.added;i<Math.min(count,count-changes.added+5);i++){
            PersonalEntry e=changes.combined.entries.get(i);
            String category=e.type.equals("health")?(en?"For health":"За здоров’я"):
                    e.type.equals("repose")?(en?"For repose":"За упокій"):(en?"Name day":"Іменини");
            ui.above(body,ui.body(e.name+" · "+category,ui.ink),4);
        }
        if(changes.added>5)ui.above(body,ui.metadata((en?"And ":"Ще ")+(changes.added-5),ui.muted),4);
        ui.heading(body,(en?"New favourites · ":"Нових вибраних дат · ")+changes.bookmarks);
        ui.above(body,ui.metadata((en?"Duplicate entries · ":"Повторних записів · ")+changes.duplicates+
                (en?"\nConflicting entries · ":"\nРозбіжностей · ")+changes.conflicts,ui.muted),12);
        ui.above(body,ui.body(en?"Existing records take precedence. Only new items will be added.":
                "Наявні записи мають перевагу. Додамо лише нові записи.",ui.ink),12);
        if(changes.added+changes.bookmarks>0){
            sheet.action(en?"Add new items":"Додати нові записи",()->{
                try{
                    if(!local.current(a)){
                        Toast.makeText(a,en?"The list has changed. Reopen the file.":"Список змінився. Відкрийте файл знову.",Toast.LENGTH_LONG).show();
                    }else{
                        if(changes.added>0)local.prefs.edit().putString(PERSONAL,json).apply();
                        if(changes.bookmarks>0){
                            Set<String> keys=new HashSet<>(local.keys);
                            keys.addAll(changes.combined.favourites);
                            a.prefs.edit().putStringSet(SAVED,keys).apply();
                        }
                        a.refreshSettings();
                        Toast.makeText(a,en?"New items added":"Нові записи додано",Toast.LENGTH_SHORT).show();
                    }
                }catch(RuntimeException e){failure(a,en);}
                sheet.dismiss();
            });
            sheet.secondaryAction(en?"Cancel":"Скасувати",sheet::dismiss);
        }else sheet.action(en?"Close":"Закрити",sheet::dismiss);
        secure(sheet);
    }
    private static byte[] read(Context context,Uri uri)throws IOException {
        try(InputStream in=context.getContentResolver().openInputStream(uri);
                ByteArrayOutputStream buffer=new ByteArrayOutputStream()){
            if(in==null)throw new IOException();
            byte[] block=new byte[8192];
            int n;
            while((n=in.read(block))!=-1){
                if(n>BackupData.MAX_BYTES-buffer.size())throw new IOException();
                buffer.write(block,0,n);
            }
            return buffer.toByteArray();
        }
    }
    @SuppressWarnings("deprecation")
    public static final class Picker extends android.app.Fragment {
        private static final String TAG="calendar-local-copy";
        public Picker(){}
        static boolean launch(MainActivity a,boolean save){
            if(a.getFragmentManager().findFragmentByTag(TAG)!=null)return false;
            Picker picker=new Picker();
            try{
                a.getFragmentManager().beginTransaction().add(picker,TAG).commitNow();
                Intent intent=new Intent(save?Intent.ACTION_CREATE_DOCUMENT:Intent.ACTION_OPEN_DOCUMENT)
                        .addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_LOCAL_ONLY,true)
                        .setType(save?"application/json":"*/*");
                if(save)intent.putExtra(Intent.EXTRA_TITLE,"calendar-backup.json");
                picker.startActivityForResult(intent,save?1:2);
                return true;
            }catch(RuntimeException e){picker.release();failure(a,english(a));return false;}
        }
        private void release(){
            if(isAdded())getFragmentManager().beginTransaction().remove(this).commitAllowingStateLoss();
        }
        @Override public void onActivityResult(int request,int code,Intent intent){
            super.onActivityResult(request,code,intent);
            if(request!=1&&request!=2)return;
            MainActivity a=(MainActivity)getActivity();
            release();
            if(a==null||!active(a)||code!=Activity.RESULT_OK)return;
            boolean en=english(a);
            Uri uri=intent==null?null:intent.getData();
            if(!CalendarPrint.documentDestination(uri)){failure(a,en);return;}
            Context context=a.getApplicationContext();
            Snapshot snapshot;
            try{snapshot=new Snapshot(a);}catch(RuntimeException e){failure(a,en);return;}
            IO.execute(()->{
                try{
                    BackupData local=snapshot.read();
                    if(request==1){
                        byte[] bytes=encode(local);
                        try(OutputStream out=context.getContentResolver().openOutputStream(uri,"wt")){
                            if(out==null)throw new IOException();
                            out.write(bytes);
                        }
                        MAIN.post(()->Toast.makeText(context,en?"Backup saved":"Копію збережено",Toast.LENGTH_SHORT).show());
                    }else{
                        BackupData.Merge plan=new BackupData.Merge(local,decode(read(context,uri)));
                        String raw=serialise(plan.combined).toString();
                        MAIN.post(()->preview(a,snapshot,plan,raw));
                    }
                }catch(Exception invalid){MAIN.post(()->failure(a,en));}
            });
        }
    }
}
