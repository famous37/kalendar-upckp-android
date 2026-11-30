"""Build the rule catalogue. PDF pages refer to the electronic UOC-KP edition, not the printed folio."""
import json
from pathlib import Path
out=Path(__file__).resolve().parents[2]/'docs/edition'
events=[]
def event(id,title,rule,kind='feast',priority=40,page=None,art=None,rank=None):
    row=dict(id=id,title=title,rule=rule,type=kind,priority=priority,source='kp2018',status='звірено з календарним виданням',page=page)
    if art: row['icon']=art
    if rank: row['rank']=rank
    events.append(row)
def movable(id,title,offset,kind,priority,page,art=None):
    event(id,title,['pascha',offset],kind,priority,page,art,'дванадесяте' if id in ['palm','ascension','pentecost'] else 'Пасха' if id=='pascha' else None)
rows="""
-70|publican|Неділя про митаря і фарисея
-63|prodigal|Неділя про блудного сина
-57|meat-memorial|М’ясопусна вселенська поминальна субота
-56|judgement|Неділя м’ясопусна, про Страшний суд
-52|shio|Преподобний Шіо Мгвимський
-50|ascetic-fathers|Собор усіх преподобних отців, що в подвигу просяяли
-49|forgiveness|Неділя сиропусна. Прощена неділя
-48|lent|Початок Великого посту
-43|theodore|Субота великомученика Феодора Тирона
-42|orthodoxy|Торжество Православ’я
-42|stromyn|Кіпрська ікона Божої Матері у Стромині
-36|lent-memorial-2|Поминальна субота другої седмиці Великого посту
-35|palamas|Неділя святителя Григорія Палами
-35|caves-fathers|Собор преподобних отців Києво-Печерських
-29|lent-memorial-3|Поминальна субота третьої седмиці Великого посту
-28|veneration-cross|Неділя Хрестопоклонна
-22|lent-memorial-4|Поминальна субота четвертої седмиці Великого посту
-21|climacus|Неділя преподобного Іоана Ліствичника
-17|great-canon|Четвер Великого канону
-15|akathist|Субота Акафіста. Похвала Пресвятої Богородиці
-14|mary-egypt|Неділя преподобної Марії Єгипетської
-9|forty-end|Завершення Святої Чотиридесятниці
-8|lazarus|Лазарева субота
-7|palm|Вхід Господній у Єрусалим. Вербна неділя
-6|holy-mon|Великий понеділок
-5|holy-tue|Великий вівторок
-4|holy-wed|Велика середа
-3|holy-thu|Великий четвер
-2|holy-fri|Велика п’ятниця
-1|holy-sat|Велика субота
0|pascha|Світле Христове Воскресіння. Пасха
1|bright-mon|Світлий понеділок
2|bright-tue|Світлий вівторок
3|bright-wed|Світла середа
4|bright-thu|Світлий четвер
5|bright-fri|Світла п’ятниця
6|bright-sat|Світла субота
2|iveron|Іверська ікона Божої Матері
2|shuya|Шуйська ікона Божої Матері
2|gareja-martyrs|Преподобномученики Давидо-Гареджийські
3|sinai-fathers|Собор преподобних отців Синайських
3|kasper|Касперівська ікона Божої Матері
5|fountain|Ікона Божої Матері «Живоносне джерело»
7|thomas|Антипасха. Фомина неділя
9|radonitsa|Радониця. Поминання спочилих
14|myrrh|Неділя святих жон-мироносиць, праведних Йосифа Аримафейського та Никодима
14|tamara|Благовірна Тамара, цариця Грузинська
21|paralytic|Неділя про розслабленого
21|abraham-relics|Перенесення мощей мученика Авраамія Болгарського
21|tabitha|Праведна Тавифа
24|midpentecost|Переполовення П’ятидесятниці
24|mozdok|Моздокська ікона Божої Матері
24|dubno|Дубенсько-Красногорська ікона Божої Матері
28|samaritan|Неділя про самарянку
31|midpentecost-leave|Віддання Переполовення
35|blind|Неділя про сліпого
38|pascha-leave|Віддання Пасхи
39|ascension|Вознесіння Господнє
42|nicaea|Неділя святих отців І Вселенського Собору
42|chelna|Челнська ікона Божої Матері
45|dodo|Преподобний Додо Давидо-Гареджийський
46|david-gareja|Преподобний Давид Гареджийський
47|ascension-leave|Віддання Вознесіння
48|trinity-memorial|Троїцька вселенська поминальна субота
49|pentecost|П’ятидесятниця. День Святої Тройці
50|spirit|День Святого Духа
50|tupichev|Тупічевська ікона Божої Матері
50|cyprus|Кіпрська ікона Божої Матері
55|pentecost-leave|Віддання П’ятидесятниці
56|all_saints|Неділя всіх святих
56|soft-hearts|Ікона Божої Матері «Пом’якшення злих сердець»
56|wall|Ікона Божої Матері «Нерушима Стіна»
57|apostles-fast|Початок Петрового посту
61|tabyn|Табинська ікона Божої Матері
61|kursk|Курсько-Корінна ікона Божої Матері
63|ukraine|Собор усіх святих землі Української
63|new-martyrs|Собор новомучеників і сповідників української землі
63|askold|Благовірний князь Оскольд, першомученик Київський
63|athos|Собор преподобних отців Афонських
""".strip()
import datetime,sys
days=json.loads(Path(sys.argv[1]).read_text())
bydate={r['date']:r['page'] for r in days.values()}
for line in rows.splitlines():
    n,id,title=line.split('|');n=int(n)
    p=bydate[(datetime.date(2018,4,8)+datetime.timedelta(days=n)).isoformat()]
    typ='memorial' if 'memorial' in id or id=='radonitsa' else 'icon' if 'ікона' in title.lower() else 'saint' if id in ('askold','athos','new-martyrs','caves-fathers','shio','tamara','dodo','david-gareja','sinai-fathers','gareja-martyrs','tabitha','abraham-relics','ascetic-fathers') else 'cycle'
    priority=0 if id=='pascha' else 5 if id in ('palm','ascension','pentecost') else 24 if typ in ('cycle','memorial') else 45
    art=id if id in ('pascha','palm','ascension','pentecost','all_saints') else None
    movable(id,title,n,typ,priority,p,art)
