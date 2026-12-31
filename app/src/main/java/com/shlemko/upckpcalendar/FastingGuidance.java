package com.shlemko.upckpcalendar;

import static com.shlemko.upckpcalendar.TypikonRules.FastDegree.*;

/**
 * Practical, bilingual guidance for adults without special medical dietary needs.
 * The calendar and its existing special rubrics select the degree; this class
 * only explains it. Pastoral practice and clinical nutrition are separate.
 * Source register: audit/FASTING_GUIDANCE.md.
 */
final class FastingGuidance {
    private FastingGuidance(){}
    private enum Menu { FREE, CHEESE, FISH, OIL, ROE, DRY, COOKED_NO_OIL, STRICT, HOLY_SATURDAY, DRY_WINE, SPECIAL }
    private static final class Rule {
        final Menu menu;
        final String label;
        Rule(Menu menu,String label){this.menu=menu;this.label=label;}
    }
    private static String t(boolean en,String uk,String english){return en?english:uk;}

    /** The same documented special rubrics already shown by LiturgicalDetails.
     * Never substitute ordinary fish permission for an Annunciation collision. */
    private static Rule rule(ChurchDate date,TypikonRules.FastDegree reported,boolean en){
        if(date.calendarStyle==CalendarStyle.GREGORIAN)
            return new Rule(Menu.valueOf(reported.name()),FinnishRules.fastingLabel(date.jdn,en));
        if(AnnunciationCycle.bright(date.jdn,date.calendarStyle))
            return new Rule(Menu.FREE,t(en,"Світла седмиця: посту немає.","Bright Week: no fasting."));
        AnnunciationHolyWeek holy=AnnunciationHolyWeek.of(date.jdn,date.calendarStyle);
        if(holy!=null)return new Rule(Menu.OIL,holy.food(en));
        AnnunciationPaschal paschal=AnnunciationPaschal.of(date.jdn,date.calendarStyle);
        if(paschal!=null){
            Menu m=paschal.delta==0?Menu.FREE:paschal.delta==-3?Menu.OIL:paschal.delta==-2?Menu.DRY_WINE:Menu.SPECIAL;
            return new Rule(m,paschal.food(en));
        }
        return new Rule(Menu.valueOf(reported.name()),reported.label(en));
    }
    private static TypikonRules.FastDegree degree(ChurchDate date){
        return TypikonRules.fastingDegree(date.jdn,date.calendarStyle);
    }
    static String dailyLabel(ChurchDate date,boolean en){
        return rule(date,degree(date),en).label;
    }
    static String forDay(ChurchDate date,boolean en){return forDay(date,degree(date),en);}
    static String forDay(ChurchDate date,TypikonRules.FastDegree reported,boolean en){
        return compose(rule(date,reported,en),en);
    }
    static String forDegree(TypikonRules.FastDegree degree,boolean en){
        return compose(new Rule(Menu.valueOf(degree.name()),degree.label(en)),en);
    }

