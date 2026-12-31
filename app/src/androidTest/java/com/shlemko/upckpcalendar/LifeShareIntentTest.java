package com.shlemko.upckpcalendar;

import android.content.Context;
import android.content.Intent;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.json.JSONArray;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public final class LifeShareIntentTest {
    @Test public void shareChooserPayloadIsTheWholeReviewedLife(){
        Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();
        for(boolean english:new boolean[]{false,true}){
            String key="@basil";
            JSONArray body=LifeReader.local(context,key,english);
            assertNotNull(body);
            String period=LifePeriods.label(context,key,english);
            assertEquals(english?"c. 329–379":"бл. 329–379",period);
            Intent send=LifeReader.shareIntent(body,period);
            assertEquals(Intent.ACTION_SEND,send.getAction());
            assertEquals("text/plain",send.getType());
            String title=LifeShareText.heading(body.optString(0),period);
            assertEquals(title,send.getStringExtra(Intent.EXTRA_SUBJECT));
            StringBuilder exact=new StringBuilder(title);
            for(int i=1;i<body.length();i++)
                if(!body.optString(i).trim().isEmpty())exact.append("\n\n").append(body.optString(i).trim());
            assertEquals(exact.toString(),send.getStringExtra(Intent.EXTRA_TEXT));
            assertNull(send.getData());
        }
    }
}