fixed=[
('circumcision',1,1,'Обрізання Господнє'),('baptism',1,6,'Богоявлення. Хрещення Господнє'),('baptist-synaxis',1,7,'Собор Предтечі і Хрестителя Господнього Іоана'),('meeting',2,2,'Стрітення Господнє'),('annunciation',3,25,'Благовіщення Пресвятої Богородиці'),('gabriel',3,26,'Собор архангела Гавриїла'),('george',4,23,'Великомученик Георгій Переможець'),('john',6,24,'Різдво Іоана Предтечі'),('peter_paul',6,29,'Святі первоверховні апостоли Петро і Павло'),('apostles',6,30,'Собор дванадцяти апостолів'),('procession',8,1,'Винесення чесних древ Животворчого Хреста Господнього'),('transfiguration',8,6,'Преображення Господнє'),('dormition',8,15,'Успіння Пресвятої Богородиці'),('beheading',8,29,'Усікновення глави Іоана Предтечі'),('indiction',9,1,'Початок індикту. Церковне новоліття'),('nativity_mary',9,8,'Різдво Пресвятої Богородиці'),('parents-mary',9,9,'Праведні богоотці Іоаким і Анна'),('cross',9,14,'Воздвиження Чесного і Животворчого Хреста Господнього'),('protection',10,1,'Покрова Пресвятої Богородиці'),('presentation',11,21,'Введення у храм Пресвятої Богородиці'),('nicholas',12,6,'Святитель Миколай, архієпископ Мир Лікійських'),('nativity',12,25,'Різдво Христове'),('synaxis-mary',12,26,'Собор Пресвятої Богородиці')]
twelve={'baptism','meeting','annunciation','transfiguration','dormition','nativity_mary','cross','presentation','nativity'}
for id,m,d,title in fixed:
    art=id if id in twelve|{'george','john','peter_paul','apostles','nicholas'} else 'basil' if id=='circumcision' else None
    major=id in twelve or id in ('circumcision','john','peter_paul','beheading','protection')
    event(id,title,['julian',m,d],'feast' if major else 'saint',6 if id in twelve else 16 if major else 38,days[f'{m:02}-{d:02}']['page'],art,'дванадесяте' if id in twelve else 'велике' if major else None)