    private static String menu(Menu rule,boolean en){
        switch(rule){
            case FREE:return t(en,
                "Можна: звичайна різноманітна їжа; церковного обмеження щодо м’яса, риби, яєць, молочних продуктів чи олії цього дня немає.\nМіра: святкуйте з вдячністю, без надмірностей.",
                "Allowed: a varied ordinary diet; no church restriction on meat, fish, eggs, dairy or oil on this day.\nModeration: celebrate gratefully, without excess.");
            case CHEESE:return t(en,
                "Можна: риба, яйця, молоко, сир, йоґурт, рослинна їжа та олія за календарним правилом Сирного тижня.\nУтримуються: від м’яса, птиці, м’ясних відварів і сала.",
                "Allowed: fish, eggs, milk, cheese, yoghurt, plant foods and oil under this calendar’s Cheesefare rule.\nAvoid: meat, poultry, meat stock and lard.");
            case FISH:return t(en,
                "Можна: риба, бобові, крупи, картопля, овочі, плоди, горіхи, насіння та рослинна олія. Наприклад, печена риба з гречкою й овочами.\nУтримуються: від м’яса, птиці, яєць, молока, сиру, вершкового масла та інших молочних продуктів.",
                "Allowed: fish, pulses, grains, potatoes, vegetables, fruit, nuts, seeds and vegetable oil. For example, baked fish with buckwheat and vegetables.\nAvoid: meat, poultry, eggs, milk, cheese, butter and other dairy products.");
            case OIL:return t(en,
                "Можна: рослинна їжа з олією: квасоля, сочевиця, нут, крупи, овочі, плоди, горіхи та насіння. Наприклад, овочевий суп із сочевицею та гречка.\nУтримуються: від м’яса, птиці, риби, яєць і молочних продуктів.",
                "Allowed: plant foods with oil: beans, lentils, chickpeas, grains, vegetables, fruit, nuts and seeds. For example, lentil vegetable soup and buckwheat.\nAvoid: meat, poultry, fish, eggs and dairy.");
            case ROE:return t(en,
                "Можна: рослинна їжа з олією та рибна ікра, як указано в уставі дня. Ікра не замінює повноцінної поживи й не є обов’язковою.\nУтримуються: від м’яса, птиці, самої риби, яєць і молочних продуктів.",
                "Allowed: plant foods with oil and fish roe, as indicated in the daily rubric. Roe is optional and does not replace a balanced meal.\nAvoid: meat, poultry, fish itself, eggs and dairy.");
            case DRY:
            case DRY_WINE:return t(en,
                "Можна за строгим правилом сухоїдіння: простий хліб без заборонених складників, свіжі овочі й плоди, горіхи, насіння та вода. За деякими уставами також овочі, зварені у воді.\nУтримуються: від м’яса, риби, яєць, молочного й доданої олії. Щодо вареної їжі та місцевих дозволів радьтеся зі священником. Сухоїдіння не є забороною пити воду; не їжте сирих або недоварених сухих бобових.",
                "Under the strict dry-eating rule: plain bread without excluded ingredients, fresh vegetables and fruit, nuts, seeds and water. Some practices also allow vegetables cooked in water.\nAvoid: meat, fish, eggs, dairy and added oil. Ask your priest about cooked food and local allowances. Dry eating does not mean avoiding water; do not eat raw or undercooked dried pulses.");
            case COOKED_NO_OIL:return t(en,
                "Можна: варені крупи, картопля, овочі, добре зварені квасоля, горох, сочевиця, горіхи, насіння й плоди; готуйте на воді або на парі, без доданої олії.\nУтримуються: від м’яса, риби, яєць, молочного, доданої олії та вина.",
                "Allowed: cooked grains, potatoes, vegetables, thoroughly cooked beans, peas and lentils, nuts, seeds and fruit; boil or steam without adding oil.\nAvoid: meat, fish, eggs, dairy, added oil and wine.");
            case STRICT:return t(en,
                "Можна: проста рослинна їжа без доданої олії, наприклад хліб без заборонених складників, плоди, овочі, горіхи, насіння. Коли дозволено варену їжу, поживні крупи та добре зварені бобові.\nУтримуються: від м’яса, риби, яєць, молочних продуктів і доданої олії. Строгий устав має також приписи щодо приготування й часу трапези; їх застосування для мирян узгодьте зі священником.",
                "Allowed: simple plant foods without added oil, such as plain bread without excluded ingredients, fruit, vegetables, nuts and seeds. When cooked food is permitted, include nourishing grains and thoroughly cooked pulses.\nAvoid: meat, fish, eggs, dairy and added oil. The strict monastic rule may also govern preparation and meal timing; agree its application for laypeople with your priest.");
            case HOLY_SATURDAY:return t(en,
                "Велика субота: суворе стримання. Якщо трапеза дозволена уставом і благословенням, проста рослинна їжа без доданої олії; хліб, плоди, овочі, горіхи.\nУтримуються: від м’яса, риби, яєць, молочного й олії. Дозволу вина не поширюйте поза правилом дня. Це не настанова голодувати або відмовлятися від пиття.",
                "Great Saturday: strict abstinence. Where a meal is permitted by the rubric and pastoral blessing, simple plant foods without added oil, such as bread, fruit, vegetables and nuts.\nAvoid: meat, fish, eggs, dairy and oil. Do not infer a wine allowance beyond the daily rubric. This is not an instruction to starve or avoid drinking.");
            default:return t(en,
                "Ступінь посту або особливі дозволи тут не визначено повністю. Дотримуйтеся засвідченого припису дня й уточніть у парафії, які саме страви дозволені. Не припускайте автоматичного дозволу риби, олії чи вина.",
                "The degree or special allowances are not fully established here. Follow the documented daily rule and ask your parish which foods are permitted. Do not assume that fish, oil or wine are allowed.");
        }
    }

