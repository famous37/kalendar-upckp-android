package com.shlemko.upckpcalendar;

import java.util.List;
import java.util.ArrayList;
import android.content.Context;

/** Public text only. Keep home-screen summaries independent of the prayer list. */
final class Highlights {
    // Some festal readings have a service name or number instead of a Gospel label.
    static boolean gospelLine(String line){
        int split=line.lastIndexOf(": ");
        String part=split<0?line:line.substring(split+2);
        int dot=part.indexOf(". ");
        if(dot>0&&dot<3&&Character.isDigit(part.charAt(0))&&(dot==1||Character.isDigit(part.charAt(1))))
            part=part.substring(dot+2);
        for(String book:new String[]{"Mt ","Mk ","Lk ","Jn ","Мф. ","Мк. ","Лк. ","Ін. "})
            if(part.startsWith(book)&&part.length()>book.length()&&Character.isDigit(part.charAt(book.length()))
                &&part.indexOf(':',book.length()+1)>book.length())return true;
        return false;
    }
    static boolean ordinaryMatins(String line){
        if(!(line.startsWith("Resurrection Matins Gospel (ordinary cycle): ")||
                line.startsWith("Воскресне Євангеліє утрені (рядовий цикл): ")))return false;
        int sep=line.indexOf(" · ");
        return sep>0&&gospelLine(line.substring(sep+3));
    }
    /** Order by service, not by a translated "Gospel:" prefix. A water blessing
     * also uses that prefix, while some Sunday readings are bare references. */
    static final class Gospels implements LiturgicalDetails.Sink {
        private final boolean en;
        private final List<String> liturgy=new ArrayList<>(),services=new ArrayList<>(),
                special=new ArrayList<>(),ordinary=new ArrayList<>();
        private String title="",context="";
        private int office=GENERAL;
        private boolean done;
        Gospels(boolean en){this.en=en;}
        public void heading(String label){title=label;context="";office=GENERAL;}
        public void office(int target){office=target;}
        public void cue(String line,String label){context=label;}
        public void finishServices(){done=true;}
        public void add(String line){
            if(done)return;
            if(ordinaryMatins(line)){
                ordinary.add(line);
                return;
            }
            if(line.startsWith(en?"The Gregorian Paschalion is not verified":"Григоріанська пасхалія не звірена")){
                if(!ordinary.isEmpty())ordinary.add(line);
                return;
            }
            if(!gospelLine(line))return;
            String prefix=context;
            if(prefix.isEmpty()){
                if(office==OTHER&&line.startsWith(en?"Gospel: ":"Євангеліє: "))prefix=title;
                else if(!line.contains(": "))
                    prefix=office==MATINS?(en?"Matins":"Утреня"):title;
            }
            String text=prefix.isEmpty()?line:prefix+" · "+line;
            List<String> target=office==LITURGY?liturgy:office==OTHER?special:services;
            if(!target.contains(text))target.add(text);
        }
        List<String> rows(){
            List<String> result=new ArrayList<>(liturgy);
            result.addAll(services);
            result.addAll(special);
            if(result.isEmpty())result.addAll(ordinary);
            if(result.isEmpty())result.add(en?"See readings and rubrics for this day":"Див. читання та устав дня");
            return result;
        }
    }
    static List<String> rows(Context c,CalendarData data,ChurchDate d,int kind){
        boolean en="en".equals(d.locale.getLanguage());
        List<String> out=new ArrayList<>();
        int j=d.jdn;CalendarStyle style=d.calendarStyle;
        if(kind==1){
            int left=style.pascha(d.civil[0])==j?0:SundayCycle.nextPascha(j,style)-j;
            out.add(left==0?(en?"Pascha today":"Сьогодні Пасха"):
                    (en?"Days until Pascha · ":"Днів до Пасхи · ")+left);
            if(left>0&&CalendarMath.supported(j+left))out.add(ChurchDate.full(CalendarMath.fromJulianDayGregorian(j+left),d.locale));
        }else if(kind==2){
            String[] week=en?new String[]{"Mon","Tue","Wed","Thu","Fri","Sat","Sun"}:new String[]{"Пн","Вт","Ср","Чт","Пт","Сб","Нд"};
            for(int i=j;i<j+7&&CalendarMath.supported(i);i++){
                ChurchDate next=new ChurchDate(i,style,d.locale);
                String value=next.fasting();
                if(value.equals(LiturgicalCalendar.NO_FAST_MARK)||value.startsWith("Суцільн")||value.startsWith("Святки"))continue;
                out.add(week[Math.floorMod(i,7)]+" "+next.civil[2]+" · "+(en?LiturgicalDetails.fastEnglish(value):value));
            }
            if(out.isEmpty())out.add(en?"No fast marked for the next seven days":"На найближчі сім днів посту не зазначено");
        }else if(kind==3){
            for(int n=j+1;n<=j+366&&out.size()<4&&CalendarMath.supported(n);n++){
                ChurchDate next=new ChurchDate(n,style,d.locale);
                if(!DayAppearance.great(next))continue;
                String title=CommemorationUi.movingGreat(next)?CommemorationUi.movingTitle(next):"";
                if(CommemorationUi.fixedGreat(next)){
                    String fixed=DayAppearance.title(next.record(data).feast,d.locale);
                    if(!fixed.isEmpty()&&!fixed.equals(title))title+=title.isEmpty()?fixed:" · "+fixed;
                }
                if(title.isEmpty())continue;
                out.add(ChurchDate.format(next.civil,d.locale)+" · "+title);
            }
        }else if(kind==4){
            Gospels gospels=new Gospels(en);
            LiturgicalDetails.collect(c,d,gospels);
            return gospels.rows();
        }
        return out;
    }
    private Highlights(){}
}
