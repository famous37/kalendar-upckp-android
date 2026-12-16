package com.shlemko.upckpcalendar;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;
import java.net.URI;
import java.util.Locale;

/** A single, user-initiated HTTPS entry point for external references. */
final class ExternalLinks {
    static final String PRIVACY="https://famous37.github.io/kalendar-upckp-android/privacy-calendar.html";
    static final String PLAY_LISTING="https://play.google.com/store/apps/details?id=com.shlemko.upckpcalendar.beta";
    private ExternalLinks(){}
    static boolean valid(String value){
        if(value==null || !value.equals(value.trim()))return false;
        try{
            URI uri=new URI(value);
            return "https".equalsIgnoreCase(uri.getScheme()) && uri.getHost()!=null
                && uri.getRawUserInfo()==null && (uri.getPort()==-1 || uri.getPort()==443);
        }catch(java.net.URISyntaxException e){return false;}
    }
    static boolean allowed(String value,boolean play){
        if(!valid(value))return false;
        if(!play)return true;
        URI uri=URI.create(value);
        String host=uri.getHost().toLowerCase(Locale.ROOT);
        String path=uri.getPath().toLowerCase(Locale.ROOT);
        if(path.endsWith(".apk")||path.endsWith(".aab")||path.endsWith(".apks")||path.endsWith(".xapk"))return false;
        return !(host.equals("github.com") && path.contains("/releases"))
            && !host.equals("release-assets.githubusercontent.com")
            && !host.equals("objects.githubusercontent.com");
    }
    static void open(Context context,String value){
        if(!valid(value)){Toast.makeText(context,R.string.external_link_invalid,Toast.LENGTH_SHORT).show();return;}
        if(!allowed(value,BuildConfig.PLAY_DISTRIBUTION)){
            Toast.makeText(context,R.string.external_link_blocked,Toast.LENGTH_SHORT).show();return;
        }
        try{context.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(value)));}
        catch(ActivityNotFoundException|SecurityException e){
            Toast.makeText(context,R.string.external_link_no_browser,Toast.LENGTH_SHORT).show();
        }
    }
}
