package com.shlemko.upckpcalendar;

import java.util.ArrayList;
import java.util.List;

/** Liturgical Apostol: LXX psalm numbering including superscriptions.
 * References identify the exact verses; these are not a new biblical translation.
 * The ordinary cycles are not a substitute for unresolved festal combinations.
 */
final class LiturgyChants {
    private LiturgyChants(){}
    static final class Entry {
        final int pTone,aTone;
        final String p,verse,a,communion;
        Entry(int pt,String p,String v,int at,String a,String c){
            this.pTone=pt;this.p=p;this.verse=v;this.aTone=at;this.a=a;this.communion=c;
        }
    }
    private static Entry e(int pt,String p,String v,int at,String a,String c){return new Entry(pt,p,v,at,a,c);}
    private static final Entry[] SUNDAY={
        e(1,"Ps 32:22","Ps 32:1",1,"Ps 17:48,51","Ps 148:1"),
        e(2,"Ps 117:14","Ps 117:18",2,"Ps 19:2,10","Ps 148:1"),
        e(3,"Ps 46:7","Ps 46:2",3,"Ps 30:2-3","Ps 148:1"),
        e(4,"Ps 103:24","Ps 103:1",4,"Ps 44:5,8","Ps 148:1"),
        e(5,"Ps 11:8","Ps 11:2",5,"Ps 88:2-3","Ps 148:1"),
        e(6,"Ps 27:9","Ps 27:1",6,"Ps 90:1-2","Ps 148:1"),
        e(7,"Ps 28:11","Ps 28:1",7,"Ps 91:2-3","Ps 148:1"),
        e(8,"Ps 75:12","Ps 75:2",8,"Ps 94:1-2","Ps 148:1")
    };
    private static final Entry[] WEEKDAY={
        e(4,"Ps 103:4","Ps 103:1",5,"Ps 148:2,5","Ps 103:4"),
        e(7,"Ps 63:11","Ps 63:2",4,"Ps 91:13-14","Ps 111:6"),
        e(3,"Lk 1:46-47","Lk 1:48",8,"Ps 44:11,13","Ps 115:4"),
        e(8,"Ps 18:5","Ps 18:2",1,"Ps 88:6,8","Ps 18:5"),
        e(7,"Ps 98:5","Ps 98:1",1,"Ps 73:2,12","Ps 73:12"),
        e(8,"Ps 31:11","Ps 31:1",4,"Ps 33:18,20","Ps 32:1")
    };
    private static final Entry PASCHA=e(8,"Ps 117:24","Ps 117:1",4,"Ps 101:14,20","");
    private static final Entry LAZARUS=e(3,"Ps 26:1","Ps 26:1",5,"Ps 92:1","Ps 8:3");
    private static final Entry PALMS=e(4,"Ps 117:26-27","Ps 117:1",1,"Ps 97:1,3","Ps 117:26");
    private static final Entry ASCENSION=e(7,"Ps 107:6","Ps 107:2",2,"Ps 46:6,2","Ps 46:6");
    private static final Entry NATIVITY=e(8,"Ps 65:4","Ps 65:1-2",1,"Ps 18:2-3","Ps 110:9");
    private static final Entry THEOPHANY=e(4,"Ps 117:26-27","Ps 117:1",4,"Ps 28:1,3","Tit 2:11");
    private static final Entry TRANSFIGURATION=e(4,"Ps 91:6","Ps 91:2",8,"Ps 88:12-13","Ps 88:16");
    private static final Entry CROSS=e(7,"Ps 98:5","Ps 98:1",1,"Ps 73:2,12","Ps 4:7");
    private static final Entry[] BRIGHT={
        PASCHA,
        e(8,"Ps 18:5","Ps 18:2",1,"Ps 88:6,8",""),
        e(3,"Lk 1:46-47","Lk 1:48",8,"Ps 131:8,11",""),
        e(6,"Ps 44:18","Ps 44:11",3,"Lk 1:46-48",""),
        e(3,"Ps 46:7","Ps 46:2",4,"Ps 44:5,8",""),
        e(8,"Ps 18:5","Ps 18:2",1,"Ps 88:6,8",""),
        e(3,"Ps 26:1","Ps 26:1",5,"Ps 92:1","")
    };
    private static final Entry PENTECOST=e(8,"Ps 18:5","Ps 18:2",1,"Ps 32:6,13","Ps 142:10");
    private static final Entry HOLY_SPIRIT=e(6,"Ps 27:9","Ps 27:1",2,"Ps 50:3,13","Ps 142:10");
    private static final Entry MIDFEAST=e(3,"Ps 146:5","Ps 146:1",1,"Ps 73:2,12","Jn 6:56");
    private static final Entry FATHERS=e(4,"Dan 3:26","Dan 3:27",1,"Ps 49:1,5","Ps 148:1; Ps 32:1");
    private static final Entry ALL_SAINTS=e(8,"Ps 75:12","Ps 75:2",4,"Ps 33:18,20","Ps 148:1; Ps 32:1");
    private static final Entry THOMAS=e(3,"Ps 146:5","Ps 146:1",8,"Ps 94:1,3","Ps 147:1");
    private static final Entry MYRRHBEARERS=e(6,"Ps 27:9","Ps 27:1",8,"Ps 84:2,11","Ps 148:1");
    private static final Entry PARALYTIC=e(1,"Ps 32:22","Ps 32:1",5,"Ps 88:2-3","Ps 148:1");
    private static final Entry SAMARITAN=e(3,"Ps 46:7","Ps 46:2",4,"Ps 44:5,8","Ps 148:1");
    private static final Entry BLIND=e(8,"Ps 75:12","Ps 75:2",8,"Ps 118:132-133","Ps 148:1");
    private static final Entry LENT_CROSS=e(6,"Ps 27:9","Ps 27:1",8,"Ps 73:2,12","Ps 4:7");
    private static final Entry MEMORIAL=e(6,"Ps 24:13","Ps 24:1",4,"Ps 64:5; Ps 44:18","Ps 64:5");
    private static final Entry THEODORE=e(7,"Ps 63:11","Ps 63:2",4,"Ps 91:13-14","Ps 111:6");
    private static final Entry AKATHIST=e(3,"Lk 1:46-47","Lk 1:48",8,"Ps 131:8,1","Ps 115:4");
    static Entry sunday(int tone){return tone>=1&&tone<=8?SUNDAY[tone-1]:null;}
    static Entry weekday(int w){return w>=0&&w<6?WEEKDAY[w]:null;}
    static Entry proper(int j,CalendarStyle s){
        if(s==CalendarStyle.GREGORIAN)return null;
        int d=LectionaryCycle.deltaToUpcoming(j,s),elapsed=LectionaryCycle.elapsed(j,s);
        int k=LectionaryCycle.fixedKey(j,s);
        // Do not choose a single ordinary or festal set for unresolved Annunciation collisions.
        if(k==325||AnnunciationHolyWeek.of(j,s)!=null||AnnunciationPaschal.of(j,s)!=null||AnnunciationCycle.bright(j,s))return null;
        if(elapsed>=0&&elapsed<=6)return BRIGHT[elapsed];
        if(elapsed==7)return THOMAS;
        if(elapsed==14)return MYRRHBEARERS;
        if(elapsed==21)return PARALYTIC;
        if(elapsed==28)return SAMARITAN;
        if(elapsed==35)return BLIND;
        if(elapsed==24||elapsed==31)return MIDFEAST;
        if(elapsed==42)return FATHERS;
        if(elapsed==56)return ALL_SAINTS;
        if(d==-28)return LENT_CROSS;
        // A fixed saint or feast may supersede the memorial Saturday.
        if(FixedLectionary.readings(j,s).isEmpty()){
            if(d==-57||elapsed==48)return MEMORIAL;
            if(d==-36||d==-29||d==-22)return WEEKDAY[5];
            if(d==-43)return THEODORE;
            if(d==-15)return AKATHIST;
        }
        if(elapsed==38)return PASCHA;
        if(elapsed==49)return PENTECOST;
        if(elapsed==50)return HOLY_SPIRIT;
        if(d==-8)return LAZARUS;
        if(d==-7)return PALMS;
        if(elapsed==39)return ASCENSION;
        switch(k){case 1225:return NATIVITY;case 106:return THEOPHANY;case 806:return TRANSFIGURATION;case 914:return CROSS;default:return null;}
    }
    static Entry ordinary(int j,CalendarStyle s){
        if(s==CalendarStyle.GREGORIAN||proper(j,s)!=null||LectionaryCycle.noLiturgyRoyalHours(j,s))return null;
        int d=LectionaryCycle.deltaToUpcoming(j,s),elapsed=LectionaryCycle.elapsed(j,s),w=Math.floorMod(j,7);
        if(elapsed<57||d>=-70||LectionaryCycle.replacesOrdinaryLiturgy(j,s))return null;
        if(LectionaryCycle.fixedKey(j,s)==105||LectionaryCycle.fixedKey(j,s)==1224)return null;
        if(LectionaryCycle.apostleIndex(j,s)<0||!LectionaryCycle.validOrdinary(LectionaryCycle.apostleIndex(j,s))||
            !LectionaryCycle.validOrdinary(LectionaryCycle.gospelIndex(j,s)))return null;
        if(!LectionaryCycle.festalWeekends(j,s).isEmpty()||!FixedLectionary.readings(j,s).isEmpty()||
            !FixedLectionary.supplementary(j,s).isEmpty())return null;
        return w==6?sunday(SundayCycle.tone(j,s)):weekday(w);
    }
    static final class Evening {
        final int tone;final String p,verses;final boolean great;
        Evening(int t,String p,String v,boolean g){tone=t;this.p=p;verses=v;great=g;}
    }
    private static Evening v(int t,String p,String verses,boolean great){return new Evening(t,p,verses,great);}
    // Indexed by CIVIL evening (Monday=0). Saturday is Sunday vigil.
    private static final Evening[] VESPERS={
        v(4,"Ps 4:4","Ps 4:2",false),
        v(1,"Ps 22:6","Ps 22:1-2",false),
        v(5,"Ps 53:3","Ps 53:4",false),
        v(6,"Ps 120:2","Ps 120:1",false),
        v(7,"Ps 58:10-11","Ps 58:2",false),
        v(6,"Ps 92:1","Ps 92:1,5",true),
        v(8,"Ps 133:1","Ps 133:1",false)
    };
    private static final Evening WONDERS=v(7,"Ps 76:14-15","Ps 76:15,11-12",true);
    private static final Evening HEAVEN=v(7,"Ps 113:11","Ps 113:1,3,5",true);
    private static final Evening HIDE_NOT=v(8,"Ps 68:18-19","Ps 68:30,33",true);
    private static final Evening INHERITANCE=v(8,"Ps 60:6","Ps 60:3,5,9",true);
    private static final Evening[] BRIGHT_EVENINGS={
        WONDERS,HEAVEN,v(8,"Ps 76:2","Ps 76:3,11,14",true),
        v(7,"Ps 54:2","Ps 54:3-4,17-18",true),
        v(7,"Ps 17:2-3","Ps 17:3-4,7",true),INHERITANCE
    };
    static Evening evening(int j,CalendarStyle s){
        if(s==CalendarStyle.GREGORIAN)return null;
        int w=Math.floorMod(j,7),d=LectionaryCycle.deltaToUpcoming(j,s),elapsed=LectionaryCycle.elapsed(j,s);
        int k=LectionaryCycle.fixedKey(j,s),next=LectionaryCycle.fixedKey(j+1,s);
        if(k==325||next==325)return null; // Annunciation has its own special chapters
        if(elapsed>=0&&elapsed<6)return BRIGHT_EVENINGS[elapsed];
        if(elapsed==7||elapsed==49)return WONDERS;
        if(w==4&&LectionaryCycle.fixedLordFeast(j+1,s))
            return next==1225?WONDERS:HEAVEN;
        if(w==5&&LectionaryCycle.fixedLordFeast(j,s))return VESPERS[w];
        if(k==1225)return WONDERS;
        if(k==106||k==806||k==914||elapsed==39)return HEAVEN;
        if(w==6&&d>=-49&&d<=-14)
            return ((d+49)/7)%2==0?HIDE_NOT:INHERITANCE;
        // No ordinary prokeimenon is substituted for the variable paroeimia
        // prokeimena on weekdays of Lent or the special Holy Week offices.
        if(d>=-7&&d<=-1||d>=-48&&d<=-8&&w<5)return null;
        if(d==-53||d==-51)return null;
        return VESPERS[w];
    }
    static List<String> eveningNotes(int j,CalendarStyle s,boolean en){
        List<String> out=new ArrayList<>();
        Evening item=evening(j,s);
        if(item==null)return out;
        out.add((item.great?(en?"Great prokeimenon":"Великий прокимен"):(en?"Prokeimenon":"Прокимен"))+
            (en?" · tone ":" · глас ")+item.tone+": "+ref(item.p,en));
        out.add((en?"Verses: ":"Стихи: ")+ref(item.verses,en));
        return out;
    }
    private static String ref(String s,boolean en){
        if(s.startsWith("Ps "))return (en?s:s.replace("Ps ","Пс. ")).replace('-', '–');
        return LectionaryCycle.localize(s,en);
    }
    static List<String> notes(int j,CalendarStyle s,boolean en){
        List<String> out=new ArrayList<>();
        if(s==CalendarStyle.GREGORIAN||LectionaryCycle.noLiturgyRoyalHours(j,s))return out;
        Entry chants=proper(j,s);
        boolean festal=chants!=null;
        if(chants==null)chants=ordinary(j,s);
        if(chants!=null){
            String tone=en?" · tone ":" · глас ";
            out.add((en?"Prokeimenon":"Прокимен")+tone+chants.pTone+": "+ref(chants.p,en));
            out.add((en?"Verse: ":"Стих: ")+ref(chants.verse,en));
            out.add((en?"Alleluia":"Алилуарій")+tone+chants.aTone+": "+ref(chants.a,en));

            if(chants==ALL_SAINTS)out.add((en?"Saints · additional prokeimenon · tone 4: ":"Святим · додатковий прокимен · глас 4: ")+ref("Ps 67:36",en));
            if(chants==LENT_CROSS)out.add((en?"Sunday communion hymn: ":"Воскресний причасний: ")+ref("Ps 148:1",en));
            int d=LectionaryCycle.deltaToUpcoming(j,s);
            if(chants==WEEKDAY[5]&&(d==-36||d==-29||d==-22)){
                out.add((en?"For the departed · prokeimenon · tone 6: ":"Заупокійний прокимен · глас 6: ")+ref(MEMORIAL.p,en));
                out.add((en?"For the departed · Alleluia verse: ":"Заупокійний стих алилуарія: ")+ref(MEMORIAL.a,en));
                out.add((en?"For the departed · communion hymn: ":"Заупокійний причасний: ")+ref(MEMORIAL.communion,en));
            }
            int elapsed=LectionaryCycle.elapsed(j,s);
            if(festal&&(elapsed>=0&&elapsed<=6||elapsed==14||elapsed==21||elapsed==28||elapsed==35||elapsed==38))
                out.add(en?"Communion hymn: Receive the Body of Christ; taste the fountain of immortality.":"Причасний: Тіло Христове прийміть, джерела безсмертя скуштуйте.");
            if(!chants.communion.isEmpty())out.add((en?"Communion hymn: ":"Причасний: ")+ref(chants.communion,en));
        }else if(LectionaryCycle.seasonalLiturgy(j,s)==LectionaryCycle.SeasonalLiturgy.PRESANCTIFIED&&
            TypikonRules.annunciationLiturgy(j,s)==null&&FixedLectionary.readings(j,s).isEmpty()){
            out.add((en?"Communion hymn: ":"Причасний: ")+ref("Ps 33:9",en));
        }
        return out;
    }
}
