package com.shlemko.upckpcalendar;
import org.junit.Test;
import static org.junit.Assert.*;

public class PsalmSelectionTest {
    @Test public void sixPsalmsAndOrdinaryHoursFollowSeptuagintOrder(){
        int[][] sets={{3,37,62,87,102,142},{5,89,100},{16,24,50},{53,54,90},{83,84,85}};
        for(boolean en:new boolean[]{false,true}){
            String[] titles=PsalterCycle.selectionNames(en);
            assertEquals(sets.length,titles.length);
            for(int i=0;i<sets.length;i++){
                assertArrayEquals(sets[i],PsalterCycle.selection(i));
                assertFalse(titles[i].trim().isEmpty());
                PsalterCycle.selection(i)[0]=0;
                assertArrayEquals(sets[i],PsalterCycle.selection(i));
            }
        }
    }
}
