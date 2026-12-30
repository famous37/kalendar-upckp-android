package com.shlemko.upckpcalendar;

import java.io.IOException;
import java.util.Arrays;
import org.junit.Test;
import static org.junit.Assert.*;

public class LifeArticleTest {
    private static final String OPEN="<article><h1 class='post-title'>Святитель</h1><div class='post-content'>";
    private static final String CLOSE="</div></article>";
    @Test public void extractsOnlyPlainLife(){
        String p="Після довгої дороги він оселився в обителі разом із братією.";
        String q="Далі розповідається про відвідини монастиря.";
        String source=OPEN+"<div class='bvsv-card'><p>Дата з іншого календаря</p></div><h2>Житіє</h2>"+
                "<div><p><a href='https://example.org'>"+p+"</a></p><p>"+p+"</p><p>"+q+"</p></div>"+
                "<script>alert(1)</script><h2>Тропарі, кондаки</h2><p>Текст піснеспіву</p>"+CLOSE;
        try{assertEquals(Arrays.asList("Святитель",p,q),LifeArticle.paragraphs(source));}
        catch(IOException failure){throw new AssertionError(failure);}
    }
    @Test public void keepsNarrativeAfterTheWordsOtherSaints()throws IOException{
        String story="Інші святі діви залишилися вірні Христові навіть перед загрозою смерти.";
        assertEquals(story,LifeArticle.paragraphs(OPEN+"<p>"+story+"</p><h2>Інші святі</h2><p>Список</p>"+CLOSE).get(1));
    }
    @Test public void keepCommemorationNarrativeButDropDateLabels()throws IOException{
        String first="Пам’ять мучеників зберегли християни, які жили в цьому місті.";
        String second="Наступного дня вони прийшли до міста, де залишилися до вечора.";
        assertEquals(Arrays.asList("Святитель",first,second),LifeArticle.paragraphs(OPEN+
                "<p>Пам’ять: 9 грудня</p><p>"+first+"</p><p>"+second+"</p>"+CLOSE));
    }
    @Test public void doesNotStoreErrorsOrMenu(){
        for(String input:new String[]{"Please try later",OPEN+"<p>Ще в розробці</p>"+CLOSE,
                OPEN+"<section class='bvsv'><p>Інші святі та імена календаря цього дня, інші дати свята.</p></section>"+CLOSE}){
            assertThrows(IOException.class,()->LifeArticle.paragraphs(input));
        }
    }
}
