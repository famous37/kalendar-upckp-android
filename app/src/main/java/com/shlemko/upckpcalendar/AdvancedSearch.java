package com.shlemko.upckpcalendar;

import android.content.Context;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.AdapterView;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import java.text.DateFormatSymbols;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The filter reads the daily rubrics verbatim. Unspecified service types remain unknown. */
final class AdvancedSearch {
    private static final String[] ALIASES = {
        "1cor 1кор 1коринфян 1corinthians",
        "2cor 2кор 2коринфян 2corinthians",
        "1thess 1сол 1солунян 1thessalonians",
        "2thess 2сол 2солунян 2thessalonians",
        "1tim 1тим 1тимофія 1timothy",
        "2tim 2тим 2тимофія 2timothy",
        "1pet 1пет 1петра 1peter",
        "2pet 2пет 2петра 2peter",
        "1jn 1ін 1ів 1йо 1іоан 1іоана 1івана 1йоана 1john",
        "2jn 2ін 2ів 2йо 2іоан 2іоана 2івана 2йоана 2john",
        "3jn 3ін 3ів 3йо 3іоан 3іоана 3івана 3йоана 3john",
        "prov притч притчі proverbs",
        "joel іоїл йоіл йоіла",
        "zech зах захарії zechariah",
        "ezek єз єзекиїля ezekiel",
        "job іов йов іова",
        "jonah іона йона іони",
        "zeph соф софонії zephaniah",
        "jer єр єремії jeremiah",
        "gen бут буття genesis",
        "ex вих вихід exodus",
        "num чис числа numbers",
        "josh нав навина joshua",
        "judg суд судді judges",
        "1kgs 3цар 1kings",
        "2kgs 4цар 2kings",
        "isa іс ісаї isaiah",
        "mic мих михея micah",
        "bar вар варуха baruch",
        "dan дан даниїла daniel",
        "acts діян ді дії діяння",
        "rom рим римлян romans",
        "heb євр єв євреїв hebrews",
        "gal гал галатів galatians",
        "eph еф ефесян ефес ephesians",
        "phil флп фил филипян philippians",
        "col кол колосян colossians",
        "tit тит тита titus",
        "jas як якова james",
        "jude іуд юд юди іуди",
        "mt мф мт матея матфея matt matthew",
        "mk мк мр марка mark",
        "lk лк луки luke",
        "jn ін ів йо іоан іоана івана йоана john"
    };
    private static final Map<String,String> BOOKS=new HashMap<>();
    static {
        for(String row:ALIASES){
            String[] names=row.split(" ");
            for(String name:names)BOOKS.put(name,names[0]);
        }
    }
    static final class Reference {
        private static final Pattern BOOK=Pattern.compile("^([1-4]?[a-zа-яіїєґ]+)(.*)$");
        private static final Pattern CHAPTERS=Pattern.compile("([1-9]\\d{0,2})(?:-([1-9]\\d{0,2}))?");
        private static final Pattern SEGMENT=Pattern.compile("(?:([1-9]\\d{0,2}):)?([1-9]\\d{0,2})(?:-(?:([1-9]\\d{0,2}):)?([1-9]\\d{0,2}))?");
        final String book;
        final List<int[]> ranges=new ArrayList<>();
        private Reference(String book){this.book=book;}
        static Reference parse(String text){
            String clean=text.toLowerCase(Locale.ROOT).replaceAll("[.\\s’'ʼ\\u0301\\u00A0\\u202F]","")
                    .replace('–','-').replace('—','-');
            Matcher m=BOOK.matcher(clean);
            if(!m.matches() || !BOOKS.containsKey(m.group(1)))return null;
            Reference r=new Reference(BOOKS.get(m.group(1)));
            String tail=m.group(2);
            if(tail.isEmpty()){r.ranges.add(new int[]{0,999999});return r;}
            m=CHAPTERS.matcher(tail);
            if(m.matches()){
                int start=Integer.parseInt(m.group(1)),last=m.group(2)==null?start:Integer.parseInt(m.group(2));
                if(last<start)return null;
                r.ranges.add(new int[]{start*1000,last*1000+999});return r;
            }
            int chapter=0;
            for(String item:tail.split("[,;]",-1)){
                m=SEGMENT.matcher(item);
                if(!m.matches())return null;
                int first=m.group(1)==null?chapter:Integer.parseInt(m.group(1));
                if(first==0)return null;
                chapter=m.group(3)==null?first:Integer.parseInt(m.group(3));
                int lo=first*1000+Integer.parseInt(m.group(2));
                int hi=chapter*1000+Integer.parseInt(m.group(4)==null?m.group(2):m.group(4));
                if(lo>hi)return null;
                r.ranges.add(new int[]{lo,hi});
            }
            return r;
        }
        boolean matches(String line){
            if(!line.contains(":")&&!line.contains("1-4")&&!line.contains("1–4"))return false;
            for(String key:ScriptureReader.readingKeys(line)){
                Reference ref=parse(key);
                if(ref==null||!ref.book.equals(book))continue;
                for(int[] a:ranges)for(int[] b:ref.ranges)
                    if(a[0]<=b[1]&&b[0]<=a[1])return true;
            }
            return false;
        }
    }

