package com.shlemko.upckpcalendar;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

/** Convert a single article to inert text. Malformed pages never become stored biographies. */
final class LifeArticle {
    private LifeArticle(){}
    private static String clean(String text){
        return text.replace('\u00a0',' ').replace("\u00ad","").replace("\u200b","")
                .replaceAll("\\s+"," ").trim();
    }
    static List<String> paragraphs(String response)throws IOException{
        Document doc=Jsoup.parse(response);
        Element title=doc.selectFirst("article h1.post-title"),body=doc.selectFirst("article .post-content");
        if(title==null||body==null||doc.select("article .post-content").size()!=1)throw new IOException();
        ArrayList<String> result=new ArrayList<>();
        String name=clean(title.text());
        if(name.isEmpty()||name.length()>600||!name.matches(".*[А-Яа-яІіЇїЄєҐґ].*"))throw new IOException();
        result.add(name);
        body.select(".bvsv-card, .bv-icons, section.bvsv, .bvsv-more, .su-tabs, script, style, img, svg, audio, video, iframe, form, nav, aside, figure, footer, .sharedaddy, .wp-caption, sup a, [hidden]").remove();
        body.select("br").after(" ");
        int chars=0;
        for(Element element:body.select("p,h2,h3,h4,li")){
            String line=clean(element.text());
            String lower=line.toLowerCase(Locale.ROOT);
            boolean heading=element.tagName().startsWith("h");
            if(lower.matches("^(тропар(і|ь)?|кондак(и)?|акафіст)([ ,:·].*)?$")||
                    lower.matches("^(джерел[оа]($|:.*)|також читайте.*|читайте також.*)$")||
                    (heading&&lower.matches("^(молитв[аи]|інші святі).*")))break;
            if(!element.tagName().equals("p")&&!element.tagName().equals("li"))continue;
            if(element.tagName().equals("li")&&element.selectFirst("p")!=null)continue;
            if(line.isEmpty()||line.equals(result.get(result.size()-1))||line.contains("://")||line.contains("<")||
                    lower.matches("^(ще в розробці|місяця |день пам’яті|пам[’ʼ']ять:|календар на |за матеріалами |фото[: ]).*"))continue;
            result.add(line);chars+=line.length();
        }
        if(chars<45||chars>400000||result.size()>2500)throw new IOException();
        return result;
    }
}
