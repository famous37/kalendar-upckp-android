package com.shlemko.upckpcalendar;

import org.junit.Test;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import static org.junit.Assert.*;

public class BackupDataTest {
    private static PersonalEntry person(String id,String name){
        return new PersonalEntry(id,"health",name,"",0,CalendarStyle.GREGORIAN);
    }
    private static BackupData sample(){
        return new BackupData(Collections.singletonList(person("a","Богдан")),Arrays.asList("1-7","02-29","pascha:canon"));
    }
    @Test public void preserveLocalVersionAndDeduplicate(){
        BackupData here=sample();
        BackupData incoming=new BackupData(Arrays.asList(person("a","Other"),person("b","Богдан"),person("c","Ірина")),
                Arrays.asList("01-07","pascha:0","pascha:0"));
        BackupData.Merge m=new BackupData.Merge(here,incoming);
        assertEquals(1,m.added);assertEquals(1,m.bookmarks);assertEquals(1,m.duplicates);assertEquals(1,m.conflicts);
        assertEquals("Богдан",m.combined.entries.get(0).name);
        assertEquals(1,here.entries.size());
        BackupData.Merge again=new BackupData.Merge(m.combined,incoming);
        assertEquals(0,again.added+again.bookmarks);
    }
    @Test public void malformedDatesAreRejected(){
        for(String key:new String[]{"0-7","04-31","pascha:64","pascha:-78","not-a-date","pascha:canon "})
            assertThrows(IllegalArgumentException.class,()->BackupData.normalise(key));
        assertEquals("02-29",BackupData.normalise("2-29"));
        assertEquals("pascha:-77",BackupData.normalise("pascha:-77"));
    }
    @Test public void invalidRecordDoesNotTruncateOriginalList(){
        BackupData here=sample();
        assertThrows(IllegalArgumentException.class,()->new BackupData(Arrays.asList(person("x","A"),person("x","B")),Collections.emptySet()));
        assertThrows(IllegalArgumentException.class,()->new BackupData(Collections.singletonList(person("!","C")),Collections.emptySet()));
        List<PersonalEntry> many=new ArrayList<>();
        for(int i=0;i<500;i++)many.add(person("new"+i,"N"+i));
        BackupData full=new BackupData(many,Collections.emptySet());
        assertThrows(IllegalArgumentException.class,()->new BackupData.Merge(here,full));
        assertEquals(1,here.entries.size());
    }
}
