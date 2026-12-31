package com.shlemko.upckpcalendar;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Fit complete rows first; never count invisible rows as displayed.
 * Text measurement is injected so layout selection can be tested without a launcher. */
final class WidgetHighlightText {
    interface Measure {
        int height(String text, int sp, boolean bold);
        int lines(String text, int sp, boolean bold);
    }
    static final class Fit {
        final String text;
        final int sp, lines, shown, total;
        Fit(String text,int sp,int lines,int shown,int total){
            this.text=text;this.sp=sp;this.lines=lines;this.shown=shown;this.total=total;
        }
    }
    static boolean fits(Measure measure,String text,int sp,boolean bold,int room){
        return !text.isEmpty()&&room>0&&measure.height(text,sp,bold)<=room;
    }
    static Fit one(String text,Measure measure,int target,int floor,boolean bold,int room){
        text=text.trim();
        if(text.isEmpty())return new Fit("",floor,0,0,0);
        target=Math.max(floor,target);
        for(int sp=target;sp>=floor;sp--)
            if(fits(measure,text,sp,bold,room))
                return new Fit(text,sp,measure.lines(text,sp,bold),1,1);
        // The very smallest supported cards may have only part of a row.
        // Truncate at a Unicode codepoint boundary, prefer a complete word,
        // and always show the ellipsis rather than clipping the last glyph.
        if(!fits(measure,"…",floor,bold,room))return new Fit("",floor,0,0,1);
        int count=text.codePointCount(0,text.length()),low=0,high=count;
        while(low<high){
            int mid=(low+high+1)/2,end=text.offsetByCodePoints(0,mid);
            if(fits(measure,text.substring(0,end).trim()+"…",floor,bold,room))low=mid;
            else high=mid-1;
        }
        int end=text.offsetByCodePoints(0,low);
        if(end<text.length()&&end>0&&!Character.isWhitespace(text.codePointAt(end))){
            int word=text.lastIndexOf(' ',end-1);
            if(word>=end*2/3)end=word;
        }
        String value=text.substring(0,end).trim()+"…";
        // Text wrapping may not be perfectly monotonic across every word-break.
        while(end>0&&!fits(measure,value,floor,bold,room)){
            end=text.offsetByCodePoints(end,-1);value=text.substring(0,end).trim()+"…";
        }
        return new Fit(value,floor,measure.lines(value,floor,bold),0,1);
    }
    static Fit rows(List<String> rows,Measure measure,int target,int floor,int room){
        List<String> clean=new ArrayList<>();
        for(String row:rows){
            String v=row.trim();
            if(!v.isEmpty()&&!clean.contains(v))clean.add(v);
        }
        int total=clean.size();
        if(total==0)return new Fit("",floor,0,0,0);
        Fit best=null;
        target=Math.max(target,floor);
        for(int sp=target;sp>=floor;sp--){
            String text="";
            for(int n=0;n<total;n++){
                String trial=text.isEmpty()?clean.get(n):text+"\n"+clean.get(n);
                if(!fits(measure,trial,sp,false,room))break;
                text=trial;
                int shown=n+1;
                // Keep the count only when it fits; visible rows remain unabridged.
                String counted=shown<total?text+"\n+"+(total-shown):text;
                if(!fits(measure,counted,sp,false,room))counted=shown<total?text+"  (+"+(total-shown)+")":text;
                if(!fits(measure,counted,sp,false,room))counted=text;
                Fit candidate=new Fit(counted,sp,measure.lines(counted,sp,false),shown,total);
                if(best==null||shown>best.shown||shown==best.shown&&sp>best.sp)best=candidate;
                if(shown==total)return candidate;
            }
        }
        if(best!=null)return best;
        Fit first=one(clean.get(0),measure,target,floor,false,room);
        return new Fit(first.text,first.sp,first.lines,first.shown,total);
    }

