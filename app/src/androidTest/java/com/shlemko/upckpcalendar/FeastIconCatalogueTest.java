package com.shlemko.upckpcalendar;

import android.content.Context;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import java.io.InputStream;
import java.util.HashSet;
import java.util.Set;
import static org.junit.Assert.*;

public class FeastIconCatalogueTest {
    @Test public void noRepeatedGenericSaintImage(){
        CalendarStyle original=ChurchDate.style;
        try{
            for(CalendarStyle style:CalendarStyle.values()){
                ChurchDate.style=style;
                for(int[] date:new int[][]{{2,9},{2,16},{7,28}}){
                    ChurchDate day=new ChurchDate(style.jdn(2027,date[0],date[1]));
                    String key=FeastIcon.fixedForDate(day);
                    assertNotEquals("Generic group image must not substitute a specific saint","byzantine_saints",key);
                }
                assertEquals("innocent_irkutsk",FeastIcon.fixedForDate(new ChurchDate(style.jdn(2027,2,9))));
                assertEquals("prochorus_apostle",FeastIcon.fixedForDate(new ChurchDate(style.jdn(2027,7,28))));
                assertEquals("maurice_martyr",FeastIcon.fixedForDate(new ChurchDate(style.jdn(2027,2,22))));
                assertEquals("basil_ephrem_cherson",FeastIcon.fixedForDate(new ChurchDate(style.jdn(2027,3,7))));
                assertEquals("quadratus_nicomedia",FeastIcon.fixedForDate(new ChurchDate(style.jdn(2027,3,10))));
                assertEquals("nicander_martyr",FeastIcon.fixedForDate(new ChurchDate(style.jdn(2027,3,15))));
                assertEquals("sabinus_martyr",FeastIcon.fixedForDate(new ChurchDate(style.jdn(2027,3,16))));
                assertEquals("chrysanthus_daria",FeastIcon.fixedForDate(new ChurchDate(style.jdn(2027,3,19))));
                assertEquals("thomas_constantinople",FeastIcon.fixedForDate(new ChurchDate(style.jdn(2027,3,21))));
                assertEquals("nikon_kyiv_caves",FeastIcon.fixedForDate(new ChurchDate(style.jdn(2027,3,23))));
                assertEquals("james_confessor_march24",FeastIcon.fixedForDate(new ChurchDate(style.jdn(2027,3,24))));
                assertEquals("john_egypt_clairvoyant",FeastIcon.fixedForDate(new ChurchDate(style.jdn(2027,3,27))));
                assertEquals("eustratius_kyiv_caves",FeastIcon.fixedForDate(new ChurchDate(style.jdn(2027,3,28))));
                assertEquals("mark_arethusa",FeastIcon.fixedForDate(new ChurchDate(style.jdn(2027,3,29))));
                assertEquals("hypatius_gangra",FeastIcon.fixedForDate(new ChurchDate(style.jdn(2027,3,31))));
                assertEquals("cosmas_auxentius",FeastIcon.fixedForDate(new ChurchDate(style.jdn(2027,4,18))));
                assertEquals("anastasius_antioch",FeastIcon.fixedForDate(new ChurchDate(style.jdn(2027,4,20))));
                assertEquals("acepsimas_joseph_aithalas",FeastIcon.fixedForDate(new ChurchDate(style.jdn(2027,11,3))));
                assertEquals("clement_ancyra",FeastIcon.fixedForDate(new ChurchDate(style.jdn(2027,1,23))));
                assertEquals("pamphilus_caesarea",FeastIcon.fixedForDate(new ChurchDate(style.jdn(2027,2,16))));
                assertEquals("leo_catania",FeastIcon.fixedForDate(new ChurchDate(style.jdn(2027,2,20))));
                assertEquals("nicanor_deacon",FeastIcon.fixedForDate(new ChurchDate(style.jdn(2027,12,28))));
                assertEquals("hermylus_stratonicus",FeastIcon.fixedForDate(new ChurchDate(style.jdn(2027,1,13))));
                assertEquals("onesimus_apostle",FeastIcon.fixedForDate(new ChurchDate(style.jdn(2027,2,15))));
                assertEquals("john_cassian",FeastIcon.fixedForDate(new ChurchDate(style.jdn(2028,2,29))));
                assertEquals("arsenius_tver",FeastIcon.fixedForDate(new ChurchDate(style.jdn(2027,3,2))));
                assertEquals("cornelius_centurion",FeastIcon.fixedForDate(new ChurchDate(style.jdn(2027,9,13))));
                assertEquals("nilus_sora",FeastIcon.fixedForDate(new ChurchDate(style.jdn(2027,5,7))));
                assertEquals("philemon_apostle",FeastIcon.fixedForDate(new ChurchDate(style.jdn(2027,2,19))));
                assertEquals("basiliscus_comana",FeastIcon.fixedForDate(new ChurchDate(style.jdn(2027,3,3))));
                assertEquals("yaroslavl_princes",FeastIcon.fixedForDate(new ChurchDate(style.jdn(2027,3,5))));
                assertEquals("isaac_dalmatia",FeastIcon.fixedForDate(new ChurchDate(style.jdn(2027,3,22))));
                assertEquals("theodotus_ancyra",FeastIcon.fixedForDate(new ChurchDate(style.jdn(2027,6,7))));
                assertEquals("nicaea_first_council",FeastIcon.fixedForDate(new ChurchDate(style.jdn(2027,5,29))));
                assertEquals("czestochowa_historical_copy",FeastIcon.fixedForDate(new ChurchDate(style.jdn(2027,3,6))));
                assertEquals("theotokos_sign_novgorod",FeastIcon.fixedForDate(new ChurchDate(style.jdn(2027,11,27))));
            }
        }finally{ChurchDate.style=original;}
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
    @Test public void assignedIconsExistAndMatchBundledCatalogue()throws Exception{
        Context ctx=InstrumentationRegistry.getInstrumentation().getTargetContext();
        Set<String> ids=new HashSet<>();
        for(Artwork.Work work:Artwork.catalogue(ctx)){
            assertTrue(ids.add(work.id));
            assertTrue(work.source.startsWith("https://"));
            try(InputStream in=ctx.getAssets().open("art/"+work.id+".webp")){
                assertTrue(in.read()!=-1);
            }
        }
        assertEquals("Complete artwork catalogue",431,ids.size());
        CalendarStyle original=ChurchDate.style;
        try{
            for(CalendarStyle style:CalendarStyle.values()){
                ChurchDate.style=style;
                Set<String> used=new HashSet<>();
                int start=CalendarMath.gregorianToJdn(2027,1,1);
                for(int j=start;j<start+365;j++){
                    ChurchDate day=new ChurchDate(j);
                    String key=FeastIcon.forDate(day);
                    if(key!=null){
                        assertTrue("Missing catalogue entry "+key,ids.contains(key));
                        assertNotNull(Artwork.forDate(ctx,day));
                        if(!used.add(key))assertTrue("Repeated icon must depict the same saint on distinct authentic feasts",key.equals("john_theologian")||key.equals("gregory_palamas")||key.equals("theodore_stratelates")||key.equals("john_climacus")||key.equals("gabriel")||key.equals("mary_egypt")||key.equals("theodore_tiron")||key.equals("seraphim_sarov")||key.equals("john")||key.equals("chrysostom")||key.equals("ignatius_antioch")||key.equals("boris_gleb")||key.equals("nicholas")||key.equals("stephen")||key.equals("james_just")||key.equals("maximus_confessor")||key.equals("cyrus_john")||key.equals("basil_procopius")||key.equals("cyril_methodius")||key.equals("innocent_irkutsk")||key.equals("feodorovskaya")||key.equals("nikephoros_constantinople")||key.equals("photina_samaritan")||key.equals("philemon_apostle")||key.equals("basiliscus_comana")||key.equals("yaroslavl_princes")||key.equals("isaac_dalmatia")||key.equals("theodotus_ancyra")||key.equals("nicaea_first_council"));
                    }
                }
                assertEquals("chrysostom",FeastIcon.forDate(new ChurchDate(style.jdn(2027,11,13))));
                assertEquals("simeon_stylites",FeastIcon.forDate(new ChurchDate(style.jdn(2027,9,1))));
                assertEquals("mary_egypt",FeastIcon.forDate(new ChurchDate(style.jdn(2027,4,1))));
                assertEquals("panteleimon",FeastIcon.forDate(new ChurchDate(style.jdn(2027,7,27))));
                assertEquals("spyridon",FeastIcon.forDate(new ChurchDate(style.jdn(2027,12,12))));
                assertEquals("athanasius_cyril",FeastIcon.forDate(new ChurchDate(style.jdn(2027,1,18))));
                assertEquals("three_hierarchs",FeastIcon.forDate(new ChurchDate(style.jdn(2027,1,30))));
                assertEquals("andrew",FeastIcon.forDate(new ChurchDate(style.jdn(2027,11,30))));
                assertEquals("gregory_theologian",FeastIcon.forDate(new ChurchDate(style.jdn(2027,1,25))));
                assertEquals("archangel_michael",FeastIcon.forDate(new ChurchDate(style.jdn(2026,11,8))));
                assertEquals("stephen",FeastIcon.forDate(new ChurchDate(style.jdn(2026,12,27))));
                assertEquals("mark_evangelist",FeastIcon.forDate(new ChurchDate(style.jdn(2026,4,25))));
                assertEquals("luke_evangelist",FeastIcon.forDate(new ChurchDate(style.jdn(2026,10,18))));
                assertEquals("gregory_palamas",FeastIcon.forDate(new ChurchDate(style.jdn(2026,11,14))));
                assertEquals("matthew_evangelist",FeastIcon.forDate(new ChurchDate(style.jdn(2026,11,16))));
                assertEquals("paraskeva_iconium",FeastIcon.forDate(new ChurchDate(style.jdn(2026,10,28))));
                assertEquals("gregory_palamas",FeastIcon.forDate(new ChurchDate(style.pascha(2027)-35)));
                assertEquals("crucifixion",FeastIcon.forDate(new ChurchDate(style.pascha(2027)-2)));
                assertEquals("lazarus_raising",FeastIcon.forDate(new ChurchDate(style.pascha(2027)-8)));
                assertEquals("elijah",FeastIcon.forDate(new ChurchDate(style.jdn(2027,7,20))));
                assertEquals("pokrov",FeastIcon.forDate(new ChurchDate(style.jdn(2027,10,1))));
                assertEquals("triumph_orthodoxy",FeastIcon.forDate(new ChurchDate(style.pascha(2027)-42)));
                assertEquals("thomas_apostle",FeastIcon.forDate(new ChurchDate(style.jdn(2026,10,6))));
                assertEquals("james_just",FeastIcon.forDate(new ChurchDate(style.jdn(2026,10,23))));
                assertEquals("theodore_stratelates",FeastIcon.forDate(new ChurchDate(style.jdn(2026,2,8))));
                assertEquals("theodore_stratelates",FeastIcon.forDate(new ChurchDate(style.jdn(2026,6,8))));
                // 30 March 2026 Julian = 12 April Gregorian = Orthodox Pascha.
                // Test the fixed saint on a non-colliding date, and the precedence separately.
                assertEquals("john_climacus",FeastIcon.forDate(new ChurchDate(style.jdn(2027,3,30))));
                if(style==CalendarStyle.JULIAN){
                    assertEquals(style.pascha(2026),style.jdn(2026,3,30));
                    assertEquals("pascha",FeastIcon.forDate(new ChurchDate(style.jdn(2026,3,30))));
                }
                assertEquals("john_climacus",FeastIcon.forDate(new ChurchDate(style.pascha(2027)-21)));
                assertEquals("mary_egypt",FeastIcon.forDate(new ChurchDate(style.pascha(2027)-14)));
                assertEquals("anthony_great",FeastIcon.forDate(new ChurchDate(style.jdn(2027,1,17))));
                assertEquals("mercurius",FeastIcon.forDate(new ChurchDate(style.jdn(2027,11,24))));
                assertEquals("paraskeva_rome",FeastIcon.forDate(new ChurchDate(style.jdn(2027,7,26))));
                assertEquals("catherine",Artwork.additionalForDate(ctx,new ChurchDate(style.jdn(2027,11,24))).id);
                for(String id:new String[]{"euthymius_great","forty_martyrs","gabriel","cyril_methodius","boris_gleb","sergius_radonezh"})assertTrue("Missing new work "+id,ids.contains(id));
                int[][] dates={{1,20},{3,9},{7,13},{5,11},{7,24},{9,25}};
                String[] expected={"euthymius_great","forty_martyrs","gabriel","cyril_methodius","boris_gleb","sergius_radonezh"};
                for(int i=0;i<dates.length;i++)assertEquals(expected[i],FeastIcon.forDate(new ChurchDate(style.jdn(2027,dates[i][0],dates[i][1]))));
                assertFalse(ids.contains("byzantine_saints"));
                assertEquals("theodore_tiron",FeastIcon.forDate(new ChurchDate(style.pascha(2027)-43)));
                assertEquals("sabbas_sanctified",FeastIcon.forDate(new ChurchDate(style.jdn(2027,12,5))));
                assertEquals("onuphrius_great",FeastIcon.forDate(new ChurchDate(style.jdn(2027,6,12))));
                assertEquals("nativity",FeastIcon.forDate(new ChurchDate(style.jdn(2027,12,25))));
                assertEquals("pascha",FeastIcon.forDate(new ChurchDate(style.pascha(2027))));
            }
        }finally{ChurchDate.style=original;}
    }
}
