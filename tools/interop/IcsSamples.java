package com.shlemko.upckpcalendar;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Synthetic input only. Uses the production Android serializers unchanged. */
public final class IcsSamples {
    public static void main(String[] args) throws Exception {
        Path target=Path.of(args[0]);
        int j=CalendarMath.gregorianToJdn(2028,2,29);
        for(CalendarStyle style:CalendarStyle.values())for(String lang:List.of("uk","en")){
            boolean en=lang.equals("en");
            String title=(en?"Feast, vigil; ":"Свято, навечір’я; ").repeat(7)+"☦ 🕯\nBEGIN:VEVENT";
            String fast=en?"Fast":"Піст";
            String prefix=CalendarIcs.style(style)+"-"+lang+"-";
            var days=List.of(new CalendarIcs.Day(j,title,fast),new CalendarIcs.Day(j+1,"",fast));
            Files.writeString(target.resolve(prefix+"year.ics"),CalendarIcs.build(days,style,en,true,true,0));
            for(int lead:new int[]{0,1,3,7}){
                String body=ReminderIcs.build(j,new String[]{title,en?"Name day":"Іменини"},
                    new boolean[]{false,true},style,485,lead,0);
                Files.writeString(target.resolve(prefix+lead+".ics"),body);
            }
        }
    }
}
