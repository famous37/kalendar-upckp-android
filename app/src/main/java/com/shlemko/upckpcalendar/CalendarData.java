package com.shlemko.upckpcalendar;

import android.content.Context;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;

public final class CalendarData {
    public static final String[] MONTHS = {"січня", "лютого", "березня", "квітня", "травня", "червня",
            "липня", "серпня", "вересня", "жовтня", "листопада", "грудня"};
    private static final Pattern MARKS = Pattern.compile("^(?:r\\+|[+_%&-])+\\s*");
    private static volatile CalendarData cached;
    private final Day[][] months = new Day[12][];
    private final Day[][] englishMonths = new Day[12][];
    private final JSONObject englishFixed, englishFeasts;

    public static CalendarData load(Context context) throws Exception {
        CalendarData result = cached;
        if (result == null) {
            synchronized (CalendarData.class) {
                if (cached == null) cached = new CalendarData(context);
                result = cached;
            }
        }
        return result;
    }

    private CalendarData(Context context) throws Exception {
        try(InputStream in=context.getAssets().open("calendar_en_2027.json"); ByteArrayOutputStream out=new ByteArrayOutputStream()) {
            byte[] buf=new byte[8192]; int n; while((n=in.read(buf))!=-1) out.write(buf,0,n);
            JSONObject english=new JSONObject(out.toString(StandardCharsets.UTF_8.name()));
            englishFixed=english.getJSONObject("fixed"); englishFeasts=english.getJSONObject("feasts");
            if(englishFixed.length()!=366) throw new IllegalStateException("Incomplete English menologion");
        }
        try (InputStream in = context.getAssets().open("calendar.json");
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
            JSONArray records = new JSONObject(out.toString(StandardCharsets.UTF_8.name())).getJSONArray("months");
            if(records.length()!=12)throw new IllegalStateException("Incomplete Ukrainian menologion");
            for (int m = 0; m < months.length; m++) {
                JSONArray days = records.getJSONArray(m);
                int expected=CalendarStyle.JULIAN.daysInMonth(2028,m+1);
                if(days.length()!=expected)throw new IllegalStateException("Invalid month length: "+(m+1));
                months[m] = new Day[expected];
                englishMonths[m] = new Day[expected];
                for (int d = 0; d < days.length(); d++) {
                    JSONObject item = days.getJSONObject(d);
                    months[m][d] = new Day(clean(item.optString("feast")),
                            TextCorrections.saints(m + 1, d + 1, item.optString("saints")),
                            clean(item.optString("note")));
                    String key=fixedKey(m+1,d+1);
                    if(months[m][d].headline().isEmpty()||!englishFixed.has(key))throw new IllegalStateException("Missing fixed date: "+key);
                    englishMonths[m][d]=readEnglishFixed(m+1,d+1);
                    if(englishMonths[m][d].headline().isEmpty())throw new IllegalStateException("Empty English date: "+key);
                }
            }
        }
    }

    public Day getOld(int month, int day) { return months[month - 1][day - 1]; }
    static String fixedKey(int month,int day){return String.format(java.util.Locale.ROOT,"%02d-%02d",month,day);}

