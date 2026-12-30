package com.shlemko.upckpcalendar;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.zip.ZipEntry;
import org.junit.Test;
import static org.junit.Assert.*;

public class OfflineIntegrityTest {
    @Test public void streamingChecksAgainstInstalledPackage()throws Exception{
        ZipEntry reference=new ZipEntry("assets/test");
        reference.setSize(9);reference.setCrc(0xcbf43926L);
        byte[] buffer=new byte[2];
        byte[] content="123456789".getBytes("UTF-8");
        assertEquals(9,(int)OfflineIntegrity.check(new ByteArrayInputStream(content),buffer,reference));
        assertEquals(9,(int)OfflineIntegrity.check(new ByteArrayInputStream(content),buffer,null));
        for(String bad:new String[]{"","123","023456789"}){
            boolean rejected=false;
            try{OfflineIntegrity.check(new ByteArrayInputStream(bad.getBytes("UTF-8")),buffer,reference);}
            catch(IOException expected){rejected=true;}
            assertTrue(rejected);
        }
    }
}
