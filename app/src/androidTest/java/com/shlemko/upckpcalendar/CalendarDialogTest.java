package com.shlemko.upckpcalendar;

import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.RootMatchers.isDialog;
import static androidx.test.espresso.matcher.ViewMatchers.*;

@RunWith(AndroidJUnit4.class)
public class CalendarDialogTest {
    @Rule public ActivityScenarioRule<MainActivity> rule=new ActivityScenarioRule<>(MainActivity.class);
    @Test public void commonHeaderAndReadingTypography(){
        rule.getScenario().onActivity(a->{
            CalendarUi ui=a.ui;
            LinearLayout body=ui.page();
            TextView text=ui.reading("Reading sample",a.fontSize(),ui.ink);
            assertEquals("Reading typeface must match another rendered Noto Serif view",ui.serif("Reference",a.fontSize(),ui.ink).getTypeface(),text.getTypeface());
            assertEquals("Reading foreground",ui.ink,text.getCurrentTextColor());
            EditText field=ui.field();
            field.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
            field.measure(android.view.View.MeasureSpec.makeMeasureSpec(ui.dp(100),android.view.View.MeasureSpec.EXACTLY),android.view.View.MeasureSpec.makeMeasureSpec(0,android.view.View.MeasureSpec.UNSPECIFIED));
            assertTrue("Field measured touch target: "+field.getMeasuredHeight(),field.getMeasuredHeight()>=ui.dp(48));
            assertEquals("Field foreground",ui.ink,field.getCurrentTextColor());
            body.addView(text);body.addView(field);
            CalendarDialog modal=new CalendarDialog(a,"Modal QA",ui.scroll(body));
            modal.show();
            assertTrue("Dialog shown",modal.dialog.isShowing());
        });
        onView(withText("Modal QA")).inRoot(isDialog()).check(matches(isDisplayed()));
        onView(withText("Reading sample")).inRoot(isDialog()).check(matches(isDisplayed()));
        onView(org.hamcrest.Matchers.allOf(isAssignableFrom(android.widget.ImageButton.class),
            withParent(hasDescendant(withText("Modal QA"))))).inRoot(isDialog()).perform(click());
    }
    @Test public void motionResetRestoresAllViewProperties(){
        rule.getScenario().onActivity(a->{
            android.view.View view=new android.view.View(a);
            view.setAlpha(.4f);view.setTranslationX(20f);view.setTranslationY(10f);
            view.setScaleX(.95f);view.setScaleY(.95f);
            CalendarMotion.reset(view);
            assertEquals(1f,view.getAlpha(),0f);
            assertEquals(0f,view.getTranslationX(),0f);
            assertEquals(0f,view.getTranslationY(),0f);
            assertEquals(1f,view.getScaleX(),0f);
            assertEquals(1f,view.getScaleY(),0f);
        });
    }
    @Test public void shortDialogUsesWrapContentAndVisibleActions(){
        rule.getScenario().onActivity(a->{
            CalendarUi ui=a.ui;
            LinearLayout body=ui.page();body.addView(ui.text("Short form",16,ui.ink));
            CalendarDialog sheet=new CalendarDialog(a,"Compact QA",ui.scroll(body),true);
            sheet.action("Confirm",sheet::dismiss);sheet.secondaryAction("Today QA",sheet::dismiss);
            sheet.show();
            assertEquals("Short form must wrap its content",CalendarUi.WRAP,sheet.dialog.getWindow().getAttributes().height);
        });
        onView(withText("Short form")).inRoot(isDialog()).check(matches(isDisplayed()));
        onView(withText("Today QA")).inRoot(isDialog()).check(matches(isDisplayed()));
        onView(withText("Confirm")).inRoot(isDialog()).perform(click());
    }
    @Test public void thirdActionRestoresVerticalLayout(){
        rule.getScenario().onActivity(a->{
            CalendarUi ui=a.ui;
            CalendarDialog sheet=new CalendarDialog(a,"Actions QA",ui.scroll(ui.page()),true);
            sheet.action("Confirm",sheet::dismiss);
            sheet.secondaryAction("Today",sheet::dismiss);
            sheet.action("Other",sheet::dismiss);
            assertEquals(LinearLayout.VERTICAL,sheet.actions.getOrientation());
            assertEquals(3,sheet.actions.getChildCount());
            for(int i=0;i<3;i++)assertEquals(CalendarUi.MATCH,sheet.actions.getChildAt(i).getLayoutParams().width);
            sheet.show();sheet.dismiss();
        });
    }
    @Test public void settingsSwitchHasNativeStatesAndMovesOnOldAndroidToo(){
        android.content.Context ctx=androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().getTargetContext();
        android.content.SharedPreferences prefs=CalendarPreferences.prefs(ctx);
        boolean had=prefs.contains("church_first"),prior=prefs.getBoolean("church_first",true);
        assertTrue(prefs.edit().putBoolean("church_first",true).commit());
        try{
            rule.getScenario().recreate();
            onView(withContentDescription("Налаштування")).perform(click());
            onView(withText("Календар і мова")).perform(click());
            int[] centers={0,0};
            for(int i=0;i<2;i++){
                final int index=i;boolean enabled=i==0;
                onView(withContentDescription("Церковна дата на першому місці")).perform(ReaderTestActions.safeScrollTo())
                    .check((view,error)->{
                        if(error!=null)throw error;
                        android.widget.Switch sw=(android.widget.Switch)view;
                        sw.jumpDrawablesToCurrentState();
                        assertFalse(sw.getShowText());
                        assertTrue(sw.getParent() instanceof CalendarToggle);
                        android.view.accessibility.AccessibilityNodeInfo node=sw.createAccessibilityNodeInfo();
                        try{
                            assertTrue(node.isCheckable());assertEquals(enabled,node.isChecked());
                            assertEquals("android.widget.Switch",node.getClassName().toString());
                        }finally{node.recycle();}
                        assertTrue("48dp touch target",sw.getWidth()>=Math.round(48*sw.getResources().getDisplayMetrics().density)
                            &&sw.getHeight()>=Math.round(48*sw.getResources().getDisplayMetrics().density));
                        android.graphics.Bitmap pixels=android.graphics.Bitmap.createBitmap(sw.getWidth(),sw.getHeight(),android.graphics.Bitmap.Config.ARGB_8888);
                        try{
                            sw.draw(new android.graphics.Canvas(pixels));
                            centers[index]=sw.getThumbDrawable().getBounds().centerX();
                        }finally{pixels.recycle();}
                    });
                if(enabled)onView(withContentDescription("Церковна дата на першому місці")).perform(click());
            }
            assertTrue("Position also distinguishes the control without colour",centers[0]>centers[1]);
            assertFalse(prefs.getBoolean("church_first",true));
        }finally{
            android.content.SharedPreferences.Editor edit=prefs.edit();
            if(had)edit.putBoolean("church_first",prior);else edit.remove("church_first");
            assertTrue(edit.commit());
        }
    }
    @Test public void dateDialogDoesNotChangeCalendarPreferenceUntilSelection(){
        rule.getScenario().onActivity(a->{
            CalendarStyle original=CalendarPreferences.style(a);
            DateNavigation.show(a,CalendarMath.gregorianToJdn(2026,12,7),false);
            assertSame(original,CalendarPreferences.style(a));
        });
        onView(withText("2026")).inRoot(isDialog()).check(matches(isDisplayed()));
        androidx.test.espresso.Espresso.pressBack();
    }
    @Test public void parishDateCanBeEditedAndClearedWithoutMovingTheCalendar(){
        android.content.Context context=androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().getTargetContext();
        android.content.SharedPreferences prefs=CalendarPreferences.prefs(context);
        boolean existed=prefs.contains("parish_date");
        int prior=CalendarPreferences.readInt(prefs,"parish_date",0);
        int[] selected={0};
        CalendarStyle original=CalendarPreferences.style(context);
        boolean en="en".equals(CalendarPreferences.language(context).getLanguage());
        String month=en?"Month":"Місяць",day=en?"Day":"День",save=en?"Save":"Зберегти";
        try{
            assertTrue(prefs.edit().putInt("parish_date",1225).commit());
            rule.getScenario().onActivity(a->{
                selected[0]=a.date.jdn;
                a.navigate(MainActivity.Screen.SETTINGS);
                android.view.View root=a.findViewById(android.R.id.content);
                if((a.settingsGroups&(1<<2))==0)assertTrue(root.findViewWithTag("settings_group_2").performClick());
                assertTrue(root.findViewWithTag("settings_parish_feast").performClick());
                for(CalendarStyle style:CalendarStyle.values()){
                    ChurchDate anchor=new ChurchDate(ReaderTestActions.civilJdn(2027,1,15),style,a.date.locale);
                    assertEquals(229,RubricGuide.key(style.date(DateNavigation.feastOccurrence(anchor,229))));
                    assertEquals(0,DateNavigation.feastOccurrence(anchor,230));
                }
            });
            onView(withContentDescription(day)).inRoot(isDialog()).check(matches(withText("25")));
            onView(withContentDescription(month)).inRoot(isDialog()).perform(replaceText("13"));
            onView(withText(save)).inRoot(isDialog()).check(matches(org.hamcrest.Matchers.not(isEnabled())));
            onView(withContentDescription(month)).inRoot(isDialog()).perform(replaceText("6"));
            onView(withContentDescription(day)).inRoot(isDialog()).perform(replaceText("24"));
            assertEquals(1225,prefs.getInt("parish_date",0));
            onView(withText(save)).inRoot(isDialog()).perform(click());
            assertEquals(624,prefs.getInt("parish_date",0));
            rule.getScenario().onActivity(a->{
                assertEquals(MainActivity.Screen.SETTINGS,a.screen);
                assertEquals(selected[0],a.date.jdn);
                assertTrue((a.settingsGroups&(1<<2))!=0);
                assertTrue(a.findViewById(android.R.id.content).findViewWithTag("settings_parish_feast").performClick());
            });
            onView(withContentDescription(day)).inRoot(isDialog()).check(matches(withText("24")));
            onView(withContentDescription(month)).inRoot(isDialog()).check(matches(withText("6")));
            onView(withText(en?"Clear date":"Вилучити дату")).inRoot(isDialog()).perform(click());
            assertEquals(0,prefs.getInt("parish_date",-1));
            assertSame(original,CalendarPreferences.style(context));
            rule.getScenario().onActivity(a->assertEquals(selected[0],a.date.jdn));
        }finally{
            android.content.SharedPreferences.Editor restore=prefs.edit();
            if(existed)restore.putInt("parish_date",prior);else restore.remove("parish_date");
            assertTrue(restore.commit());
        }
    }
}
