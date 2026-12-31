package com.shlemko.upckpcalendar;

import java.util.ArrayList;
import java.util.List;

/** Pair the launcher dimensions; never combine an unrelated minimum width
 * and minimum height into a permanently undersized portrait layout. */
final class WidgetSizePlan {
    static final int MAX_EXACT_VARIANTS=4;
    private WidgetSizePlan(){}
    static final class Size {
        final float width,height;
        Size(float w,float h){width=w;height=h;}
        int w(){return Math.max(1,(int)Math.floor(width));}
        int h(){return Math.max(1,(int)Math.floor(height));}
        boolean same(Size other){return Float.compare(width,other.width)==0&&Float.compare(height,other.height)==0;}
        float area(){return width*height;}
        boolean fits(Size target){return width<=target.width&&height<=target.height;}
    }
    static boolean usable(float x){return Float.isFinite(x)&&x>=32&&x<=2048;}
    private static float positive(int x,int fallback){return usable(x)?x:fallback;}
    private static void add(List<Size> sizes,Size value){
        for(Size size:sizes)if(size.same(value))return;
        sizes.add(value);
    }
    static List<Size> exact(float[][] pairs){
        List<Size> valid=new ArrayList<>();
        if(pairs!=null)for(float[] pair:pairs)if(pair!=null&&pair.length==2&&usable(pair[0])&&usable(pair[1]))
            add(valid,new Size(pair[0],pair[1]));
        if(valid.size()<=MAX_EXACT_VARIANTS)return valid;
        // Typical phones/foldables supply 2–4 sizes. For an unusual launcher
        // with more variants, include a safe minimum for every orientation,
        // then representative largest/tallest/widest layouts. Bounded bitmap
        // and Binder cost; unrepresented sizes still have a fitting layout.
        float minW=Float.MAX_VALUE,minH=Float.MAX_VALUE;
        Size largest=valid.get(0),widest=largest,tallest=largest;
        for(Size s:valid){
            minW=Math.min(minW,s.width);minH=Math.min(minH,s.height);
            if(s.area()>largest.area())largest=s;
            if(s.width>widest.width||s.width==widest.width&&s.height>widest.height)widest=s;
            if(s.height>tallest.height||s.height==tallest.height&&s.width>tallest.width)tallest=s;
        }
        List<Size> result=new ArrayList<>();
        add(result,new Size(minW,minH));add(result,largest);add(result,widest);add(result,tallest);
        return result;
    }
    /** Legacy widget options report width/height ranges across orientations. */
    static Size[] legacy(int minW,int minH,int maxW,int maxH,int defaultW,int defaultH){
        float w=positive(minW,defaultW),h=positive(minH,defaultH);
        float wide=Math.max(w,positive(maxW,(int)w)),tall=Math.max(h,positive(maxH,(int)h));
        return new Size[]{new Size(w,tall),new Size(wide,h)}; // portrait, landscape
    }
}
