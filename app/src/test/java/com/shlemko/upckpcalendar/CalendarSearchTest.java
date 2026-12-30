package com.shlemko.upckpcalendar;

import static org.junit.Assert.*;
import org.junit.Test;

public class CalendarSearchTest {
    private static boolean match(String line, String query) {
        return CalendarIndex.containsAll(CalendarIndex.indexed(line), CalendarIndex.terms(CalendarIndex.fold(query)));
    }
    @Test public void multilingualQueriesKeepWordsOnOneLine() {
        String saint = "Свт. Іоана Золотоустого, архиєпископа";
        for (String q : new String[]{"Іван", "Йоан", "JOHN", "Золотоустий Іван", "Chrysostom  John", "ЗОЛОТОУСТ Іоан"})
            assertTrue(q, match(saint, q));
        assertTrue(match("Saint John Chrysostom", "Іоан Золотоустий"));
        assertFalse(match("Прп. Іоаникія", "John"));
        assertFalse(match("Ап. Іоана Богослова", "Іван Золотоустий"));
    }
    @Test public void calendarNamesMatchInflectedForms(){
        assertTrue(match("Свт. Петра Могили, митрополита Київського", "Петро Могила"));
        assertTrue(match("Прп. Агапита Печерського", "Агапіт Печерський"));
        assertTrue(match("Venerable Agapitus of the Kyiv Caves", "Агапіт Печерський"));
        assertTrue(match("Прп. Нестора Літописця", "Nestor Chronicler"));
        assertTrue(match("Рівноап. Кирила, учителя слов’янського", "Кирило"));
    }
    @Test public void feastsAndUkrainianVariants() {
        assertTrue(match("П’я́тидесятниця", "П'ятидесятниця"));
        assertTrue(match("День святої Тройці", "Пʼятидесятниця"));
        assertTrue(match("Bright Resurrection of Christ · Pascha", "Великдень"));
        assertTrue(match("Різдво Господа нашого Ісуса Христа", "Christmas"));
        assertFalse(match("Nativity of the Most Holy Theotokos", "Christmas"));
        assertEquals("пятниця", CalendarIndex.fold(" П’ЯТНИЦЯ "));
    }
}
