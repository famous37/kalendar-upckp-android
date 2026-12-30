package com.shlemko.upckpcalendar;

import java.util.Locale;

/** Only public calendar state goes in links. Language is the recipient's choice. */
final class CalendarLink {
    private CalendarLink() {}
    static String day(int[] civil, CalendarStyle style) {
        String id = style == CalendarStyle.REVISED_JULIAN ? "revised"
                : style == CalendarStyle.GREGORIAN ? "gregorian" : "julian";
        return String.format(Locale.ROOT,
                "https://famous37.github.io/kalendar-upckp-android/#date=%04d-%02d-%02d&style=%s",
                civil[0], civil[1], civil[2], id);
    }
}
