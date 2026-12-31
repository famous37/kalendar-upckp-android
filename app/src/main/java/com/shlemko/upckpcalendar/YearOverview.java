package com.shlemko.upckpcalendar;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputFilter;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.DateFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/** Uses the same civil dates, feast titles and fasting rules as the Day screen. */
public final class YearOverview {
    private static final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final MainActivity a;
    private final CalendarUi ui;
    private final CalendarStyle style;
    private final Locale locale;
    private final boolean en;
    private final String[] styles,months;
    private final List<CalendarDialog> stack=new ArrayList<>();
    private List<CalendarIcs.Day> days;
    private java.util.Map<Integer,Marks> marks;
    private LinearLayout content;
    private ScrollView scroll;
    private EditText field;
    private TextView export;
    private Future<?> loading;
    private int year,generation;

    private YearOverview(MainActivity a){
        this.a=a;ui=a.ui;style=a.date.calendarStyle;locale=a.date.locale;
        en="en".equals(locale.getLanguage());
        styles=a.getResources().getStringArray(R.array.calendar_styles);
        months=en?new DateFormatSymbols(Locale.ENGLISH).getMonths():ChurchDate.MONTH_NAMES;
    }
    static void show(MainActivity a){new YearOverview(a).open();}
    static void compare(MainActivity a){new YearOverview(a).compare(a.date.jdn);}

    static String fasting(ChurchDate d,boolean en,boolean includeFree){
        String s=d.fasting();
        if(s.equals(LiturgicalCalendar.NO_FAST_MARK))
            return includeFree?(en?"No fast marked":s):"";
        if(s.startsWith("Суцільний")||s.startsWith("Святки"))
            return includeFree?(en?"Fast-free period":s):"";
        if(!en)return s;
        if(s.startsWith("Великий"))return "Great Lent";
        if(s.startsWith("Страсний"))return "Holy Week";
        if(s.startsWith("Петрів"))return "Apostles’ Fast";
        if(s.startsWith("Успенський"))return "Dormition Fast";
        if(s.startsWith("Різдвяний"))return "Nativity Fast";
        if(s.startsWith("Сирний"))return "Cheesefare · no meat";
        if(s.startsWith("Середа"))return "Wednesday fast";
        if(s.startsWith("П’ятниця"))return "Friday fast";
        return "One-day fast";
    }
    // Display-only marks. The food permissions of an ordinary day do not mean
    // it is part of a fast-free week. Leave ICS categories unchanged.
    static final class Marks {
        final boolean free;
        final String memorial;
        Marks(ChurchDate date,List<String> commemorations){
            String fast=date.fasting();
            free=fast.startsWith("Суцільний")||fast.startsWith("Святки");
            String label="";
            if(Math.floorMod(date.jdn,7)==5){
                String movable=date.movable();
                if(isMemorial(movable)){
                    label="en".equals(date.locale.getLanguage())?FeastNames.english(movable):movable;
                }else{
                    // Menologion2019 appends Demetrius Saturday to the list of saints.
                    for(String name:commemorations)if(isMemorial(name)){label=name;break;}
                }
            }
            memorial=label;
        }
        private static boolean isMemorial(String text){
            String s=text.toLowerCase(Locale.ROOT);
            return s.contains("поминальна субота")||s.contains("memorial saturday");
        }
    }
    private static List<CalendarIcs.Day> collect(CalendarData data,int year,CalendarStyle s,Locale lang,
            java.util.Map<Integer,Marks> marks){
        int start=Math.max(CalendarMath.MIN_SUPPORTED,CalendarMath.gregorianToJdn(year,1,1));
        int end=Math.min(CalendarMath.MAX_SUPPORTED+1,CalendarMath.gregorianToJdn(year+1,1,1));
        ArrayList<CalendarIcs.Day> result=new ArrayList<>(366);
        for(int j=start;j<end;j++){
            if(Thread.currentThread().isInterrupted())break;
            ChurchDate d=new ChurchDate(j,s,lang);
            CalendarData.Day record=d.record(data);
            if(marks!=null)marks.put(j,new Marks(d,record.saints));
            String feast="";
            if(!d.movable().isEmpty()||!record.feast.isEmpty()||CommemorationUi.pairedFixed(d)){
                List<String> titles=CommemorationUi.titles(d,record);
                titles.removeIf(n->"Світлий тиждень".equalsIgnoreCase(n.trim())||"Світла седмиця".equalsIgnoreCase(n.trim())||"Bright Week".equalsIgnoreCase(n.trim()));
                feast=String.join(" · ",titles);
            }
            result.add(new CalendarIcs.Day(j,feast,fasting(d,"en".equals(lang.getLanguage()),false)));
        }
        return result;
    }

