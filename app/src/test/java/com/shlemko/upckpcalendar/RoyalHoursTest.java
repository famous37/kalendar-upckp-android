package com.shlemko.upckpcalendar;
import org.junit.Test;
import static org.junit.Assert.*;
public class RoyalHoursTest {
 @Test public void ukraineTriodionOfficeLabelsAndBoundaries(){
  assertEquals("Перший час",LectionaryCycle.seasonalService("First Hour",false));
  assertEquals("First Hour",LectionaryCycle.seasonalService("First Hour",true));
  assertEquals("Шостий час",LectionaryCycle.seasonalService("Sixth Hour",false));
  assertEquals("Утреня",LectionaryCycle.seasonalService("Matins",false));
  assertEquals("Вечірня",LectionaryCycle.seasonalService("Vespers",false));
  String jer=LectionaryCycle.holyFridayHours()[3][0];
  assertEquals("Єр. 11:18–23; 12:1–11,14–15",LectionaryCycle.localize(jer,false));
  assertEquals("Jer 11:18–23; 12:1–11,14–15",LectionaryCycle.localize(jer,true));
  assertEquals("Іов. 42:12–17",LectionaryCycle.localize("Job 42:12-17",false));
  assertEquals("Дан. 3:1–56 (Септуагінта), Пісня трьох отроків",
    LectionaryCycle.localize("Dan 3:1-56 (LXX), Song of the Three Holy Children",false));
 }
 @Test public void corroboratedReferences(){
  String[][] h=LectionaryCycle.holyFridayHours();
  assertEquals(4,h.length);
  assertArrayEquals(new String[]{"Zech 11:10-13","Gal 6:14-18","Mt 27:1-56"},h[0]);
  assertArrayEquals(new String[]{"Isa 50:4-11","Rom 5:6-11","Mk 15:16-41"},h[1]);
  assertArrayEquals(new String[]{"Isa 52:13-54:1","Heb 2:11-18","Lk 23:32-49"},h[2]);
  assertEquals(3,h[3].length);
  assertEquals("Jer 11:18-23; 12:1-11,14-15",h[3][0]);
  assertEquals("Heb 10:19-31",h[3][1]);
  assertEquals("Jn 18:28-19:37",h[3][2]);
 }
}
