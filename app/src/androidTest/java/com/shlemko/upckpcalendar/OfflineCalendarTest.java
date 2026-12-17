package com.shlemko.upckpcalendar;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.ConnectivityManager;
import android.provider.Settings;
import androidx.test.platform.app.InstrumentationRegistry;
import java.io.InputStream;
import java.util.Collection;
import java.util.Locale;
import org.junit.Test;
import static org.junit.Assert.*;
import static org.junit.Assume.assumeTrue;

public class OfflineCalendarTest {
    private static void assertOffline(Context c) {
        assertEquals(1, Settings.Global.getInt(c.getContentResolver(),
                Settings.Global.AIRPLANE_MODE_ON, 0));
        assertNull("Unexpected active network",
                c.getSystemService(ConnectivityManager.class).getActiveNetwork());
    }

    @Test public void bundledDaysAndIconsWithoutNetwork() throws Exception {
        assumeTrue("true".equals(InstrumentationRegistry.getArguments().getString("offlineAudit")));
        Context c = InstrumentationRegistry.getInstrumentation().getTargetContext();
        assertOffline(c);
        CalendarData data = CalendarData.load(c);
        for (CalendarStyle style : CalendarStyle.values()) {
            for (Locale locale : new Locale[]{new Locale("uk"), Locale.ENGLISH}) {
                for (int jdn : new int[]{CalendarMath.gregorianToJdn(2027,1,7),
                        CalendarMath.gregorianToJdn(2028,2,29),
                        CalendarMath.gregorianToJdn(2028,12,31)}) {
                    ChurchDate day = new ChurchDate(jdn, style, locale);
                    String title = day.record(data).headline();
                    assertTrue(style + " " + locale + " " + jdn,
                            title != null && !title.trim().isEmpty());
                }
            }
        }
        Collection<Artwork.Work> works = Artwork.catalogue(c);
        assertFalse(works.isEmpty());
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = 8;
        for (Artwork.Work work : works) {
            try (InputStream in = c.getAssets().open("art/" + work.id + ".webp")) {
                Bitmap image = BitmapFactory.decodeStream(in, null, options);
                assertNotNull(work.id, image);
                image.recycle();
            }
        }
        assertOffline(c);
    }
}
