package com.shlemko.upckpcalendar;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import java.io.InputStream;
import java.util.*;

/** Strictly separate, print-only collection. No fallback to historical screen thumbnails. */
final class PrintArtwork {
    private static final String[] IDS={"nativity","baptism","meeting","annunciation","palm","pascha","ascension","pentecost","transfiguration","dormition","nativity_mary","cross","presentation","pokrov","circumcision","nativity_john_baptist","peter_paul","beheading_john","triumph_orthodoxy","gregory_palamas","john_climacus","mary_egypt","all_saints","nicholas","archangel_michael","demetrius","protection_cross","lazarus_raising","george","agapitus_kyiv_caves","bartholomew_barnabas","volodymyr","olha","elijah","panteleimon"};
    private static final String[] UK={"Різдво Христове","Богоявлення","Стрітення Господнє","Благовіщення","Вхід Господній у Єрусалим","Воскресіння Христове","Вознесіння Господнє","П’ятидесятниця","Преображення Господнє","Успіння Богородиці","Різдво Богородиці","Воздвиження Хреста","Введення в храм Богородиці","Покрова Богородиці","Обрізання Господнє","Різдво Іоана Предтечі","Апостоли Петро і Павло","Усікновення глави Іоана Предтечі","Торжество Православ’я","Святитель Григорій Палама","Преподобний Іоан Ліствичник","Преподобна Марія Єгипетська","Собор усіх святих","Святитель Миколай Чудотворець","Собор Архістратига Михаїла","Великомученик Димитрій Солунський","Винесення Чесного Хреста","Воскресіння Лазаря","Великомученик Юрій Переможець","Преподобний Агапіт Печерський","Апостоли Варфоломій і Варнава","Рівноапостольний князь Володимир","Рівноапостольна княгиня Ольга","Пророк Ілля","Великомученик і цілитель Пантелеймон"};
    private static final String[] EN={"Nativity of Christ","Theophany","Meeting of the Lord","Annunciation","Entry into Jerusalem","Resurrection of Christ","Ascension","Pentecost","Transfiguration","Dormition of the Theotokos","Nativity of the Theotokos","Exaltation of the Cross","Entry of the Theotokos","Protection of the Theotokos","Circumcision of the Lord","Nativity of John the Forerunner","Apostles Peter and Paul","Beheading of John the Forerunner","Triumph of Orthodoxy","St Gregory Palamas","St John Climacus","St Mary of Egypt","All Saints","St Nicholas the Wonderworker","Synaxis of the Archangel Michael","Great Martyr Demetrius of Thessalonica","Procession of the Precious Cross","Raising of Lazarus","Great Martyr George the Victory-Bearer","Venerable Agapitus of the Kyiv Caves","Apostles Bartholomew and Barnabas","Equal-to-the-Apostles Prince Volodymyr","Equal-to-the-Apostles Princess Olha","Prophet Elijah","Great Martyr and Healer Panteleimon"};
    private static final List<String> allowed=Arrays.asList(IDS);
    static String title(String id,boolean en){int i=allowed.indexOf(id);return i<0?"":(en?EN:UK)[i];}
    /** Print subjects deliberately do not depend on the screen-art filename map. */
    static String fixedSubject(ChurchDate d){
        switch(d.old[1]*100+d.old[2]){
            case 101:return "circumcision";
            case 106:return "baptism";
            case 202:return "meeting";
            case 325:return "annunciation";
            case 423:return "george";
            case 509:case 1206:return "nicholas";
            case 601:return "agapitus_kyiv_caves";
            case 611:return "bartholomew_barnabas";
            case 624:return "nativity_john_baptist";
            case 629:return "peter_paul";
            case 711:return "olha";
            case 715:return "volodymyr";
            case 720:return "elijah";
            case 727:return "panteleimon";
            case 801:return "protection_cross";
            case 806:return "transfiguration";
            case 815:return "dormition";
            case 829:return "beheading_john";
            case 908:return "nativity_mary";
            case 914:return "cross";
            case 1001:return "pokrov";
            case 1026:return "demetrius";
            case 1108:return "archangel_michael";
            case 1121:return "presentation";
            case 1225:return "nativity";
            default:return null;
        }
    }
    static String movableSubject(ChurchDate d){
        switch(d.jdn-d.calendarStyle.pascha(d.civil[0])){
            case -42:return "triumph_orthodoxy";
            case -35:return "gregory_palamas";
            case -21:return "john_climacus";
            case -14:return "mary_egypt";
            case -8:return "lazarus_raising";
            case -7:return "palm";
            case 0:return "pascha";
            case 39:return "ascension";
            case 49:return "pentecost";
            case 56:return "all_saints";
            default:return null;
        }
    }
    static int priority(String id){
        if(id==null)return 0;
        switch(id){
            case "pascha":return 100;
            case "nativity":case "baptism":case "meeting":case "annunciation":
            case "palm":case "ascension":case "pentecost":case "transfiguration":
            case "dormition":case "nativity_mary":case "cross":case "presentation":return 80;
            case "pokrov":case "peter_paul":case "nativity_john_baptist":
            case "beheading_john":case "circumcision":case "volodymyr":return 60;
            default:return 40;
        }
    }
    private static final String[] FORMATS={".webp",".png"};
    private static String assetPath(Context ctx,String id){
        if(!allowed.contains(id))return null;
        for(String extension:FORMATS){
            String path="print-art/"+id+extension;
            try(InputStream in=ctx.getAssets().open(path)){
                BitmapFactory.Options opts=new BitmapFactory.Options();
                opts.inJustDecodeBounds=true;
                BitmapFactory.decodeStream(in,null,opts);
                String expected=extension.equals(".png")?"image/png":"image/webp";
                if(expected.equals(opts.outMimeType)&&Math.min(opts.outWidth,opts.outHeight)>=1000
                    &&Math.max(opts.outWidth,opts.outHeight)<=5000
                    &&(long)opts.outWidth*opts.outHeight<=16000000L)return path;
            }catch(Exception ignored){}
        }
        return null;
    }
    static boolean available(Context ctx,String id){return assetPath(ctx,id)!=null;}
    static Bitmap decode(Context ctx,String id){
        String path=assetPath(ctx,id);
        if(path==null)return null;
        try(InputStream in=ctx.getAssets().open(path)){
            BitmapFactory.Options opts=new BitmapFactory.Options();opts.inPreferredConfig=Bitmap.Config.ARGB_8888;
            return BitmapFactory.decodeStream(in,null,opts);
        }catch(Exception e){return null;}
    }
}
