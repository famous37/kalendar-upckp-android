package com.shlemko.upckpcalendar;

/** Pure fitting rules for the optional daily Scripture widget. */
final class BibleQuoteLayout {
    // Never present a clipped word as if it were part of a Bible quotation.
    // Prefer an intact sentence/semicolon if it fills most of the available
    // text, otherwise end at a complete word and mark the shortening.
    static WidgetHighlightText.Fit fit(String source,WidgetHighlightText.Measure m,int target,int floor,int room){
        WidgetHighlightText.Fit fit=WidgetHighlightText.one(source,m,target,floor,false,room);
        if(fit.shown==1||fit.text.isEmpty())return fit;
        String prefix=fit.text.endsWith("…")?fit.text.substring(0,fit.text.length()-1).trim():fit.text;
        int end=prefix.length();
        if(end<source.length()&&end>0&&Character.isLetterOrDigit(source.charAt(end-1))
            &&Character.isLetterOrDigit(source.charAt(end))){
            int space=prefix.lastIndexOf(' ');
            prefix=space>=0?prefix.substring(0,space).trim():"";
        }
        int sentence=-1;
        for(int i=0;i<prefix.length();i++)if(".!?;".indexOf(prefix.charAt(i))>=0)sentence=i+1;
        if(sentence>=prefix.length()*2/3&&sentence>=20)prefix=prefix.substring(0,sentence);
        String value=prefix.isEmpty()?"":prefix+"…";
        if(!value.isEmpty()&&!WidgetHighlightText.fits(m,value,fit.sp,false,room))return new WidgetHighlightText.Fit("",fit.sp,0,0,1);
        return new WidgetHighlightText.Fit(value,fit.sp,value.isEmpty()?0:m.lines(value,fit.sp,false),0,1);
    }

    private BibleQuoteLayout(){}
}
