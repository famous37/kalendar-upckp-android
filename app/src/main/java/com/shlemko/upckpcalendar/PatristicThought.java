package com.shlemko.upckpcalendar;

import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** A small, source-verified bilingual daily selection, independent of the
 * optional full commentary reader. Selection never depends on UI language. */
final class PatristicThought {
    private PatristicThought(){}
    private static final String SHARE_LICENSE="https://creativecommons.org/licenses/by-sa/4.0/";
    private static final String PUBLIC_REGISTER="https://github.com/famous37/kalendar-upckp-android/blob/dev/calendar-next/audit/daily-thoughts-provenance.json";

    /** Licence metadata is for the exported quotation only, never reader,
     * day card, launcher widget, or spoken content descriptions. */
    static final class ShareAttribution {
        final String kind,edition,url;
        ShareAttribution(String kind,String edition,String url){
            this.kind=kind;this.edition=edition;this.url=url;
            boolean publicSource="project".equals(kind)&&PUBLIC_REGISTER.equals(url)
                ||"perseus".equals(kind)&&url.startsWith("https://beta.perseus.tufts.edu/")
                ||"ogl".equals(kind)&&url.startsWith("https://github.com/OpenGreekAndLatin/First1KGreek/");
            if(!publicSource||edition.trim().isEmpty()||edition.contains("corpus/edition-")
                    ||edition.contains("http://")||edition.contains("https://")||Pattern.compile("\\s").matcher(url).find())
                throw new IllegalArgumentException("Invalid quotation share attribution");
        }
        String citation(String id,boolean en){
            boolean project="project".equals(kind);
            String credit=project?(en?"Bibliotheca Patrum (Vasyl Shlemko); Open Greek and Latin":
                "Патрологія — Bibliotheca Patrum (Василь Шлемко); Open Greek and Latin"):
                "perseus".equals(kind)?"Perseus Digital Library / First1KGreek":"Open Greek and Latin / First1KGreek";
            String changes=project?(en?"Selected excerpt; new English rendering.":"Вибір уривка з перекладу."):
                en?"Selected excerpt; new English translation.":"Вибір уривка; новий український переклад.";
            return (en?"Source: ":"Джерело: ")+credit+" · "+edition+"\n"+url+
                (project?"\n"+(en?"Quotation ID: ":"Ідентифікатор цитати: ")+id:"")+
                "\n"+changes+"\nCC BY-SA 4.0: "+SHARE_LICENSE;
        }
    }
    static final class Quote {
        final String id,authorUk,authorEn,workUk,workEn,uk,en,periodUk,periodEn;
        final Set<String> tags;
        final ShareAttribution shareAttribution;
        Quote(String id,String authorUk,String authorEn,String workUk,String workEn,String uk,String en,Collection<String> tags){
            this(id,authorUk,authorEn,workUk,workEn,uk,en,tags,"","");
        }
        Quote(String id,String authorUk,String authorEn,String workUk,String workEn,String uk,String en,
                Collection<String> tags,String periodUk,String periodEn){
            this(id,authorUk,authorEn,workUk,workEn,uk,en,tags,periodUk,periodEn,null);
        }
        Quote(String id,String authorUk,String authorEn,String workUk,String workEn,String uk,String en,
                Collection<String> tags,String periodUk,String periodEn,ShareAttribution shareAttribution){
            this.id=id;this.authorUk=authorUk;this.authorEn=authorEn;this.workUk=workUk;this.workEn=workEn;this.uk=uk;this.en=en;
            this.periodUk=periodUk;this.periodEn=periodEn;this.shareAttribution=shareAttribution;
            this.tags=Collections.unmodifiableSet(new LinkedHashSet<>(tags));
        }
        String text(boolean english){return english?en:uk;}
        String author(boolean english){return english?authorEn:authorUk;}
        String period(boolean english){return english?periodEn:periodUk;}
        String attribution(boolean english){
            String period=period(english);return author(english)+(period.isEmpty()?"":" ("+period+")");
        }
        String work(boolean english){return english?workEn:workUk;}
        String citation(boolean english){return attribution(english)+"\n("+work(english)+")";}
        String displayText(boolean english){return text(english)+"\n\n"+citation(english);}
        String shareText(boolean english){return displayText(english)+(shareAttribution==null?"":"\n\n"+shareAttribution.citation(id,english));}
    }
    private static volatile List<Quote> cached;
    static List<Quote> parse(String raw)throws Exception{
        JSONObject collection=new JSONObject(raw);
        JSONArray rows=collection.getJSONArray("quotes");
        JSONObject periods=collection.getJSONObject("authorPeriods");
        JSONObject shares=collection.getJSONObject("shareAttributions");
        int expected=collection.getInt("shareAttributionCount");
        if(collection.getInt("version")!=1||expected!=167||expected!=shares.length()||expected>rows.length())
            throw new IllegalArgumentException("Incomplete quotation share attributions");
        Map<String,ShareAttribution> attributions=new HashMap<>();
        for(Iterator<String> it=shares.keys();it.hasNext();){
            String id=it.next();JSONObject a=shares.getJSONObject(id);
            attributions.put(id,new ShareAttribution(a.getString("kind"),a.getString("edition"),a.getString("url")));
        }
        List<Quote> out=new ArrayList<>();Set<String> ids=new HashSet<>();
        for(int i=0;i<rows.length();i++){
            JSONObject r=rows.getJSONObject(i);
            String[] values=new String[7];String[] fields={"id","authorUk","authorEn","workUk","workEn","uk","en"};
            for(int n=0;n<fields.length;n++){
                values[n]=r.getString(fields[n]).trim();
                if(values[n].isEmpty()||values[n].contains("http://")||values[n].contains("https://"))
                    throw new IllegalArgumentException("Invalid quote field "+fields[n]);
            }
            if(!ids.add(values[0]))throw new IllegalArgumentException("Duplicate quote "+values[0]);
            JSONArray labels=r.getJSONArray("tags");Set<String> tags=new LinkedHashSet<>();
            for(int n=0;n<labels.length();n++)tags.add(labels.getString(n));
            if(tags.isEmpty())throw new IllegalArgumentException("Missing quote tags");
            JSONArray chronology=periods.getJSONArray(values[2]);
            String periodUk=chronology.getString(0).trim(),periodEn=chronology.getString(1).trim();
            if(periodUk.isEmpty()||periodEn.isEmpty()||periodUk.contains("http")||periodEn.contains("http"))
                throw new IllegalArgumentException("Missing author chronology");
            out.add(new Quote(values[0],values[1],values[2],values[3],values[4],values[5],values[6],tags,periodUk,periodEn,
                attributions.remove(values[0])));
        }
        if(!attributions.isEmpty())throw new IllegalArgumentException("Unknown quotation attribution");
        return Collections.unmodifiableList(out);
    }
    private static synchronized List<Quote> load(Context c){
        if(cached!=null)return cached;
        try{
            cached=parse(Artwork.assetText(c,"daily-thoughts.json").trim());return cached;
        }catch(Exception absent){return Collections.emptyList();}
    }
    private static void weight(Map<String,Integer> weights,int score,String... tags){
        for(String tag:tags)weights.merge(tag,score,Math::max);
    }
    // Canonical English Gospel label; both renderers use the same shared
    // Highlights.Gospels ordering (Liturgy first, then other services).
    private static final Pattern GOSPEL=Pattern.compile("\\b(Mt|Mk|Lk|Jn)\\s+(\\d+):");
    private static void gospelThemes(Map<String,Integer> weights,String first){
        Matcher m=GOSPEL.matcher(first==null?"":first);
        if(!m.find())return;
        int c;try{c=Integer.parseInt(m.group(2));}catch(NumberFormatException invalid){return;}
        switch(m.group(1)){
        case "Mt":
            if(c<=2)weight(weights,65,"incarnation","nativity");
            else if(c<=4)weight(weights,65,"repentance","theophany","discipleship");
            else if(c==5)weight(weights,65,"humility","love","mercy");
            else if(c==6)weight(weights,65,"prayer","fasting","charity");
            else if(c==7)weight(weights,65,"mercy","faith","discipleship");
            else if(c<=9)weight(weights,65,"faith","mercy");
            else if(c==10)weight(weights,65,"discipleship","martyrdom");
            else if(c<=13)weight(weights,65,"faith","repentance","scripture");
            else if(c==14||c==15)weight(weights,65,"faith","charity");
            else if(c==16)weight(weights,65,"faith","cross");
            else if(c==17)weight(weights,65,"transfiguration","faith");
            else if(c==18)weight(weights,65,"humility","love","mercy");
            else if(c<=23)weight(weights,65,"humility","discipleship","repentance");
            else if(c==24)weight(weights,65,"hope","patience");
            else if(c==25)weight(weights,65,"charity","mercy","hope");
            else if(c==26)weight(weights,65,"eucharist","prayer","cross");
            else if(c==27)weight(weights,65,"cross","martyrdom");
            else weight(weights,65,"resurrection","discipleship");break;
        case "Mk":
            if(c<=2)weight(weights,65,"repentance","faith");
            else if(c<=5)weight(weights,65,"faith","mercy");
            else if(c==6)weight(weights,65,"discipleship","charity");
            else if(c<=10)weight(weights,65,"faith","humility","discipleship");
            else if(c<=13)weight(weights,65,"prayer","hope","repentance");
            else if(c<=15)weight(weights,65,"cross","eucharist");
            else weight(weights,65,"resurrection");break;
        case "Lk":
            if(c<=2)weight(weights,65,"incarnation","nativity","theotokos");
            else if(c<=4)weight(weights,65,"repentance","theophany");
            else if(c<=9)weight(weights,65,"faith","mercy","discipleship");
            else if(c==10)weight(weights,65,"charity","love","discipleship");
            else if(c==11)weight(weights,65,"prayer","faith");
            else if(c<=14)weight(weights,65,"humility","charity","patience");
            else if(c==15)weight(weights,65,"repentance","mercy");
            else if(c==16)weight(weights,65,"charity","mercy");
            else if(c==17)weight(weights,65,"faith","humility");
            else if(c==18)weight(weights,65,"prayer","humility");
            else if(c==19)weight(weights,65,"repentance","charity");
            else if(c<=21)weight(weights,65,"faith","patience");
            else if(c==22)weight(weights,65,"eucharist","prayer","cross");
            else if(c==23)weight(weights,65,"cross","mercy");
            else weight(weights,65,"resurrection","scripture");break;
        case "Jn":
            if(c==1)weight(weights,65,"incarnation","scripture","theophany");
            else if(c==2||c==3)weight(weights,65,"faith","theophany");
            else if(c==4)weight(weights,65,"prayer","faith");
            else if(c==5)weight(weights,65,"faith","mercy");
            else if(c==6)weight(weights,65,"eucharist","faith");
            else if(c<=10)weight(weights,65,"faith","scripture","discipleship");
            else if(c==11)weight(weights,65,"resurrection","hope");
            else if(c==12)weight(weights,65,"cross","discipleship");
            else if(c<=17)weight(weights,65,"love","peace","pentecost","prayer");
            else if(c<=19)weight(weights,65,"cross","martyrdom");
            else weight(weights,65,"resurrection","faith");break;
        default:break;
        }
    }
    static Map<String,Integer> weights(int jdn,int delta,int month,int day,String firstGospel){
        Map<String,Integer> weights=new LinkedHashMap<>();
        int fixed=month*100+day;
        // Highest rank: exact solemnity. Afterfeast and season are distinct
        // from the feast itself; the Gospel still informs ordinary days.
        if(delta==-7)weight(weights,120,"discipleship","faith");
        if(delta==-3)weight(weights,130,"eucharist");
        if(delta==-2||delta==-1||delta==-28)weight(weights,130,"cross");
        if(delta==0)weight(weights,140,"resurrection");
        else if(delta>=1&&delta<=6)weight(weights,115,"resurrection");
        else if(delta>=7&&delta<=38)weight(weights,60,"resurrection","hope");
        if(delta==39){weight(weights,140,"ascension");weight(weights,130,"resurrection");}
        else if(delta>=40&&delta<=47)weight(weights,90,"ascension","resurrection");
        if(delta==49||delta==50)weight(weights,130,"pentecost");
        else if(delta>=51&&delta<=55)weight(weights,90,"pentecost","peace");
        if(delta==56||delta==63)weight(weights,110,"saints","martyrdom");
        if(delta==-15)weight(weights,120,"theotokos");
        if(fixed==1225){weight(weights,145,"nativity");weight(weights,140,"incarnation");}
        else if(fixed>=1224||fixed==101)weight(weights,105,"nativity","incarnation");
        if(fixed==106)weight(weights,140,"theophany");
        else if(fixed>=105&&fixed<=114)weight(weights,100,"theophany","faith");
        if(fixed==202){weight(weights,140,"presentation");weight(weights,130,"incarnation","theotokos");}
        if(fixed==325){weight(weights,140,"annunciation");weight(weights,130,"incarnation","theotokos");}
        if(fixed==806)weight(weights,140,"transfiguration");
        if(fixed==815)weight(weights,145,"dormition");
        if(fixed==815||fixed==908||fixed==1001||fixed==1121)weight(weights,140,"theotokos");
        if(fixed==914)weight(weights,140,"cross");
        if(fixed==624||fixed==629||fixed==630)weight(weights,115,"saints","discipleship");
        if(fixed==829)weight(weights,130,"martyrdom","repentance");
        if(delta==-49)weight(weights,110,"mercy","repentance","love");
        else if(delta>=-77&&delta<=-49)weight(weights,75,"repentance","humility");
        else if(delta>=-48&&delta<=-8)weight(weights,80,"repentance","fasting","prayer");
        if(delta>=-6&&delta<=-1)weight(weights,90,"cross","prayer","repentance");
        if(fixed>=1115&&fixed<=1223)weight(weights,80,"fasting","prayer","incarnation");
        if(fixed>=801&&fixed<=814)weight(weights,80,"fasting","theotokos");
        if(delta>=57&&fixed<629)weight(weights,80,"fasting","prayer","discipleship");
        gospelThemes(weights,firstGospel);
        int weekday=Math.floorMod(jdn,7); // Monday=0
        if(weekday==2||weekday==4)weight(weights,45,"cross","fasting","prayer");
        if(weekday==6)weight(weights,45,"resurrection","faith");
        String[] ordinary={"love","charity","prayer","patience","humility","faith","hope","peace","scripture","discipleship","repentance","mercy"};
        weight(weights,35,ordinary[Math.floorMod(jdn,ordinary.length)]);
        weight(weights,10,"general");
        return weights;
    }
    // Choose the theme first, then a quote. A densely tagged category such
    // as faith must not crowd out equally appropriate mercy/love/charity.
    static List<Quote> ranked(List<Quote> corpus,int jdn,int style,int delta,int month,int day,String firstGospel){
        if(corpus.isEmpty())return Collections.emptyList();
        Map<String,Integer> weights=weights(jdn,delta,month,day,firstGospel);
        TreeMap<String,List<Quote>> themes=new TreeMap<>();
        int best=0;
        for(Quote q:corpus)for(String tag:q.tags){
            int score=weights.getOrDefault(tag,0);
            if(score>best){themes.clear();best=score;}
            if(score==best&&score>0)themes.computeIfAbsent(tag,key->new ArrayList<>()).add(q);
        }
        if(themes.isEmpty())themes.put("",new ArrayList<>(corpus));
        List<String> keys=new ArrayList<>(themes.keySet());
        int themeIndex=Math.floorMod((long)jdn+17L*style,keys.size());
        LinkedHashMap<String,Quote> preferred=new LinkedHashMap<>(),fallback=new LinkedHashMap<>();
        int bucket=Math.floorMod(jdn,14);
        for(int i=0;i<keys.size();i++){
            List<Quote> pool=themes.get(keys.get((i+themeIndex)%keys.size()));
            pool.sort(Comparator.comparing(q->q.id));
            List<Quote> same=new ArrayList<>(),other=new ArrayList<>();
            for(Quote q:pool)(quoteBucket(q.id)==bucket?same:other).add(q);
            addPool(preferred,same,Math.floorDiv(jdn,14)+104729L*style);
            addPool(fallback,other,(long)jdn+104729L*style);
        }
        preferred.putAll(fallback);
        return new ArrayList<>(preferred.values());
    }
    // Each source ID belongs to a stable fourteen-day rotation bucket.
    // It reduces short-cycle repetitions without recomputing entire seasons.
    private static int quoteBucket(String id){
        int hash=0x811c9dc5;
        for(int i=0;i<id.length();i++)hash=(hash^id.charAt(i))*0x01000193;
        return Integer.remainderUnsigned(hash,14);
    }
    private static void addPool(Map<String,Quote> out,List<Quote> pool,long offset){
        if(pool.isEmpty())return;
        int start=Math.floorMod(offset,pool.size());
        for(int n=0;n<pool.size();n++){Quote q=pool.get((n+start)%pool.size());out.putIfAbsent(q.id,q);}
    }
    static Quote select(List<Quote> corpus,int jdn,int style,int delta,int month,int day,String firstGospel){
        List<Quote> suitable=ranked(corpus,jdn,style,delta,month,day,firstGospel);
        return suitable.isEmpty()?null:suitable.get(0);
    }
    // Adjacent even dates are fixed base selections, odd dates may choose
    // another equally suitable excerpt. This is stable from any entry date,
    // unlike remembering a last-viewed quote or walking from New Year.
    static Quote selectAvoiding(List<Quote> corpus,int jdn,int style,int delta,int month,int day,String firstGospel,
                                Quote previousEven,Quote nextEven){
        List<Quote> suitable=ranked(corpus,jdn,style,delta,month,day,firstGospel);
        if(suitable.isEmpty())return null;
        Set<String> ids=new HashSet<>(),authors=new HashSet<>();
        for(Quote q:new Quote[]{previousEven,nextEven})if(q!=null){ids.add(q.id);authors.add(q.authorEn);}
        for(Quote q:suitable)if(!ids.contains(q.id)&&!authors.contains(q.authorEn))return q;
        for(Quote q:suitable)if(!ids.contains(q.id))return q;
        // Both neighbors might exhaust a very narrow festal pool. Prefer
        // avoiding the preceding selection rather than dilute the feast.
        if(previousEven!=null)for(Quote q:suitable)if(!previousEven.id.equals(q.id))return q;
        return suitable.get(0);
    }
    private static final LinkedHashMap<Long,String> gospelCache=new LinkedHashMap<>(64,.75f,true){
        @Override protected boolean removeEldestEntry(Map.Entry<Long,String> entry){return size()>96;}
    };
    private static synchronized String firstGospel(Context c,ChurchDate d){
        long key=4L*d.jdn+d.calendarStyle.ordinal();
        String cached=gospelCache.get(key);if(cached!=null)return cached;
        String first="";
        try{
            Highlights.Gospels gospels=new Highlights.Gospels(true);
            LiturgicalDetails.collect(c,new ChurchDate(d.jdn,d.calendarStyle,Locale.ENGLISH),gospels);
            List<String> rows=gospels.rows();if(!rows.isEmpty())first=rows.get(0);
            gospelCache.put(key,first);
        }catch(Exception missing){/* Season/departures still apply without readings. */}
        return first;
    }
    private static Quote baseForDate(Context c,List<Quote> corpus,ChurchDate d){
        return select(corpus,d.jdn,d.calendarStyle.ordinal(),d.jdn-d.calendarStyle.pascha(d.civil[0]),
            d.old[1],d.old[2],firstGospel(c,d));
    }
    static Quote forDate(Context c,ChurchDate d){
        List<Quote> corpus=load(c);
        if(corpus.isEmpty())return null;
        if(Math.floorMod(d.jdn,2)==0)return baseForDate(c,corpus,d);
        Quote before=CalendarMath.supported(d.jdn-1)?baseForDate(c,corpus,new ChurchDate(d.jdn-1,d.calendarStyle,Locale.ENGLISH)):null;
        Quote after=CalendarMath.supported(d.jdn+1)?baseForDate(c,corpus,new ChurchDate(d.jdn+1,d.calendarStyle,Locale.ENGLISH)):null;
        return selectAvoiding(corpus,d.jdn,d.calendarStyle.ordinal(),d.jdn-d.calendarStyle.pascha(d.civil[0]),
            d.old[1],d.old[2],firstGospel(c,d),before,after);
    }
    static String[] widgetSelection(Context c,ChurchDate d,boolean en){
        Quote q=forDate(c,d);
        return q==null?null:new String[]{q.id,q.attribution(en),q.work(en),"",q.text(en)};
    }
    static void card(MainActivity a,LinearLayout host,ChurchDate day){
        Quote q=forDate(a,day);
        if(q==null)return;
        boolean en="en".equals(day.locale.getLanguage());
        CalendarUi ui=a.ui;LinearLayout card=ui.column();
        card.setTag("daily_thought_card");
        ui.pad(card,12,10,12,10);
        card.setBackground(ui.pressed(ui.surface,CalendarUi.CARD_RADIUS,ui.border));
        ui.singleFeedback(card);card.setFocusable(true);
        card.addView(ui.sectionLabel(en?"Patristic thought":"Святоотцівська думка"));
        TextView quote=ui.reading(q.text(en),CalendarUi.READING_SP,ui.ink);
        quote.setMaxLines(4);quote.setEllipsize(android.text.TextUtils.TruncateAt.END);
        ui.above(card,quote,6);
        ui.above(card,ui.metadata(q.citation(en),ui.muted),5);
        card.setContentDescription((en?"Patristic thought. ":"Святоотцівська думка. ")+q.displayText(en));
        card.setOnClickListener(v->open(a,day,q));
        ui.above(host,card,12);
    }
    static void open(MainActivity a,ChurchDate day){
        Quote q=forDate(a,day);
        if(q!=null)open(a,day,q);
        else CalendarDialog.message(a,day.locale.getLanguage().equals("en")?"Patristic thought":"Святоотцівська думка",
                day.locale.getLanguage().equals("en")?"The reviewed offline collection is unavailable.":"Вивірена офлайн-збірка недоступна.");
    }
    private static void open(MainActivity a,ChurchDate day,Quote q){
        boolean en="en".equals(day.locale.getLanguage());
        CalendarUi ui=a.ui;LinearLayout body=ui.page();
        body.addView(ui.metadata(ChurchDate.full(day.civil,day.locale),ui.muted));
        TextView quote=ui.reading(q.text(en),CalendarUi.READING_SP,ui.ink);
        quote.setTag("daily_fathers_quote_text");
        quote.setTextIsSelectable(true);ui.above(body,quote,12);
        TextView author=ui.metadata(q.citation(en),ui.muted);
        author.setTag("daily_fathers_quote_citation");
        author.setTextIsSelectable(true);ui.above(body,author,10);
        CalendarDialog dialog=CalendarDialog.panel(a,en?"Patristic thought":"Святоотцівська думка",ui.scroll(body));
        dialog.headerAction(R.drawable.ic_card,en?"Create a card":"Створити листівку",()->ShareCard.fromThought(a,day));
        TextView share=dialog.action(en?"Share":"Поділитися",()->{
            Intent send=new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,q.shareText(en));
            a.startActivity(Intent.createChooser(send,en?"Share":"Поділитися"));
        });
        share.setTag("daily_fathers_quote_share");
        ui.buttonSymbol(share,R.drawable.ic_share,share.getCurrentTextColor());
        dialog.show();
    }
}
