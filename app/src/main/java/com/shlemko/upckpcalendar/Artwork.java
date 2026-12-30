package com.shlemko.upckpcalendar;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.LruCache;
import android.widget.ImageView;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.Scanner;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Offline catalogue. Decode off the UI thread, bounded independently of screen density. */
final class Artwork {
    static final class Work {
        final String id, title, titleEn, credit, creditEn, source, licenseUrl, changes, changesEn;
        final int width, height;
        Work(JSONObject row) throws Exception {
            id = row.getString("id"); title = row.getString("title");
            titleEn=row.optString("title_en","");
            credit = row.getString("artist") + " · " + row.getString("license");
            creditEn=row.has("artist_en")?row.getString("artist_en")+" · "+row.getString("license"):"";
            source = row.getString("source");
            licenseUrl=row.optString("licenseUrl","");
            changes=row.optString("changes","");
            changesEn=row.optString("changes_en","");
            if(row.getString("license").startsWith("CC BY") && (!ExternalLinks.allowed(licenseUrl,true) || changes.isEmpty() || changesEn.isEmpty() || creditEn.isEmpty()))
                throw new IllegalArgumentException("Incomplete artwork attribution: "+id);
            width = row.getInt("width"); height = row.getInt("height");
            if(!id.matches("[a-z0-9_]+")||title.trim().isEmpty()||!ExternalLinks.allowed(source,true)||width<=0||height<=0)
                throw new IllegalArgumentException("Invalid icon metadata: "+id);
        }
    }
    static String title(Work work) {
        return title(work,ChurchDate.language);
    }
    static String title(Work work,java.util.Locale locale) {
        if(!locale.getLanguage().equals("en")) return work.title;
        if(!work.titleEn.isEmpty())return work.titleEn;
        switch(work.id) {
            case "nativity": return "Nativity of Christ";
            case "baptism": return "Theophany";
            case "meeting": return "Meeting of the Lord";
            case "annunciation": return "Annunciation";
            case "peter_paul": return "Apostles Peter and Paul";
            case "transfiguration": return "Transfiguration of the Lord";
            case "dormition": return "Dormition of the Theotokos";
            case "nativity_mary": return "Nativity of the Theotokos";
            case "cross": return "Exaltation of the Precious Cross";
            case "presentation": return "Entry of the Theotokos into the Temple";
            case "nicholas": return "St Nicholas";
            case "palm": return "Entry of the Lord into Jerusalem";
            case "pascha": return "Resurrection of Christ · Descent into Hades";
            case "ascension": return "Ascension of the Lord";
            case "pentecost": return "Descent of the Holy Spirit";
            case "all_saints": return "Synaxis of All Saints";
            case "john": return "St John the Forerunner";
            case "george": return "St George";
            case "basil": return "St Basil the Great";
            case "apostles": return "Synaxis of the Twelve Apostles";
            default: return work.title;
        }
    }
    static String credit(Work work) {
        if(!ChurchDate.language.getLanguage().equals("en")) return work.credit;
        if(!work.creditEn.isEmpty())return work.creditEn;
        return work.credit.replace("Автор невідомий","Unknown artist")
            .replace("Никола Образописов","Nikola Obrazopisov")
            .replace("Майстерня Даниїла Чорного й Андрія Рубльова","Workshop of Daniil Chorny and Andrei Rublev")
            .replace("Монастир Хора · фото","Chora Monastery · photo");
    }
    private static final LinkedHashMap<String, Work> works = new LinkedHashMap<>();
    private static final ExecutorService decoder = Executors.newSingleThreadExecutor();
    private static final LruCache<String,Bitmap> cache = new LruCache<String,Bitmap>(
            (int)Math.min(16L * 1024 * 1024, Runtime.getRuntime().maxMemory()/12)) {
        @Override protected int sizeOf(String key, Bitmap bitmap) { return bitmap.getAllocationByteCount(); }
    };
    static String assetText(Context ctx, String path) {
        try (InputStream stream = ctx.getAssets().open(path); Scanner reader = new Scanner(stream, "UTF-8")) {
            return reader.useDelimiter("\\A").next();
        } catch (Exception e) { return ""; }
    }
    static synchronized java.util.Collection<Work> catalogue(Context ctx) {
        if (works.isEmpty()) {
            try {
                JSONArray all = new JSONArray(assetText(ctx, "art/credits.json"));
                LinkedHashMap<String,Work> loaded=new LinkedHashMap<>();
                for (int i=0; i<all.length(); i++) {
                    try {
                    Work w = new Work(all.getJSONObject(i));
                    if(loaded.containsKey(w.id))throw new IllegalArgumentException("Duplicate icon: "+w.id);
                    try(InputStream in=ctx.getAssets().open("art/"+w.id+".webp")){
                        if(in.read()==-1)throw new java.io.IOException("Empty icon: "+w.id);
                    }
                    loaded.put(w.id,w);
                    } catch (Exception e) { android.util.Log.e("CalendarArt","Invalid entry "+i,e); }
                }
                works.putAll(loaded);
            } catch (Exception e) { android.util.Log.e("CalendarArt","Catalogue",e); }
        }
        return java.util.Collections.unmodifiableList(new java.util.ArrayList<>(works.values()));
    }
    static Work forDate(Context ctx, ChurchDate date) {
        String key = FeastIcon.forDate(date);
        if (key == null) return null;
        catalogue(ctx);
        return works.get(key);
    }
    static java.util.List<Work> additionalWorksForDate(Context ctx,ChurchDate date){
        catalogue(ctx);
        java.util.LinkedHashSet<String> ids=new java.util.LinkedHashSet<>();
        String fixed=FeastIcon.fixedForDate(date);
        if(fixed!=null)ids.add(fixed);
        int md=date.old[1]*100+date.old[2];
        if(md==101)ids.add("basil");
        if(md==1124)ids.add("catherine");
        if(md==1204)ids.add("john_damascus");
        if(md==920)ids.add("michael_chernihiv_theodore");
        if(md==1014)ids.add("nazarius_companions");
        if(md==1028)ids.add("terence_neonilla");
        if(md==1126)ids.add("alypius_stylite");
        if(md==801)ids.add("maccabees_seven");
        if(md==816)ids.add("mandylion_translation");
        if(md==826)ids.add("vyshhorod_icon_meeting");
        if(md==503)ids.add("timothy_mavra");
        if(md==524)ids.add("nicetas_stolpnik");
        if(md==525)ids.add("third_finding_john");
        if(md==624)ids.add("nativity_john_baptist");
        if(md==104)ids.add("seventy_apostles");
        if(md==908)ids.add("kursk_root");
        if(md==104)ids.add("mark_evangelist");
        if(md==104)ids.add("luke_evangelist");
        if(md==104)ids.add("stephen");
        if(md==104)ids.add("nicanor_deacon");
        if(md==104)ids.add("timothy_apostle");
        if(md==104)ids.add("onesimus_apostle");
        if(md==104)ids.add("andronicus_apostle");
        if(md==104)ids.add("jason_sosipater");
        if(md==104)ids.add("carpus_apostle");
        if(md==104)ids.add("aristarchus_pudens_trophimus");
        if(md==130)ids.add("gregory_theologian");
        if(md==130)ids.add("chrysostom");
        if(md==214)ids.add("michael_chernihiv_theodore");
        if(md==313)ids.add("sabinus_martyr");
        if(md==601)ids.add("agapitus_kyiv_caves");
        if(md==630)ids.add("andrew");
        if(md==630)ids.add("james_zebedee");
        if(md==630)ids.add("john_theologian");
        if(md==630)ids.add("thomas_apostle");
        if(md==630)ids.add("matthew_evangelist");
        if(md==630)ids.add("jude_apostle");
        if(md==728)ids.add("nicanor_deacon");
        if(md==730)ids.add("andronicus_apostle");
        if(md==928)ids.add("nikon_kyiv_caves");
        if(md==928)ids.add("eustratius_kyiv_caves");
        if(md==928)ids.add("agapitus_kyiv_caves");
        if(md==1127)ids.add("kursk_root");
        if(md==814)ids.add("theodosius_caves");
        if(md==902)ids.add("theodosius_caves");
        if(md==902)ids.add("anthony_theodosius_chernihiv");
        if(md==723)ids.add("pochaiv_theotokos_vetka");
        if(md==908)ids.add("pochaiv_theotokos_vetka");
        if(md==710)ids.add("anthony_theodosius_chernihiv");
        if(md==503)ids.add("anthony_theodosius_chernihiv");
        if(md==928)ids.add("anthony_theodosius_chernihiv");
        if(md==928)ids.add("nestor_chronicler");
        if(md==1027)ids.add("nestor_chronicler");
        if(md==205)ids.add("theodosius_chernihiv");
        if(md==909)ids.add("theodosius_chernihiv");
        if(md==506)ids.add("job_pochaiv");
        if(md==828)ids.add("job_pochaiv");
        if(md==1028)ids.add("job_pochaiv");
        if(md==928)ids.add("damian_kyiv_caves");
        if(md==1005)ids.add("damian_kyiv_caves");
        if(md==928)ids.add("jeremiah_kyiv_caves");
        if(md==1005)ids.add("jeremiah_kyiv_caves");
        if(md==928)ids.add("matthew_kyiv_caves");
        if(md==1005)ids.add("matthew_kyiv_caves");
        if(md==828)ids.add("theodosius_caves");
        if(md==828)ids.add("ignatius_kyiv_caves");
        if(md==1220)ids.add("ignatius_kyiv_caves");
        if(md==710)ids.add("anthony_kyiv_caves_svensk");
        if(md==902)ids.add("anthony_kyiv_caves_svensk");
        if(md==928)ids.add("anthony_kyiv_caves_svensk");
        if(md==108)ids.add("gregory_wonderworker_kyiv_caves");
        if(md==928)ids.add("gregory_wonderworker_kyiv_caves");
        if(md==227)ids.add("titus_presbyter_kyiv_caves");
        if(md==928)ids.add("titus_presbyter_kyiv_caves");
        if(md==1211)ids.add("nikon_dry_kyiv_caves");
        if(md==928)ids.add("nikon_dry_kyiv_caves");
        if(md==1229)ids.add("mark_theophilus_john_caves");
        if(md==928)ids.add("mark_theophilus_john_caves");
        if(md==1031)ids.add("spyridon_nicodemus_caves");
        if(md==928)ids.add("spyridon_nicodemus_caves");
        ids.remove(FeastIcon.forDate(date));
        java.util.List<Work> result=new java.util.ArrayList<>();
        for(String id:ids){Work work=works.get(id);if(work!=null)result.add(work);}
        return result;
    }
    static Work additionalForDate(Context ctx,ChurchDate date){
        java.util.List<Work> all=additionalWorksForDate(ctx,date);
        return all.isEmpty()?null:all.get(0);
    }
    static void load(ImageView view, Work work, boolean full) { load(view,work,full,()->{}); }
    static void load(ImageView view, Work work, boolean full, Runnable complete) {
        Context ctx = view.getContext().getApplicationContext();
        final String key = work.id + (full ? "-full" : "-page");
        view.setTag(key);
        Bitmap ready = cache.get(key);
        if (ready != null) { view.setImageBitmap(ready); complete.run(); return; }
        decoder.execute(() -> {
            Bitmap bitmap = cache.get(key);
            if (bitmap == null) {
                try (InputStream in = ctx.getAssets().open("art/" + work.id + ".webp")) {
                    BitmapFactory.Options options = new BitmapFactory.Options();
                    int limit = Math.min(960,ctx.getResources().getDisplayMetrics().widthPixels);
                    int sample = 1;
                    if (!full) while (Math.max(work.width,work.height) / (sample*2) >= limit) sample *= 2;
                    options.inSampleSize = sample;
                    bitmap = BitmapFactory.decodeStream(in,null,options);
                    if (bitmap == null) { view.post(()->{if(key.equals(view.getTag()))complete.run();}); return; }
                    cache.put(key, bitmap);
                } catch (java.io.IOException e) { view.post(()->{if(key.equals(view.getTag()))complete.run();}); return; }
            }
            Bitmap decoded = bitmap;
            view.post(() -> { if (view.isAttachedToWindow() && key.equals(view.getTag())) { view.setImageBitmap(decoded); complete.run(); } });
        });
    }
    static void trim() { cache.evictAll(); }
}
