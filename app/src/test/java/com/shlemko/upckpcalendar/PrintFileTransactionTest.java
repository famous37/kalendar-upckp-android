package com.shlemko.upckpcalendar;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;

public final class PrintFileTransactionTest {
    @Rule public TemporaryFolder temporary=new TemporaryFolder();
    private static final byte[] PDF="%PDF-1.4\n1 0 obj\n<<>>\nendobj\n%%EOF\n".getBytes(StandardCharsets.US_ASCII);
    private File file(String name,byte[] bytes)throws Exception{
        File f=temporary.newFile(name);Files.write(f.toPath(),bytes);return f;
    }
    @Test public void sourceSignatureAndEndMarkerAreRequired()throws Exception{
        for(byte[] bytes:new byte[][]{new byte[0],"Not a PDF\n%%EOF".getBytes(StandardCharsets.US_ASCII),
                "%PDF-1.4\ntruncated".getBytes(StandardCharsets.US_ASCII)}){
            File bad=File.createTempFile("bad",".pdf",temporary.getRoot());
            Files.write(bad.toPath(),bytes);
            try{PrintFileTransaction.inspect(bad);fail("Invalid source accepted");}catch(IOException expected){}
        }
        assertEquals(PDF.length,PrintFileTransaction.inspect(file("complete.pdf",PDF)).bytes);
    }
    @Test public void byteIdentityIsVerifiedAfterTheDestinationWriterCloses()throws Exception{
        File source=file("ready.pdf",PDF);PrintFileTransaction.Fingerprint expected=PrintFileTransaction.inspect(source);
        ByteArrayOutputStream destination=new ByteArrayOutputStream();
        PrintFileTransaction.copy(source,expected,destination);destination.close();
        PrintFileTransaction.verify(new ByteArrayInputStream(destination.toByteArray()),expected);
        byte[] altered=destination.toByteArray();altered[10]^=1;
        try{PrintFileTransaction.verify(new ByteArrayInputStream(altered),expected);fail("Changed destination accepted");}catch(IOException correct){}
        try{PrintFileTransaction.verify(new ByteArrayInputStream(new byte[0]),expected);fail("Empty destination accepted");}catch(IOException correct){}
    }
    @Test public void changedPreparedFileCannotBeAcceptedAsTheOriginal()throws Exception{
        File f=file("pending.pdf",PDF);PrintFileTransaction.Fingerprint expected=PrintFileTransaction.inspect(f);
        byte[] altered=PDF.clone();altered[10]^=1;Files.write(f.toPath(),altered);
        try{PrintFileTransaction.require(f,expected);fail("Changed staged file accepted");}catch(IOException correct){}
    }
    @Test public void cancellationOrProviderFailureIsNotACorrectCopy()throws Exception{
        File source=file("source.pdf",PDF);PrintFileTransaction.Fingerprint expected=PrintFileTransaction.inspect(source);
        try{PrintFileTransaction.copy(source,expected,new OutputStream(){@Override public void write(int n)throws IOException{throw new IOException("Full provider");}});fail("Provider error ignored");}catch(IOException correct){}
        Thread.currentThread().interrupt();
        try{PrintFileTransaction.inspect(source);fail("Cancellation ignored");}catch(InterruptedIOException correct){}
        finally{Thread.interrupted();}
    }
    @Test public void pendingPickerFileCanBeResolvedWithoutRetiringTheNewProcessCache()throws Exception{
        File cache=temporary.newFolder("cache");
        File dir=new PrintScratch.Session().directory(cache);
        File ready=File.createTempFile("calendar-print-",".pdf",dir);Files.write(ready.toPath(),PDF);
        assertEquals(ready,PrintScratch.prepared(cache,ready.getName()));
        assertTrue(ready.exists());
        for(String invalid:new String[]{"../"+ready.getName(),"calendar-preview-123.pdf","calendar-print-../x.pdf","does-not-exist.pdf",null}){
            try{PrintScratch.prepared(cache,invalid);fail("Unowned path accepted: "+invalid);}catch(IOException expected){}
        }
        assertTrue(ready.exists());
    }
}
