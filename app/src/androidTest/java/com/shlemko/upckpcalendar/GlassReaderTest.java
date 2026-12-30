package com.shlemko.upckpcalendar;

import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import java.io.File;
import java.io.FileOutputStream;
import org.json.JSONArray;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class GlassReaderTest {
    @Rule public ActivityScenarioRule<MainActivity> rule=new ActivityScenarioRule<>(MainActivity.class);
    private ScrollView scroll;
    private CalendarDialog modal;
    @Test public void darkLifeBehindHeader() throws Exception {
        android.app.Instrumentation ins=InstrumentationRegistry.getInstrumentation();
        android.content.Context ctx=ins.getTargetContext();
        SharedPreferences prefs=ctx.getSharedPreferences("calendar_settings",0);
        int theme=prefs.getInt("theme",0);
        String lang=prefs.getString("language",null);
        try {
            prefs.edit().putInt("theme",2).putString("language","uk").commit();
            rule.getScenario().recreate();
            rule.getScenario().onActivity(a->{
                assertTrue(a.ui.dark);
                LinearLayout page=a.ui.page();
                scroll=a.ui.scroll(page);
                modal=new CalendarDialog(a,"Житіє",scroll);
                JSONArray article=new JSONArray()
                    .put("Преподобна Меланія Молодша, римлянка")
                    .put("Меланія народилася в Римі в заможній християнській родині. Її бабуся, Меланія Старша, була відома своєю опікою над ченцями. Сама Меланія змалку прагнула чернечого життя, та батьки, сподіваючись на спадкоємців, у чотирнадцять років видали її заміж за Пініяна. У церковних житіях його називають також Апініяном.")
                    .put("Від початку подружнього життя Меланія просила чоловіка жити з нею в повздержності. Пініян хотів спершу дочекатися двох дітей, яким вони могли б залишити спадщину. У них народилася донька, і батьки присвятили її Богові. Сама Меланія під пишною одежею потай носила волосяницю, а ночами молилася.")
                    .put("Другі пологи почалися передчасно. Син помер невдовзі по хрещенні, а Меланії загрожувала смерть. Пініян молився за неї й пообіцяв жити так, як вона просила. Коли Меланія одужала, то назавжди відклала шовкові шати. Невдовзі померла й донька.")
                    .put("Рідні довго противилися намірові подружжя роздати майно. Лише перед смертю батько Меланії попросив у них прощення, благословив їхній вибір і просив молитися за нього. Меланії було тоді двадцять років, а Пініянові — двадцять чотири.")
                    .put("Подружжя оселилося за містом. Меланія й Пініян доглядали хворих, давали притулок подорожнім, відвідували в’язнів, засланців і тих, хто працював на копальнях. За боржників вони сплачували борги, щоб ті вийшли на волю. З коштів за продані маєтки в Італії та Іспанії утримували лікарні, допомагали вдовам, сиротам і чернечим громадам від Єгипту до Месопотамії.")
                    .put("З Риму разом з ними виїхала Меланіїна мати Альбіна. Житіє оповідає, як дорогою до Африки буря пригнала їхній корабель до острова. Нападники облягли там місто й погрожували зруйнувати його, якщо мешканці не заплатять викупу. Подружжя сплатило викуп за містян.")
                    .put("У Північній Африці вони прожили сім років. За порадою місцевих єпископів допомагали церквам та обителям. Меланія суворо постила, читала Святе Письмо й власноруч переписувала книги для тих, хто не міг їх придбати.")
                    .put("Дорогою до Єрусалима вони зупинилися в Александрії, де їх прийняв святитель Кирило. У Єрусалимі решту золота роздали вбогим. Згодом подружжя знову побувало в Єгипті, щоб відвідати отців-пустельників.")
                    .put("На Оливній горі Меланія оселилася у відлюдній келії. Довкола неї постала жіноча обитель, у якій згодом зібралося близько дев’яноста сестер. Меланія відмовилася від ігуменства, але й далі наставляла сестер. Вона вчила їх постити охоче й берегти мир між собою.")
                    .put("У молитовні обителі поклали мощі пророка Захарії, первомученика Стефана й сорока Севастійських мучеників. Після смерти Пініяна Меланія кілька років провела в молитві при його гробі. Згодом її стараннями на Оливній горі постала й чоловіча обитель.")
                    .put("Наприкінці життя Меланія їздила до Константинополя, де перебував її дядько Волусіян. Вона прагнула навернути його до Христа. Повернувшись до Єрусалима, Меланія незадовго до смерти зібрала сестер і попросила їхніх молитов. Причастившись святих Христових Тайн, вона спочила 31 грудня 439 року.");
                LifeReader.paragraphs(a,page,article);
                modal.show();
            });
            ins.waitForIdleSync();
            android.os.SystemClock.sleep(500);
            rule.getScenario().onActivity(a->{
                assertTrue(scroll.getPaddingTop()>=a.ui.dp(40));
                assertTrue(scroll.getPaddingBottom()>=a.ui.dp(16));
                scroll.scrollTo(0,a.ui.dp(265));
            });
            ins.waitForIdleSync();
            android.os.SystemClock.sleep(400);
            Bitmap frame=ins.getUiAutomation().takeScreenshot();
            assertNotNull(frame);
            try(FileOutputStream out=new FileOutputStream(new File(ctx.getCacheDir(),"glass.jpg"))){
                assertTrue(frame.compress(Bitmap.CompressFormat.JPEG,94,out));
            } finally { frame.recycle(); }
            rule.getScenario().onActivity(a->{
                assertTrue(scroll.getScrollY()>scroll.getPaddingTop());
                assertTrue(scroll.canScrollVertically(1));
                scroll.scrollTo(0,scroll.getChildAt(0).getHeight()+scroll.getPaddingTop()+scroll.getPaddingBottom());
                assertFalse(scroll.canScrollVertically(1));
                assertTrue(scroll.getChildAt(0).getBottom()-scroll.getScrollY()<=scroll.getHeight()-a.ui.dp(16));
            });
        } finally {
            rule.getScenario().onActivity(a->{if(modal!=null)modal.dismiss();});
            prefs.edit().putInt("theme",theme).putString("language",lang).commit();
        }
    }
}
