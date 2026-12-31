package com.shlemko.upckpcalendar;

import org.junit.Test;
import static org.junit.Assert.*;

public class MonthWidgetMetricsTest {
    @Test public void everyDayHasOneCorrectCivilCellForBothWeekOrigins(){
        int months=0,dates=0;
        for(int year=2027;year<=2040;year++)for(int month=1;month<=12;month++){
            java.time.YearMonth independent=java.time.YearMonth.of(year,month);
            int first=CalendarMath.gregorianToJdn(year,month,1);
            for(boolean sunday:new boolean[]{false,true}){
                int offset=independent.atDay(1).getDayOfWeek().getValue()-1;
                if(sunday)offset=(offset+1)%7;
                int dayCount=independent.lengthOfMonth(),seen=0;
                MonthWidgetMetrics m=new MonthWidgetMetrics(first,dayCount,sunday,212,152);
                assertEquals(offset,m.offset);
                assertTrue(m.weeks>=4&&m.weeks<=6);
                for(int cell=0;cell<42;cell++){
                    int date=m.dayAt(cell);
                    if(cell>=offset&&cell<offset+dayCount){
                        assertEquals(++seen,date);
                        int dow=independent.atDay(date).getDayOfWeek().getValue()-1;
                        assertEquals((dow+(sunday?1:0))%7,cell%7);
                        dates++;
                    }else assertEquals(0,date);
                }
                assertEquals(dayCount,seen);
                months++;
            }
        }
        assertEquals(336,months);
        assertEquals(10228,dates);
    }
    @Test public void knownShortLongAndLeapMonthsRetainEveryDay(){
        MonthWidgetMetrics feb=new MonthWidgetMetrics(CalendarMath.gregorianToJdn(2027,2,1),28,false,180,152);
        MonthWidgetMetrics may=new MonthWidgetMetrics(CalendarMath.gregorianToJdn(2027,5,1),31,false,180,152);
        MonthWidgetMetrics leap=new MonthWidgetMetrics(CalendarMath.gregorianToJdn(2028,2,1),29,true,180,152);
        assertEquals(4,feb.weeks);assertEquals(6,may.weeks);
        assertEquals(28,feb.dayAt(27));assertEquals(31,may.dayAt(may.offset+30));
        assertEquals(29,leap.dayAt(leap.offset+28));
    }
    @Test public void weightsExactlyUseAvailableHeightAndGrowWithSpace(){
        for(int weeks=4;weeks<=6;weeks++){
            int days=weeks==4?28:31;
            int first=CalendarMath.gregorianToJdn(2027,2,1)+(weeks==6?5:0);
            MonthWidgetMetrics small=new MonthWidgetMetrics(first,days,false,160,140);
            assertEquals(weeks,small.weeks);
            MonthWidgetMetrics large=new MonthWidgetMetrics(first,days,false,320,280);
            assertEquals(140,small.headerHeight+small.weekdayHeight+small.weeks*small.dayHeight
                +2*MonthWidgetMetrics.VERTICAL_PADDING,.001);
            assertEquals(160,7*(small.cellWidth+2*MonthWidgetMetrics.CELL_SIDE_MARGIN)
                +2*MonthWidgetMetrics.HORIZONTAL_PADDING,.001);
            assertTrue(small.daySp>=11.5f);
            assertTrue(large.daySp>small.daySp);
            assertTrue(large.weekdaySp>small.weekdaySp);
            assertTrue(large.titleSp>small.titleSp);
            for(float w:new float[]{160,180,212,260,320,450,560})
                for(float h:new float[]{140,152,180,220,300,400}){
                    MonthWidgetMetrics m=new MonthWidgetMetrics(first,days,false,w,h);
                    assertTrue(m.daySp<=m.dayHeight*.8f);
                    assertTrue(m.daySp<=m.cellWidth*.81f);
                    assertTrue(m.weekdaySp<=m.weekdayHeight*.8f);
                    assertTrue(m.titleSp<=m.headerHeight*.71f);
                    assertTrue(m.titleWidth>0);
                }
        }
    }
    @Test public void invalidHostSizesUseUsableDefaults(){
        int first=CalendarMath.gregorianToJdn(2027,5,1);
        MonthWidgetMetrics a=new MonthWidgetMetrics(first,31,false,0,Float.NaN),
            b=new MonthWidgetMetrics(first,31,false,212,152);
        assertEquals(b.dayHeight,a.dayHeight,0);
        assertEquals(b.cellWidth,a.cellWidth,0);
    }
    @Test public void smallGridUsesWholeCardTapAndLargeCellsCanOpenDates(){
        int first=CalendarMath.gregorianToJdn(2027,5,1);
        assertFalse(new MonthWidgetMetrics(first,31,false,212,152).individualDates());
        assertFalse(new MonthWidgetMetrics(first,31,false,360,260).individualDates());
        assertTrue(new MonthWidgetMetrics(first,31,false,540,470).individualDates());
    }
}