    private CalendarDialog screen(String title,LinearLayout box){
        CalendarDialog sheet=new CalendarDialog(a,title,ui.scroll(box));
        stack.add(sheet);
        sheet.dialog.setOnDismissListener(d->stack.remove(sheet));
        return sheet;
    }
    private void navigate(int j){
        for(int i=stack.size()-1;i>=0;i--)stack.get(i).dismiss();
        a.selectDay(j);
    }
    private void open(){
        LinearLayout body=ui.page();
        scroll=ui.scroll(body);
        CalendarDialog sheet=new CalendarDialog(a,en?"Year overview":"Огляд року",scroll);
        stack.add(sheet);
        sheet.dialog.setOnDismissListener(d->{generation++;if(loading!=null)loading.cancel(true);stack.clear();});
        LinearLayout controls=ui.row();
        field=ui.field();
        field.setInputType(InputType.TYPE_CLASS_NUMBER);
        field.setTypeface(ui.controlFont());
        field.setFilters(new InputFilter[]{new InputFilter.LengthFilter(4)});
        field.setGravity(Gravity.CENTER);
        field.setContentDescription(en?"Civil year":"Цивільний рік");
        field.setSelectAllOnFocus(true);
        field.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
        Runnable go=()->{
            int y;
            try{y=Integer.parseInt(field.getText().toString());}
            catch(NumberFormatException ex){y=0;}
            if(y<1||y>9999){field.setError(en?"Enter a year from 1 to 9999.":"Введіть рік від 1 до 9999.");return;}
            load(y);
        };
        field.setOnEditorActionListener((v,id,event)->{go.run();return true;});
        controls.addView(ui.icon(R.drawable.ic_left,ui.accent,en?"Previous year":"Попередній рік",()->load(year-1)),ui.box(48,48));
        controls.addView(field,ui.flex());
        controls.addView(ui.icon(R.drawable.ic_right,ui.accent,en?"Next year":"Наступний рік",()->load(year+1)),ui.box(48,48));
        body.addView(controls);
        ui.above(body,ui.button(en?"Show year":"Показати рік",go),6);
        ui.above(body,ui.link(0,en?"Compare calendar styles":"Порівняти календарні стилі",ChurchDate.full(a.date.civil,locale),
                ()->compare(a.date.jdn)),6);
        content=ui.column();body.addView(content);
        export=sheet.action(en?"Export year · ICS":"Експорт року · ICS",this::export);
        sheet.show();
        load(a.screen==MainActivity.Screen.MONTH?CalendarMath.fromJulianDayGregorian(a.monthAnchor)[0]:a.date.civil[0]);
    }
    private void load(int y){
        if(y<1||y>9999)return;
        year=y;
        field.setText(String.valueOf(y));field.setError(null);
        field.clearFocus();
        android.view.inputmethod.InputMethodManager im=a.getSystemService(android.view.inputmethod.InputMethodManager.class);
        if(im!=null)im.hideSoftInputFromWindow(field.getWindowToken(),0);
        scroll.scrollTo(0,0);
        content.removeAllViews();
        content.addView(ui.body(en?"Preparing calendar…":"Готуємо календар…",ui.muted));
        export.setEnabled(false);export.setAlpha(.5f);
        if(loading!=null)loading.cancel(true);
        int token=++generation;
        loading=worker.submit(()->{
            try{
                java.util.Map<Integer,Marks> indicators=new java.util.HashMap<>();
                List<CalendarIcs.Day> result=collect(a.data,y,style,locale,indicators);
                a.runOnUiThread(()->{
                    if(token!=generation||a.isDestroyed()||a.isFinishing())return;
                    days=result;
                    marks=indicators;
                    render();
                    export.setEnabled(true);export.setAlpha(1f);
                });
            }catch(RuntimeException ex){
                a.runOnUiThread(()->{
                    if(token!=generation||a.isDestroyed()||a.isFinishing())return;
                    content.removeAllViews();
                    content.addView(ui.body(en?"Year unavailable. Try another year.":"Рік недоступний. Спробуйте інший рік.",ui.muted));
                });
            }
        });
    }
    private int first(int month){return CalendarMath.gregorianToJdn(year,month,1);}
    private int end(int month){return first(month)+CalendarStyle.GREGORIAN.daysInMonth(year,month);}
    private CalendarIcs.Day day(int j){
        int i=days.isEmpty()?-1:j-days.get(0).jdn;
        return i<0||i>=days.size()?null:days.get(i);
    }
    private String summary(int start,int stop){
        int feasts=0,fasts=0,free=0;
        List<String> saturdays=new ArrayList<>();
        for(int j=start;j<stop;j++){
            CalendarIcs.Day d=day(j);
            if(d==null)continue;
            if(!d.feast.isEmpty())feasts++;
            if(!d.fast.isEmpty())fasts++;
            Marks mark=marks.get(j);
            if(mark.free)free++;
            if(!mark.memorial.isEmpty())saturdays.add(civil(j));
        }
        return (en?"Feast days · ":"Днів зі святами · ")+feasts+"\n"+(en?"Fasting days · ":"Пісних днів · ")+fasts
                +(free==0?"":"\n"+(en?"Days in fast-free periods · ":"Днів у суцільних періодах · ")+free)
                +(saturdays.isEmpty()?"":"\n"+(en?"Memorial Saturdays · ":"Поминальні суботи · ")+String.join(", ",saturdays));
    }
    private void render(){
        content.removeAllViews();
        ui.heading(content,year+" · "+styles[style.ordinal()]);
        ui.above(content,ui.metadata(en?"Civil dates. Bold numbers mark feasts.\n● Fasting day    ◆ Memorial Saturday\n═ Fast-free weeks and Christmastide":
            "Цивільні дати. Жирним шрифтом позначено свята.\n● Пісний день    ◆ Поминальна субота\n═ Суцільні тижні та Святки",ui.muted),4);
        int available=Math.min(640,a.getResources().getConfiguration().screenWidthDp-32);
        int columns=available>=530?3:available>=280?2:1;
        float scale=a.getResources().getConfiguration().fontScale;
        if(scale>1.15f)columns=available>=500&&scale<1.6f?2:1;
        LinearLayout row=null;
        for(int m=1;m<=12;m++){
            if((m-1)%columns==0){
                row=ui.row();row.setGravity(Gravity.TOP);ui.above(content,row,8);
            }
            final int month=m;
            LinearLayout card=ui.column();
            ui.pad(card,6,8,6,6);
            card.setBackground(ui.pressed(ui.surface,CalendarUi.CARD_RADIUS,ui.border));ui.singleFeedback(card);
            card.setFocusable(true);
            card.setOnClickListener(v->openMonth(month));
            card.setContentDescription(months[m-1]+" "+year+". "+summary(first(m),end(m)));
            TextView title=ui.sectionLabel(months[m-1]);title.setGravity(Gravity.CENTER);
            card.addView(title,ui.box(-1,-2));
            card.addView(new MiniMonth(month),ui.box(-1,-2));
            LinearLayout.LayoutParams p=ui.flex();
            if((m-1)%columns!=0)p.setMarginStart(ui.dp(6));
            row.addView(card,p);
        }
        ui.heading(content,en?"Key dates":"Визначні дні");
        for(FeastCalculator.Event e:FeastCalculator.events(style,year)){
            if(!CalendarMath.supported(e.jdn))continue;
            content.addView(ui.link(0,en?e.en:e.uk,civil(e.jdn),()->compare(e.jdn)));
            ui.rule(content);
        }
    }

