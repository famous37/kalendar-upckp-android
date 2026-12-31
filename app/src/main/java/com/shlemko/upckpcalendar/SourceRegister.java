package com.shlemko.upckpcalendar;

import android.widget.LinearLayout;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.text.Collator;
import java.util.ArrayList;
import static com.shlemko.upckpcalendar.CalendarUi.*;

/** Offline source index and file-specific attribution. Source citations are not a redistribution licence. */
final class SourceRegister {
    private final MainActivity a;
    private final CalendarUi ui;
    private final boolean en;
    private final String lang;

    private SourceRegister(MainActivity a) {
        this.a=a;ui=a.ui;en=CalendarPreferences.language(a).getLanguage().equals("en");
        lang=en?"en":"uk";
    }
    static void show(MainActivity a){new SourceRegister(a).open();}

    private String tr(String uk,String enText){return en?enText:uk;}
    private String text(JSONObject object,String field)throws JSONException{
        String value=object.getJSONObject(field).getString(lang);
        if(value.trim().isEmpty())throw new JSONException("Empty source field: "+field);
        return value;
    }
    private void paragraph(LinearLayout body,String value){
        TextView t=ui.text(value,CONTROL_SP,ui.ink);
        t.setTextIsSelectable(true);
        t.setLineSpacing(ui.dp(2),1.10f);
        ui.above(body,t,6);
    }
    private void heading(LinearLayout body,String value){
        ui.heading(body,value);ui.rule(body);
    }
    private void link(LinearLayout body,String title,String url)throws JSONException{
        if(title.trim().isEmpty()||!ExternalLinks.valid(url))throw new JSONException("Invalid source link");
        body.addView(ui.link(0,title,"",()->ExternalLinks.open(a,url)));
    }
    private void links(LinearLayout body,JSONArray rows)throws JSONException{
        for(int i=0;i<rows.length();i++){
            JSONObject item=rows.getJSONObject(i);
            link(body,text(item,"label"),item.getString("url"));
        }
    }
    private void error(LinearLayout body){
        paragraph(body,tr("Не вдалося прочитати джерельний реєстр цього видання.",
                "The source register for this edition could not be read."));
    }
    private void open(){
        LinearLayout body=ui.page();
        try{
            JSONObject register=new JSONObject(Artwork.assetText(a,"source-register.json"));
            if(register.getInt("version")!=1)throw new JSONException("Unsupported source register");
            paragraph(body,text(register,"notice"));
            JSONArray groups=register.getJSONArray("groups");
            for(int i=0;i<groups.length();i++){
                JSONObject group=groups.getJSONObject(i);
                heading(body,text(group,"title"));
                paragraph(body,text(group,"text"));
                links(body,group.getJSONArray("links"));
                if("patristic-daily-thoughts".equals(group.getString("id"))){
                    String title=tr("Джерела та права цитат","Quotation sources and rights");
                    body.addView(ui.link(R.drawable.ic_book,title,"",()->notice(title,"daily-thoughts-rights.md")));
                }
                if("prayerbook".equals(group.getString("id"))){
                    String title=tr("Джерела та права молитовника","Prayer book sources and rights");
                    body.addView(ui.link(R.drawable.ic_prayerbook,title,"",()->notice(title,"prayerbook-rights.md")));
                }
                if("lives".equals(group.getString("id"))){
                    JSONArray stages=register.getJSONArray("lifeStages");
                    String title=tr("Поетапні джерельні реєстри","Stage-by-stage source registers");
                    body.addView(ui.link(R.drawable.ic_book,title,String.valueOf(stages.length()),()->stageSources(title,stages)));
                }
            }
            JSONArray print=register.getJSONArray("printArt");
            heading(body,tr("Іконографія й репродукції","Iconography and reproductions"));
            paragraph(body,tr("Авторство, джерело, ліцензію та зміни подано для кожного зображення окремо. Списки екранних і друкованих репродукцій різняться.",
                    "Attribution, source, licence and adaptations are recorded for each image. The screen and print reproduction catalogues are distinct."));
            body.addView(ui.link(R.drawable.ic_info,tr("Ікони на екрані","Screen artwork"),"",this::artCredits));
            body.addView(ui.link(R.drawable.ic_info,tr("Репродукції для друку","Print artwork"),String.valueOf(print.length()),()->printCredits(print)));
        }catch(JSONException | RuntimeException ex){
            body.removeAllViews();error(body);
            body.addView(ui.link(R.drawable.ic_info,tr("Ікони на екрані","Screen artwork"),"",this::artCredits));
            body.addView(ui.link(R.drawable.ic_info,tr("Ориґінальний реєстр друкованих репродукцій","Original print artwork register"),"",
                    ()->notice(tr("Ориґінальний реєстр друкованих репродукцій","Original print artwork register"),"print-art-attribution.md")));
        }
        heading(body,tr("Шрифти й програмні компоненти","Fonts and software components"));
        body.addView(ui.link(0,a.getString(R.string.font_credit),"SIL Open Font License 1.1",
                ()->notice(a.getString(R.string.font_credit),"fonts/LICENSE.txt")));
        body.addView(ui.link(0,"QR Code generator · Project Nayuki","MIT License",
                ()->notice("QR Code generator · Project Nayuki","qr-license.txt")));
        CalendarDialog.read(a,a.getString(R.string.licenses),ui.scroll(body));
    }
    private void stageSources(String title,JSONArray rows){
        LinearLayout body=ui.page();
        try{links(body,rows);}catch(JSONException ex){body.removeAllViews();error(body);}
        CalendarDialog.read(a,title,ui.scroll(body));
    }
    private void artCredits(){
        LinearLayout body=ui.page();
        ArrayList<Artwork.Work> works=new ArrayList<>(Artwork.catalogue(a));
        Collator order=Collator.getInstance(CalendarPreferences.language(a));
        works.sort((left,right)->order.compare(Artwork.title(left),Artwork.title(right)));
        if(works.isEmpty())error(body);
        for(Artwork.Work work:works)
            body.addView(ui.link(R.drawable.ic_info,Artwork.title(work),Artwork.credit(work),()->IconViewer.showDetails(a,work)));
        CalendarDialog.read(a,tr("Ікони на екрані","Screen artwork"),ui.scroll(body));
    }
    private void printCredits(JSONArray rows){
        LinearLayout body=ui.page();
        try{
            String original=tr("Ориґінальний реєстр з контрольними сумами","Original register with verification hashes");
            body.addView(ui.link(0,original,"",()->notice(original,"print-art-attribution.md")));
            for(int i=0;i<rows.length();i++){
                JSONObject subject=rows.getJSONObject(i);
                heading(body,text(subject,"title"));
                JSONArray entries=subject.getJSONArray("entries");
                for(int n=0;n<entries.length();n++){
                    JSONObject item=entries.getJSONObject(n);
                    String artist=item.getString("artist");
                    if(en && artist.equals("Не зазначено в метаданих"))artist="Not specified in source metadata";
                    paragraph(body,artist+" · "+item.getString("license"));
                    paragraph(body,text(item,"changes"));
                    link(body,tr("Джерело","Source"),item.getString("url"));
                    String license=item.getString("licenseUrl");
                    if(!license.isEmpty())link(body,tr("Ліцензія","Licence"),license);
                }
            }
        }catch(JSONException ex){body.removeAllViews();error(body);}
        CalendarDialog.read(a,tr("Репродукції для друку","Print artwork"),ui.scroll(body));
    }
    private void notice(String title,String file){
        String value=Artwork.assetText(a,file);
        CalendarDialog.message(a,title,value.isEmpty()?tr("Правовий текст недоступний у цьому виданні.","This notice is unavailable in this edition."):value);
    }
}
