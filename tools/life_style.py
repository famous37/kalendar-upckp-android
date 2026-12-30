"""Contextual changes for the frozen alpha.10-r2 source."""
import re

paragraphs={
('0724',4):'The saints are commemorated in the Synaxis of the Saints of Novgorod and in the eighteenth-century service to All Saints of Rus’. Their veneration is also attested by icon tracings and an eighteenth-century painters’ manual. It depicts Sergius and Herman as grey-haired monks wearing the schema over their shoulders. Sergius is to have a beard like that of Alexander of Svir. One description gives Herman a beard a little shorter than that of Blaise. Another compares it with the beard of Cyril of White Lake.',
('0728',19):'Euphrosynus himself buried his disciple, whose austerities had left him little more than skin and bones. Even in death Serapion was not parted from his spiritual father. Their relics were laid side by side. A joint service was composed for 15/28 May, honouring Serapion as the first companion of Euphrosynus, his fellow ascetic and friend.',
('0875',4):'As bishop of Nicomedia, Theophylact cared tirelessly for his flock. He built churches, hospitals and hostels for travellers. He gave generously to the poor and cared for orphans, widows and the sick. He personally tended those afflicted with leprosy and washed their wounds.',
('1010',7):'After six years in prison, Maximus was released and sent to Tver, still under ecclesiastical censure. Bishop Acacius, to whose care he was entrusted, treated him kindly, recognising that he had suffered unjustly. Maximus wrote an autobiographical work entitled Thoughts with Which a Sorrowful Monk in Prison Comforted Himself and Found Strength to Endure. He writes, “Do not grieve or lose heart, beloved soul, because you suffer unjustly at the hands of those from whom you might have expected every kindness. You nourished them in spirit, setting before them a table filled with the Holy Spirit…”',
('1200',6):'The saint was laid to rest with honour on 28 March. The monk Jonah and all the others who had fallen by the sword were buried that same day.',
('1225',3):'For three years Benedict lived in complete solitude and struggled against temptation until he overcame it. Men seeking his guidance soon began to gather around him. As their numbers grew, he organised them into twelve communities of twelve monks each. Each community formed a separate skete, with an experienced disciple as its abbot. Benedict kept only the novices with him for instruction.',
('1537',19):'Several objects bore witness to the piety and ascetic life of Saint Moses. Two sets of penitential chains were preserved, one in the sacristy of Saint Sophia Cathedral and the other at Skovoroda Monastery. The Annunciation Cathedral in Moscow housed the jasper vessels Moses had presented to Metropolitan Peter and an agate vessel inscribed, “In March of the year 6837 (1328) these vessels were made by Moses, Archbishop of Novgorod.” Skovoroda Monastery kept the wooden cross said to have rested in his hands for 323 years after burial. The Monastery of the Holy Spirit kept his plain wooden staff. The sacristy of Saint Sophia also held a vestment patterned with crosses sent by Patriarch Philotheus, an omophorion embroidered with the words “Of Moses the Archbishop, through the prayers of Holy Wisdom”, and the mantle he wore in his cell.',
}
uk_changes={
'років років':'років','інокентій Інокентій':'Інокентій','також також':'також','вечірній вечірній':'вечірній',
'був підданий тортурам':'зазнав катувань','був підданий мукам':'зазнав мук','була піддана мукам':'зазнала мук',
'був підданий жорстоким тортурам':'зазнав жорстоких катувань','були піддані тортурам':'зазнали катувань',
'на протязі багатьох років':'упродовж багатьох років','На протязі багатьох років':'Упродовж багатьох років',
'у відповідності з':'згідно з','у відповідності до':'відповідно до','прийняв мученицьку кончину':'прийняв мученицьку смерть',
'прийняла мученицьку кончину':'прийняла мученицьку смерть','прийняли мученицьку кончину':'прийняли мученицьку смерть',
'після своєї кончини':'після своєї смерти','після його кончини':'після його смерти','після її кончини':'після її смерти',
'Після його кончини':'Після його смерти','Після її кончини':'Після її смерти',
'Після смерті':'Після смерти','після смерті':'після смерти','до самої смерті':'до самої смерти',
'в присутності':'у присутності','слідувати за Христом':'іти за Христом','слідувати прикладу':'наслідувати приклад',
'за виключенням':'за винятком','у якості єпископа':'як єпископ','в якості єпископа':'як єпископ',
'Іісус':'Ісус','Пресвятої Трійці Трійці':'Пресвятої Трійці',
}
changes={
'The Laurish Incas':'The monks of the Lavra','the Incas asked':'the monks asked','all the inca from':'all the monks from',
'a particular inca':'a particular monk','the advanced old man-inca':'the elderly monk',
'Together with the Monk Euphrosin, the inhabitant of the monastery of the Incas Iona was killed.':'Jonah, a monk of the monastery, was killed alongside Saint Euphrosynus.',
'many inca would':'many monks would','the Inca Joasaph':'the monk Joasaph','the newly-cut Inca':'the newly tonsured monk',
'the Department of Sevastopol Armenian':'the see of Sebaste in Armenia',
'the Department of Bishop of Synadsky':'the episcopal see of Synnada',
'the Department of Archbishop of Constantinople':'the archiepiscopal see of Constantinople',
'the Department of Bishops was founded':'an episcopal see was established',
'the Department of Solun':'the see of Thessalonica','the Department of Ancient Ephesus':'the ancient see of Ephesus',
'the chair of Nekreska':'the see of Nekresi',
'the Department of the City of Volodymyr':'the see of Volodymyr','the Department of the Church of Constantinople':'the see of Constantinople',
'the department of the saint':'the saint’s see','The department of the saint':'The saint’s see',
'returned to the department':'returned to his see','from the department':'from his see','deprived of the department':'deprived of his see',
'leave the department':'leave his see','at the department':'in his see','the Department of':'the see of',
'the Department in Vilnius':'the see in Vilnius',
'St Simeon the St St, the Wonderworker':'St Simeon the Stylite of the Wonderful Mountain','St Simeon the St St':'St Simeon the Stylite',
'St John the St St':'St John the Stylite','St Mary Mary Mary':'Venerable Mary, known as Marinus,',
'Innocent Innocent':'Innocent','Theophanes Theophanes Theophon':'Theophanes',
'After graduating from the Kyiv Theophanes was appointed Rector':'After graduating from the Kyiv Theological Academy, Hieromonk Theophan was appointed rector',
'the chess chess':'the King of Kings','the Shah Shah':'the King of Kings',
'the former former former':'the former','the former former':'the former','the St St':'the saint',
'The innocent innocent':'The innocent','a sizable sizable (maphoria)':'the robe (maphorion)',
'brutal brutal martyrs were brutally killed':'cruel tortures, the martyrs were killed',
'The Monk Theophilic Theophilic Church':'The Church of Theophylact',
'Patriarch Taras Taras':'Patriarch Tarasius','because because of this':'because in doing so',
'St St ':'St ','a rose rose grew':'a rose grew','a long long long life':'a long life','the the Teaching':'the Teaching',
'the The Teaching':'the Teaching','a great prayer book':'a man of fervent prayer',
'old old man':'old man','twenty years years':'twenty years','because because':'because','the prophet Daniel Daniel':'the prophet Daniel',
'great great prince':'grand prince','a stone stone church':'a stone church','the forest forest':'the forest',
'the blind blind man':'the blind man','the Easter Easter Easter':'the Paschal greeting',
'metropolitan Metropolitan':'Metropolitan','Metropolitan Metropolitan':'Metropolitan','Christian Christian':'Christian','monastery monastery':'monastery',
'ascetic ascetic ascension':'ascetic endeavour','invariably invariably':'invariably','not not only':'not only',
'together together':'together','Christ Christ is':'Christ is','Greek Greek Empire':'Greek Empire',
'Byzantine Byzantine':'Byzantine','Herman Herman:':'Herman:','the bath bath':'the bath',
'a little while while':'a little while as','while while they':'as they','give it it':'give it',
'St St.':'St','zealous zealous':'zealous','famous famous':'famous','a noble noble':'a nobleman',
'The monk was tonsured as a monk':'He received the monastic tonsure',
}
def apply(n,i,u,e):
    if n=='0744':
        u=u.translate(str.maketrans('PacApeCoOy','РасАреСоОу'))
    u=re.sub(r'(?<![a-zA-Z])[a-zA-Z](?=[А-Яа-яІіЇїЄєҐґ])|(?<=[А-Яа-яІіЇїЄєҐґ])[a-zA-Z](?![a-zA-Z])',
        lambda m:m[0].translate(str.maketrans('IipAcCXxo','ІірАсСХхо')),u)
    for a,b in uk_changes.items():u=u.replace(a,b)
    if n=='0184' and i==2:e='In tears he begged his brother Pasicrates to burn incense before the idol as he himself had done. He urged him to pretend for a time that he worshipped idols so that he might escape torture. '+e.split('. ',1)[1]
    if n=='0685' and i==1:e=paragraphs[(n,i)]
    if n=='0802' and i==5:
        u='Після смерти Андрія Даниїл і далі був серцем зі своїм духовним братом. Перед смертю він побачив Андрія в небесній славі. Той радісно кликав його до вічного блаженства. Пахомій Логофет у «Житії преподобного Никона Радонезького» передає цю подію дещо інакше. Коли Даниїл уже відходив із цього світу, улюблений Андрій з’явився йому й радісно покликав за собою. Побачивши того, за ким так тужив, Даниїл сповнився радости. Він сказав братії, що до нього прийшов товариш його чернечих подвигів, і тієї ж миті віддав Богові душу.'
    if n=='0724' and i==4:
        u='Про шанування преподобних свідчать їхні імена в Соборі Новгородських святих і в службі всім святим Руси, складеній у XVIII столітті. Збереглися також прориси ікон та іконописний взірець XVIII століття. Він радить зображати Сергія й Германа сивими, у чернечих ризах, зі схимою на плечах. Бороду Сергія взоровано на бороді Олександра Свірського. За одним описом, у Германа борода трохи коротша, ніж у Власія, за іншим — така, як у Кирила Білозерського.'
    e=paragraphs.get((n,i),e)
    for a,b in changes.items():e=e.replace(a,b)
    if n in {'0043','0875','1255','1447','1459','1472','1474','1497','1511','1522','1528','1534','1562','1577','1597'}:
        e=re.sub(r'the [Dd]epartment\b','the episcopal see',e)
    return u,e

