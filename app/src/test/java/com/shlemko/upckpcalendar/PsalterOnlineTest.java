package com.shlemko.upckpcalendar;

import org.junit.Test;
import static org.junit.Assert.*;

public class PsalterOnlineTest {
    @Test public void septuagintPsalmsRemainInTheSameLanguageAndChapter(){
        for(boolean en:new boolean[]{false,true}){
            for(int n=1;n<=150;n++){
                assertEquals("https://famous37.github.io/bibliia-upckp-android/#read/27/"+n+"?lang="+(en?"en":"uk"),
                    PsalterOnline.url(n,en));
            }
            for(int n:new int[]{Integer.MIN_VALUE,-1,0,151,Integer.MAX_VALUE})
                assertEquals("",PsalterOnline.url(n,en));
        }
    }
}
