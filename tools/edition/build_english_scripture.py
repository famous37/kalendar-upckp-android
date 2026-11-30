"""Export public-domain World English Bible verses used in the calendar.
Pass the same Orthocal checkout used by make_lectionary.py.
"""
from pathlib import Path
import json
import re
import sys
import xml.etree.ElementTree as ET

root=Path(__file__).resolve().parents[2]/'docs/edition'
upstream=Path(sys.argv[1])
def load(p):return json.loads(p.read_text())
def save(p,data):p.write_text(json.dumps(data,ensure_ascii=False,separators=(',',':'))+'\n')
lection=load(root/'lectionary.json')['readings']
quotes=load(root/'quotes.json')
needed={r[0] for v in lection.values() for r in v['ranges']}|{q['id'].split('-')[0] for q in quotes if not q['id'].startswith('father')}
books={}
for book in ET.parse(upstream/'data/eng-web_usfx.xml').getroot().findall('book'):
    code=book.get('id')
    if code not in needed:continue
    verses={};current=None;parts=[]
    def visit(node):
        global current,parts
        tag=node.tag
        if tag in ('f','x','fig','s','r','toc','id','h','cl','d','qs'):return
        if tag=='v':
            match=re.fullmatch(r'([A-Z0-9]+)\.(\d+)\.(\d+)',node.get('bcv',''))
            current=(match[2],match[3]) if match else None
            parts=[]
        elif tag=='ve':
            if current:
                value=' '.join(''.join(parts).split())
                if value:verses.setdefault(current[0],{})[current[1]]=value
            current=None
        if current and node.text:parts.append(node.text)
        for child in node:
            visit(child)
            if current and child.tail:parts.append(child.tail)
    visit(book)
    if verses:books[code]=verses
out=root/'english-books';out.mkdir(exist_ok=True)
for code,chapters in books.items():save(out/(code+'.json'),chapters)
save(out/'index.json',sorted(books))
assert books['JHN']['1']['1'].startswith('In the beginning')
assert len(books['JHN']['1'])==51
name={'PRO':'Proverbs','MAT':'Matthew','1CO':'1 Corinthians'}
fathers={
 'father-1':['He became man that we might become divine.','Athanasius of Alexandria · On the Incarnation, 54.3'],
 'father-2':['Do you wish to honour the body of Christ? Do not disregard him when you see him naked.','John Chrysostom · Homilies on Matthew, 50.3'],
 'father-3':['What ear is worthy to hear such an account?','Basil the Great · Hexaemeron, I.1']}
enquotes={}
for q in quotes:
    key=q['id']
    if key in fathers:text,by=fathers[key];credit='Editorial translation'
    else:
        code,c,v=key.split('-');text=books[code][c][v];by=f'{name[code]} {c}:{v}';credit='World English Bible'
    enquotes[key]={'text':text,'by':by,'translation':credit}
fixtures=load(upstream/'fixtures/calendarium.json')
per={x['pk']:x['fields'] for x in fixtures if x['model'].endswith('.pericope')}
metadata={}
names={'GEN':'Gen.','EXO':'Exod.','LEV':'Lev.','NUM':'Num.','DEU':'Deut.','JOS':'Josh.','JDG':'Judg.','RUT':'Ruth','1SA':'1 Sam.','2SA':'2 Sam.','1KI':'1 Kings','2KI':'2 Kings','1CH':'1 Chron.','2CH':'2 Chron.','EZR':'Ezra','NEH':'Neh.','EST':'Esth.','JOB':'Job','PSA':'Ps.','PRO':'Prov.','ECC':'Eccl.','SNG':'Song','ISA':'Isa.','JER':'Jer.','LAM':'Lam.','EZK':'Ezek.','DAN':'Dan.','HOS':'Hos.','JOL':'Joel','AMO':'Amos','OBA':'Obad.','JON':'Jonah','MIC':'Mic.','NAM':'Nah.','HAB':'Hab.','ZEP':'Zeph.','HAG':'Hag.','ZEC':'Zech.','MAL':'Mal.','WIS':'Wis.','BAR':'Bar.','SIR':'Sir.','MAT':'Matt.','MRK':'Mark','LUK':'Luke','JHN':'John','ACT':'Acts','ROM':'Rom.','1CO':'1 Cor.','2CO':'2 Cor.','GAL':'Gal.','EPH':'Eph.','PHP':'Phil.','COL':'Col.','1TH':'1 Thess.','2TH':'2 Thess.','1TI':'1 Tim.','2TI':'2 Tim.','TIT':'Titus','PHM':'Philem.','HEB':'Heb.','JAS':'James','1PE':'1 Pet.','2PE':'2 Pet.','1JN':'1 John','2JN':'2 John','3JN':'3 John','JUD':'Jude','REV':'Rev.'}
def reference(parts):
    labels=[]
    for b,start,end in parts:
        sc,sv=divmod(start,1000);ec,ev=divmod(end,1000)
        labels.append(f'{names[b]} {sc}:{sv}'+('' if start==end else f'–{ev}' if sc==ec else f' – {ec}:{ev}'))
    return '; '.join(labels)
for item in fixtures:
    key=str(item['pk'])
    if not item['model'].endswith('.reading') or key not in lection:continue
    fields=item['fields'];entry=lection[key];p=per[fields['pericope']]
    metadata[key]=[reference(entry['ranges']) or p['sdisplay'],fields['source'],fields['desc']]
assert len(metadata)==len(lection)
save(root/'english-scripture.json',{'quotes':enquotes,'readings':metadata})
print(len(books),'Bible books,',len(enquotes),'quotations,',len(metadata),'lectionary entries')
