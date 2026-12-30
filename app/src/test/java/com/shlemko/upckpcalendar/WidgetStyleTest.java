package com.shlemko.upckpcalendar;
import org.junit.Test;
import static org.junit.Assert.*;
public class WidgetStyleTest {
    @Test public void themesAndSizesRoundTripIndependently(){
        for(int t=0;t<4;t++)for(int s=0;s<6;s++){
            WidgetStyle x=new WidgetStyle(t,s);
            WidgetStyle y=WidgetStyle.decode(x.encode());
            assertEquals(t,y.theme);assertEquals(s,y.scale);
            assertEquals(t==0?3:t,y.palette(3));
            assertEquals(new float[]{1.7f,.9f,1f,1.1f,1.25f,1.5f}[s],y.multiplier(1.7f),.001f);
        }
    }
    @Test public void invalidPreferencesFallBack(){
        for(int invalid:new int[]{-1,6,19,36,41,Integer.MAX_VALUE})assertEquals(0,WidgetStyle.decode(invalid).encode());
    }
}
