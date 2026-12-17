package com.shlemko.upckpcalendar;

import android.app.Instrumentation;
import android.appwidget.AppWidgetHost;
import android.appwidget.AppWidgetHostView;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;
import android.widget.TextView;
import androidx.test.platform.app.InstrumentationRegistry;
import java.util.TimeZone;
import org.junit.Test;
import static org.junit.Assert.*;
import static org.junit.Assume.assumeTrue;

/** Disposable personal CI emulator only. No system clock changes. */
public class WidgetHostRolloverTest {
    private final Instrumentation runner = InstrumentationRegistry.getInstrumentation();
    private final Context context = runner.getTargetContext();
    private final AppWidgetManager manager = AppWidgetManager.getInstance(context);
    private final Class<?>[] providers = {CalendarWidget.class, CompactCalendarWidget.class,
            LargeCalendarWidget.class};
    private final int[] ids = new int[3];
    private final AppWidgetHostView[] views = new AppWidgetHostView[3];

    private void awaitDates() {
        ChurchDate day = CalendarPreferences.date(context, ChurchDate.today());
        int[] primary = CalendarPreferences.prefs(context).getBoolean("church_first",true)
                ? day.old : day.civil;
        String shortDate = CalendarWidget.shortDate(primary);
        String full = ChurchDate.full(primary,day.locale);
        String[] actual = new String[3];
        long deadline = SystemClock.elapsedRealtime() + 15000;
        do {
            runner.runOnMainSync(() -> {
                for (int i=0; i<views.length; i++) {
                    TextView date = views[i].findViewById(R.id.widget_date);
                    actual[i] = date == null ? null : date.getText().toString();
                }
            });
            boolean ready = true;
            for (String text : actual) ready &= shortDate.equals(text) || full.equals(text);
            if (ready) return;
            SystemClock.sleep(150);
        } while (SystemClock.elapsedRealtime() < deadline);
        fail("Expected " + shortDate + " or " + full + ", got " + java.util.Arrays.toString(actual));
    }

    private void resizeAndAwaitCards(int width,int height,boolean compact) {
        android.os.Bundle size=new android.os.Bundle();
        size.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,width);
        size.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH,width);
        size.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,height);
        size.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,height);
        for (int id:ids) manager.updateAppWidgetOptions(id,size);
        long deadline=SystemClock.elapsedRealtime()+15000;
        boolean[] ready=new boolean[views.length];
        do {
            runner.runOnMainSync(()->{
                for (int i=0;i<views.length;i++) {
                    android.view.View card=views[i].findViewById(R.id.widget_card);
                    TextView title=views[i].findViewById(R.id.widget_title);
                    ready[i]=card!=null && card.hasOnClickListeners() && card.getBackground()!=null
                            && title!=null && (title.getVisibility()==android.view.View.VISIBLE)==!compact;
                }
            });
            if (ready[0] && ready[1] && ready[2]) return;
            SystemClock.sleep(150);
        } while (SystemClock.elapsedRealtime()<deadline);
        fail("Widget tap/resize at "+width+"x"+height+": "+java.util.Arrays.toString(ready));
    }

    @Test public void allBoundProvidersUpdateAfterRollover() {
        assumeTrue("true".equals(InstrumentationRegistry.getArguments().getString("offlineAudit"))
                && context.getPackageName().endsWith(".personaltest"));
        TimeZone original = TimeZone.getDefault();
        AppWidgetHost host = new AppWidgetHost(context, 48623);
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("GMT-12:00"));
            int first = ChurchDate.today();
            for (int i=0; i<ids.length; i++) {
                ids[i] = host.allocateAppWidgetId();
                ComponentName provider = new ComponentName(context,providers[i]);
                runner.getUiAutomation().adoptShellPermissionIdentity("android.permission.BIND_APPWIDGET");
                try {
                    assertTrue(provider.toString(),manager.bindAppWidgetIdIfAllowed(ids[i],provider));
                } finally {
                    runner.getUiAutomation().dropShellPermissionIdentity();
                }
            }
            runner.runOnMainSync(() -> {
                host.startListening();
                for (int i=0; i<ids.length; i++)
                    views[i] = host.createView(context,ids[i],manager.getAppWidgetInfo(ids[i]));
            });
            CalendarWidget.refreshAll(context);
            awaitDates();
            // Reuse the existing host: all three providers must attach the tap
            // listener and background, and respond to real host option changes.
            resizeAndAwaitCards(130,62,true);
            awaitDates();
            resizeAndAwaitCards(320,210,false);
            awaitDates();
            // Local dates one day apart at the same instant.
            TimeZone.setDefault(TimeZone.getTimeZone("GMT+12:00"));
            assertEquals(first+1,ChurchDate.today());
            context.sendBroadcast(new Intent(context, CalendarWidget.class)
                    .setAction("com.shlemko.upckpcalendar.WIDGET_ROLLOVER"));
            awaitDates();
        } finally {
            TimeZone.setDefault(original);
            host.stopListening();
            host.deleteHost();
            CalendarWidget.refreshAll(context);
        }
    }
}
