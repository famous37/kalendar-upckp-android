package com.shlemko.upckpcalendar;

import android.app.Activity;
import android.app.Fragment;
import android.content.Context;
import android.content.Intent;
import android.graphics.*;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Only public calendar data and explicitly typed card content enter the PNG. The picker fragment
 * carries a small immutable render specification, not a bitmap or a file path. */
@SuppressWarnings("deprecation")
public final class ShareCard extends Fragment {
    private static final int[][] SIZES={{1080,1080},{1080,1350},{1080,1920},{3840,2160}};
    private static final int REQUEST=478;
    private static final ExecutorService WORK=Executors.newSingleThreadExecutor();
    private static final Handler MAIN=new Handler(Looper.getMainLooper());
    private static final String TAG="postcardDestination";
    // The exact image on screen can be written without a second allocation.
    // Android may recreate the picker, so also retain its small render recipe.
    private Bitmap prepared;
    public ShareCard(){}

    static void show(MainActivity a){
        edit(a,a.date,0,new Bundle());
    }
    static void show(MainActivity a,ChurchDate date,int selectedContent){
        Bundle draft=new Bundle();draft.putBoolean("fromQuotes",true);
        edit(a,date,selectedContent,draft);
    }
    static void fromThought(MainActivity a,ChurchDate date){
        Bundle draft=new Bundle();draft.putBoolean("fromThought",true);
        edit(a,date,2,draft);
    }
    static void restore(MainActivity a,Bundle draft){
        if(draft==null)return;
        ChurchDate day=new ChurchDate(CalendarMath.clampSupported(draft.getInt("day",a.date.jdn)));
        if(draft.getBoolean("fromQuotes"))DailyBibleQuote.open(a,day);
        else if(draft.getBoolean("fromThought"))PatristicThought.open(a,day);
        edit(a,day,draft.getInt("mode"),draft);
    }
    private static void edit(MainActivity a,ChurchDate date,int selectedContent,Bundle draft){
        Bundle spec=specification(a,date);
        boolean en=spec.getBoolean("en");
        List<String[]> hymns;
        try{hymns=troparia(ServiceTexts.forDay(date.jdn,date.calendarStyle,en),en);}
        catch(RuntimeException unavailable){hymns=Collections.emptyList();}
        new Preview(a,date,spec,hymns,selectedContent,draft).show();
    }
    static Bundle specification(MainActivity a,ChurchDate date){
        CalendarData.Day record=date.record(a.data);
        boolean en=date.locale.getLanguage().equals("en");
        Bundle spec=new Bundle();
        spec.putBoolean("en",en);
        String brand=en?"Orthodox Church Calendar":"Церковний календар";
        spec.putString("brand",brand.toUpperCase(date.locale));
        String title=String.join(" · ",CommemorationUi.titles(date,record));
        if(title.isEmpty())title=record.saints.isEmpty()?brand:record.saints.get(0);
        spec.putString("title",title);
        spec.putString("date",date.weekday()+" · "+ChurchDate.full(date.civil,date.locale));
        spec.putString("church",a.getResources().getStringArray(R.array.calendar_styles)[date.calendarStyle.ordinal()]
                +(Arrays.equals(date.old,date.civil)?"":" · "+ChurchDate.full(date.old,date.locale)));
        spec.putString("iso",String.format(Locale.ROOT,"%04d-%02d-%02d",date.civil[0],date.civil[1],date.civil[2]));
        Artwork.Work art=Artwork.forDate(a,date);
        if(art!=null){
            spec.putString("art",art.id);
            String credit=Artwork.credit(art);
            if(!art.licenseUrl.isEmpty())credit+=" · "+art.source+" · "+art.licenseUrl+" · "+(en?art.changesEn:art.changes);
            spec.putString("credit",credit);
        }
        return spec;
    }
    static boolean dailyQuotation(Context context,ChurchDate date,boolean fathers,Bundle target){
        boolean en="en".equals(date.locale.getLanguage());
        target.remove("quoteCredit");
        if(fathers){
            PatristicThought.Quote q=PatristicThought.forDate(context,date);
            if(q==null)return false;
            target.putString("title",q.text(en));
            target.putString("caption",q.citation(en));
            if(q.shareAttribution!=null)target.putString("quoteCredit",q.shareAttribution.citation(q.id,en));
            target.putString("brand",en?"CHURCH FATHERS":"ОТЦІ ЦЕРКВИ");
        }else{
            BibleQuoteCycle.Quote q=BibleQuoteCycle.select(date.jdn,date.calendarStyle,en);
            target.putString("title",q.text);
            target.putString("caption",q.citation(en));
            target.putString("brand",en?"HOLY SCRIPTURE":"СВЯТЕ ПИСЬМО");
        }
        return true;
    }
    // Match HymnCycle.append's exact heading. Plural rubrics, kontakia and
    // unlabelled material must never be substituted for a day troparion.
    static List<String[]> troparia(List<ServiceTexts.Section> groups,boolean en){
        List<String[]> out=new ArrayList<>();
        Set<String> seen=new HashSet<>();
        String marker=en?"Troparion · tone [1-8]":"Тропар · глас [1-8]";
        for(ServiceTexts.Section group:groups){
            List<String> rows=group.rows;
            for(int i=0;i+1<rows.size();i++){
                String caption=rows.get(i),title=rows.get(i+1);
                if(caption.matches(marker)&&!title.trim().isEmpty()&&seen.add(caption+"\n"+title))
                    out.add(new String[]{caption,title});
            }
        }
        return out;
    }
    private static String clean(String text){
        return text.replaceAll("[\\x00-\\x1f\\x7f\\u200b\\u202a-\\u202e\\u2066-\\u2069]"," ")
                .replaceAll("[\\s\\p{Z}]+"," ").trim();
    }
    // Only the active mode contributes user-entered text. No lookup in saved names.
    static String message(Bundle data,int mode,String quotation,String source,String name,List<String[]> hymns){
        boolean en=data.getBoolean("en");
        if(mode==0)return "";
        if(mode==1){
            quotation=clean(quotation);source=clean(source);
            if(quotation.isEmpty()||quotation.length()>240||source.isEmpty()||source.length()>90)
                return en?"Enter a quotation (up to 240 characters) and its source (up to 90).":
                        "Введіть цитату (до 240 знаків) і її джерело (до 90).";
            data.putString("title",en?"“"+quotation+"”":"«"+quotation+"»");
            data.putString("caption","— "+source);
        }else if(mode==2){
            name=clean(name);
            if(name.isEmpty()||name.length()>40)return en?"Enter a name (up to 40 characters).":"Введіть ім’я (до 40 знаків).";
            data.putString("title",(en?"Happy name day, ":"З іменинами, ")+name+"!");
            data.putString("caption",en?"May God grant you many years!":"Нехай Господь дарує Вам многії літа!");
        }else{
            if(mode<3||mode-3>=hymns.size())return en?"Troparion unavailable.":"Тропар недоступний.";
            String[] hymn=hymns.get(mode-3);
            data.putString("title",hymn[1]);
            data.putString("caption",hymn[0]);
        }
        return "";
    }

