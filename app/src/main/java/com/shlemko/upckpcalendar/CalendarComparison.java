package com.shlemko.upckpcalendar;

import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.LinkedHashMap;
import java.util.Map;
import static com.shlemko.upckpcalendar.CalendarUi.*;

final class CalendarComparison {
    static String title(MainActivity a) {
        return CalendarPreferences.language(a).getLanguage().equals("en") ? "Compare calendars" : "Порівняння календарів";
    }
    static Map<String, java.util.List<java.util.List<Integer>>> allDates(int year){
        Map<String,java.util.List<java.util.List<Integer>>> out=new LinkedHashMap<>();
        for(CalendarStyle style:CalendarStyle.values()){
            for(FeastCalculator.Event e:FeastCalculator.events(style,year))
                out.computeIfAbsent(e.en,k->emptyDates()).get(style.ordinal()).add(e.jdn);
            java.util.List<Integer> nicholas=out.computeIfAbsent("St Nicholas",k->emptyDates()).get(style.ordinal());
            for(int j:CalendarMath.fixedDatesInCivilYear(style,year,12,6))nicholas.add(j);
        }
        return out;
    }
    private static java.util.List<java.util.List<Integer>> emptyDates(){
        java.util.List<java.util.List<Integer>> rows=new java.util.ArrayList<>();
        for(CalendarStyle s:CalendarStyle.values())rows.add(new java.util.ArrayList<>());
        return rows;
    }
    // Compatibility accessor for ordinary years; the UI shows all occurrences.
    static Map<String,int[]> dates(int year){
        Map<String,int[]> out=new LinkedHashMap<>();
        for(Map.Entry<String,java.util.List<java.util.List<Integer>>> e:allDates(year).entrySet()){
            int[] values=new int[CalendarStyle.values().length];
            for(int i=0;i<values.length;i++)if(!e.getValue().get(i).isEmpty())values[i]=e.getValue().get(i).get(0);
            out.put(e.getKey(),values);
        }
        return out;
    }
    static void show(MainActivity a,int initialYear){open(a,initialYear);}
    static CalendarDialog open(MainActivity a,int initialYear) {
        CalendarUi ui=a.ui;
        boolean en=CalendarPreferences.language(a).getLanguage().equals("en");
        String[] labels=en ? new String[]{"Julian · traditional Pascha","Revised Julian · traditional Pascha","Gregorian · Finnish Paschalion"} :
            new String[]{"Юліанський · традиційна пасхалія","Новоюліанський · традиційна пасхалія","Григоріанський · фінська пасхалія"};
        LinearLayout body=ui.page();
        boolean pinned=CalendarDialog.canPinControls(a.getResources().getConfiguration());
        LinearLayout control=pinned?ui.row():ui.column();
        control.setTag("comparison_controls");control.addView(ui.text(en?"Civil year":"Цивільний рік",CONTROL_SP,ui.ink),
            pinned?ui.flex():ui.box(MATCH,WRAP));
        EditText year=ui.field();year.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);year.setTypeface(ui.controlFont());
        year.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(4)});
        year.setText(String.valueOf(Math.max(1,Math.min(9999,initialYear))));year.setSelectAllOnFocus(true);
        year.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE|
            android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        year.setContentDescription(en?"Civil year":"Цивільний рік");
        if(pinned){
            int gutter=body.getPaddingLeft();
            control.setPadding(gutter,ui.dp(2),gutter,ui.dp(8));
            control.addView(year,ui.box(100,WRAP));
        }else{
            ui.above(control,year,4);
            body.addView(control,ui.box(MATCH,WRAP));
        }
        ui.above(body,ui.text(en?"Civil dates for Byzantine models. Opening a date does not change your selected calendar.":"Цивільні дати для візантійських моделей. Перехід до дати не змінює обраного календаря.",BODY_SP,ui.muted),4);
        LinearLayout results=ui.column();results.setTag("comparison_results");
        body.addView(results,ui.box(MATCH,WRAP));
        ScrollView scroll=ui.scroll(body);scroll.setTag("comparison_scroll");
        CalendarDialog dialog=new CalendarDialog(a,title(a),scroll);
        if(pinned)dialog.pinControls(control);
        Runnable update=()->{
            results.removeAllViews();
            int y;try{y=Integer.parseInt(year.getText().toString());}catch(NumberFormatException ex){y=0;}
            if(y<1||y>9999){
                TextView error=ui.body(en?"Enter a year from 1 to 9999.":"Введіть рік від 1 до 9999.",ui.accent);
                error.setAccessibilityLiveRegion(android.view.View.ACCESSIBILITY_LIVE_REGION_POLITE);
                results.addView(error);
                return;
            }
            Map<String,String> names=new LinkedHashMap<>();
            for(CalendarStyle style:CalendarStyle.values())for(FeastCalculator.Event e:FeastCalculator.events(style,y))names.put(e.en,e.uk);
            names.put("St Nicholas","Святителя Миколая");
            for(Map.Entry<String,java.util.List<java.util.List<Integer>>> entry:allDates(y).entrySet()){
                ui.above(results,ui.reading(en?entry.getKey():names.getOrDefault(entry.getKey(),entry.getKey()),CalendarUi.READING_SP,ui.ink),12);
                for(int k=0;k<labels.length;k++){
                    java.util.List<Integer> occurrences=entry.getValue().get(k);
                    if(occurrences.isEmpty())ui.above(results,ui.text(labels[k]+" · "+(en?"No occurrence in this civil year":"Немає дати в цьому цивільному році"),BODY_SP,ui.muted),3);
                    for(int jdn:occurrences){
                        String value=ChurchDate.full(CalendarMath.fromJulianDayGregorian(jdn));
                        if(DateNavigation.supported(jdn))results.addView(ui.link(0,labels[k],value,()->{dialog.dismiss();a.selectDay(jdn);}));
                        else ui.above(results,ui.text(labels[k]+" · "+value,BODY_SP,ui.muted),3);
                    }
                }
                ui.rule(results);
            }
            scroll.scrollTo(0,0);
        };
        year.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int start,int count,int after){}public void onTextChanged(CharSequence s,int start,int before,int count){update.run();}public void afterTextChanged(Editable e){}});
        update.run();dialog.show();return dialog;
    }
}
