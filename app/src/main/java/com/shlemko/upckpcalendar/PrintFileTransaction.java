package com.shlemko.upckpcalendar;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/** File-level checks for a generated PDF. The destination is not opened until
 * the prepared private file has passed format and byte-identity checks. */
final class PrintFileTransaction {
    private PrintFileTransaction(){}
    static final class Fingerprint {
        final long bytes;
        final String sha256;
        Fingerprint(long bytes,String sha256){this.bytes=bytes;this.sha256=sha256;}
        boolean same(Fingerprint other){return other!=null&&bytes==other.bytes&&sha256.equals(other.sha256);}
    }
    static Fingerprint inspect(File file)throws IOException{
        try(RandomAccessFile pdf=new RandomAccessFile(file,"r")){
            if(pdf.length()<16)throw new IOException("Empty or incomplete PDF");
            byte[] start=new byte[5];pdf.readFully(start);
            if(!"%PDF-".equals(new String(start,StandardCharsets.US_ASCII)))throw new IOException("Invalid PDF signature");
            int size=(int)Math.min(pdf.length(),2048L);
            byte[] end=new byte[size];pdf.seek(pdf.length()-size);pdf.readFully(end);
            if(!new String(end,StandardCharsets.ISO_8859_1).trim().endsWith("%%EOF"))
                throw new IOException("Missing PDF end marker");
        }
        try(InputStream input=new BufferedInputStream(new FileInputStream(file))){return transfer(input,null);}
    }
    static void require(File file,Fingerprint expected)throws IOException{
        if(!expected.same(inspect(file)))throw new IOException("Prepared PDF changed");
    }
    /** Both streams are owned by the caller, which must close the writer
     * before reading back the exact destination through its provider. */
    static void copy(File file,Fingerprint expected,OutputStream output)throws IOException{
        if(output==null)throw new IOException("No PDF output stream");
        try(InputStream input=new BufferedInputStream(new FileInputStream(file))){
            if(!expected.same(transfer(input,output)))throw new IOException("PDF copy did not match the prepared file");
        }
    }
    static void verify(InputStream input,Fingerprint expected)throws IOException{
        if(input==null||!expected.same(transfer(input,null)))throw new IOException("Saved PDF differs from prepared file");
    }
    private static Fingerprint transfer(InputStream input,OutputStream output)throws IOException{
        MessageDigest digest;
        try{digest=MessageDigest.getInstance("SHA-256");}catch(NoSuchAlgorithmException unavailable){throw new IOException(unavailable);}
        long bytes=0;byte[] buffer=new byte[65536];
        for(int n;(n=input.read(buffer))!=-1;){
            if(Thread.currentThread().isInterrupted())throw new InterruptedIOException("PDF operation cancelled");
            if(n==0)continue;
            digest.update(buffer,0,n);bytes+=n;
            if(output!=null)output.write(buffer,0,n);
        }
        StringBuilder hex=new StringBuilder(64);
        for(byte b:digest.digest()){hex.append(Character.forDigit((b>>>4)&15,16));hex.append(Character.forDigit(b&15,16));}
        return new Fingerprint(bytes,hex.toString());
    }
}
