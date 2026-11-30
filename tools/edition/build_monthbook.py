"""Rebuild the audited monthbook from the preserved v4 base and official PDF.
Pass the original Calendar-2018.pdf. pdftotext is supplied by Poppler.
"""
from collections import Counter
from pathlib import Path
import datetime as dt
import difflib
import hashlib
import json
import re
import subprocess
import sys

root=Path(__file__).resolve().parents[2]
out=root/'docs/edition'
pdf=Path(sys.argv[1])
raw=subprocess.check_output(['pdftotext','-f','5','-l','76','-raw',str(pdf),'-']).decode()
original=json.loads((root/'app/src/main/assets/calendar.json').read_text())['months']
primary={}
active=None
for page,part in enumerate(raw.split('\f'),5):
    for line in part.splitlines():
        line=line.strip()
        header=re.fullmatch(r'(\d{1,2})\s*\((\d{1,2})\)',line)
        if header:
            date=dt.date(2018,1,1)+dt.timedelta(days=len(primary))
            # Reference volume only: in civil 2018 the styles differ by thirteen days.
            old=date-dt.timedelta(days=13)
            assert (old.day,date.day)==tuple(map(int,header.groups()))
            active=old.strftime('%m-%d')
            primary[active]=dict(date=date.isoformat(),page=page,lines=[])
        elif active and not re.fullmatch(r'\d{1,3}',line):primary[active]['lines'].append(line)
assert len(primary)==365
def clean(s):
    s=re.sub(r'^(?:r\+|[+_%&-])+\s*','',s.strip())
    s=s.replace('i','і').replace('’','ʼ').replace("'","ʼ").replace('архидияк;Стефана','архідиякона Стефана')
    s=re.sub(r'(?<=[а-яіїєґА-ЯІЇЄҐ])I(?=[а-яіїєґ])','І',s)
    return re.sub(r'\s+',' ',s).strip(' .')
def fold(s):
    s=clean(s).lower()
    return re.sub('[^а-яіїєґa-z0-9]','',s).replace('і','i').replace('х','x')
titles=r'(?:Прпп?|Прпмч|Прмчч?|Прмц|Сщмчч?|Свтт?|Св|Блж|Блгв|Апп?|Мчч?|Вмч|Мцц?|Правв?|Прор|Рівноап|Сщсп|Собор|Перенесення|Знайдення|Обрітення|Ікон[аи])'
known_moves={
 '01-12':('Пахомія Кенського',),'12-26':('Йосифа Обручника',),
 '02-02':('Шіо Мгвимського',),'02-04':('в подвигу просяяли',),'02-11':('Феодора Тирона',),
 '02-12':('Стромин',),'02-19':('Григорія Палами','Собор усіх преподобних отців Києво'),
 '03-05':('Іоана Ліствичника',),'03-12':('Марії Єгипетської',),
 '03-28':('Іверської','Шуйської','Давидо-Гареджийських'), '03-29':('Касперівської','горі Синай'),
 '03-31':('Живоносне джерело',),'04-09':('Тамари','Йосифа Аримафейського'),
 '04-16':('Авраамія Болгарського','Тавифи'),'04-19':('Моздокської',),'04-23':('Львівської ікони',),
 '05-07':('Челнської',),'05-10':('Додо Давидо',),'05-11':('Давида Гареджийського',),
 '05-14':('Відновлення Михайлівського',),'05-15':('Тупічевської',),'05-21':('злих сердець',),
 '05-26':('Табинської',),'05-28':('Оскольда','Горі Афонській','новомучеників','землі Української'),
 '07-16':('шістьох Вселенських',),'10-08':('Вселенського собору',)}
