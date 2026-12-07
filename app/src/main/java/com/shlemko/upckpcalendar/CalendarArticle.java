package com.shlemko.upckpcalendar;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebResourceRequest;
import java.util.Locale;

final class CalendarArticle {
    static String title(MainActivity a) {
        return CalendarPreferences.language(a).getLanguage().equals("en") ? "Church calendars" : "Про церковні календарі";
    }
    private static String color(int c) { return String.format(Locale.ROOT,"#%06x",c & 0xffffff); }
    static void show(MainActivity a) {
        boolean en=CalendarPreferences.language(a).getLanguage().equals("en");
        String html=Artwork.assetText(a,"articles/calendar-"+(en?"en":"uk")+".html");
        CalendarUi ui=a.ui;
        String css="<style>:root{--bg:"+color(ui.bg)+";--ink:"+color(ui.ink)+";--accent:"+color(ui.accent)+";--line:"+color(ui.border)+";--panel:"+color(ui.surface)+"}body{font-size:"+a.fontSize()+"px}</style>";
        WebView web=new WebView(a);
        web.setBackgroundColor(ui.bg);
        web.getSettings().setJavaScriptEnabled(false);
        web.getSettings().setAllowFileAccess(false);
        web.getSettings().setAllowContentAccess(false);
        web.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView view,WebResourceRequest request){
                Uri uri=request.getUrl();
                if("https".equals(uri.getScheme()) && "calendar.local".equals(uri.getHost())) return false;
                if("https".equals(uri.getScheme()) || "http".equals(uri.getScheme())){
                    try{a.startActivity(new Intent(Intent.ACTION_VIEW,uri));}
                    catch(android.content.ActivityNotFoundException ignored){}
                }
                return true;
            }
        });
        web.loadDataWithBaseURL("https://calendar.local/article",html.replace("</head>",css+"</head>"),"text/html","UTF-8",null);
        AlertDialog dialog=new AlertDialog.Builder(a).setTitle(title(a)).setView(web).setNeutralButton(CalendarComparison.title(a),(d,w)->CalendarComparison.show(a,a.date.civil[0])).setPositiveButton(R.string.close,null).create();
        dialog.setOnDismissListener(d->{web.stopLoading();web.destroy();});
        dialog.show();
        if(dialog.getWindow()!=null)dialog.getWindow().setLayout(CalendarUi.MATCH,Math.min(a.getResources().getDisplayMetrics().heightPixels-ui.dp(32),ui.dp(760)));
    }
}
