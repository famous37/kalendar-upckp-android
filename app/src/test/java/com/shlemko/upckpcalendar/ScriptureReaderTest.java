package com.shlemko.upckpcalendar;

import org.junit.Test;
import static org.junit.Assert.*;
import java.util.Arrays;

public class ScriptureReaderTest {
    @Test public void localizedReadings() {
        assertEquals(Arrays.asList("1Кор5:6-8","Гал3:13-14"),
                ScriptureReader.readingKeys("Апостол: 1 Кор. 5:6–8, Гал. 3:13–14"));
        assertEquals(Arrays.asList("Лк1:39-49,56"),
                ScriptureReader.readingKeys("Євангеліє свята: Лк. 1:39–49, 56"));
        assertEquals(Arrays.asList("Mt26:1-20","Jn13:3-17","Mt26:21-39","Lk22:43-45","Mt26:40-27:2"),
                ScriptureReader.readingKeys("Mt 26:1–20, Jn 13:3–17, Mt 26:21–39, Lk 22:43–45, Mt 26:40–27:2"));
        assertTrue(ScriptureReader.readingKeys("Tone 3 · 7th Sunday").isEmpty());
    }
}