for id,m,d,subject,page in [('nativity',12,25,'Різдва Христового',5),('baptism',1,6,'Богоявлення',8),('cross',9,14,'Воздвиження Хреста',60)]:
    for direction,prep in [('before','перед'),('after','після')]:
        for weekday,label in [(5,'Субота'),(6,'Неділя')]:
            name=label+' '+prep+' '+({'nativity':'Різдвом Христовим','baptism':'Богоявленням','cross':'Воздвиженням Хреста'}[id] if direction=='before' else subject)
            if id=='nativity' and weekday==6 and direction=='before':name+=' · святих отців'
            event(id+'-'+direction+'-'+str(weekday),name,['weekday',m,d,weekday,direction],'weekday',32,page)
event('forefathers','Неділя святих праотців',['weekday',12,25,6,'before',-7],'weekday',31,75)
event('kinsmen','Праведні Йосиф Обручник, Давид цар і Яків, брат Господній',['kinsmen',12,25],'saint',41,6)
event('pachomius','Преподобний Пахомій Кенський',['weekday',1,6,5,'after'],'saint',42,9)
event('lviv-icon','Львівська ікона Божої Матері',['weekday',4,23,6,'after'],'icon',41,34)
event('michael-kyiv','Відновлення Михайлівського Золотоверхого собору в Києві',['monthWeekday',5,6,-1],'anniversary',38,39)
event('six-councils','Святі отці шістьох Вселенських Соборів',['weekday',7,16,6,'nearest'],'weekday',33,49)
event('seventh-council','Святі отці VII Вселенського Собору',['weekday',10,11,6,'nearest'],'weekday',33,65)
event('dimitry-memorial','Димитрівська поминальна субота',['weekday',10,26,5,'before'],'memorial',27,67)
for id,m,d,title in [('nativity-eve',12,24,'Навечір’я Різдва Христового'),('baptism-eve',1,5,'Навечір’я Богоявлення')]:
    event(id,title,['julian',m,d],'eve',27,days[f'{m:02}-{d:02}']['page'])
periods=[
 ['nativity',5,6,'Різдва Христового'],['baptism',4,8,'Богоявлення'],['meeting',1,7,'Стрітення Господнього'],['annunciation',1,1,'Благовіщення'],['transfiguration',1,7,'Преображення Господнього'],['dormition',1,8,'Успіння Пресвятої Богородиці'],['nativity_mary',1,4,'Різдва Пресвятої Богородиці'],['cross',1,7,'Воздвиження Хреста Господнього'],['presentation',1,4,'Введення у храм Пресвятої Богородиці'],['ascension',0,8,'Вознесіння Господнього'],['pentecost',0,6,'П’ятидесятниці'],['midpentecost',0,7,'Переполовення']]
(out/'events.json').write_text(json.dumps(dict(events=events,periods=periods,exceptions=[dict(event='lviv-icon',year=2018,civil=[2018,5,6],reason='Фактична дата видання, PDF 34; у примітці стоїть «після 23 квітня».')]),ensure_ascii=False,indent=1)+'\n')
