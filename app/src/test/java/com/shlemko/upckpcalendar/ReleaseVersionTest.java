package com.shlemko.upckpcalendar;
import org.junit.Test;
import static org.junit.Assert.*;
public class ReleaseVersionTest{
    @Test public void semanticOrdering(){
        assertTrue(ReleaseVersion.parse("v4.1.0-beta.10").compareTo(ReleaseVersion.parse("4.1.0-beta.4"))>0);
        assertTrue(ReleaseVersion.parse("4.1.0").compareTo(ReleaseVersion.parse("4.1.0-rc.2"))>0);
        assertTrue(ReleaseVersion.parse("4.0.9").compareTo(ReleaseVersion.parse("4.1.0-beta.1"))<0);
        assertNull(ReleaseVersion.parse("latest"));assertNull(ReleaseVersion.parse("v4.1"));
    }
}
