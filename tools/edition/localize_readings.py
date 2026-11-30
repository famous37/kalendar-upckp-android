"""Local Ukrainian labels for reference metadata; keep original assignments for provenance."""
import re
saints=dict(x.split('|') for x in '''Alexander|Олександрові
Alexis|Олексієві
Andrew|Андрієві
Anna|Анні
Anthony|Антонієві
Basil|Василієві
Chariton|Харитонові
Demetrius|Димитрієві
Euthymius|Євфимієві
George|Георгієві
Gregory|Григорієві
Herman|Германові
Innocent|Інокентієві
Jacob|Якову
James|Якову
Job|Іову
John|Іоанові
John Chrysostom|Іоанові Золотоустому
John Kochurov|Іоанові Кочурову
Jude|Юді
Luke|Луці
Mark|Маркові
Mary|Марії
Matthew|Матфеєві
Nicholas|Миколаєві
Panteleimon|Пантелеймонові
Philip|Филипові
Raphael|Рафаїлові
Sabas|Саві
Sabbas|Саві
Seraphim|Серафимові
Sergius|Сергієві
Simeon|Симеонові
Stephen|Стефанові
Theodore|Феодорові
Theodosius|Феодосієві
Tikhon|Тихонові
Vladimir|Володимирові'''.splitlines())
occasions=dict(x.split('|') for x in '''After the Washing of the Feet|Після вмивання ніг
Angels|Ангелам
Annunciation|Благовіщенню
Apostles|Апостолам
At the Blessing of Waters|На освяченні води
At the Washing of the Feet|На вмиванні ніг
Athanasius|Афанасієві
Blessing of Waters|Освячення води
Boris and Gleb|Борисові й Глібу
Bridegroom|Служба Жениха
Church|Храмові
Circumcision|Обрізанню
Composite|Складене читання
Cross|Хресту
Departed|За спочилих
Departed, variant|За спочилих, інший варіант
Dormition|Успінню
Earthquake|Спомин землетрусу
Elevation|Воздвиженню
Entrance|Введенню
Epistle|Апостол
Eve of Nativity|Навечір’ю Різдва
Eve of Theophany|Навечір’ю Богоявлення
Fathers|Святим отцям
Forefathers|Праотцям
Forerunner|Предтечі
Gospel|Євангеліє
Hierarchs|Святителям
Image|Нерукотворному образу
Martyrs|Мученикам
Meeting|Стрітенню
Nativity|Різдву
New Martyrs|Новомученикам
New Year|Новоліттю
Presanctified|Ранішосвячені Дари
Prophecy|Пророцтво
Prophet Elijah|Пророку Іллі
Protection|Покрові
Saints|Святим
Sergius|Сергієві
Sunday after Nativity and Theotokos|Неділі після Різдва та Богородиці
Theophany|Богоявленню
Theotokos|Богородиці
Transfiguration|Преображенню
Unmercenaries|Безсрібникам
Vespers|На вечірні
at Vespers|На вечірні
alternate|Інший варіант
either Saint|Одному зі святих'''.splitlines())
books={'Micah':'Мих.','Isa':'Іс.','Zech':'Зах.','Gen':'Бут.','Prov':'Притч.','Wis':'Прем.','Exod':'Вих.','Num':'Чис.','Lev':'Лев.','Malachi':'Мал.','Judges':'Суд.','3 Kgs':'3 Цар.','4 Kgs':'4 Цар.','Deut':'Втор.','Jer':'Єр.','Baruch':'Вар.','Ezek':'Єз.','Daniel':'Дан.','Joshua':'Нав.','Joel':'Іоїл.','Zeph':'Соф.','1 Sam':'1 Цар.','2 Sam':'2 Цар.','Song of the Three':'Пісня трьох юнаків'}
def display(row):
    desc=row['assignment']
    weekday=re.fullmatch(r'(Saturday|Sunday) (after|before) (Elevation|Nativity|Theophany)',desc)
    ordinal=re.fullmatch(r'(\d+)(?:st|nd|rd|th) reading',desc,re.I)
    if weekday:
        a,b,c=weekday.groups()
        n={'Elevation':('Воздвиження','Воздвиженням'),'Nativity':('Різдва','Різдвом'),'Theophany':('Богоявлення','Богоявленням')}
        text=('Субота' if a=='Saturday' else 'Неділя')+(' перед ' if b=='before' else ' після ')+n[c][b=='before']
    elif ordinal: text='Читання '+ordinal[1]
    elif desc.startswith('St '):text='Св. '+saints[desc[3:]]
    else:text=occasions[desc] if desc else ''
    if text:row['occasion']=text
    if row['number']:
        row['numberLabel']='Зач. '+re.sub('[a-z]+','',row['number']).replace('|',' / ')+(' (від половини)' if 'ctr' in row['number'] else '')
    if not row['ranges']:
        ref=row['ref']
        for b in sorted(books,key=len,reverse=True):ref=re.sub(r'\b'+re.escape(b)+r'\b',books[b],ref)
        row['ref']=re.sub(r'(\d)\.(\d)',r'\1:\2',ref).replace('-','–')
    return row
