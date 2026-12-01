package com.shlemko.upckpcalendar;

import android.app.AlertDialog;
import android.text.InputType;
import android.view.View;
import android.widget.*;
import java.util.Locale;

/** Proleptic calendar comparison; independent of the liturgical preference. */
final class DateNavigation {
    private DateNavigation() {}
    static final int MIN=Math.max(CalendarMath.gregorianToJdn(1,1,1),Math.max(CalendarMath.julianToJdn(1,1,1),CalendarMath.revisedToJdn(1,1,1)));
    static final int MAX=Math.min(CalendarMath.gregorianToJdn(9999,12,31),Math.min(CalendarMath.julianToJdn(9999,12,31),CalendarMath.revisedToJdn(9999,12,31)));
    static boolean supported(int j){return j>=MIN && j<=MAX;}
    static int convert(CalendarStyle style,int year,int month,int day) {
        if(year<1||year>9999||month<1||month>12) throw new IllegalArgumentException();
        int[] days={31,style.leap(year)?29:28,31,30,31,30,31,31,30,31,30,31};
        if(day<1||day>days[month-1]) throw new IllegalArgumentException();
        int j=style.jdn(year,month,day);
        if(!supported(j)) throw new IllegalArgumentException();
        return j;
    }
    private static String tr(String uk,String en){return ChurchDate.language.getLanguage().equals("en")?en:uk;}
    private static String[] labels(){return new String[]{tr("Юліанський","Julian"),tr("Новоюліанський","Revised Julian"),tr("Григоріанський","Gregorian")};}
    private static EditText number(MainActivity a,int value,String label,int digits){
        EditText input=new EditText(a);input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(digits)});
        input.setHint(label);input.setContentDescription(label);input.setText(String.valueOf(value));input.setSelectAllOnFocus(true);return input;
    }
    static void show(MainActivity a,int initial,boolean monthOnly) {
        LinearLayout content=a.ui.column();a.ui.pad(content,20,8,20,12);
        Spinner styles=new Spinner(a);
        ArrayAdapter<String> adapter=new ArrayAdapter<>(a,android.R.layout.simple_spinner_dropdown_item,labels());
        styles.setAdapter(adapter);styles.setSelection(2);
        int[] civil=CalendarMath.fromJulianDayGregorian(initial);
        EditText year=number(a,civil[0],tr("Рік","Year"),4);
        EditText month=number(a,civil[1],tr("Місяць","Month"),2);
        EditText day=number(a,monthOnly?1:civil[2],tr("День","Day"),2);
        TextView label=a.ui.text(tr("Вхідний календар","Input calendar"),14,a.ui.muted);content.addView(label);content.addView(styles);
        String[] fields={tr("Рік","Year"),tr("Місяць (1–12)","Month (1–12)"),tr("День","Day")};
        EditText[] entries={year,month,day};
        LinearLayout row=a.ui.row();
        for(int i=0;i<entries.length;i++){LinearLayout field=a.ui.column();a.ui.pad(field,4,0,4,0);field.addView(a.ui.text(fields[i],13,a.ui.muted));field.addView(entries[i]);row.addView(field,new LinearLayout.LayoutParams(0,android.view.ViewGroup.LayoutParams.WRAP_CONTENT,i==0?1.3f:1f));}
        content.addView(row);
        TextView comparison=a.ui.text("",16,a.ui.ink);a.ui.pad(comparison,0,12,0,8);content.addView(comparison);
        TextView note=a.ui.text(tr("Дати до запровадження відповідного календаря — пролептичні. Пам’яті святих не є історичним реєстром.","Dates before a calendar's introduction are proleptic. Commemorations are not historical records."),12,a.ui.muted);content.addView(note);
        final int[] chosen={initial};final boolean[] valid={true};
        Runnable refresh=()->{
            try{
                int j=convert(CalendarStyle.of(styles.getSelectedItemPosition()),Integer.parseInt(year.getText().toString()),Integer.parseInt(month.getText().toString()),Integer.parseInt(day.getText().toString()));
                chosen[0]=j;valid[0]=true;StringBuilder out=new StringBuilder();
                for(CalendarStyle s:CalendarStyle.values()){int[] d=s.date(j);if(out.length()>0)out.append("\n");out.append(labels()[s.ordinal()]).append(": ").append(String.format(Locale.ROOT,"%02d.%02d.%04d",d[2],d[1],d[0]));}
                comparison.setText(out);
            }catch(RuntimeException e){valid[0]=false;comparison.setText(tr("Некоректна дата або дата поза підтримуваним діапазоном.","Invalid date or date outside the supported range."));}
        };
        android.text.TextWatcher watcher=new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int start,int count,int after){}public void onTextChanged(CharSequence s,int start,int before,int count){refresh.run();}public void afterTextChanged(android.text.Editable s){}};
        for(EditText e:entries)e.addTextChangedListener(watcher);
        styles.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> parent,View v,int pos,long id){refresh.run();}public void onNothingSelected(AdapterView<?> parent){}});
        ScrollView scroll=new ScrollView(a);scroll.addView(content);
        AlertDialog dialog=new AlertDialog.Builder(a).setTitle(tr("Перейти до дати","Go to date")).setView(scroll).setNegativeButton(R.string.cancel,null).setNeutralButton(R.string.today,(d,w)->{if(monthOnly)a.previewMonthDay(ChurchDate.today());else a.selectDay(ChurchDate.today());}).setPositiveButton(R.string.choose,null).create();
        dialog.setOnShowListener(d->{refresh.run();dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{refresh.run();if(valid[0]){dialog.dismiss();if(monthOnly)a.previewMonthDay(chosen[0]);else a.selectDay(chosen[0]);}});});
        dialog.show();
    }
}
