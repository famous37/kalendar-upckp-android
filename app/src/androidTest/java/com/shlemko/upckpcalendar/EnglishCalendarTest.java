package com.shlemko.upckpcalendar;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import java.util.Locale;
import static org.junit.Assert.*;
public class EnglishCalendarTest {
    @Test public void englishCalendarHasEveryFixedDay() throws Exception {
        CalendarData data=CalendarData.load(InstrumentationRegistry.getInstrumentation().getTargetContext());
        Locale old=ChurchDate.language; CalendarStyle style=ChurchDate.style;
        try {
            ChurchDate.language=Locale.ENGLISH;
            for(CalendarStyle mode:CalendarStyle.values()) {
                ChurchDate.style=mode;
                int start=CalendarMath.gregorianToJdn(2027,1,1);
                for(int j=start;j<start+365;j++) {
                    ChurchDate d=new ChurchDate(j);
                    assertFalse(d.record(data).headline().trim().isEmpty());
                }
            }
            ChurchDate.style=CalendarStyle.JULIAN;
            ChurchDate christmas=new ChurchDate(CalendarMath.gregorianToJdn(2027,1,7));
            assertEquals("Nativity of Christ",christmas.record(data).feast);
            assertTrue(new ChurchDate(CalendarMath.gregorianToJdn(2027,1,14)).record(data).saints.toString().contains("Basil"));
        } finally { ChurchDate.language=old; ChurchDate.style=style; }
    }
}
