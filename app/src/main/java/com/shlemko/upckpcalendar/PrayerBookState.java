package com.shlemko.upckpcalendar;

import android.content.SharedPreferences;
import android.os.Bundle;
import java.util.Locale;

/** Prayer content preferences do not change the application language or font. */
final class PrayerBookState {
    static final String LANGUAGE_KEY="prayerbook_language", FONT_KEY="prayerbook_font",
        LETTERING_KEY="prayerbook_ukrainian_lettering";
    static final int[] FONTS={16,18,20,22,24,28,32};
    String language,category="",query="",selected="",section="";
    boolean collection;
    private boolean establishedLanguage;
    boolean ukrainianLettering;
    int font,groupScroll,listScroll,sectionScroll,readerScroll;
    PrayerBookState(SharedPreferences prefs,Locale appLocale){
        String saved;
        try{saved=prefs.getString(LANGUAGE_KEY,"");}catch(ClassCastException invalid){saved="";}
        establishedLanguage=PrayerBookCorpus.language(saved);
        // Opening the calendar must not silently initialize a different
        // module's preference. The current interface language is provisional
        // until the user first enters the verified prayer library.
        language=establishedLanguage?saved:defaultLanguage(appLocale);
        int value;
        try{value=prefs.getInt(FONT_KEY,18);}catch(ClassCastException invalid){value=18;}
        font=validFont(value);
        try{ukrainianLettering=prefs.getBoolean(LETTERING_KEY,false);}
        catch(ClassCastException invalid){ukrainianLettering=false;}
    }
    private static String defaultLanguage(Locale locale){return "en".equals(locale.getLanguage())?"en":"uk";}
    void begin(SharedPreferences prefs,Locale appLocale){
        if(establishedLanguage)return;
        language=defaultLanguage(appLocale);establishedLanguage=true;
        prefs.edit().putString(LANGUAGE_KEY,language).apply();
    }
    static int validFont(int f){for(int option:FONTS)if(option==f)return option;return 18;}
    int fontStep(int delta){
        int i=0;while(i<FONTS.length-1&&FONTS[i]!=font)i++;
        return FONTS[Math.max(0,Math.min(FONTS.length-1,i+delta))];
    }
    boolean entryOpen(){return !selected.isEmpty();}
    boolean reading(){return entryOpen()&&!section.isEmpty();}
    boolean groups(){return !entryOpen()&&category.isEmpty()&&PrayerBookCorpus.normalize(query).isEmpty();}
    boolean nested(){return !groups();}
    String readerKey(){return selected+":"+section;}
    void remember(int y){
        if(reading())readerScroll=Math.max(0,y);
        else if(entryOpen())sectionScroll=Math.max(0,y);
        else if(groups())groupScroll=Math.max(0,y);
        else listScroll=Math.max(0,y);
    }
    int offset(){return reading()?readerScroll:entryOpen()?sectionScroll:groups()?groupScroll:listScroll;}
    void openCategory(String id){category=id;query="";listScroll=0;close();}
    void showGroups(){category="";query="";listScroll=0;close();}
    void select(String id){selected=id;section="";collection=false;sectionScroll=readerScroll=0;}
    void selectSection(String id){section=id;readerScroll=0;}
    void showSections(){section="";readerScroll=0;}
    void backEntry(){
        if(reading()&&collection)showSections();else close();
    }
    void close(){selected=section="";collection=false;sectionScroll=readerScroll=0;}
    void changeLanguage(SharedPreferences prefs,String lang){
        if(!PrayerBookCorpus.language(lang)||lang.equals(language)&&establishedLanguage)return;
        language=lang;establishedLanguage=true;
        prefs.edit().putString(LANGUAGE_KEY,lang).apply();
        if(reading())readerScroll=0;else if(entryOpen())sectionScroll=0;else if(!groups())listScroll=0;
    }
    void changeLettering(SharedPreferences prefs,boolean ukrainian){
        ukrainianLettering=ukrainian;prefs.edit().putBoolean(LETTERING_KEY,ukrainian).apply();
    }
    void changeFont(SharedPreferences prefs,int size){
        font=validFont(size);prefs.edit().putInt(FONT_KEY,font).apply();
    }
    void restore(Bundle b){
        if(b==null)return;
        category=safe(b.getString("category",""));query=safe(b.getString("query",""));
        if(query.length()>256)query=query.substring(0,256);
        selected=safe(b.getString("selected",""));
        section=selected.isEmpty()?"":safe(b.getString("section",""));
        collection=b.getBoolean("collection",false);
        groupScroll=Math.max(0,b.getInt("groupScroll"));listScroll=Math.max(0,b.getInt("listScroll"));sectionScroll=Math.max(0,b.getInt("sectionScroll"));
        readerScroll=Math.max(0,b.getInt("readerScroll"));
    }
    private static String safe(String s){return s==null?"":s;}
    Bundle save(){
        Bundle b=new Bundle();b.putString("category",category);b.putString("query",query);b.putString("selected",selected);
        b.putString("section",section);b.putBoolean("collection",collection);
        b.putInt("groupScroll",groupScroll);b.putInt("listScroll",listScroll);b.putInt("sectionScroll",sectionScroll);
        b.putInt("readerScroll",readerScroll);return b;
    }
}
