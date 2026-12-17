package com.shlemko.upckpcalendar;

import android.content.Context;
import android.graphics.pdf.PdfRenderer;
import android.os.ParcelFileDescriptor;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.io.*;
import java.util.Locale;
import java.security.MessageDigest;
import android.graphics.Bitmap;
import static org.junit.Assert.*;

/** Opt-in export of real Android-rendered PDFs for external print preflight. */
@RunWith(AndroidJUnit4.class)
public final class CalendarPrintExportTest {
    private static final String[] SUBJECTS = {
        "agapitus_kyiv_caves", "all_saints", "annunciation", "archangel_michael",
        "ascension", "baptism", "bartholomew_barnabas", "beheading_john",
        "circumcision", "cross", "demetrius", "dormition", "elijah", "george",
        "gregory_palamas", "john_climacus", "lazarus_raising", "mary_egypt",
        "meeting", "nativity", "nativity_john_baptist", "nativity_mary",
        "nicholas", "olha", "palm", "panteleimon", "pascha", "pentecost",
        "peter_paul", "pokrov", "presentation", "protection_cross",
        "transfiguration", "triumph_orthodoxy", "volodymyr"
    };
    private static final String[] SHA256 = {
        "0f6302c99eedce6f9fe66301c13c8262439b77c002aa982bd98a631bff9caa86",
        "2a9e1b8b3acf48247f30fed3b726be88318664effbd947cf9070799521608fcc",
        "462fc1c7b812ee750558b08b5246959e76600f1864775279badb8b5e552cd7ab",
        "1853b4982c1874cdf541d7b2f624047a37c9e9d7999d74a74174a1ac40b513e2",
        "7b9cec886a02f4106cc6440e10edf7be5156503e60cb039d8bdfba041f0c3fda",
        "a5e0f43c53ff2a8c99f2230f20173e167322ea911fd4dfc6672121cb8303967d",
        "d7994d564abf879e7a1b0c256ed02014f41853dddb6743fc201f6abe6ef3a162",
        "d4b0cfb6c897f11b97dadee9c76e34e12daba270a414fd1464f5e4f01faef4f6",
        "097018b192f26db604b50947a482801424318c644f3fd06f65f684e5520f58ee",
        "4318ce1b932d4eef461a4dffcc280f10222cb2c96bc290c52a1704e5ff47c212",
        "6f55a0097ba6c5c5a69047241359dc56c9b00cfa93a5a99bdb06f7596261ec44",
        "52d73cd0d435d1d1cf3989174ef2d765697fe59fe46ae0a2fe04fe7647a818dd",
        "28f812f3ca9eff27f3abe03badcc7dfb40cb2c7a7e05cdf42ea46b503bc33063",
        "5022e77a71c4bc27afc8545344dcc192cb144140d22c0cf8f036a70d1e1136b9",
        "3fbae0ed958789fae385f42c2c189dbd8cbb26808c977b8f69ec20273033991f",
        "1ef0fe7210110cd829be06ed7d379d0aafad3015265972fade1114139b2e4ba4",
        "5f3655a9688c406072d62daa0358263494baaa744884bc6ded32cbd192b1b88c",
        "5ae16f35a6a460875380837fc41146817a1013e110cdf14dc6764994993c14f6",
        "438df89367705e9465968e609fb3ddb30bc7069fb3d11e251f24f167b7286866",
        "53ef6ef46b4e11a76bf92963d473b87a54172324bb81cfe3e723037f889e41d6",
        "81146381fd53eecadd6ef9e548b5c047b90bd06d4f662a9864a2ba4074066d15",
        "f65ff541d9f819a6e991e04149ceba8294e0c446dd2b04b2b85d2c4a94dc51a6",
        "cf03141f53d7deef0e79ae33cc0f50b2bac28f3136f15fc05f6833b6fef39320",
        "a31938bfcad13d24b43d85bb1b382f5eb301a9879835d025f46b684ab3b2cef7",
        "7d0fb8086991e7c20916d317b772019ed9b001d437d29de0b529a229872b3891",
        "02458a195115aaed5b17cbc8168bb3d398a0574dba692b3f680965d949675fd7",
        "5d7a74af7769ec550c83964f636c933225b09c69de6014b541ea7b44d1c1b681",
        "06ce99617d1afcf408377e49de7598129c1f9787eddffc3450c3eb0168a81d49",
        "5ec3e03970e27e5ecb2e95669aad975fdda9520ce9960fb279a14a0db36d2b9e",
        "5bd89ccd36daf92964dc823205ce4ec8279901e3a6c0836bbc60a847c3989d66",
        "b35ef25e670246b929dfcd9ada51497967988c115aafe100276608bf36799b43",
        "5336f6a5db480245adf41303e74fa0189d7ebc6a7278e82df6d142a5b58b9f54",
        "d4b421bba344b3ede27f7830a872ab4192fc4bb1462ce08b5082e10eb3ce7f59",
        "3b6162a9da470173cb24e4f510fba1ed8b78177300f9fcb6955b84a376261232",
        "6056fc36255cef9a8f91b5bb088041a66d01c27c70343b79b40cf3e422487d6e"
    };
    private static String sha256(InputStream in) throws Exception {
        MessageDigest digest=MessageDigest.getInstance("SHA-256");
        byte[] buf=new byte[32768]; int n;
        while((n=in.read(buf))!=-1)digest.update(buf,0,n);
        StringBuilder hex=new StringBuilder(64);
        for(byte b:digest.digest())hex.append(String.format(Locale.ROOT,"%02x",b&255));
        return hex.toString();
    }
    @Test public void exportApprovedAnnualPrintSuite() throws Exception {
        // Never run automatically in the ordinary instrumentation suite.
        org.junit.Assume.assumeTrue("Explicit print export required",
            "true".equals(InstrumentationRegistry.getArguments().getString("exportPrintSuite")));
        Context ctx = InstrumentationRegistry.getInstrumentation().getTargetContext();
        assertEquals(35, SUBJECTS.length);
        assertEquals(SUBJECTS.length,SHA256.length);
        for(int i=0;i<SUBJECTS.length;i++){
            String id=SUBJECTS[i];
            assertTrue("Missing or invalid print art: "+id,PrintArtwork.available(ctx,id));
            try(InputStream in=ctx.getAssets().open("print-art/"+id+".webp")){
                assertEquals("Packaged artwork changed: "+id,SHA256[i],sha256(in));
            }
            Bitmap b=PrintArtwork.decode(ctx,id);
            assertNotNull("Cannot decode artwork: "+id,b);
            b.recycle();
        }
        try(InputStream in=ctx.getAssets().open("print-art-attribution.md")){
            assertEquals("Attribution changed","73cf5f8b076553f46d87007924a10e582294e48b47c382b59da3da458c6a0be4",sha256(in));
        }
        // Internal debug-only storage: run-as can read it without relying on emulated shared storage.
        File parent = ctx.getFilesDir();
        assertNotNull("Internal app files unavailable", parent);
        File dir = new File(parent, "calendar-print-qa-2027");
        assertTrue(dir.isDirectory() || dir.mkdirs());
        Locale uk = Locale.forLanguageTag("uk-UA");
        CalendarData data = CalendarData.load(ctx);
        android.net.ConnectivityManager network=ctx.getSystemService(android.net.ConnectivityManager.class);
        long deadline=android.os.SystemClock.elapsedRealtime()+45000;
        while(network.getActiveNetwork()!=null && android.os.SystemClock.elapsedRealtime()<deadline)
            android.os.SystemClock.sleep(250);
        assertEquals(1,android.provider.Settings.Global.getInt(ctx.getContentResolver(),
                android.provider.Settings.Global.AIRPLANE_MODE_ON,0));
        assertNull("PDF suite must run offline",network.getActiveNetwork());
        export(ctx, data, dir, uk, "liturgical-A5.pdf", CalendarPrintPdf.FULL, CalendarPrintPdf.A5, false, -1);
        export(ctx, data, dir, uk, "flip-A5.pdf", CalendarPrintPdf.FLIP, CalendarPrintPdf.A5, true, 14);
        export(ctx, data, dir, uk, "wall-A3.pdf", CalendarPrintPdf.WALL, CalendarPrintPdf.A3, true, 1);
        export(ctx, data, dir, uk, "menologion-A2.pdf", CalendarPrintPdf.CLASSIC, CalendarPrintPdf.A2, true, 1);
        export(ctx, data, dir, uk, "menologion-A1.pdf", CalendarPrintPdf.CLASSIC, CalendarPrintPdf.A1, true, 1);
        exportTypographyMatrix(ctx,data,dir,uk);
        // Exercise real PDF rendering for leap years, a non-leap century and
        // all calendar styles/locales, independently of the golden 2027 suite.
        for(int year:new int[]{2024,2027,2100}){
            for(CalendarStyle style:CalendarStyle.values()){
                for(Locale locale:new Locale[]{uk,Locale.ENGLISH}){
                    for(int paper:new int[]{CalendarPrintPdf.A2,CalendarPrintPdf.A1}){
                        String label=year+"-"+style+"-"+locale.getLanguage()+"-"+paper;
                        CalendarPrintPdf.Options options=new CalendarPrintPdf.Options(
                            year,0,CalendarPrintPdf.CLASSIC,paper,style,locale,true,true);
                        File scratch=File.createTempFile("matrix-", ".pdf",ctx.getCacheDir());
                        try{
                            try(FileOutputStream out=new FileOutputStream(scratch)){
                                try{CalendarPrintPdf.write(ctx,data,options,out);}
                                catch(IllegalArgumentException e){throw new AssertionError("Annual classic matrix: "+label,e);}
                            }
                            assertTrue(label,scratch.length()>1000);
                            try(ParcelFileDescriptor fd=ParcelFileDescriptor.open(scratch,ParcelFileDescriptor.MODE_READ_ONLY);
                                PdfRenderer pdf=new PdfRenderer(fd)){
                                assertEquals(label,1,pdf.getPageCount());
                                try(PdfRenderer.Page page=pdf.openPage(0)){
                                    int[] size=options.size();
                                    assertEquals(label,size[0],page.getWidth());
                                    assertEquals(label,size[1],page.getHeight());
                                }
                            }
                            android.util.Log.i("CalendarPrintQA","PASS "+label);
                        }finally{scratch.delete();}
                    }
                }
            }
        }
        // Monthly editions: cover every approved format plus two-up in both
        // palettes and languages. Rotate years/styles to exercise leap and
        // century boundaries without repeating the annual classic matrix.
        int[][] variants={
            {CalendarPrintPdf.FULL,CalendarPrintPdf.A5},
            {CalendarPrintPdf.FLIP,CalendarPrintPdf.A5},
            {CalendarPrintPdf.WALL,CalendarPrintPdf.A3},
            {CalendarPrintPdf.CLASSIC,CalendarPrintPdf.A2},
            {CalendarPrintPdf.CLASSIC,CalendarPrintPdf.A1},
            {CalendarPrintPdf.FLIP,CalendarPrintPdf.TWO_UP}
        };
        int[] years={2024,2027,2100};
        CalendarStyle[] styles=CalendarStyle.values();
        assertEquals("Three supported calendar styles",3,styles.length);
        for(int i=0;i<variants.length;i++){
            for(int v=0;v<2;v++){
                int k=(i+v)%years.length;
                CalendarPrintPdf.Options options=new CalendarPrintPdf.Options(
                    years[k],2,variants[i][0],variants[i][1],styles[k],
                    v==0?uk:Locale.ENGLISH,v==0,v!=0);
                int count=options.mode==CalendarPrintPdf.FULL?-1:
                    options.mode==CalendarPrintPdf.FLIP&&options.paper!=CalendarPrintPdf.TWO_UP?2:1;
                assertVariant(ctx,data,options,count);
            }
        }
        // December/January boundaries and the next leap-year February in the
        // supported ten-year window, beyond the reference calendar.
        for (int[] ym : new int[][]{{2026,12},{2027,1},{2028,2},{2035,12}}) {
            for (CalendarStyle style : styles) {
                boolean english=ym[0]%2==0;
                CalendarPrintPdf.Options options=new CalendarPrintPdf.Options(
                        ym[0],ym[1],CalendarPrintPdf.FULL,CalendarPrintPdf.A5,style,
                        english?Locale.ENGLISH:uk,false,!english);
                assertVariant(ctx,data,options,-1);
            }
        }
        // Also validate grayscale for actual annual icon-bearing editions.
        for(int i=1;i<=4;i++){
            CalendarPrintPdf.Options options=new CalendarPrintPdf.Options(
                2027,0,variants[i][0],variants[i][1],CalendarStyle.JULIAN,uk,true,false);
            assertVariant(ctx,data,options,i==1?14:1);
        }
        assertNull("PDF suite regained network during export",ctx.getSystemService(
                android.net.ConnectivityManager.class).getActiveNetwork());
    }
    /** The other 15 annual exports plus three independently inspectable samples.
     * The original five Ukrainian colour files are reused, not generated twice. */
    private void exportTypographyMatrix(Context ctx,CalendarData data,File baseline,Locale uk)throws Exception{
        File matrix=new File(baseline,"typography");
        assertTrue(matrix.isDirectory()||matrix.mkdirs());
        int[][] kinds={{CalendarPrintPdf.FULL,CalendarPrintPdf.A5},{CalendarPrintPdf.FLIP,CalendarPrintPdf.A5},
            {CalendarPrintPdf.WALL,CalendarPrintPdf.A3},{CalendarPrintPdf.CLASSIC,CalendarPrintPdf.A2},
            {CalendarPrintPdf.CLASSIC,CalendarPrintPdf.A1}};
        String[] names={"liturgical-A5","flip-A5","wall-A3","menologion-A2","menologion-A1"};
        for(Locale locale:new Locale[]{uk,Locale.ENGLISH})for(boolean color:new boolean[]{true,false}){
            if(locale.equals(uk)&&color)continue;
            for(int i=0;i<kinds.length;i++){
                CalendarPrintPdf.Options options=new CalendarPrintPdf.Options(2027,0,kinds[i][0],kinds[i][1],
                    CalendarStyle.JULIAN,locale,i!=0,color);
                writeMatrix(ctx,data,matrix,locale.getLanguage()+"-"+(color?"color":"mono")+"-"+names[i],options,i==1?14:i==0?-1:1);
            }
        }
        writeMatrix(ctx,data,matrix,"extra-2028-02-uk-revised-mono-liturgical-A5",
            new CalendarPrintPdf.Options(2028,2,CalendarPrintPdf.FULL,CalendarPrintPdf.A5,CalendarStyle.REVISED_JULIAN,uk,false,false),-1);
        writeMatrix(ctx,data,matrix,"extra-2028-02-en-gregorian-color-flip-A5",
            new CalendarPrintPdf.Options(2028,2,CalendarPrintPdf.FLIP,CalendarPrintPdf.A5,CalendarStyle.GREGORIAN,Locale.ENGLISH,true,true),2);
        writeMatrix(ctx,data,matrix,"extra-2026-12-en-julian-mono-menologion-A2",
            new CalendarPrintPdf.Options(2026,12,CalendarPrintPdf.CLASSIC,CalendarPrintPdf.A2,CalendarStyle.JULIAN,Locale.ENGLISH,true,false),1);
    }
    private void writeMatrix(Context ctx,CalendarData data,File parent,String label,
            CalendarPrintPdf.Options options,int pageCount)throws Exception{
        File file=new File(parent,label+".pdf");
        try(FileOutputStream out=new FileOutputStream(file)){CalendarPrintPdf.write(ctx,data,options,out);}
        assertTrue(label,file.length()>1000);
        try(ParcelFileDescriptor fd=ParcelFileDescriptor.open(file,ParcelFileDescriptor.MODE_READ_ONLY);
            PdfRenderer pdf=new PdfRenderer(fd)){
            int n=pdf.getPageCount();
            if(pageCount>0)assertEquals(label,pageCount,n);
            else assertTrue(label,n>=3);
            for(int i=0;i<n;i++)try(PdfRenderer.Page page=pdf.openPage(i)){
                int[] size=options.size();
                assertEquals(label,size[0],page.getWidth());assertEquals(label,size[1],page.getHeight());
                // Exercise PDFium on every Android-generated page as well as
                // the independent host-side text and glyph audits.
                float scale=300f/Math.max(size[0],size[1]);
                Bitmap b=Bitmap.createBitmap(Math.max(1,Math.round(size[0]*scale)),
                    Math.max(1,Math.round(size[1]*scale)),Bitmap.Config.ARGB_8888);
                try{
                    b.eraseColor(android.graphics.Color.WHITE);
                    page.render(b,null,null,PdfRenderer.Page.RENDER_MODE_FOR_PRINT);
                    boolean ink=false;
                    for(int y=1;!ink&&y<b.getHeight();y+=2)for(int x=1;x<b.getWidth();x+=2){
                        if((b.getPixel(x,y)&0xffffff)<0xf0f0f0){ink=true;break;}
                    }
                    assertTrue(label+" blank page "+(i+1),ink);
                }finally{b.recycle();}
            }
            android.util.Log.i("CalendarPrintQA","TYPOGRAPHY "+label+" pages="+n+" rendered_with=Android_PdfRenderer");
        }
    }
    private void assertVariant(Context ctx,CalendarData data,CalendarPrintPdf.Options options,int count) throws Exception {
        String label=options.year+"-"+options.month+"-"+options.style+"-"+options.locale.getLanguage()+
            "-"+options.mode+"-"+options.paper+"-art="+options.art+"-color="+options.color;
        File scratch=File.createTempFile("print-variant-", ".pdf",ctx.getCacheDir());
        try{
            try(FileOutputStream out=new FileOutputStream(scratch)){
                CalendarPrintPdf.write(ctx,data,options,out);
            }
            assertTrue(label,scratch.length()>1000);
            try(ParcelFileDescriptor fd=ParcelFileDescriptor.open(scratch,ParcelFileDescriptor.MODE_READ_ONLY);
                PdfRenderer pdf=new PdfRenderer(fd)){
                if(count>0)assertEquals(label,count,pdf.getPageCount());
                else assertTrue(label,pdf.getPageCount()>=3);
                int[] size=options.size();
                for(int i=0;i<pdf.getPageCount();i++){
                    try(PdfRenderer.Page page=pdf.openPage(i)){
                        assertEquals(label,size[0],page.getWidth());
                        assertEquals(label,size[1],page.getHeight());
                        Bitmap bitmap=Bitmap.createBitmap(Math.max(1,size[0]/2),Math.max(1,size[1]/2),Bitmap.Config.ARGB_8888);
                        try{
                            bitmap.eraseColor(android.graphics.Color.WHITE);
                            page.render(bitmap,null,null,PdfRenderer.Page.RENDER_MODE_FOR_PRINT);
                            boolean hasInk=false;
                            int maxChroma=0;
                            int[] row=new int[bitmap.getWidth()];
                            for(int y=0;y<bitmap.getHeight();y++){
                                bitmap.getPixels(row,0,row.length,0,y,row.length,1);
                                for(int pixel:row){
                                    int r=(pixel>>>16)&255,g=(pixel>>>8)&255,b=pixel&255;
                                    if(Math.min(r,Math.min(g,b))<245)hasInk=true;
                                    maxChroma=Math.max(maxChroma,Math.max(r,Math.max(g,b))-Math.min(r,Math.min(g,b)));
                                }
                            }
                            assertTrue(label+" blank page "+(i+1),hasInk);
                            if(!options.color)assertTrue(label+" colored pixels on page "+(i+1)+": "+maxChroma,maxChroma<=2);
                        }finally{bitmap.recycle();}
                    }
                }
            }
            android.util.Log.i("CalendarPrintQA","PASS "+label);
        }finally{scratch.delete();}
    }
    private void export(Context ctx, CalendarData data, File dir, Locale locale,
                        String name, int mode, int paper, boolean art, int count) throws Exception {
        CalendarPrintPdf.Options opts = new CalendarPrintPdf.Options(2027, 0, mode, paper,
            CalendarStyle.JULIAN, locale, art, true);
        File target = new File(dir, name);
        assertFalse("Remove previous exports before a fresh run: " + target, target.exists());
        File temp = File.createTempFile("print-qa-", ".tmp", dir);
        long started = android.os.SystemClock.elapsedRealtime();
        try {
            try (FileOutputStream out = new FileOutputStream(temp)) {
                CalendarPrintPdf.write(ctx, data, opts, out);
                out.getFD().sync();
            }
            android.util.Log.i("CalendarPrintQA","EXPORT "+name+" bytes="+temp.length()
                    +" elapsedMs="+(android.os.SystemClock.elapsedRealtime()-started)
                    +" pssKiB="+android.os.Debug.getPss());
            assertTrue("PDF is empty: " + name, temp.length() > 1000);
            try (ParcelFileDescriptor fd = ParcelFileDescriptor.open(temp, ParcelFileDescriptor.MODE_READ_ONLY);
                 PdfRenderer pdf = new PdfRenderer(fd)) {
                if (count > 0) assertEquals(name, count, pdf.getPageCount());
                else assertTrue(name, pdf.getPageCount() >= 3);
                int[] size = opts.size();
                for (int i = 0; i < pdf.getPageCount(); i++) {
                    try (PdfRenderer.Page page = pdf.openPage(i)) {
                        assertEquals(name, size[0], page.getWidth());
                        assertEquals(name, size[1], page.getHeight());
                        Bitmap bitmap=Bitmap.createBitmap(Math.max(1,size[0]/2),Math.max(1,size[1]/2),Bitmap.Config.ARGB_8888);
                        try{
                            bitmap.eraseColor(android.graphics.Color.WHITE);
                            page.render(bitmap,null,null,PdfRenderer.Page.RENDER_MODE_FOR_PRINT);
                            boolean hasInk=false;
                            int[] row=new int[bitmap.getWidth()];
                            for(int y=0;y<bitmap.getHeight()&&!hasInk;y++){
                                bitmap.getPixels(row,0,row.length,0,y,row.length,1);
                                for(int pixel:row)if((pixel&0x00ffffff)!=0x00ffffff){hasInk=true;break;}
                            }
                            assertTrue("Blank rendered page: "+name+" #"+(i+1),hasInk);
                        }finally{bitmap.recycle();}
                    }
                }
            }
            assertTrue("Cannot publish complete PDF: " + name, temp.renameTo(target));
        } finally {
            if (temp.exists()) temp.delete();
        }
    }
}
