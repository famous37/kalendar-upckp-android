package com.shlemko.upckpcalendar;

import java.util.ArrayList;
import java.util.List;
import android.content.Context;
import static com.shlemko.upckpcalendar.LiturgicalDetails.Sink.*;

/** Organises the existing edition by source. A role changes priorities, never the appointed readings. */
final class ServicePlan implements LiturgicalDetails.Sink {
    static final int PRIEST=0, READER=1, CHOIR=2;
    private static final int RULES=0, READINGS=1, PSALMS=2, CHANTS=3, COMMON=4;
    private static final int[][] PRIORITY={{RULES,READINGS,PSALMS,CHANTS,COMMON},
            {READINGS,PSALMS,RULES,COMMON,CHANTS},{CHANTS,COMMON,PSALMS,RULES,READINGS}};
    private static final String[][] ROLES={{"Священник","Дяк","Реґент"},{"Priest","Cantor","Choir director"}};
    private static final String[][] OFFICES={{"Увесь день","Вечірня","Утреня","Часи","Літургія","Особливості"},
            {"Whole day","Vespers","Matins","Hours","Divine Liturgy","Special orders"}};
    static String[] roles(boolean en){return ROLES[en?1:0].clone();}
    static String[] offices(boolean en){return OFFICES[en?1:0].clone();}
    static final class Part {
        final int type,office;
        final String title;
        final List<String> rows;
        Part(int type,int office,String title,List<String> rows){
            this.type=type;this.office=office;this.title=title;this.rows=rows;
        }
    }
    private final List<Part> sections=new ArrayList<>();
    private final boolean en;
    private String title;
    private int target;
    private Part active;
    private boolean done;
    ServicePlan(boolean en){this.en=en;title=en?"Rubrics":"Устав";}
    public void heading(String text){title=text;target=GENERAL;active=null;}
    // Keep this qualification attached when roles reorder the sections or an
    // office is opened on its own. The next heading resets it.
    @Override public void parishCondition(boolean english){
        title+=english?" · If appointed in the parish":" · Якщо призначено в парафії";
        active=null;
    }
    public void office(int n){if(n!=target)active=null;target=n;}
    public void finishServices(){done=true;}
    public void note(String text){
        if(!done)section(RULES,GENERAL,en?"Local practice":"Місцева практика",java.util.Collections.singletonList(text));
    }
    public void add(String line){
        if(done||line.isEmpty())return;
        if(active==null){
            active=new Part(target==GENERAL?RULES:READINGS,target,title,new ArrayList<>());
            sections.add(active);
        }
        active.rows.add(line);
    }
    private void section(int type,int office,String title,List<String> rows){
        if(!rows.isEmpty())sections.add(new Part(type,office,title,rows));
    }
    private void rankNotes(int j,CalendarStyle s){
        if(s==CalendarStyle.GREGORIAN)return;
        TypikonRules.MarkChapter mark=TypikonRules.markChapter(j,s);
        List<String> rank=new ArrayList<>();
        if(mark!=null)rank.add(mark.label(en));
        List<String> notes=ServiceRank.notes(j,s,en);
        if(!notes.isEmpty()){
            rank.addAll(notes);
            rank.add(en?"Menaion ranks · Typikon, chapter 47":"Ранґи служб Мінеї · Типікон, глава 47");
        }
        section(RULES,GENERAL,en?"Service rank and rubrics":"Ранґ служби та устав",rank);
    }
    private void hymns(int j,CalendarStyle s){
        if(s==CalendarStyle.GREGORIAN){
            section(PSALMS,GENERAL,en?"Psalter · ordinary rule for the day":"Псалтир · рядовий устав дня",PsalterCycle.notes(j,s,en));
            return;
        }
        if(CalendarMath.supported(j-1))section(CHANTS,VESPERS,en?"Vespers on the preceding evening":"Вечірня напередодні",LiturgyChants.eveningNotes(j-1,s,en));
        List<String> eve=new ArrayList<>(),morning=new ArrayList<>(),liturgy=new ArrayList<>();
        List<String> shared=HymnCycle.ordinaryHymnNotes(j,s,en,eve,morning,liturgy);
        HymnCycle.appendFestalMagnification(morning,j,s,en);
        morning.addAll(KatavasiaCycle.notes(j,s,en));
        HymnCycle.appendFestalZadostoynik(liturgy,j,s,en);
        liturgy.addAll(LiturgyChants.notes(j,s,en));
        section(CHANTS,VESPERS,en?"Vespers on the eve · Octoechos":"Вечірня напередодні · Октоїх",eve);
        section(CHANTS,MATINS,en?"Matins · hymns":"Утреня · піснеспіви",morning);
        section(CHANTS,LITURGY,en?"Divine Liturgy · chants":"Літургія · піснеспіви",liturgy);
        section(COMMON,GENERAL,en?"Hymns of the day":"Піснеспіви дня",shared);
        section(COMMON,GENERAL,en?"Menaion · proper hymns":"Мінея · окремі піснеспіви",MenaionHymns.serviceNotes(j,s,en));
        section(COMMON,GENERAL,en?"Common Menaion":"Загальна Мінея",CommonMenaion.notes(j,s,en));
        section(PSALMS,GENERAL,en?"Psalter · ordinary rule for the day":"Псалтир · рядовий устав дня",PsalterCycle.notes(j,s,en));
    }
    List<Part> select(int role,int office){
        if(role<0||role>CHOIR||office<GENERAL||office>OTHER)throw new IllegalArgumentException();
        List<Part> result=new ArrayList<>();
        for(int type:PRIORITY[role])for(Part part:sections){
            if(part.type!=type)continue;
            if(office==GENERAL||part.office==office||part.type==RULES||
                    (office!=OTHER&&part.type==COMMON)||(office<=HOURS&&part.type==PSALMS))
                result.add(part);
        }
        return result;
    }
    static ServicePlan daily(Context c,ChurchDate d){
        ServicePlan result=new ServicePlan("en".equals(d.locale.getLanguage()));
        LiturgicalDetails.collect(c,d,result);
        result.rankNotes(d.jdn,d.calendarStyle);
        return result;
    }
    // Reference for edition comparisons. The day view never builds chant sections.
    static ServicePlan forDay(Context c,ChurchDate d){
        ServicePlan result=daily(c,d);
        result.hymns(d.jdn,d.calendarStyle);
        return result;
    }
}
