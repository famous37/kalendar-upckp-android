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
            for (int m = 0; m < months.length; m++) {
                JSONArray days = records.getJSONArray(m);
                months[m] = new Day[days.length()];
                for (int d = 0; d < days.length(); d++) {
                    JSONObject item = days.getJSONObject(d);
                    months[m][d] = new Day(clean(item.optString("feast")),
                            TextCorrections.saints(m + 1, d + 1, item.optString("saints")),
                            clean(item.optString("note")));
                }
            }
        }
    }

    public Day getOld(int month, int day) { return months[month - 1][day - 1]; }

    Day localized(ChurchDate date) {
        Day base=localizedFixed(date);
        boolean en=ChurchDate.language.getLanguage().equals("en");
        ArrayList<String> names=new ArrayList<>(base.saints);
        names.removeIf(n -> n.contains("Пахомія Кенського") || n.startsWith("Прав. Йосифа Обручника, Давида, царя, і Якова") || n.startsWith("Righteous Joseph the Betrothed, David") || n.startsWith("Venerable Pachomius of Kens"));
        for(String addition:Menologion2019.memorials(date.jdn,date.calendarStyle,en)) if(!names.contains(addition)) names.add(addition);
        String note=base.note;
        String ordinaryPeriod=LiturgicalCalendar.ordinaryFestalPeriod(date.old[1],date.old[2],en);
        if(!ordinaryPeriod.isEmpty())note=ordinaryPeriod;
        if(en&&date.old[1]==7&&date.old[2]==31)
            note="Forefeast of the Procession of the Precious Cross · Eve of the Dormition Fast";
        // Meeting and Annunciation services depend on the Paschal cycle.
        // Do not show their nominal fixed forefeast/leave-taking as an actual service.
        if(date.calendarStyle!=CalendarStyle.GREGORIAN){
            int md=date.old[1]*100+date.old[2],j=date.jdn,p=date.calendarStyle.pascha(date.old[0]);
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
        return new Day(base.feast,names,note);
    }
    private Day localizedFixed(ChurchDate date) {
        String key=String.format(java.util.Locale.ROOT,"%02d-%02d",date.old[1],date.old[2]);
        if(!ChurchDate.language.getLanguage().equals("en")) {
            Day day=getOld(date.old[1],date.old[2]);
            if (key.equals("02-28") && date.calendarStyle.leap(date.old[0])) {
                ArrayList<String> names=new ArrayList<>(day.saints);
                names.removeAll(getOld(2,29).saints);
                day=new Day(day.feast,names,day.note);
            }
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
        JSONArray values=englishFixed.optJSONArray(key);
        ArrayList<String> names=new ArrayList<>();
        if(values!=null) for(int i=0;i<values.length();i++) names.add(values.optString(i));
        if(key.equals("02-28") && !date.calendarStyle.leap(date.old[0])) {
            JSONArray leap=englishFixed.optJSONArray("02-29");
            if(leap!=null) for(int i=0;i<leap.length();i++) names.add(leap.optString(i));
        }
        String feast=englishFeasts.optString(key,FeastNames.english(getOld(date.old[1],date.old[2]).feast));
        switch(key) {
            case "01-05": feast="Eve of Theophany"; break;
            case "09-01": feast="Beginning of the Indiction · Church New Year"; break;
            case "12-24": feast="Eve of the Nativity of Christ (Christmas Eve)"; break;
        }
        if(key.equals("01-05") || key.equals("12-24")) names.removeIf(n -> n.toLowerCase(java.util.Locale.ROOT).startsWith("eve of "));
        if(key.equals("09-01")) names.removeIf(n -> n.toLowerCase(java.util.Locale.ROOT).startsWith("beginning of the indiction"));
        if(key.equals("12-26")) feast="Synaxis of the Most Holy Theotokos";
        ArrayList<String> notes=new ArrayList<>();
        names.removeIf(n -> {
            String lower=n.toLowerCase(java.util.Locale.ROOT);
            if(lower.startsWith("forefeast of ")||lower.startsWith("afterfeast of ")||lower.startsWith("leavetaking of ")||lower.startsWith("leave-taking of ")){
                notes.add(n);return true;
            }
            return false;
        });
        return new Day(feast,names,String.join(" · ",notes));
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
