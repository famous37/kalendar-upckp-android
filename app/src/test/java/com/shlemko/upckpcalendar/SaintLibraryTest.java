package com.shlemko.upckpcalendar;

import org.junit.Test;
import static org.junit.Assert.*;

public class SaintLibraryTest {
    @Test public void yearsIntersectEvenWhenNeitherDateIsARecordedEndpoint(){
        assertArrayEquals(new int[]{1,9999},SaintLibrary.lifePeriod(""));
        assertArrayEquals(new int[]{360,360},SaintLibrary.lifePeriod("360"));
        for(String value:new String[]{"350-380","350 – 380","350—380","350 – 380"}){
            int[] range=SaintLibrary.lifePeriod(value);
            assertArrayEquals(new int[]{350,380},range);
            assertTrue(SaintLibrary.overlaps(347,407,range));
            assertFalse(SaintLibrary.overlaps(827,869,range));
        }
        assertFalse(SaintLibrary.overlaps(0,0,SaintLibrary.lifePeriod("1-100")));
        assertFalse(SaintLibrary.overlaps(0,1095,SaintLibrary.lifePeriod("1094")));
        assertTrue(SaintLibrary.overlaps(0,1095,SaintLibrary.lifePeriod("1095")));
        for(String bad:new String[]{"0","200-100","10000","330-","-12","2027.5"})
            assertNull(SaintLibrary.lifePeriod(bad));
    }
}