    Day localized(ChurchDate date) {
        Day base=localizedFixed(date);
        boolean en=date.locale.getLanguage().equals("en");
        ArrayList<String> names=new ArrayList<>(base.saints);
        names.removeIf(n -> n.contains("Пахомія Кенського") || n.startsWith("Прав. Йосифа Обручника, Давида, царя, і Якова") || n.startsWith("Righteous Joseph the Betrothed, David") || n.startsWith("Venerable Pachomius of Kens") || n.startsWith("Venerable Pachomius of Kena"));
        // Fixed tables came from individual editions. UOC-KP 2019 pp. 13, 23,
        // 25–26 assigns these memories to relative days. Remove only the stale
        // rows, before applying Menologion2019 and the movable feast heading.
        int md=date.old[1]*100+date.old[2];
        if(md==214)names.remove("Прп. Шіо Мгвимського (VI, Груз.)");
        if(md==216)names.remove("Всіх преподобних отців, що в подвигу просяяли");
        if(md==224)names.remove("Ікони Божої Матері Кіпрської в с. Стромини Московської області");
        for(String addition:Menologion2019.memorials(date.jdn,date.calendarStyle,en)) if(!names.contains(addition)) names.add(addition);
        String note=base.note;
        if(md==1225){
            // A Nativity episode, not an additional feast or a list of canonized saints.
            // UOC-KP annual 2018, PDF p. 6 (Mt 2:1–12); Volyn Diocesan News 2016, no. 1 (134).
            // Preserve the old named entry in calendar.json, but not as a saint row.
            names.removeIf(n->n.startsWith("Поклоніння волхвів: "));
            note=en?"Adoration of the Magi":"Поклоніння волхвів";
        }
        String ordinaryPeriod=LiturgicalCalendar.ordinaryFestalPeriod(date.old[1],date.old[2],en);
        if(!ordinaryPeriod.isEmpty())note=ordinaryPeriod;
        if(date.old[1]==7&&date.old[2]==31)
            note=en?"Forefeast of the Procession of the Precious Cross · Eve of the Dormition Fast":"Передсвято винесення Чесного Хреста · Заговини на Успенський піст";
        // Use a common nominal heading before applying tradition-specific service rules.
        if(md==201)note=en?"Forefeast of the Meeting of the Lord":"Передсвято Стрітення Господнього";
        if(md==203)note=en?"Afterfeast of the Meeting of the Lord":"Післясвято Стрітення Господнього";
        if(md==209)note=en?"Leavetaking of the Meeting of the Lord":"Віддання Стрітення Господнього";
        if(md==324)note=en?"Forefeast of Annunciation":"Передсвято Благовіщення";
        if(md==326)note=en?"Leavetaking of Annunciation":"Віддання Благовіщення";
        // Meeting and Annunciation services depend on the Paschal cycle.
        // Do not show their nominal fixed forefeast/leave-taking as an actual service.
        if(date.calendarStyle!=CalendarStyle.GREGORIAN){
            int j=date.jdn,p=date.calendarStyle.pascha(date.old[0]);
            int d=j-p,f=MeetingCycle.feastDelta(j,date.calendarStyle);
            if(md==201||md==203||md==209)note="";
            if(f<=-48){
                int service=MeetingCycle.serviceDelta(f),end=MeetingCycle.endDelta(f);
                if(d==MeetingCycle.forefeastDelta(f))note=en?"Forefeast of the Meeting of the Lord":"Передсвято Стрітення Господнього";
                else if(d>service&&d<end&&d!=-57)note=en?"Afterfeast of the Meeting of the Lord":"Післясвято Стрітення Господнього";
                else if(d==end&&end>service)note=en?"Leavetaking of the Meeting of the Lord":"Віддання Стрітення Господнього";
            }
            f=AnnunciationCycle.feastDelta(j,date.calendarStyle);
            if(f>=-48&&f<=3){
                if(md==324||md==326)note="";
                if(d==AnnunciationCycle.forefeastDelta(f))note=en?"Forefeast of Annunciation":"Передсвято Благовіщення";
                else if(d==f+1&&AnnunciationCycle.hasLeaveTaking(f))note=en?"Leavetaking of Annunciation":"Віддання Благовіщення";
            }
        }
        // Use the same canonical heading as the bilingual article index and WebEngine.
        // The raw printed source remains unchanged in getOld().
        return new Day(DayAppearance.title(base.feast,date.locale),names,note);
    }
    private Day localizedFixed(ChurchDate date) {
        int month=date.old[1],day=date.old[2];
        boolean en=date.locale.getLanguage().equals("en");
        Day[][] records=en?englishMonths:months;
        Day base=records[month-1][day-1];
        if(month==2&&day==28){
            ArrayList<String> names=new ArrayList<>(base.saints);
            List<String> leap=records[1][28].saints;
            names.removeAll(leap);
            if(!date.calendarStyle.leap(date.old[0]))names.addAll(leap);
            base=new Day(base.feast,names,base.note);
        }
        if(en)return base;
        return ukrainianHeading(base,fixedKey(month,day));
    }
    private static Day ukrainianHeading(Day day,String key) {
            if(!day.feast.isEmpty()) return day;
            String title="";
            switch(key) {
                case "01-05": title="Навечір’я Богоявлення (Хрещенський святвечір)"; break;
                case "09-01": title="Початок індикту — церковне новоліття"; break;
                case "12-24": title="Навечір’я Різдва Христового (Різдвяний святвечір)"; break;
                case "06-24": title="Різдво святого Іоана Предтечі"; break;
                case "08-29": title="Усікновення глави Іоана Предтечі"; break;
                case "10-01": title="Покрова Пресвятої Богородиці"; break;
            }
            // These calendar notes are promoted to the feast title, not repeated below it.
            String note=key.equals("01-05")||key.equals("09-01")||key.equals("12-24")?"":day.note;
            return title.isEmpty()?day:new Day(title,day.saints,note);
    }
    private Day readEnglishFixed(int month,int day) throws org.json.JSONException {
        String key=fixedKey(month,day);
        JSONArray values=englishFixed.getJSONArray(key);
        ArrayList<String> names=new ArrayList<>();
        for(int i=0;i<values.length();i++){
            String value=values.getString(i).trim();
            if(!value.isEmpty()&&!names.contains(value))names.add(value);
        }
        String feast=englishFeasts.optString(key,FeastNames.english(getOld(month,day).feast));
        switch(key) {
            case "01-05": feast="Eve of Theophany"; break;
            case "09-01": feast="Beginning of the Indiction · Church New Year"; break;
            case "12-24": feast="Eve of the Nativity of Christ (Christmas Eve)"; break;
        }
        if(key.equals("01-05") || key.equals("12-24")) names.removeIf(n -> n.toLowerCase(java.util.Locale.ROOT).startsWith("eve of "));
        if(key.equals("09-01")) names.removeIf(n -> n.equals("September.") || n.toLowerCase(java.util.Locale.ROOT).startsWith("beginning of the indiction"));
        if(key.equals("12-26")) feast="Synaxis of the Most Holy Theotokos";
        // UOC-KP 2019, p. 46: fixed May 18, not the movable Sunday of the Six Councils.
        if(key.equals("05-18") && names.stream().noneMatch(n->n.contains("Seven Ecumenical Councils")))
            names.add(0,"Commemoration of the Holy Fathers of the Seven Ecumenical Councils.");
        // Preserve the full printed title as the heading instead of displaying
        // the same observance twice, once as a feast and again as a saint.
        if(!names.isEmpty()&&!feast.isEmpty()) {
            String first=names.get(0);
            if(key.equals("01-06")&&first.equals("HOLY THEOPHANY: THE BAPTISM OF OUR LORD, GOD AND SAVIOUR JESUS CHRIST.")){
                feast="Holy Theophany: the Baptism of Our Lord, God and Saviour Jesus Christ";
                names.remove(0);
            } else if((key.equals("06-24")&&first.equals("Nativity of the honourable and glorious Prophet, Forerunner and Baptist of the Lord John.")) ||
                      (key.equals("06-29")&&first.equals("The glorious and all-praised chiefs of the Apostles, Peter and Paul (c. 67).")) ||
                      (key.equals("06-30")&&first.startsWith("Synaxis of the glorious and all-praised Twelve Apostles: ")&&first.endsWith(".")) ||
                      (key.equals("10-01")&&first.equals("Protection of our Most Holy Lady the Theotokos and Ever-Virgin Mary."))){
                feast=first.substring(0,first.length()-1);
                names.remove(0);
            }
        }
        ArrayList<String> notes=new ArrayList<>();
        names.removeIf(n -> {
            String lower=n.toLowerCase(java.util.Locale.ROOT);
            if(lower.startsWith("forefeast of ")||lower.startsWith("afterfeast of ")||lower.startsWith("leavetaking of ")||lower.startsWith("leave-taking of ")){
                notes.add(n);return true;
            }
            return false;
        });
        orderEnglishDisplay(key,names);
        return new Day(feast,names,String.join(" · ",notes));
    }
    /** The supplied English PDF remains intact. Align six translated display
     * lists with the Ukrainian liturgical order; no saint/date is added or
     * removed. The Far Caves continuation is placed after the same three
     * adjacent memories as in the Ukrainian source. */
    private static void orderEnglishDisplay(String key,List<String> names){
        switch(key){
            case "01-04":moveBefore(names,"Venerable Martyr Zosimas and Martyr Athanasius (3rd–4th c.).",
                "St Eustathius I, Archbishop of Serbia (c. 1285).");break;
            case "02-28":moveLast(names,"St Arsenius (Matseievych), Metropolitan of Rostov (1772).");break;
            case "06-15":moveLast(names,"St Michael, first Metropolitan of Kyiv and all Rus’ (992).");break;
            case "07-10":moveBefore(names,"Deposition of the precious Robe of our Lord Jesus Christ in Moscow (1625).",
                "The 45 martyrs of Nicopolis in Armenia: Leontius, Maurice, Daniel, Anthony, Alexander, Anicetus, Sisinius, Menaeus, Berylladus and others (c. 319).");break;
            case "08-28":
                for(int i=0;i<names.size();i++){
                    String text=names.get(i);
                    String boundary=", Acindynus the archimandrite (1235), ";
                    if(!text.startsWith("Synaxis of the Venerable Fathers of the Kyiv Caves, reposing in the Far Caves"))continue;
                    int cut=text.indexOf(boundary);
                    if(cut>0){
                        // Exact display aliases in saint-links.json retain all
                        // click offsets on both parts; the raw combined key is
                        // kept for historical callers.
                        names.set(i,text.substring(0,cut)+".");
                        names.add(text.substring(cut+2));
                    }
                    break;
                }
                break;
            case "10-01":moveLast(names,"Righteous Peter (Kalnyshevskyi) the Long-suffering (1803).");break;
        }
    }
    private static void moveBefore(List<String> names,String label,String anchor){
        if(label.equals(anchor)||!names.contains(anchor))return;
        if(names.remove(label))names.add(names.indexOf(anchor),label);
    }
    private static void moveLast(List<String> names,String label){
        if(names.remove(label))names.add(label);
    }
    private static String clean(String text) {
        return MARKS.matcher(TextCorrections.display(text).trim()).replaceFirst("").trim();
    }

    public static final class Day {
        public final String feast, note;
        public final List<String> saints;
        Day(String feast, String memorials, String note) {
            this.feast = feast;
            this.note = note;
            ArrayList<String> list = new ArrayList<>();
            for (String raw : memorials.split(";(?!(?:[^()]*\\)))")) {
                String saint = clean(raw);
                if (!saint.isEmpty() && !saint.equals(feast)) list.add(saint);
            }
            saints = Collections.unmodifiableList(list);
        }
        Day(String feast,List<String> memorials,String note) {
            this.feast=feast; this.note=note;
            this.saints=Collections.unmodifiableList(new ArrayList<>(memorials));
        }
        public String headline() {
            if (!feast.isEmpty()) return feast;
            return saints.isEmpty() ? note : saints.get(0);
        }
    }
}