    private static String failure(boolean en){
        return en?"Unable to save the card. Check available space or choose a smaller size.":
                "Не вдалося зберегти листівку. Перевірте вільне місце або виберіть менший формат.";
    }
    private static final class Preview {
        private final MainActivity a;
        private final Bundle spec;
        private final boolean en;
        private final CalendarUi ui;
        private final CalendarDialog panel;
        private final Spinner format,mode;
        private final List<String[]> hymns;
        private final EditText quotation,source,name;
        private final LinearLayout quoteFields,nameFields;
        private final Runnable delayed=this::refresh;
        private final CalendarToggle icon;
        private final ChurchDate date;
        private Bitmap current;
        private final TextView save,open,status;
        private final ImageView image;
        private volatile int generation;
        private Bundle rendered;
        Preview(MainActivity a,ChurchDate date,Bundle spec,List<String[]> hymns,int selectedContent,Bundle draft){
            this.date=date;
            this.hymns=hymns;
            this.a=a;this.spec=spec;en=spec.getBoolean("en");ui=a.ui;
            LinearLayout body=ui.page();
            String[] options=en?new String[]{"Square","Portrait","Story","Landscape 4K"}:
                    new String[]{"Квадрат","Вертикальна","Історія","Альбомна 4K"};
            for(int i=0;i<options.length;i++)options[i]+=" · "+SIZES[i][0]+" × "+SIZES[i][1];
            String label=en?"Format":"Формат";
            format=ui.selector(options,draft.getInt("format"),label);format.setTag("card_format");
            String content=en?"Content":"Зміст";
            String[] modes=new String[5+hymns.size()];
            modes[0]=en?"Calendar day":"Подія дня";
            modes[1]=en?"Holy Scripture":"Святе Письмо";
            modes[2]=en?"Church Fathers":"Отці Церкви";
            modes[3]=en?"Your quotation":"Власна цитата";
            modes[4]=en?"Name day greeting":"Привітання з іменинами";
            for(int i=0;i<hymns.size();i++)
                modes[i+5]=hymns.get(i)[0]+(hymns.size()>1?" · "+(i+1)+"/"+hymns.size():"");
            mode=ui.selector(modes,selectedContent<modes.length?selectedContent:0,content);mode.setTag("card_content");
            PrintFormUi.addField(ui,body,content,mode);
            quoteFields=ui.column();nameFields=ui.column();
            quoteFields.setVisibility(View.GONE);nameFields.setVisibility(View.GONE);
            ui.above(body,quoteFields,10);ui.above(body,nameFields,10);
            quotation=field(quoteFields,en?"Quotation · up to 240 characters":"Цитата · до 240 знаків",true);
            source=field(quoteFields,en?"Source · up to 90 characters":"Джерело · до 90 знаків",false);
            name=field(nameFields,en?"Name · up to 40 characters":"Ім’я у кличному відмінку · до 40 знаків",false);
            quotation.setTag("card_quotation");source.setTag("card_source");name.setTag("card_name");
            PrintFormUi.addField(ui,body,label,format);
            icon=ui.toggle(en?"Include icon":"З іконою","",
                spec.containsKey("art")&&draft.getBoolean("icon",CalendarPreferences.readBoolean(a.prefs,"show_icons",true)));
            quotation.setText(draft.getString("quote",""));source.setText(draft.getString("source",""));
            name.setText(draft.getString("name",""));
            icon.setTag("card_icon");
            if(spec.containsKey("art"))ui.above(body,icon,6);
            status=ui.metadata("",ui.muted);ui.above(body,status,8);
            status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
            image=new ImageView(a);image.setTag("card_preview");
            image.setScaleType(ImageView.ScaleType.FIT_CENTER);image.setAdjustViewBounds(true);
            image.setMaxHeight(ui.dp(Math.max(186,Math.min(520,a.getResources().getConfiguration().screenHeightDp*2/5))));
            image.setOnClickListener(v->inspect());ui.cancelClickOnDrag(image);
            ui.above(body,image,10);
            android.widget.ScrollView scroll=ui.scroll(body);
            panel=PrintFormUi.sheet(a,en?"Card of the day":"Листівка дня",scroll);
            // Save only the form. Even a 4K preview can be reconstructed without
            // placing image data or user text in a permanent preferences file.
            java.util.function.Supplier<Bundle> form=()->{
                if(!panel.dialog.isShowing())return null;
                Bundle b=new Bundle();
                b.putBoolean("fromQuotes",draft.getBoolean("fromQuotes"));
                b.putBoolean("fromThought",draft.getBoolean("fromThought"));
                b.putInt("day",date.jdn);
                b.putInt("mode",mode.getSelectedItemPosition());
                b.putInt("format",format.getSelectedItemPosition());
                b.putString("quote",quotation.getText().toString());
                b.putString("source",source.getText().toString());
                b.putString("name",name.getText().toString());
                b.putBoolean("icon",icon.isChecked());b.putInt("scroll",scroll.getScrollY());
                return b;
            };
            a.cardDraft=form;
            if(draft.getInt("scroll")>0)scroll.post(()->scroll.scrollTo(0,draft.getInt("scroll")));
            save=panel.action(en?"Save PNG":"Зберегти PNG",this::request);
            save.setTag("card_save");ui.buttonSymbol(save,R.drawable.ic_check,save.getCurrentTextColor());
            open=panel.secondaryAction(en?"Preview":"Перегляд",this::inspect);
            open.setTag("card_open_preview");ui.buttonSymbol(open,R.drawable.ic_preview,open.getCurrentTextColor());
            ready(false);
            panel.dialog.setOnDismissListener(d->{
                if(a.cardDraft==form)a.cardDraft=null;
                MAIN.removeCallbacks(delayed);generation++;ready(false);
            });
            AdapterView.OnItemSelectedListener listener=new AdapterView.OnItemSelectedListener(){
                public void onNothingSelected(AdapterView<?> parent){}
                public void onItemSelected(AdapterView<?> parent,View view,int i,long id){refresh();}
            };
            format.setOnItemSelectedListener(listener);mode.setOnItemSelectedListener(listener);
            TextWatcher edits=new TextWatcher(){
                public void beforeTextChanged(CharSequence s,int start,int count,int after){}
                public void onTextChanged(CharSequence s,int start,int before,int count){}
                public void afterTextChanged(Editable text){
                    generation++;ready(false);
                    MAIN.removeCallbacks(delayed);MAIN.postDelayed(delayed,180);
                }
            };
            quotation.addTextChangedListener(edits);source.addTextChangedListener(edits);name.addTextChangedListener(edits);
            icon.setOnCheckedChangeListener((b,checked)->refresh());
        }
        private EditText field(LinearLayout parent,String label,boolean multiline){
            EditText input=ui.field();
            input.setContentDescription(label);
            input.setSaveEnabled(false);
            // Bound accidental large pastes. Normal field validation below
            // still reports overlong input instead of silently accepting it.
            input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(4096)});
            if(android.os.Build.VERSION.SDK_INT>=26)input.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
            if(multiline){
                input.setSingleLine(false);input.setHorizontallyScrolling(false);
                input.setMinLines(2);input.setMaxLines(5);
            }
            PrintFormUi.addField(ui,parent,label,input);
            return input;
        }
        void show(){panel.show();refresh();}
        void refresh(){
            MAIN.removeCallbacks(delayed);
            int token=++generation;
            Context app=a.getApplicationContext();
            Bundle data=new Bundle(spec);
            data.putInt("size",Math.max(0,format.getSelectedItemPosition()));
            if(!icon.isChecked())data.remove("art");
            ready(false);status.setVisibility(View.VISIBLE);status.setText(en?"Preparing…":"Підготовка…");
            int selected=Math.max(0,mode.getSelectedItemPosition());
            data.putInt("contentMode",selected);
            quoteFields.setVisibility(selected==3?View.VISIBLE:View.GONE);
            nameFields.setVisibility(selected==4?View.VISIBLE:View.GONE);
            String warning=message(data,Math.max(0,selected-2),quotation.getText().toString(),source.getText().toString(),
                    name.getText().toString(),hymns);
            if(!warning.isEmpty()){
                status.setText(warning);image.setVisibility(View.GONE);
                image.setImageDrawable(null);image.setContentDescription(null);
                return;
            }
            image.setVisibility(View.VISIBLE);
            WORK.execute(()->{
                if(generation!=token)return;
                Bitmap b=null;
                try{
                    if((selected!=1&&selected!=2)||dailyQuotation(app,date,selected==2,data))
                        b=render(app,data,false);
                }catch(Exception|OutOfMemoryError ignored){}
                Bitmap preview=b;
                MAIN.post(()->{
                    if(generation!=token||a.isDestroyed()||!panel.dialog.isShowing()){
                        if(preview!=null)preview.recycle();
                        return;
                    }
                    image.setImageBitmap(preview);
                    if(preview==null){
                        status.setText(en?"Preview unavailable. Try a smaller size or turn off the icon.":
                                "Попередній перегляд недоступний. Виберіть менший формат або вимкніть ікону.");
                    }else{
                        image.setContentDescription(data.getString("date")+" · "+data.getString("title")+
                                (data.containsKey("caption")?" · "+data.getString("caption"):""));
                        current=preview;rendered=data;status.setVisibility(View.GONE);ready(true);
                    }
                });
            });
        }
        private void ready(boolean enabled){
            for(View v:new View[]{open,save}){v.setEnabled(enabled);v.setAlpha(enabled?1f:.45f);}
            image.setEnabled(enabled);
            if(!enabled){
                rendered=null;current=null;
                image.setImageDrawable(null);image.setContentDescription(null);
            }
        }
        private boolean valid(){
            if(rendered==null||current==null||a.isFinishing()||a.isDestroyed())return false;
            if(rendered.getInt("contentMode")!=mode.getSelectedItemPosition()||
                    rendered.getInt("size")!=format.getSelectedItemPosition()||
                    rendered.containsKey("art")!=icon.isChecked()){refresh();return false;}
            android.view.inputmethod.InputMethodManager keyboard=(android.view.inputmethod.InputMethodManager)
                    a.getSystemService(Context.INPUT_METHOD_SERVICE);
            if(keyboard!=null)keyboard.hideSoftInputFromWindow(image.getWindowToken(),0);
            return true;
        }
        private void inspect(){
            if(!valid())return;
            ImageView full=new ImageView(a);full.setTag("card_full_preview");
            full.setScaleType(ImageView.ScaleType.FIT_CENTER);full.setImageBitmap(current);
            full.setContentDescription(image.getContentDescription());ui.pad(full,8,8,8,8);
            CalendarDialog view=new CalendarDialog(a,en?"Card preview":"Перегляд листівки",full);
            TextView export=view.action(en?"Save PNG":"Зберегти PNG",this::request);
            ui.buttonSymbol(export,R.drawable.ic_check,export.getCurrentTextColor());
            view.dialog.setOnDismissListener(d->full.setImageDrawable(null));view.show();
        }
        private void request(){
            if(!valid()||a.getFragmentManager().findFragmentByTag(TAG)!=null)return;
            ShareCard picker=new ShareCard();
            picker.setArguments(new Bundle(rendered));picker.prepared=current;
            try{
                a.getFragmentManager().beginTransaction().add(picker,TAG).commitNow();
                int[] size=SIZES[rendered.getInt("size")];
                String name="calendar-"+spec.getString("iso")+"-"+size[0]+"x"+size[1]+(en?"-en.png":"-uk.png");
                Intent intent=new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                        .setType("image/png").putExtra(Intent.EXTRA_TITLE,name);
                picker.startActivityForResult(intent,REQUEST);
            }catch(RuntimeException e){
                picker.detachPicker();
                Toast.makeText(a,en?"No file picker available.":"Не вдалося відкрити вибір файлу.",Toast.LENGTH_LONG).show();
            }
        }
    }
    private void detachPicker(){
        if(isAdded())getFragmentManager().beginTransaction().remove(this).commitAllowingStateLoss();
    }
    @Override public void onActivityResult(int code,int result,Intent intent){
        super.onActivityResult(code,result,intent);
        if(code!=REQUEST)return;
        Activity activity=getActivity();
        Bundle data=getArguments();
        Bitmap selected=prepared;prepared=null;
        detachPicker();
        if(result!=Activity.RESULT_OK||intent==null||intent.getData()==null||activity==null||data==null)return;
        Uri target=intent.getData();
        Context app=activity.getApplicationContext();
        boolean en=data.getBoolean("en");
        WORK.execute(()->{
            Bitmap bitmap=null;
            boolean success=false;
            try{
                if(!"content".equals(target.getScheme()))throw new IOException();
                bitmap=selected!=null?selected:render(app,data,false);
                try(OutputStream out=app.getContentResolver().openOutputStream(target,"wt")){
                    if(out==null||!bitmap.compress(Bitmap.CompressFormat.PNG,100,out))throw new IOException();
                    out.flush();
                }
                success=true;
            }catch(Exception|OutOfMemoryError ignored){
                // The selected provider owns the URI. Never delete a destination on failure.
            }finally{if(bitmap!=null&&bitmap!=selected)bitmap.recycle();}
            String message=success?(en?"Card saved":"Листівку збережено"):failure(en);
            MAIN.post(()->Toast.makeText(app,message,Toast.LENGTH_LONG).show());
        });
    }
    static Bitmap decode(Context app,String id,float width,float height) throws IOException {
        if(id==null)return null;
        if(!id.matches("[a-z0-9_]+"))throw new IOException();
        String path="art/"+id+".webp";
        BitmapFactory.Options options=new BitmapFactory.Options();
        options.inJustDecodeBounds=true;
        try(InputStream stream=app.getAssets().open(path)){BitmapFactory.decodeStream(stream,null,options);}
        if(options.outWidth<1||options.outHeight<1)throw new IOException();
        options.inJustDecodeBounds=false;
        options.inSampleSize=1;options.inScaled=false;
        float fit=Math.min(width/options.outWidth,height/options.outHeight);
        while(options.inSampleSize*2*fit<=1)options.inSampleSize*=2;
        try(InputStream stream=app.getAssets().open(path)){
            Bitmap bitmap=BitmapFactory.decodeStream(stream,null,options);
            if(bitmap==null)throw new IOException();
            return bitmap;
        }
    }
    static Bitmap render(Context app,Bundle data,boolean preview)throws IOException {
        int[] size=SIZES[data.getInt("size")];
        float reduction=preview?Math.min(1f,930f/Math.max(size[0],size[1])):1f;
        int w=Math.round(size[0]*reduction),h=Math.round(size[1]*reduction);
        int small=Math.min(size[0],size[1]);
        float width=1080f*size[0]/small,height=1080f*size[1]/small;
        Bitmap out=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
        try{
            Canvas canvas=new Canvas(out);
            canvas.scale(w/width,h/height);
            new ShareCardRenderer(canvas,app).draw(data,width,height,w/width);
            return out;
        }catch(IOException|RuntimeException|OutOfMemoryError e){
            out.recycle();throw e;
        }
    }
}
