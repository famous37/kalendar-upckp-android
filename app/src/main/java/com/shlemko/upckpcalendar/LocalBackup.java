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
import java.util.Map;
import java.util.LinkedHashMap;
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
    private static Map<String,Object> group(JsonReader in)throws IOException{
        Map<String,Object> values=new LinkedHashMap<>();
        in.beginObject();
        while(in.hasNext()){
            String k=in.nextName();
            if(values.size()>=13||values.containsKey(k))throw new IOException();
            switch(in.peek()){
                case BOOLEAN:values.put(k,in.nextBoolean());break;
                case NUMBER:values.put(k,integer(in));break;
                case STRING:values.put(k,string(in));break;
                case BEGIN_ARRAY:
                    List<String> keys=new ArrayList<>();
                    in.beginArray();
                    while(in.hasNext()){
                        if(keys.size()>=DaySections.KEYS.size())throw new IOException();
                        keys.add(string(in));
                    }
                    in.endArray();values.put(k,keys);break;
                default:throw new IOException();
            }
        }
        in.endObject();
        return values;
    }
    static BackupData decode(byte[] bytes) throws IOException {
        if(bytes.length==0||bytes.length>BackupData.MAX_BYTES)throw new IOException();
        String json=StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
        int version=0;
        Map<String,Object> settings=null,daily=null,alerts=null;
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
                    case "version":version=integer(in);break;
                    case "settings":settings=group(in);break;
                    case "daily":daily=group(in);break;
                    case "alerts":alerts=group(in);break;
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
            if(in.peek()!=JsonToken.END_DOCUMENT||list==null||!fields.contains("format")||!fields.contains("favourites"))
                throw new IOException();
            if(version==1&&fields.size()==4)return new BackupData(list,keys);
            if(version!=BackupData.VERSION||fields.size()!=7)throw new IOException();
            return new BackupData(list,keys,new BackupOptions(settings,daily,alerts));
        }
    }
    private static JSONArray serialise(BackupData data)throws JSONException{
        JSONArray array=new JSONArray();
        for(PersonalEntry e:data.entries)array.put(new JSONObject().put("id",e.id).put("type",e.type)
            .put("name",e.name).put("saint",e.saint).put("jdn",e.jdn).put("style",BackupData.STYLES[e.style.ordinal()]));
        return array;
    }
    static byte[] encode(BackupData data)throws JSONException,IOException{
        BackupOptions o=data.options;
        JSONObject root=new JSONObject().put("format",BackupData.FORMAT).put("version",o==null?1:BackupData.VERSION)
                .put("entries",serialise(data)).put("favourites",new JSONArray(data.favourites));
        if(o!=null)root.put("settings",new JSONObject(o.settings)).put("daily",new JSONObject(o.daily))
                .put("alerts",new JSONObject(o.alerts));
        byte[] bytes=root.toString().getBytes(StandardCharsets.UTF_8);
        if(bytes.length>BackupData.MAX_BYTES)throw new IOException();
        return bytes;
    }
    private static final class Snapshot {
        final SharedPreferences prefs;
        final String raw;
        final Set<String> keys;
        final BackupOptions options;
        Snapshot(MainActivity a){
            prefs=a.getSharedPreferences("calendar_personal",Context.MODE_PRIVATE);
            raw=prefs.getString(PERSONAL,"[]");
            keys=new HashSet<>(a.favorites());
            options=BackupPreferences.read(a);
        }
        BackupData read()throws IOException{
            if(raw==null||raw.length()>BackupData.MAX_BYTES)throw new IOException();
            try(JsonReader in=new JsonReader(new StringReader(raw))){
                List<PersonalEntry> records=entries(in);
                if(in.peek()!=JsonToken.END_DOCUMENT)throw new IOException();
                return new BackupData(records,keys,options);
            }
        }
        boolean current(MainActivity a){
            BackupOptions now=BackupPreferences.read(a);
            return raw.equals(prefs.getString(PERSONAL,"[]"))&&keys.equals(a.favorites())
                    &&options.settings.equals(now.settings)&&options.daily.equals(now.daily)&&options.alerts.equals(now.alerts);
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
        CalendarDialog dialog=CalendarDialog.panel(a,en?"Local backup":"Резервна копія",ui.scroll(body));
        ui.heading(body,en?"Prayer list, name days, favourites, settings and reminders":"Пом’яник, іменини, вибране, налаштування й нагадування");
        ui.above(body,ui.body(en?"The calendar stores these records on this device. Save a copy before changing devices, clearing app data or uninstalling the app.":
                "Календар зберігає записи на цьому пристрої. Перш ніж змінити пристрій, очистити дані чи видалити застосунок, збережіть копію.",ui.ink),10);
        ui.above(body,ui.body(en?"The JSON file is not encrypted. Anyone with the file can read the names and dates. Choose a private folder with cloud sync turned off.":
                "Файл JSON не зашифровано. Кожен, хто має доступ до файлу, може прочитати імена й дати. Виберіть приватну теку без хмарної синхронізації.",ui.ink),10);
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
    private static void preview(MainActivity a,Snapshot local,BackupData.Merge changes,String json,BackupOptions options){
        if(!active(a))return;
        boolean en=english(a);
        CalendarUi ui=a.ui;
        LinearLayout body=ui.page();
        CalendarDialog sheet=CalendarDialog.panel(a,en?"Review additions":"Перегляд доповнень",ui.scroll(body));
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
        boolean additions=changes.added+changes.bookmarks>0;
        CalendarToggle records=ui.toggle(en?"Add new entries and favourites":"Додати нові записи та вибране","",additions);
        CalendarToggle display=ui.toggle(en?"Replace display, language and day layout":"Замінити оформлення, мову й вигляд дня",
                options==null?"":options.displayLabel(en),false);
        CalendarToggle daily=ui.toggle(en?"Restore daily reminder":"Відновити щоденне нагадування",
                options==null?"":options.dailyLabel(en),false);
        CalendarToggle alerts=ui.toggle(en?"Replace ICS export choices":"Замінити параметри експорту ICS",
                options==null?"":options.alertLabel(en),false);
        if(options!=null){
            ui.heading(body,en?"Choose what to restore":"Що відновити");
            if(additions)body.addView(records);
            body.addView(display);body.addView(daily);body.addView(alerts);
            ui.above(body,ui.metadata(en?"Only the daily reminder switch can change notifications. Personal dates require consent for each ICS export.":
                    "Сповіщення зміняться лише за вибору щоденного нагадування. Для особистих дат щоразу потрібна згода на експорт ICS.",ui.muted),8);
        }
        if(additions||options!=null){
            String label=options==null?(en?"Add new items":"Додати нові записи"):(en?"Apply selection":"Застосувати вибране");
            sheet.action(label,()->{
                try{
                    boolean add=records.isChecked(),settings=display.isChecked(),alarm=daily.isChecked(),ics=alerts.isChecked();
                    if(!add&&!settings&&!alarm&&!ics){
                        Toast.makeText(a,en?"Choose what to restore.":"Виберіть, що відновити.",Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if(!local.current(a)){
                        Toast.makeText(a,en?"Data has changed. Reopen the file.":"Дані змінилися. Відкрийте файл знову.",Toast.LENGTH_LONG).show();
                        sheet.dismiss();return;
                    }
                    if(alarm&&Boolean.TRUE.equals(options.enabled)&&!DailyReminder.allowed(a)){
                        Toast.makeText(a,en?"Allow notifications in Android settings or deselect the daily reminder.":
                            "Дозвольте сповіщення в налаштуваннях Android або зніміть вибір щоденного нагадування.",Toast.LENGTH_LONG).show();
                        return;
                    }
                    SharedPreferences.Editor edit=a.prefs.edit();
                    if(add&&changes.bookmarks>0){
                        Set<String> keys=new HashSet<>(local.keys);
                        keys.addAll(changes.combined.favourites);
                        edit.putStringSet(SAVED,keys);
                    }
                    if(settings)BackupPreferences.writeSettings(edit,options);
                    if(ics)BackupPreferences.saveAlerts(edit,options.alertTime,options.lead,options.exportMask(),options.parish);
                    if(alarm){
                        edit.putInt("reminder_minutes",options.dailyTime);
                        if(options.enabled!=null)edit.putBoolean("daily_reminder",options.enabled);
                    }
                    if(add&&changes.added>0)local.prefs.edit().putString(PERSONAL,json).apply();
                    edit.apply();
                    if(alarm)DailyReminder.schedule(a);
                    sheet.dismiss();
                    Toast.makeText(a,en?"Selected data restored":"Вибрані дані відновлено",Toast.LENGTH_SHORT).show();
                    if(settings){CalendarWidget.refreshAll(a);a.recreate();}
                    else a.refreshSettings();
                }catch(RuntimeException e){failure(a,en);sheet.dismiss();}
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
                        BackupData incoming=decode(read(context,uri));
                        BackupData.Merge plan=new BackupData.Merge(local,incoming);
                        String raw=serialise(plan.combined).toString();
                        MAIN.post(()->preview(a,snapshot,plan,raw,incoming.options));
                    }
                }catch(Exception invalid){MAIN.post(()->failure(a,en));}
            });
        }
    }
}
