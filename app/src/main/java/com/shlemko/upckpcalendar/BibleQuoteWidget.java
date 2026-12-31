package com.shlemko.upckpcalendar;

/** Optional Scripture quotation panel; the Gospel reading widget stays separate. */
public final class BibleQuoteWidget extends CalendarWidget {
    @Override protected int layoutResource(){return R.layout.widget_quote;}
}
