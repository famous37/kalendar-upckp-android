package com.shlemko.upckpcalendar;

import android.app.AlertDialog;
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
    static Map<String, int[]> dates(int year) {
        Map<String, int[]> out=new LinkedHashMap<>();
        for(CalendarStyle style:CalendarStyle.values()) {
            for(FeastCalculator.Event event:FeastCalculator.events(style,year))
                out.computeIfAbsent(event.en,k->new int[CalendarStyle.values().length])[style.ordinal()]=event.jdn;
            out.computeIfAbsent("St Nicholas",k->new int[CalendarStyle.values().length])[style.ordinal()]=FeastCalculator.fixed(style,year,12,6);
        }
        return out;
    }
    static void show(MainActivity a,int initialYear) {
        CalendarUi ui=a.ui;
        boolean en=CalendarPreferences.language(a).getLanguage().equals("en");
        String[] labels=en ? new String[]{"Julian · traditional Pascha","Revised Julian · traditional Pascha","Gregorian · Western Pascha"} :
            new String[]{"Юліанський · традиційна пасхалія","Новоюліанський · традиційна пасхалія","Григоріанський · західна пасхалія"};
        LinearLayout body=ui.column();ui.pad(body,16,4,16,8);
        LinearLayout control=ui.row();control.addView(ui.text(en?"Civil year":"Цивільний рік",16,ui.ink),ui.flex());
        EditText year=new EditText(a);year.setSingleLine(true);year.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        year.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(4)});
        year.setText(String.valueOf(Math.max(1,Math.min(9999,initialYear))));year.setSelectAllOnFocus(true);
        year.setContentDescription(en?"Civil year":"Цивільний рік");control.addView(year,ui.box(100,48));body.addView(control);
        ui.above(body,ui.text(en?"Civil dates for Byzantine models. Opening a date does not change your selected calendar.":"Цивільні дати для візантійських моделей. Перехід до дати не змінює обраного календаря.",14,ui.muted),4);
        LinearLayout results=ui.column();ScrollView scroll=ui.scroll(results);body.addView(scroll,new LinearLayout.LayoutParams(MATCH,0,1));
        AlertDialog dialog=new AlertDialog.Builder(a).setTitle(title(a)).setView(body).setPositiveButton(R.string.close,null).create();
        Runnable update=()->{
            results.removeAllViews();
            int y;try{y=Integer.parseInt(year.getText().toString());}catch(NumberFormatException ex){return;}
            if(y<1||y>9999)return;
            Map<String,String> names=new LinkedHashMap<>();
            for(FeastCalculator.Event e:FeastCalculator.events(CalendarStyle.JULIAN,y))names.put(e.en,e.uk);
            names.put("St Nicholas","Святителя Миколая");
            for(Map.Entry<String,int[]> entry:dates(y).entrySet()){
                ui.above(results,ui.serif(en?entry.getKey():names.get(entry.getKey()),18,ui.ink),12);
                for(int k=0;k<labels.length;k++){
                    int jdn=entry.getValue()[k];if(jdn==0)continue;
                    String value=ChurchDate.full(CalendarMath.fromJulianDayGregorian(jdn));
                    if(DateNavigation.supported(jdn))results.addView(ui.link(0,labels[k],value,()->{dialog.dismiss();a.selectDay(jdn);}));
                    else {ui.above(results,ui.text(labels[k]+" · "+value,14,ui.muted),3);}
                }
                ui.rule(results);
            }
            scroll.scrollTo(0,0);
        };
        year.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int start,int count,int after){}public void onTextChanged(CharSequence s,int start,int before,int count){update.run();}public void afterTextChanged(Editable e){}});
        update.run();dialog.show();
        if(dialog.getWindow()!=null)dialog.getWindow().setLayout(MATCH,Math.min(a.getResources().getDisplayMetrics().heightPixels-ui.dp(32),ui.dp(760)));
    }
}
