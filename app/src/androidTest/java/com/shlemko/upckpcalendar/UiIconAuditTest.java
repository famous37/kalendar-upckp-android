package com.shlemko.upckpcalendar;

import android.content.ContentValues;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.io.OutputStream;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Comparator;
import static org.junit.Assert.*;

/** Draw every navigation and action vector using Android, with both theme palettes. */
@RunWith(AndroidJUnit4.class)
public class UiIconAuditTest {
    @Test public void vectorsAreVisibleContainedAndRecognizableAt24Dp() throws Exception {
        Context ctx=InstrumentationRegistry.getInstrumentation().getTargetContext();
        ArrayList<Field> icons=new ArrayList<>();
        for(Field f:R.drawable.class.getFields())if(f.getName().startsWith("ic_"))icons.add(f);
        icons.sort(Comparator.comparing(Field::getName));
        assertEquals("30 interface outlines and the system notification silhouette",31,icons.size());
        int side=96, cols=5, rows=(icons.size()+cols-1)/cols;
        Paint label=new Paint(Paint.ANTI_ALIAS_FLAG);label.setTextSize(13);label.setTextAlign(Paint.Align.CENTER);
        for(boolean dark:new boolean[]{false,true}){
            int bg=Color.parseColor(ThemeTokens.surface(dark)),ink=Color.parseColor(ThemeTokens.ink(dark));
            Bitmap atlas=Bitmap.createBitmap(cols*164,rows*126,Bitmap.Config.ARGB_8888);
            try {
                Canvas out=new Canvas(atlas);out.drawColor(bg);label.setColor(ink);
                for(int i=0;i<icons.size();i++){
                    Field f=icons.get(i);String name=f.getName();
                    Drawable art=ctx.getDrawable(f.getInt(null)).mutate();
                    assertNotNull(name,art);
                    assertEquals(name,Math.round(24*ctx.getResources().getDisplayMetrics().density),art.getIntrinsicWidth());
                    assertEquals(name,art.getIntrinsicWidth(),art.getIntrinsicHeight());
                    Bitmap swatch=Bitmap.createBitmap(side,side,Bitmap.Config.ARGB_8888);
                    try {
                        art.setTint(ink);art.setBounds(0,0,side,side);art.draw(new Canvas(swatch));
                        int pixels=0,left=side,top=side,right=-1,bottom=-1;
                        for(int y=0;y<side;y++)for(int x=0;x<side;x++){
                            if(Color.alpha(swatch.getPixel(x,y))<32)continue;
                            pixels++;left=Math.min(left,x);top=Math.min(top,y);right=Math.max(right,x);bottom=Math.max(bottom,y);
                        }
                        assertTrue(name+" invisible",pixels>=100);
                        assertTrue(name+" clipped by viewport",left>=2&&top>=2&&right<side-2&&bottom<side-2);
                        if(!name.equals("ic_notification")){
                            // Measure the painted bounds on Android, not just the XML viewport.
                            // Preserve room for asymmetric icon silhouettes and their antialiasing.
                            assertTrue(name+" optically displaced",
                                Math.abs(left+right-(side-1))<=18&&Math.abs(top+bottom-(side-1))<=18);
                        }
                        int x=(i%cols)*164,y=(i/cols)*126;
                        out.drawBitmap(swatch,x+34,y+5,null);
                        out.drawText(name.substring(3),x+82,y+113,label);
                    }finally{swatch.recycle();}
                }
                if(Build.VERSION.SDK_INT>=29)save(ctx,atlas,"ui-icon-atlas-"+(dark?"dark":"light")+".png");
            }finally{atlas.recycle();}
        }
        android.util.Log.i("PersonalCalendarQA","Calendar drawable inventory="+icons.size()+" theme proof=light,dark");
    }
    private static void save(Context ctx,Bitmap atlas,String name)throws Exception{
        ContentValues values=new ContentValues();
        values.put(MediaStore.Images.Media.DISPLAY_NAME,name);
        values.put(MediaStore.Images.Media.MIME_TYPE,"image/png");
        values.put(MediaStore.Images.Media.RELATIVE_PATH,"Pictures/KalendarThemeQA");
        Uri uri=ctx.getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values);
        assertNotNull(uri);
        try(OutputStream out=ctx.getContentResolver().openOutputStream(uri)){
            assertNotNull(out);
            assertTrue(atlas.compress(Bitmap.CompressFormat.PNG,100,out));
        }
    }
}
