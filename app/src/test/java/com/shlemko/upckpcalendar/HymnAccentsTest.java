package com.shlemko.upckpcalendar;

import org.junit.Test;
import static org.junit.Assert.*;

public class HymnAccentsTest {
    @Test public void stressDoesNotChangeTextAndOnlyAppliesToReviewedLines(){
        int count=0;
        for(int tone=1;tone<=8;tone++){
            HymnCycle.Pair p=HymnCycle.resurrection(tone);
            for(String text:new String[]{p.troparionUk,p.kontakionUk}){
                String marked=HymnAccents.display(text);
                assertNotEquals(text,marked);
                assertEquals(text,marked.replace("\u0301",""));
                assertEquals(marked,HymnAccents.display(marked));
                assertEquals(text+" ",HymnAccents.display(text+" "));
                for(int i=0;i<marked.length();i++)if(marked.charAt(i)=='\u0301'){
                    assertTrue(i>0&&"АЕЄИІЇОУЮЯаеєиіїоуюя".indexOf(marked.charAt(i-1))>=0);
                    count++;
                }
            }
            for(String text:new String[]{p.troparionEn,p.kontakionEn,HymnCycle.resurrectionTheotokion(tone,false)})
                assertEquals(text,HymnAccents.display(text));
        }
        assertTrue(HymnAccents.display(HymnCycle.resurrection(1).troparionUk).contains("спасительному"));
        assertEquals(332,count);
    }
}
