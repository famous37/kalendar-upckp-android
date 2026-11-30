"""Compile concise English catalogue headings, keeping the full Ukrainian entry under its ID."""
from pathlib import Path
import json
import re
here=Path(__file__).resolve().parent
root=here.parents[1]/'docs/edition'
load=lambda p:json.loads(p.read_text())
subjects=load(root/'saints.json');names=load(here/'saint-names-en.json')
aliases={'Теодора':'Theodore','Филимона':'Philemon','Іоакима':'Joachim','Єленою':'Helena','Єлени':'Helena','Христа':'Christ','Магдалини':'Magdalene','Акили':'Aquila','Клеопи':'Cleopas','Капітона':'Capiton','Діонісія':'Dionysius','Матвія':'Matthew','Матфея':'Matthew','Матфія':'Matthias','Юди':'Jude','Авраама':'Abraham','Лота':'Lot','Климента':'Clement','Адама':'Adam','Єви':'Eve','Василія':'Basil','Філагрія':'Philagrius','Теофіла':'Theophilus','Варламом':'Barlaam','Романа':'Romanus','Оскольда':'Askold','Олексія':'Alexis','Вінкентія':'Vincent','Всеволода':'Vsevolod','Лавра':'Laurus','Київського':'','списку':'','Могили':'','Невського':'','Харити':'Charita','Азарія':'Azariah'}
names.update(aliases)
ranks={'Прп':'Venerable','Прпп':'Venerable','Свт':'Saint','Свтт':'Holy hierarchs','Св':'Saint','Свв':'Saints','Мч':'Martyr','Мчч':'Martyrs','Мц':'Martyr','Мцц':'Martyrs','Прмцц':'Monastic martyrs','Сщмч':'Hieromartyr','Сщмчч':'Hieromartyrs','Вмч':'Great Martyr','Вмц':'Great Martyr','Прмч':'Monastic martyr','Прмчч':'Monastic martyrs','Прмц':'Monastic martyr','Прав':'Righteous','Правв':'Righteous','Блгв':'Saint','Блвг':'Saint','Блгвв':'Saints','Блж':'Blessed','Прор':'Prophet','Ап':'Apostle','Апп':'Apostles','Рівноап':'Equal-to-the-Apostles','Рівноапп':'Equal-to-the-Apostles','Безсрр':'Holy Unmercenaries'}
plural={'Прпп','Свтт','Свв','Мчч','Мцц','Прмцц','Сщмчч','Прмчч','Правв','Блгвв','Апп','Рівноапп','Безсрр'}
places={'києво-печер':'the Kyiv Caves','печерськ':'the Caves','манявськ':'Maniava','київськ':'Kyiv','чернігівськ':'Chernihiv','харківськ':'Kharkiv','почаївськ':'Pochaiv','острозьк':'Ostroh','переяславськ':'Pereiaslav','канівськ':'Kaniv','волинськ':'Volhynia','кипрськ':'Cyprus','кіпрськ':'Cyprus','олександрійськ':'Alexandria','антіохійськ':'Antioch','антиохійськ':'Antioch','єрусалимськ':'Jerusalem','константинопольськ':'Constantinople','царгородськ':'Constantinople','ростовськ':'Rostov','московськ':'Moscow','грузинськ':'Georgia','сербськ':'Serbia','солунськ':'Thessalonica','сирійськ':'Syria','єгипетськ':'Egypt','афонськ':'Mount Athos','римськ':'Rome','афінськ':'Athens','ефеськ':'Ephesus','сардійськ':'Sardis','ниськ':'Nyssa','анкирськ':'Ancyra','никейськ':'Nicaea','нікейськ':'Nicaea','іркутськ':'Irkutsk','новгородськ':'Novgorod','єлецьк':'Yelets','тверськ':'Tver','псковськ':'Pskov','саровськ':'Sarov','ладозьк':'Ladoga','тбіліськ':'Tbilisi','вологодськ':'Vologda','дамаськ':'Damascus','смирнськ':'Smyrna','парійськ':'Parium','нікомидійськ':'Nicomedia','смоленськ':'Smolensk','ростовський':'Rostov','римлян':'Rome','гортинськ':'Gortyna','студійськ':'Stoudios','ростовсь':'Rostov','палестинськ':'Palestine','каппадокійськ':'Cappadocia','критськ':'Crete','синайс':'Sinai','полоцьк':'Polotsk','катанськ':'Catania','вітинськ':'Bithynia','ефіопськ':'Ethiopia','персидськ':'Persia','африканськ':'Africa','спиридон':'','помпейськ':'Pompeii','сибірськ':'Siberia','суздальськ':'Suzdal','архангелогород':'Arkhangelsk','міланськ':'Milan','ірландськ':'Ireland'}
def person_tokens(t):
    result=[]
    for word in re.findall(r'[А-ЯІЄЇҐ][а-яіїєґ’ʼ]+',t):
        en=names.get(word)
        if en and en not in result:result.append(en)
    return result
