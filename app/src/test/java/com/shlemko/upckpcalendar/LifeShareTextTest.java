package com.shlemko.upckpcalendar;

import org.junit.Test;
import java.util.Arrays;
import java.util.Collections;
import static org.junit.Assert.*;

public final class LifeShareTextTest {
    @Test public void keepsReviewedHeadingAndEveryParagraphInBothLanguages(){
        assertEquals("Святитель Василій Великий · бл. 329–379\n\nПерший виклад.\n\nДругий виклад.",
            LifeShareText.full("Святитель Василій Великий","бл. 329–379",Arrays.asList("Перший виклад.","Другий виклад.")));
        assertEquals("St Basil the Great · c. 329–379\n\nFirst paragraph.\n\nFinal paragraph.",
            LifeShareText.full("St Basil the Great","c. 329–379",Arrays.asList("First paragraph.","Final paragraph.")));
    }
    @Test public void neverInventsOrDuplicatesChronology(){
        assertEquals("Unknown saint",LifeShareText.heading("Unknown saint",""));
        assertEquals("Unknown saint · Lifetime unknown",LifeShareText.heading("Unknown saint","Lifetime unknown"));
        assertEquals("Saint · 4th century",LifeShareText.heading("Saint · 4th century","4th century"));
    }
    @Test public void largestAuditedArticleIsNotTruncated(){
        String paragraph=String.join("",Collections.nCopies(62732,"a"));
        String result=LifeShareText.full("Saint","4th century",Arrays.asList(paragraph,"Last word"));
        assertEquals("Saint · 4th century\n\n"+paragraph+"\n\nLast word",result);
    }
}