    static int appointment(String s){
        if(s.equals("Liturgy of the Presanctified Gifts")||s.equals("Літургія Передосвячених Дарів"))return 3;
        if(s.equals("No Liturgy under the ordinary seasonal rule.")||s.equals("За звичайним уставом дня літургія не звершується.")
                ||s.endsWith("no Liturgy on that Friday.")||s.endsWith("літургія цієї п’ятниці не звершується."))return 4;
        if(s.startsWith("Hours and Vespers; the Presanctified Liturgy may be appointed")
                ||s.startsWith("Часи та вечірня; у разі святкової служби можливе"))return 5;
        if(s.contains("Liturgy of St Basil the Great")||s.contains("літургією святителя Василія Великого")
                ||s.toLowerCase(Locale.ROOT).contains("літургія святителя василія великого"))return 1;
        if(s.contains("Liturgy of St John Chrysostom")||s.contains("літургії святителя Іоана Золотоустого")
                ||s.toLowerCase(Locale.ROOT).contains("літургія святителя іоана золотоустого"))return 2;
        return 0;
    }

    static final class Criteria implements LiturgicalDetails.Sink {
        final Reference ref;
        final int kind;
        final boolean wedding,gregorian;
        boolean allowed,review,failed;
        String verse="",liturgy="";
        Criteria(Reference ref,int kind,boolean wedding,boolean gregorian){
            this.ref=ref;this.kind=kind;this.wedding=wedding;this.gregorian=gregorian;
        }
        @Override public void heading(String label){}
        @Override public void add(String s){
            if(s.equals("Readings unavailable.")||s.equals("Читання недоступні."))failed=true;
            if(s.startsWith("For the complete order of readings")||s.startsWith("Повний порядок читань")
                    ||s.contains("if appointed")||s.contains("якщо призначено")||s.contains("якщо вони передбачені")
                    ||s.equals("According to the local service appointment.")||s.equals("За призначенням служби в парафії."))review=true;
            if(s.equals("Permitted by general rules; arrange with your parish.")
                    ||s.equals("За загальним правилом дозволено; узгодьте з парафією."))allowed=true;
            if(ref!=null&&verse.isEmpty()&&ref.matches(s))verse=s;
            if(kind!=0&&liturgy.isEmpty()&&appointment(s)==kind)liturgy=s;
        }
        boolean unavailable(){return failed&&(ref!=null||kind!=0);}
        boolean matches(){return !unavailable()&&(ref==null||!verse.isEmpty())&&(kind==0||!liturgy.isEmpty())&&(!wedding||allowed);}
        boolean check(){return gregorian||ref!=null&&review;}
    }
    private static final class Hit {
        final ChurchDate date;
        final String subtitle;
        Hit(ChurchDate date,String subtitle){this.date=date;this.subtitle=subtitle;}
    }

    private final MainActivity a;
    private final CalendarUi ui;
    private final CalendarStyle style;
    private final Locale locale;
    private final boolean en;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final CalendarDialog dialog;
    private final LinearLayout results;
    private final EditText year,scripture;
    private final Spinner month,kind,rank,fast;
    private final CalendarToggle wedding;
    private final TextView button,status;
    private Future<?> work;
    private int generation;
    private String tr(String uk,String english){return en?english:uk;}
    private String find(){return tr("Знайти дні","Find dates");}
    static void show(MainActivity a){new AdvancedSearch(a).dialog.show();}

