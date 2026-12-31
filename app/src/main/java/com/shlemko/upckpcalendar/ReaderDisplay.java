package com.shlemko.upckpcalendar;

/** Presentation only: keep actual appointments, conditions and references,
 * but do not repeat source-register attribution in devotional screens. */
final class ReaderDisplay {
    private ReaderDisplay(){}
    static String withoutProvenance(String line,boolean en){
        if(line.equals(en?"Menaion ranks · Typikon, chapter 47":"Ранґи служб Мінеї · Типікон, глава 47"))return "";
        String winter=en?"Reference only · ":"Лише довідково · ";
        String notAppointment=en?" · not a UOC-KP appointment":" · не уставне призначення УПЦ КП";
        if(line.startsWith(winter)&&line.contains(notAppointment)){
            // The original exact source ID and date remain in the collector
            // and the centralized source register. Preserve conditionality.
            String condition=en?" · if no saint reading is appointed":" · якщо немає призначених читань святому";
            return winter.substring(0,winter.length()-3)+(line.contains(condition)?condition:"")+
                    line.substring(line.indexOf(notAppointment));
        }
        String mark=en?" · Typikon, chapter 48: ":" · Типікон, глава 48: ";
        int chapter=line.indexOf(mark);
        if(chapter>=0)return line.substring(0,chapter)+
                (en?" · consult the Mark chapter":" · звірте Маркову главу");
        return line;
    }
}
