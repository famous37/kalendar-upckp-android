package com.shlemko.upckpcalendar;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.text.Editable;
import android.text.InputFilter;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.AdapterView;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Offline prayer library, with the calendar's own typography, panels and row metrics. */
final class PrayerBookPage {
    private final MainActivity a;
    private final CalendarUi ui;
    private final PrayerBookState state;
    private final boolean en;
    private PrayerBookCorpus corpus;
    private LinearLayout results;
    private TextView count;
    PrayerBookPage(MainActivity a){
        this.a=a;ui=a.ui;state=a.prayerBook;
        en="en".equals(ChurchDate.language.getLanguage());
    }
    private String tr(String uk,String eng){return en?eng:uk;}
    private static Locale textLocale(String lang){
        return Locale.forLanguageTag("uk".equals(lang)?"uk-UA":lang);
    }
    View build(){
        LinearLayout page=ui.page();
        page.setTag("prayerbook_page");
        try{corpus=PrayerBookCorpus.load(a);}
        catch(Exception unavailable){
            // Missing/corrupt data is an honest error, never a synthetic prayer
            // or an automatic web fetch. Other tabs remain available.
            state.close();ui.above(page,ui.body(tr("Перевірений молитовник недоступний у цій збірці.",
                "The verified prayer book is unavailable in this build."),ui.muted),12);
            return ui.scroll(page);
        }
        state.begin(a.prefs,ChurchDate.language);
        page.addView(languageControls());
        PrayerBookCorpus.Prayer selected=state.reading()?corpus.prayer(state.selected):null;
        if(state.reading()&&selected==null)state.close();
        if(selected!=null)read(page,selected);
        else index(page);
        ScrollView scroll=ui.scroll(page);
        scroll.setTag(state.reading()?"prayerbook_reader":"prayerbook_library");
        return scroll;
    }
    private View languageControls(){
        LinearLayout box=ui.column();
        TextView label=ui.metadata(tr("Мова тексту · ","Text language · ")+PrayerBookCorpus.name(state.language,en),ui.muted);
        box.addView(label);
        // Maintain full-width 48dp controls at unusual split-screen widths.
        if(a.getResources().getConfiguration().screenWidthDp<210){
            String[] labels=new String[PrayerBookCorpus.LANGUAGES.length];int selected=0;
            for(int i=0;i<labels.length;i++){
                String code=PrayerBookCorpus.LANGUAGES[i];labels[i]=PrayerBookCorpus.name(code,en);
                if(code.equals(state.language))selected=i;
            }
            Spinner selector=ui.selector(labels,selected,tr("Мова молитов","Prayer language"));
            selector.setTag("prayer_language_selector");
            ui.above(box,selector,4);
            selector.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
                public void onItemSelected(AdapterView<?> p,View v,int position,long id){
                    String code=PrayerBookCorpus.LANGUAGES[position];
                    if(!code.equals(state.language))a.setPrayerLanguage(code);
                }
                public void onNothingSelected(AdapterView<?> p){}
            });
            return box;
        }
        LinearLayout row=ui.row();
        String[] shortLabels=en?new String[]{"UA","CS","EN"}:new String[]{"UA","ЦСЛ","EN"};
        for(int i=0;i<PrayerBookCorpus.LANGUAGES.length;i++){
            String code=PrayerBookCorpus.LANGUAGES[i];
            TextView button=ui.button(shortLabels[i],()->a.setPrayerLanguage(code));
            boolean active=code.equals(state.language);
            button.setBackground(ui.pressed(active?ui.blush:ui.surface,CalendarUi.RADIUS_MD,ui.border));
            ui.pad(button,3,4,3,4);
            button.setTextColor(active?ui.accent:ui.ink);
            button.setSelected(active);
            button.setContentDescription(PrayerBookCorpus.name(code,en));
            button.setTag("prayer_language_"+code);
            button.setMinimumHeight(ui.dp(CalendarUi.TOUCH));
            LinearLayout.LayoutParams lp=ui.flex();
            if(i>0)lp.leftMargin=ui.dp(6);
            row.addView(button,lp);
        }
        ui.above(box,row,4);
        return box;
    }
    private void index(LinearLayout page){
        if(!state.category.isEmpty()&&corpus.category(state.category)==null)state.showGroups();
        if(!state.category.isEmpty()){
            TextView title=ui.editorialTitle(corpus.category(state.category).title(en),CalendarUi.TITLE_SP,ui.ink);
            title.setTag("prayer_category_title");ui.above(page,title,14);
        }
        EditText field=ui.field();
        field.setHint(tr("Назва або слова молитви","Title or words of a prayer"));
        field.setContentDescription(tr("Пошук за назвою й текстом молитви","Search title and prayer text"));
        field.setTag("prayer_search");field.setFilters(new InputFilter[]{new InputFilter.LengthFilter(256)});
        field.setText(state.query);field.setSelection(field.length());
        ui.above(page,field,10);
        count=ui.metadata("",ui.muted);count.setTag("prayer_result_count");ui.above(page,count,8);
        results=ui.column();results.setTag("prayer_results");page.addView(results);
        showResults();
        field.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){
                boolean groups=state.groups();
                if(groups)a.rememberPrayerIndexPosition();
                state.query=s.toString();state.listScroll=0;showResults();
                if(groups!=state.groups())a.refreshPrayerIndexNavigation();
            }
            public void afterTextChanged(Editable e){}
        });
        ui.above(page,ui.link(0,a.getString(R.string.licenses),"",()->SourceRegister.show(a)),8);
    }
    private String prayerAvailability(PrayerBookCorpus.Prayer p){
        List<String> names=new ArrayList<>();
        for(String lang:PrayerBookCorpus.LANGUAGES)if(p.in(lang)!=null)names.add(PrayerBookCorpus.name(lang,en));
        return String.join(" · ",names);
    }
    private void showResults(){
        if(results==null)return;
        results.removeAllViews();
        if(state.groups()){
            count.setText(tr("Розділи молитовника","Prayer book categories")+" · "+corpus.categories.size());
            for(PrayerBookCorpus.Category c:corpus.categories){
                List<PrayerBookCorpus.Prayer> entries=corpus.search(state.language,c.id,"");
                int available=0;for(PrayerBookCorpus.Prayer p:entries)if(p.in(state.language)!=null)available++;
                String detail=tr("Доступно вибраною мовою","Available in selected language")+" · "+available+"/"+entries.size();
                LinearLayout row=ui.link(0,c.title(en),detail,()->a.openPrayerCategory(c.id));
                row.setTag("prayer_category_"+c.id);results.addView(row);ui.rule(results);
            }
            return;
        }
        List<PrayerBookCorpus.Prayer> visible=corpus.search(state.language,state.category,state.query);
        int available=0;for(PrayerBookCorpus.Prayer p:visible)if(p.in(state.language)!=null)available++;
        count.setText(tr("Доступно вибраною мовою","Available in selected language")+" · "+available+"/"+visible.size());
        if(visible.isEmpty()){
            ui.above(results,ui.body(tr("За цим пошуком молитов не знайдено.","No prayers match this search."),ui.muted),10);
            return;
        }
        // A category is a simple list, while catalogue-wide search identifies
        // each matching prayer's category. The selected edition never changes.
        for(PrayerBookCorpus.Prayer p:visible){
            PrayerBookCorpus.Variant v=p.in(state.language);
            String alt=p.displayLanguage(state.language,en?"en":"uk");
            String title=p.in(alt).title;
            String detail=state.category.isEmpty()?corpus.category(p.category).title(en):"";
            if(v==null)detail+=(detail.isEmpty()?"":" · ")+tr("Назва: ","Title: ")+PrayerBookCorpus.name(alt,en)
                +tr(" · текст доступний лише: "," · text available only in: ")+prayerAvailability(p);
            LinearLayout link=ui.link(0,title,detail,()->a.openPrayer(p.id));
            // All edition titles use the same bundled serif as the reader;
            // system UI fonts need not contain historic Slavonic titla.
            if(link.getChildAt(0) instanceof LinearLayout){
                LinearLayout words=(LinearLayout)link.getChildAt(0);
                if(words.getChildAt(0) instanceof TextView){
                    TextView text=(TextView)words.getChildAt(0);
                    text.setTypeface(ui.readingFont());text.setTextLocale(textLocale(alt));
                }
            }
            link.setTag("prayer_item_"+p.id);results.addView(link);ui.rule(results);
        }
    }
    private void read(LinearLayout page,PrayerBookCorpus.Prayer prayer){
        PrayerBookCorpus.Variant v=prayer.in(state.language);
        String alternate=prayer.displayLanguage(state.language,en?"en":"uk");
        String title=prayer.in(alternate).title;
        TextView heading=ui.editorialTitle(title,CalendarUi.TITLE_SP,ui.ink);
        heading.setTag("prayer_title");heading.setTextIsSelectable(true);
        heading.setTextLocale(textLocale(alternate));
        ui.above(page,heading,14);
        PrayerBookCorpus.Category category=corpus.category(prayer.category);
        ui.above(page,ui.metadata(category.title(en),ui.muted),4);
        if(v==null){
            ui.above(page,ui.body(tr("Перевіреного тексту обраною мовою ще немає. Оберіть одне з наявних видань.",
                "No verified text is available in the selected language. Choose an available edition."),ui.ink),12);
            ui.above(page,ui.metadata(tr("Назва подана мовою: ","Title is shown in: ")+
                PrayerBookCorpus.name(alternate,en),ui.muted),6);
            for(String lang:PrayerBookCorpus.LANGUAGES)if(prayer.in(lang)!=null)
                page.addView(ui.link(0,PrayerBookCorpus.name(lang,en),prayer.in(lang).source.edition,
                    ()->a.setPrayerLanguage(lang)));
            return;
        }
        ui.above(page,fontControls(),8);
        ui.rule(page);
        LinearLayout body=ui.column();body.setTag("prayer_text");
        for(PrayerBookCorpus.Block block:v.blocks){
            boolean titleBlock="heading".equals(block.type),rubric="rubric".equals(block.type);
            TextView text=titleBlock?ui.editorialTitle(block.text,state.font+2,ui.accent):
                ui.reading(block.text,rubric?Math.max(14,state.font-2):state.font,rubric?ui.muted:ui.ink);
            // Prayer reading size is independent of the calendar's interface
            // multiplier. Android accessibility font scaling still applies.
            float sp=titleBlock?state.font+2:rubric?Math.max(14,state.font-2):state.font;
            text.setTextSize(TypedValue.COMPLEX_UNIT_PX,TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP,
                sp,a.getApplicationContext().getResources().getDisplayMetrics()));
            text.setTextIsSelectable(true);
            text.setTextLocale(textLocale(state.language));
            if(!titleBlock)text.setTypeface(ui.readingFont());
            if(rubric)text.setLineSpacing(ui.dp(1),1.12f);
            ui.above(body,text,titleBlock?14:rubric?6:9);
        }
        page.addView(body);
        source(page,v);
    }
    private View fontControls(){
        LinearLayout row=ui.row();row.setGravity(Gravity.CENTER_VERTICAL);
        ImageButton minus=ui.icon(R.drawable.ic_minus,ui.accent,tr("Зменшити розмір молитви","Decrease prayer text size"),
            ()->a.setPrayerFont(state.fontStep(-1)));
        ImageButton plus=ui.icon(R.drawable.ic_plus,ui.accent,tr("Збільшити розмір молитви","Increase prayer text size"),
            ()->a.setPrayerFont(state.fontStep(1)));
        minus.setTag("prayer_font_minus");plus.setTag("prayer_font_plus");
        minus.setEnabled(state.font!=PrayerBookState.FONTS[0]);
        plus.setEnabled(state.font!=PrayerBookState.FONTS[PrayerBookState.FONTS.length-1]);
        if(!minus.isEnabled())minus.setAlpha(.4f);if(!plus.isEnabled())plus.setAlpha(.4f);
        row.addView(minus,ui.box(48,48));
        TextView size=ui.metadata(tr("Розмір тексту · ","Text size · ")+state.font,ui.ink);
        size.setGravity(Gravity.CENTER);row.addView(size,ui.flex());
        row.addView(plus,ui.box(48,48));
        return row;
    }
    private void source(LinearLayout page,PrayerBookCorpus.Variant v){
        PrayerBookCorpus.Source s=v.source;
        ui.heading(page,tr("Джерело й видання","Source and edition"));
        TextView source=ui.body((s.author.isEmpty()?"":s.author+"\n")+s.title+"\n"+s.edition+"\n"+s.locator,ui.ink);
        source.setTextIsSelectable(true);ui.above(page,source,4);
        TextView rights=ui.metadata(tr("Права й походження тексту","Rights and text provenance")+"\n"+s.rights+
            (s.license.isEmpty()?"":"\n"+s.license)+"\n"+s.method,ui.muted);
        rights.setTextIsSelectable(true);ui.above(page,rights,8);
        if(ExternalLinks.valid(s.url))page.addView(ui.link(0,tr("Відкрити джерело","Open source"),"",()->ExternalLinks.open(a,s.url)));
        else{TextView address=ui.metadata(s.url,ui.muted);address.setTextIsSelectable(true);ui.above(page,address,6);}
        // Protect the chooser transaction limit for exceptionally long services.
        long characters=v.title.length()+s.citation().length();
        for(PrayerBookCorpus.Block b:v.blocks)characters+=b.text.length()+2L;
        final boolean sharePrayer=s.shareable&&characters<=50_000;
        String share=sharePrayer?tr("Поділитися молитвою","Share prayer"):tr("Поділитися джерелом","Share citation");
        ui.above(page,ui.button(share,()->{
            String payload=sharePrayer?v.shareText():v.title+"\n\n"+s.citation();
            Intent send=new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,payload);
            try{a.startActivity(Intent.createChooser(send,share));}
            catch(ActivityNotFoundException ex){Toast.makeText(a,tr("Немає застосунку для поширення.","No sharing app is available."),Toast.LENGTH_SHORT).show();}
        }),12);
    }
}
