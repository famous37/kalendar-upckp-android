package com.shlemko.upckpcalendar;

import org.junit.Test;
import java.util.Locale;
import static org.junit.Assert.*;

public class ControlPressColorsTest {
    private static int rgb(String hex){return (int)Long.parseLong("ff"+hex.substring(1),16);}
    private static String hex(int color){return String.format(Locale.ROOT,"#%06X",color&0xffffff);}
    @Test public void filledBadgeDarkensItsOwnHueWithoutChangingOpacity(){
        assertEquals(0xff312126,ControlPressColors.pressed(0xff38262c,0xffddc39d));
        assertEquals(0xffd3cabd,ControlPressColors.pressed(0xfff0e6d7,0xff602b3a));
        assertEquals(0xff542533,ControlPressColors.pressed(0xff602b3a,0xffffffff));
        assertEquals(0xff312126,ControlPressColors.pressed(0xff38262c,0xff48a070));
        assertEquals(0x80312126,ControlPressColors.pressed(0x8038262c,0xffddc39d));
    }
    @Test public void transparentControlsUseOnlyOneAccentTintAndHoverIsGentler(){
        assertEquals(0x18602b3a,ControlPressColors.pressed(0,0xff602b3a));
        assertEquals(0x0c602b3a,ControlPressColors.hovered(0,0xff602b3a));
        assertEquals(0xff342329,ControlPressColors.hovered(0xff38262c,0xffddc39d));
    }
    @Test public void pressedActionTextAndActiveBadgeRemainLegibleInBothPalettes(){
        for(boolean dark:new boolean[]{false,true}){
            int accent=rgb(ThemeTokens.accent(dark));
            String action=hex(ControlPressColors.pressed(rgb(ThemeTokens.actionFill(dark)),accent));
            assertTrue("Pressed action text contrast",ThemeTokens.contrastRatio(action,ThemeTokens.actionInk(dark))>=4.5);
            String badge=hex(ControlPressColors.pressed(rgb(ThemeTokens.badge(dark)),accent));
            assertTrue("Pressed badge glyph contrast",ThemeTokens.contrastRatio(badge,ThemeTokens.accent(dark))>=4.5);
        }
    }
}
