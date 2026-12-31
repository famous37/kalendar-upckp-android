package com.shlemko.upckpcalendar;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** A strictly typed allowlist. Never apply preference names received from a file. */
final class BackupOptions {
    static final List<String> THEMES=Arrays.asList("auto","light","dark","black");
    static final List<Integer> LEADS=Arrays.asList(0,1,3,7);
    private static final int[] SP={16,18,20,24,28}, SCALE={90,100,110,135,150};
    static int scale(int sp){
        for(int i=0;i<SP.length;i++)if(SP[i]==sp)return SCALE[i];
        return 100;
    }
    static int font(int percent){
        int best=0;
        for(int i=1;i<SCALE.length;i++)
            if(Math.abs(SCALE[i]-percent)<Math.abs(SCALE[best]-percent))best=i;
        return SP[best];
    }

    final Map<String,Object> settings,daily,alerts;
    final List<String> order,hidden;
    final int theme,style,scale,eveningTime,dailyTime,alertTime,lead,mask;
    final boolean church,evening;
    final String language,parish;
    // Absent settings leave the target unchanged. Zero explicitly clears a feast.
    final Boolean hideDiet;
    final Integer parishDate; // Church month * 100 + day, independent of ICS alerts
    final Boolean enabled; // absent in a browser backup without an Android schedule
    private static void check(boolean valid){if(!valid)throw new IllegalArgumentException();}
    private static boolean flag(Map<String,Object> map,String key){
        check(map.get(key) instanceof Boolean);return (Boolean)map.get(key);
    }
    private static int number(Map<String,Object> map,String key){
        check(map.get(key) instanceof Integer);return (Integer)map.get(key);
    }
    static boolean validParishDate(int value){
        if(value==0)return true;
        int month=value/100,day=value%100;
        return month>=1&&month<=12&&day>=1&&day<=CalendarStyle.GREGORIAN.daysInMonth(2000,month);
    }
    private static int time(Map<String,Object> map){
        int value=number(map,"minutes");check(value>=0&&value<1440);return value;
    }
    private static List<String> sections(Object value){
        check(value instanceof List<?>);
        List<String> result=new ArrayList<>();
        for(Object item:(List<?>)value){
            check(DaySections.KEYS.contains(item)&&!result.contains(item));
            result.add((String)item);
        }
        return result;
    }
    BackupOptions(Map<String,Object> s,Map<String,Object> d,Map<String,Object> a){
        check(s!=null&&d!=null&&a!=null);
        settings=s;daily=d;alerts=a;
        boolean ornaments=s.containsKey("seasonal")||s.containsKey("decor");
        if(ornaments){flag(s,"seasonal");flag(s,"decor");}
        hideDiet=s.containsKey("hideDiet")?Boolean.valueOf(flag(s,"hideDiet")):null;
        parishDate=s.containsKey("parish_date")?Integer.valueOf(number(s,"parish_date")):null;
        check(parishDate==null||validParishDate(parishDate));
        check(s.size()==9+(ornaments?2:0)+(hideDiet==null?0:1)+(parishDate==null?0:1));
        check(Arrays.asList("uk","en","system").contains(s.get("language")));
        language=(String)s.get("language");
        theme=THEMES.indexOf(s.get("theme"));style=Arrays.asList(BackupData.STYLES).indexOf(s.get("style"));
        check(theme>=0&&style>=0);
        church=flag(s,"church");evening=flag(s,"evening");eveningTime=time(s);
        scale=number(s,"scale");check(scale>=85&&scale<=150&&scale%5==0);
        order=sections(s.get("order"));hidden=sections(s.get("hidden"));
        check(order.size()==DaySections.KEYS.size());
        check(d.size()==1||d.size()==2);dailyTime=time(d);
        enabled=d.size()==2?Boolean.valueOf(flag(d,"enabled")):null;
        check(a.size()==6||a.size()==10);alertTime=time(a);lead=number(a,"lead");check(LEADS.contains(lead));
        int selected=(flag(a,"great")?1:0)|(flag(a,"fasts")?2:0)|(flag(a,"bookmarks")?4:0)|(flag(a,"personal")?8:0);
        if(a.size()==10){
            check(a.get("parish") instanceof String);
            parish=(String)a.get("parish");
            check(parish.isEmpty()||ReminderIcs.validParish(parish));
            selected|=(flag(a,"namedays")?16:0)|(flag(a,"memorial")?32:0)|(flag(a,"gospel")?64:0)|(parish.isEmpty()?0:128);
        }else parish="";
        mask=selected;check(mask!=0);
    }
    // Early version 2 files used one checkbox for all private commemorations.
    int exportMask(){
        return alerts.size()==6&&(mask&ReminderIcs.REPOSE)!=0?mask|ReminderIcs.NAMES:mask;
    }
    static String clock(int minutes){
        return String.format(Locale.ROOT,"%02d:%02d",minutes/60,minutes%60);
    }
    String displayLabel(boolean en){
        String[] themes=en?new String[]{"System","Light","Dark","Black"}:new String[]{"Системна","Світла","Темна","Чорна"};
        String[] styles=en?new String[]{"Julian","Revised Julian","Gregorian"}:new String[]{"Юліянський","Новоюліянський","Григоріянський"};
        String lang="system".equals(language)?(en?"System language":"Мова системи"):"uk".equals(language)?"Українська":"English";
        return lang+" · "+styles[style]+" · "+(church?(en?"Church date":"Церковна дата"):(en?"Civil date":"Цивільна дата"))
            +" · "+themes[theme]+" · "+font(scale)+" sp"+(en?" · Visible sections ":" · Видимих розділів ")+(6-hidden.size())+"/6"
            +(en?" · Evening preview ":" · Вечірній перегляд ")+(evening?clock(eveningTime):(en?"off":"вимкнено"))
            +(hideDiet==null?"":hideDiet?(en?" · Dietary details hidden":" · Відомості про їжу приховано"):
                    (en?" · Dietary details shown":" · Відомості про їжу показано"))
            +(parishDate==null?"":(en?" · Parish feast (church date) · ":" · Храмове свято (церковна дата) · ")+
                    (parishDate==0?(en?"clear date":"скасувати вибір"):
                    String.format(Locale.ROOT,"%02d.%02d",parishDate%100,parishDate/100)))
            +(settings.containsKey("seasonal")?(en?" · Includes seasonal colours and ornaments":" · Також сезонні кольори й оздоби"):"");
    }
    String dailyLabel(boolean en){
        return clock(dailyTime)+" · "+(enabled==null?(en?"Keep current on/off state":"Зберегти поточний стан"):
                enabled?(en?"Turn on daily notifications":"Увімкнути щоденні сповіщення"):
                (en?"Turn off daily notifications":"Вимкнути щоденні сповіщення"));
    }
    String alertLabel(boolean en){
        String[] labels=en?new String[]{"Great feasts","Fasts","Saved dates","For repose","Name days","Memorial Saturdays","Gospel","Parish feast"}:
                new String[]{"Великі свята","Пости","Вибране","За упокій","Іменини","Поминальні суботи","Євангеліє","Храмове свято"};
        StringBuilder result=new StringBuilder(clock(alertTime)).append(en?" · Days before ":" · Днів до події ").append(lead);
        for(int i=0;i<labels.length;i++)if((exportMask()&(1<<i))!=0)result.append(" · ").append(labels[i]);
        if(!parish.isEmpty())result.append(" ").append(parish.substring(3)).append(".").append(parish.substring(0,2));
        return result.toString();
    }
}
