package com.shlemko.upckpcalendar;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import static com.shlemko.upckpcalendar.CalendarUi.*;

public final class MainActivity extends Activity {
    enum Screen { DAY, MONTH, SEARCH, FAVORITES, PRAYERBOOK, SETTINGS, ABOUT, ARTICLE }
    private static final Screen[] TABS = {Screen.DAY, Screen.MONTH, Screen.SEARCH, Screen.FAVORITES, Screen.PRAYERBOOK};
    private static final int[] TAB_NAMES = {R.string.day_tab,R.string.month_tab,R.string.search_tab,R.string.favorites_tab,R.string.prayerbook_tab};
    private static final int[] TAB_ICONS = {R.drawable.ic_book, R.drawable.ic_month, R.drawable.ic_search, R.drawable.ic_bookmark, R.drawable.ic_prayerbook};
    static final Locale UK = Locale.forLanguageTag("uk-UA");
    CalendarUi ui;
    CalendarData data;
    Bundle pendingCalendarPrint;
    java.util.function.Supplier<Bundle> calendarPrintForm,cardDraft;
    // UI-owned print preparation/preview tasks must not outlive their activity.
    // A validated pending system-picker request or provider write is separate.
    final java.util.Set<Runnable> calendarPrintCleanups=new java.util.LinkedHashSet<>();
    SharedPreferences prefs;
    PrayerBookState prayerBook;
    Runnable prayerShareAction,prayerPreviousAction,prayerNextAction;
    boolean prayerPrintAvailable;
    private int prayerToolbarWidth=-1;
    ChurchDate date;
    int monthAnchor, dayScroll, browseFirst, browseTop;
    private int dayFirst;
    int settingsGroups;
    // Expanded sections are a transient UI session, not a calendar preference.
    // A saved Bundle may be restored after process death; only a recreation
    // in the current process may preserve the existing open sections.
    private static long settingsSession=System.nanoTime();
    private boolean resetSettingsOnStart;
    private int monthScroll, monthHorizontal, settingsScroll, searchFirst, searchTop, savedFirst, savedTop;
    private int searchYear, favoritesYear;
    private static final int MAX_RELATED_HISTORY=16;
    private final java.util.ArrayDeque<int[]> relatedHistory=new java.util.ArrayDeque<>();
    private float downX, downY;
    private boolean swipeEligible;
    private Screen swipeScreen;
    private String swipePrayerId;
    private boolean horizontalGesture;
    private android.window.OnBackInvokedCallback backHandler;
    private int previousAccent;
    private android.animation.ValueAnimator accentAnimator;
    String query = "";
    Screen screen = Screen.DAY;
    private Screen detailOrigin = Screen.DAY, settingsOrigin = Screen.DAY, articleOrigin = Screen.SETTINGS;
    private int articleScroll;
    int articleSection=-1;
    private int articleLastSection=-1, articleLastScroll;
    private int observedToday, lastMonthDay;
    private static final Object RECONFIGURING=new Object();
    private boolean returnToToday, freshCalendarOnOpen, externalActivity;
    private final Set<android.app.Dialog> calendarDialogs=
        Collections.newSetFromMap(new java.util.WeakHashMap<android.app.Dialog,Boolean>());
    private LinearLayout root, bar, tabs;
    private FrameLayout stage;
    private int safeTop,safeBottom;
    private boolean keyboardVisible, horizontalTabs;
    private View pageView;
    private MonthPage monthPage;
    private BrowsePage browse;
    private SourceYear2018 readings;

