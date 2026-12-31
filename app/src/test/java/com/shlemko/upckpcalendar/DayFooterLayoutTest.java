package com.shlemko.upckpcalendar;
import org.junit.Test;
import static org.junit.Assert.*;

public final class DayFooterLayoutTest {
    @Test public void allSevenActionsFitWithoutReducingTouchTargets(){
        int[] compact=DayFooterLayout.rows(320-2*14,48);
        assertArrayEquals(new int[]{4,3},compact);
        assertArrayEquals(new int[]{4,3},DayFooterLayout.rows(360-2*20,48));
        assertArrayEquals(new int[]{7},DayFooterLayout.rows(390-2*20,48));
        assertArrayEquals(new int[]{7},DayFooterLayout.rows(640*3,48*3));
        assertArrayEquals(new int[]{1,3,3},DayFooterLayout.rows(144,48));
        for(int touch:new int[]{48,72,96,132,144})for(int width=touch;width<=touch*15;width++){
            int count=0;
            for(int row:DayFooterLayout.rows(width,touch)){
                assertTrue(row>0&&row*touch<=width);
                count+=row;
            }
            assertEquals(7,count);
        }
    }
}
