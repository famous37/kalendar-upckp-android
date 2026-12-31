package com.shlemko.upckpcalendar;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.LruCache;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import java.io.InputStream;
import java.text.Collator;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import static com.shlemko.upckpcalendar.CalendarUi.*;

/** Reuse the installed historical catalogue, source viewer and disclosure dialog. */
final class IconGallery {
    private final MainActivity a;
    private final CalendarUi ui;
    private final boolean en;
    private final int columns;
    private final List<Row> catalogue = new ArrayList<>(), visible = new ArrayList<>();
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final LruCache<String,Bitmap> cache = new LruCache<String,Bitmap>(4*1024*1024) {
        @Override protected int sizeOf(String id, Bitmap bitmap){return bitmap.getAllocationByteCount();}
    };
    private final ListView list;
    private final EditText search;
    private final TextView count;
    private final Spinner filter,periodFilter;
    private final String[] labels;
    private final LinkedHashSet<Row> chosen=new LinkedHashSet<>();
    private TextView compare,reset;
    private boolean dismissed;
    private static String fold(String s){
        return CalendarIndex.fold(s).replaceAll("[^а-яіїєґa-z0-9]+"," ").trim();
    }
    // Group by the named original publication, never the saint's birthplace.
    static int collection(String source,String artist){
        if(source.contains("Menaion_icon_(17_c."))return 1;
        if(artist.contains("Menologion of Basil II"))return 2;
        if(artist.contains("Kyiv Caves Patericon"))return 3;
        return 4;
    }
    // Keep in sync with gallery.mjs. Dates of photographs, overpainting,
    // the artist's life and ranges across centuries are not artwork dates.
    private static final java.util.regex.Pattern PERIOD=java.util.regex.Pattern.compile(
            "\\b([0-9]{1,2})(?:st|nd|rd|th)[ -]century\\b",java.util.regex.Pattern.CASE_INSENSITIVE);
    static int century(String id,String credit){
        String s=credit.toLowerCase(Locale.ROOT);
        if(s.contains("before ")||s.contains("overpainting")||s.matches(".*[0-9](?:st|nd|rd|th)\\s*(?:–|-(?!century)).*"))return -1;
        java.util.regex.Matcher m=PERIOD.matcher(s);
        if(m.find()){
            int n=Integer.parseInt(m.group(1));
            return m.find()?-1:n;
        }
        if(s.contains("menologion of basil ii")&&(s.contains("circa 985")||s.contains("c. 985")))return 10;
        String year;
        switch(id){
            case "agapitus_kyiv_caves": year="1661"; break;
            case "damian_kyiv_caves": year="1661"; break;
            case "anthony_kyiv_caves_svensk": year="1288"; break;
            case "beheading_john": year="1927"; break;
            case "cursing_fig_tree_roslin": year="1262"; break;
            case "czestochowa_historical_copy": year="1630"; break;
            case "euthymius_great": year="1892"; break;
            case "healing_man_born_blind": year="1686"; break;
            case "ignatius_kyiv_caves": year="1830"; break;
            case "last_supper": year="1497"; break;
            case "leo_catania": year="1818"; break;
            case "luke_evangelist": year="1650"; break;
            case "mark_evangelist": year="1657"; break;
            case "nestor_chronicler": year="1842"; break;
            case "nino": year="1882"; break;
            case "onuphrius_great": year="1662"; break;
            case "pamphilus_caesarea": year="1636"; break;
            case "pokrov": year="1399"; break;
            case "simeon_anna": year="1880"; break;
            case "spyridon": year="1720"; break;
            case "ten_virgins_millais": year="1864"; break;
            case "tryphon": year="1857"; break;
            default:return -1;
        }
        return s.contains(year)?(Integer.parseInt(year)+99)/100:-1;
    }
    private String periodName(int n){
        if(n<9||n>20)return en?"No single century recorded":"Без однозначного датування";
        String[] roman={"IX","X","XI","XII","XIII","XIV","XV","XVI","XVII","XVIII","XIX","XX"};
        return en?n+"th century":roman[n-9]+" ст.";
    }
    static int rank(String title,String other,String all,String query,String[] words){
        if(query.isEmpty() || title.equals(query) || other.equals(query))return 0;
        if(title.startsWith(query) || other.startsWith(query))return 1;
        if(title.contains(query) || other.contains(query))return 2;
        boolean titleOnly=true;
        for(String word:words){
            if(!all.contains(word))return -1;
            if(!title.contains(word) && !other.contains(word))titleOnly=false;
        }
        return titleOnly?3:4;
    }
    private static final class Row {
        final Artwork.Work work;
        final String title,key,alternate,all;
        final int group,period;
        int score;
        Row(Artwork.Work work){
            this.work=work;
            title=Artwork.title(work);
            key=fold(title);
            alternate=fold(title.equals(work.title)?work.titleEn:work.title);
            // The bundled credits end in the licence name. Search the author fields only.
            String credits=work.credit.replaceFirst(" · [^·]+$","")+" "+
                work.creditEn.replaceFirst(" · [^·]+$","")+" "+Artwork.credit(work).replaceFirst(" · [^·]+$","");
            all=key+" "+alternate+" "+fold(credits);
            group=collection(work.source,work.creditEn);
            period=century(work.id,work.creditEn);
        }
    }
    static void show(MainActivity a){new IconGallery(a).open();}
    private IconGallery(MainActivity a){
        this.a=a;ui=a.ui;
        en="en".equals(ChurchDate.language.getLanguage());
        int width=a.getResources().getConfiguration().screenWidthDp;
        float scale=Math.max(1f,a.getResources().getConfiguration().fontScale);
        columns=Math.max(1,Math.min(5,(int)((width-24)/(138f*scale))));
        list=new ListView(a);
        list.setDivider(null);
        list.setItemsCanFocus(true);
        list.setSelector(android.R.color.transparent);
        list.setVerticalScrollBarEnabled(true);
        ui.pad(list,8,0,8,8);
        list.setClipToPadding(false);
        LinearLayout header=ui.column();ui.pad(header,6,8,6,4);
        search=ui.field();
        search.setHint(en?"Title or artist":"Назва або автор");
        search.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
        search.setOnEditorActionListener((v,action,event)->{
            if(action!=android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH)return false;
            ((android.view.inputmethod.InputMethodManager)a.getSystemService(Context.INPUT_METHOD_SERVICE))
                .hideSoftInputFromWindow(v.getWindowToken(),0);
            return true;
        });
        header.addView(search,ui.box(MATCH,WRAP));
        labels=en?new String[]{"All collections","17th-century Menaion","Menologion of Basil II","Kyiv Caves Patericon","Other sources"}:
            new String[]{"Усі збірки","Місяцеслов XVII ст.","Менологій Василія II","Києво-Печерський патерик","Інші джерела"};
        filter=ui.selector(labels,0,en?"Collection":"Збірка");
        ui.above(header,filter,8);
        String[] periods=new String[14];
        periods[0]=en?"All centuries":"Усі століття";
        for(int n=9;n<=20;n++)periods[n-8]=periodName(n);
        periods[13]=periodName(-1);
        periodFilter=ui.selector(periods,0,en?"Century":"Століття");
        ui.above(header,periodFilter,8);
        ui.above(header,ui.metadata(en?"Dates follow the artwork credits. Works without a single documented century are grouped separately.":
                "Датування наведено за описами творів. Якщо в описі немає однозначного датування, століття не вказано.",ui.muted),8);
        count=ui.metadata(en?"Opening gallery…":"Відкриваємо галерею…",ui.muted);
        count.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        ui.above(header,count,10);
        list.addHeaderView(header,null,false);
        list.setAdapter(adapter);
        list.setRecyclerListener(view->{
            if(view.getTag() instanceof Tile[])for(Tile tile:(Tile[])view.getTag())tile.cancel();
        });
    }
    private boolean ready;
    private void open(){
        CalendarDialog dialog=new CalendarDialog(a,en?"Icon gallery":"Галерея ікон",list);
        compare=dialog.action((en?"Compare":"Порівняти")+" · 0/2",this::compareSelected);
        reset=dialog.secondaryAction(en?"Clear selection":"Очистити вибір",()->{chosen.clear();selectionChanged();});
        compare.setEnabled(false);reset.setEnabled(false);
        dialog.dialog.setOnDismissListener(d->{
            dismissed=true;
            worker.shutdownNow();
            cache.evictAll();
        });
        dialog.show();
        search.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){}
            public void afterTextChanged(Editable s){refresh();}
        });
        AdapterView.OnItemSelectedListener listener=new AdapterView.OnItemSelectedListener(){
            @Override public void onItemSelected(AdapterView<?> p,View v,int i,long id){refresh();}
            @Override public void onNothingSelected(AdapterView<?> p){}
        };
        filter.setOnItemSelectedListener(listener);periodFilter.setOnItemSelectedListener(listener);
        worker.execute(()->{
            List<Row> items=new ArrayList<>();
            for(Artwork.Work w:Artwork.catalogue(a.getApplicationContext())){
                if(Thread.currentThread().isInterrupted())return;
                items.add(new Row(w));
            }
            Collator order=Collator.getInstance(en?Locale.ENGLISH:Locale.forLanguageTag("uk"));
            order.setStrength(Collator.PRIMARY);
            items.sort((left,right)->order.compare(left.title,right.title));
            a.runOnUiThread(()->{
                if(dismissed || a.isFinishing() || a.isDestroyed())return;
                catalogue.addAll(items);ready=true;refresh();
            });
        });
    }
    private void refresh(){
        if(!ready || dismissed)return;
        String q=fold(search.getText().toString());
        String[] words=q.split(" ");
        int group=filter.getSelectedItemPosition();
        int period=periodFilter.getSelectedItemPosition();
        visible.clear();
        for(Row row:catalogue){
            if(group>0 && row.group!=group)continue;
            if(period>0&&row.period!=(period==13?-1:period+8))continue;
            row.score=rank(row.key,row.alternate,row.all,q,words);
            if(row.score>=0)visible.add(row);
        }
        visible.sort((x,y)->Integer.compare(x.score,y.score));
        count.setText(visible.isEmpty()?(en?"No icons found. Try another title or collection.":"Ікон не знайдено. Спробуйте іншу назву або збірку."):
            (en?"Icons found · ":"Знайдено ікон · ")+visible.size());
        adapter.notifyDataSetChanged();
        list.setSelection(0);
    }
    private void selectionChanged(){
        compare.setText(a.getString(R.string.compare_selection,chosen.size()));
        compare.setEnabled(chosen.size()==2);
        reset.setEnabled(!chosen.isEmpty());
        adapter.notifyDataSetChanged();
    }
    private void compareSelected(){
        if(chosen.size()!=2||dismissed)return;
        LinearLayout body=ui.page(),images=ui.row();
        body.addView(images,ui.box(MATCH,WRAP));
        CalendarDialog panel=new CalendarDialog(a,en?"Icon comparison":"Порівняння ікон",ui.scroll(body));
        int order=0;
        for(Row row:chosen){
            Artwork.Work w=row.work;
            String heading=(++order)+" · "+row.title;
            LinearLayout tile=ui.column();
            LinearLayout.LayoutParams pos=ui.flex();
            pos.setMargins(ui.dp(3),0,ui.dp(3),0);
            images.addView(tile,pos);
            ImageView art=new ImageView(a);
            art.setScaleType(ImageView.ScaleType.FIT_CENTER);
            tile.addView(art,ui.box(MATCH,Math.min(330,Math.max(165,a.getResources().getConfiguration().screenWidthDp/2))));
            ui.above(tile,ui.body(heading,ui.ink),6);
            tile.setFocusable(true);tile.setContentDescription(heading);
            tile.setOnClickListener(v->IconViewer.open(a,w));
            art.post(()->{if(art.isAttachedToWindow())Artwork.load(art,w,false);});
            ui.heading(body,heading);
            ui.above(body,ui.metadata(periodName(row.period)+(row.group<4?" · "+labels[row.group]:""),ui.muted),6);
            TextView credit=ui.body(Artwork.credit(w),ui.ink);
            credit.setTextIsSelectable(true);
            ui.above(body,credit,6);
            String changes=en?w.changesEn:w.changes;
            if(!changes.isEmpty())ui.above(body,ui.metadata(changes,ui.muted),6);
            body.addView(ui.link(0,en?"Source":"Джерело","",()->ExternalLinks.open(a,w.source)));
            if(ExternalLinks.allowed(w.licenseUrl,true))
                body.addView(ui.link(0,en?"License":"Ліцензія","",()->ExternalLinks.open(a,w.licenseUrl)));
            body.addView(ui.link(0,en?"Remove from comparison":"Вилучити з порівняння","",()->{
                chosen.remove(row);selectionChanged();panel.dismiss();
            }));
        }
        panel.action(en?"Back to gallery":"Повернутися до галереї",panel::dismiss);
        panel.show();
    }
    private final BaseAdapter adapter=new BaseAdapter(){
        @Override public int getCount(){return (visible.size()+columns-1)/columns;}
        @Override public Object getItem(int i){return visible.get(i*columns);}
        @Override public long getItemId(int i){return i;}
        @Override public boolean areAllItemsEnabled(){return false;}
        @Override public boolean isEnabled(int position){return false;}
        @Override public View getView(int pos,View recycled,ViewGroup parent){
            LinearLayout strip=(LinearLayout)recycled;
            if(strip==null){
                strip=ui.row();strip.setGravity(Gravity.TOP);
                Tile[] tiles=new Tile[columns];
                strip.setTag(tiles);
                for(int i=0;i<columns;i++){
                    Tile tile=new Tile();tiles[i]=tile;
                    LinearLayout.LayoutParams slot=ui.flex();
                    int pad=ui.dp(4);slot.setMargins(pad,pad,pad,pad);
                    strip.addView(tile.card,slot);
                }
            }
            Tile[] tiles=(Tile[])strip.getTag();
            for(int i=0;i<columns;i++){
                int index=pos*columns+i;
                tiles[i].bind(index<visible.size()?visible.get(index):null);
            }
            return strip;
        }
    };
    private final class Tile {
        final LinearLayout card=ui.column(), target=ui.column();
        final ImageView art=new ImageView(a);
        final TextView title=ui.serif("",BODY_SP,ui.ink);
        final ImageButton info;
        final CheckBox pick=new CheckBox(a);
        Row current;
        Future<?> pending;
        Tile(){
            ui.card(card);
            target.setFocusable(true);target.setBackground(ui.pressed(0,CARD_RADIUS,0));ui.singleFeedback(target);
            ui.pad(target,6,6,6,0);
            art.setScaleType(ImageView.ScaleType.FIT_CENTER);
            art.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            title.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            target.addView(art,ui.box(MATCH,168));ui.above(target,title,8);
            target.setOnClickListener(v->{if(current!=null)IconViewer.open(a,current.work);});
            card.addView(target,ui.box(MATCH,WRAP));
            pick.setText(en?"Compare":"Порівняти");
            pick.setTextColor(ui.ink);pick.setMinHeight(ui.dp(TOUCH));
            pick.setOnClickListener(v->{
                if(current==null)return;
                if(chosen.contains(current))chosen.remove(current);
                else if(chosen.size()<2)chosen.add(current);
                selectionChanged();
            });
            card.addView(pick,ui.box(MATCH,WRAP));
            info=ui.icon(R.drawable.ic_info,ui.accent,en?"Details":"Відомості",()->{
                if(current!=null)IconViewer.showDetails(a,current.work);
            });
            LinearLayout.LayoutParams end=ui.box(TOUCH,TOUCH);end.gravity=Gravity.END;
            card.addView(info,end);
        }
        void cancel(){
            if(pending!=null)pending.cancel(true);
            pending=null;current=null;art.setImageDrawable(null);
        }
        void bind(Row item){
            cancel();current=item;
            card.setVisibility(item==null?View.INVISIBLE:View.VISIBLE);
            if(item==null||dismissed)return;
            title.setText(item.title);
            pick.setChecked(chosen.contains(item));
            pick.setEnabled(pick.isChecked()||chosen.size()<2);
            pick.setContentDescription((en?"Compare · ":"Порівняти · ")+item.title);
            target.setContentDescription(item.title);
            info.setContentDescription((en?"About the icon · ":"Відомості про ікону · ")+item.title);
            Bitmap cached=cache.get(item.work.id);
            if(cached!=null){art.setImageBitmap(cached);return;}
            pending=worker.submit(()->{
                Bitmap decoded=thumbnail(item.work);
                if(Thread.currentThread().isInterrupted())return;
                a.runOnUiThread(()->{
                    if(dismissed||current!=item||a.isDestroyed())return;
                    if(decoded!=null)art.setImageBitmap(decoded);
                    else art.setImageResource(R.drawable.ic_info);
                });
            });
        }
    }
    private Bitmap thumbnail(Artwork.Work work){
        Bitmap prior=cache.get(work.id);
        if(prior!=null)return prior;
        try(InputStream in=a.getAssets().open("art/"+work.id+".webp")){
            BitmapFactory.Options opts=new BitmapFactory.Options();opts.inSampleSize=1;
            while(Math.max(work.width,work.height)/opts.inSampleSize>480)opts.inSampleSize*=2;
            Bitmap image=BitmapFactory.decodeStream(in,null,opts);
            if(image!=null&&!Thread.currentThread().isInterrupted())cache.put(work.id,image);
            return image;
        }catch(java.io.IOException unavailable){return null;}
    }
}