    /** One accessible button per month. Individual dates have full-size rows in the week view. */
    private final class MiniMonth extends View {
        private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int start,stop,selected;
        private final String[] labels;
        private final String[] numbers;
        MiniMonth(int m){
            super(YearOverview.this.a);
            start=first(m);stop=end(m);selected=a.date.jdn;
            labels=en?new String[]{"M","T","W","T","F","S","S"}:new String[]{"П","В","С","Ч","П","С","Н"};
            numbers=new String[stop-start];
            for(int i=0;i<numbers.length;i++)numbers[i]=String.valueOf(i+1);
            p.setTextAlign(Paint.Align.CENTER);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }
        @Override protected void onMeasure(int widthSpec,int heightSpec){
            int width=MeasureSpec.getSize(widthSpec);
            int line=Math.min(ui.dp(32),Math.max(ui.dp(16),width/7));
            setMeasuredDimension(width,resolveSize(7*line+ui.dp(4),heightSpec));
        }
        @Override protected void onDraw(Canvas canvas){
            float dx=getWidth()/7f,dy=(getHeight()-ui.dp(4))/7f;
            p.setTextSize(Math.min(dx*.70f,dy*.63f));
            p.setColor(ui.muted);
            for(int i=0;i<7;i++)canvas.drawText(labels[i],(i+.5f)*dx,dy*.72f,p);
            for(int j=start;j<stop;j++){
                CalendarIcs.Day d=day(j);
                if(d==null)continue;
                int i=j-start+Math.floorMod(start,7);
                float x=(i%7+.5f)*dx,y=(i/7+1.5f)*dy;
                if(j==selected){
                    p.setColor(ui.blush);canvas.drawCircle(x,y,Math.min(dx,dy)*.48f,p);
                }
                boolean feast=!d.feast.isEmpty();
                p.setColor(feast?ui.accent:ui.ink);p.setFakeBoldText(feast);
                canvas.drawText(numbers[j-start],x,y+dy*.18f,p);
                p.setFakeBoldText(false);
                Marks mark=marks.get(j);
                if(!d.fast.isEmpty()){
                    p.setColor(ui.accent);canvas.drawCircle(x,y+dy*.39f,dy*.068f,p);
                }
                p.setColor(ui.ink);
                if(mark.free){
                    float half=dx*.27f;
                    canvas.drawRect(x-half,y+dy*.29f,x+half,y+dy*.35f,p);
                    canvas.drawRect(x-half,y+dy*.40f,x+half,y+dy*.46f,p);
                }
                if(!mark.memorial.isEmpty()){
                    float h=dy*.075f,top=y-dy*.39f;
                    canvas.save();canvas.rotate(45,x,top);
                    canvas.drawRect(x-h,top-h,x+h,top+h,p);
                    canvas.restore();
                }
            }
        }
    }
    private String civil(int j){return ChurchDate.format(CalendarMath.fromJulianDayGregorian(j),locale);}
    private void openMonth(int month){
        LinearLayout box=ui.page();
        CalendarDialog sheet=screen(months[month-1]+" "+year,box);
        int first=Math.max(first(month),CalendarMath.MIN_SUPPORTED);
        int stop=Math.min(end(month),CalendarMath.MAX_SUPPORTED+1);
        ui.above(box,ui.body(summary(first,stop),ui.ink),10);
        ui.heading(box,en?"Weeks":"Тижні");
        for(int start=first;start<stop;){
            int from=start,to=Math.min(stop,start+7-Math.floorMod(start,7));
            StringBuilder detail=new StringBuilder(summary(from,to));
            for(int j=from;j<to;j++){
                CalendarIcs.Day d=day(j);
                if(d!=null&&!d.feast.isEmpty())detail.append("\n").append(civil(j)).append(" · ").append(d.feast);
            }
            box.addView(ui.link(0,range(from,to),detail.toString(),()->openWeek(from,to)));ui.rule(box);
            start=to;
        }
        sheet.show();
    }
    private String range(int from,int to){return civil(from)+(from+1==to?"":" – "+civil(to-1));}
    private void openWeek(int from,int to){
        LinearLayout box=ui.page();
        CalendarDialog sheet=screen(range(from,to)+" · "+year,box);
        ui.above(box,ui.metadata(styles[style.ordinal()],ui.muted),8);
        for(int j=from;j<to;j++){
            CalendarIcs.Day d=day(j);
            if(d==null)continue;
            ChurchDate cd=new ChurchDate(j,style,locale);
            String detail=d.feast.isEmpty()?cd.record(a.data).headline():d.feast;
            String memorial=marks.get(j).memorial;
            if(!memorial.isEmpty()&&!detail.contains(memorial))detail+="\n"+memorial;
            String fast=FastingPeriod.display(fasting(cd,en,true),CalendarPreferences.hideDiet(a));
            box.addView(ui.link(0,cd.weekday()+" · "+civil(j),detail+"\n"+fast,()->compare(d.jdn)));
            ui.rule(box);
        }
        sheet.show();
    }
    private void compare(int j){
        LinearLayout box=ui.page();
        CalendarDialog sheet=screen(en?"Compare styles":"Порівняння стилів",box);
        ui.above(box,ui.body((en?"Civil date · ":"Цивільна дата · ")+ChurchDate.full(CalendarMath.fromJulianDayGregorian(j),locale),ui.ink),8);
        for(CalendarStyle s:CalendarStyle.values()){
            ChurchDate cd=new ChurchDate(j,s,locale);
            ui.heading(box,styles[s.ordinal()]+" · "+ChurchDate.full(cd.old,locale));
            CalendarData.Day record=cd.record(a.data);
            List<String> titles=CommemorationUi.titles(cd,record);
            String memorial=new Marks(cd,record.saints).memorial;
            if(!memorial.isEmpty()&&!titles.contains(memorial))titles.add(memorial);
            for(String title:titles)ui.above(box,ui.reading(title,CalendarUi.READING_SP,ui.ink),6);
            String general=FastingPeriod.display(fasting(cd,en,true),CalendarPreferences.hideDiet(a));
            ui.above(box,ui.body((en?"Calendar · ":"За календарем · ")+general,ui.muted),6);
            String countdown=FastingPeriod.countdown(cd);
            if(!countdown.isEmpty())ui.above(box,ui.metadata(countdown,ui.muted),4);
            if(s==CalendarStyle.GREGORIAN)ui.above(box,ui.metadata(
                en?"Finnish Orthodox Paschalion. Readings and rubrics are shown as far as the available sources establish them.":
                        "Фінська православна пасхалія. Читання й устав подано в межах звірених джерел.",ui.muted),4);
            box.addView(ui.link(R.drawable.ic_book,en?"Readings and rubrics":"Читання та устав","",()->LiturgicalDetails.show(a,cd)));
            ui.rule(box);
        }
        sheet.action(en?"Open day":"Відкрити день",()->navigate(j));
        sheet.show();
    }
    private void export(){
        if(!field.getText().toString().equals(String.valueOf(year))){
            field.setError(en?"Show the year before exporting.":"Спершу відкрийте потрібний рік.");
            field.requestFocus();return;
        }
        LinearLayout body=ui.page();
        CalendarDialog sheet=screen((en?"Export · ":"Експорт · ")+year,body);
        ui.above(body,ui.body(styles[style.ordinal()],ui.ink),8);
        CalendarToggle feasts=ui.toggle(en?"Feasts":"Свята",en?"Fixed and movable commemorations":"Рухомі та нерухомі пам’яті",true);
        CalendarToggle fasts=ui.toggle(en?"Fasts":"Пости",en?"Including Wednesdays and Fridays when marked":"Також пісні середи й п’ятниці",true);
        ui.above(body,feasts,10);ui.above(body,fasts,10);
        ui.above(body,ui.metadata(en?
            "Import the file into your calendar once. It contains all-day entries for the selected civil year. Personal names are excluded.":
            "Імпортуйте файл до свого календаря один раз. Події охоплюють цілу добу в межах вибраного цивільного року. Особистих імен у файлі немає.",ui.muted),14);
        sheet.action(en?"Save .ics file":"Зберегти файл .ics",()->{
            if(!feasts.isChecked()&&!fasts.isChecked()){
                Toast.makeText(a,en?"Select at least one category.":"Виберіть принаймні одну категорію.",Toast.LENGTH_SHORT).show();
                return;
            }
            if(Destination.start(a,year,style,en,feasts.isChecked(),fasts.isChecked()))sheet.dismiss();
        });
        sheet.show();
    }

