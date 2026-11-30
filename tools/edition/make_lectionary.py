"""Build the offline Slavic lectionary index from the pinned MIT Orthocal checkout.
Usage: PYTHONPATH=<django,jdcal> python tools/edition/make_lectionary.py /path/to/orthocal
Only references and dates are imported. No upstream translations or saint narratives.
"""
import base64
import datetime as dt
import json
from collections import defaultdict
from pathlib import Path
import subprocess
import sys
import struct
from localize_readings import display
home=Path(__file__).resolve().parents[2]
out=home/'docs/edition'
upstream=Path(sys.argv[1]).resolve()
revision=subprocess.check_output(['git','-C',str(upstream),'rev-parse','HEAD'],text=True).strip()
sys.path.insert(0,str(upstream))
from django.conf import settings
settings.configure(INSTALLED_APPS=['bible','commemorations','calendarium'],DATABASES={'default':{'ENGINE':'django.db.backends.sqlite3','NAME':':memory:'}},SECRET_KEY='local-generator')
import django
django.setup()
from calendarium.liturgics.day import SlavicDay, SlavicYear, church_date
from calendarium.datetools import Calendar, Tradition, Weekday, julian_to_gregorian
fixtures=json.loads((upstream/'fixtures/calendarium.json').read_text())
levels=defaultdict(list); readings=defaultdict(list); per={}
def key(r):return ('fixed',r['month'],r['day']) if r['month'] else ('cycle',r['pdist'])
for obj in fixtures:
    r=obj['fields'];kind=obj['model'].split('.')[-1]
    if kind=='pericope':per[obj['pk']]=r
    if r.get('tradition','common') not in ('slavic','common'):continue
    if kind=='day':levels[key(r)].append(r['feast_level'] or 0)
    if kind=='reading':readings[key(r)].append(dict(r,id=obj['pk']))
# A differing tradition-specific row overrides the common row for the same service position.
for k,rows in readings.items():
    chosen={}
    for r in sorted(rows,key=lambda x:x['tradition']=='slavic'):
        chosen[(r['source'],r['ordering'],r['desc'])]=r
    readings[k]=list(chosen.values())
service={'Epistle':'Літургія · Апостол','Gospel':'Літургія · Євангеліє','Vespers':'Вечірня · паремія','Matins Gospel':'Утреня · Євангеліє','Great Blessing of Waters':'Велике освячення води','Cross Procession':'Хресний хід','Matins':'Утреня','Matins Epistle':'Утреня · Апостол','Vespers Gospel':'Вечірня · Євангеліє'}
for n,eng in [(1,'1st'),(2,'2nd'),(3,'3rd'),(4,'4th'),(5,'5th'),(6,'6th'),(7,'7th'),(8,'8th'),(9,'9th'),(10,'10th'),(11,'11th'),(12,'12th')]:
    service[eng+' Passion Gospel']=f'Страсті · Євангеліє {n}'
    service[eng+' Matins Gospel']=f'Утреня · воскресне Євангеліє {n}'
    for postfix,label in [('', ''),(', Prophecy',' · пророцтво'),(', Epistle',' · Апостол'),(', Gospel',' · Євангеліє')]:service[eng+' Hour'+postfix]=f'{n}-й час'+label
books={'Gen':('GEN','Бут.'),'Exod':('EXO','Вих.'),'Lev':('LEV','Лев.'),'Num':('NUM','Чис.'),'Deut':('DEU','Втор.'),'Josh':('JOS','Нав.'),'Judg':('JDG','Суд.'),'Ruth':('RUT','Руф.'),'1Sam':('1SA','1 Цар.'),'2Sam':('2SA','2 Цар.'),'1Kgs':('1KI','3 Цар.'),'2Kgs':('2KI','4 Цар.'),'1Chr':('1CH','1 Хр.'),'2Chr':('2CH','2 Хр.'),'Ezra':('EZR','Езд.'),'Neh':('NEH','Неєм.'),'Esth':('EST','Ест.'),'Job':('JOB','Іов.'),'Ps':('PSA','Пс.'),'Prov':('PRO','Притч.'),'Eccl':('ECC','Екл.'),'Song':('SNG','Пісн.'),'Isa':('ISA','Іс.'),'Jer':('JER','Єр.'),'Lam':('LAM','Плач.'),'Ezek':('EZK','Єз.'),'Dan':('DAN','Дан.'),'Hos':('HOS','Ос.'),'Joel':('JOL','Іоїл.'),'Amos':('AMO','Ам.'),'Obad':('OBA','Авд.'),'Jonah':('JON','Іона'),'Mic':('MIC','Мих.'),'Nah':('NAM','Наум'),'Hab':('HAB','Ав.'),'Zeph':('ZEP','Соф.'),'Hag':('HAG','Аг.'),'Zech':('ZEC','Зах.'),'Mal':('MAL','Мал.'),'Wis':('WIS','Прем.'),'Bar':('BAR','Вар.'),'Sir':('SIR','Сир.'),'Matt':('MAT','Мф.'),'Mark':('MRK','Мк.'),'Luke':('LUK','Лк.'),'John':('JHN','Ін.'),'Acts':('ACT','Діян.'),'Rom':('ROM','Рим.'),'1Cor':('1CO','1 Кор.'),'2Cor':('2CO','2 Кор.'),'Gal':('GAL','Гал.'),'Eph':('EPH','Еф.'),'Phil':('PHP','Флп.'),'Col':('COL','Кол.'),'1Thess':('1TH','1 Сол.'),'2Thess':('2TH','2 Сол.'),'1Tim':('1TI','1 Тим.'),'2Tim':('2TI','2 Тим.'),'Titus':('TIT','Тит.'),'Phlm':('PHM','Флм.'),'Heb':('HEB','Євр.'),'Jas':('JAS','Як.'),'1Pet':('1PE','1 Пет.'),'2Pet':('2PE','2 Пет.'),'1John':('1JN','1 Ін.'),'2John':('2JN','2 Ін.'),'3John':('3JN','3 Ін.'),'Jude':('JUD','Юд.'),'Rev':('REV','Одкр.')}
import re
aliases={'1Peter':'1Pet','2Peter':'2Pet','James':'Jas','4Kg':'2Kgs','3Kg':'1Kgs','Micah':'Mic','Philemon':'Phlm','Baruch':'Bar','1KG':'1Sam','2KG':'2Sam','3KG':'1Kgs','4KG':'2Kgs','Is':'Isa','1Thes':'1Thess','2Thes':'2Thess'}
def reference(r):
    p=per[r['pericope']]; raw=p['verses']; ranges=[];pretty=[]
    for entry in re.split(r'[|\s]+',raw):
        parts=entry.split('_'); book=aliases.get(parts[0],parts[0])
        if len(parts)<2 or book not in books:continue
        try:
            start=int(parts[1]);end=int(parts[-1])
        except ValueError:continue
        b,label=books[book]; ranges.append([b,start,end])
        sc,sv=divmod(start,1000);ec,ev=divmod(end,1000)
        pretty.append(f'{label} {sc}:{sv}'+('' if start==end else f'–{ev}' if sc==ec else f' – {ec}:{ev}'))
    # Composite paremia numbers identify mosaics of passages, not an invented continuous Bible verse.
    label='; '.join(pretty) or p['sdisplay']
    return {'id':'r'+str(r['id']),'service':service[r['source']],'ref':label,'number':p['pericope'] if p['book'] in ('Apostol','Matthew','Mark','Luke','John') else '',
        'ranges':ranges,'assignment':r['desc'],'basis':'нерухома' if r['month'] else 'рухома','source':'orthocal','status':'слов’янський лекціонарій'}
