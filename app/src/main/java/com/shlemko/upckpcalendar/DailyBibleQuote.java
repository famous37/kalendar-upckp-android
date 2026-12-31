package com.shlemko.upckpcalendar;

import android.content.Intent;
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
        card.addView(ui.link(R.drawable.ic_bible_quote,quote.citation(en),quote.theme,()->open(a,date)));
        ui.above(target,card,10);
    }
    static void open(MainActivity a,ChurchDate date){
        boolean en="en".equals(date.locale.getLanguage());
        BibleQuoteCycle.Quote quote=BibleQuoteCycle.select(date.jdn,date.calendarStyle,en);
        CalendarUi ui=a.ui;LinearLayout page=ui.page();
        CalendarUi.dayHeader(a,page,date);
        ui.heading(page,quote.theme);
        TextView text=ui.reading(quote.text,CalendarUi.READING_SP,ui.ink);
        text.setTag("daily_bible_quote_text");
        text.setTextIsSelectable(true);ui.above(page,text,10);
        TextView citation=ui.metadata(quote.citation(en),ui.accent);
        citation.setTag("daily_bible_quote_citation");
        citation.setTextIsSelectable(true);ui.above(page,citation,12);
        // Edition information is in Sources and Licences; the quote reader
        // retains only the devotional text and its exact biblical citation.
        CalendarDialog dialog=new CalendarDialog(a,title(en),ui.scroll(page));
        TextView share=dialog.action(en?"Share":"Поділитися",()->{
            Intent send=new Intent(Intent.ACTION_SEND).setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT,quote.shareText(en));
            a.startActivity(Intent.createChooser(send,en?"Share":"Поділитися"));
        });
        share.setTag("daily_bible_quote_share");
        ui.buttonSymbol(share,R.drawable.ic_share,share.getCurrentTextColor());
        dialog.show();
    }
    private DailyBibleQuote(){}
}
