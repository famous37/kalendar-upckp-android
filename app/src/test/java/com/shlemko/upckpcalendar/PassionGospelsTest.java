package com.shlemko.upckpcalendar;
import org.junit.Test;
import static org.junit.Assert.*;
public class PassionGospelsTest {
    @Test public void completeOrderedReadings(){
        assertArrayEquals(new String[]{"Jn 13:31-18:1","Jn 18:1-28","Mt 26:57-75","Jn 18:28-19:16","Mt 27:3-32","Mk 15:16-32","Mt 27:33-54","Lk 23:32-49","Jn 19:25-37","Mk 15:43-47","Jn 19:38-42","Mt 27:62-66"},LectionaryCycle.passionGospels());
    }
}
