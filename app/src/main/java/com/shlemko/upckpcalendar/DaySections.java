package com.shlemko.upckpcalendar;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Validated, editable copy. No changes to the active screen until Save. */
final class DaySections {
    static final List<String> KEYS=Collections.unmodifiableList(Arrays.asList(
            "icons","readings","service","fasting","personal","saints"));
    final List<String> order=new ArrayList<>(KEYS);
    final Set<String> hidden=new HashSet<>();
    boolean evening;
    int minutes=1080;

    static DaySections restore(String order,Set<String> hidden,boolean icons,boolean evening,int minutes){
        DaySections d=new DaySections();
        if(order!=null){
            List<String> keys=Arrays.asList(order.split(",",-1));
            if(keys.size()==KEYS.size()&&keys.containsAll(KEYS)){
                d.order.clear();d.order.addAll(keys);
            }
        }
        for(String key:KEYS)if(hidden.contains(key))d.hidden.add(key);
        d.visible("icons",icons);
        d.evening=evening;
        if(minutes>=0&&minutes<1440)d.minutes=minutes;
        return d;
    }
    boolean visible(String key){return !hidden.contains(key);}
    void visible(String key,boolean visible){
        if(visible)hidden.remove(key);else hidden.add(key);
    }
    // Keep the six stored slots readable by older installations. In the
    // editor and on the day page, use the first previously visible link.
    void combineDailyLinks(){
        if(visible("fasting")){
            int fast=order.indexOf("fasting"),readings=order.indexOf("readings");
            if(!visible("readings")||fast<readings)Collections.swap(order,fast,readings);
            visible("readings",true);
            visible("fasting",false);
        }
    }
    void move(String key,int target){
        if(target>=0&&target<order.size()&&order.remove(key))order.add(target,key);
    }
    void preset(int mode){
        order.clear();hidden.clear();
        if(mode==2){
            order.addAll(Arrays.asList("service","readings","fasting","saints","icons","personal"));
            hidden.add("personal");
        }else{
            order.addAll(KEYS);
            if(mode==1){
                hidden.addAll(KEYS);
                hidden.remove("icons");hidden.remove("fasting");
            }
        }
    }
    boolean groupExtras(){
        return order.equals(KEYS)&&visible("service")&&visible("personal")&&visible("readings")
            &&visible("fasting")&&visible("saints");
    }
    boolean inline(){return visible("readings")&&visible("service")&&"service".equals(order.get(0));}
    boolean offer(int selected,int today,int now){
        return evening&&selected==today&&now>=minutes&&now<1440&&CalendarMath.supported(selected+1);
    }
}
