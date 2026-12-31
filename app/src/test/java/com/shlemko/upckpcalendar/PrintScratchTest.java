package com.shlemko.upckpcalendar;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;

public class PrintScratchTest {
    @Rule public TemporaryFolder temporary=new TemporaryFolder();

    private File file(File parent,String name)throws Exception{
        File f=new File(parent,name);
        Files.write(f.toPath(),new byte[]{1,2,3});
        return f;
    }

    @Test public void nextProcessRetiresOnlyOwnedArtifacts()throws Exception{
        File cache=temporary.newFolder("cache");
        File folder=new PrintScratch.Session().directory(cache);
        File[] stale={
            file(folder,"calendar-preview-123.pdf"),
            file(folder,"calendar-print-234.pdf"),
            file(folder,"calendar-print-navigation-345.pdf"),
            file(folder,"PDFBox456.tmp"),
            file(cache,"calendar-preview-567.pdf"),
            file(cache,"calendar-print-678.pdf"),
            file(cache,"calendar-print-navigation-789.pdf")
        };
        File[] untouched={
            file(cache,"PDFBox890.tmp"), // other users of a generic library name
            file(cache,"photo.pdf"),
            file(cache,"calendar-print-archive.pdf"),
            file(folder,"readme.txt"),
            file(folder,"calendar-print-private.pdf"),
            file(folder,"PDFBox-backup.tmp")
        };
        File notAFile=new File(folder,"calendar-preview-999.pdf");
        assertTrue(notAFile.mkdir());
        File child=file(notAFile,"keep");
        assertEquals(folder,new PrintScratch.Session().directory(cache));
        for(File f:stale)assertFalse("stale "+f,f.exists());
        for(File f:untouched)assertTrue("unrelated "+f,f.isFile());
        assertTrue(child.isFile());
    }

    @Test public void simultaneousFirstUseNeverRetiresActiveWorkerFiles()throws Exception{
        File cache=temporary.newFolder("cache");
        PrintScratch.Session process=new PrintScratch.Session();
        ExecutorService pool=Executors.newFixedThreadPool(8);
        try{
            CountDownLatch start=new CountDownLatch(1);
            List<Future<File>> results=new ArrayList<>();
            for(int i=0;i<32;i++)results.add(pool.submit(()->{
                start.await();
                return File.createTempFile("calendar-preview-",".pdf",process.directory(cache));
            }));
            start.countDown();
            for(Future<File> f:results){
                File active=f.get(10,TimeUnit.SECONDS);
                assertTrue(active.isFile());
                assertEquals(active.getParentFile(),process.directory(cache));
            }
            for(Future<File> f:results)assertTrue(f.get().isFile());
        }finally{pool.shutdownNow();}
    }

    @Test public void cannotFollowNonDirectoryWorkspace()throws Exception{
        File cache=temporary.newFolder("cache");
        File occupied=file(cache,"calendar-print-work");
        try{new PrintScratch.Session().directory(cache);fail("Expected IOException");}
        catch(java.io.IOException expected){}
        assertTrue(occupied.isFile());
    }
}
