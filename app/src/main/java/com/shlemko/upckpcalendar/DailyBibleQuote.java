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
        page.addView(ui.metadata(ChurchDate.full(date.civil,date.locale),ui.muted));
        excerpt(a,page,"daily_bible_quote",en?"Holy Scripture":"Святе Письмо",
            quote.text,quote.citation(en),quote.shareText(en),en);
        PatristicThought.Quote fathers=PatristicThought.forDate(a,date);
        if(fathers!=null){
            ui.rule(page);
            excerpt(a,page,"daily_fathers_quote",en?"Church Fathers":"Святі Отці",
                fathers.text(en),fathers.citation(en),fathers.shareText(en),en);
        }
        new CalendarDialog(a,en?"Scripture and the Church Fathers":"Святе Письмо й Отці Церкви",
            ui.scroll(page),CalendarDialog.canPinControls(a.getResources().getConfiguration())).show();
    }
    private static void excerpt(MainActivity a,LinearLayout page,String tag,String heading,
                                String passage,String reference,String payload,boolean en){
        CalendarUi ui=a.ui;
        ui.heading(page,heading);
        TextView text=ui.reading(passage,CalendarUi.READING_SP,ui.ink);
        text.setTag(tag+"_text");text.setTextIsSelectable(true);ui.above(page,text,6);
        TextView citation=ui.metadata(reference,ui.accent);
        citation.setTag(tag+"_citation");citation.setTextIsSelectable(true);ui.above(page,citation,8);
        String label=en?"Share":"Поділитися";
        android.widget.ImageButton share=ui.icon(R.drawable.ic_share,ui.accent,label+" · "+heading,()->{
            Intent send=new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,payload);
            a.startActivity(Intent.createChooser(send,label));
        });
        share.setTag(tag+"_share");ui.cancelClickOnDrag(share);
        LinearLayout.LayoutParams params=ui.box(48,48);params.gravity=android.view.Gravity.END;
        page.addView(share,params);
    }
    private DailyBibleQuote(){}
}
