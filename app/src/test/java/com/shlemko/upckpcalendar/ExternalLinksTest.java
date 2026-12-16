package com.shlemko.upckpcalendar;
import org.junit.Test;
import static org.junit.Assert.*;

public class ExternalLinksTest {
    @Test public void httpsOnly(){
        assertTrue(ExternalLinks.valid("https://commons.wikimedia.org/wiki/File:Icon.jpg"));
        assertTrue(ExternalLinks.valid(ExternalLinks.PRIVACY));
        for(String u:new String[]{"http://example.org","javascript:alert(1)","intent://x","file:///tmp/x","https://","https://user@example.org","https://example.org:80"," https://example.org"})
            assertFalse(u,ExternalLinks.valid(u));
    }
    @Test public void playDoesNotOpenReleaseDownloads(){
        assertTrue(ExternalLinks.allowed(ExternalLinks.PLAY_LISTING,true));
        assertTrue(ExternalLinks.allowed("https://www.oca.org/fs/paschal-cycle",true));
        assertFalse(ExternalLinks.allowed("https://github.com/famous37/kalendar-upckp-android/releases/latest",true));
        assertFalse(ExternalLinks.allowed("https://example.org/app.APK?download=1",true));
        assertFalse(ExternalLinks.allowed("https://example.org/app%2Eapk",true));
        assertTrue(ExternalLinks.allowed("https://github.com/famous37/kalendar-upckp-android/releases/latest",false));
    }
}
