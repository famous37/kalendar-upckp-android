package com.shlemko.upckpcalendar;

import java.util.ArrayList;
import java.util.List;

/** Reading edition of ancient hymn texts, independently translated from the Slavonic
 * Octoechos. Not a promulgated UOC-KP or English jurisdictional service translation.
 * Assignment of individual hymns is distinct from the full order of singing.
 */
final class HymnCycle {
    private HymnCycle(){}
    static final class Pair {
        final String id;
        final int troparionTone,kontakionTone;
        final String troparionUk,troparionEn,kontakionUk,kontakionEn;
        Pair(String id,int t,int k,String tu,String te,String ku,String ke){
            this.id=id;troparionTone=t;kontakionTone=k;
            troparionUk=tu;troparionEn=te;kontakionUk=ku;kontakionEn=ke;
        }
    }
    private static final Pair[] RESURRECTION={
        new Pair("resurrection-1",1,1,"Коли юдеї запечатали камінь і воїни стерегли Твоє пречисте тіло, Ти воскрес на третій день, Спасе, даруючи світові життя. Тому небесні сили взивали до Тебе, Життєдавче: слава Твоєму воскресінню, Христе, слава Твоєму царству, слава Твоєму спасительному промислу, єдиний Чоловіколюбче.","Though the stone was sealed by the Judeans and soldiers guarded your pure body, you rose on the third day, O Savior, giving life to the world. Therefore the heavenly powers cried to you, Giver of life: glory to your resurrection, Christ, glory to your kingdom, glory to your saving dispensation, only Lover of mankind.","Ти воскрес із гробу у славі як Бог і разом із Собою воскресив світ. Людська природа оспівує Тебе як Бога, і смерть зникла. Адам радіє, Владико, а Єва, звільнена від пут, виголошує: Ти, Христе, всім даруєш воскресіння.","As God you rose in glory from the tomb and raised the world with you. Human nature sings to you as God, and death has vanished. Adam exults, O Master, and Eve, released from her bonds, cries that you, Christ, grant resurrection to all."),
        new Pair("resurrection-2",2,2,"Коли Ти зійшов до смерті, безсмертне Життя, Ти умертвив пекло сяйвом Божества. Коли ж воскресив померлих із підземних глибин, усі небесні сили взивали: Життєдавче, Христе Боже наш, слава Тобі.","When you descended to death, immortal Life, you put Hades to death by the brilliance of your divinity. When you raised the departed from the depths below, all the heavenly powers cried: Giver of life, Christ our God, glory to you.","Ти воскрес із гробу, всемогутній Спасе; пекло, побачивши чудо, жахнулося, і мертві встали. Творіння, бачачи це, радіє з Тобою, Адам веселиться, а світ повсякчас оспівує Тебе, Спасе мій.","You rose from the tomb, almighty Savior; Hades trembled at the wonder, and the dead arose. Creation sees and rejoices with you, Adam is glad, and the world continually sings to you, my Savior."),
        new Pair("resurrection-3",3,3,"Нехай веселяться небеса й радіє земля, бо Господь явив могутність Своєю рукою, смертю переміг смерть, став первістком із мертвих, визволив нас із надр пекла і дарував світові велику милість.","Let the heavens rejoice and the earth be glad, for the Lord has shown the might of his arm, conquered death through death, become the firstborn of the dead, delivered us from the depths of Hades, and given the world great mercy.","Сьогодні Ти воскрес із гробу, Милосердний, і вивів нас із брами смерті. Сьогодні Адам торжествує і Єва радіє; разом із ними пророки й патріархи невпинно оспівують божественну могутність Твоєї влади.","Today you rose from the tomb, O Compassionate One, and led us out through the gates of death. Today Adam exults and Eve rejoices; with them the prophets and patriarchs continually sing the divine might of your dominion."),
        new Pair("resurrection-4",4,4,"Господні учениці, почувши від ангела світлу звістку про воскресіння і відкинувши прабатьківське засудження, з радістю сповіщали апостолам: смерть повалено, Христос Бог воскрес, даруючи світові велику милість.","The Lord's women disciples learned from the angel the radiant proclamation of the resurrection. Casting away the ancestral condemnation, they rejoiced as they told the apostles: death has been overthrown; Christ God has risen and grants the world great mercy.","Спаситель і Визволитель мій, як Бог, воскресив із гробу земнородних, звільнивши їх від пут, зруйнував брами пекла і як Владика воскрес на третій день.","My Savior and Deliverer, as God, raised the earthborn from the tomb and freed them from their bonds, shattered the gates of Hades, and as Master rose on the third day."),
        new Pair("resurrection-5",5,5,"Прославмо, вірні, і поклонімося Слову, безначальному з Отцем і Духом, народженому від Діви задля нашого спасіння. Бо Воно зволило тілом зійти на хрест, витерпіти смерть і воскресити померлих Своїм славним воскресінням.","O faithful, let us sing to and worship the Word, without beginning together with the Father and Spirit, born of the Virgin for our salvation. He chose to ascend the cross in the flesh, endure death and raise the departed by his glorious resurrection.","Ти зійшов до пекла, Спасе мій, як Всемогутній зруйнував його брами, як Творець воскресив із Собою померлих, зламав жало смерті й визволив Адама від прокляття, Чоловіколюбче. Тому всі взиваємо: спаси нас, Господи.","You descended into Hades, my Savior; as Almighty you shattered its gates, as Creator you raised the dead with you, broke the sting of death and freed Adam from the curse, O Lover of mankind. Therefore we all cry: save us, Lord."),
        new Pair("resurrection-6",6,6,"Ангельські сили були біля Твого гробу, сторожа завмерла, а Марія стояла при гробі, шукаючи Твого пречистого тіла. Ти полонив пекло, не зазнавши його влади, зустрів Діву, даруючи життя. Господи, що воскрес із мертвих, слава Тобі.","Angelic powers stood at your tomb, the guards became as dead, and Mary stood there seeking your pure body. You took Hades captive without falling under its power; you met the Virgin, giving life. Lord risen from the dead, glory to you.","Життєдайною правицею Христос Бог, Життєдавець, воскресив усіх померлих із темних глибин і дарував людському родові воскресіння: Він є Спаситель усіх, воскресіння, життя і Бог усіх.","With his life-giving hand Christ God, the Giver of life, raised all the departed from the dark depths and bestowed resurrection upon humankind; for he is the Savior of all, the resurrection, the life and the God of all."),
        new Pair("resurrection-7",7,7,"Ти зруйнував смерть Своїм хрестом, відкрив розбійникові рай, перемінив плач мироносиць і звелів апостолам проповідувати, що Ти воскрес, Христе Боже, даруючи світові велику милість.","By your cross you destroyed death, opened paradise to the thief, transformed the lament of the myrrhbearers and commanded the apostles to proclaim that you had risen, Christ God, giving the world great mercy.","Влада смерті вже не може утримувати людей, бо Христос зійшов, сокрушаючи й руйнуючи її сили. Пекло зв'язане, пророки одностайно радіють: Спаситель став перед вірними, закликаючи їх вийти до воскресіння.","The dominion of death can no longer hold humanity, for Christ descended to crush and destroy its powers. Hades is bound and the prophets rejoice together; the Savior stands before the faithful, calling them forth into resurrection."),
        new Pair("resurrection-8",8,8,"Ти зійшов із висоти, Милосердний, прийняв триденне погребіння, щоб визволити нас від пристрастей. Життя і воскресіння наше, Господи, слава Тобі.","You came down from on high, O Compassionate One, accepting burial for three days to free us from the passions. Our life and resurrection, Lord, glory to you.","Воскреснувши з гробу, Ти підняв померлих і воскресив Адама. Єва торжествує у Твоєму воскресінні, і кінці світу святкують Твоє повстання з мертвих, Многомилостивий.","Rising from the tomb, you raised the departed and brought Adam to life. Eve exults in your resurrection, and the ends of the earth celebrate your rising from the dead, O Most Merciful.")
    };
    static Pair resurrection(int tone){return tone>=1&&tone<=8?RESURRECTION[tone-1]:null;}
    static boolean resurrectionTroparion(int j,CalendarStyle s){
        if(s==CalendarStyle.GREGORIAN||Math.floorMod(j,7)!=6||LectionaryCycle.fixedLordFeast(j,s))return false;
        int d=LectionaryCycle.deltaToUpcoming(j,s),e=LectionaryCycle.elapsed(j,s);
        return e>=14&&e!=49&&d!=-7&&LectionaryCycle.fixedKey(j,s)!=325;
    }
    static void append(List<String> out,Pair p,boolean en,boolean t,boolean k){
        if(p==null)return;
        if(t&&!p.troparionUk.isEmpty()){
            out.add((en?"Troparion · tone ":"Тропар · глас ")+p.troparionTone);
            out.add(en?p.troparionEn:p.troparionUk);
        }
        if(k&&!p.kontakionUk.isEmpty()){
            out.add((en?"Kontakion · tone ":"Кондак · глас ")+p.kontakionTone);
            out.add(en?p.kontakionEn:p.kontakionUk);
        }
    }
    static List<String> notes(int j,CalendarStyle s,boolean en){
        List<String> out=new ArrayList<>();
        if(resurrectionTroparion(j,s)){
            int d=LectionaryCycle.deltaToUpcoming(j,s),e=LectionaryCycle.elapsed(j,s);
            boolean special=d>=-70||e<=56||!FixedLectionary.readings(j,s).isEmpty()||
                !LectionaryCycle.festalWeekends(j,s).isEmpty();
            append(out,resurrection(SundayCycle.tone(j,s)),en,true,!special);
        }
        return out;
    }
}
