package com.shlemko.upckpcalendar;
import java.util.ArrayList;
import java.util.List;

/** Selected Menaion hymns for devotional reading on the fixed commemoration.
 * Independent translations of traditional Slavonic and Greek texts for reading.
 * Fixed commemorations are deliberately independent of conditional service transfers.
 */
final class MenaionHymns {
    private MenaionHymns(){}
    // A joint office may have a single troparion but two separately addressed kontakia.
    private static final class Joint {
        final String firstUk,firstEn,secondUk,secondEn;
        final HymnCycle.Pair extra;
        Joint(String firstUk,String firstEn,String secondUk,String secondEn,HymnCycle.Pair extra){
            this.firstUk=firstUk;this.firstEn=firstEn;this.secondUk=secondUk;this.secondEn=secondEn;
            this.extra=extra;
        }
    }
    static final class Entry {
        final int key; final String uk,en; final HymnCycle.Pair hymn;
        private final Joint joint;
        Entry(int key,String uk,String en,HymnCycle.Pair hymn){
            this(key,uk,en,hymn,null);
        }
        private Entry(int key,String uk,String en,HymnCycle.Pair hymn,Joint joint){
            this.key=key;this.uk=uk;this.en=en;this.hymn=hymn;this.joint=joint;
        }
    }
    // The same troparion is printed for 29 and 30 June.
    private static final String CHIEF_APOSTLES_UK="Апостолів первопрестольні й вселенної учителі, Владику всіх моліть, щоб дарував світові мир, а душам нашим велику милість.";
    private static final String CHIEF_APOSTLES_EN="Chief among the apostles and teachers of the universe, entreat the Master of all to grant peace to the world and great mercy to our souls.";
    // Shared by the offices of 4 January and 25 August.
    private static final String HOLY_APOSTLES_UK="Святі апостоли, моліть милостивого Бога дарувати душам нашим прощення провин.";
    private static final String HOLY_APOSTLES_EN="Holy apostles, ask God in his mercy to forgive the offences of our souls.";
    static final Entry[] ENTRIES={
        new Entry(101,"Обрізання Господнє","Circumcision of the Lord",new HymnCycle.Pair("circumcision",1,3,"На вогнеподібному престолі на висотах сидячи з безначальним Отцем і божественним Твоїм Духом, Ти зволив народитися на землі від Діви, що не пізнала мужа, Твоєї Матері, Ісусе; тому й був обрізаний як восьмиденна людина. Слава всеблагому Твоєму задуму, слава Твоєму промислу, слава Твоєму зішестю, єдиний Чоловіколюбче.","Seated on the fiery throne on high with your Father without beginning and your divine Spirit, you willed to be born on earth of the Virgin who knew not man, your Mother, O Jesus; therefore you were circumcised as a man eight days old. Glory to your all-good purpose, glory to your providence, glory to your descent, only Lover of mankind.","Господь усіх терпить обрізання і як Благий відсікає людські гріхи, нині дарує спасіння світові. Радіє ж на висотах і святитель Творця, світлоносний божественний таїнник Христовий Василій.","The Lord of all undergoes circumcision and, as the Good One, cuts away human sins, giving salvation to the world today. The Creator's hierarch rejoices on high, Basil, the radiant divine initiate of Christ.")),
        new Entry(101,"Святитель Василій Великий","St Basil the Great",new HymnCycle.Pair("basil",1,4,"По всій землі пройшло віщання твоє, бо вона прийняла слово твоє, яким ти боголіпно навчав, пояснив природу сущого й прикрасив людські звичаї. Царське священство, преподобний отче, моли Христа Бога за спасіння наших душ.","Your proclamation went forth into all the earth, for it received your word, by which you taught worthily of God, explained the nature of things and adorned human conduct. Royal priesthood, holy father, pray to Christ God for the salvation of our souls.","Ти явився непохитною основою Церкви, подаючи всім людям непорушне господство, запечатуючи його своїми настановами, преподобний Василію, небоявлений.","You appeared as the unshaken foundation of the Church, granting all people steadfast dominion, sealing it with your precepts, holy Basil, revealer of heaven.")),
        new Entry(130,"Три святителі","Three Hierarchs",new HymnCycle.Pair("three_hierarchs",4,2,"Як однодумні з апостолами й учителі вселенної, Владику всіх моліть, щоб дарував світові мир, а душам нашим велику милість.","As those of one mind with the apostles and teachers of the universe, entreat the Master of all to grant peace to the world and great mercy to our souls.","Священних і богомовних проповідників, найвищих учителів, Господи, Ти прийняв до насолоди Твоїми благами й спокою; бо їхні труди і смерть Ти прийняв понад усяке всепалення, єдиний, Хто прославляє святих Своїх.","Lord, you received the holy and God-speaking heralds, the foremost teachers, into the enjoyment of your blessings and rest; you accepted their labors and death above every burnt offering, you alone who glorify your saints.")),
        new Entry(309,"Сорок Севастійських мучеників","Forty Martyrs of Sebaste",new HymnCycle.Pair("forty_martyrs",1,6,"Стражданнями святих, які за Тебе постраждали, ублагайся, Господи, і всі наші болісті зціли, Чоловіколюбче, молимося.","Through the sufferings of the saints who suffered for you, be entreated, Lord, and heal all our pains, O Lover of mankind, we pray.","Усе воїнство світу залишивши, до Владики на небесах ви прилучилися, сорок страстотерпців Господніх; пройшовши крізь вогонь і воду, блаженні, ви гідно прийняли славу з небес і безліч вінців.","Leaving every earthly army, you joined the Master in heaven, forty passion-bearers of the Lord; passing through fire and water, O blessed ones, you worthily received glory from heaven and a multitude of crowns.")),
        new Entry(423,"Великомученик Юрій","Great Martyr George",new HymnCycle.Pair("george",4,4,"Як визволитель полонених і захисник убогих, лікар немічних і поборник православних, переможний великомученику Юрію, моли Христа Бога за спасіння наших душ.","As liberator of captives and defender of the poor, physician of the sick and champion of the Orthodox, victorious great martyr George, pray to Christ God for the salvation of our souls.","Оброблений Богом, ти явився чесним працівником благочестя, зібравши собі снопи чеснот; посіявши зі сльозами, з радістю пожав, постраждавши ж до крові, прийняв Христа. Твоїми молитвами, святий, усім подаєш прощення гріхів.","Cultivated by God, you appeared as an honorable laborer of piety, gathering sheaves of virtues; sowing in tears you reaped in joy, and suffering unto blood you received Christ. Through your prayers, O saint, you grant forgiveness of sins to all.")),
        new Entry(508,"Апостол Іоан Богослов","Apostle John the Theologian",new HymnCycle.Pair("john_theologian",2,2,"Апостоле Христу Богові улюблений, поспіши визволити беззахисний народ. Приймає тебе, коли припадаєш, Той, Хто прийняв тебе, коли ти припав до Його грудей. Його моли, Богослове, щоб розвіяв хмару язичницьку, просячи нам миру й великої милості.","Beloved apostle of Christ God, hasten to deliver a defenseless people. He who received you when you leaned upon his breast receives you as you fall before him. Entreat him, O Theologian, to disperse the cloud of the nations, asking peace and great mercy for us.","Велич твою, дівственнику, хто оповість? Бо ти виточуєш чудеса, виливаєш зцілення і молишся за душі наші як богослов і друг Христовий.","Who can recount your greatness, O virgin? For you pour forth wonders, shed healings and pray for our souls as theologian and friend of Christ.")),
        new Entry(624,"Різдво Іоана Предтечі","Nativity of John the Baptist",new HymnCycle.Pair("nativity_baptist",4,3,"Пророче і Предтече пришестя Христового, гідно похвалити тебе не можемо ми, що з любов'ю шануємо тебе: бо неплідність матері й німота батька розв'язалися славним і чесним твоїм різдвом, і воплочення Сина Божого світові проповідується.","Prophet and Forerunner of Christ's coming, we who lovingly honor you cannot praise you worthily; for the barrenness of your mother and the silence of your father were loosed by your glorious and honorable birth, and the incarnation of the Son of God is proclaimed to the world.","Колись неплідна нині народжує Христового Предтечу, і він є сповненням усякого пророцтва: бо на Того, Кого пророки проповідували, він у Йордані поклав руку, явившись пророком, проповідником і Предтечею Божого Слова.","She who was barren now bears Christ's Forerunner, and he is the fulfillment of every prophecy: laying his hand in the Jordan upon him whom the prophets foretold, he appeared as prophet, herald and Forerunner of the Word of God.")),
        new Entry(629,"Апостоли Петро і Павло","Apostles Peter and Paul",new HymnCycle.Pair("peter_paul",4,2,CHIEF_APOSTLES_UK,CHIEF_APOSTLES_EN,"Твердих і богомовних проповідників, найвищих Твоїх апостолів, Господи, Ти прийняв до насолоди Твоїми благами й спокою; бо їхні страждання і смерть Ти прийняв понад усяке всепалення, єдиний Серцезнавче.","Lord, you received the steadfast and God-speaking heralds, the foremost of your apostles, into the enjoyment of your blessings and rest; their sufferings and death you accepted above every burnt offering, only Knower of hearts.")),
        new Entry(720,"Пророк Ілля","Prophet Elijah",new HymnCycle.Pair("elijah",4,2,"У тілі ангел, пророків основа, другий предтеча пришестя Христового, славний Ілля, що згори послав Єлисеєві благодать відганяти хвороби й очищати прокажених, тому й тим, хто шанує його, виточує зцілення.","An angel in the flesh, foundation of prophets, second forerunner of Christ's coming, glorious Elijah sent grace from above to Elisha to drive away diseases and cleanse lepers; therefore he pours forth healings to those who honor him.","Пророче і провидцю великих Божих діл, великоіменитий Ілле, словом твоїм стримавши дощові хмари, моли за нас єдиного Чоловіколюбця.","Prophet and seer of God's great deeds, renowned Elijah, who by your word restrained the clouds of rain, pray for us to the only Lover of mankind.")),
        new Entry(727,"Великомученик Пантелеймон","Great Martyr Panteleimon",new HymnCycle.Pair("panteleimon",3,5,"Страстотерпче святий і цілителю Пантелеймоне, моли милостивого Бога, щоб подав душам нашим прощення гріхів.","Holy passion-bearer and healer Panteleimon, entreat the merciful God to grant forgiveness of sins to our souls.","Наслідуючи Милостивого й прийнявши від Нього благодать зцілень, страстотерпче й мученику Христа Бога, молитвами твоїми душевні наші недуги зціли, повсякчас відганяючи спокуси ворога від тих, хто з вірою взиває: спаси нас, Господи.","Imitating the Merciful One and receiving from him the grace of healings, passion-bearer and martyr of Christ God, heal our spiritual infirmities through your prayers, always driving away the enemy's temptations from those who cry in faith: save us, Lord.")),
        new Entry(1001,"Покрова Пресвятої Богородиці","Protection of the Theotokos",new HymnCycle.Pair("protection",4,3,"Сьогодні ми, благовірні люди, світло святкуємо, осяяні Твоїм приходом, Богомати, і, споглядаючи на Твій пречистий образ, зворушено промовляємо: покрий нас чесним Твоїм покровом і визволи нас від усякого зла, молячи Сина Твого, Христа Бога нашого, спасти душі наші.","Today we faithful celebrate in light, overshadowed by your coming, Mother of God; looking upon your spotless image, we cry with compunction: cover us with your honorable protection and deliver us from every evil, entreating your Son, Christ our God, to save our souls.","Діва нині предстоїть у церкві й із хорами святих невидимо за нас молиться Богові; ангели зі святителями поклоняються, апостоли з пророками радіють: бо за нас молить Богородиця предвічного Бога.","Today the Virgin stands in the church and with the choirs of saints invisibly prays to God for us; angels with hierarchs worship, apostles with prophets rejoice, for the Mother of God entreats the God before all ages on our behalf.")),
        new Entry(1113,"Святитель Іоан Золотоустий","St John Chrysostom",new HymnCycle.Pair("chrysostom",8,6,"Благодать уст твоїх, немов світло вогню, засяявши, просвітила вселенну, скарби несріблолюбства світові здобула і висоту смиренномудрості нам показала. Але, навчаючи словами твоїми, отче Іоане Золотоустий, моли Слово, Христа Бога, спасти душі наші.","The grace of your lips shone like a fiery light and enlightened the universe, gained for the world treasures of freedom from avarice, and showed us the height of humility. As you teach us by your words, father John Chrysostom, entreat the Word, Christ God, to save our souls.","З небес прийняв ти божественну благодать і устами твоїми всіх навчаєш поклонятися єдиному в Тройці Богові, Іоане Золотоустий, всеблаженний, преподобний; гідно хвалимо тебе, бо ти наставник наш, що божественне пояснюєш.","You received divine grace from heaven and by your lips teach all to worship the one God in Trinity, all-blessed and holy John Chrysostom. Worthily we praise you, for you are our teacher, explaining divine things.")),
        new Entry(1130,"Апостол Андрій Первозваний","Apostle Andrew the First-called",new HymnCycle.Pair("andrew",4,2,"Як первозваний з апостолів і брат верховного, Владику всіх моли, Андрію, щоб дарував світові мир, а душам нашим велику милість.","As the first-called of the apostles and brother of their chief, O Andrew, entreat the Master of all to grant peace to the world and great mercy to our souls.","Мужності однойменного богословця і Церкви верховного послідовника, Петрового родича, похвалімо, бо як колись йому, так і нині нам взиває: прийдіть, ми знайшли Жаданого.","Let us praise the herald of God whose name signifies courage, follower of the Church's chief and kinsman of Peter, for as once to him, so now to us he cries: come, we have found the Desired One.")),
        new Entry(1227,"Первомученик Стефан","Protomartyr Stephen",new HymnCycle.Pair("stephen",4,3,"Царським вінцем увінчалася голова твоя за подвиги, яких ти зазнав за Христа Бога, страстотерпче перший серед мучеників; ти викрив юдейське безумство, побачив Спасителя праворуч Отця. Його моли за душі наші.","Your head was crowned with a royal crown for the struggles you endured for Christ God, first passion-bearer among martyrs; you rebuked the folly of the Judeans and saw the Savior at the Father's right hand. Entreat him for our souls.","Учора Владика до нас тілом прийшов, а нині раб від тіла відходить; учора Цар тілом народився, нині раб камінням побивається. Заради Нього й помирає первомученик і божественний Стефан.","Yesterday the Master came to us in the flesh, and today the servant departs from the body; yesterday the King was born in the flesh, today the servant is stoned. For his sake the protomartyr and divine Stephen dies.")),
        new Entry(503,"Преподобний Феодосій Києво-Печерський","Venerable Theodosius of the Kyiv Caves",new HymnCycle.Pair("theodosius_kyiv",8,3,"Зійшовши на висоту чеснот і змолоду полюбивши чернече життя, ти мужньо досяг бажаного й оселився в печері. Прикрасивши життя постом і світлістю, ти перебував у молитвах, немов безплотний, і засяяв у землі Русі, наче світле світило, отче Феодосію. Моли Христа Бога за спасіння наших душ.","Ascending to the heights of virtue and loving the monastic life from youth, you courageously attained your desire and dwelt in a cave. Adorning your life with fasting and radiance, you persevered in prayer as one bodiless and shone in the land of Rus like a bright luminary, father Theodosius. Entreat Christ God to save our souls.","Вшануймо нині зорю Русі, що засяяла від сходу й прийшла до заходу, збагативши всю цю країну чудесами й чеснотою, а всіх нас — ділом і благодаттю чернечого уставу: блаженного Феодосія.","Today let us honor the star of Rus that shone from the east and came to the west, enriching this whole land with wonders and virtue, and all of us with the work and grace of the monastic rule: blessed Theodosius.")),
        new Entry(715,"Рівноапостольний князь Володимир","Equal-to-the-Apostles Prince Volodymyr",new HymnCycle.Pair("volodymyr",4,8,"Ти уподібнився купцеві, що шукає добрих перлин, славновладний Володимире, сидячи на високому престолі матері міст, Богом береженого Києва. Досліджуючи й посилаючи до Царгорода дізнатися про православну віру, ти знайшов безцінну перлину — Христа, Який обрав тебе, наче другого Павла, і струсив із тебе в святій купелі сліпоту душевну й тілесну. Тому святкуємо твоє успіння ми, народ твій; моли за спасіння правителів твоєї держави Русі й безлічі її підданих.","You became like a merchant seeking fine pearls, glorious ruler Volodymyr, seated upon the high throne of the mother of cities, God-protected Kyiv. Inquiring and sending to Constantinople to learn the Orthodox faith, you found the priceless pearl, Christ, who chose you as a second Paul and shook off your spiritual and bodily blindness in the holy font. Therefore we, your people, celebrate your repose; pray for the salvation of the rulers of your realm of Rus and the multitude of its subjects.","Уподібнившись великому апостолові Павлу в зрілих літах, всеславний Володимире, ти залишив усі помисли й старання про ідолів як дитяче мудрування і, як муж досконалий, прикрасився багряницею божественного хрещення. І нині, з радістю стоячи перед Спасом Христом, моли за спасіння правителів держави Русі й безлічі її підданих.","Resembling the great apostle Paul in your mature years, all-glorious Volodymyr, you left behind all your thoughts and zeal for idols as childish things and, as a mature man, were adorned with the purple of divine baptism. And now standing joyfully before Christ the Savior, pray for the salvation of the rulers of the realm of Rus and the multitude of its subjects.")),
        new Entry(724,"Благовірні князі-страстотерпці Борис і Гліб","Passion-bearers Princes Borys and Hlib",new HymnCycle.Pair("borys_hlib",2,3,"Істинні страстотерпці й справжні послухачі Христового Євангелія, цнотливий Романе з незлобивим Давидом, ви не противилися ворогові, що був вашим братом, який убивав ваші тіла, але не міг торкнутися душ. Нехай плаче злий владолюбець, а ви, радіючи з хорами ангелів і стоячи перед Святою Тройцею, моліться, щоб держава ваших співвітчизників була угодною Богові й щоб спаслися сини Русі.","True passion-bearers and faithful followers of Christ's Gospel, chaste Roman and gentle David, you did not resist your enemy who was your brother, who killed your bodies but could not touch your souls. Let the wicked lover of power lament; you, rejoicing with the choirs of angels and standing before the Holy Trinity, pray that the realm of your compatriots may be pleasing to God and the children of Rus may be saved.","Засяяла нині преславна пам'ять ваша, благородні страстотерпці Христові, Романе й Давиде, скликаючи нас до прославлення Христа Бога нашого. Тому, припадаючи до святині ваших мощей, приймаємо дар зцілень вашими молитвами, святі: бо ви є божественні лікарі.","Today your glorious memory has dawned, noble passion-bearers of Christ, Roman and David, calling us to glorify Christ our God. Therefore, falling before the shrine of your relics, we receive the gift of healings through your prayers, O saints, for you are divine physicians.")),
        new Entry(102,"Преподобний Серафим Саровський","Venerable Seraphim of Sarov",new HymnCycle.Pair("seraphim",4,2,"З юності Христа полюбив ти, преподобний, і Йому єдиному служити палко бажав, у пустельному житті своєму невпинною молитвою і працею подвизався, зворушеним серцем любов Христову здобувши. Небесним серафимам у піснеспівах співучаснику, у любові до тих, хто до тебе приходить, Христа наслідуючи, ти явився улюбленим обранцем Божої Матері. Тому взиваємо до тебе: спасай нас своїми молитвами, радосте наша, ревний перед Богом заступнику, Серафиме блаженний.","From youth you loved Christ, venerable one, and fervently desired to serve him alone. In your life in the wilderness you labored in ceaseless prayer and work, gaining the love of Christ with a contrite heart. Fellow singer with the heavenly seraphim, imitator of Christ in love for those who come to you, you became the beloved chosen one of the Mother of God. Therefore we cry to you: save us through your prayers, our joy, fervent intercessor before God, blessed Seraphim.","Красу світу й усе тлінне в ньому залишивши, преподобний, ти оселився в Саровській обителі й, ангельськи там проживши, став для багатьох шляхом до спасіння. Тому Христос прославив тебе, отче Серафиме, і збагатив даром зцілень та чудес. Тому взиваємо до тебе: радій, Серафиме, преподобний отче наш.","Leaving the beauty of the world and all that is corruptible in it, venerable one, you dwelt in the monastery of Sarov. Living there like an angel, you became a path to salvation for many. Therefore Christ glorified you, father Seraphim, and enriched you with the gift of healings and wonders. Thus we cry to you: rejoice, Seraphim, our venerable father.")),
        new Entry(1026,"Великомученик Димитрій Солунський","Great Martyr Demetrius",new HymnCycle.Pair("demetrius",3,2,"Великого в бідах захисника знайшла в тобі вселенна, страстотерпче, що перемагаєш язичників. Як ти скинув гординю Лія і надихнув Нестора на відважний подвиг, так, святий Димитрію, молися Христу Богу, щоб дарував нам велику милість.","The universe found in you a great defender in distress, passion-bearer, who conquers the nations. As you cast down the pride of Lyaeus and made Nestor bold for his contest, so, holy Demetrius, entreat Christ God to grant us great mercy.","Потоками твоєї крові, Димитрію, Бог забарвив Церкву в багряницю, давши тобі непереможну силу й зберігаючи твоє місто неушкодженим, бо ти є його утвердження.","With streams of your blood, Demetrius, God dyed the Church crimson, granting you invincible strength and preserving your city unharmed, for you are its foundation.")),
        new Entry(829,"Усікновення глави Іоана Предтечі","Beheading of John the Baptist",new HymnCycle.Pair("beheading_baptist",2,5,"Пам’ять праведного супроводжується похвалами, тобі ж, Предтече, досить Господнього свідчення: бо ти воістину явився найшанованішим із пророків, сподобившись у водах охрестити Того, Кого проповідував. Тому, за істину з радістю постраждавши, ти благовістив і тим, хто в пеклі, Бога, явленого тілом, Який бере на Себе гріх світу й дарує нам велику милість.","The memory of the righteous is accompanied by praise, but for you, Forerunner, the Lord's testimony suffices. You truly appeared more honored than the prophets, being counted worthy to baptize in the waters the One you proclaimed. Therefore, suffering joyfully for the truth, you announced even to those in Hades God manifested in the flesh, who takes away the sin of the world and grants us great mercy.","Славне усікновення Предтечі було певним божественним промислом, щоб і тим, хто в пеклі, він проповідував пришестя Спасителя. Нехай же ридає Іродіада, яка випросила беззаконне вбивство: бо полюбила не Божий закон і не вічне життя, а оманливе й дочасне.","The glorious beheading of the Forerunner was a divine dispensation, that he might proclaim the Savior's coming even to those in Hades. Let Herodias lament, who demanded the lawless murder: for she loved neither God's law nor eternal life, but that which is deceptive and temporary.")),
        new Entry(107,"Собор Іоана Предтечі","Synaxis of John the Baptist",new HymnCycle.Pair("synaxis_baptist",2,6,"Пам’ять праведного супроводжується похвалами, тобі ж, Предтече, досить Господнього свідчення: бо ти воістину явився найшанованішим із пророків, сподобившись у водах охрестити Того, Кого проповідував. Тому, за істину з радістю постраждавши, ти благовістив і тим, хто в пеклі, Бога, явленого тілом, Який бере на Себе гріх світу й дарує нам велику милість.","The memory of the righteous is accompanied by praise, but for you, Forerunner, the Lord's testimony suffices. You truly appeared more honored than the prophets, being counted worthy to baptize in the waters the One you proclaimed. Therefore, suffering joyfully for the truth, you announced even to those in Hades God manifested in the flesh, who takes away the sin of the world and grants us great mercy.","Злякавшись Твого пришестя у плоті, Йордан зі страхом повертався назад; Іоан же, виконуючи пророче служіння, у трепеті відступав. Ангельські чини жахалися, бачачи Тебе, що тілом хрестився у водах, і всі, хто був у темряві, осяялися, оспівуючи Тебе, Який явився і просвітив усе.","Fearing your coming in the flesh, the Jordan turned back in fear; John, fulfilling his prophetic ministry, drew back in trembling. The angelic ranks were awestruck, seeing you baptized in the waters in the flesh, and all who were in darkness were illumined, singing to you who appeared and enlightened all.")),
        // Separate dated texts and variant choices are documented in audit/APOSTLE_HYMNS.md.
        new Entry(425,"Апостол і євангеліст Марко","Apostle and Evangelist Mark",
            new HymnCycle.Pair("mark_evangelist",3,2,
                "Навчений первоверховним Петром, ти став апостолом Христовим і засяяв народам, немов сонце, ставши окрасою Александрії, блаженний. Через тебе Єгипет визволився від омани. Ти, світосяйний стовпе Церкви, просвітив усіх євангельським ученням. Тому, вшановуючи твою пам’ять, ми світло святкуємо. Богогласний Марку, моли Бога, Якого ти благовістив, дарувати душам нашим прощення гріхів.",
                "Taught by Peter, chief of the apostles, you became an apostle of Christ. Like the sun you shone upon the nations, blessed one, and became the glory of Alexandria. Through you Egypt was freed from error. A shining pillar of the Church, you enlightened all with the teaching of the Gospel. So we keep your memory with joy. Mark, herald of God, pray to the God you proclaimed to grant our souls forgiveness of sins.",
                "Прийнявши з висоти благодать Духа, ти, апостоле, розірвав хитросплетіння красномовців. Проповідуючи Божественне Євангеліє, ти вловив у сіті всі народи й привів їх до свого Владики, всеславний Марку.",
                "Apostle, you received the grace of the Spirit from above and tore apart the tangled arguments of the orators. By preaching the divine Gospel, glorious Mark, you drew all nations into your net and led them to your Master.")),
        new Entry(430,"Апостол Яків Зеведеїв","Apostle James son of Zebedee",
            new HymnCycle.Pair("james_zebedee",3,2,
                "Всехвальний Якове, ти був обраним апостолом Христовим і рідним братом улюбленого Богослова. Випроси тим, хто оспівує тебе, прощення гріхів, а душам нашим велику милість.",
                "James, worthy of all praise, you were a chosen apostle of Christ and the brother of the beloved Theologian. Ask forgiveness of sins for those who sing your praises and great mercy for our souls.",
                "Почувши Божий голос, що кликав тебе, ти, славний Якове, поставив цей поклик вище від любові до батька й разом із братом поспішив до Христа. З ним ти сподобився побачити Божественне Преображення Господнє.",
                "When you heard the voice of God calling you, glorious James, you set that call above your love for your father and hastened to Christ with your brother. With him you were found worthy to behold the Lord’s divine Transfiguration.")),
        new Entry(619,"Апостол Юда, брат Господній","Apostle Jude, brother of the Lord",
            new HymnCycle.Pair("jude_brother",1,2,
                "Знаючи тебе, Юдо, як родича Христового й непохитного мученика, побожно прославляємо тебе, бо ти подолав оману й зберіг віру. Тому сьогодні, святкуючи твою пресвяту пам’ять, молитвами твоїми одержуємо відпущення гріхів.",
                "Jude, we know you as a kinsman of Christ and a steadfast martyr. We praise you with reverence, for you overcame deceit and kept the faith. As we celebrate your most holy memory today, we receive pardon for our sins through your prayers.",
                "Непохитний розумом, ти став обраним учнем і нездоланним стовпом Церкви Христової. Ти проповідував народам Христове слово, закликаючи вірити в єдине Божество. Прославлений Богом, ти прийняв дар зцілення від недуг тих, хто звертається до тебе, всехвальний апостоле Юдо.",
                "Steadfast in mind, you proved to be a chosen disciple and an unshakeable pillar of Christ’s Church. You proclaimed the word of Christ to the nations, calling them to believe in the one Godhead. Glorified by God, you received the gift of healing the ailments of those who seek your aid, Jude, apostle worthy of all praise.")),
        new Entry(630,"Собор дванадцятьох апостолів","Synaxis of the Twelve Apostles",
            new HymnCycle.Pair("twelve_apostles",4,2,CHIEF_APOSTLES_UK,CHIEF_APOSTLES_EN,
                "Сьогодні Христос, Скеля, світло прославляє скелю віри, найвизначнішого з учнів, а з Павлом і весь собор Дванадцятьох. З вірою звершуючи їхню пам’ять, прославляємо Того, Хто їх прославив.",
                "Today Christ the Rock bestows radiant glory on the rock of faith, foremost of the disciples, and on Paul together with the whole assembly of the Twelve. Keeping their memory in faith, we glorify him who glorified them.")),
        new Entry(1006,"Апостол Фома","Apostle Thomas",
            new HymnCycle.Pair("thomas_apostle",2,4,
                "Ти став учнем Христовим і ввійшов до божественного собору апостолів. Своїм невір’ям ти засвідчив Христове Воскресіння, а дотиком переконався в істинності Його пречистих страстей. Всехвальний Фомо, і нині проси для нас миру й великої милості.",
                "You became a disciple of Christ and joined the sacred company of the apostles. Your very unbelief bore witness to Christ’s Resurrection, and by touch you knew the truth of his most pure Passion. Thomas, worthy of all praise, ask for us even now the gift of peace and great mercy.",
                "Сповнений благодаті премудрості, апостол Христовий і вірний служитель у покаянні взивав до Тебе: «Ти Бог мій і Господь мій!»",
                "Filled with the grace of wisdom, Christ’s apostle and faithful servant cried out to you in repentance, ‘You are my God and my Lord!’")),
        new Entry(1009,"Апостол Яків Алфеїв","Apostle James son of Alphaeus",
            new HymnCycle.Pair("james_alphaeus",3,2,
                "Святий апостоле Якове, моли милостивого Бога дарувати душам нашим прощення провин.",
                "Holy apostle James, ask God in his mercy to forgive the offences of our souls.",
                "Усі прославмо Якова, вісника Божого, який міцно закорінив учення премудрості в душах побожних. Стоячи перед престолом слави Владики, він радіє з усіма ангелами й невпинно молиться за всіх нас.",
                "Let us all acclaim James as a herald of God, for he planted the teachings of wisdom firmly in the souls of the devout. Before the throne of the Master’s glory he rejoices with all the angels and prays unceasingly for us all.")),
        new Entry(1018,"Апостол і євангеліст Лука","Apostle and Evangelist Luke",
            new HymnCycle.Pair("luke_evangelist",5,2,
                "Священними піснями похвалімо святого апостола Луку, оспіваного всіма й славного в Церкві Христовій. Він оповів про діяння апостолів і записав світле Євангеліє Христове. Як лікар, він зцілює людські немочі, тілесні недуги й душевні рани та невпинно молиться за наші душі.",
                "With sacred hymns let us honour the holy apostle Luke, acclaimed by all and glorious in Christ’s Church. He recounted the acts of the apostles and set down the radiant Gospel of Christ. As a physician he heals human frailty, bodily illness and the wounds of the soul, praying without ceasing for our souls.",
                "Прославмо богонатхненного Луку, проповідника істинного благочестя, красномовного вісника невимовних таїн і зірку Церкви. Бо Слово, Яке єдине знає людські серця, обрало його разом із мудрим Павлом навчати народи.",
                "Let us glorify Luke, inspired by God, who preached true devotion and spoke eloquently of mysteries beyond words. He is a star of the Church, for the Word, who alone knows human hearts, chose him with wise Paul to teach the nations.")),
        new Entry(1114,"Апостол Филип","Apostle Philip",
            new HymnCycle.Pair("philip_apostle",3,8,
                "Прикрашається вселенна, радіє Ефіопія, немов увінчана вінцем. Просвічена тобою, вона світло святкує твою пам’ять, богомовний Филипе. Ти навчив усіх вірити в Христа й завершив свій шлях гідно Євангелія. Тому Ефіопія сміливо простягає руки до Бога. Моли Його дарувати нам велику милість.",
                "The world is adorned and Ethiopia rejoices as if crowned. Enlightened by you, she keeps your memory with joy, Philip, herald of God. You taught all to put their faith in Christ and finished your course in a manner worthy of the Gospel. So Ethiopia boldly stretches out her hands to God. Pray to him to grant us great mercy.",
                "Твій учень і друг, що наслідував Тебе у стражданнях, богомовний Филип сповістив усій вселенній, що Ти Бог. За його молитвами й заступництвом Богородиці збережи, Многомилостивий, Церкву Твою і кожне Твоє місто від беззаконних ворогів.",
                "Philip, your disciple and friend, followed you in your Passion and proclaimed to the whole world that you are God. In your abundant mercy, through his prayers and the intercession of the Theotokos, guard your Church and every city of yours from lawless foes.")),
        new Entry(1116,"Апостол і євангеліст Матфей","Apostle and Evangelist Matthew",
            new HymnCycle.Pair("matthew_evangelist",3,4,
                "Владика Христос, Який з благості Своєї явився на землі людям, покликав тебе від митниці. Ти з ревністю пішов за Ним і став обраним апостолом, що на весь світ голосно звістив Євангеліє. Тому шануємо твою святу пам’ять, богомовний Матфею. Моли милостивого Бога дарувати душам нашим прощення гріхів.",
                "Christ the Master, who in his goodness appeared among us on earth, called you away from the tax booth. You eagerly followed him and became a chosen apostle, proclaiming the Gospel in a voice heard throughout the world. So we honour your sacred memory, Matthew, herald of God. Ask the merciful God to grant our souls forgiveness of sins.",
                "Скинувши ярмо митарства, ти взяв на себе ярмо праведності й став найвправнішим купцем, принісши скарб премудрості з висоти. Звідти ти звістив слово істини й підніс зневірені душі, описавши годину Суду.",
                "You cast off the yoke of collecting taxes and took upon yourself the yoke of righteousness. A merchant of surpassing skill, you brought the treasure of wisdom from above. From there you proclaimed the word of truth and lifted up downcast souls by writing of the hour of judgement.")),
        // Witnesses and alternative texts for the following entries: audit/FIXED_HYMNS.md.
        new Entry(104,"Собор сімдесятьох апостолів","Synaxis of the Seventy Apostles",
            new HymnCycle.Pair("seventy_apostles",3,2,
                HOLY_APOSTLES_UK,HOLY_APOSTLES_EN,
                "Вірні, побожно прославмо піснями собор сімдесятьох учнів Христових. Від них усі ми навчилися шанувати нероздільну Тройцю, і вони й далі сяють як світильники божественної віри.",
                "Let us, the faithful, sing with reverence of the company of Christ’s seventy disciples. From them we all learnt to worship the undivided Trinity, and they still shine as lamps of divine faith.")),
        new Entry(116,"Поклоніння оковам апостола Петра","Veneration of the Chains of Apostle Peter",
            new HymnCycle.Pair("chains_peter",4,2,
                "Не залишаючи Рима, ти прийшов до нас у чесних оковах, які носив, первоверховний апостоле. З вірою вклоняючись їм, благаємо тебе своїми молитвами до Бога випросити нам велику милість.",
                "Without leaving Rome you have come to us, foremost of the apostles, in the precious chains you once wore. As we venerate them in faith, we beg you to obtain great mercy for us by your prayers to God.",
                "Прославмо великого Петра, першого серед апостолів, учня божественної істини, і з вірою цілуймо його окови, приймаючи відпущення провин.",
                "Let us praise the great Peter, first among the apostles and disciple of divine truth. Let us kiss his chains in faith and receive pardon for our offences.")),
        new Entry(125,"Святитель Григорій Богослов","St Gregory the Theologian",
            new HymnCycle.Pair("gregory_theologian",1,3,
                "Пастуша сопілка твого богослов’я перемогла сурми красномовців. Бо ти дослідив глибини Духа й одержав ще й дар прекрасного слова. Отче Григорію, моли Христа Бога про спасіння душ наших.",
                "The shepherd’s pipe of your theology outplayed the trumpets of the orators. You searched the depths of the Spirit and were granted the beauty of eloquence as well. Father Gregory, pray to Christ our God for the salvation of our souls.",
                "Славний Григорію, своїм богословським словом ти розплутав хитросплетіння красномовців і прикрасив Церкву витканою на небесах ризою православ’я. Зодягнена в неї, Церква разом із нами, твоїми дітьми, виголошує: «Радуйся, отче, найвидатніший розуме богослов’я!»",
                "Glorious Gregory, your words of theology unravelled the arguments of the orators. You adorned the Church with the robe of Orthodoxy woven in heaven. Clothed in it, she cries out with us, your children, ‘Rejoice, Father, foremost among the great minds of theology!’")),
        new Entry(224,"Перше і друге знайдення глави Предтечі","First and Second Finding of the Baptist’s Head",
            new HymnCycle.Pair("forerunner_first_second",4,2,
                "Засяявши із землі, глава Предтечі випромінює для вірних цілюще світло нетління. На небі вона збирає безліч ангелів, а на землі скликає рід людський, щоб одностайно піднести славу Христу Богові.",
                "Shining forth from the earth, the head of the Forerunner sheds rays of incorruption and healing upon the faithful. It gathers a multitude of angels above and summons the human race below to glorify Christ our God with one voice.",
                "Пророче Божий і Предтече благодаті, ми знайшли в землі твою главу, немов найсвятішу троянду, і повсякчас одержуємо зцілення. Бо й нині, як колись, ти проповідуєш світові покаяння.",
                "Prophet of God and Forerunner of grace, we have found your head in the earth like a most sacred rose. We continually receive healing, for once again, as of old, you preach repentance to the world.")),
        new Entry(509,"Перенесення мощей святителя Миколая","Translation of the relics of St Nicholas",
            new HymnCycle.Pair("nicholas_translation",4,3,
                "Не залишаючи духом своєї батьківщини, Мир Лікійських, ти, архиєрею Миколаю, тілом був славно перенесений до міста Барі. Своїм прибуттям ти звеселив безліч людей і зцілив недужих. Тому просимо тебе, святителю Миколаю, моли Христа Бога спасти наші душі.",
                "Bishop Nicholas, in spirit you never left your home, Myra in Lycia, while your body was borne in glory to the city of Bari. Your arrival brought joy to multitudes and healing to the sick. So we ask you, holy Nicholas, to pray to Christ our God to save our souls.",
                "Немов зоря, засяяли зі сходу до заходу твої мощі, святителю Миколаю. Освятилося море твоїм переходом, і місто Барі через тебе приймає благодать. Заради нас ти явився надзвичайним чудотворцем, дивовижним і милостивим.",
                "Like a star your relics rose and shone from east to west, holy Nicholas. Your passage sanctified the sea, and through you the city of Bari receives grace. For our sake you have shown yourself a wondrous worker of miracles, marvellous and merciful.")),
        new Entry(525,"Третє знайдення глави Предтечі","Third Finding of the Baptist’s Head",
            new HymnCycle.Pair("forerunner_third",4,6,
                "Як божественний скарб, захований у землі, Христос відкрив нам твою главу, пророче й Предтече. Зібравшись усі на свято її знайдення, богонатхненними піснями оспіваймо Спаса, Який твоїми молитвами визволяє нас від тління.",
                "Prophet and Forerunner, Christ revealed your head to us like a divine treasure hidden in the earth. Gathered to celebrate its discovery, let us all sing inspired hymns to the Saviour who delivers us from corruption through your prayers.",
                "Предтеча, божественний стовп світла у світі, світильник Сонця, явив на краях землі свою світлоносну й святу главу. Він освячує тих, хто з вірою вклоняється їй і взиває: «Премудрий Хрестителю Христів, спаси всіх нас!»",
                "The Forerunner, a divine pillar of light in the world and the lamp of the Sun, has revealed his radiant and holy head to the ends of the earth. He sanctifies those who venerate it in faith and cry, ‘Most wise Baptist of Christ, save us all!’")),
        new Entry(611,"Апостоли Варфоломій і Варнава","Apostles Bartholomew and Barnabas",
            new HymnCycle.Pair("bartholomew_barnabas",3,3,
                "Прийнявши в силі Духа вогненний дар слова, ви всюди проповідували Слово, Яке прийшло у плоті. Заради Нього одному з вас відтяли голову, а другого побили камінням. Варфоломію й Варнаво, ви окраса апостольського собору. Тому шануємо вашу пам’ять і просимо вас молити Христа Бога дарувати нам прощення гріхів.",
                "By the power of the Spirit you received a tongue of fire and everywhere proclaimed the Word who came in the flesh. For his sake one of you was beheaded and the other stoned. Bartholomew and Barnabas, you adorn the company of the apostles. We honour your memory and ask you to pray to Christ our God to grant us forgiveness of sins.",
                "Ти був воістину вірним слугою Господа і став першим серед сімдесятьох апостолів. Разом із Павлом ти осяяв світ проповіддю, звіщаючи всім Христа Спасителя. Тому, Варнаво, ми піснями вшановуємо твою святу пам’ять.",
                "You served the Lord in all truth and stood foremost among the seventy apostles. Together with Paul you made your preaching shine, announcing Christ the Saviour to all. So we keep your holy memory in hymns, Barnabas."),
            new Joint("Апостол Варнава","Apostle Barnabas","Апостол Варфоломій","Apostle Bartholomew",
                new HymnCycle.Pair("bartholomew_june",0,4,"","",
                    "Ти засяяв над уселенною, немов велике сонце, скеровуючи до світла тих, хто шанує тебе, променями вчення й дивовижних чудес, Варфоломію, апостоле Господній.",
                    "Bartholomew, apostle of the Lord, you rose like a great sun over the world. The rays of your teaching and awe-inspiring miracles guide those who honour you towards the light."))),
        new Entry(711,"Рівноапостольна княгиня Ольга","Equal-to-the-Apostles Princess Olha",
            new HymnCycle.Pair("olha",1,4,
                "Окриливши свій розум богопізнанням, ти піднеслася над усім видимим творінням, шукаючи Бога, Творця всього. Знайшовши Його, ти прийняла нове народження у Хрещенні й, куштуючи від дерева життя, перебуваєш нетлінною повіки, приснославна Ольго.",
                "Knowledge of God gave wings to your mind. You soared above all visible creation in search of God, the Maker of all. Having found him, you were born anew in baptism. Tasting the fruit of the tree of life, you abide for ever beyond corruption, ever-glorious Olha.",
                "Сьогодні явилася благодать Бога всіх, прославивши на Русі богомудру Ольгу. Її молитвами, Господи, даруй людям прощення гріхів.",
                "Today the grace of the God of all has appeared, glorifying Olha, wise in God, in the land of Rus’. Through her prayers, Lord, grant your people forgiveness of sins.")),
        new Entry(722,"Рівноапостольна Марія Магдалина","Equal-to-the-Apostles Mary Magdalene",
            new HymnCycle.Pair("mary_magdalene",1,3,
                "Достойна шани Маріє Магдалино, ти пішла за Христом, Який заради нас народився від Діви, і берегла Його заповіді та закони. Тому сьогодні, святкуючи твою пресвяту пам’ять, твоїми молитвами одержуємо відпущення гріхів.",
                "Worthy of honour, Mary Magdalene, you followed Christ, born of the Virgin for our sake, and kept his commandments and laws. As we celebrate your most holy memory today, we receive pardon for our sins through your prayers.",
                "Стоячи з багатьма іншими біля Хреста Спасителя, ти, преславна, поділяла скорботу Матері Господньої і, проливаючи сльози, підносила таку хвалу: «Що це за дивне чудо? Той, Хто тримає все творіння, зволив постраждати. Слава могутності Твоїй!»",
                "Glorious one, you stood with many others at the Saviour’s Cross and shared the grief of the Lord’s Mother. Through your tears you offered this praise, ‘What strange wonder is this? He who upholds all creation has chosen to suffer. Glory to your power!’")),
        new Entry(809,"Апостол Матфій","Apostle Matthias",
            new HymnCycle.Pair("matthias",3,4,
                "Святий апостоле Матфію, моли милостивого Бога дарувати душам нашим прощення провин.",
                "Holy apostle Matthias, ask God in his mercy to forgive the offences of our souls.",
                "Твоє слово, сяючи, немов сонце, обійшло весь світ і благодаттю просвічує Церкву, зібрану з язичників, чудотворче, апостоле Матфію.",
                "Your proclamation, radiant as the sun, has gone out to all the world. Its grace enlightens the Church gathered from the Gentiles, Matthias, apostle and wonderworker.")),
        new Entry(825,"Перенесення мощей апостола Варфоломія та апостол Тит",
            "Translation of the relics of Apostle Bartholomew and Apostle Titus",
            new HymnCycle.Pair("bartholomew_titus",3,2,
                HOLY_APOSTLES_UK,HOLY_APOSTLES_EN,
                "Ти став сподвижником Павла, апостоле, і разом із ним сповістив нам слово божественної благодаті, приснопам’ятний Тите, віснику Божих таїн. Тому взиваємо до тебе: «Не переставай молитися за всіх нас!»",
                "Apostle, you became Paul’s companion and with him proclaimed to us the word of divine grace. Titus, ever remembered, herald of God’s mysteries, we cry out to you, ‘Never cease to pray for us all!’"),
            new Joint("Апостол Тит","Apostle Titus","Апостол Варфоломій","Apostle Bartholomew",
                new HymnCycle.Pair("bartholomew_august",0,4,"","",
                    "Ти став великим сонцем Церкви, сяйвом учення й дивовижними чудесами просвічуючи тих, хто оспівує тебе, Варфоломію, апостоле Господній.",
                    "You became a great sun for the Church, Bartholomew, apostle of the Lord. Your radiant teaching and awe-inspiring miracles enlighten those who sing your praises."))),
        // Both hymns here follow the Greek text, including its tone 4 apolytikion.
        new Entry(1023,"Апостол Яків, брат Господній","Apostle James, the Brother of the Lord",
            new HymnCycle.Pair("james_brother_greek",4,4,
                "Праведний Якове, як учень Господній ти прийняв Євангеліє, як мученик маєш непохитність, як брат Господній — дерзновення, як святитель — дар заступатися за нас. Благай Христа Бога про спасіння душ наших.",
                "Righteous James, as a disciple of the Lord you welcomed the Gospel. As a martyr you stand firm, as the Lord’s brother you speak with boldness and as a bishop you intercede for us. Plead with Christ our God for the salvation of our souls.",
                "Бог Слово, Єдинородний Син Отця, прийшов до нас в останні дні й поставив тебе, богонатхненний Якове, першим пастирем і вчителем єрусалимлян та вірним розпорядником духовних таїн. Тому всі ми шануємо тебе, апостоле.",
                "God the Word, the Only-begotten of the Father, came among us in these last days. He made you, inspired James, the first shepherd and teacher of the people of Jerusalem and a faithful steward of spiritual mysteries. For this we all honour you, Apostle.")),
        // The printed fixed offices have the same texts as these two weekday pairs.
        new Entry(1108,"Собор архістратига Михаїла","Synaxis of Archangel Michael",HymnCycle.ANGELS),
        new Entry(1206,"Святитель Миколай Чудотворець","St Nicholas the Wonderworker",HymnCycle.NICHOLAS),
        new Entry(1212,"Святитель Спиридон Тримифунтський","St Spyridon of Trimythous",
            new HymnCycle.Pair("spyridon",1,2,
                "Захисником Першого Собору й чудотворцем явився ти, богоносний Спиридоне, отче наш. Ти звернувся до померлої у гробі й обернув змію на золото. Коли ж ти підносив святі молитви, ангели співслужили тобі, святителю. Слава Тому, Хто дав тобі силу! Слава Тому, Хто увінчав тебе! Слава Тому, Хто через тебе подає всім зцілення!",
                "Our God-bearing father Spyridon, you proved a defender of the First Council and a wonderworker. You spoke to a woman lying dead in her tomb and turned a serpent into gold. When you chanted your holy prayers, angels served with you, holy bishop. Glory to him who gave you strength! Glory to him who crowned you! Glory to him who through you brings healing to all!",
                "Любов Христова пронизала твоє серце, святителю, а сяйво Духа окрилило твій розум. У діяльному спогляданні ти знайшов своє діло, угоднику Божий, і сам став жертовником Божим, випрошуючи для всіх божественне просвічення.",
                "Holy bishop, the love of Christ pierced your heart and the radiance of the Spirit gave wings to your mind. In active contemplation you found your work, faithful servant of God. You became an altar of God and asked for divine illumination for all.")),
        new Entry(117,"Преподобний Антоній Великий","Venerable Anthony the Great",
            new HymnCycle.Pair("anthony_great",4,2,
                "Наслідуючи в житті ревного Іллю і йдучи правими стежками слідом за Хрестителем, отче Антонію, ти оселився в пустелі й молитвами своїми утвердив уселенну. Тож моли Христа Бога про спасіння душ наших.",
                "Father Anthony, you took the zealous Elijah as your example and walked the straight paths of the Baptist. You made your home in the desert and sustained the world with your prayers. Pray then to Christ our God for the salvation of our souls.",
                "Відкинувши житейський гамір, ти провів життя в безмовності, у всьому наслідуючи Хрестителя, преподобний. Тому разом із ним шануємо й тебе, Антонію, наставнику отців.",
                "Leaving behind the clamour of this life, you passed your days in silence, holy one, following the Baptist’s example in all things. That is why we honour you together with him, Anthony, leader of the fathers.")),
        new Entry(120,"Преподобний Євфимій Великий","Venerable Euthymius the Great",
            new HymnCycle.Pair("euthymius_great",4,8,
                "Веселися, пустеле, що не родила! Радій, ти, що не знала пологових мук! Бо муж духовних прагнень дав тобі численних дітей. Він укорінив їх у благочесті й стриманістю довів до досконалості в чеснотах. Його молитвами, Христе Боже, даруй мир нашому життю.",
                "Rejoice, desert that bore no children! Take heart, you who knew no birth pangs! A man of spiritual longing has given you children in abundance. He rooted them in devotion to God and nurtured them through self-restraint to the fullness of virtue. By his prayers, Christ our God, grant peace to our lives.",
                "У твоєму славному народженні творіння знайшло радість, а в день твоєї святої пам’яті, преподобний, отримало розраду від багатьох твоїх чудес. Щедро наділи ними й наші душі та очисти їх від скверни гріхів, щоб ми співали: «Алилуя!»",
                "Creation found joy at your honoured birth, holy father, and comfort in your many miracles on the day of your sacred memory. Bestow them generously upon our souls and cleanse us of the stain of sin, that we may sing, ‘Alleluia!’")),
    };
    // Resolve the small set of transferable offices once, including in the web engine.
    private static final java.util.Map<Integer,FixedLectionary.Entry> TRANSFERS=new java.util.HashMap<>();
    static {
        for(FixedLectionary.Entry reading:FixedLectionary.ENTRIES)
            if(!reading.transfer.isEmpty())TRANSFERS.put(reading.key,reading);
    }
    static boolean matches(Entry e,int key){
        return e.key==key || (e.key==508&&key==926) || (e.key==1113&&key==127) || (e.key==102&&key==719);
    }
    static List<String> notes(int j,CalendarStyle s,boolean en){
        return notes(j,s,en,false);
    }
    /** Both service readers follow the lectionary. The devotional index remains fixed. */
    static List<String> serviceNotes(int j,CalendarStyle s,boolean en){
        return notes(j,s,en,true);
    }
    private static List<String> notes(int j,CalendarStyle s,boolean en,boolean service){
        List<String> out=new ArrayList<>();
        if(s==CalendarStyle.GREGORIAN)return out;
        int key=LectionaryCycle.fixedKey(j,s);
        int year=service?s.date(j)[0]:0;
        for(Entry e:ENTRIES){
            boolean visible=matches(e,key);
            // An alias such as 26 September is independent of the main 8 May office.
            if(service&&(!visible||key==e.key)){
                FixedLectionary.Entry f=TRANSFERS.get(e.key);
                if(f!=null){
                    int[] days=FixedLectionary.serviceDates(f,year,s);
                    boolean appointed=SaintCoincidences.contains(days,j);
                    if(visible||appointed){
                        int fixed=s.jdn(year,e.key/100,e.key%100);
                        if(days.length>1||days[0]!=fixed){
                            if(!appointed)out.add(en?e.en:e.uk);
                            String when=SaintCoincidences.date(days[0],en);
                            if(days.length>1)when+=(en?" or ":" або ")+SaintCoincidences.date(days[1],en);
                            boolean matins=e.key==525&&fixed-s.pascha(year)==50;
                            out.add((en?"Typikon, ch. 48 · Fixed commemoration ":"Типікон, гл. 48 · Нерухома пам’ять ")+
                                SaintCoincidences.date(fixed,en)+(days.length>1?
                                    (en?" · Possible services ":" · Можливі дати служби "):
                                    matins?(en?" · Tuesday Matins ":" · Утреня у вівторок "):
                                    (en?" · Transferred service ":" · Перенесена служба "))+when+
                                (en?" (civil dates)":" (цивільні дати)"));
                        }
                        if(appointed&&FixedLectionary.conditional(f,j,s))
                            out.add(en?"Check the local order for these hymns.":"Вживання цих піснеспівів звірте в парафії.");
                    }
                    visible=appointed;
                }
            }
            if(!visible)continue;
            if(service&&LectionaryCycle.paschaExcludesFixedService(j,s))continue;
            if(e.key==508&&key==926)out.add(en?"Repose of Apostle John the Theologian":"Переставлення апостола Іоана Богослова");
            else if(e.key==1113&&key==127)out.add(en?"Translation of the relics of St John Chrysostom":"Перенесення мощей святителя Іоана Золотоустого");
            else if(e.key==102&&key==719)out.add(en?"Uncovering of relics of Venerable Seraphim":"Знайдення мощей преподобного Серафима Саровського");
            else out.add(en?e.en:e.uk);
            Joint pair=e.joint;
            HymnCycle.append(out,e.hymn,en,true,pair==null);
            if(pair!=null){
                out.add(en?pair.firstEn:pair.firstUk);
                HymnCycle.append(out,e.hymn,en,false,true);
                out.add(en?pair.secondEn:pair.secondUk);
                HymnCycle.append(out,pair.extra,en,false,true);
            }
        }
        return out;
    }
}
