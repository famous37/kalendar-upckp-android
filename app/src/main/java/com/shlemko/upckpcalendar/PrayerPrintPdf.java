package com.shlemko.upckpcalendar;

import android.content.Context;
import android.graphics.*;
import android.graphics.pdf.PdfDocument;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import java.io.*;
import java.util.*;

/** Selectable-text Orthodox prayerbook in the established calendar book
 * template, using the same ornaments, page flow and navigation writer.
 * The model contains only already validated/authorized prayer text. */
final class PrayerPrintPdf {
    static final int A5=0,A4=1;
    static final String WIKI_ATTRIBUTION="Wikisource contributors · revision 5667455",CC_LICENSE="CC BY-SA 4.0";
    private static final String COLOPHON="colophon";
    static final class Block {
        final String type,text;
        Block(String type,String text){
            if(!Arrays.asList("text","heading","rubric").contains(type)||text==null||text.trim().isEmpty())
                throw new IllegalArgumentException("Invalid prayer block");
            this.type=type;this.text=text;
        }
    }
    static final class Section {
        final String id,title;final List<Block> blocks;
        Section(String id,String title,List<Block> blocks){
            this.id=identity(id);this.title=label(title);this.blocks=immutable(blocks);
        }
    }
    static final class Entry {
        final String id,title;final List<Section> sections;
        Entry(String id,String title,List<Section> sections){
            this.id=identity(id);this.title=label(title);this.sections=immutable(sections);
            Set<String> seen=new HashSet<>();for(Section x:sections)
                if(!seen.add(x.id))throw new IllegalArgumentException("Duplicate section");
        }
    }
    static final class Group {
        final String id,title;final List<Entry> entries;
        Group(String id,String title,List<Entry> entries){
            this.id=identity(id);this.title=label(title);this.entries=immutable(entries);
        }
    }
    static final class Edition {
        final String language;final boolean en;final List<Group> groups;final List<String> credits;
        Edition(String language,boolean en,List<Group> groups,List<String> credits){
            if(!Arrays.asList("uk","en","cu","cu-uk").contains(language))throw new IllegalArgumentException("Invalid prayerbook language");
            this.language=language;this.en=en;this.groups=immutable(groups);this.credits=immutable(credits);
            Set<String> gids=new HashSet<>(),eids=new HashSet<>();
            for(Group g:groups){if(!gids.add(g.id))throw new IllegalArgumentException("Duplicate category");
                for(Entry e:g.entries)if(!eids.add(e.id))throw new IllegalArgumentException("Duplicate prayer");}
            for(String credit:credits)label(credit);
        }
    }
    private static String identity(String s){if(s==null||!s.matches("[a-z0-9][a-z0-9-]{0,95}"))throw new IllegalArgumentException("Invalid prayer identity");return s;}
    private static String label(String s){if(s==null||s.trim().isEmpty())throw new IllegalArgumentException("Empty prayer label");return s;}
    private static <T> List<T> immutable(List<T> rows){
        if(rows==null||rows.isEmpty())throw new IllegalArgumentException("Empty prayer edition");
        for(T row:rows)if(row==null)throw new IllegalArgumentException("Invalid prayer edition row");
        return Collections.unmodifiableList(new ArrayList<>(rows));
    }
    private static String groupKey(Group g){return "category-"+g.id;}
    private static String entryKey(Entry e){return "prayer-"+e.id;}
    private static String sectionKey(Entry e,Section s){return "section-"+e.id+"-"+s.id;}
    private static final float MARGIN=28,TOP=39,BOTTOM=32;
    private final Context ctx;private final Edition edition;private final int w,h,paper;
    private final Locale locale;
    private final PdfDocument doc=new PdfDocument();
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final Typeface serif,serifBold;
    private final TextPaint linePaint;
    private final int ink=0xff302923,wine=0xff5b1b28,red=0xff60242d,gold=0xffa47b40,rule=0xffd3c8b6,green=0xff52664b;
    private final int quiet=0xff665a51;
    private final PdfBookNavigation nav;
    private final List<List<TocRow>> contents;
    private PdfDocument.Page page;private Canvas c;private int n;private float y;private boolean drawingContents;
    private static final class TocRow {
        final String id,title;final int depth;
        TocRow(String id,String title,int depth){this.id=id;this.title=title;this.depth=depth;}
    }
    private PrayerPrintPdf(Context context,Edition edition,int paper){
        if(paper!=A5&&paper!=A4)throw new IllegalArgumentException("Prayerbook paper size");
        ctx=context;this.edition=edition;this.paper=paper;
        w=paper==A5?420:595;h=paper==A5?595:842;
        locale="en".equals(edition.language)?Locale.ENGLISH:new Locale("cu".equals(edition.language)?"cu":"uk","UA");
        linePaint=pdfTextPaint();
        serif=Typeface.createFromAsset(ctx.getAssets(),"fonts/NotoSerif-Regular.ttf");
        serifBold=Typeface.createFromAsset(ctx.getAssets(),"fonts/NotoSerif-Bold.ttf");
        contents=planContents();nav=new PdfBookNavigation(contents.size());
    }
    static void write(Context ctx,Edition edition,int paper,OutputStream out,Runnable finalizing)throws IOException{
        PrayerPrintPdf p=new PrayerPrintPdf(ctx,edition,paper);boolean transferred=false;
        try{
            p.cover();p.finish();
            PdfBookNavigationWriter.reserve(p.doc,p.w,p.h,p.nav.contentsPages);
            p.n+=p.nav.contentsPages;
            p.body();p.publication();p.colophon();p.finish();int total=p.n;
            p.drawContents(total);
            if(finalizing!=null)finalizing.run();
            transferred=true;PdfBookNavigationWriter.write(ctx,p.doc,out,p.nav,total,p.w,p.h);
        }finally{p.finish();if(!transferred)p.doc.close();}
    }
    private String tr(String uk,String en){return edition.en?en:uk;}
    private float bodySize(){return paper==A4?12.0f:11.0f;}
    private float titleSize(){return paper==A4?15.5f:14.0f;}
    private float sectionSize(){return paper==A4?13.0f:12.0f;}
    private void fill(float l,float t,float r,float b,int color){paint.setStyle(Paint.Style.FILL);paint.setColor(color);c.drawRect(l,t,r,b,paint);}
    private void line(float x,float y,float x2,float y2,int color){paint.setColor(color);paint.setStrokeWidth(.5f);c.drawLine(x,y,x2,y2,paint);}
    /** Eight-ended Orthodox cross, in vector geometry independent of fonts and artwork. */
    private void orthodoxCross(float cx,float top,float height,int color){
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.SQUARE);
        float[][] segments={{0,.06f,0,.94f},{-.17f,.24f,.17f,.24f},{-.33f,.44f,.33f,.44f},{-.20f,.66f,.20f,.80f}};
        for(int layer=0;layer<2;layer++){
            p.setColor(layer==0?gold:color);p.setStrokeWidth(height*(layer==0?.097f:.073f));
            for(float[] s:segments)c.drawLine(cx+s[0]*height,top+s[1]*height,cx+s[2]*height,top+s[3]*height,p);
        }
    }
    private void sign(float x,float y,float r,int kind,int color){
        c.save();c.translate(x,y);c.scale(r,r);
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setColor(color);p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(.10625f);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
        Path q=new Path();
        if(kind==0){
            q.moveTo(-1.5f,0);q.cubicTo(-.5f,-1,.5f,-.6f,1.3f,.75f);
            q.moveTo(-1.5f,0);q.cubicTo(-.5f,1,.5f,.6f,1.3f,-.75f);
            c.drawPath(q,p);p.setStyle(Paint.Style.FILL);c.drawCircle(-.95f,-.06f,.09f,p);
        }else if(kind==1){
            c.drawCircle(0,-.9f,.17f,p);c.drawLine(0,-.72f,0,.88f,p);c.drawLine(-.57f,-.28f,.57f,-.28f,p);
            q.moveTo(-.94f,.18f);q.cubicTo(-.9f,.83f,-.37f,1.1f,0,.88f);
            q.cubicTo(.37f,1.1f,.9f,.83f,.94f,.18f);
            q.moveTo(-1.13f,.48f);q.lineTo(-.94f,.18f);q.lineTo(-.62f,.44f);
            q.moveTo(.62f,.44f);q.lineTo(.94f,.18f);q.lineTo(1.13f,.48f);c.drawPath(q,p);
        }else if(kind==2){
            c.drawLine(0,-1.05f,0,1.05f,p);c.drawLine(-.75f,-.7f,.75f,.7f,p);
            c.drawLine(-.75f,.7f,.75f,-.7f,p);q.moveTo(0,-1.02f);q.cubicTo(.99f,-1.1f,.99f,-.21f,0,-.22f);c.drawPath(q,p);
        }else{
            q.moveTo(-2.4f,0);q.cubicTo(-1.6f,-.65f,-.8f,.65f,0,0);q.cubicTo(.8f,-.65f,1.6f,.65f,2.4f,0);c.drawPath(q,p);
            for(int s:new int[]{-1,1}){
                c.save();c.scale(s,1);
                Path leaf=new Path();leaf.moveTo(.85f,.1f);leaf.lineTo(.6f,-.4f);leaf.lineTo(.35f,-.52f);
                leaf.lineTo(.7f,-.65f);leaf.lineTo(.86f,-1.13f);leaf.lineTo(1.12f,-.77f);leaf.lineTo(1.53f,-.86f);
                leaf.lineTo(1.39f,-.48f);leaf.lineTo(1.67f,-.27f);leaf.lineTo(1.2f,-.25f);leaf.close();
                p.setStyle(Paint.Style.FILL);p.setColor(0xffedf0e5);c.drawPath(leaf,p);
                p.setStyle(Paint.Style.STROKE);p.setColor(green);p.setStrokeWidth(.09375f);c.drawPath(leaf,p);
                p.setStrokeWidth(.075f);c.drawLine(.85f,.1f,.9f,-.88f,p);
                p.setColor(color);p.setStrokeWidth(.10625f);Path tendril=new Path();tendril.moveTo(1.5f,0);
                tendril.cubicTo(2,-.3f,2.15f,-.85f,1.82f,-.75f);tendril.cubicTo(1.58f,-.68f,1.8f,-.45f,1.93f,-.61f);
                c.drawPath(tendril,p);c.restore();
            }
            c.drawLine(0,0,0,.26f,p);p.setStrokeWidth(.075f);
            for(int j=0;j<3;j++)for(int k=0;k<3-j;k++){
                float gx=(k-(2-j)/2f)*.3f,gy=.36f+j*.28f;
                p.setStyle(Paint.Style.FILL);p.setColor(0xffe5c98f);c.drawCircle(gx,gy,.13f,p);
                p.setStyle(Paint.Style.STROKE);p.setColor(color);c.drawCircle(gx,gy,.13f,p);
            }
        }
        c.restore();
    }
    private void sacred(float x,float top,float height,int color,int side){
        orthodoxCross(x,top,height,wine);
        center("Α",x-height*.63f,top+height*.52f,height*.25f,side,serif);
        center("Ω",x+height*.63f,top+height*.52f,height*.25f,side,serif);
    }
    private void frieze(float left,float yy,float width,float radius){
        friezePattern(left,yy,width,radius,new int[]{3,0,3,1,3,2,3,0,3});
    }
    private void friezePattern(float left,float yy,float width,float radius,int[] seq){
        float step=width/seq.length,r=Math.min(radius,step/6);
        for(int i=0;i<seq.length;i++){
            float mid=left+(i+.5f)*step,half=r*(seq[i]==3?2.55f:1.75f);
            line(left+i*step+2,yy,mid-half,yy,gold);line(mid+half,yy,left+(i+1)*step-2,yy,gold);
            sign(mid,yy,r,seq[i],gold);
        }
    }
    private void printFrame(float width,float height,float inset,int color){
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);p.setColor(color);p.setStrokeWidth(.65f);
        c.drawRect(inset,inset,width-inset,height-inset,p);
    }
    /**
     * Android's PDF canvas records the shaped positions, including hinted
     * integer advances. At small sizes the old flags put 4.83 pt digits
     * 4 pt apart, so the embedded outlines really overlapped in readers.
     * Keep fractional advances for both measuring and drawing; do not
     * rasterize text or add arbitrary tracking.
     */
    private TextPaint pdfTextPaint(){
        TextPaint p=new TextPaint(Paint.ANTI_ALIAS_FLAG|Paint.LINEAR_TEXT_FLAG|Paint.SUBPIXEL_TEXT_FLAG);
        p.setHinting(Paint.HINTING_OFF);
        p.setTextLocale(locale);
        return p;
    }
    private void type(TextPaint p,Typeface face,float size,int color){
        p.setTypeface(face);p.setTextSize(size);p.setColor(color);
    }
    private float measure(String s,float size,Typeface f){
        type(linePaint,f,size,ink);
        return linePaint.measureText(s);
    }
    private void text(String s,float x,float y,float size,int color,Typeface f){
        type(linePaint,f,size,color);
        c.drawText(s,x,y,linePaint);
    }
    private void center(String s,float x,float y,float size,int color,Typeface f){
        text(s,x-measure(s,size,f)/2,y,size,color,f);
    }
    private void fitCenter(String s,float x,float y,float size,float width,int color,Typeface f){
        float measured=measure(s,size,f);
        if(measured>width&&measured>0)size*=width/measured;
        center(s,x,y,size,color,f);
    }
    private StaticLayout layout(String value,int width,float size,int color,Typeface face,float spacing){
        TextPaint p=pdfTextPaint();type(p,face,size,color);
        return StaticLayout.Builder.obtain(value,0,value.length(),p,Math.max(1,width))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL).setIncludePad(true).setLineSpacing(0,spacing).build();
    }
    private StaticLayout layout(String value,float size,int color,Typeface face,float spacing){
        return layout(value,w-2*(int)MARGIN,size,color,face,spacing);
    }
    private void draw(StaticLayout l,float x,float top){c.save();c.translate(x,top);l.draw(c);c.restore();}
    private void begin(){
        if(Thread.currentThread().isInterrupted())throw new java.util.concurrent.CancellationException("Print preview cancelled");
        finish();++n;page=drawingContents?PdfBookNavigationWriter.contentsPage(doc,w,h,n):
            doc.startPage(new PdfDocument.PageInfo.Builder(w,h,n).create());
        c=page.getCanvas();fill(0,0,w,h,Color.WHITE);
    }
    private void finish(){if(page!=null){doc.finishPage(page);page=null;c=null;}}
    private void flowPage(){
        begin();float mid=w/2f;
        line(28,25,mid-12,25,gold);line(mid+12,25,w-28,25,gold);
        sign(mid,25,4.4f,new int[]{3,0,1,2}[((Math.max(2,n)-2)/24)%4],gold);
        fill(52,20,74,30,Color.WHITE);fill(w-74,20,w-52,30,Color.WHITE);
        sign(63,25,4,n%2==0?0:1,gold);sign(w-63,25,4,n%2==0?2:3,gold);
        line(28,h-26,w-28,h-26,rule);
        center(String.valueOf(n),mid,h-12,9,ink,serif);
        if(!drawingContents||n>2){
            String link=tr("До змісту","Contents");text(link,28,h-12,9,red,serif);
            nav.link(n,28,h-23,measure(link,9,serif)+8,18,PdfBookNavigation.CONTENTS);
        }
        y=TOP;
    }
    private void ensure(float reserve){
        if(page==null||y+reserve>h-BOTTOM)flowPage();
    }
    /** Only visible line fragments are emitted; never clip a whole
     * paragraph into duplicate hidden text across consecutive pages. */
    private void flow(String value,float size,int color,Typeface font,float spacing,float gap){
        StaticLayout whole=layout(value,size,color,font,spacing);int count=whole.getLineCount();
        for(int first=0;first<count;){
            ensure(size*1.65f);
            int top=whole.getLineTop(first),last=first;
            while(last<count&&y+whole.getLineBottom(last)-top<=h-BOTTOM)last++;
            if(last==first){if(y<=TOP+1)throw new IllegalStateException("Prayer line exceeds page");flowPage();continue;}
            if(last<count&&last-first==1&&y>TOP+1){flowPage();continue;}
            if(count-last==1&&last-first>2)last--;
            StaticLayout visible=null;
            while(last>first){
                if(first==0&&last==count)visible=whole;
                else{
                    int start=whole.getLineStart(first),end=last==count?value.length():whole.getLineStart(last);
                    while(end>start&&Character.isWhitespace(value.charAt(end-1)))end--;
                    visible=layout(value.substring(start,end),size,color,font,spacing);
                }
                if(y+visible.getHeight()<=h-BOTTOM)break;
                last--;visible=null;
            }
            if(visible==null){if(y<=TOP+1)throw new IllegalStateException("Prayer paragraph exceeds page");flowPage();continue;}
            draw(visible,MARGIN,y);y+=visible.getHeight();first=last;
            if(first<count)flowPage();else y+=gap;
        }
    }
    private float height(String text,float size,Typeface font,float spacing,float gap){
        return layout(text,size,ink,font,spacing).getHeight()+gap;
    }
    private float blockSize(Block b){return "heading".equals(b.type)?sectionSize():"rubric".equals(b.type)?bodySize()-.7f:bodySize();}
    private Typeface blockFont(Block b){return "heading".equals(b.type)?serifBold:serif;}
    private int blockColor(Block b){return "heading".equals(b.type)?wine:"rubric".equals(b.type)?quiet:ink;}
    // The CU font's full ascenders, combining titla and accents are kept;
    // use generous leading and full font padding rather than cutting ink.
    private float blockSpacing(Block b){return "heading".equals(b.type)?1.18f:1.25f;}
    private float blockGap(Block b){return "heading".equals(b.type)?5:4;}
    private float opening(List<Block> blocks,int from){
        float reserve=0;
        for(int i=from;i<blocks.size();i++){
            Block b=blocks.get(i);float size=blockSize(b);
            StaticLayout layout=layout(b.text,size,blockColor(b),blockFont(b),blockSpacing(b));
            if("heading".equals(b.type)){
                reserve+=layout.getHeight()+blockGap(b);
            }else{
                int lines=Math.min(3,layout.getLineCount());
                reserve+=Math.max(size*1.65f,layout.getLineBottom(lines-1)+1);
                break;
            }
        }
        return reserve;
    }
    private boolean sectionHeading(Entry e,Section section){
        // The first section may repeat the rule name (including a whole
        // standalone prayer). Keep its distinct navigation destination,
        // not a second adjacent synthetic heading.
        if(section==e.sections.get(0)&&section.title.equals(e.title))return false;
        for(Block b:section.blocks)if("heading".equals(b.type)&&b.text.contains(section.title))return false;
        return true;
    }
    private float sectionOpening(Entry e,Section s){
        return (sectionHeading(e,s)?height(s.title,sectionSize(),serifBold,1.18f,5):0)+opening(s.blocks,0);
    }
    private float entryOpening(Entry e){return height(e.title,titleSize(),serifBold,1.18f,6)+sectionOpening(e,e.sections.get(0));}
    private boolean sharedOpening(Group g){return g.title.equals(g.entries.get(0).title);}
    private float groupOpening(Group g){
        Entry first=g.entries.get(0);
        return height(g.title,titleSize()+3,serifBold,1.18f,7)+
            (sharedOpening(g)?sectionOpening(first,first.sections.get(0)):entryOpening(first));
    }
    private void body(){
        for(Group g:edition.groups){
            ensure(groupOpening(g));nav.anchor(groupKey(g),n,y);
            // Identical adjacent category/rule titles are one visible heading
            // with two exact outline and TOC destinations, never duplicated.
            if(sharedOpening(g))nav.anchor(entryKey(g.entries.get(0)),n,y);
            flow(g.title,titleSize()+3,wine,serifBold,1.18f,7);
            for(Entry e:g.entries){
                if(!(e==g.entries.get(0)&&sharedOpening(g))){
                    ensure(entryOpening(e));nav.anchor(entryKey(e),n,y);
                    flow(e.title,titleSize(),red,serifBold,1.18f,6);
                }
                for(Section s:e.sections){
                    ensure(sectionOpening(e,s));nav.anchor(sectionKey(e,s),n,y);
                    if(sectionHeading(e,s))flow(s.title,sectionSize(),wine,serifBold,1.18f,5);
                    for(int i=0;i<s.blocks.size();i++){
                        Block b=s.blocks.get(i);
                        if("heading".equals(b.type)&&i+1<s.blocks.size())ensure(opening(s.blocks,i));
                        flow(b.text,blockSize(b),blockColor(b),blockFont(b),blockSpacing(b),blockGap(b));
                    }
                    y+=3;
                }
                y+=5;
            }
            y+=8;
        }
    }
    private void cover(){
        begin();c.save();c.scale(w/420f,h/595f);
        printFrame(420,595,13,wine);printFrame(420,595,16,gold);
        int[] seq={3,0,3,1,3,2,3};friezePattern(30,27,360,6,seq);friezePattern(30,568,360,6,seq);
        sacred(210,91,101,wine,gold);
        fitCenter(tr("ПРАВОСЛАВНИЙ","ORTHODOX"),210,272,29,360,wine,serifBold);
        fitCenter(tr("МОЛИТОВНИК","PRAYER BOOK"),210,316,32,360,wine,serifBold);
        line(66,352,354,352,gold);
        friezePattern(90,470,240,2.7f,new int[]{3,3,3,3,3});
        c.restore();
    }
    private String sourceUrl(String credit){
        if(WIKI_ATTRIBUTION.equals(credit))return "https://ru.wikisource.org/w/index.php?oldid=5667455";
        if(CC_LICENSE.equals(credit))return "https://creativecommons.org/licenses/by-sa/4.0/";
        return null;
    }
    /** Reflow the MIT notice's fixed source line wrapping within each
     * paragraph. All words, original paragraph breaks, copyright and
     * permission terms are retained; only single wrap newlines change. */
    static String displayCredit(String credit){
        if(!credit.startsWith("MIT License\n\n"))return credit;
        StringBuilder reflow=new StringBuilder();
        for(String paragraph:credit.split("\n\n",-1)){
            if(reflow.length()>0)reflow.append("\n\n");
            reflow.append(paragraph.replace('\n',' '));
        }
        return reflow.toString();
    }
    /** Exactly one readable penultimate source page. No per-prayer
     * source inventory, long displayed URLs or editorial commentary. */
    private void publication(){
        flowPage();nav.anchor(PdfBookNavigation.PUBLICATION,n,y);
        flow(tr("Джерела та бібліографія","Sources and bibliography"),titleSize()+3,wine,serifBold,1.18f,8);
        float size=paper==A5?10:11.5f,space=1.05f,gap=2,total;
        for(;;){
            total=0;for(String credit:edition.credits)total+=layout(displayCredit(credit),size,ink,serif,space).getHeight()+gap;
            if(y+total<=h-BOTTOM)break;
            if(size<=9.0f)throw new IllegalStateException("Prayer bibliography does not fit one readable page");
            size=Math.max(9.0f,size-.25f);
        }
        for(String credit:edition.credits){
            String url=sourceUrl(credit);
            StaticLayout l=layout(displayCredit(credit),size,url==null?ink:red,serif,space);
            draw(l,MARGIN,y);
            if(url!=null)nav.external(n,MARGIN,y,w-2*MARGIN,l.getHeight(),url);
            y+=l.getHeight()+gap;
        }
        if(y>h-BOTTOM+.01f)throw new IllegalStateException("Prayer bibliography overflow");
    }
    /** Last leaf follows the calendar's framed publication panel and
     * approved author/contact typography, without a calendar feast or dates. */
    private void colophon(){
        begin();nav.anchor(COLOPHON,n,89);
        float mid=w/2f;printFrame(w,h,13,wine);printFrame(w,h,16,gold);
        int[] seq={3,0,3,1,3,2,3};
        friezePattern(30,27,w-60,6,seq);friezePattern(30,h-27,w-60,6,seq);
        sign(mid,88.5f,11,2,gold);sacred(mid,h*.26f,Math.min(w*.24f,110),wine,gold);
        friezePattern(w*.22f,h*.78f,w*.56f,2.5f,new int[]{3,3,3,3,3,3,3});
        fitCenter(tr("Уклав і розробив Василь Шлемко","Compiled and designed by Vasyl Shlemko"),
            mid,h*.85f,12,w-60,ink,serif);
        fitCenter("drvasylshlemko@gmail.com · drshlemko.com",mid,h*.89f,9.7f,w-60,ink,serif);
    }
    private float tocSize(int depth){return depth==0?bodySize()+.4f:depth==1?bodySize():bodySize()-.6f;}
    private int tocLeft(int depth){return (int)MARGIN+depth*11;}
    private StaticLayout tocLayout(TocRow row){
        return layout(row.title,w-tocLeft(row.depth)-(int)MARGIN-40,tocSize(row.depth),row.depth==0?wine:ink,
            row.depth<2?serifBold:serif,1.16f);
    }
    private float tocHeight(TocRow row){return Math.max(17,tocLayout(row).getHeight()+4);}
    private List<List<TocRow>> planContents(){
        List<TocRow> rows=new ArrayList<>();
        for(Group g:edition.groups){
            rows.add(new TocRow(groupKey(g),g.title,0));
            for(Entry e:g.entries){
                rows.add(new TocRow(entryKey(e),e.title,1));
                for(Section s:e.sections)rows.add(new TocRow(sectionKey(e,s),s.title,2));
            }
        }
        rows.add(new TocRow(PdfBookNavigation.PUBLICATION,tr("Джерела та бібліографія","Sources and bibliography"),0));
        rows.add(new TocRow(COLOPHON,tr("Вихідні відомості","Publication details"),0));
        List<List<TocRow>> result=new ArrayList<>();List<TocRow> current=new ArrayList<>();
        float height=0,available=h-BOTTOM-82;
        for(int i=0;i<rows.size();i++){
            TocRow row=rows.get(i);float rh=tocHeight(row),need=rh;
            if(i+1<rows.size()&&rows.get(i+1).depth>row.depth){
                need+=tocHeight(rows.get(i+1));
                if(i+2<rows.size()&&rows.get(i+2).depth>rows.get(i+1).depth)
                    need+=tocHeight(rows.get(i+2));
            }
            if(rh>available)throw new IllegalStateException("Prayer contents row exceeds page");
            if(!current.isEmpty()&&(height+rh>available||height+need>available)){
                result.add(current);current=new ArrayList<>();height=0;
            }
            current.add(row);height+=rh;
        }
        if(!current.isEmpty())result.add(current);
        return result;
    }
    private void drawContents(int total){
        finish();drawingContents=true;n=1;
        try{
            for(int i=0;i<contents.size();i++){
                flowPage();
                if(i==0)nav.anchor(PdfBookNavigation.CONTENTS,2,TOP);
                text(i==0?tr("Зміст","Contents"):tr("Зміст · продовження","Contents · continued"),MARGIN,TOP+21,20,wine,serifBold);
                line(MARGIN,TOP+28,w-MARGIN,TOP+28,gold);y=82;
                for(TocRow row:contents.get(i)){
                    float top=y,rh=tocHeight(row);StaticLayout l=tocLayout(row);
                    draw(l,tocLeft(row.depth),top+1);
                    String number=String.valueOf(nav.page(row.id));
                    text(number,w-MARGIN-measure(number,tocSize(row.depth),serifBold),top+tocSize(row.depth)+1,
                        tocSize(row.depth),red,serifBold);
                    nav.link(n,tocLeft(row.depth),top,w-MARGIN-tocLeft(row.depth),rh,row.id);
                    line(tocLeft(row.depth),top+rh-1,w-MARGIN,top+rh-1,rule);y+=rh;
                }
                if(y>h-BOTTOM+.01f)throw new IllegalStateException("Prayer contents overflow");
            }
            if(n!=1+nav.contentsPages)throw new IllegalStateException("Prayer contents pagination");
            finish();n=total;
            nav.bookmark(PdfBookNavigation.CONTENTS,tr("Зміст","Contents"),null);
            for(Group g:edition.groups){
                nav.bookmark(groupKey(g),g.title,null);
                for(Entry e:g.entries){
                    nav.bookmark(entryKey(e),e.title,groupKey(g));
                    for(Section s:e.sections)nav.bookmark(sectionKey(e,s),s.title,entryKey(e));
                }
            }
            nav.bookmark(PdfBookNavigation.PUBLICATION,tr("Джерела та бібліографія","Sources and bibliography"),null);
            nav.bookmark(COLOPHON,tr("Вихідні відомості","Publication details"),null);
        }finally{drawingContents=false;}
    }
}
