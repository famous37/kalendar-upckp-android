package com.shlemko.upckpcalendar;

/** Exact displayed article text. No personal prayer-list entries, selected
 * calendar dates, external links or inferred chronology are appended. */
final class LifeShareText {
    private LifeShareText() {}
    static String heading(String title,String reviewedPeriod){
        String name=title==null?"":title.trim(),period=reviewedPeriod==null?"":reviewedPeriod.trim();
        if(period.isEmpty()||name.equals(period)||name.endsWith(" · "+period))return name;
        return name.isEmpty()?period:name+" · "+period;
    }
    static String full(String title,String reviewedPeriod,Iterable<String> paragraphs){
        StringBuilder out=new StringBuilder(heading(title,reviewedPeriod));
        for(String paragraph:paragraphs){
            if(paragraph==null||paragraph.trim().isEmpty())continue;
            if(out.length()>0)out.append("\n\n");
            out.append(paragraph.trim());
        }
        return out.toString();
    }
}