paragraphs.update({
('0527',5):'Emerentiana, a girl of the same age as Agnes, suffered at the hands of pagans while praying at the saint’s tomb. She was buried nearby.',
('0617',4):'The Persian army overran many Byzantine territories, particularly Syria, Phoenicia and Palestine. The ascetics of those regions fled their monasteries and hermitages and sought refuge wherever they could. John and Sophronius also left Palestine. After their departure the Persians captured Jerusalem, taking Patriarch Zechariah and the precious wood of the Life-giving Cross into captivity. To the sorrow of Christians everywhere, the Cross remained in Persia for fourteen years. Before the fall of Jerusalem the two friends had reached the region of Antioch. As bees fly from flower to flower to gather honey, so they went wherever they heard of holy men. They gathered lessons for the soul, sweeter than honey, and stored them like honey in the comb in their little book, the Spiritual Meadow. When the Persian army approached, they sailed for Alexandria in Egypt and continued their work there.',
('0685',1):'Mary and her father Eugene lived in Bithynia in northwestern Asia Minor in the early sixth century. When his wife died, Eugene decided to enter a monastery. Unwilling to be separated from her father, Mary put on men’s clothing and went with him. They entered a monastery near Alexandria, where she received the name Marinus.',
('0802',5):'Even after Andrew died, Daniel remained united with him in spirit. As Daniel lay dying, he had a vision of his brother in the glory of the Kingdom of Heaven, joyfully inviting him to share in eternal blessedness. Pachomius the Logothete gives a slightly different account in his Life of Saint Nikon of Radonezh. As Daniel was about to depart this life, he saw his beloved Andrew calling to him with joy. Overcome with gladness at the sight of the friend he had so longed to see, Daniel told the brethren gathered around him that his companion in the ascetic life had come. Then he breathed his last.',
('1062',1):'Alexander, Abbot of Kushta, was born in Vologda around 1371 and was named Alexei. At the Monastery of the Saviour on Kamenny Island he received the tonsure from Abbot Dionysius of Mount Athos, who had introduced the Athonite rule there. Alexander undertook the various duties of monastic obedience, fasted strictly and was ordained a priest.',
('1188',6):'According to tradition, Jacob learnt monastic obedience under Sergius of Radonezh. With his teacher’s blessing, he left the monastery to seek a life of silence. Drawn towards his native Galich, he travelled north through remote forests. Deep among the ancient pines he came to the little settlement of Zhelezny Borok, 40 versts from Galich.',
('1266',5):'The elder longed to return to his first monastery, dedicated to Saints Boris and Gleb. Barlaam, who was in charge of the monastery, welcomed him back with affection. The elder embraced an even stricter life. In seclusion he fastened himself to a wooden chair with an iron chain and wore heavy chains and crosses. Some of the brethren resented him for this and mocked him.',
('1563',3):'Sava, a monk of Hilandar, was subsequently elected Bishop of Hum, with his see at Ston. He later moved his episcopal residence to the Church of Saint Peter on the River Lim.'
})
changes.update({
'Holy Holy Holy Sacraments':'Holy Mysteries','Christ Christ Christ':'Christ','his former former':'his former',
'a rich and noble noble':'a wealthy nobleman','Pancratium Zakraty Zakraty Zachania Posnik, Pechersky':'Pancratius the Recluse of the Kyiv Caves, St Zachariah the Faster of the Kyiv Caves,',
'to have the rain rain upon the earth of his God':'to ask his God to send rain upon the land','returned to Rostov to the department':'returned to his see in Rostov',
'eighty-year-old old Joachim':'eighty-year-old Joachim','She married Pitiakhsha, i.e. border border areas in Georgia, Varsken.':'She married Varsken, the pitiakhsh, or governor of the Georgian borderlands.',
'The chronicler says that that saint':'The chronicler says that the saint',
})
