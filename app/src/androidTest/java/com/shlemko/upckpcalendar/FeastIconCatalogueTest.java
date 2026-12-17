package com.shlemko.upckpcalendar;

import android.content.Context;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import org.json.JSONObject;
import org.json.JSONArray;
import java.io.InputStream;
import java.util.HashSet;
import java.util.Set;
import java.util.Locale;
import java.util.Iterator;
import static org.junit.Assert.*;

public class FeastIconCatalogueTest {
    private static JSONObject expected() throws Exception {
        Context tests=InstrumentationRegistry.getInstrumentation().getContext();
        try(InputStream in=tests.getAssets().open("expected-artwork.json");
            java.util.Scanner reader=new java.util.Scanner(in,"UTF-8")) {
            return new JSONObject(reader.useDelimiter("\\A").next());
        }
    }

    @Test public void allGreatFeastsRetainTheirOwnIconEvenOnCollisions(){
        Context ctx=InstrumentationRegistry.getInstrumentation().getTargetContext();
        int[] dates={101,106,202,325,624,629,806,815,829,908,914,1001,1121,1225};
        String[] expected={"circumcision","baptism","meeting","annunciation","john","peter_paul","transfiguration","dormition","beheading_john","nativity_mary","cross","pokrov","presentation","nativity"};
        int[] offsets={-7,0,39,49};
        String[] movable={"palm","pascha","ascension","pentecost"};
        for(CalendarStyle style:CalendarStyle.values())for(int year=2026;year<=2035;year++){
            for(int i=0;i<dates.length;i++){
                ChurchDate day=new ChurchDate(style.jdn(year,dates[i]/100,dates[i]%100),style,java.util.Locale.forLanguageTag("uk-UA"));
                assertEquals(expected[i],FeastIcon.fixedForDate(day));
                Set<String> visible=new HashSet<>();
                Artwork.Work main=Artwork.forDate(ctx,day);
                if(main!=null)visible.add(main.id);
                for(Artwork.Work work:Artwork.additionalWorksForDate(ctx,day))assertTrue(visible.add(work.id));
                assertTrue(style+" "+year+" "+dates[i],visible.contains(expected[i]));
                if(dates[i]==101)assertTrue(visible.contains("basil"));
            }
            for(int i=0;i<offsets.length;i++){
                ChurchDate day=new ChurchDate(style.pascha(year)+offsets[i],style,java.util.Locale.forLanguageTag("uk-UA"));
                assertEquals(movable[i],FeastIcon.forDate(day));
                assertNotNull(Artwork.forDate(ctx,day));
            }
        }
    }

    @Test public void qualitySelectedCatalogueMatchesAllCalendarRules() throws Exception {
        Context ctx=InstrumentationRegistry.getInstrumentation().getTargetContext();
        JSONObject spec=expected(), fixed=spec.getJSONObject("fixed"), movable=spec.getJSONObject("movable");
        Set<String> ids=new HashSet<>();
        for(Artwork.Work work:Artwork.catalogue(ctx)){
            assertTrue("Duplicate "+work.id,ids.add(work.id));
            assertTrue(work.source.startsWith("https://"));
            try(InputStream in=ctx.getAssets().open("art/"+work.id+".webp")){
                assertTrue(in.read()!=-1);
            }
        }
        Set<String> unavailable=new HashSet<>();
        String availability=Artwork.assetText(ctx,"art/unavailable.json");
        if(!availability.isEmpty()){
            JSONArray absent=new JSONArray(availability);
            for(int i=0;i<absent.length();i++)unavailable.add(absent.getString(i));
        }
        assertEquals(new HashSet<>(java.util.Arrays.asList("acepsimas_joseph_aithalas","anastasius_antioch","arsenius_tver","basil_ephrem_cherson","chrysanthus_daria","clement_ancyra","cosmas_auxentius","cyrus_john","ephrem_syrian","eustratius_kyiv_caves","gregory_wonderworker_kyiv_caves","hermylus_stratonicus","hypatius_gangra","james_confessor_march24","jeremiah_kyiv_caves","john_egypt_clairvoyant","mark_arethusa","maurice_martyr","nicander_martyr","nikon_kyiv_caves","photios","quadratus_nicomedia","sabinus_martyr","tatiana","thomas_constantinople","titus_presbyter_kyiv_caves","seraphim_sarov","matthew_kyiv_caves")), unavailable);
        assertTrue(java.util.Collections.disjoint(ids,unavailable));
        assertEquals(249,spec.getInt("count"));
        assertEquals(spec.getInt("count"),ids.size()+unavailable.size());
        assertFalse(ids.contains("byzantine_saints"));
        assertFalse(ids.contains("prochorus_apostle"));
        assertFalse(ids.contains("volodymyr_kyiv"));
        assertEquals(366,fixed.length());
        assertEquals(29,movable.length());
        Locale uk=Locale.forLanguageTag("uk-UA");
        for(CalendarStyle style:CalendarStyle.values()){
            Set<String> used=new HashSet<>();
            int covered=0;
            for(int month=1;month<=12;month++){
                for(int d=1;d<=style.daysInMonth(2028,month);d++){
                    String date=String.format(Locale.ROOT,"%02d-%02d",month,d);
                    ChurchDate day=new ChurchDate(style.jdn(2028,month,d),style,uk);
                    JSONArray entries=fixed.getJSONArray(date);
                    Set<String> wanted=new HashSet<>();
                    for(int k=0;k<entries.length();k++)wanted.add(entries.getString(k));
                    if(!wanted.isEmpty())covered++;
                    String fixedKey=FeastIcon.fixedForDate(day);
                    if(fixedKey!=null)assertTrue(date,wanted.contains(fixedKey));
                    int offset=day.jdn-style.pascha(day.civil[0]);
                    String move=movable.optString(Integer.toString(offset),null);
                    assertEquals(style+" "+date,move,FeastIcon.movableForDate(day));
                    if(move!=null)wanted.add(move);
                    wanted.removeAll(unavailable);
                    Set<String> actual=new HashSet<>();
                    Artwork.Work primary=Artwork.forDate(ctx,day);
                    if(primary!=null)actual.add(primary.id);
                    for(Artwork.Work item:Artwork.additionalWorksForDate(ctx,day))
                        assertTrue("Duplicate visible "+item.id,actual.add(item.id));
                    assertEquals(style+" "+date,wanted,actual);
                    used.addAll(actual);
                }
            }
            assertEquals(232,covered);
            assertEquals(ids,used);
            // Explicitly reject low-quality July substitutes, while preserving real commemorations.
            assertNull(FeastIcon.fixedForDate(new ChurchDate(style.jdn(2028,7,1),style,uk)));
            assertNull(FeastIcon.fixedForDate(new ChurchDate(style.jdn(2028,7,15),style,uk)));
            assertEquals("olga",FeastIcon.fixedForDate(new ChurchDate(style.jdn(2028,7,11),style,uk)));
            assertEquals("panteleimon",FeastIcon.fixedForDate(new ChurchDate(style.jdn(2028,7,27),style,uk)));
        }
    }
}