    private AdvancedSearch(MainActivity a){
        this.a=a;ui=a.ui;style=a.date.calendarStyle;locale=a.date.locale;
        en=locale.getLanguage().equals("en");
        LinearLayout body=ui.page();
        dialog=new CalendarDialog(a,tr("Розширений пошук","Advanced search"),ui.scroll(body));
        body.addView(ui.sectionLabel(CalendarPreferences.label(a)));
        String[] names=new String[13];
        names[0]=tr("Увесь рік","Entire year");
        System.arraycopy(en?new DateFormatSymbols(Locale.ENGLISH).getMonths():ChurchDate.MONTH_NAMES,0,names,1,12);
        String[] labels={tr("Усі дні","All days"),tr("Свт. Василія Великого","St Basil the Great"),
            tr("Свт. Іоана Золотоустого","St John Chrysostom"),tr("Передосвячених Дарів","Presanctified Gifts"),
            tr("Літургії немає","No Liturgy"),tr("Можлива літургія Передосвячених Дарів","Presanctified Liturgy possible")};
        year=ui.field();year.setInputType(InputType.TYPE_CLASS_NUMBER);
        year.setFilters(new InputFilter[]{new InputFilter.LengthFilter(4)});
        year.setText(String.valueOf(a.browseYear(true)));
        field(body,tr("Цивільний рік","Civil year"),year);
        month=ui.selector(names,0,tr("Місяць","Month"));
        field(body,tr("Місяць","Month"),month);
        scripture=ui.field();
        scripture.setHint(tr("Ін. 3:16 або 1 Кор. 13","Jn 3:16 or 1 Cor 13"));
        scripture.setFilters(new InputFilter[]{new InputFilter.LengthFilter(96)});
        field(body,tr("Біблійне покликання","Scripture reference"),scripture);
        kind=ui.selector(labels,0,tr("Літургія","Liturgy"));
        field(body,tr("Літургія","Liturgy"),kind);
        rank=ui.selector(new String[]{tr("Усі ранґи","All ranks"),
                tr("Велике свято","Great feast"),
                tr("Бдінна служба","Vigil service"),
                tr("Полієлейна служба","Polyeleos service"),
                tr("Славословна служба","Doxology service"),
                tr("Шестерична служба","Six-stichera service")},0,tr("Ранґ служби Мінеї","Menaion rank"));
        fast=ui.selector(new String[]{tr("Усі дні","All days"),
                tr("Без обмежень","No restriction"),
                tr("Без м’яса","Meatless, dairy permitted"),
                tr("Дозволено рибу","Fish permitted"),
                tr("З олією","Oil permitted"),
                tr("Рибна ікра","Fish roe"),
                tr("Сухоїдіння","Dry eating"),
                tr("Варена їжа без олії","Cooked food without oil"),
                tr("Суворий піст","Strict fast")},0,tr("Ступінь посту","Fasting degree"));
        if(style!=CalendarStyle.GREGORIAN){
            field(body,tr("Ранґ служби Мінеї","Menaion rank"),rank);
            field(body,tr("Ступінь посту","Fasting degree"),fast);
        }
        wedding=ui.toggle(tr("Лише можливі дні вінчання","Possible wedding dates only"),"",false);
        ui.above(body,wedding,12);
        String hint=tr("Лише прямо зазначені служби. Можливі дні вінчання звірте зі своєю парафією.",
                "Only explicitly listed services are shown. Confirm possible wedding dates with your parish.");
        if(style==CalendarStyle.GREGORIAN)hint+=tr(" Григоріянська пасхалія не звірена зі слов’янським уставом.",
                " The Gregorian Paschalion has not been verified against the Slavonic rubrics.");
        ui.above(body,ui.metadata(hint,ui.muted),8);
        button=ui.button(find(),this::start);
        ui.above(body,button,14);
        status=ui.metadata("",ui.accent);status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        ui.above(body,status,12);
        results=ui.column();ui.above(body,results,4);
        dialog.dialog.setOnDismissListener(d->{cancel();worker.shutdownNow();});
        TextWatcher watcher=new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){}
            public void afterTextChanged(Editable s){cancel();}
        };
        year.addTextChangedListener(watcher);scripture.addTextChangedListener(watcher);
        wedding.setOnCheckedChangeListener((v,b)->cancel());
        AdapterView.OnItemSelectedListener listener=new AdapterView.OnItemSelectedListener(){
            public void onItemSelected(AdapterView<?> parent,View v,int pos,long id){cancel();}
            public void onNothingSelected(AdapterView<?> p){}
        };
        month.setOnItemSelectedListener(listener);kind.setOnItemSelectedListener(listener);
        rank.setOnItemSelectedListener(listener);fast.setOnItemSelectedListener(listener);
    }
    private void field(LinearLayout body,String title,View input){
        TextView label=ui.metadata(title,ui.muted);
        input.setId(View.generateViewId());label.setLabelFor(input.getId());
        ui.above(body,label,12);ui.above(body,input,4);
    }
    private void cancel(){
        generation++;
        if(work!=null)work.cancel(true);
        work=null;
        button.setText(find());status.setText("");results.removeAllViews();
    }
    private boolean live(int id){
        return id==generation&&dialog.dialog.isShowing()&&!a.isFinishing()&&!a.isDestroyed();
    }
    private void start(){
        boolean stopping=work!=null;
        cancel();
        if(stopping)return;
        int y;
        try{y=Integer.parseInt(year.getText().toString());}catch(NumberFormatException e){y=0;}
        if(y<1||y>9999){status.setText(tr("Введіть рік від 1 до 9999.","Enter a year from 1 to 9999."));return;}
        String query=scripture.getText().toString().trim();
        Reference ref=query.isEmpty()?null:Reference.parse(query);
        int k=kind.getSelectedItemPosition(),m=month.getSelectedItemPosition();
        boolean wed=wedding.isChecked();
        int r=rank.getSelectedItemPosition(),f=fast.getSelectedItemPosition();
        if(!query.isEmpty()&&ref==null){
            status.setText(tr("Перевірте покликання. Наприклад, Ін. 3:16 або 1 Кор. 13.",
                    "Check the reference. For example, Jn 3:16 or 1 Cor 13."));return;
        }
        if(ref==null&&k==0&&r==0&&f==0&&!wed){
            status.setText(tr("Виберіть фільтр або введіть покликання.",
                    "Choose a filter or enter a reference."));return;
        }
        ((InputMethodManager)a.getSystemService(Context.INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(button.getWindowToken(),0);
        int first=Math.max(CalendarMath.MIN_SUPPORTED,CalendarMath.gregorianToJdn(y,m==0?1:m,1));
        int end=Math.min(CalendarMath.MAX_SUPPORTED+1,m==0||m==12?CalendarMath.gregorianToJdn(y+1,1,1):
            CalendarMath.gregorianToJdn(y,m+1,1));
        int id=generation;
        button.setText(tr("Зупинити пошук","Stop search"));
        status.setText(tr("Шукаємо…","Searching…"));
        Context context=a.getApplicationContext();
        work=worker.submit(()->{
            List<Hit> hits=new ArrayList<>();
            int unavailable=0;
            for(int j=first;j<end;j++){
                if(Thread.currentThread().isInterrupted())return;
                try {
                    if(r!=0&&SearchFacets.rank(j,style)!=r||f!=0&&SearchFacets.fasting(j,style)!=f)continue;
                    ChurchDate date=new ChurchDate(j,style,locale);
                    Criteria criteria=new Criteria(ref,k,wed,style==CalendarStyle.GREGORIAN);
                    if(ref!=null||k!=0||wed)LiturgicalDetails.collect(context,date,criteria);
                    if(criteria.unavailable())unavailable++;
                    else if(criteria.matches()){
                        String detail=criteria.verse.isEmpty()?criteria.liturgy:criteria.verse;
                        if(detail.isEmpty()){
                            CalendarData.Day record=date.record(a.data);
                            if(!date.movable().isEmpty()||!record.feast.isEmpty()||CommemorationUi.pairedFixed(date))
                                detail=String.join(" · ",CommemorationUi.titles(date,record));
                        }
                        if(criteria.check())detail+=(detail.isEmpty()?"":"\n")+
                            tr("Звірте з парафіяльним календарем","Check the parish calendar");
                        hits.add(new Hit(date,detail));
                    }
                }catch(RuntimeException unavailableDate){unavailable++;}
                if((j-first)%60==59){
                    int checked=j-first+1;
                    a.runOnUiThread(()->{if(live(id))status.setText(tr("Перевірено днів · ","Dates checked · ")+checked+" / "+(end-first));});
                }
            }
            int skipped=unavailable;
            a.runOnUiThread(()->{
                if(!live(id))return;
                work=null;button.setText(find());
                String text=hits.isEmpty()?tr("У вибраному періоді немає підтверджених збігів.","No confirmed matches for this period."):
                    tr("Знайдено днів · ","Days found · ")+hits.size();
                if(skipped>0)text+=tr(" Не вдалося перевірити днів · "," Unavailable days · ")+skipped;
                status.setText(text);append(hits,0);
                status.post(()->{if(live(id))status.requestRectangleOnScreen(new android.graphics.Rect(0,0,status.getWidth(),status.getHeight()),true);});
            });
        });
    }
    private void append(List<Hit> hits,int start){
        int end=Math.min(start+16,hits.size());
        for(int i=start;i<end;i++){
            Hit hit=hits.get(i);
            String title=hit.date.weekday()+" · "+CalendarPreferences.datePair(a,hit.date,false);
            results.addView(ui.link(0,title,hit.subtitle,()->{dialog.dismiss();a.selectDay(hit.date.jdn);}));
            ui.rule(results);
        }
        if(end<hits.size())ui.above(results,ui.button(tr("Показати ще","Show more"),()->{
            results.removeViewAt(results.getChildCount()-1);append(hits,end);
        }),10);
    }
}