    // MainActivity uses the platform Activity. Keep picker state in a platform fragment
    // so process recreation restores the request without persisting URIs or adding a permission.
    @SuppressWarnings("deprecation")
    public static final class Destination extends android.app.Fragment {
        private static final String TAG="calendar-year-export";
        private static final int REQUEST=17;
        public Destination(){}
        static boolean start(MainActivity a,int y,CalendarStyle style,boolean en,boolean feasts,boolean fasts){
            if(a.getFragmentManager().findFragmentByTag(TAG)!=null)return false;
            Bundle data=new Bundle();
            data.putInt("year",y);data.putInt("style",style.ordinal());data.putBoolean("en",en);
            data.putBoolean("feasts",feasts);data.putBoolean("fasts",fasts);
            Destination fragment=new Destination();
            fragment.setArguments(data);
            try{
                a.getFragmentManager().beginTransaction().add(fragment,TAG).commitNow();
                Intent intent=new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                        .setType("text/calendar").putExtra(Intent.EXTRA_TITLE,"calendar-"+y+"-"+CalendarIcs.style(style)+".ics");
                fragment.startActivityForResult(intent,REQUEST);
                return true;
            }catch(RuntimeException unavailable){
                fragment.release();
                notifyResult(a,en,false);
                return false;
            }
        }
        private void release(){
            if(isAdded())getFragmentManager().beginTransaction().remove(this).commitAllowingStateLoss();
        }
        @Override public void onActivityResult(int request,int code,Intent intent){
            super.onActivityResult(request,code,intent);
            if(request!=REQUEST)return;
            Activity host=getActivity();
            Bundle args=getArguments();
            release();
            if(host==null||args==null||code!=Activity.RESULT_OK)return;
            Context context=host.getApplicationContext();
            boolean en=args.getBoolean("en");
            Uri uri=intent==null?null:intent.getData();
            if(!CalendarPrint.documentDestination(uri)){notifyResult(context,en,false);return;}
            worker.execute(()->{
                boolean saved=false;
                try{
                    CalendarStyle style=CalendarStyle.of(args.getInt("style"));
                    Locale locale=en?Locale.ENGLISH:Locale.forLanguageTag("uk-UA");
                    List<CalendarIcs.Day> data=collect(CalendarData.load(context),args.getInt("year"),style,locale,null);
                    byte[] bytes=CalendarIcs.build(data,style,en,args.getBoolean("feasts"),args.getBoolean("fasts"),
                            System.currentTimeMillis()).getBytes(StandardCharsets.UTF_8);
                    try(OutputStream out=context.getContentResolver().openOutputStream(uri,"wt")){
                        if(out==null)throw new IOException("No output stream");
                        out.write(bytes);
                    }
                    saved=true;
                }catch(Exception failure){/* Status below. No personal data or destination in logs. */}
                boolean ok=saved;
                new Handler(Looper.getMainLooper()).post(()->notifyResult(context,en,ok));
            });
        }
        private static void notifyResult(Context c,boolean en,boolean ok){
            Toast.makeText(c,ok?(en?"Calendar saved":"Календар збережено"):
                    (en?"Unable to save the calendar. Choose another destination.":"Не вдалося зберегти календар. Виберіть інше місце."),Toast.LENGTH_LONG).show();
        }
    }
}
