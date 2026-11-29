package com.shlemko.upckpcalendar;

import android.app.Instrumentation;
import android.app.Notification;
import android.app.NotificationManager;
import android.app.UiAutomation;
import android.appwidget.*;
import android.content.*;
import android.os.Bundle;
import android.os.SystemClock;
import android.service.notification.StatusBarNotification;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import java.util.ArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

/** OS integration checks on the disposable Android 17 release-validation emulator. */
@RunWith(AndroidJUnit4.class)
public class HomeIntegrationTest {
    @Rule public final ActivityScenarioRule<MainActivity> scenario=new ActivityScenarioRule<>(MainActivity.class);
    private final Instrumentation instrumentation=InstrumentationRegistry.getInstrumentation();
    private final ArrayList<AppWidgetHostView> widgets=new ArrayList<>();
    private AppWidgetHost host;
    @Test public void launcherRendersAllThreeProvidersAndDisplaysTodaysChurchDate() {
        UiAutomation automation=instrumentation.getUiAutomation();
        automation.adoptShellPermissionIdentity("android.permission.BIND_APPWIDGET");
        try {
            scenario.getScenario().onActivity(a -> {
                AppWidgetManager manager=AppWidgetManager.getInstance(a);
                host=new AppWidgetHost(a,4031);
                host.startListening();
                LinearLayout column=new LinearLayout(a);
                column.setOrientation(LinearLayout.VERTICAL);
                a.setContentView(column);
                CalendarWidget[] providers={new CompactCalendarWidget(),new CalendarWidget(),new LargeCalendarWidget()};
                int[] heights={90,126,190};
                for(int i=0;i<providers.length;i++) {
                    int id=host.allocateAppWidgetId();
                    ComponentName component=new ComponentName(a,providers[i].getClass());
                    assertTrue("Widget bind: "+component,manager.bindAppWidgetIdIfAllowed(id,component));
                    AppWidgetProviderInfo info=manager.getAppWidgetInfo(id);assertNotNull(info);
                    AppWidgetHostView widget=host.createView(a,id,info);
                    column.addView(widget,a.ui.box(-1,heights[i])); widgets.add(widget);
                    providers[i].onUpdate(a,manager,new int[]{id});
                }
            });
            AtomicBoolean ready=new AtomicBoolean();
            for(int i=0;i<45 && !ready.get();i++) {
                instrumentation.waitForIdleSync();
                instrumentation.runOnMainSync(()->{
                    String expected=ChurchDate.format(new ChurchDate(ChurchDate.today()).old);
                    boolean ok=widgets.size()==3;
                    for(AppWidgetHostView widget:widgets) {
                        TextView date=widget.findViewById(R.id.widget_date);
                        TextView memorial=widget.findViewById(R.id.widget_saints);
                        ok &= date!=null && expected.contentEquals(date.getText()) && memorial!=null && memorial.length()>0;
                    }
                    ready.set(ok);
                });
                if(!ready.get())SystemClock.sleep(100);
            }
            assertTrue("Each RemoteViews host should receive the current calendar entry",ready.get());
        } finally {
            instrumentation.runOnMainSync(()->{if(host!=null){host.stopListening();host.deleteHost();}});
            automation.dropShellPermissionIdentity();
        }
    }
    @Test public void reminderReceiverPostsAnActualCalendarNotification() {
        Context c=instrumentation.getTargetContext();
        instrumentation.getUiAutomation().grantRuntimePermission(c.getPackageName(),"android.permission.POST_NOTIFICATIONS");
        SharedPreferences p=c.getSharedPreferences("calendar_settings",0);
        boolean old=p.getBoolean("daily_reminder",false);
        NotificationManager manager=c.getSystemService(NotificationManager.class);
        try {
            manager.cancel(673);
            p.edit().putBoolean("daily_reminder",true).commit();
            c.sendBroadcast(new Intent(c,DailyReminder.class).setAction("com.shlemko.upckpcalendar.DAILY"));
            for(int i=0;i<60;i++) {
                for(StatusBarNotification status:manager.getActiveNotifications()) {
                    if(status.getId()!=673)continue;
                    Notification n=status.getNotification();
                    assertEquals("church_day",n.getChannelId());
                    assertNotNull(n.contentIntent);
                    Bundle extras=n.extras;
                    assertTrue(extras.getCharSequence(Notification.EXTRA_TITLE).toString().contains(ChurchDate.format(new ChurchDate(ChurchDate.today()).old)));
                    assertTrue(extras.getCharSequence(Notification.EXTRA_TEXT).length()>0);
                    return;
                }
                SystemClock.sleep(100);
            }
            fail("NotificationManager did not receive the reminder");
        } finally {
            manager.cancel(673);p.edit().putBoolean("daily_reminder",old).commit();DailyReminder.schedule(c);
        }
    }
}
