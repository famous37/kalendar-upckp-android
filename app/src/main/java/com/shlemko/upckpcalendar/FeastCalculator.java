package com.shlemko.upckpcalendar;
import android.app.AlertDialog;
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
    static void show(MainActivity a,int initialYear) {
        CalendarUi ui=a.ui;
        LinearLayout body=ui.column(); ui.pad(body,16,4,16,8);
        LinearLayout controls=ui.row(); controls.setGravity(Gravity.CENTER_VERTICAL);
        EditText year=new EditText(a);year.setSingleLine(true);year.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        year.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(4)});
        year.setText(String.valueOf(Math.max(1,Math.min(9999,initialYear))));year.setSelectAllOnFocus(true);
        year.setContentDescription(a.getString(R.string.select_year)); controls.addView(year,ui.box(100,56));
        Spinner styles=new Spinner(a);
        ArrayAdapter<String> adapter=new ArrayAdapter<>(a,android.R.layout.simple_spinner_item,a.getResources().getStringArray(R.array.calendar_styles));
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);styles.setAdapter(adapter);styles.setSelection(CalendarPreferences.style(a).ordinal());styles.setContentDescription(a.getString(R.string.calendar_style));
        controls.addView(styles,ui.flex());body.addView(controls);
        LinearLayout results=ui.column();
        ScrollView scroll=ui.scroll(results);
        body.addView(scroll,new LinearLayout.LayoutParams(MATCH,0,1));
        boolean en=ChurchDate.language.getLanguage().equals("en");
        Runnable update=()->{
            results.removeAllViews();
            CalendarStyle style=CalendarStyle.of(styles.getSelectedItemPosition());
            int selectedYear;
            try {selectedYear=Integer.parseInt(year.getText().toString());} catch(NumberFormatException ex){return;}
            if(selectedYear<1||selectedYear>9999)return;
            for(Event event:events(style,selectedYear)){
                TextView title=ui.serif(en?event.en:event.uk,18,ui.ink);
                ui.above(results,title,8);
                int[] civil=CalendarMath.fromJulianDayGregorian(event.jdn),church=style.date(event.jdn);
                String date=ChurchDate.full(civil);
                if(!Arrays.equals(civil,church))date+=" · "+ChurchDate.full(church)+" ("+a.getResources().getStringArray(R.array.calendar_styles)[style.ordinal()]+")";
                ui.above(results,ui.text(date,14,ui.accent),2);ui.rule(results);
            }
        };
        year.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int start,int count,int after){}public void onTextChanged(CharSequence s,int start,int before,int count){update.run();}public void afterTextChanged(android.text.Editable s){}});
        styles.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
            public void onItemSelected(AdapterView<?> parent,android.view.View view,int pos,long id){update.run();}
            public void onNothingSelected(AdapterView<?> parent){}
        });
        update.run();
        AlertDialog dialog=new AlertDialog.Builder(a).setTitle(R.string.feast_calculator).setView(body).setPositiveButton(R.string.close,null).create();
        dialog.show();
        if(dialog.getWindow()!=null)dialog.getWindow().setLayout(MATCH,Math.min(a.getResources().getDisplayMetrics().heightPixels-ui.dp(48),ui.dp(640)));
    }
}
