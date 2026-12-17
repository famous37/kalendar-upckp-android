package com.shlemko.upckpcalendar;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.TreeSet;
import static com.shlemko.upckpcalendar.CalendarUi.*;

final class BrowsePage {
    private final MainActivity a;
    private final CalendarUi ui;
    private CalendarIndex index;
    private ListView list;
    private TextView section, emptyTitle, emptyHint;
    private android.widget.ScrollView empty;
    private Rows rows;
    private ImageButton clear;

    BrowsePage(MainActivity a) { this.a = a; ui = a.ui; }
    View build(boolean search) {
        LinearLayout page = ui.page();
        page.setPadding(page.getPaddingLeft(), page.getPaddingTop(), page.getPaddingRight(), 0);
        // At very large text the toolbar already names this section.
        // A second heading displaces the matching rows on a narrow screen.
        if(!a.usesCompactMainToolbar())page.addView(ui.screenTitle(search?a.getString(R.string.search_tab):a.getString(R.string.favorites_title)));
        if (search) addSearchBox(page);
        section = ui.small("", ui.accent);
        ui.above(page, section, 10);
        list = new ListView(a);
        list.setDivider(new ColorDrawable(ui.border));
        list.setDividerHeight(Math.max(1, ui.dp(.75f)));
        list.setVerticalScrollBarEnabled(false);
        list.setCacheColorHint(Color.TRANSPARENT);
        rows = new Rows();
        list.setAdapter(rows);
        list.setOnItemClickListener((parent, v, pos, id) -> a.selectDay(rows.items.get(pos).date.jdn));
        page.addView(list, new LinearLayout.LayoutParams(MATCH, 0, 1));
        LinearLayout emptyContent = ui.column();
        emptyContent.setGravity(Gravity.CENTER);
        ui.pad(emptyContent, 16, 18, 16, 32);
        emptyContent.addView(ui.image(search ? R.drawable.ic_search : R.drawable.ic_bookmark, ui.accent), ui.box(24,24));
        emptyTitle = ui.text("", SECTION_SP, ui.ink);
        emptyTitle.setTypeface(MEDIUM);
        emptyTitle.setGravity(Gravity.CENTER);
        ui.above(emptyContent, emptyTitle, 12);
        emptyHint = ui.body("", ui.muted);
        emptyHint.setGravity(Gravity.CENTER);
        ui.above(emptyContent, emptyHint, 7);
        // The result area's empty state can outgrow a narrow landscape
        // viewport with the keyboard or large system text. Keep it readable.
        empty=ui.scroll(emptyContent);
        page.addView(empty, new LinearLayout.LayoutParams(MATCH, 0, 1));

        if (search) {
            if(index==null||!index.matches(a.browseYear(true),a.date.calendarStyle,a.date.locale))
                index=new CalendarIndex(a.data,a.browseYear(true),a.date.calendarStyle,a.date.locale);
            filter(a.query);
        } else {
            ArrayList<CalendarIndex.Result> hits = new ArrayList<>();
            TreeSet<Integer> dates = new TreeSet<>();
            ChurchDate anchor=CalendarPreferences.date(a,
                CalendarMath.clampSupported(CalendarMath.gregorianToJdn(a.browseYear(false),1,1)));
            for(String key:a.favorites())
                for(int jdn:ChurchDate.favoritesInCivilYear(key,anchor))dates.add(jdn);
            for (int jdn : dates) {
                ChurchDate date = new ChurchDate(jdn, a.date.calendarStyle, a.date.locale);
                String movable = date.movable();
                hits.add(new CalendarIndex.Result(date, movable.isEmpty() ? date.record(a.data).headline() : movable));
            }
            display(hits, CalendarPreferences.label(a)+" · "+a.browseYear(false), a.getString(R.string.no_favorites), a.getString(R.string.save_hint));
        }
        list.setSelectionFromTop(a.browseFirst, a.browseTop);
        return page;
    }
    private void addSearchBox(LinearLayout page) {
        LinearLayout box = ui.row();
        box.setBackground(ui.shape(ui.surface, FIELD_RADIUS, Color.parseColor(ThemeTokens.controlOutline(ui.dark))));
        ui.pad(box, 13, 0, 0, 0);
        box.addView(ui.image(R.drawable.ic_search, ui.muted), ui.box(ICON,ICON));
        EditText input = ui.field();
        input.setSingleLine();
        input.setTextSize(CONTROL_SP);
        input.setTextColor(ui.ink);
        input.setHintTextColor(ui.muted);
        input.setHint(a.getString(R.string.search_hint));
        input.setContentDescription(a.getString(R.string.search_calendar));
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setTypeface(ui.controlFont());
        input.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        input.setBackgroundColor(Color.TRANSPARENT);
        ui.pad(input, 10, 6, 0, 6);
        input.setMinHeight(ui.dp(TOUCH));
        input.setText(a.query);
        input.setSelection(input.length());
        input.setOnEditorActionListener((v, action, event) -> {
            if (action != EditorInfo.IME_ACTION_SEARCH) return false;
            ((InputMethodManager)a.getSystemService(Context.INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(v.getWindowToken(), 0);
            return true;
        });
        box.addView(input, ui.flex());
        clear = ui.icon(R.drawable.ic_close, ui.muted, a.getString(R.string.clear_search), () -> input.setText(""));
        box.addView(clear, ui.box(48,48));
        ui.above(page, box, 13);
        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                a.query = s.toString();
                filter(a.query);
                list.setSelection(0);
                CalendarMotion.results(list.getVisibility()==View.VISIBLE?list:empty);
            }
            @Override public void afterTextChanged(Editable e) {}
        });
    }
    private void filter(String value) {
        List<CalendarIndex.Result> hits = index.find(value);
        clear.setVisibility(value.isEmpty() ? View.INVISIBLE : View.VISIBLE);
        String title = value.trim().isEmpty() ? a.getString(R.string.feasts_of_year,index.year) : a.getString(R.string.found_count,hits.size())+" · "+index.year;
        display(hits, title, a.getString(R.string.no_results), a.getString(R.string.search_examples));
        // Keep the chosen year explicit even when a query has no hits.
        section.setVisibility(View.VISIBLE);
    }
    private void display(List<CalendarIndex.Result> hits, String title, String headline, String hint) {
        rows.items = hits;
        rows.notifyDataSetChanged();
        section.setText(title);
        section.setVisibility(hits.isEmpty() ? View.GONE : View.VISIBLE);
        list.setVisibility(hits.isEmpty() ? View.GONE : View.VISIBLE);
        empty.setVisibility(hits.isEmpty() ? View.VISIBLE : View.GONE);
        emptyTitle.setText(headline);
        emptyHint.setText(hint);
    }
    void remember() {
        if (list == null) return;
        a.browseFirst = list.getFirstVisiblePosition();
        a.browseTop = list.getChildCount() == 0 ? 0 : list.getChildAt(0).getTop();
    }
    private final class Rows extends BaseAdapter {
        List<CalendarIndex.Result> items = Collections.emptyList();
        @Override public int getCount() { return items.size(); }
        @Override public CalendarIndex.Result getItem(int index) { return items.get(index); }
        @Override public long getItemId(int index) { return getItem(index).date.jdn; }
        @Override public View getView(int index, View recycled, ViewGroup parent) {
            LinearLayout row;
            TextView label, dates;
            if (recycled == null) {
                row = ui.column();
                ui.pad(row, 0, 8, 4, 8);
                dates = ui.metadata("",ui.muted);
                label = ui.reading("", Math.max(16,CalendarUi.READING_SP-1), ui.ink);
                ui.balance(label);
                label.setMinHeight(ui.dp(24));
                row.addView(dates);
                ui.above(row, label, 4);
            } else {
                row = (LinearLayout) recycled;
                dates = (TextView)row.getChildAt(0);
                label = (TextView)row.getChildAt(1);
            }
            CalendarIndex.Result value = getItem(index);
            ChurchDate d = value.date;
            dates.setText(CalendarPreferences.datePair(a,d,false));
            dates.setContentDescription(CalendarPreferences.datePair(a,d,true));
            label.setText(CommemorationUi.label(d,value.label));
            return row;
        }
    }
}
