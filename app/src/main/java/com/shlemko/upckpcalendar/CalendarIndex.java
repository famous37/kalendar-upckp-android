package com.shlemko.upckpcalendar;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.Locale;

final class CalendarIndex {
    final int year;
    final CalendarStyle style;
    final Locale locale;
    private final ArrayList<Entry> entries = new ArrayList<>();

    CalendarIndex(CalendarData data, int year) { this(data, year, ChurchDate.style, ChurchDate.language); }
    CalendarIndex(CalendarData data, int year, CalendarStyle style, Locale locale) {
        this.year = year;
        this.style = style;
        this.locale = locale;
        int end = CalendarMath.gregorianToJdn(year + 1, 1, 1);
        for (int jdn = Math.max(CalendarMath.MIN_SUPPORTED,CalendarMath.gregorianToJdn(year, 1, 1)); jdn < end && jdn<=CalendarMath.MAX_SUPPORTED; jdn++) {
            ChurchDate date = new ChurchDate(jdn, style, locale);
            CalendarData.Day record = date.record(data);
            ArrayList<String> lines = new ArrayList<>();
            String movable = date.movable();
            if (!movable.isEmpty()) lines.add(movable);
            if (!record.feast.isEmpty()) lines.add(record.feast);
            if (record.feast.isEmpty() && CommemorationUi.pairedFixed(date)) {
                String fixed = CommemorationUi.fixedSaint(date);
                if (!lines.contains(fixed)) lines.add(fixed);
            }
            if (!record.note.isEmpty()&&!lines.contains(record.note)) lines.add(record.note);
            lines.addAll(record.saints);
            boolean feast = !record.feast.isEmpty() || (!movable.isEmpty() && !movable.equals("Світлий тиждень"));
            entries.add(new Entry(date, lines, feast));
        }
        // February 29 commemorations are already merged into February 28 in common years.
    }
    boolean matches(int year, CalendarStyle style, Locale locale) {
        return this.year == year && this.style == style && this.locale.equals(locale);
    }
    // Keep in sync with docs/calendar-search.mjs. Only index whole-word aliases.
    // Display labels, fallback substring matches and the canonical calendar stay intact.
    private static final String[] ALIASES = {
        "іван івана іванові івану іваном іване іоан іоана іоану іоанн іоанна йоан йоана йоанн йоанна john",
        "золотоустий золотоустого золотоустому златоуст златоуста chrysostom",
        "предтеча предтечі предтечу forerunner",
        "хреститель хрестителя хрестителеві baptist",
        "ліствичник ліствичника climacus",
        "богослов богослова theologian",
        "микола миколи миколаю миколай миколая николай николая nicholas nikolaos",
        "василь василя василій василія василю basil",
        "великий великого great",
        "марія марії марію маріє mary",
        "єгипетська єгипетської egypt",
        "юрій юрія юрію георгій георгія георґій георґія george",
        "григорій григорія григорію григоріє gregory",
        "палама палами palamas",
        "феодор феодора теодор теодора федір федора theodore",
        "петро петра петрові peter",
        "павло павла павлові paul",
        "андрей андрея андрій андрія андрію andrew",
        "михаїл михаїла михайло михайла michael",
        "гавриїл гавриїла гаврило гаврила gabriel",
        "олександр олександра александр александра alexander",
        "катерина катерини єкатерина єкатерини catherine katherine",
        "володимир володимира volodymyr vladimir",
        "ольга ольги olga olha",
        "димитрій димитрія дмитро дмитра demetrius dimitri",
        "ілля іллі ілія ілії elijah elias",
        "яків якова yakiv james",
        "єфрем єфрема єфрему ephrem ephraim",
        "могила могили могилою mohyla mogila",
        "київський київського київському kyiv kyivan",
        "кирил кирило кирила кирилу кирилові cyril",
        "мефодій мефодія мефодію methodius",
        "сирін сиріна сирин сирина syrian",
        "феодосій феодосія феодосію теодосій теодосія theodosius",
        "антоній антонія антонію anthony antony",
        "агапіт агапіта агапит агапита agapitus agapit",
        "печерський печерського печерських печерському caves",
        "нестор нестора нестору nestor",
        "літописець літописця chronicler",
        "філарет філарета філарету philaret filaret",
        "святитель святителя свт hierarch",
        "апостол апостола ап apostle",
        "великдень великодня пасха пасхи pascha easter",
        "вознесіння вознесення ascension",
        "благовіщення annunciation",
        "богоявлення водохреще водохреща йордан theophany epiphany",
        "успіння успення dormition",
        "пятидесятниця пятидесятниці трійця трійці тройця тройці pentecost trinity",
        "преображення переображення transfiguration",
        "воздвиження exaltation",
        "стрітення стрічення meeting",
        "покров покрова покрови protection",
        "різдво різдва nativity",
        "богородиця богородиці богородицю theotokos"
    };
    private static final Map<String,String> KEYS = new HashMap<>();
    private static final Pattern WORD = Pattern.compile("[a-zа-яіїєґ0-9]+");
    static {
        for (String group : ALIASES) {
            String[] forms = group.split(" ");
            for (String form : forms) KEYS.put(form, forms[0]);
        }
    }
    static String fold(String text) {
        return text.trim().toLowerCase(Locale.ROOT)
                .replace("’","").replace("ʼ","").replace("'","").replace("‘","")
                .replace("\u0301","").replace("\u00ad","").replace('‑','-')
                .replace(' ',' ').replace(' ',' ').trim();
    }
    // Use delimited keys so that John does not expand to John of every
    // compound name. Partial names remain available for unrecognised inputs.
    static String indexed(String text) {
        String folded = fold(text);
        StringBuilder index = new StringBuilder(folded).append(' ');
        Matcher words = WORD.matcher(folded);
        while (words.find()) {
            String alias = KEYS.get(words.group());
            if (alias != null) index.append(alias).append(' ');
        }
        // "Christmas" refers to the Nativity of Christ, not every nativity.
        if (folded.contains("christmas") || ((folded.contains("nativity") || folded.contains("різдв"))
                && (folded.contains("christ") || folded.contains("our lord") || folded.contains("господа") || folded.contains("христ"))))
            index.append("christmas ");
        return index.toString();
    }
    static String[] terms(String folded) {
        String[] words = folded.split("[\\s,;·]+");
        for (int i = 0; i < words.length; i++) {
            String key = KEYS.get(words[i]);
            if (key != null) words[i] = " " + key + " ";
        }
        return words;
    }
    static boolean containsAll(String index, String[] words) {
        if (words.length == 0) return false;
        for (String word : words) if (!index.contains(word)) return false;
        return true;
    }
    List<Result> find(String query) {
        String q = fold(query);
        String[] words = terms(q);
        ArrayList<Result> hits = new ArrayList<>();
        for (Entry e : entries) {
            if (q.isEmpty()) {
                if (e.feast) hits.add(new Result(e.date, e.lines.get(0)));
                continue;
            }
            for (int i = 0; i < e.normalized.size(); i++) {
                if (containsAll(e.normalized.get(i), words)) {
                    hits.add(new Result(e.date,e.lines.get(i)));
                    break;
                }
            }
        }
        return hits;
    }
    static final class Result {
        final ChurchDate date;
        final String label;
        Result(ChurchDate date, String label) { this.date = date; this.label = label; }
    }
    private static final class Entry {
        final ChurchDate date;
        final List<String> lines;
        final ArrayList<String> normalized = new ArrayList<>();
        final boolean feast;
        Entry(ChurchDate date, List<String> lines, boolean feast) {
            this.date = date; this.lines = lines; this.feast = feast;
            for (String line : lines) normalized.add(indexed(line+" "+FeastNames.english(line)+" "+CommemorationUi.label(date,line)));
        }
    }
}
