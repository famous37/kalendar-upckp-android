package com.shlemko.upckpcalendar;

import java.io.IOException;
import java.io.InputStream;
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;

/** Detect truncated or damaged installed files without decoding images or loading whole books. */
final class OfflineIntegrity {
    private OfflineIntegrity(){}
    static long check(InputStream in,byte[] buffer,ZipEntry expected)throws IOException,InterruptedException{
        if(buffer.length==0)throw new IllegalArgumentException();
        CRC32 sum=new CRC32();
        long size=0;
        int n;
        while((n=in.read(buffer))!=-1){
            if(Thread.currentThread().isInterrupted())throw new InterruptedException();
            if(n==0)throw new IOException("Empty read");
            size+=n;
            sum.update(buffer,0,n);
        }
        if(size==0)throw new IOException("Empty asset");
        if(expected!=null&&(size!=expected.getSize()||sum.getValue()!=expected.getCrc()))
            throw new IOException("Asset size or CRC mismatch");
        return size;
    }
}