    static final class ThoughtFit {
        final Fit quote,source;
        ThoughtFit(Fit quote,Fit source){this.quote=quote;this.source=source;}
    }
    // Quote and citation are one measured visual group. Use regular
    // attribution type (smaller than the quotation), prioritise complete
    // text, then abbreviate only on genuinely constrained hosts.
    static ThoughtFit thought(Measure m,String source,String excerpt,int sourceSp,int quoteSp,
                              int sourceFloor,int quoteFloor,int room,int gap){
        source=source.trim();excerpt=excerpt.trim();
        Fit emptyQuote=new Fit("",quoteFloor,0,0,0);
        if(excerpt.isEmpty())return new ThoughtFit(emptyQuote,one(source,m,sourceSp,sourceFloor,false,room));
        if(source.isEmpty())return new ThoughtFit(BibleQuoteLayout.fit(excerpt,m,quoteSp,quoteFloor,room),new Fit("",sourceFloor,0,0,0));
        sourceSp=Math.max(sourceSp,sourceFloor);quoteSp=Math.max(quoteSp,quoteFloor);
        for(int q=quoteSp;q>=quoteFloor;q--){
            if(!fits(m,excerpt,q,false,room-gap))continue;
            for(int a=Math.max(sourceFloor,Math.min(sourceSp,q-2));a>=sourceFloor;a--){
                int h=m.height(excerpt,q,false);
                if(fits(m,source,a,false,room-gap-h))
                    return new ThoughtFit(new Fit(excerpt,q,m.lines(excerpt,q,false),1,1),
                        new Fit(source,a,m.lines(source,a,false),1,1));
            }
        }
        // Preserve the full attribution whenever one actual line of quote
        // can coexist. Prefer longer visible complete-word prefix, then type.
        ThoughtFit best=null;
        for(int a=sourceSp;a>=sourceFloor;a--){
            if(!fits(m,source,a,false,room-gap))continue;
            int spare=room-gap-m.height(source,a,false);
            Fit q=BibleQuoteLayout.fit(excerpt,m,quoteSp,quoteFloor,spare);
            if(q.text.isEmpty()||a>=q.sp)continue;
            Fit sf=new Fit(source,a,m.lines(source,a,false),1,1);
            if(best==null||q.text.length()>best.quote.text.length()||
                    q.text.length()==best.quote.text.length()&&q.sp>best.quote.sp)
                best=new ThoughtFit(q,sf);
        }
        if(best!=null)return best;
        int quoteLine=m.height("Aa",quoteFloor,false);
        int smallSource=Math.max(sourceFloor,Math.min(sourceSp,quoteFloor-1));
        Fit sf=one(source,m,smallSource,sourceFloor,false,Math.max(0,room-2*quoteLine-gap));
        if(sf.text.isEmpty())sf=one(source,m,smallSource,sourceFloor,false,Math.max(0,room-quoteLine-gap));
        Fit q=BibleQuoteLayout.fit(excerpt,m,quoteSp,quoteFloor,
            Math.max(0,room-m.height(sf.text,sf.sp,false)-(sf.text.isEmpty()?0:gap)));
        if(q.text.isEmpty()&&sf.text.isEmpty())sf=one(source,m,sourceSp,sourceFloor,false,room);
        return new ThoughtFit(q,sf);
    }

    private static final Pattern GOSPEL_REF=Pattern.compile(
        "(?<![\\p{L}])(?:Mt|Mk|Lk|Jn|Мф\\.|Мк\\.|Лк\\.|Ін\\.)\\s*\\d[\\d,:;–—\\-ab ]*");
    static String gospelRow(String row,String source,String gospelLabel){
        String value=row.startsWith(source+" · ")?row.substring(source.length()+3):row;
        Matcher m=GOSPEL_REF.matcher(value);
        if(!m.find())return value;
        String ref=m.group().trim();
        String before=value.substring(0,m.start()).replaceFirst("[\\s·:]+$","").trim();
        String after=value.substring(m.end()).replaceFirst("^[\\s·:]+","").trim();
        String label=before+(after.isEmpty()?"":(before.isEmpty()?"":" · ")+after);
        if(label.equals(gospelLabel))label="";
        if(label.endsWith(" · "+gospelLabel))label=label.substring(0,label.lastIndexOf(" · "));
        return ref+(label.isEmpty()?"":" · "+label);
    }
    static String days(int count,boolean en){
        if(en)return count+" "+(count==1?"day":"days");
        int mod100=count%100, mod10=count%10;
        return count+" "+(mod100>=11&&mod100<=14?"днів":mod10==1?"день":mod10>=2&&mod10<=4?"дні":"днів");
    }
    private WidgetHighlightText(){}
}
