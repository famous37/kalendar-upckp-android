package com.shlemko.upckpcalendar;

import android.widget.LinearLayout;
import android.widget.TextView;

/** A complete, local devotional reading. No dependency on passage-pack coverage. */
final class DailyBibleQuote {
    static final String OPEN_EXTRA="open_daily_bible_quote";
    private static String title(boolean en){return en?"Scripture quotation of the day":"Цитата зі Святого Письма";}
    static void card(MainActivity a,LinearLayout target,ChurchDate date){
        boolean en="en".equals(date.locale.getLanguage());
        BibleQuoteCycle.Quote quote=BibleQuoteCycle.select(date.jdn,date.calendarStyle,en);
        CalendarUi ui=a.ui;
        LinearLayout card=ui.column();
        ui.card(card);ui.pad(card,12,10,12,8);
        card.addView(ui.sectionLabel(title(en)));
        TextView text=ui.reading(quote.text,CalendarUi.READING_SP,ui.ink);
        text.setTextIsSelectable(true);ui.above(card,text,6);
        card.addView(ui.link(R.drawable.ic_book,quote.citation(en),quote.theme,()->open(a,date)));
        ui.above(target,card,10);
    }
    static void open(MainActivity a,ChurchDate date){
        boolean en="en".equals(date.locale.getLanguage());
        BibleQuoteCycle.Quote quote=BibleQuoteCycle.select(date.jdn,date.calendarStyle,en);
        CalendarUi ui=a.ui;LinearLayout page=ui.page();
        CalendarUi.dayHeader(a,page,date);
        ui.heading(page,quote.theme);
        TextView text=ui.reading(quote.text,CalendarUi.READING_SP,ui.ink);
        text.setTextIsSelectable(true);ui.above(page,text,10);
        ui.above(page,ui.metadata(quote.citation(en),ui.accent),12);
        ui.above(page,ui.metadata(quote.edition,ui.muted),8);
        ui.above(page,ui.metadata(en?"A devotional selection; not an additional appointed daily reading.":
            "Цитата для духовного читання; не додаткове уставне читання дня.",ui.muted),8);
        CalendarDialog.read(a,title(en),ui.scroll(page));
    }
    private DailyBibleQuote(){}
}
