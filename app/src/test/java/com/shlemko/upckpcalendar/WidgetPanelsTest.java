package com.shlemko.upckpcalendar;

import org.junit.Test;
import static org.junit.Assert.*;

public class WidgetPanelsTest {
    @Test public void weekOriginIsConfigurable(){
        int monday=CalendarMath.gregorianToJdn(2027,2,1);
        assertEquals(0,WidgetPanels.firstColumn(monday,false));
        assertEquals(1,WidgetPanels.firstColumn(monday,true));
        assertEquals(0,WidgetPanels.firstColumn(monday+6,true));
        assertEquals(6,WidgetPanels.firstColumn(monday+6,false));
    }
    @Test public void disjointReadingsKeepTheirVerseLabels(){
        assertEquals("Мф. 3:13–17",WidgetPanels.reference("Мф3:13-17",false));
        assertEquals("Mt 3:13–17",WidgetPanels.reference("Mt3:13-17",true));
        assertEquals("1Cor 1:18–2:2",WidgetPanels.reference("1Cor1:18-2:2",true));
        assertEquals("Лк. 1:39–49,56",WidgetPanels.reference("Лк1:39-49,56",false));
    }
}