    private static String compose(Rule rule,boolean en){
        return t(en,"Устав дня","Daily rubric")+"\n"+rule.label+"\n"+menu(rule.menu,en)
            +"\n\n"+t(en,
                "Устав і піст мирян\nТипікон подає традиційний, часто чернечий ступінь посту. Місцеві звичаї щодо морепродуктів, різних олій і святкових послаблень відрізняються. Визначте посильне правило зі священником; не прирівнюйте піст до самовільного голодування. Євхаристійний піст перед Причастям має окрему настанову. У пісні дні не припускайте дозволу вина, якщо його не зазначено в уставі; навіть за дозволом пити його не обов’язково. Алкоголь не потрібен для посту чи здоров’я й має ризики.",
                "Typikon and fasting for laypeople\nThe Typikon records traditional, often monastic degrees of fasting. Local practice varies regarding shellfish, oils and festal dispensations. Agree a sustainable rule with your priest; fasting is not self-imposed starvation. The Eucharistic fast before Communion has separate guidance. On fast days, do not assume wine is permitted unless the rubric says so, and even then it is optional. Alcohol is unnecessary for fasting or health and carries risks.")
            +"\n\n"+t(en,
                "Духовний зміст\nПоєднуйте стримання з молитвою, покаянням, читанням Святого Письма, милостинею й примиренням. Уникайте осуду, гніву, марнославства та надмірних розкошів; допомагайте потребуючим (Мф. 6:1–18; Іс. 58:6–7; Рим. 14).",
                "Spiritual purpose\nJoin abstinence to prayer, repentance, Scripture, almsgiving and reconciliation. Avoid judgment, anger, vanity and luxury; help those in need (Mt 6:1–18; Is 58:6–7; Rom 14).")
            +"\n\n"+t(en,
                "Повноцінна пожива для здорових дорослих\nЇжте достатньо й різноманітно, зважаючи на працю та рухову активність. У дозволену трапезу додавайте джерело білка (бобові, соя, тофу, горіхи й насіння; риба, яйця чи молочне, коли дозволено), крупи або картоплю, овочі та плоди. Не зводьте піст до самого хліба, макаронів, картоплі, солодощів чи смажених продуктів. Обирайте дозволені джерела корисних жирів: горіхи, мелене насіння льону або чіа; олію лише в дозволені дні.",
                "Balanced nutrition for healthy adults\nEat enough and vary your food to suit work and activity. Include a protein source at permitted meals (pulses, soya, tofu, nuts and seeds; fish, eggs or dairy when permitted), grains or potatoes, vegetables and fruit. Do not rely just on bread, pasta, potatoes, sweets or fried foods. Choose permitted sources of healthy fats: nuts, ground flaxseed or chia; add oil only when the rule allows it.")
            +"\n\n"+t(en,
                "Вітаміни й мінерали\nЗа тривалого або повторюваного виключення тваринної їжі забезпечте надійне джерело B12: збагачені продукти або харчова добавка. Залізо: бобові, цільнозернові продукти, зелень; поєднуйте їх із джерелами вітаміну C. Кальцій: збагачені рослинні напої, тофу з кальцієм, капуста, кунжут. Зважайте на вітамін D та йод (йодована сіль у помірній кількості або збагачені продукти). Потребу в добавках, зокрема B12, D, йоді, узгодьте з лікарем або дієтологом.",
                "Vitamins and minerals\nDuring prolonged or repeated avoidance of animal foods, ensure a reliable B12 source: fortified foods or a supplement. Iron: pulses, whole grains and greens; pair them with vitamin C sources. Calcium: fortified plant drinks, calcium-set tofu, cabbage and sesame. Pay attention to vitamin D and iodine (moderate amounts of iodised salt or fortified foods). Discuss whether you need supplements, including B12, D or iodine, with a clinician or dietitian.")
            +"\n\n"+t(en,
                "Пиття й безпека\nПийте воду регулярно; у спеку, за тривалої праці чи рухової активности потреба може зростати. За приписаного обмеження рідини дотримуйтеся лікарської настанови. Ця настанова не призначена дітям, вагітним, матерям, які годують, немічним літнім людям, за недостатньої маси тіла, розладів харчової поведінки, хронічної недуги (зокрема діабету, хвороб нирок) чи під час відновлення. Порадьтеся з лікарем або дієтологом і священником; зважайте також на важку працю й доступність продуктів. Не пропускайте ліків, не змінюйте самовільно їхньої дози чи часу вживання, не відмовляйтеся від потрібної їжі й пиття. За погіршення самопочуття припиніть небезпечні обмеження та зверніться по медичну допомогу. Це загальна інформація, не особистий медичний припис.",
                "Hydration and safety\nDrink water regularly; needs may rise with heat, prolonged work or activity. If you have a prescribed fluid restriction, follow clinical advice. This guide is not intended for children, pregnancy, breastfeeding, frail older adults, people who are underweight or have eating disorders, chronic illness (including diabetes or kidney disease), or those recovering from illness. Consult a clinician or dietitian and your priest; consider demanding work and food access as well. Do not skip medicines or change their dose or timing on your own, or withhold necessary food and fluids. If you become unwell, stop unsafe restrictions and seek medical care. This is general information, not an individual medical prescription.")
            +"\n\n"+t(en,
                "Джерела: церковний устав і настанови Православної Церкви в Америці; соборний документ про піст (2016); NHS і ВООЗ. Покликання наведено в розділі джерел.",
                "Sources: the Orthodox Church in America’s rubrics and pastoral guidance; the 2016 conciliar document on fasting; NHS and WHO. Links are listed in the sources section.");
    }
}