def joined(words):return ', '.join(words[:-1]) + ' and '+words[-1] if len(words)>1 else words[0]
def english(t):
    m=re.match(r'([А-Яа-яІЇЄіїє]+)\.',t)
    rank=m[1] if m else ''
    if rank in ranks:
        body=t[m.end():].strip()
        firstpart=re.split(r', (?:матері|сина|сестри|дружини|дочки|дочок|брата|учня|батька) | у хрещенні | в хрещенні ',body,maxsplit=1)[0]
        persons=person_tokens(firstpart)
        if not persons:return ''
        if rank in plural:
            return ranks[rank]+' '+(joined(persons[:4]) if len(persons)>1 else persons[0]+' and companions')+(' and their companions' if len(persons)>4 else '')
        name=persons[0]
        if re.match(r'кн(?:ягині)?\.',body):name=('Princess ' if 'княгині' in body or 'кн.' in body and name in ['Juliana','Anna','Olha','Ludmila','Theodora','Anastasia'] else 'Prince ')+name
        low=firstpart.lower().replace('­','').replace('- ','-')
        lower=low.split(' та ')[0].split(' і з ')[0].split(' і мч')[0]
        place=next((en for k,en in places.items() if en and k in lower),'')
        epithet=next((en for k,en in [('богослова',' the Theologian'),('золотоустого',' Chrysostom'),('великого',' the Great'),('сповідника',' the Confessor'),('розумного',' the Wise'),('мовчальника',' the Silent'),('стовпника',' the Stylite'),('христа ради юродив',' the Fool for Christ')] if k in lower),'')
        return ranks[rank]+' '+name+epithet+(' of '+place if place else '')
    ps=person_tokens(t)
    if ps:
        if t.startswith('Перенесення'):return 'Translation of the relics of '+ps[0]
        if t.startswith('Знайдення') or t.startswith('Обрітення'):return 'Uncovering of the relics of '+ps[0]
        if t.startswith('Прославлення'):return 'Glorification of '+ps[0]
        if t.startswith('Упокоєння') or t.startswith('Кончина'):return 'Repose of '+ps[0]
        if t.startswith('Апостола'):return 'Apostle '+ps[0]
    return ''
overrides=load(here/'saint-title-overrides.json') if (here/'saint-title-overrides.json').exists() else {}
result={};missing=[]
for key,v in subjects.items():
    for i,r in enumerate(v['saints']):
        value=overrides.get(r['id']) or english(r['title'])
        if not value:missing.append((key,i,r['id'],r['title']))
        else:result[r['id']]=value
if missing:
    for date,i,id,title in missing:print(date,i,id,title[:100])
    raise SystemExit(f'{len(missing)} headings still needed')
(root/'english-saints.json').write_text(json.dumps(result,ensure_ascii=False,separators=(',',':'))+'\n')
localization=load(root/'localization.json')
day_names=load(root/'names.json')
extra={'Татіана':'Tatiana','Ісаакій':'Isaac','Захарія':'Zachariah','Іосиф':'Joseph','Александр':'Alexander','Александра':'Alexandra','Єлена':'Helena','Марк':'Mark','Матфей':'Matthew','Оскольд':'Askold','Йоаким':'Joachim','Іоанна':'Joanna','Любов':'Love','Надія':'Hope','Алексій':'Alexis','Євфросинія':'Euphrosyne','Спиридон':'Spyridon','Саватій':'Sabbatius','Костянтин':'Constantine','Іоан':'John','Наталія':'Natalia','Лідія':'Lydia','Андронік':'Andronicus','Лариса':'Larissa'}
canonical={n['name']:next((names[k] for k in n['forms'][1:] if names.get(k)),extra.get(n['name'])) for n in day_names}
assert all(canonical.values()),[k for k,v in canonical.items() if not v]
localization['nameDays']=canonical
(root/'localization.json').write_text(json.dumps(localization,ensure_ascii=False,indent=1)+'\n')