    private final BroadcastReceiver clock = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) { checkToday(); }
    };

    @Override protected void attachBaseContext(Context base) {
        super.attachBaseContext(CalendarPreferences.activityContext(base));
    }
    @Override public void onCreate(Bundle saved) {
        UiTheme.apply(this);
        super.onCreate(saved);
        prefs = getSharedPreferences("calendar_settings", MODE_PRIVATE);
        ChurchDate.style=CalendarPreferences.style(this);
        ChurchDate.language=CalendarPreferences.language(this);
        prayerBook=new PrayerBookState(prefs,ChurchDate.language);
        if(saved!=null)prayerBook.restore(saved.getBundle("prayerbook"));
        articleLastSection=Math.max(-1,Math.min(4,CalendarPreferences.readInt(prefs,"article_last_section",-1)));
        articleLastScroll=Math.max(0,CalendarPreferences.readInt(prefs,"article_last_scroll",0));
        try { data = CalendarData.load(this); }
        catch (Exception e) {
            new AlertDialog.Builder(this).setMessage(getString(R.string.load_failed))
                    .setPositiveButton(getString(R.string.close), (dialog, which) -> finish()).show();
            return;
        }
        observedToday = ChurchDate.today();
        // A launch is a fresh calendar, not the last day saved by an older build.
        // Dated notifications and widgets still have priority over today.
        int reminderDay=fromHistory(getIntent())?0:DailyReminder.targetDay(getIntent());
        date = new ChurchDate(reminderDay!=0?reminderDay:observedToday);
        monthAnchor = date.jdn;
        lastMonthDay=date.jdn;
        if (saved != null) {
            pendingCalendarPrint=saved.getBundle("pendingCalendarPrint");
            date = new ChurchDate(CalendarMath.clampSupported(saved.getInt("day", date.jdn)));
            monthAnchor = CalendarMath.clampSupported(saved.getInt("month", date.jdn));
            lastMonthDay=saved.getInt("lastMonthDay",date.jdn);
            screen = Screen.valueOf(saved.getString("screen", Screen.DAY.name()));
            detailOrigin = Screen.valueOf(saved.getString("detailOrigin", Screen.DAY.name()));
            settingsOrigin = Screen.valueOf(saved.getString("settingsOrigin", Screen.DAY.name()));
            articleOrigin = Screen.valueOf(saved.getString("articleOrigin", Screen.SETTINGS.name()));
            articleScroll = saved.getInt("articleScroll",0);
            articleSection = Math.max(-1,Math.min(4,saved.getInt("articleSection",-1)));
            dayFirst = saved.getInt("dayFirst",0);
            dayScroll = saved.containsKey("dayFirst")?saved.getInt("scroll",0):0;
            query = saved.getString("query", "");
            browseFirst = saved.getInt("browseFirst");
            browseTop = saved.getInt("browseTop");
            monthScroll=saved.getInt("monthScroll"); monthHorizontal=saved.getInt("monthHorizontal");
            if(saved.getLong("settingsSession",0)==settingsSession){
                settingsGroups=saved.getInt("settingsGroups",0)&63;
                settingsScroll=Math.max(0,saved.getInt("settingsScroll",0));
            }
            searchYear=saved.getInt("searchYear");favoritesYear=saved.getInt("favoritesYear");
            int[] related=saved.getIntArray("relatedHistory");
            if(related!=null)for(int i=0;i+2<related.length&&relatedHistory.size()<MAX_RELATED_HISTORY;i+=3)
                if(DateNavigation.supported(related[i]))
                    relatedHistory.addLast(new int[]{related[i],Math.max(0,related[i+1]),related[i+2]});
            searchFirst=saved.getInt("searchFirst");searchTop=saved.getInt("searchTop");
            savedFirst=saved.getInt("savedFirst");savedTop=saved.getInt("savedTop");
            // Recents can reconstruct a stopped activity in the SAME process.
            // Only an actual configuration relaunch retains this instance marker.
            freshCalendarOnOpen=saved.getBoolean("freshCalendarOnOpen");
            if((getLastNonConfigurationInstance()!=RECONFIGURING||saved.getBoolean("returnToToday"))
                    &&saved.getBoolean("calendarCanReset",saved.getBoolean("plainCalendar",false))){
                if(screen==Screen.DAY||screen==Screen.MONTH)resetCalendarDate();
                else freshCalendarOnOpen=true;
            }
        }
        ui = new CalendarUi(this);
        browse = new BrowsePage(this);
        buildShell();
        render();
        if(saved!=null&&pendingCalendarPrint==null){
            Bundle restored=saved.getBundle("calendarPrintForm");
            if(restored!=null)root.post(()->{
                if(!isFinishing()&&!isDestroyed()){
                    if(restored.getBoolean("prayerbook"))PrayerPrint.show(this,restored);
                    else if(restored.getBoolean("bulletin"))ParishBulletin.show(this,restored);
                    else CalendarPrint.show(this,monthAnchor,restored);
                }
            });
        }
        UpdateWorker.schedule(this);
        if(saved==null&&!fromHistory(getIntent()))consumeDailyContent(getIntent());
        if(saved!=null&&saved.containsKey("cardDraft")){
            Bundle draft=saved.getBundle("cardDraft");
            root.post(()->{
                if(!isFinishing()&&!isDestroyed()&&cardDraft==null&&pendingCalendarPrint==null)
                    ShareCard.restore(this,draft);
            });
        }

    }
    private void buildShell() {
        root=ui.column();
        root.setTag("calendar_root");
        root.setBackgroundColor(ui.bg);
        root.setFocusableInTouchMode(true);
        GlassFrame shell=new GlassFrame(this,ui.bg,0);
        root.addView(shell,new LinearLayout.LayoutParams(MATCH,0,1));
        stage=new FrameLayout(this);
        stage.setTag("calendar_stage");
        shell.addView(stage,new FrameLayout.LayoutParams(MATCH,MATCH));
        bar=ui.row();bar.setTag("calendar_top");
        ui.pad(bar,12,0,6,0);
        shell.addView(bar,new FrameLayout.LayoutParams(MATCH,WRAP,Gravity.TOP));
        tabs=ui.row();tabs.setTag("calendar_bottom");
        ui.pad(tabs,6,1,6,1);
        shell.addView(tabs,new FrameLayout.LayoutParams(MATCH,WRAP,Gravity.BOTTOM));
        // Identical to full-reader/dialog glass: the chrome's empty
        // padding must never activate content visible underneath it.
        CalendarDialog.blockChromeTouches(bar);CalendarDialog.blockChromeTouches(tabs);
        shell.panels(bar,tabs);
        bar.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
            applyPanelInsets();
            if(r-l!=or-ol)bar.post(this::ensurePrayerToolbarWidth);
        });
        tabs.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
            applyPanelInsets();
            if(r-l!=or-ol)tabs.post(this::ensureNavigationWidth);
        });
        SystemBars.configure(getWindow(),ui.dark);
        SystemBars.listen(root,this::applySystemInsets);
        setContentView(root);
        root.requestApplyInsets();
    }
    private void applySystemInsets(int left,int top,int right,int bottom,int ime) {
        safeTop=top;safeBottom=bottom;keyboardVisible=ime>bottom;
        if(Build.VERSION.SDK_INT>=Build.VERSION_CODES.R){
            // Only side cutouts and the keyboard shrink the edge-to-edge stage.
            root.setPadding(left,0,right,keyboardVisible?ime:0);
        }else{
            // Android 7 already fits the navigation bar. Android 8–10 need bottom padding.
            int bottomPadding=Build.VERSION.SDK_INT>=Build.VERSION_CODES.O?Math.max(bottom,ime):0;
            root.setPadding(left,top,right,bottomPadding);
            safeTop=0;safeBottom=0;
        }
        bar.setPadding(ui.dp(12),safeTop,ui.dp(6),0);
        int tabPad=mainTabPaddingPx();
        tabs.setPadding(tabPad,ui.dp(1),tabPad,safeBottom+ui.dp(1));
        tabs.setVisibility(keyboardVisible?View.GONE:View.VISIBLE);
        applyPanelInsets();
        root.post(this::applyPanelInsets);
    }
    private void applyPanelInsets() {
        if(pageView==null||stage==null||bar==null||tabs==null)return;
        int top=Math.max(safeTop+ui.dp(48),bar.getHeight());
        int bottom=keyboardVisible?0:Math.max(safeBottom+ui.dp(48),tabs.getHeight());
        // Every main screen fills the same edge-to-edge stage. Only the
        // first and last content rows receive safe-area insets; all content
        // can scroll underneath the translucent top and bottom panels.
        if(stage.getPaddingTop()!=0||stage.getPaddingBottom()!=0)stage.setPadding(0,0,0,0);
        if(pageView instanceof DayList){
            ((DayList)pageView).setPanelInsets(top,bottom);
        }else if(pageView instanceof android.widget.ListView){
            browse.setPanelInsets(top,bottom);
        }else if(pageView instanceof ScrollView){
            if(pageView.getPaddingTop()!=top||pageView.getPaddingBottom()!=bottom)pageView.setPadding(pageView.getPaddingLeft(),top,pageView.getPaddingRight(),bottom);
            ((ScrollView)pageView).setClipToPadding(false);
        }
    }

    boolean usesCompactMainToolbar(){
        android.content.res.Configuration config=getResources().getConfiguration();
        return config.screenWidthDp<400&&config.fontScale>=1.55f;
    }
    private MainNavGeometry mainNavGeometry(){
        int width=ui.dp(getResources().getConfiguration().screenWidthDp);
        if(tabs!=null&&tabs.getWidth()>0)width=Math.min(width,tabs.getWidth());
        return new MainNavGeometry(width,ui.dp(TOUCH),TABS.length,ui.dp(6));
    }
    private int mainTabPaddingPx(){return screen==Screen.ARTICLE?ui.dp(6):mainNavGeometry().paddingPx;}
    private void ensureNavigationWidth(){
        if(tabs==null||tabs.getWidth()==0||screen==Screen.ARTICLE)return;
        MainNavGeometry plan=mainNavGeometry();
        if(horizontalTabs!=plan.scroll){navigation();return;}
        if(tabs.getPaddingLeft()!=plan.paddingPx||tabs.getPaddingRight()!=plan.paddingPx)
            tabs.setPadding(plan.paddingPx,ui.dp(1),plan.paddingPx,safeBottom+ui.dp(1));
    }
    private void toolbar() {
        bar.removeAllViews();
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        prayerToolbarWidth=-1;
        boolean nested = screen == Screen.SETTINGS || screen == Screen.ABOUT || screen == Screen.ARTICLE
            ||screen==Screen.PRAYERBOOK&&prayerBook.nested();
        android.content.res.Configuration config=getResources().getConfiguration();
        // Keep the app's cross and identity at large text, but give the
        // records back the space formerly taken by the three-line title.
        boolean compactBrand=!nested&&usesCompactMainToolbar();
        if (nested) bar.addView(ui.icon(R.drawable.ic_left, ui.ink, getString(R.string.back), this::back), ui.box(48,48));
        else {
            ImageView mark = ui.image(R.drawable.ic_cross_book, ui.accent);
            ui.pad(mark, 0, 0, 0, 0);
            bar.addView(mark, ui.box(28,28));
            if (!compactBrand&&CalendarPreferences.readBoolean(prefs,"decor",true)) {
                View divider = new View(this); divider.setBackgroundColor(ui.border);
                LinearLayout.LayoutParams lp=ui.box(1,25);lp.leftMargin=ui.dp(10);bar.addView(divider,lp);
            }
        }
        String title = screen == Screen.ARTICLE ? CalendarArticle.title(this) : screen == Screen.ABOUT ? getString(R.string.about) : screen == Screen.SETTINGS ? getString(R.string.settings) : screen==Screen.PRAYERBOOK ? getString(R.string.prayerbook_tab) : getString(R.string.app_name);
        String visibleTitle=title,spokenTitle=title;
        if(compactBrand){
            if(screen==Screen.SEARCH){
                visibleTitle=getString(R.string.search_tab);spokenTitle=visibleTitle+". "+title;
            }else if(screen==Screen.FAVORITES){
                visibleTitle=getString(R.string.favorites_tab);spokenTitle=getString(R.string.favorites_title)+". "+title;
            }else if(screen!=Screen.PRAYERBOOK)visibleTitle=getString(R.string.toolbar_calendar_compact);
        }
        TextView name = ui.text(visibleTitle,config.screenWidthDp<380?17:18,ui.ink);
        name.setTypeface(CalendarUi.MEDIUM);
        if(Build.VERSION.SDK_INT>=28)name.setAccessibilityHeading(true);
        if(compactBrand)name.setContentDescription(spokenTitle);
        ui.pad(name,nested?2:8,5,0,5);
        name.setMaxLines(!compactBrand&&config.fontScale>1.3f?3:2);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        bar.addView(name, ui.flex());
        TextView languageButton=ui.button(ChurchDate.language.getLanguage().equals("en")?"UA":"EN",this::toggleLanguage);
        languageButton.setTextSize(CONTROL_SP);
        languageButton.setTypeface(CalendarUi.MEDIUM);
        languageButton.setLetterSpacing(0.01f);
        languageButton.setTextColor(ui.ink);
        languageButton.setBackground(ui.pressed(0,PILL_RADIUS,0));
        languageButton.setGravity(android.view.Gravity.CENTER);
        languageButton.setContentDescription(getString(R.string.switch_language));
        languageButton.setMinimumWidth(ui.dp(TOUCH));
        ui.pad(languageButton,6,4,6,4);
        bar.addView(languageButton,ui.box(WRAP,WRAP));
        if(screen==Screen.PRAYERBOOK&&prayerBook.reading()&&prayerShareAction!=null){
            boolean en=ChurchDate.language.getLanguage().equals("en");
            ImageButton share=ui.icon(R.drawable.ic_share,ui.ink,
                en?"Share prayer":"Поділитися молитвою",prayerShareAction);
            share.setTag("prayer_share");bar.addView(share,ui.box(48,48));
        }
        if (!nested) bar.addView(ui.icon(R.drawable.ic_settings, ui.ink, getString(R.string.settings), () -> {
            settingsOrigin = screen;
            navigate(Screen.SETTINGS);
        }), ui.box(48,48));
        if(screen==Screen.PRAYERBOOK){
            name.setTag("prayerbook_toolbar_title");
            // A prayerbook title is a real heading, not a reduced or
            // ellipsized label merely to make room for another action.
            name.setMaxLines(Integer.MAX_VALUE);name.setEllipsize(null);
            ImageButton print=null;
            if(prayerPrintAvailable){
                boolean en=ChurchDate.language.getLanguage().equals("en");
                print=ui.icon(R.drawable.ic_print,ui.ink,
                    en?"Prayer book PDF":"Молитовник у PDF",()->PrayerPrint.show(this));
                print.setTag("prayerbook_pdf");
                bar.addView(print,ui.box(TOUCH,TOUCH));
            }
            fitPrayerToolbar(name,print);
        }
    }
    private int prayerToolbarAvailable(){
        int width=bar.getWidth()>0?bar.getWidth():ui.dp(getResources().getConfiguration().screenWidthDp);
        return Math.max(1,width-bar.getPaddingLeft()-bar.getPaddingRight());
    }
    private void ensurePrayerToolbarWidth(){
        if(screen==Screen.PRAYERBOOK&&bar.getWidth()>0&&prayerToolbarWidth!=prayerToolbarAvailable())
            toolbar();
    }
    /** Reserve actual measured title and 48dp actions. On narrow windows or
     * enlarged text, keep Print at the right of the title row and move the
     * other existing actions intact to a right-aligned second glass row. */
    private void fitPrayerToolbar(TextView title,ImageButton print){
        int available=prayerToolbarAvailable();prayerToolbarWidth=available;
        int natural=0;
        for(int i=0;i<bar.getChildCount();i++){
            View v=bar.getChildAt(i);LinearLayout.LayoutParams lp=(LinearLayout.LayoutParams)v.getLayoutParams();
            v.measure(View.MeasureSpec.makeMeasureSpec(lp.width>0?lp.width:0,lp.width>0?View.MeasureSpec.EXACTLY:View.MeasureSpec.UNSPECIFIED),
                View.MeasureSpec.makeMeasureSpec(lp.height>0?lp.height:0,lp.height>0?View.MeasureSpec.EXACTLY:View.MeasureSpec.UNSPECIFIED));
            natural+=v.getMeasuredWidth()+lp.leftMargin+lp.rightMargin;
        }
        if(natural<=available)return;
        java.util.List<View> first=new java.util.ArrayList<>(),second=new java.util.ArrayList<>();
        boolean afterTitle=false;
        for(int i=0;i<bar.getChildCount();i++){
            View v=bar.getChildAt(i);
            if(!afterTitle||v==print)first.add(v);else second.add(v);
            if(v==title)afterTitle=true;
        }
        bar.removeAllViews();bar.setOrientation(LinearLayout.VERTICAL);
        LinearLayout top=ui.row();top.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout actions=ui.row();actions.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
        for(View v:first)top.addView(v,v.getLayoutParams());
        for(View v:second)actions.addView(v,v.getLayoutParams());
        bar.addView(top,ui.box(MATCH,WRAP));
        if(!second.isEmpty())bar.addView(actions,ui.box(MATCH,WRAP));
    }
    private void toggleLanguage() {
        remember();
        prefs.edit().putString("language",CalendarPreferences.language(this).getLanguage().equals("en")?"uk":"en").apply();
        CalendarWidget.refreshAll(this);
        recreate();
    }
    private void navigation() {
        tabs.removeAllViews();
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        int pad=mainTabPaddingPx();
        tabs.setPadding(pad,ui.dp(1),pad,safeBottom+ui.dp(1));
        if(screen==Screen.ARTICLE){
            horizontalTabs=false;
            boolean en=ChurchDate.language.getLanguage().equals("en");
            if(articleSection<0){
                articleNav(R.drawable.ic_left,en?"Calendar":"Календар",true,()->navigate(articleOrigin),"article_nav_exit");
                articleNav(R.drawable.ic_article_contents,en?"Contents":"Зміст",false,()->{},"article_nav_contents");
                articleNav(R.drawable.ic_right,en?"Read":"Читати",true,()->showArticleSection(0),"article_nav_next");
            }else{
                articleNav(R.drawable.ic_left,en?"Previous":"Попередній",articleSection>0,()->showArticleSection(articleSection-1),"article_nav_prev");
                articleNav(R.drawable.ic_article_contents,en?"Contents":"Зміст",true,()->showArticleSection(-1),"article_nav_contents");
                articleNav(R.drawable.ic_right,en?"Next":"Наступний",articleSection<4,()->showArticleSection(articleSection+1),"article_nav_next");
            }
            return;
        }
        // The normal phone/tablet bar remains five equal icon-only targets.
        // An exceptionally narrow split-screen can scroll instead of clipping
        // any 48dp touch target; the glass shell is unchanged.
        boolean narrow=mainNavGeometry().scroll;
        horizontalTabs=narrow;
        LinearLayout strip=tabs;
        if(narrow){
            android.widget.HorizontalScrollView scroller=new android.widget.HorizontalScrollView(this);
            scroller.setHorizontalScrollBarEnabled(false);scroller.setFillViewport(false);
            strip=ui.row();scroller.addView(strip,new android.widget.FrameLayout.LayoutParams(WRAP,WRAP));
            tabs.addView(scroller,ui.box(MATCH,WRAP));
            int selected=0;for(int i=0;i<TABS.length;i++)if(screen==TABS[i])selected=i;
            final int offset=selected*ui.dp(TOUCH);
            scroller.post(()->scroller.scrollTo(Math.max(0,offset-(scroller.getWidth()-ui.dp(TOUCH))/2),0));
        }
        for (int i = 0; i < TABS.length; i++) {
            Screen target = TABS[i];
            boolean active = screen == target;
            LinearLayout item=navItem();
            ImageView glyph=navGlyph(TAB_ICONS[i],active,true);
            item.addView(glyph,ui.box(48,38));
            item.setSelected(active);
            item.setFocusable(true);
            item.setContentDescription(getString(TAB_NAMES[i]));
            if(target==Screen.PRAYERBOOK)item.setTag("calendar_tab_prayerbook");
            item.setOnClickListener(v -> {
                if (target == screen) {
                    if(target==Screen.PRAYERBOOK){
                        if(prayerBook.entryOpen())closePrayer();
                        else if(prayerBook.nested())showPrayerGroups();
                    }
                    return;
                }
                detailOrigin = Screen.DAY;
                relatedHistory.clear();
                if(target==Screen.SEARCH&&searchYear!=date.civil[0]){
                    searchYear=date.civil[0];searchFirst=0;searchTop=0;
                }
                if(target==Screen.FAVORITES&&favoritesYear!=date.civil[0]){
                    favoritesYear=date.civil[0];savedFirst=0;savedTop=0;
                }
                if (target == Screen.MONTH && date.jdn != lastMonthDay) {
                    monthAnchor=date.jdn;monthScroll=0;monthHorizontal=0;lastMonthDay=date.jdn;
                }
                navigate(target);
            });
            strip.addView(item,narrow?ui.box(TOUCH,WRAP):ui.flex());
        }
    }
    private LinearLayout navItem(){
        LinearLayout item=new LinearLayout(this){
            @Override public CharSequence getAccessibilityClassName(){return android.widget.Button.class.getName();}
        };
        item.setOrientation(LinearLayout.VERTICAL);item.setGravity(Gravity.CENTER);
        item.setMinimumHeight(ui.dp(TOUCH));item.setMinimumWidth(ui.dp(TOUCH));
        // The whole tab is a generous 48dp input/accessibility target, but
        // only its existing rounded glyph badge ever changes colour.
        item.setBackground(null);ui.singleFeedback(item);ui.cancelClickOnDrag(item);
        return item;
    }
    private ImageView navGlyph(int icon,boolean active,boolean enabled){
        ImageView glyph=ui.image(icon,active?ui.accent:ui.muted);
        ui.pad(glyph,12,7,12,7);
        glyph.setDuplicateParentStateEnabled(true);
        glyph.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        glyph.setFocusable(false);glyph.setClickable(false);ui.singleFeedback(glyph);
        // The badge alone inherits press/focus from the parent. Its original
        // 48×38dp bounds, corner radius and glyph tint never change.
        glyph.setBackground(ui.pressed(active?ui.blush:android.graphics.Color.TRANSPARENT,PILL_RADIUS,0));
        if(!enabled&&!active)glyph.setAlpha(.42f);
        return glyph;
    }
    private void articleNav(int icon,String label,boolean enabled,Runnable action,String tag){
        LinearLayout item=navItem();
        item.setTag(tag);item.setContentDescription(label);item.setEnabled(enabled);item.setFocusable(enabled);
        boolean selected=articleSection<0 && "article_nav_contents".equals(tag);
        item.setSelected(selected);
        ImageView glyph=navGlyph(icon,selected,enabled);
        if(enabled)glyph.setImageTintList(android.content.res.ColorStateList.valueOf(ui.accent));
        item.addView(glyph,ui.box(48,38));
        if(enabled)item.setOnClickListener(v->action.run());tabs.addView(item,ui.flex());
    }
    private void remember() {
        if (screen == Screen.DAY && pageView instanceof DayList) {
            DayList day=(DayList)pageView;dayFirst=day.firstRow();dayScroll=day.rowOffset();
        }
        if(screen==Screen.MONTH&&pageView!=null){
            monthScroll=pageView.getScrollY();
            View narrow=pageView.findViewById(R.id.narrow_month);
            if(narrow!=null)monthHorizontal=narrow.getScrollX();
        }
        if (screen == Screen.SETTINGS && pageView != null) settingsScroll=pageView.getScrollY();
        if(screen==Screen.PRAYERBOOK&&pageView!=null)prayerBook.remember(pageView.getScrollY());
        if (screen == Screen.ARTICLE && pageView != null) {
            articleScroll=pageView.getScrollY();
            if(articleSection>=0)saveArticlePosition(articleSection,articleScroll);
        }
        if (screen == Screen.SEARCH || screen == Screen.FAVORITES) {
            browse.remember();
            if(screen == Screen.SEARCH) {searchFirst=browseFirst;searchTop=browseTop;}
            else {savedFirst=browseFirst;savedTop=browseTop;}
        }
    }
    void render() {
        int base=android.graphics.Color.parseColor(ThemeTokens.accent(ui.dark));
        ChurchDate shown=screen==Screen.MONTH ? new ChurchDate(monthAnchor) : date;
        ui.accent=CalendarPreferences.readBoolean(prefs,"seasonal",false)?DayAppearance.accent(shown,ui.dark,base):base;
        prayerShareAction=null;prayerPreviousAction=null;prayerNextAction=null;
        prayerPrintAvailable=false;
        if(screen!=Screen.PRAYERBOOK)toolbar();
        navigation();
        CalendarMotion.reset(pageView);
        stage.removeAllViews();monthPage=null;
        switch (screen) {
            case MONTH: monthPage=new MonthPage(this);pageView=monthPage.build(); break;
            case SEARCH: case FAVORITES: pageView = browse.build(screen == Screen.SEARCH); break;
            case SETTINGS: pageView = new InfoPages(this).settings(); break;
            case ABOUT: pageView = new InfoPages(this).about(); break;
            case PRAYERBOOK: pageView = new PrayerBookPage(this).build(); break;
            case ARTICLE: pageView = new CalendarArticle(this).build(); break;
            default: pageView = new DayPage(this).build();
        }
        stage.addView(pageView, new FrameLayout.LayoutParams(MATCH, MATCH));
        // The selected semantic section provides its exact share payload.
        // Build first so the top action never points to a previous prayer.
        if(screen==Screen.PRAYERBOOK)toolbar();
        applyPanelInsets();
        if(screen==Screen.DAY && pageView instanceof DayList)((DayList)pageView).restore(dayFirst,dayScroll);
        int offset = screen==Screen.MONTH ? monthScroll : screen==Screen.SETTINGS ? settingsScroll : screen==Screen.ARTICLE ? articleScroll : screen==Screen.PRAYERBOOK ? prayerBook.offset() : 0;
        if (offset > 0) {
            View dayPage = pageView;
            int y = offset;
            dayPage.post(() -> dayPage.scrollTo(0, y));
        }
        if(screen==Screen.MONTH&&monthHorizontal>0){
            View narrow=pageView.findViewById(R.id.narrow_month);
            int x=monthHorizontal;
            if(narrow!=null)narrow.post(()->narrow.scrollTo(x,0));
        }
        updateBackHandler();
        if(accentAnimator!=null)accentAnimator.cancel();
        int targetColor=ui.accent;
        if(previousAccent!=0 && previousAccent!=targetColor && animations() && screen==Screen.DAY) {
            ImageView mark=(bar.getChildAt(0) instanceof ImageView)?(ImageView)bar.getChildAt(0):null;
            if(mark!=null) {
                accentAnimator=android.animation.ValueAnimator.ofArgb(previousAccent,targetColor);
                accentAnimator.setDuration(210);
                accentAnimator.addUpdateListener(anim->mark.setImageTintList(android.content.res.ColorStateList.valueOf((int)anim.getAnimatedValue())));
                accentAnimator.start();
            }
        }
        previousAccent=targetColor;
    }
    private void updateBackHandler() {
        if (Build.VERSION.SDK_INT < 33) return;
        boolean nested=screen!=Screen.DAY||detailOrigin!=Screen.DAY||!relatedHistory.isEmpty();
        if (!nested && backHandler!=null) {
            getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(backHandler);backHandler=null;
        } else if (nested && backHandler==null) {
            backHandler=Build.VERSION.SDK_INT>=34 ? animatedBack() : this::back;
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,backHandler);
        }
    }
    @androidx.annotation.RequiresApi(34)
    private android.window.OnBackInvokedCallback animatedBack() {
        return new android.window.OnBackAnimationCallback() {
            public void onBackProgressed(android.window.BackEvent event) {
                if (animations() && pageView!=null) pageView.setTranslationX((event.getSwipeEdge()==android.window.BackEvent.EDGE_LEFT?1:-1)*ui.dp(32)*event.getProgress());
            }
            public void onBackCancelled() {
                if(pageView!=null) pageView.animate().translationX(0).setDuration(animations()?CalendarMotion.BACK_MS:0).start();
            }
            public void onBackInvoked() {back();}
        };
    }
    private boolean animations() { return CalendarMotion.enabled(this); }
    private void enter(int direction) { CalendarMotion.enter(pageView,direction); }
    private void turnFeedback(){stage.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);}
    private Runnable prayerTurn(int direction){return direction<0?prayerPreviousAction:prayerNextAction;}
    void turnDay(int direction) {
        if (!DateNavigation.supported(date.jdn+direction)) return;
        selectDay(date.jdn+direction);
        turnFeedback();
    }
    void previewMonthDay(int jdn) {
        if (!DateNavigation.supported(jdn)) return;
        if(screen==Screen.MONTH&&monthPage!=null&&monthPage.select(jdn))return;
        remember(); monthAnchor=jdn; render();
    }
    void turnMonth(int step) {
        int[] d=CalendarMath.fromJulianDayGregorian(monthAnchor);
        int nextYear=d[0]+Math.floorDiv(d[1]-1+step,12);
        int nextMonth=Math.floorMod(d[1]-1+step,12)+1;
        if(nextYear<1||nextYear>9999) return;
        int candidate=CalendarMath.gregorianToJdn(nextYear,nextMonth,Math.min(d[2],MonthGrid.daysInMonth(nextYear,nextMonth)));
        int first=CalendarMath.gregorianToJdn(nextYear,nextMonth,1);
        int last=first+MonthGrid.daysInMonth(nextYear,nextMonth)-1;
        if(last<DateNavigation.MIN||first>DateNavigation.MAX)return;
        monthAnchor=Math.max(DateNavigation.MIN,Math.min(DateNavigation.MAX,candidate));
        monthScroll=0;monthHorizontal=0;render();enter(step);turnFeedback();
    }
    private boolean inNarrowGrid(float screenX,float screenY) {
        View grid=stage.findViewById(R.id.narrow_month);
        if(grid==null) return false;
        android.graphics.Rect visible=new android.graphics.Rect();
        int[] origin=new int[2];grid.getRootView().getLocationOnScreen(origin);
        return grid.getGlobalVisibleRect(visible)&&visible.contains((int)screenX-origin[0],(int)screenY-origin[1]);
    }
    /** Selectable prayer paragraphs keep Android's own selection gestures.
     * Only quick horizontal pans on unselected prose may turn a page. */
    private static boolean prayerSelectionActive(View view){
        if(view instanceof TextView){
            TextView text=(TextView)view;
            if(text.isTextSelectable()&&text.hasSelection())return true;
        }
        if(view instanceof android.view.ViewGroup){
            android.view.ViewGroup group=(android.view.ViewGroup)view;
            for(int i=0;i<group.getChildCount();i++)if(prayerSelectionActive(group.getChildAt(i)))return true;
        }
        return false;
    }
    private static boolean prayerControlAt(View view,float x,float y){
        if(view==null)return false;
        // getGlobalVisibleRect uses root coordinates, while MotionEvent raw
        // coordinates refer to the screen. Do not add a ScrollView's local
        // drawing rectangle to its screen origin: the local rect includes
        // its own scroll offset and would miss controls below the first page.
        int[] origin=new int[2];view.getRootView().getLocationOnScreen(origin);
        return prayerControlAtRoot(view,x-origin[0],y-origin[1]);
    }
    private static boolean prayerControlAtRoot(View view,float x,float y){
        if(view.getVisibility()!=View.VISIBLE)return false;
        android.graphics.Rect visible=new android.graphics.Rect();
        if(!view.getGlobalVisibleRect(visible)||!visible.contains((int)x,(int)y))return false;
        if(view instanceof android.widget.EditText||view instanceof android.widget.AbsSpinner||
                view instanceof android.widget.SeekBar||view instanceof android.widget.HorizontalScrollView)return true;
        // Read-only selectable text is not a button; slow presses and existing
        // selections are separately rejected before a pan is intercepted.
        if(view instanceof TextView&&((TextView)view).isTextSelectable())return false;
        // The vertical reading container itself is not a control even
        // on platforms that mark a scrollable view clickable for accessibility.
        if(!(view instanceof ScrollView)&&(view.isClickable()||view.isLongClickable()))return true;
        if(view instanceof android.view.ViewGroup){
            android.view.ViewGroup group=(android.view.ViewGroup)view;
            for(int i=group.getChildCount()-1;i>=0;i--)if(prayerControlAtRoot(group.getChildAt(i),x,y))return true;
        }
        return false;
    }
    @Override public boolean dispatchTouchEvent(MotionEvent e) {
        if(stage==null || ui==null)return super.dispatchTouchEvent(e);
        float dx=e.getRawX()-downX,dy=e.getRawY()-downY;
        switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN:{
                int[] loc=new int[2];stage.getLocationOnScreen(loc);
                downX=e.getRawX();downY=e.getRawY();swipeScreen=screen;horizontalGesture=false;
                boolean prayerReader=screen==Screen.PRAYERBOOK&&prayerBook.reading();
                swipePrayerId=prayerReader?prayerBook.readerKey():null;
                int top=loc[1]+Math.max(safeTop+ui.dp(48),bar.getHeight());
                int bottom=loc[1]+stage.getHeight()-(keyboardVisible?0:Math.max(safeBottom+ui.dp(48),tabs.getHeight()));
                swipeEligible=(screen==Screen.DAY||screen==Screen.MONTH||screen==Screen.ARTICLE||prayerReader)
                    && downY>=top && downY<bottom && downX>loc[0]+ui.dp(24)
                    && downX<loc[0]+stage.getWidth()-ui.dp(24)
                    && (screen!=Screen.MONTH||!inNarrowGrid(downX,downY))
                    && (!prayerReader||(!keyboardVisible&&!prayerSelectionActive(pageView)&&!prayerControlAt(pageView,downX,downY)));
                break;
            }
            case MotionEvent.ACTION_POINTER_DOWN:
                swipeEligible=false;
                if(horizontalGesture)return true;
                break;
            case MotionEvent.ACTION_MOVE:{
                if(horizontalGesture)return true;
                if(!swipeEligible||swipeScreen!=screen)break;
                float x=Math.abs(dx),y=Math.abs(dy);
                int slop=android.view.ViewConfiguration.get(this).getScaledTouchSlop();
                if(swipeScreen==Screen.PRAYERBOOK){
                    // Both directions turn pages. Screen edges remain reserved for system Back.
                    if(swipePrayerId==null||!swipePrayerId.equals(prayerBook.readerKey())
                            ||x>=slop&&x>y&&prayerTurn(dx<0?1:-1)==null){
                        swipeEligible=false;break;
                    }
                }
                // Vertical/diagonal scrolling locks out page turns for the entire gesture.
                if(y>=slop && y>=x*.75f){swipeEligible=false;break;}
                if(e.getEventTime()-e.getDownTime()>=android.view.ViewConfiguration.getLongPressTimeout()){
                    swipeEligible=false;break;
                }
                if(x>=Math.max(slop*2,ui.dp(screen==Screen.MONTH?30:16)) && x>1.8f*y){
                    horizontalGesture=true;
                    MotionEvent cancel=MotionEvent.obtain(e);cancel.setAction(MotionEvent.ACTION_CANCEL);
                    super.dispatchTouchEvent(cancel);cancel.recycle();
                    if(pageView instanceof DayList)((DayList)pageView).stopScroll();
                    return true;
                }
                break;
            }
            case MotionEvent.ACTION_CANCEL:{
                boolean handled=horizontalGesture;horizontalGesture=false;swipeEligible=false;swipePrayerId=null;
                if(handled)return true;
                break;
            }
            case MotionEvent.ACTION_UP:{
                if(horizontalGesture){
                    horizontalGesture=false;
                    boolean inPrayer=screen==Screen.PRAYERBOOK&&swipePrayerId!=null&&swipePrayerId.equals(prayerBook.readerKey());
                    boolean turn=swipeEligible && swipeScreen==screen
                        && (screen!=Screen.PRAYERBOOK||inPrayer)
                        && Math.abs(dx)>=ui.dp(screen==Screen.ARTICLE?72:60)
                        && Math.abs(dx)>1.8f*Math.abs(dy);
                    swipeEligible=false;swipePrayerId=null;
                    if(turn){
                        int direction=dx<0?1:-1;
                        if(inPrayer){
                            Runnable action=prayerTurn(direction);
                            if(action!=null)action.run();
                        }
                        else if(screen==Screen.ARTICLE)turnArticle(direction);
                        else if(screen==Screen.DAY)turnDay(direction);else if(screen==Screen.MONTH)turnMonth(direction);
                    }
                    return true;
                }
                swipeEligible=false;swipePrayerId=null;break;
            }
        }
        return super.dispatchTouchEvent(e);
    }
    @Override public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        if(level>=android.content.ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) Artwork.trim();
    }
    void refreshSettings() { remember(); render(); }
    void navigate(Screen target) {
        // Screens are ordered like the tabs, then by navigation depth.
        int direction=Integer.compare(target.ordinal(),screen.ordinal());
        remember();
        if(target==Screen.SEARCH) {browseFirst=searchFirst;browseTop=searchTop;}
        if(target==Screen.FAVORITES) {browseFirst=savedFirst;browseTop=savedTop;}
        if (screen == Screen.SEARCH || screen == Screen.PRAYERBOOK) {
            ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(root.getWindowToken(), 0);
            root.requestFocus();
        }
        if(freshCalendarOnOpen&&(target==Screen.DAY||target==Screen.MONTH))resetCalendarDate();
        screen = target;
        render(); enter(direction);
    }
    void selectDay(int jdn) {
        if(!DateNavigation.supported(jdn)) return;
        if (screen != Screen.DAY) {
            detailOrigin = screen;
            navigateToDay(jdn);
        } else {
            if(date.jdn==jdn){dayFirst=0;dayScroll=0;render();return;}
            int direction=Integer.compare(jdn,date.jdn);
            date = new ChurchDate(jdn);
            dayFirst=0;dayScroll = 0;
            render();enter(direction);
        }
    }
    int browseYear(boolean search){
        int value=search?searchYear:favoritesYear;
        return value>=1&&value<=9999?value:date.civil[0];
    }
    void openRelatedDay(int jdn){
        if(screen!=Screen.DAY||date.jdn==jdn||!DateNavigation.supported(jdn))return;
        if(!relatedHistory.isEmpty()&&relatedHistory.peekLast()[0]==jdn){
            returnFromRelatedDay();return;
        }
        remember();
        if(relatedHistory.size()==MAX_RELATED_HISTORY)relatedHistory.removeFirst();
        relatedHistory.addLast(new int[]{date.jdn,dayFirst,dayScroll});
        selectDay(jdn);
    }
    private void returnFromRelatedDay(){
        int[] previous=relatedHistory.removeLast();
        date=new ChurchDate(previous[0]);dayFirst=previous[1];dayScroll=previous[2];
        render();enter(-1);
    }
    private void navigateToDay(int jdn) {
        // Explicit search, favourite and notification selections always win.
        freshCalendarOnOpen=false;
        date = new ChurchDate(jdn);
        dayFirst=0;dayScroll = 0;
        navigate(Screen.DAY);
    }
    void rememberPrayerIndexPosition(){
        if(screen==Screen.PRAYERBOOK&&pageView!=null&&!prayerBook.entryOpen())prayerBook.remember(pageView.getScrollY());
    }
    void refreshPrayerIndexNavigation(){
        if(screen!=Screen.PRAYERBOOK||prayerBook.entryOpen())return;
        toolbar();
        if(pageView!=null){View view=pageView;view.post(()->view.scrollTo(0,prayerBook.offset()));}
    }
    void openPrayerCategory(String id){
        if(screen!=Screen.PRAYERBOOK||prayerBook.entryOpen()||id==null||id.isEmpty())return;
        remember();
        ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(root.getWindowToken(),0);
        root.requestFocus();prayerBook.openCategory(id);render();enter(1);
    }
    void showPrayerGroups(){
        if(screen!=Screen.PRAYERBOOK||prayerBook.entryOpen()||!prayerBook.nested())return;
        remember();
        ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(root.getWindowToken(),0);
        root.requestFocus();prayerBook.showGroups();render();enter(-1);
    }
    void openPrayer(String id){
        if(screen!=Screen.PRAYERBOOK||id==null||id.isEmpty())return;
        remember();
        ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(root.getWindowToken(),0);
        root.requestFocus();
        prayerBook.select(id);render();enter(1);
    }
    void openPrayerSection(String id){
        if(screen!=Screen.PRAYERBOOK||!prayerBook.entryOpen()||id==null||id.isEmpty())return;
        remember();root.requestFocus();prayerBook.selectSection(id);render();enter(1);
    }
    void turnPrayer(String from,String id,String part,int direction){
        if(screen!=Screen.PRAYERBOOK||!prayerBook.reading()||!prayerBook.readerKey().equals(from))return;
        root.requestFocus();
        if(!prayerBook.selected.equals(id))prayerBook.select(id);
        prayerBook.selectSection(part);
        render();enter(direction);turnFeedback();
    }
    void closePrayer(){
        if(screen!=Screen.PRAYERBOOK||!prayerBook.entryOpen())return;
        remember();prayerBook.backEntry();render();enter(-1);
    }
    void setPrayerLanguage(String language){
        if(screen!=Screen.PRAYERBOOK||!PrayerBookCorpus.language(language)||language.equals(prayerBook.language))return;
        remember();
        if(keyboardVisible){
            ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(root.getWindowToken(),0);
            root.requestFocus();
        }
        prayerBook.changeLanguage(prefs,language);render();
    }
    void setPrayerLettering(boolean ukrainian){
        if(screen!=Screen.PRAYERBOOK||!"cu".equals(prayerBook.language)||prayerBook.ukrainianLettering==ukrainian)return;
        PrayerBookPage.ReaderAnchor anchor=prayerBook.reading()?PrayerBookPage.captureAnchor(pageView):null;
        remember();
        if(keyboardVisible){
            ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(root.getWindowToken(),0);
            root.requestFocus();
        }
        prayerBook.changeLettering(prefs,ukrainian);render();
        if(anchor!=null&&prayerBook.reading())PrayerBookPage.restoreAnchor(pageView,anchor,prayerBook);
    }
    void setPrayerFont(int size){
        if(screen!=Screen.PRAYERBOOK||size==prayerBook.font||!prayerBook.reading())return;
        remember();prayerBook.changeFont(prefs,size);render();
    }
    void picker(int initial) { DateNavigation.show(this,initial,false); }
    void about() { navigate(Screen.ABOUT); }
    void openArticle() { articleOrigin=screen; articleScroll=0; articleSection=-1; navigate(Screen.ARTICLE); }
    void turnArticle(int direction){
        if(screen!=Screen.ARTICLE || (direction!=1 && direction!=-1))return;
        int target=articleSection+direction;
        if(target < -1 || target > 4)return;
        showArticleSection(target);
    }
    int lastArticleSection(){return articleLastSection;}
    private void saveArticlePosition(int section,int offset){
        articleLastSection=section;articleLastScroll=Math.max(0,offset);
        prefs.edit().putInt("article_last_section",section).putInt("article_last_scroll",articleLastScroll).apply();
    }
    void resumeArticle(){
        if(screen!=Screen.ARTICLE || articleLastSection<0)return;
        int section=articleLastSection,offset=articleLastScroll;
        articleSection=section;articleScroll=offset;render();enter(1);
    }
    void showArticleSection(int section) {
        if(screen!=Screen.ARTICLE || section < -1 || section > 4)return;
        if(articleSection>=0 && pageView!=null)saveArticlePosition(articleSection,pageView.getScrollY());
        int direction=Integer.compare(section,articleSection);
        articleSection=section;articleScroll=0;
        if(section>=0)saveArticlePosition(section,0);
        render();
        if(direction!=0){enter(direction);turnFeedback();}
    }
    private void back() {
        switch (screen) {
            case ARTICLE: if(articleSection>=0)showArticleSection(-1);else navigate(articleOrigin); break;
            case ABOUT: navigate(Screen.SETTINGS); break;
            case PRAYERBOOK: if(prayerBook.entryOpen())closePrayer();else if(prayerBook.nested())showPrayerGroups();else navigate(Screen.DAY);break;
            case SETTINGS: navigate(settingsOrigin); break;
            case DAY:
                if(!relatedHistory.isEmpty()){returnFromRelatedDay();return;}
                if (detailOrigin == Screen.DAY) { finish(); return; }
                Screen origin = detailOrigin;
                detailOrigin = Screen.DAY;
                navigate(origin);
                break;
            default:
                detailOrigin = Screen.DAY;
                relatedHistory.clear();
                navigate(Screen.DAY);
        }
    }
    @Override public void onBackPressed() { back(); }
    Set<String> favorites() {
        try { return prefs.getStringSet("favorite_old_dates", Collections.emptySet()); }
        catch(ClassCastException invalid){return Collections.emptySet();}
    }
    boolean isFavorite(ChurchDate day) { return favorites().stream().anyMatch(day::matchesFavorite); }
    boolean toggleFavorite() {
        Set<String> keys = new HashSet<>(favorites());
        boolean added = !keys.removeIf(date::matchesFavorite);
        if (added) keys.add(date.favoriteKey());
        prefs.edit().putStringSet("favorite_old_dates", keys).apply();
        Toast.makeText(this, added ? getString(R.string.added) : getString(R.string.removed), Toast.LENGTH_SHORT).show();
        return added;
    }
    org.json.JSONObject readings() throws Exception {
        if (date.civil[0] != 2018) return null;
        if (readings == null) readings = new SourceYear2018(this);
        return readings.get(date.asCalendar());
    }
    void share() {
        CalendarData.Day item = date.record(data);
        StringBuilder msg = new StringBuilder(date.weekday()).append(", ").append(ChurchDate.full(date.civil))
                .append("\n").append(ChurchDate.full(date.old)).append(" · ").append(CalendarPreferences.label(this));
        java.util.LinkedHashSet<String> lines=new java.util.LinkedHashSet<>();
        for (String line : new String[]{date.movable(), item.feast, item.note})
            if (!line.isEmpty()) lines.add(CommemorationUi.label(date,line));
        lines.addAll(item.saints);
        for(String line:lines)msg.append("\n\n").append(line);
        msg.append("\n\n").append(CalendarLink.day(date.civil,date.calendarStyle));
        Intent send = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, msg.toString());
        startActivity(Intent.createChooser(send, getString(R.string.share_day)));
    }
    void setReminder(boolean enabled) {
        if (enabled && Build.VERSION.SDK_INT>=33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},673);return;
        }
        if(enabled && !DailyReminder.allowed(this)) {
            Toast.makeText(this,R.string.reminder_blocked,Toast.LENGTH_LONG).show();
            Intent settings=new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:"+getPackageName()));
            startActivity(settings);return;
        }
        prefs.edit().putBoolean("daily_reminder",enabled).apply();
        DailyReminder.schedule(this);refreshSettings();
    }
    @Override protected void onActivityResult(int request,int result,Intent intent){
        super.onActivityResult(request,result,intent);
        if(request==CalendarPrint.REQUEST)CalendarPrint.result(this,result,intent);
    }
    @Override public void onRequestPermissionsResult(int code,String[] names,int[] results) {
        super.onRequestPermissionsResult(code,names,results);
        if(code==673 && results.length>0) {
            boolean granted=results[0]==android.content.pm.PackageManager.PERMISSION_GRANTED;
            prefs.edit().putBoolean("daily_reminder",granted).apply();
            DailyReminder.schedule(this);
            if(!granted) Toast.makeText(this,R.string.reminder_blocked,Toast.LENGTH_SHORT).show();
            refreshSettings();
        }
    }
    int fontSize() { return CalendarPreferences.fontSize(this); }
    void setFontSize(int size) {
        if(size==fontSize())return;
        if(size!=16&&size!=18&&size!=20&&size!=24&&size!=28)return;
        remember();
        prefs.edit().putInt("fontSize",size).apply();
        CalendarWidget.refreshAll(getApplicationContext());
        recreate();
    }
    @Override public Object onRetainNonConfigurationInstance(){return RECONFIGURING;}

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        if(pendingCalendarPrint!=null)out.putBundle("pendingCalendarPrint",pendingCalendarPrint);
        if(calendarPrintForm!=null&&pendingCalendarPrint==null)
            out.putBundle("calendarPrintForm",calendarPrintForm.get());
        if(cardDraft!=null){
            Bundle draft=cardDraft.get();
            if(draft!=null)out.putBundle("cardDraft",draft);
        }
        if (date == null) return;
        remember();
        out.putBoolean("calendarCanReset",!focusedWorkflow());
        out.putBoolean("returnToToday",returnToToday);
        out.putBoolean("freshCalendarOnOpen",freshCalendarOnOpen);
        out.putLong("settingsSession",settingsSession);
        out.putInt("settingsGroups",settingsGroups);
        out.putInt("lastMonthDay",lastMonthDay);out.putInt("monthScroll",monthScroll);out.putInt("settingsScroll",settingsScroll);
        out.putInt("monthHorizontal",monthHorizontal);out.putInt("searchYear",searchYear);out.putInt("favoritesYear",favoritesYear);
        int[] related=new int[relatedHistory.size()*3];int entry=0;
        for(int[] item:relatedHistory){System.arraycopy(item,0,related,entry,3);entry+=3;}
        out.putIntArray("relatedHistory",related);
        out.putInt("searchFirst",searchFirst);out.putInt("searchTop",searchTop);out.putInt("savedFirst",savedFirst);out.putInt("savedTop",savedTop);
        out.putInt("day", date.jdn); out.putInt("month", monthAnchor);
        out.putString("screen", screen.name()); out.putString("detailOrigin", detailOrigin.name());
        out.putString("settingsOrigin", settingsOrigin.name()); out.putInt("scroll", dayScroll); out.putInt("dayFirst",dayFirst);
        out.putBundle("prayerbook",prayerBook.save());
        out.putString("articleOrigin",articleOrigin.name()); out.putInt("articleScroll",articleScroll); out.putInt("articleSection",articleSection);
        out.putString("query", query); out.putInt("browseFirst", browseFirst); out.putInt("browseTop", browseTop);
    }
    void trackCalendarDialog(android.app.Dialog dialog){calendarDialogs.add(dialog);}
    private boolean focusedWorkflow(){
        if(externalActivity||pendingCalendarPrint!=null||calendarPrintForm!=null)return true;
        for(android.app.Dialog dialog:calendarDialogs)if(dialog.isShowing())return true;
        return false;
    }
    private static boolean fromHistory(Intent intent){
        return (intent.getFlags()&Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)!=0;
    }
    private void markCalendarReturn(){
        if(date!=null&&!isFinishing()&&!isChangingConfigurations()&&!focusedWorkflow())returnToToday=true;
    }
    @Override protected void onUserLeaveHint(){
        super.onUserLeaveHint();
        // A quick Home → Recents round trip can resume before onStop.
        markCalendarReturn();
    }
    private void resetCalendarDate(){
        freshCalendarOnOpen=false;
        observedToday=ChurchDate.today();
        date=new ChurchDate(observedToday);
        monthAnchor=lastMonthDay=observedToday;
        dayFirst=dayScroll=monthScroll=monthHorizontal=0;
        relatedHistory.clear();
        screen=detailOrigin=Screen.DAY;
    }
    // A chooser, PDF viewer or file picker is part of the current task.
    // Only mark successful launches, including those owned by export fragments.
    @Override public void startActivityForResult(Intent intent,int request,Bundle options){
        super.startActivityForResult(intent,request,options);
        externalActivity=true;
    }
    @Override @SuppressWarnings("deprecation")
    public void startActivityFromFragment(android.app.Fragment fragment,Intent intent,int request,Bundle options){
        super.startActivityFromFragment(fragment,intent,request,options);
        externalActivity=true;
    }
    @Override protected void onResume() {
        super.onResume();
        if(returnToToday&&date!=null&&!focusedWorkflow()){
            if(screen==Screen.DAY||screen==Screen.MONTH){
                resetCalendarDate();
                render();
            }else{
                // Keep the active reader, search and settings in place. The
                // next ordinary visit to either calendar tab starts on today.
                freshCalendarOnOpen=true;
            }
        }else if(date!=null&&!focusedWorkflow())checkToday();
        returnToToday=false;
        externalActivity=false;
        if (date!=null) DailyReminder.recoverOnResume(this);
    }
    @Override protected void onPause() {
        if (date != null) {
            remember();
            prefs.edit().putInt("civil_jdn", date.jdn).putInt("seen_today", observedToday)
                    .putInt("last_scroll", dayScroll).putInt("day_first",dayFirst).apply();
        }
        super.onPause();
    }
    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if(fromHistory(intent)){markCalendarReturn();return;}
        int target=DailyReminder.targetDay(intent);
        if(target==0&&Intent.ACTION_MAIN.equals(intent.getAction())&&intent.hasCategory(Intent.CATEGORY_LAUNCHER))
            markCalendarReturn();
        if (target==0 && intent.getBooleanExtra("open_today",false)) target=ChurchDate.today();
        if (target!=0 && date!=null) {
            // The activity might have been stopped across midnight. Do not advance
            // the selected reminder to today's date in onStart().
            returnToToday=freshCalendarOnOpen=false;
            observedToday=ChurchDate.today();
            monthAnchor=lastMonthDay=target;
            monthScroll=monthHorizontal=0;
            detailOrigin = Screen.DAY;
            relatedHistory.clear();
            if (screen == Screen.DAY) selectDay(target);
            else navigateToDay(target);
        }
        consumeDailyContent(intent);
    }
    // A daily-content widget opens its exact local reader. Consume the
    // request immediately so a later rotation/recreation never repeats it.
    private void consumeDailyContent(Intent intent){
        if(intent==null||root==null)return;
        boolean thought=intent.getBooleanExtra("open_daily_thought",false);
        boolean bible=intent.getBooleanExtra("open_daily_bible_quote",false);
        boolean gospel=intent.getBooleanExtra("open_gospel_readings",false);
        if(!thought&&!bible&&!gospel)return;
        returnToToday=false;
        intent.removeExtra("open_daily_thought");
        intent.removeExtra("open_daily_bible_quote");
        intent.removeExtra("open_gospel_readings");
        int target=DailyReminder.targetDay(intent);
        final ChurchDate selected=CalendarPreferences.date(this,target!=0?target:ChurchDate.today());
        root.post(()->{
            if(isFinishing()||isDestroyed())return;
            if(gospel)DailyReadingsUi.show(this,selected);
            else if(bible)DailyBibleQuote.open(this,selected);
            else PatristicThought.open(this,selected);
        });
    }
    @Override protected void onStart() {
        super.onStart();
        if(root!=null){SystemBars.configure(getWindow(),ui.dark);root.requestApplyInsets();}
        if (date == null) return;
        IntentFilter f = new IntentFilter(Intent.ACTION_DATE_CHANGED);
        f.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        f.addAction(Intent.ACTION_TIME_CHANGED);
        registerReceiver(clock, f);
        if(resetSettingsOnStart){
            resetSettingsOnStart=false;
            if(screen==Screen.SETTINGS&&observedToday==ChurchDate.today())render();
        }
        checkToday();
    }
    private void checkToday() {
        int now = ChurchDate.today();
        if (observedToday == now || date == null) return;
        // A clock/timezone broadcast can arrive while the user is reading a
        // historical day or scrolling a list. Save the live viewport first.
        remember();
        if (date.jdn == observedToday) {
            date = new ChurchDate(now);
            if (monthAnchor == observedToday) monthAnchor = now;
            dayFirst=0;dayScroll = 0;
        }
        observedToday = now;
        render();
    }
    @Override protected void onDestroy() {
        for(android.app.Dialog window:new java.util.ArrayList<>(calendarDialogs))
            if(window.isShowing())window.dismiss();
        calendarDialogs.clear();
        for(Runnable cleanup:new java.util.ArrayList<>(calendarPrintCleanups)){
            try{cleanup.run();}catch(RuntimeException failure){android.util.Log.w("CalendarPrint","Print cleanup failed",failure);}
        }
        calendarPrintCleanups.clear();
        try{
            if(isFinishing()&&!isChangingConfigurations())CalendarPrint.abandonPending(this);
        }finally{super.onDestroy();}
    }
    @Override protected void onStop() {
        // Background/close starts a fresh settings view next time. During a
        // theme/font/language recreation or a system PDF picker, preserve the
        // active editor's transient state rather than collapsing mid-task.
        markCalendarReturn();
        if(!isChangingConfigurations()&&!focusedWorkflow()){
            resetSettingsOnStart=screen==Screen.SETTINGS&&(settingsGroups!=0||settingsScroll!=0);
            settingsGroups=0;settingsScroll=0;settingsSession++;
        }
        if (date != null) unregisterReceiver(clock);
        super.onStop();
    }
}
