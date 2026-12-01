package com.shlemko.upckpcalendar;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
final class ReleaseVersion implements Comparable<ReleaseVersion> {
    private static final Pattern P=Pattern.compile("^[vV]?(\\d+)\\.(\\d+)\\.(\\d+)(?:-(alpha|beta|rc)(?:[.-]?(\\d+))?)?(?:\\+[A-Za-z0-9.-]+)?$");
    final int major,minor,patch,stage,number;
    private ReleaseVersion(int a,int b,int c,int s,int n){major=a;minor=b;patch=c;stage=s;number=n;}
    static ReleaseVersion parse(String value) {
        if(value==null)return null;
        String normalized=value.trim();
        // The migration release preserves the original beta version but uses a permanent key.
        if(normalized.endsWith("-signed"))normalized=normalized.substring(0,normalized.length()-7);
        Matcher m=P.matcher(normalized);
        if(!m.matches())return null;
        try{
            String s=m.group(4);
            return new ReleaseVersion(Integer.parseInt(m.group(1)),Integer.parseInt(m.group(2)),Integer.parseInt(m.group(3)),
                s==null?3:s.equals("rc")?2:s.equals("beta")?1:0,m.group(5)==null?0:Integer.parseInt(m.group(5)));
        }catch(NumberFormatException e){return null;}
    }
    public int compareTo(ReleaseVersion v) {
        int c=Integer.compare(major,v.major);if(c!=0)return c;
        c=Integer.compare(minor,v.minor);if(c!=0)return c;
        c=Integer.compare(patch,v.patch);if(c!=0)return c;
        c=Integer.compare(stage,v.stage);if(c!=0)return c;
        return Integer.compare(number,v.number);
    }
}
