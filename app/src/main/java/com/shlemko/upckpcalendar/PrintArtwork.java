package com.shlemko.upckpcalendar;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import java.io.InputStream;
import java.util.*;

/** Strictly separate, print-only collection. No fallback to historical screen thumbnails. */
final class PrintArtwork {
    private static final String[] IDS={"nativity","baptism","meeting","annunciation","palm","pascha","ascension","pentecost","transfiguration","dormition","nativity_mary","cross","presentation","pokrov","circumcision","nativity_john_baptist","peter_paul","beheading_john"};
    private static final String[] UK={"Різдво Христове","Богоявлення","Стрітення Господнє","Благовіщення","Вхід Господній у Єрусалим","Воскресіння Христове","Вознесіння Господнє","П’ятидесятниця","Преображення Господнє","Успіння Богородиці","Різдво Богородиці","Воздвиження Хреста","Введення в храм Богородиці","Покрова Богородиці","Обрізання Господнє","Різдво Іоана Предтечі","Апостоли Петро і Павло","Усікновення глави Іоана Предтечі"};
    private static final String[] EN={"Nativity of Christ","Theophany","Meeting of the Lord","Annunciation","Entry into Jerusalem","Resurrection of Christ","Ascension","Pentecost","Transfiguration","Dormition of the Theotokos","Nativity of the Theotokos","Exaltation of the Cross","Entry of the Theotokos","Protection of the Theotokos","Circumcision of the Lord","Nativity of John the Forerunner","Apostles Peter and Paul","Beheading of John the Forerunner"};
    private static final List<String> allowed=Arrays.asList(IDS);
    static String title(String id,boolean en){int i=allowed.indexOf(id);return i<0?"":(en?EN:UK)[i];}
    static boolean available(Context ctx,String id){
        if(!allowed.contains(id))return false;
        try(InputStream in=ctx.getAssets().open("print-art/"+id+".webp")){
            BitmapFactory.Options opts=new BitmapFactory.Options();opts.inJustDecodeBounds=true;
            BitmapFactory.decodeStream(in,null,opts);
            return Math.min(opts.outWidth,opts.outHeight)>=1000&&Math.max(opts.outWidth,opts.outHeight)<=5000;
        }catch(Exception e){return false;}
    }
    static Bitmap decode(Context ctx,String id){
        if(!available(ctx,id))return null;
        try(InputStream in=ctx.getAssets().open("print-art/"+id+".webp")){
            return BitmapFactory.decodeStream(in);
        }catch(Exception e){return null;}
    }
}