library={str(r['id']):display(reference(r)) for arr in readings.values() for r in arr}
from functools import lru_cache
calendar_year=lru_cache(maxsize=24)(SlavicYear)

def build_index(first, end, cal):
    groups={};plans=[]
    new_style=cal==Calendar.Gregorian
    first_day=lambda y: dt.date(y,1,1) if new_style else julian_to_gregorian(y,1,1)
    for y in range(first,end):
        start=first_day(y);stop=first_day(y+1);encoded=[]
        while start<stop:
            date,pd,py,jdn=church_date(start,cal)
            d=object.__new__(SlavicDay);d.gregorian_date=start;d.date=date;d.year=date.year;d.month=date.month;d.day=date.day;d.pdist=pd;d.jdn=jdn;d.weekday=Weekday(pd%7);d.tradition=Tradition.Slavic;d.calendar=cal;d.pyear=calendar_year(py,cal);d.ordo_readings={}
            f=('fixed',d.month,d.day);cy=('cycle',pd);fl=('cycle',d.pyear.floats.get(pd))
            d.feast_level=max(levels[f]+levels[cy]+levels[fl]+[0])
            rs=[r for r in readings[cy] if r['source'] not in ('Epistle','Gospel')]
            for typ,dist in [('Gospel',d.gospel_pdist),('Epistle',d.epistle_pdist)]:
                if dist is not None:rs.extend(r for r in readings['cycle',dist] if r['source']==typ and not(d.has_no_memorial and r['desc']=='Departed'))
            rs.extend(readings[fl])
            if d.eothinon_gospel:rs.extend(readings['cycle',700+d.eothinon_gospel])
            if d.has_moved_paremias:
                nd=date+dt.timedelta(days=1)
                rs.extend(r for r in readings['fixed',nd.month,nd.day] if r['source']=='Vespers')
            for r in readings[f]:
                if r['source']=='Matins Gospel' and not d.has_matins_gospel:continue
                if r['source']=='Vespers' and d.has_no_paremias:continue
                if (d.month,d.day)==(3,26) and int(d.weekday) in (1,2,4) and r['desc']=='Theotokos':continue
                rs.append(r)
            ids=tuple(dict.fromkeys(r['id'] for r in sorted(rs,key=lambda r:r['ordering'])))
            encoded.append(groups.setdefault(ids,len(groups)))
            start+=dt.timedelta(days=1)
        plans.append(base64.b64encode(struct.pack('<'+'H'*len(encoded),*encoded)).decode())
    return dict(first=first,groups=list(groups),plans=plans)
old=build_index(1800,2332,Calendar.Julian)
modern=build_index(1900,2200,Calendar.Gregorian)
# Through 2199 the Revised Julian fixed dates agree with the Gregorian dates used here.
out.mkdir(exist_ok=True,parents=True)
def output(name,obj):
    (out/name).write_text(json.dumps(obj,ensure_ascii=False,separators=(',',':'))+'\n')
output('lectionary.json',dict(revision=revision,period=532,readings=library,**old))
output('modern-plans.json',dict(revision=revision,end=2200,period=300,**modern))
(out/'ORTHOCAL-LICENSE.txt').write_text((upstream/'LICENSE').read_text())
print('Julian:',len(old['plans']),'years; new style:',len(modern['plans']),'years;',len(library),'readings.')