amendments=json.loads(Path(__file__).with_name('print_corrections.json').read_text())
months={}; details=[]; review=[]; changes=[]
for m,days in enumerate(original,1):
    for d,src in enumerate(days,1):
        key=f'{m:02}-{d:02}'
        pr=primary.get(key,primary['02-28']); page=pr['page']
        evidence=' '.join(pr['lines'])
        evidence=re.sub(r'(?<=[А-Яа-яіІЇїЄєґҐ])[-\xad] (?=[а-яіїєґ])','',evidence)
        hay=fold(evidence)
        rawsaints=clean(src.get('saints','')); notes=[]
        if key=='02-28':
            rawsaints=rawsaints.split(';Прп. Касіяна')[0]
            notes.append('Чотири пам’яті мають власну дату 29.02; у прості юліанські роки додаються до 28.02 (PDF 21).')
        if key=='02-29':
            rawsaints='Прп. Касіяна Римлянина (435);Мч. Феокториста (VIII);Прп. Іоана, нареченого Варсонофієм, єп. Дамаського (V);Девпетерувської ікони Божої Матері (1392)'
            notes.append('Відновлено четверту пам’ять і написання з PDF 21; дати 29.02 у цивільному 2018 році не було.')
        if key=='01-04':rawsaints=rawsaints.replace('Ахаїка;Діонісія','Ахаїка, Діонісія')
        if key=='01-12':
            rawsaints=rawsaints.replace('Татіани і з нею в Римі замучених','Тетяни і тих з нею, що в Римі були замучені').replace('Бєлоєзерського','Білоозерського')
        if key=='08-02': notes.append('Відновлено єдиний титул та ім’я архідиякона Стефана (PDF 52).')
        saints=[]; unconfirmed=[]
        segments=re.split(r';|\.\s+(?='+titles+r'(?:\.|\s))',rawsaints)
        additions=amendments['add'].get(key,[])
        for segment in segments+additions:
            previous=clean(segment)
            if not previous:continue
            edits=amendments['replace'].get(key,{})
            label=edits.get(previous,previous)
            adjusted=previous in edits or segment in additions
            if adjusted:
                if label is None:
                    reason=('Знято дубль перехідної пам’яті' if key in ('02-14','02-16','02-24')
                            else 'Об’єднано фрагменти одного запису' if key in ('08-28','08-30','09-08')
                            else 'Архівного запису під цією датою у друкованій книзі немає')
                else:reason='Доповнено за друком' if segment in additions else 'Звірено з друком'
                changes.append((key,page,'' if segment in additions else previous,label or '',reason))
                notes.append(reason+' · '+previous+((' → '+label) if label and label!=previous else ''))
                if not label:continue
            if any(fold(s) in fold(label) for s in known_moves.get(key,())):
                notes.append('Пам’ять перенесена у відповідне правило буднього дня або пасхального циклу.')
                continue
            if fold(label)==fold(src.get('feast','')) or 'соборпресвято' in fold(label) and key=='12-26':
                notes.append('Назва свята винесена з переліку святих до самостійної події.')
                continue
            if label in [r['title'] for r in saints]:continue
            words=re.findall(r'[а-яА-ЯІіЇїЄєҐґ]{4,}',label)
            score=sum(fold(word) in hay for word in words)/max(len(words),1)
            status='збіг тексту' if fold(label) in hay else 'лексична відповідність' if score>=.72 else 'редакторська звірка'
            if adjusted:status='звірено з друком'
            if status=='редакторська звірка':unconfirmed.append(label)
            ident='s-'+key+'-'+hashlib.sha256(label.encode()).hexdigest()[:10]
            saints.append(dict(id=ident,title=label,type='icon' if re.search(r'ікон[аиу]|ікон Божої',label,re.I) else 'saint',source='kp2018',page=page,status=status))
        if key=='02-28':
            for r in saints:
                if 'Мацієвича' in r['title'] and 'Мацієвича' not in evidence:
                    notes.append('Окрему пам’ять з архіву 4.0 збережено та позначено для редакторської перевірки.')
        if src.get('note'):notes.append('Передсвята, віддання й названі періоди обчислюються календарним ядром.')
        if not notes:notes=['Уніфікація орфографічних знаків, сегментація та ідентифікація пам’ятей.']
        months[key]=dict(page=page,saints=saints)
        details.append(dict(date=key,source='kp2018',pdfPage=page,original=src,corrected=[r['title'] for r in saints],reasons=list(dict.fromkeys(notes)),review=unconfirmed))
        review.extend((key,page,s) for s in unconfirmed)
assert len(months)==366
def dump(path,obj):path.write_text(json.dumps(obj,ensure_ascii=False,separators=(',',':'))+'\n')
dump(out/'saints.json',months)
audit=root/'audit';audit.mkdir(exist_ok=True)
for m in range(1,13):dump(audit/f'month-{m:02}.json',[r for r in details if r['date'].startswith(f'{m:02}-')])
dump(out/'source2018.json',{r['civil_date']:dict(text=r['scripture_lines_2018'].replace('\\n','\n'),pages=r['source_pages']) for r in json.loads((root/'app/src/main/assets/source_calendar_2018.json').read_text())['days']})
(audit/'editorial.tsv').write_text('Юліанська дата\\tСторінка PDF\\tАрхівний текст\\tТекст у 4.1.0\\tПідстава\\n'+''.join('\\t'.join(map(str,row))+'\\n' for row in changes))
print(len(months),'dates;',sum(len(x['saints']) for x in months.values()),'subjects;',len(review),'review rows')
