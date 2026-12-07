package com.shlemko.upckpcalendar;

import android.content.Context;
import android.content.SharedPreferences;
import android.widget.TextView;
import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

/** Font preference must scale every text role once, including controls and dialogs. */
@RunWith(AndroidJUnit4.class)
public class GlobalTypographyTest {
    @Rule public final ActivityScenarioRule<MainActivity> rule=new ActivityScenarioRule<>(MainActivity.class);
    private float[] measure(int size) {
        Context c=InstrumentationRegistry.getInstrumentation().getTargetContext();
        assertTrue(CalendarPreferences.prefs(c).edit().putInt("fontSize",size).commit());
        rule.getScenario().recreate();
        float[] result=new float[6];
        rule.getScenario().onActivity(a->{
            assertEquals(size,a.fontSize());
            float system=a.getApplicationContext().getResources().getConfiguration().fontScale;
            assertEquals(system*size/18f,a.getResources().getConfiguration().fontScale,.02f);
            CalendarUi ui=a.ui;
            result[0]=ui.screenTitle("Title").getTextSize();
            result[1]=ui.metadata("Metadata",ui.muted).getTextSize();
            result[2]=ui.reading("Reading",CalendarUi.READING_SP,ui.ink).getTextSize();
            result[3]=ui.button("Action",()->{}).getTextSize();
            result[4]=ui.field().getTextSize();
            result[5]=((TextView)ui.dialogHeader("Dialog","Close",()->{}).getChildAt(0)).getTextSize();
        });
        return result;
    }
    @Test public void everyTextRoleScalesAndRestores() {
        Context c=InstrumentationRegistry.getInstrumentation().getTargetContext();
        SharedPreferences prefs=CalendarPreferences.prefs(c);
        int previous=prefs.getInt("fontSize",18);
        try {
            float[] small=measure(16), normal=measure(18), medium=measure(20), bigger=measure(24), large=measure(28);
            for(int i=0;i<normal.length;i++){
                assertTrue("Role "+i+" should grow",large[i]>bigger[i] && bigger[i]>medium[i] && medium[i]>normal[i] && normal[i]>small[i]);
            }
            assertArrayEquals(normal,measure(18),.05f);
            final int[] day=new int[1];
            rule.getScenario().onActivity(a->{
                day[0]=a.date.jdn;
                a.setFontSize(28);
            });
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            rule.getScenario().onActivity(a->{assertEquals(28,a.fontSize());assertEquals(day[0],a.date.jdn);});
        } finally {
            prefs.edit().putInt("fontSize",previous).commit();
            rule.getScenario().recreate();
        }
    }
}
