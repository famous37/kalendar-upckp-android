package com.shlemko.upckpcalendar;

import org.junit.Test;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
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
    @Test public void versionTwoAcceptsWebTimeWithoutEnablingAnAlarm(){
        Map<String,Object> s=new HashMap<>(),d=new HashMap<>(),a=new HashMap<>();
        s.put("language","uk");s.put("theme","black");s.put("style","revised");
        s.put("church",true);s.put("scale",135);s.put("order",DaySections.KEYS);s.put("hidden",Arrays.asList("icons","personal"));
        s.put("evening",true);s.put("minutes",1170);d.put("minutes",540);
        a.put("minutes",510);a.put("lead",3);a.put("great",true);a.put("fasts",false);a.put("bookmarks",false);a.put("personal",true);
        BackupOptions web=new BackupOptions(s,d,a);
        assertEquals(25,web.exportMask());
        assertNull(web.hideDiet);assertNull(web.parishDate);
        Map<String,Object> extendedSettings=new HashMap<>(s);
        extendedSettings.put("hideDiet",true);
        assertEquals(Boolean.TRUE,new BackupOptions(extendedSettings,d,a).hideDiet);
        extendedSettings.remove("hideDiet");
        extendedSettings.put("parish_date",229);
        assertEquals(Integer.valueOf(229),new BackupOptions(extendedSettings,d,a).parishDate);
        extendedSettings.put("hideDiet",false);extendedSettings.put("decor",true);extendedSettings.put("seasonal",false);
        BackupOptions all=new BackupOptions(extendedSettings,d,a);
        assertEquals(13,all.settings.size());assertEquals(Boolean.FALSE,all.hideDiet);
        assertTrue(all.displayLabel(true).contains("29.02"));assertTrue(all.displayLabel(false).contains("29.02"));
        extendedSettings.put("parish_date",0);
        assertEquals(Integer.valueOf(0),new BackupOptions(extendedSettings,d,a).parishDate);
        for(Object value:new Object[]{null,"229",false,229.0,1,100,-101,132,200,230,431,631,931,1131,1232,1301,20270228}){
            extendedSettings.put("parish_date",value);
            assertThrows(IllegalArgumentException.class,()->new BackupOptions(extendedSettings,d,a));
        }
        extendedSettings.put("parish_date",1231);
        for(Object value:new Object[]{null,"false",0,1}){
            extendedSettings.put("hideDiet",value);
            assertThrows(IllegalArgumentException.class,()->new BackupOptions(extendedSettings,d,a));
        }
        extendedSettings.put("hideDiet",true);extendedSettings.remove("seasonal");
        assertThrows(IllegalArgumentException.class,()->new BackupOptions(extendedSettings,d,a));
        Map<String,Object> extended=new HashMap<>(a);
        extended.put("namedays",false);extended.put("gospel",true);extended.put("memorial",true);extended.put("parish","02-29");
        BackupOptions expanded=new BackupOptions(s,d,extended);
        assertEquals(233,expanded.exportMask());
        assertTrue(expanded.alertLabel(true).contains("Parish feast 29.02"));
        extended.put("parish","02-30");assertThrows(IllegalArgumentException.class,()->new BackupOptions(s,d,extended));
        assertTrue(web.enabled==null);assertEquals(9,web.mask);assertEquals(540,web.dailyTime);
        assertEquals(24,BackupOptions.font(web.scale));assertEquals(3,web.theme);assertEquals(1,web.style);
        for(int size:new int[]{16,18,20,24,28})assertEquals(size,BackupOptions.font(BackupOptions.scale(size)));
        s.put("seasonal",false);s.put("decor",true);d.put("enabled",false);
        assertFalse(new BackupOptions(s,d,a).enabled);
        d.put("enabled","true");assertThrows(IllegalArgumentException.class,()->new BackupOptions(s,d,a));
        d.put("enabled",true);d.put("minutes",1440);assertThrows(IllegalArgumentException.class,()->new BackupOptions(s,d,a));
        d.put("minutes",0);a.put("lead",2);assertThrows(IllegalArgumentException.class,()->new BackupOptions(s,d,a));
        a.put("lead",3);s.put("hidden",Arrays.asList("icons","icons"));
        assertThrows(IllegalArgumentException.class,()->new BackupOptions(s,d,a));
        s.put("hidden",Collections.emptyList());s.put("daily_reminder",true);
        assertThrows(IllegalArgumentException.class,()->new BackupOptions(s,d,a));
    }
}
