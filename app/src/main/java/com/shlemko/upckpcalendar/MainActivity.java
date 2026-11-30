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
import android.view.WindowInsets;
import android.view.inputmethod.InputMethodManager;
import android.widget.FrameLayout;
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
    enum Screen { DAY, MONTH, SEARCH, FAVORITES, SETTINGS, ABOUT }
    private static final Screen[] TABS = {Screen.DAY, Screen.MONTH, Screen.SEARCH, Screen.FAVORITES};
    private static final int[] TAB_NAMES = {R.string.day_tab,R.string.month_tab,R.string.search_tab,R.string.favorites_tab};
    private static final int[] TAB_ICONS = {R.drawable.ic_book, R.drawable.ic_month, R.drawable.ic_search, R.drawable.ic_bookmark};
    static final Locale UK = Locale.forLanguageTag("uk-UA");
    CalendarUi ui;
    Edition edition;
    String searchCategory="";
    SharedPreferences prefs;
    ChurchDate date;
    int monthAnchor, dayScroll, browseFirst, browseTop;
    private int monthScroll, settingsScroll, searchFirst, searchTop, savedFirst, savedTop;
    private float downX, downY;
    private boolean swipeEligible;
    private android.window.OnBackInvokedCallback backHandler;
    private int previousAccent;
    private android.animation.ValueAnimator accentAnimator;
    String query = "";
    Screen screen = Screen.DAY;
    private Screen detailOrigin = Screen.DAY, settingsOrigin = Screen.DAY;
    private int observedToday, lastMonthDay;
    private LinearLayout root, bar, tabs;
    private FrameLayout stage;
    private View pageView;
    private BrowsePage browse;

    private final BroadcastReceiver clock = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) { checkToday(); }
    };

    @Override protected void attachBaseContext(Context base) {
        Configuration config = new Configuration(base.getResources().getConfiguration());
        Locale chosen = Locale.forLanguageTag(base.getSharedPreferences("calendar_settings",MODE_PRIVATE).getString("language","uk"));
        java.util.List<String> supported = java.util.Arrays.asList(base.getResources().getStringArray(R.array.supported_locales));
        if(!supported.contains(chosen.getLanguage()))chosen=UK;
        config.setLocale(chosen);
        super.attachBaseContext(base.createConfigurationContext(config));
    }
    @Override public void onCreate(Bundle saved) {
        UiTheme.apply(this);
        super.onCreate(saved);
        prefs = getSharedPreferences("calendar_settings", MODE_PRIVATE);
        try { edition = Edition.get(this); }
        catch (Exception e) {
            android.util.Log.e("CalendarEdition","Load",e);
            new AlertDialog.Builder(this).setMessage(getString(R.string.load_failed))
                    .setPositiveButton(getString(R.string.close), (dialog, which) -> finish()).show();
            return;
        }
        observedToday = ChurchDate.today();
        int last = prefs.contains("civil_jdn") ? prefs.getInt("civil_jdn", observedToday)
                : ChurchDate.fromMillis(prefs.getLong("last_selected_day", System.currentTimeMillis()));
        if (last == prefs.getInt("seen_today", observedToday) || getIntent().getBooleanExtra("open_today", false)) last = observedToday;
        last=getIntent().getIntExtra("reminder_jdn",last);
        date = new ChurchDate(last);
        dayScroll = last == prefs.getInt("civil_jdn", last) ? prefs.getInt("last_scroll", 0) : 0;
        monthAnchor = date.jdn;
        lastMonthDay=date.jdn;
        if (saved != null) {
            date = new ChurchDate(saved.getInt("day", date.jdn));
            monthAnchor = saved.getInt("month", date.jdn);
            lastMonthDay=saved.getInt("lastMonthDay",date.jdn);
            screen = Screen.valueOf(saved.getString("screen", Screen.DAY.name()));
            detailOrigin = Screen.valueOf(saved.getString("detailOrigin", Screen.DAY.name()));
            settingsOrigin = Screen.valueOf(saved.getString("settingsOrigin", Screen.DAY.name()));
            dayScroll = saved.getInt("scroll", 0);
            query = saved.getString("query", ""); searchCategory=saved.getString("category","");
            browseFirst = saved.getInt("browseFirst");
            browseTop = saved.getInt("browseTop");
            monthScroll=saved.getInt("monthScroll"); settingsScroll=saved.getInt("settingsScroll");
            searchFirst=saved.getInt("searchFirst");searchTop=saved.getInt("searchTop");
            savedFirst=saved.getInt("savedFirst");savedTop=saved.getInt("savedTop");
        }
        ui = new CalendarUi(this);
        browse = new BrowsePage(this);
        buildShell();
        render();

    }
    private void buildShell() {
        root = ui.column();
        root.setBackgroundColor(ui.bg);
        root.setFocusableInTouchMode(true);
        bar = ui.row();
        ui.pad(bar, 16, 1, 8, 1);
        root.addView(bar, ui.box(MATCH, WRAP));
        ui.rule(root);
        stage = new FrameLayout(this);
        root.addView(stage, new LinearLayout.LayoutParams(MATCH, 0, 1));
        ui.rule(root);
        tabs = ui.row();
        ui.pad(tabs, 6, 4, 6, 4);
        tabs.setBackgroundColor(ui.bg);
        root.addView(tabs, ui.box(MATCH, WRAP));
        if (Build.VERSION.SDK_INT >= 30) getWindow().setDecorFitsSystemWindows(false);
        getWindow().setStatusBarColor(ui.bg);
        getWindow().setNavigationBarColor(!ui.dark && Build.VERSION.SDK_INT < 26 ? WINE : ui.bg);
        int flags = ui.dark ? 0 : View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        if (!ui.dark && Build.VERSION.SDK_INT >= 26) flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        getWindow().getDecorView().setSystemUiVisibility(flags);
        if (Build.VERSION.SDK_INT >= 29) getWindow().setNavigationBarContrastEnforced(false);
        if (Build.VERSION.SDK_INT < 30) {
            getWindow().getDecorView().setSystemUiVisibility(flags | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
            root.setOnApplyWindowInsetsListener((v,ins) -> {
                int bottom=ins.getSystemWindowInsetBottom();
                v.setPadding(ins.getSystemWindowInsetLeft(),ins.getSystemWindowInsetTop(),ins.getSystemWindowInsetRight(),bottom);
                tabs.setVisibility(bottom > ui.dp(100) ? View.GONE : View.VISIBLE); return ins;
            });
        }
        setContentView(root);
        if (Build.VERSION.SDK_INT >= 30) {
            root.setOnApplyWindowInsetsListener((v, inset) -> {
                android.graphics.Insets bars = inset.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                int keyboard = inset.getInsets(WindowInsets.Type.ime()).bottom;
                v.setPadding(bars.left, bars.top, bars.right, Math.max(bars.bottom, keyboard));
                tabs.setVisibility(keyboard > bars.bottom ? View.GONE : View.VISIBLE);
                return inset;
            });
            root.requestApplyInsets();
        }
    }
    private void toolbar() {
        bar.removeAllViews();
        boolean nested = screen == Screen.SETTINGS || screen == Screen.ABOUT;
        if (nested) bar.addView(ui.icon(R.drawable.ic_left, ui.ink, getString(R.string.back), this::back), ui.box(48,48));
        else {
            ImageView mark = ui.image(R.drawable.ic_cross_book, ui.accent);
            ui.pad(mark, 0, 1, 0, 1);
            bar.addView(mark, ui.box(26,30));
            if (prefs.getBoolean("decor",true)) {
                View divider = new View(this); divider.setBackgroundColor(ui.border);
                LinearLayout.LayoutParams lp=ui.box(1,25);lp.leftMargin=ui.dp(10);bar.addView(divider,lp);
            }
        }
        String title = screen == Screen.ABOUT ? getString(R.string.about) : screen == Screen.SETTINGS ? getString(R.string.settings) : getString(R.string.app_name);
        TextView name = ui.serif(title, 21, ui.ink);
        ui.pad(name, nested ? 2 : 11, 5, 0, 5);
        bar.addView(name, ui.flex());
        if(!nested) {
            TextView language=ui.button(english()?"EN":"UA",this::chooseLanguage);
            language.setContentDescription(getString(R.string.language));bar.addView(language,ui.box(48,48));
        }
        if (!nested) bar.addView(ui.icon(R.drawable.ic_settings, ui.ink, getString(R.string.settings), () -> {
            settingsOrigin = screen;
            navigate(Screen.SETTINGS);
        }), ui.box(48,48));
    }
    private void navigation() {
        tabs.removeAllViews();
        for (int i = 0; i < TABS.length; i++) {
            Screen target = TABS[i];
            boolean active = screen == target;
            LinearLayout item = ui.column();
            item.setGravity(Gravity.CENTER);
            item.setMinimumHeight(ui.dp(52));
            item.setBackground(ui.pressed(0, 14, 0));
            ImageView glyph = ui.image(TAB_ICONS[i], active ? ui.accent : ui.muted);
            ui.pad(glyph, 12, 2, 12, 2);
            if (active) glyph.setBackground(ui.shape(ui.blush, 14, 0));
            item.addView(glyph, ui.box(50,26));
            TextView label = ui.text(getString(TAB_NAMES[i]), 12, active ? ui.accent : ui.muted);
            label.setGravity(Gravity.CENTER);
            if (active) label.setTypeface(MEDIUM);
            item.addView(label);
            item.setSelected(active);
            item.setFocusable(true);
            item.setContentDescription(getString(TAB_NAMES[i]));
            item.setOnClickListener(v -> {
                if (target == screen) return;
                detailOrigin = Screen.DAY;
                if (target == Screen.MONTH && date.jdn != lastMonthDay) { monthAnchor = date.jdn; monthScroll=0; lastMonthDay=date.jdn; }
                navigate(target);
            });
            tabs.addView(item, ui.flex());
        }
    }
    private void remember() {
        if (screen == Screen.DAY && pageView instanceof ScrollView) dayScroll = pageView.getScrollY();
        if (screen == Screen.MONTH && pageView != null) monthScroll=pageView.getScrollY();
        if (screen == Screen.SETTINGS && pageView != null) settingsScroll=pageView.getScrollY();
        if (screen == Screen.SEARCH || screen == Screen.FAVORITES) {
            browse.remember();
            if(screen == Screen.SEARCH) {searchFirst=browseFirst;searchTop=browseTop;}
            else {savedFirst=browseFirst;savedTop=browseTop;}
        }
    }
    void render() {
        int base=android.graphics.Color.parseColor(ThemeTokens.accent(ui.dark));
        ChurchDate shown=screen==Screen.MONTH ? new ChurchDate(monthAnchor) : date;
        ui.accent=prefs.getBoolean("seasonal",false)?DayAppearance.accent(shown,ui.dark,base):base;
        toolbar();
        navigation();
        stage.removeAllViews();
        switch (screen) {
            case MONTH: pageView = new MonthPage(this).build(); break;
            case SEARCH: case FAVORITES: pageView = browse.build(screen == Screen.SEARCH); break;
            case SETTINGS: pageView = new InfoPages(this).settings(); break;
            case ABOUT: pageView = new InfoPages(this).about(); break;
            default: pageView = new DayPage(this).build();
        }
        stage.addView(pageView, new FrameLayout.LayoutParams(MATCH, MATCH));
        int offset = screen==Screen.DAY ? dayScroll : screen==Screen.MONTH ? monthScroll : screen==Screen.SETTINGS ? settingsScroll : 0;
        if (offset > 0) {
            View dayPage = pageView;
            int y = offset;
            dayPage.post(() -> dayPage.scrollTo(0, y));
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
        boolean nested=screen!=Screen.DAY || detailOrigin!=Screen.DAY;
        if (!nested && backHandler!=null) {
            getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(backHandler);backHandler=null;
        } else if (nested && backHandler==null) {
            backHandler=Build.VERSION.SDK_INT>=34 ? animatedBack() : this::back;
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,backHandler);
        }
    }
    @android.annotation.TargetApi(34)
    private android.window.OnBackInvokedCallback animatedBack() {
        return new android.window.OnBackAnimationCallback() {
            public void onBackProgressed(android.window.BackEvent event) {
                if (animations() && pageView!=null) pageView.setTranslationX((event.getSwipeEdge()==android.window.BackEvent.EDGE_LEFT?1:-1)*ui.dp(32)*event.getProgress());
            }
            public void onBackCancelled() {
                if(pageView!=null) pageView.animate().translationX(0).setDuration(animations()?120:0);
            }
            public void onBackInvoked() {back();}
        };
    }
    private boolean animations() {
        return Build.VERSION.SDK_INT>=26 ? android.animation.ValueAnimator.areAnimatorsEnabled() :
            android.provider.Settings.Global.getFloat(getContentResolver(),android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,1)>0;
    }
    private void enter(int direction) {
        if (!animations()) return;
        pageView.setTranslationX(ui.dp(direction==0?0:12*direction));
        pageView.setAlpha(.9f);
        pageView.animate().translationX(0).alpha(1).setDuration(155).setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
    }
    void turnDay(int direction) {
        selectDay(date.jdn+direction); enter(direction);
        stage.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
    }
    void previewMonthDay(int jdn) {
        remember(); monthAnchor=jdn; render();
    }
    void turnMonth(int step) {
        int[] d=CalendarMath.fromJulianDayGregorian(monthAnchor);
        int nextYear=d[0]+Math.floorDiv(d[1]-1+step,12);
        int nextMonth=Math.floorMod(d[1]-1+step,12)+1;
        monthAnchor=CalendarMath.gregorianToJdn(nextYear,nextMonth,Math.min(d[2],MonthGrid.daysInMonth(nextYear,nextMonth)));
        monthScroll=0;render();enter(step);stage.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
    }
    private boolean inNarrowGrid(float screenY) {
        View grid=stage.findViewById(R.id.narrow_month);
        if(grid==null) return false;
        android.graphics.Rect visible=new android.graphics.Rect();
        return grid.getGlobalVisibleRect(visible) && screenY>=visible.top && screenY<visible.bottom;
    }
    @Override public boolean dispatchTouchEvent(MotionEvent e) {
        if(stage==null) return super.dispatchTouchEvent(e);
        switch(e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                int[] loc=new int[2];stage.getLocationOnScreen(loc);
                downX=e.getRawX();downY=e.getRawY();
                swipeEligible=(screen==Screen.DAY || screen==Screen.MONTH) && downY>=loc[1] && downY<loc[1]+stage.getHeight()
                    && downX>ui.dp(24) && downX<root.getWidth()-ui.dp(24)
                    && !inNarrowGrid(downY);
                break;
            case MotionEvent.ACTION_POINTER_DOWN: swipeEligible=false;break;
            case MotionEvent.ACTION_MOVE:
                if(Math.abs(e.getRawY()-downY)>ui.dp(32) && Math.abs(e.getRawY()-downY)>Math.abs(e.getRawX()-downX))swipeEligible=false;
                break;
            case MotionEvent.ACTION_UP:
                float dx=e.getRawX()-downX,dy=e.getRawY()-downY;
                if(swipeEligible && Math.abs(dx)>ui.dp(60) && Math.abs(dx)>1.8f*Math.abs(dy)) {
                    MotionEvent cancel=MotionEvent.obtain(e);cancel.setAction(MotionEvent.ACTION_CANCEL);
                    super.dispatchTouchEvent(cancel);cancel.recycle();
                    if(screen==Screen.DAY)turnDay(dx<0?1:-1);else turnMonth(dx<0?1:-1);
                    return true;
                }
        }
        return super.dispatchTouchEvent(e);
    }
    @Override public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        if(level>=android.content.ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) Artwork.trim();
    }
    void refreshSettings() { remember(); render(); }
    boolean english(){return "en".equals(prefs.getString("language","uk"));}
    String calendarStyle(){return prefs.getString("calendar_style","julian");}
    int styleIndex(){switch(calendarStyle()){case "revised":return 1;case "gregorian":return 2;case "both":return 3;default:return 0;}}
    String calendarLabel(){return getResources().getStringArray(R.array.calendar_styles)[styleIndex()];}
    void chooseLanguage(){
        new AlertDialog.Builder(this).setTitle(R.string.language).setSingleChoiceItems(new String[]{"Українська","English"},english()?1:0,(dialog,which)->{
            prefs.edit().putString("language",which==1?"en":"uk").apply();dialog.dismiss();CalendarWidget.refreshAll(this);DailyReminder.schedule(this);recreate();
        }).setNegativeButton(R.string.cancel,null).show();
    }
    void chooseStyle(){
        new AlertDialog.Builder(this).setTitle(R.string.calendar_style).setSingleChoiceItems(R.array.calendar_styles,styleIndex(),(dialog,which)->{
            prefs.edit().putString("calendar_style",new String[]{"julian","revised","gregorian","both"}[which]).apply();
            dialog.dismiss();CalendarWidget.refreshAll(this);DailyReminder.schedule(this);refreshSettings();
        }).setNegativeButton(R.string.cancel,null).show();
    }
    void choosePascha(){
        boolean west=prefs.getString("paschalion","orthodox").equals("western");
        new AlertDialog.Builder(this).setTitle(R.string.paschalion).setSingleChoiceItems(R.array.paschalions,west?1:0,(dialog,which)->{
            prefs.edit().putString("paschalion",which==1?"western":"orthodox").apply();
            dialog.dismiss();CalendarWidget.refreshAll(this);DailyReminder.schedule(this);refreshSettings();
        }).setNegativeButton(R.string.cancel,null).show();
    }
    int[] fixedDate(int jdn){org.json.JSONArray d=edition.day(jdn,false).optJSONArray("old");return new int[]{d.optInt(0),d.optInt(1),d.optInt(2)};}
    String weekday(ChurchDate d){return english()?new String[]{"Monday","Tuesday","Wednesday","Thursday","Friday","Saturday","Sunday"}[Math.floorMod(d.jdn,7)]:d.weekday();}
    String[] monthNames(){return english()?new String[]{"January","February","March","April","May","June","July","August","September","October","November","December"}:ChurchDate.MONTH_NAMES;}
    String formatDate(int[] d){return formatShortDate(d)+" "+d[0];}
    String formatShortDate(int[] d){String[] m=english()?new String[]{"January","February","March","April","May","June","July","August","September","October","November","December"}:CalendarData.MONTHS;return d[2]+" "+m[d[1]-1];}

    void navigate(Screen target) {
        remember();
        if(target==Screen.SEARCH) {browseFirst=searchFirst;browseTop=searchTop;}
        if(target==Screen.FAVORITES) {browseFirst=savedFirst;browseTop=savedTop;}
        if (screen == Screen.SEARCH) {
            ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(root.getWindowToken(), 0);
            root.requestFocus();
        }
        screen = target;
        render(); enter(0);
    }
    void selectDay(int jdn) {
        if (screen != Screen.DAY) {
            detailOrigin = screen;
            navigateToDay(jdn);
        } else {
            date = new ChurchDate(jdn);
            dayScroll = 0;
            render();
        }
    }
    private void navigateToDay(int jdn) {
        date = new ChurchDate(jdn);
        dayScroll = 0;
        navigate(Screen.DAY);
    }
    void picker(int initial) {
        int[] c = CalendarMath.fromJulianDayGregorian(initial);
        DatePickerDialog picker = new DatePickerDialog(this, (v, y, m, d) ->
                selectDay(CalendarMath.gregorianToJdn(y, m + 1, d)), c[0], c[1]-1, c[2]);
        picker.setTitle(getString(R.string.civil_date));
        picker.show();
    }
    void about() { navigate(Screen.ABOUT); }
    private void back() {
        switch (screen) {
            case ABOUT: navigate(Screen.SETTINGS); break;
            case SETTINGS: navigate(settingsOrigin); break;
            case DAY:
                if (detailOrigin == Screen.DAY) { finish(); return; }
                Screen origin = detailOrigin;
                detailOrigin = Screen.DAY;
                navigate(origin);
                break;
            default:
                detailOrigin = Screen.DAY;
                navigate(Screen.DAY);
        }
    }
    @Override public void onBackPressed() { back(); }
    Set<String> favorites() { return prefs.getStringSet("favorite_old_dates", Collections.emptySet()); }
    boolean toggleFavorite() {
        Set<String> keys = new HashSet<>(favorites());
        boolean added = keys.add(date.favoriteKey());
        if (!added) keys.remove(date.favoriteKey());
        prefs.edit().putStringSet("favorite_old_dates", keys).apply();
        Toast.makeText(this, added ? getString(R.string.added) : getString(R.string.removed), Toast.LENGTH_SHORT).show();
        return added;
    }
    void share() {
        org.json.JSONObject day=edition.day(date.jdn,true);
        StringBuilder msg=new StringBuilder(weekday(date)).append(", ").append(formatDate(date.civil))
                .append("\n").append(formatDate(fixedDate(date.jdn))).append(" · ").append(calendarLabel());
        for(String key:new String[]{"events","saints"}){
            String lines=DayTexts.join(day.optJSONArray(key),"title","\n");
            if(!lines.isEmpty())msg.append("\n\n").append(lines);
        }
        msg.append("\n\n").append(day.optJSONObject("week").optString("text")).append(" · ").append(day.optJSONObject("fast").optString("label"));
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
    int fontSize() { return prefs.getInt("fontSize", 18); }
    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        if (date == null) return;
        remember();
        out.putInt("lastMonthDay",lastMonthDay);out.putInt("monthScroll",monthScroll);out.putInt("settingsScroll",settingsScroll);
        out.putInt("searchFirst",searchFirst);out.putInt("searchTop",searchTop);out.putInt("savedFirst",savedFirst);out.putInt("savedTop",savedTop);
        out.putInt("day", date.jdn); out.putInt("month", monthAnchor);
        out.putString("screen", screen.name()); out.putString("detailOrigin", detailOrigin.name());
        out.putString("settingsOrigin", settingsOrigin.name()); out.putInt("scroll", dayScroll);
        out.putString("category",searchCategory);
        out.putString("query", query); out.putInt("browseFirst", browseFirst); out.putInt("browseTop", browseTop);
    }
    @Override protected void onPause() {
        if (date != null) {
            remember();
            prefs.edit().putInt("civil_jdn", date.jdn).putInt("seen_today", observedToday)
                    .putInt("last_scroll", dayScroll).apply();
        }
        super.onPause();
    }
    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if ((intent.hasExtra("reminder_jdn") || intent.getBooleanExtra("open_today", false)) && date != null) {
            detailOrigin = Screen.DAY;
            int target=intent.getIntExtra("reminder_jdn",ChurchDate.today());
            if (screen == Screen.DAY) selectDay(target);
            else navigateToDay(target);
        }
    }
    @Override protected void onStart() {
        super.onStart();
        if (date == null) return;
        IntentFilter f = new IntentFilter(Intent.ACTION_DATE_CHANGED);
        f.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        f.addAction(Intent.ACTION_TIME_CHANGED);
        registerReceiver(clock, f);
        checkToday();
        UpdateCheck.schedule(this);
    }
    private void checkToday() {
        int now = ChurchDate.today();
        if (observedToday == now || date == null) return;
        if (date.jdn == observedToday) {
            date = new ChurchDate(now);
            if (monthAnchor == observedToday) monthAnchor = now;
            dayScroll = 0;
        }
        observedToday = now;
        render();
    }
    @Override protected void onStop() {
        if (date != null) unregisterReceiver(clock);
        super.onStop();
    }
}
