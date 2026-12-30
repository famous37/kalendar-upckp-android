package com.shlemko.upckpcalendar;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

/** Uses the device's real JsonReader and JSONObject implementations. No user files or notifications. */
@RunWith(AndroidJUnit4.class)
public final class BackupFileTest {
    private static final String V1="{\"format\":\"upckp-calendar\",\"version\":1,\"entries\":[],\"favourites\":[\"01-07\"]}";
    private static final String WEB="{\"format\":\"upckp-calendar\",\"version\":2,\"entries\":[],\"favourites\":[\"01-07\"],"
        +"\"settings\":{\"language\":\"uk\",\"style\":\"julian\",\"church\":true,\"theme\":\"auto\",\"scale\":100,"
        +"\"order\":[\"icons\",\"readings\",\"service\",\"fasting\",\"personal\",\"saints\"],\"hidden\":[\"personal\"],"
        +"\"evening\":false,\"minutes\":1080},\"daily\":{\"minutes\":510},"
        +"\"alerts\":{\"minutes\":600,\"lead\":7,\"great\":true,\"fasts\":false,\"bookmarks\":true,\"personal\":true}}";
    private static BackupData parse(String text)throws IOException{
        return LocalBackup.decode(text.getBytes(StandardCharsets.UTF_8));
    }
    @Test public void compatibleFormatsAndNativeRoundTrip()throws Exception{
        assertNull(parse(V1).options);
        BackupData web=parse(WEB);
        assertNull(web.options.enabled);assertEquals(510,web.options.dailyTime);
        assertEquals(13,web.options.mask);assertEquals(7,web.options.lead);
        assertEquals(29,web.options.exportMask());
        BackupData expanded=parse(WEB.replace("\"personal\":true","\"personal\":false,\"namedays\":true,\"gospel\":true,\"memorial\":true,\"parish\":\"12-25\""));
        assertEquals(245,expanded.options.exportMask());
        assertEquals(expanded.options.alerts,LocalBackup.decode(LocalBackup.encode(expanded)).options.alerts);
        BackupData android=parse(WEB.replace("\"minutes\":510","\"minutes\":510,\"enabled\":true")
                .replace("\"scale\":100","\"scale\":100,\"decor\":false,\"seasonal\":true"));
        BackupData copy=LocalBackup.decode(LocalBackup.encode(android));
        assertEquals(android.options.settings,copy.options.settings);
        assertEquals(android.options.alerts,copy.options.alerts);
        assertEquals(android.options.daily,copy.options.daily);
        assertEquals(android.favourites,copy.favourites);
    }
    @Test public void strictTypesAndVersions()throws Exception{
        for(String bad:new String[]{V1.replace("\"version\":1","\"version\":2"),
                WEB.replace("\"version\":2","\"version\":1"),WEB.replace("\"lead\":7","\"lead\":1,\"lead\":7"),
                WEB.replace("\"minutes\":510","\"minutes\":510,\"enabled\":\"true\""),
                WEB.replace("\"lead\":7","\"lead\":6"),WEB.replace("\"church\":true","\"church\":true,\"extra\":1")}){
            try{parse(bad);fail("Unexpectedly accepted an invalid backup");}
            catch(IOException|IllegalArgumentException expected){/* rejected */}
        }
    }
}
