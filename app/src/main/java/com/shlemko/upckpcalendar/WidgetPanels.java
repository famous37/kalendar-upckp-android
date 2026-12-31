package com.shlemko.upckpcalendar;

import android.content.Context;
import android.content.SharedPreferences;

/** Public calendar only. A launcher instance stores just its own display switch. */
final class WidgetPanels {
    static final String TOGGLE="com.shlemko.upckpcalendar.WIDGET_PANEL_TOGGLE";
    private static SharedPreferences prefs(Context c){return WidgetStyle.prefs(c);}
    static String key(int id){return "alternate_"+id;}
    static void remove(Context c,int id){prefs(c).edit().remove(key(id)).apply();}
    private static boolean alternate(SharedPreferences p,int id){
        try{return p.getBoolean(key(id),false);}
        catch(ClassCastException invalid){return false;}
    }
    static boolean panelAlternate(Context c,int id){return alternate(prefs(c),id);}
    static String[] thoughtSelection(Context c,ChurchDate day,boolean en){return PatristicThought.widgetSelection(c,day,en);}
    static void toggle(Context c,int id){
        SharedPreferences p=prefs(c);
        p.edit().putBoolean(key(id),!alternate(p,id)).apply();
    }

    static int firstColumn(int firstJdn,boolean sundayFirst){
        return Math.floorMod(firstJdn+(sundayFirst?1:0),7);
    }
    static int monthCells(int offset,int days){
        return ((offset+days+6)/7)*7;
    }
    static String fastingRow(String row,boolean hide){
        int split=row.indexOf(" · ");
        if(!hide||split<0)return row;
        return row.substring(0,split+3)+FastingPeriod.display(row.substring(split+3),true);
    }
    static String reference(String key,boolean en){
        return key.replaceFirst("([a-zA-Zа-яА-ЯіІїЇєЄґҐ])([0-9])",en?"$1 $2":"$1. $2").replace('-','–');
    }

    private WidgetPanels(){}
}
