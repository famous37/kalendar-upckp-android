package com.shlemko.upckpcalendar;

import org.junit.Test;
import static org.junit.Assert.*;

public class ReaderDisplayTest {
    @Test public void referenceOnlyRetainsItsConditionAndNonAppointmentStatus(){
        assertEquals("Reference only · if no saint reading is appointed · not a UOC-KP appointment",
            ReaderDisplay.withoutProvenance("Reference only · Andreev, 2018, table 9 · if no saint reading is appointed · not a UOC-KP appointment",true));
        assertEquals("Лише довідково · якщо немає призначених читань святому · не уставне призначення УПЦ КП",
            ReaderDisplay.withoutProvenance("Лише довідково · А. Андреєв, 2018, табл. 9 · якщо немає призначених читань святому · не уставне призначення УПЦ КП",false));
        assertEquals("Reference only · not a UOC-KP appointment for this year",
            ReaderDisplay.withoutProvenance("Reference only · UOC-KP calendar 2019 · analogous Paschal year · not a UOC-KP appointment for this year",true));
        assertEquals("Лише довідково · не уставне призначення УПЦ КП",
            ReaderDisplay.withoutProvenance("Лише довідково · Православна Церква в Америці · не уставне призначення УПЦ КП",false));
    }
    @Test public void markChapterKeepsGuidanceButMovesSourceNumber(){
        assertEquals("Meeting of the Lord and its festal cycle · consult the Mark chapter",
            ReaderDisplay.withoutProvenance("Meeting of the Lord and its festal cycle · Typikon, chapter 48: 1, 2, 9 February",true));
        assertEquals("Стрітення Господнє та його святковий цикл · звірте Маркову главу",
            ReaderDisplay.withoutProvenance("Стрітення Господнє та його святковий цикл · Типікон, глава 48: 1, 2, 9 лютого",false));
        assertEquals("",ReaderDisplay.withoutProvenance("Menaion ranks · Typikon, chapter 47",true));
        assertEquals("",ReaderDisplay.withoutProvenance("Ранґи служб Мінеї · Типікон, глава 47",false));
    }
    @Test public void actualReferencesAndCaveatsUnaltered(){
        for(String line:new String[]{"Gospel: Jn 1:1-17","Євангеліє: Ін. 1:1-17",
            "Reference readings · Byzantine cycle",
            "Reference readings · not a UOC-KP appointment","Довідкові читання · не уставне призначення УПЦ КП",
            "Order of services according to the annual directions.","According to the local service appointment.",
            "Pascha takes precedence over the fixed Menaion service; confirm local transferred appointments.",
            "No ordinary kathismas are appointed.","Рядові кафизми не читають.",
            "No prohibition identified in the general Finnish guidance; the day is agreed with the priest.",
            "Пісна їжа з олією; щодо вина джерело не уточнює."}){
            assertEquals(line,ReaderDisplay.withoutProvenance(line,true));
            assertEquals(line,ReaderDisplay.withoutProvenance(line,false));
        }
    }
}
