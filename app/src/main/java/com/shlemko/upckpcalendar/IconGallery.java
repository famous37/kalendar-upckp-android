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
    private final Spinner filter;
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
        final int group;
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
        String[] labels=en?new String[]{"All collections","17th-century Menaion","Menologion of Basil II","Kyiv Caves Patericon","Other sources"}:
            new String[]{"Усі збірки","Місяцеслов XVII ст.","Менологій Василія II","Києво-Печерський патерик","Інші джерела"};
        filter=ui.selector(labels,0,en?"Collection":"Збірка");
        ui.above(header,filter,8);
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
        filter.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
            @Override public void onItemSelected(AdapterView<?> p,View v,int i,long id){refresh();}
            @Override public void onNothingSelected(AdapterView<?> p){}
        });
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
        visible.clear();
        for(Row row:catalogue){
            if(group>0 && row.group!=group)continue;
            row.score=rank(row.key,row.alternate,row.all,q,words);
            if(row.score>=0)visible.add(row);
        }
        visible.sort((x,y)->Integer.compare(x.score,y.score));
        count.setText(visible.isEmpty()?(en?"No icons found. Try another title or collection.":"Ікон не знайдено. Спробуйте іншу назву або збірку."):
            (en?"Icons found · ":"Знайдено ікон · ")+visible.size());
        adapter.notifyDataSetChanged();
        list.setSelection(0);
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
        Row current;
        Future<?> pending;
        Tile(){
            ui.card(card);
            target.setFocusable(true);target.setBackground(ui.pressed(0,CARD_RADIUS,0));
            ui.pad(target,6,6,6,0);
            art.setScaleType(ImageView.ScaleType.FIT_CENTER);
            art.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            title.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            target.addView(art,ui.box(MATCH,168));ui.above(target,title,8);
            target.setOnClickListener(v->{if(current!=null)IconViewer.open(a,current.work);});
            card.addView(target,ui.box(MATCH,WRAP));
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
