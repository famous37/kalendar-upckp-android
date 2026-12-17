package com.shlemko.upckpcalendar;

import android.app.AlertDialog;
import android.text.InputType;
import android.view.View;
import android.widget.*;
import java.util.Locale;

/** Proleptic calendar comparison; independent of the liturgical preference. */
final class DateNavigation {
    private DateNavigation() {}
    static final int MIN=CalendarMath.MIN_SUPPORTED;
    static final int MAX=CalendarMath.MAX_SUPPORTED;
    static boolean supported(int j){return CalendarMath.supported(j);}
    static int convert(CalendarStyle style,int year,int month,int day) {
        if(year<1||year>9999||month<1||month>12) throw new IllegalArgumentException();
        if(day<1||day>style.daysInMonth(year,month)) throw new IllegalArgumentException();
        int j=style.jdn(year,month,day);
        if(!supported(j)) throw new IllegalArgumentException();
        return j;
    }
    private static String tr(String uk,String en){return ChurchDate.language.getLanguage().equals("en")?en:uk;}
    private static String[] labels(){return new String[]{tr("Юліанський","Julian"),tr("Новоюліанський","Revised Julian"),tr("Григоріанський","Gregorian")};}
    private static EditText number(MainActivity a,int value,String label,int digits){
        EditText input=a.ui.field();
        input.setInputType(InputType.TYPE_CLASS_NUMBER);input.setTypeface(a.ui.controlFont());
        input.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI
            |android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
        input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(digits)});
        input.setHint(label);input.setContentDescription(label);input.setText(String.valueOf(value));input.setSelectAllOnFocus(true);return input;
    }
    static void show(MainActivity a,int initial,boolean monthOnly) {
        LinearLayout content=a.ui.page();
        Spinner styles=a.ui.selector(labels(),2,tr("Вхідний календар","Input calendar"));
        int[] civil=CalendarMath.fromJulianDayGregorian(initial);
        EditText year=number(a,civil[0],tr("Рік","Year"),4);
        EditText month=number(a,civil[1],tr("Місяць","Month"),2);
        EditText day=number(a,monthOnly?1:civil[2],tr("День","Day"),2);
        TextView label=a.ui.text(tr("Вхідний календар","Input calendar"),CalendarUi.BODY_SP,a.ui.muted);content.addView(label);a.ui.above(content,styles,4);
        String[] fields={tr("Рік","Year"),tr("Місяць","Month"),tr("День","Day")};
        EditText[] entries={year,month,day};
        boolean stacked=a.getResources().getConfiguration().screenWidthDp<360||a.getResources().getConfiguration().fontScale>1.3f;
        LinearLayout row=stacked?a.ui.column():a.ui.row();
        for(int i=0;i<entries.length;i++){
            LinearLayout field=a.ui.column();a.ui.pad(field,4,4,4,4);
            field.addView(a.ui.text(fields[i],CalendarUi.META_SP,a.ui.muted));a.ui.above(field,entries[i],4);
            row.addView(field,stacked?a.ui.box(CalendarUi.MATCH,CalendarUi.WRAP):new LinearLayout.LayoutParams(0,CalendarUi.WRAP,i==0?1.3f:1f));
        }
        a.ui.above(content,row,12);
        TextView comparison=a.ui.text("",CalendarUi.BODY_SP,a.ui.ink);
        comparison.setLineSpacing(a.ui.dp(4),1.08f);
        comparison.setBackground(a.ui.shape(a.ui.bg,CalendarUi.RADIUS_MD,a.ui.border));
        a.ui.pad(comparison,12,10,12,10);a.ui.above(content,comparison,8);
        content.addView(a.ui.link(R.drawable.ic_info,tr("Про календарні дати","About calendar dates"),"",()->
            CalendarDialog.message(a,tr("Про календарні дати","About calendar dates"),
                tr("Дати до запровадження відповідного календаря — пролептичні. Пам’яті святих не є історичним реєстром.","Dates before a calendar's introduction are proleptic. Commemorations are not historical records."))));
        final int[] chosen={initial};final boolean[] valid={true};
        final TextView[] confirm={null};
        final int[] inputStyle={2};final boolean[] converting={false};
        Runnable refresh=()->{
            if(converting[0])return;
            try{
                int j=convert(CalendarStyle.of(styles.getSelectedItemPosition()),Integer.parseInt(year.getText().toString()),Integer.parseInt(month.getText().toString()),Integer.parseInt(day.getText().toString()));
                chosen[0]=j;valid[0]=true;StringBuilder out=new StringBuilder();
                for(CalendarStyle s:CalendarStyle.values()){int[] d=s.date(j);if(out.length()>0)out.append("\n");out.append(labels()[s.ordinal()]).append(": ").append(String.format(Locale.ROOT,"%02d.%02d.%04d",d[2],d[1],d[0]));}
                comparison.setText(out);comparison.setTextColor(a.ui.ink);
            }catch(IllegalArgumentException e){valid[0]=false;comparison.setTextColor(a.ui.accent);comparison.setText(tr("Некоректна дата або дата поза підтримуваним діапазоном.","Invalid date or date outside the supported range."));}
            if(confirm[0]!=null){confirm[0].setEnabled(valid[0]);confirm[0].setAlpha(valid[0]?1f:.45f);}
        };
        android.text.TextWatcher watcher=new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int start,int count,int after){}public void onTextChanged(CharSequence s,int start,int before,int count){refresh.run();}public void afterTextChanged(android.text.Editable s){}};
        for(EditText e:entries)e.addTextChangedListener(watcher);
        styles.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
            public void onItemSelected(AdapterView<?> parent,View v,int pos,long id){
                if(pos!=inputStyle[0]){
                    inputStyle[0]=pos;
                    if(valid[0]){
                        int[] d=CalendarStyle.of(pos).date(chosen[0]);converting[0]=true;
                        year.setText(String.valueOf(d[0]));month.setText(String.valueOf(d[1]));day.setText(String.valueOf(d[2]));
                        converting[0]=false;
                    }
                }
                refresh.run();
            }
            public void onNothingSelected(AdapterView<?> parent){}
        });
        android.content.res.Configuration cfg=a.getResources().getConfiguration();
        // A three-field form needs the same protected footer and IME
        // reservations as the print setup on short or magnified displays.
        boolean compact=cfg.screenWidthDp>=360&&cfg.screenHeightDp>=480&&cfg.fontScale<=1.3f;
        CalendarDialog sheet=new CalendarDialog(a,tr("Перейти до дати","Go to date"),a.ui.scroll(content),compact);
        confirm[0]=sheet.action(a.getString(R.string.choose),()->{
            refresh.run();if(valid[0]){sheet.dismiss();if(monthOnly)a.previewMonthDay(chosen[0]);else a.selectDay(chosen[0]);}
        });
        sheet.secondaryAction(a.getString(R.string.today),()->{
            sheet.dismiss();if(monthOnly)a.previewMonthDay(ChurchDate.today());else a.selectDay(ChurchDate.today());
        });
        refresh.run();sheet.show();
    }
}
