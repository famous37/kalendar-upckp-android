package com.shlemko.upckpcalendar;
import android.view.Gravity;
import android.widget.*;
import java.util.*;
import static com.shlemko.upckpcalendar.CalendarUi.*;
/** Calculates civil-year dates in any supported style, without changing app preferences. */
final class FeastCalculator {
    static final class Event {
        final int jdn; final String uk,en;
        Event(int j,String u,String e){jdn=j;uk=u;en=e;}
    }
    static int fixed(CalendarStyle style,int civilYear,int month,int day) {
        int[] dates=CalendarMath.fixedDatesInCivilYear(style,civilYear,month,day);
        return dates.length==0?0:dates[0];
    }
    static List<Event> events(CalendarStyle style,int y) {
        List<Event> out=new ArrayList<>();
        int p=style.pascha(y);
        out.add(new Event(p,"Пасха Христова","Pascha"));
        out.add(new Event(p-7,"Вхід Господній у Єрусалим","Entry of the Lord into Jerusalem"));
        out.add(new Event(p+39,"Вознесіння Господнє","Ascension of the Lord"));
        out.add(new Event(p+49,"П’ятидесятниця","Pentecost"));
        out.add(new Event(p-48,"Початок Великого посту","Beginning of Great Lent"));
        out.add(new Event(p-8,"Лазарева субота","Lazarus Saturday"));
        out.add(new Event(p+48,"Троїцька поминальна субота","Trinity Memorial Saturday"));
        out.add(new Event(p+9,"Радониця","Radonitsa"));
        add(out,style,y,12,25,"Різдво Христове","Nativity of Christ");
        add(out,style,y,1,1,"Обрізання Господнє","Circumcision of the Lord");
        add(out,style,y,1,6,"Богоявлення","Theophany");
        add(out,style,y,2,2,"Стрітення Господнє","Meeting of the Lord");
        add(out,style,y,3,25,"Благовіщення Пресвятої Богородиці","Annunciation of the Theotokos");
        add(out,style,y,6,24,"Різдво Іоана Предтечі","Nativity of John the Forerunner");
        add(out,style,y,6,29,"Апостолів Петра і Павла","Apostles Peter and Paul");
        add(out,style,y,8,6,"Преображення Господнє","Transfiguration of the Lord");
        add(out,style,y,8,15,"Успіння Пресвятої Богородиці","Dormition of the Theotokos");
        add(out,style,y,8,29,"Усікновення глави Іоана Предтечі","Beheading of John the Forerunner");
        add(out,style,y,9,8,"Різдво Пресвятої Богородиці","Nativity of the Theotokos");
        add(out,style,y,9,14,"Воздвиження Хреста Господнього","Exaltation of the Cross");
        add(out,style,y,10,1,"Покрова Пресвятої Богородиці","Protection of the Theotokos");
        add(out,style,y,11,21,"Введення в храм Пресвятої Богородиці","Entry of the Theotokos into the Temple");
        out.removeIf(e->CalendarMath.fromJulianDayGregorian(e.jdn)[0]!=y);
        Collections.sort(out,Comparator.comparingInt(e->e.jdn));
        return out;
    }
    private static void add(List<Event> out,CalendarStyle style,int y,int m,int d,String uk,String en) {
        for(int j:CalendarMath.fixedDatesInCivilYear(style,y,m,d))out.add(new Event(j,uk,en));
    }
    static void show(MainActivity a,int initialYear){open(a,initialYear);}
    static CalendarDialog open(MainActivity a,int initialYear) {
        CalendarUi ui=a.ui;
        LinearLayout body=ui.page();
        android.content.res.Configuration config=a.getResources().getConfiguration();
        boolean pinned=CalendarDialog.canPinControls(config);
        // Keep the full labels and touch targets at high font magnification.
        // On a short/narrow viewport, the entire editor scrolls instead.
        LinearLayout controls=pinned?ui.row():ui.column();
        controls.setTag("feast_controls");
        controls.setGravity(Gravity.CENTER_VERTICAL);
        boolean en=ChurchDate.language.getLanguage().equals("en");
        LinearLayout yearGroup=ui.column(),styleGroup=ui.column();
        TextView yearLabel=ui.metadata(en?"Year":"Рік",ui.muted);
        TextView styleLabel=ui.metadata(a.getString(R.string.calendar_style),ui.muted);
        yearGroup.addView(yearLabel,ui.box(MATCH,WRAP));
        styleGroup.addView(styleLabel,ui.box(MATCH,WRAP));
        EditText year=ui.field();year.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);year.setTypeface(ui.controlFont());
        year.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(4)});
        year.setText(String.valueOf(Math.max(1,Math.min(9999,initialYear))));year.setSelectAllOnFocus(true);
        year.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE|
            android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        year.setContentDescription(a.getString(R.string.select_year));
        ui.above(yearGroup,year,4);
        Spinner styles=ui.selector(a.getResources().getStringArray(R.array.calendar_styles),CalendarPreferences.style(a).ordinal(),a.getString(R.string.calendar_style));
        ui.above(styleGroup,styles,4);
        if(pinned){
            int gutter=body.getPaddingLeft();
            controls.setPadding(gutter,ui.dp(2),gutter,ui.dp(8));
            controls.addView(yearGroup,ui.box(100,WRAP));
            LinearLayout.LayoutParams styleParams=ui.flex();
            styleParams.leftMargin=ui.dp(8);
            controls.addView(styleGroup,styleParams);
        }else{
            controls.addView(yearGroup,ui.box(MATCH,WRAP));
            ui.above(controls,styleGroup,8);
            body.addView(controls,ui.box(MATCH,WRAP));
        }
        LinearLayout results=ui.column();results.setTag("feast_results");
        ui.above(body,results,pinned?0:12);
        ScrollView scroll=ui.scroll(body);scroll.setTag("feast_scroll");
        CalendarDialog sheet=new CalendarDialog(a,a.getString(R.string.feast_calculator),scroll);
        if(pinned)sheet.pinControls(controls);
        Runnable update=()->{
            results.removeAllViews();
            CalendarStyle style=CalendarStyle.of(styles.getSelectedItemPosition());
            int selectedYear;
            try {selectedYear=Integer.parseInt(year.getText().toString());}
            catch(NumberFormatException ex){selectedYear=0;}
            if(selectedYear<1||selectedYear>9999){
                TextView error=ui.body(en?"Enter a year from 1 to 9999.":"Введіть рік від 1 до 9999.",ui.accent);
                error.setAccessibilityLiveRegion(android.view.View.ACCESSIBILITY_LIVE_REGION_POLITE);
                results.addView(error);
                return;
            }
            for(Event event:events(style,selectedYear)){
                int[] civil=CalendarMath.fromJulianDayGregorian(event.jdn),church=style.date(event.jdn);
                String date=ChurchDate.full(civil);
                if(!Arrays.equals(civil,church))date+=" · "+ChurchDate.full(church)+" ("+a.getResources().getStringArray(R.array.calendar_styles)[style.ordinal()]+")";
                String title=en?event.en:event.uk;
                if(DateNavigation.supported(event.jdn))results.addView(ui.link(0,title,date,()->{sheet.dismiss();a.selectDay(event.jdn);}));
                else{ui.above(results,ui.reading(title,CalendarUi.READING_SP,ui.ink),8);ui.above(results,ui.text(date,BODY_SP,ui.muted),2);}
                ui.rule(results);
            }
            scroll.scrollTo(0,0);
        };
        year.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int start,int count,int after){}public void onTextChanged(CharSequence s,int start,int before,int count){update.run();}public void afterTextChanged(android.text.Editable s){}});
        styles.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
            public void onItemSelected(AdapterView<?> parent,android.view.View view,int pos,long id){update.run();}
            public void onNothingSelected(AdapterView<?> parent){}
        });
        update.run();
        sheet.show();return sheet;
    }
}
