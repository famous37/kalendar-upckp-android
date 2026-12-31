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
    private static final int REQUEST=478, GOLD=0xffecc889, IVORY=0xfffff4de;
    private static final ExecutorService WORK=Executors.newSingleThreadExecutor();
    private static final Handler MAIN=new Handler(Looper.getMainLooper());
    private static final String TAG="postcardDestination";
    public ShareCard(){}

    static void show(MainActivity a){
        ChurchDate date=a.date;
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
                +" · "+ChurchDate.full(date.old,date.locale));
        spec.putString("iso",String.format(Locale.ROOT,"%04d-%02d-%02d",date.civil[0],date.civil[1],date.civil[2]));
        Artwork.Work art=Artwork.forDate(a,date);
        if(art!=null){
            spec.putString("art",art.id);
            String credit=Artwork.credit(art);
            if(!art.licenseUrl.isEmpty())credit+=" · "+art.source+" · "+art.licenseUrl+" · "+(en?art.changesEn:art.changes);
            spec.putString("credit",credit);
        }
        List<String[]> hymns;
        try{hymns=troparia(ServiceTexts.forDay(date.jdn,date.calendarStyle,en),en);}
        catch(RuntimeException unavailable){hymns=Collections.emptyList();}
        new Preview(a,spec,hymns).show();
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
        private final CheckBox icon;
        private final TextView save,status;
        private final ImageView image;
        private volatile int generation;
        private Bundle rendered;
        Preview(MainActivity a,Bundle spec,List<String[]> hymns){
            this.hymns=hymns;
            this.a=a;this.spec=spec;en=spec.getBoolean("en");ui=a.ui;
            LinearLayout body=ui.page();
            String[] options=en?new String[]{"Square","Portrait","Story","Landscape 4K"}:
                    new String[]{"Квадрат","Вертикальна","Історія","Альбомна 4K"};
            for(int i=0;i<options.length;i++)options[i]+=" · "+SIZES[i][0]+" × "+SIZES[i][1];
            String label=en?"Format":"Формат";
            ui.heading(body,label);format=ui.selector(options,0,label);body.addView(format);
            String content=en?"Content":"Зміст";
            String[] modes=new String[3+hymns.size()];
            modes[0]=en?"Calendar day":"Подія дня";
            modes[1]=en?"Quotation with source":"Цитата з джерелом";
            modes[2]=en?"Name day greeting":"Привітання з іменинами";
            for(int i=0;i<hymns.size();i++)
                modes[i+3]=hymns.get(i)[0]+(hymns.size()>1?" · "+(i+1)+"/"+hymns.size():"");
            ui.heading(body,content);mode=ui.selector(modes,0,content);body.addView(mode);
            quoteFields=ui.column();nameFields=ui.column();
            quoteFields.setVisibility(View.GONE);nameFields.setVisibility(View.GONE);
            body.addView(quoteFields);body.addView(nameFields);
            quotation=field(quoteFields,en?"Quotation · up to 240 characters":"Цитата · до 240 знаків",true);
            source=field(quoteFields,en?"Source · up to 90 characters":"Джерело · до 90 знаків",false);
            name=field(nameFields,en?"Name · up to 40 characters":"Ім’я у кличному відмінку · до 40 знаків",false);
            ui.above(nameFields,ui.metadata(en?"Only the name you type will appear on this card.":
                    "Ім’я вводиться вручну й буде видиме на листівці.",ui.muted),6);
            icon=new CheckBox(a);
            icon.setText(en?"Include icon":"З іконою");icon.setTextColor(ui.ink);
            icon.setChecked(spec.containsKey("art")&&CalendarPreferences.readBoolean(a.prefs,"show_icons",true));
            icon.setMinHeight(ui.dp(48));
            if(spec.containsKey("art"))body.addView(icon);
            image=new ImageView(a);
            image.setScaleType(ImageView.ScaleType.FIT_CENTER);
            image.setContentDescription(spec.getString("date")+" · "+spec.getString("title"));
            int height=Math.min(660,Math.max(190,(int)(a.getResources().getConfiguration().screenHeightDp*.52f)));
            body.addView(image,ui.box(-1,height));
            status=ui.metadata("",ui.muted);ui.above(body,status,10);
            panel=new CalendarDialog(a,en?"Card of the day":"Листівка дня",ui.scroll(body));
            save=panel.action(en?"Save PNG":"Зберегти PNG",this::request);
            save.setEnabled(false);
            panel.dialog.setOnDismissListener(d->{MAIN.removeCallbacks(delayed);generation++;image.setImageDrawable(null);});
            AdapterView.OnItemSelectedListener listener=new AdapterView.OnItemSelectedListener(){
                public void onNothingSelected(AdapterView<?> parent){}
                public void onItemSelected(AdapterView<?> parent,View view,int i,long id){refresh();}
            };
            format.setOnItemSelectedListener(listener);mode.setOnItemSelectedListener(listener);
            TextWatcher edits=new TextWatcher(){
                public void beforeTextChanged(CharSequence s,int start,int count,int after){}
                public void onTextChanged(CharSequence s,int start,int before,int count){}
                public void afterTextChanged(Editable text){
                    generation++;rendered=null;save.setEnabled(false);
                    MAIN.removeCallbacks(delayed);MAIN.postDelayed(delayed,180);
                }
            };
            quotation.addTextChangedListener(edits);source.addTextChangedListener(edits);name.addTextChangedListener(edits);
            icon.setOnCheckedChangeListener((b,checked)->refresh());
        }
        private EditText field(LinearLayout parent,String label,boolean multiline){
            ui.heading(parent,label);
            EditText input=ui.field();
            input.setContentDescription(label);
            input.setSaveEnabled(false);
            if(android.os.Build.VERSION.SDK_INT>=26)input.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
            if(multiline){
                input.setSingleLine(false);input.setHorizontallyScrolling(false);
                input.setMinLines(2);input.setMaxLines(5);
            }
            parent.addView(input);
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
            rendered=null;save.setEnabled(false);status.setText(en?"Preparing…":"Підготовка…");
            int selected=Math.max(0,mode.getSelectedItemPosition());
            data.putInt("contentMode",selected);
            quoteFields.setVisibility(selected==1?View.VISIBLE:View.GONE);
            nameFields.setVisibility(selected==2?View.VISIBLE:View.GONE);
            String warning=message(data,selected,quotation.getText().toString(),source.getText().toString(),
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
                try{b=render(app,data,true);}catch(Exception|OutOfMemoryError ignored){}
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
                        rendered=data;status.setText("");save.setEnabled(true);
                    }
                });
            });
        }
        private void request(){
            if(rendered==null||a.isFinishing()||a.isDestroyed()||a.getFragmentManager().findFragmentByTag(TAG)!=null)return;
            if(rendered.getInt("contentMode")!=mode.getSelectedItemPosition()||
                    rendered.getInt("size")!=format.getSelectedItemPosition()||
                    rendered.containsKey("art")!=icon.isChecked()){refresh();return;}
            ShareCard picker=new ShareCard();
            picker.setArguments(new Bundle(rendered));
            try{
                a.getFragmentManager().beginTransaction().add(picker,TAG).commitNow();
                int[] size=SIZES[rendered.getInt("size")];
                String name="calendar-"+spec.getString("iso")+"-"+size[0]+"x"+size[1]+(en?"-en.png":"-uk.png");
                Intent intent=new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                        .setType("image/png").putExtra(Intent.EXTRA_TITLE,name);
                picker.startActivityForResult(intent,REQUEST);
            }catch(RuntimeException e){
                picker.detachPicker();
                status.setText(en?"No file picker available.":"Не вдалося відкрити вибір файлу.");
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
                bitmap=render(app,data,false);
                try(OutputStream out=app.getContentResolver().openOutputStream(target,"wt")){
                    if(out==null||!bitmap.compress(Bitmap.CompressFormat.PNG,100,out))throw new IOException();
                    out.flush();
                }
                success=true;
            }catch(Exception|OutOfMemoryError ignored){
                // The selected provider owns the URI. Never delete a destination on failure.
            }finally{if(bitmap!=null)bitmap.recycle();}
            String message=success?(en?"Card saved":"Листівку збережено"):failure(en);
            MAIN.post(()->Toast.makeText(app,message,Toast.LENGTH_LONG).show());
        });
    }
    private static Bitmap decode(Context app,String id,float width,float height) throws IOException {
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
            new Layout(canvas,app).draw(data,width,height,w/width);
            return out;
        }catch(IOException|RuntimeException|OutOfMemoryError e){
            out.recycle();throw e;
        }
    }
    private static final class Layout {
        final Canvas c;
        final Context app;
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG|Paint.SUBPIXEL_TEXT_FLAG);
        final Typeface book;
        Layout(Canvas c,Context app){
            this.c=c;this.app=app;
            Typeface type;
            try{type=Typeface.createFromAsset(app.getAssets(),"fonts/NotoSerif-Regular.ttf");}
            catch(RuntimeException e){type=Typeface.SERIF;}
            book=type;
        }
        void stroke(float thick,int color){
            p.setColor(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(thick);
        }
        void cross(float x,float y,float r){
            stroke(.105f*r,GOLD);
            c.drawLine(x,y-r,x,y+r,p);c.drawLine(x-.66f*r,y-.15f*r,x+.66f*r,y-.15f*r,p);
            p.setStrokeWidth(.095f*r);
            c.drawLine(x-.36f*r,y-.68f*r,x+.36f*r,y-.68f*r,p);
            c.drawLine(x-.4f*r,y+.34f*r,x+.4f*r,y+.65f*r,p);
        }
        void text(String s,float x,float y,float width,float height,int size,int color,boolean sans){
            if(s==null||s.isEmpty())return;
            p.setColor(color);p.setTypeface(sans?Typeface.SANS_SERIF:book);p.setStyle(Paint.Style.FILL);
            p.setTextAlign(Paint.Align.CENTER);
            String[] words=s.trim().split("\\s+");
            ArrayList<String> rows=new ArrayList<>();
            for(;size>=4;size--){
                rows.clear();p.setTextSize(size);String line="";
                for(String word:words){
                    if(!line.isEmpty()&&p.measureText(line+" "+word)>width){rows.add(line);line="";}
                    if(p.measureText(word)<=width)line+=(line.isEmpty()?"":" ")+word;
                    else for(int i=0;i<word.length();){
                        int cp=word.codePointAt(i);i+=Character.charCount(cp);
                        String letter=new String(Character.toChars(cp));
                        if(!line.isEmpty()&&p.measureText(line+letter)>width){rows.add(line);line="";}
                        line+=letter;
                    }
                }
                if(!line.isEmpty())rows.add(line);
                if(rows.size()*size*1.30f<=height)break;
            }
            if(size<4)throw new IllegalArgumentException("Text does not fit");
            float offset=(p.ascent()+p.descent())/2;
            for(int i=0;i<rows.size();i++)c.drawText(rows.get(i),x,y-offset+(i-(rows.size()-1)/2f)*size*1.3f,p);
        }
        void draw(Bundle data,float w,float h,float scale)throws IOException {
            boolean wide=w>h,story=h>1600;
            p.setShader(new LinearGradient(0,0,w,h,0xff542633,0xff231620,Shader.TileMode.CLAMP));
            c.drawRect(0,0,w,h,p);p.setShader(null);
            stroke(2,GOLD);c.drawRect(31,31,w-31,h-31,p);
            stroke(1,0xffad8760);c.drawRect(42,42,w-42,h-42,p);
            p.setStyle(Paint.Style.FILL);p.setColor(GOLD);
            for(float x:new float[]{42,w-42})for(float y:new float[]{42,h-42}){
                c.save();c.translate(x,y);c.rotate(45);c.drawRect(-6,-6,6,6,p);c.restore();
            }
            float cx=wide?.705f*w:w/2,tw=wide?.46f*w:.82f*w;
            boolean custom=data.containsKey("caption"),longText=custom&&data.getString("title").length()>110;
            text(data.getString("brand"),cx,h*(wide?(custom?.119f:.162f):story?.107f:.093f),tw,54,wide?29:25,GOLD,true);
            float ax=wide?.255f*w:w/2,ay=h*(wide?.473f:custom?(story?.301f:longText?.266f:.289f):story?.361f:.34f);
            float aw=w*(wide?.368f:.79f),ah=h*(wide?.727f:custom?(story?.301f:longText?.234f:.285f):story?.406f:.392f);
            Bitmap art=decode(app,data.getString("art"),aw*scale,ah*scale);
            if(art!=null){
                try{
                    float fit=Math.min(aw/art.getWidth(),ah/art.getHeight());
                    float dx=fit*art.getWidth()/2,dy=fit*art.getHeight()/2;
                    stroke(2,GOLD);c.drawRect(ax-dx-11,ay-dy-11,ax+dx+11,ay+dy+11,p);
                    p.setStyle(Paint.Style.FILL);
                    c.drawBitmap(art,null,new RectF(ax-dx,ay-dy,ax+dx,ay+dy),p);
                }finally{art.recycle();}
            }else{
                float r=Math.min(aw,ah)*.43f;
                stroke(2,GOLD);c.drawCircle(ax,ay,r,p);c.drawCircle(ax,ay,r*.92f,p);
                cross(ax,ay,.61f*r);
            }
            float mid=h*(custom?(wide?.214f:story?.491f:longText?.43f:.481f):wide?.265f:story?.612f:.59f);
            stroke(2,GOLD);
            c.drawLine(cx-155,mid,cx-42,mid,p);c.drawLine(cx+42,mid,cx+155,mid,p);
            cross(cx,mid,wide?33:23);
            if(custom){
                float start=wide?.26f:story?.514f:longText?.462f:.512f,end=wide?.58f:.697f;
                text(data.getString("title"),cx,(start+end)*h/2,tw,(end-start)*h,wide?54:46,IVORY,false);
                text(data.getString("caption"),cx,h*(wide?.629f:.745f),tw,.067f*h,wide?29:25,GOLD,true);
            }else text(data.getString("title"),cx,h*(wide?.456f:story?.70f:.694f),tw,h*(wide?.268f:story?.129f:.145f),wide?68:58,IVORY,false);
            text(data.getString("date"),cx,h*(wide?(custom?.728f:.681f):story?.805f:.816f),tw,.061f*h,wide?45:37,GOLD,false);
            text(data.getString("church"),cx,h*(wide?(custom?.81f:.771f):story?.849f:.869f),tw,.045f*h,wide?32:27,IVORY,false);
            if(art!=null)text(data.getString("credit"),w/2,h*.925f,w*.855f,h*.056f,wide?20:18,0xffdec8ad,true);
        }
    }
}
