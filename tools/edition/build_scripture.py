"""Extract verse addresses and licensed Ukrainian text from eBible ukr1871 USFM."""
from pathlib import Path
import json,re,sys
base=Path(__file__).resolve().parents[2]/'docs/edition'
out=base/'bible';out.mkdir(exist_ok=True)
def dump(p,x):p.write_text(json.dumps(x,ensure_ascii=False,separators=(',',':'))+'\n')
quotes=[];manifest={}
for p in sorted(Path(sys.argv[1]).glob('*.usfm')):
    raw=p.read_text(encoding='utf-8-sig')
    book=re.search(r'\\id (\w+)',raw)[1]
    name=re.search(r'\\toc2 ([^\n]+)',raw)[1].strip()
    raw=re.sub(r'\\f .*?\\f\*|\\x .*?\\x\*','',raw,flags=re.S)
    chapters={}; chapter=0
    for line in raw.splitlines():
        chapter_match=re.match(r'\\c (\d+)',line)
        verse=re.match(r'\\v (\d+)(?:-(\d+))?\s+(.*)',line)
        if chapter_match:
            chapter=int(chapter_match[1]);chapters[str(chapter)]={}
        elif verse:
            content=re.sub(r'\\[a-z0-9]+\*?\s*','',verse[3]).strip()
            if not content:continue
            chapters[str(chapter)][verse[1]]=content
            v=int(verse[1])
            if (book=='PRO' and 10<=chapter<=21) or (book=='MAT' and chapter==5 and 3<=v<=12) or (book=='1CO' and chapter==13 and v in (4,7,13)):
                quotes.append(dict(id=f'{book}-{chapter}-{v}',text=content,by=f'{name} {chapter}:{v}',source='kulish'))
    manifest[book]=name;dump(out/(book+'.json'),chapters)
assert len(manifest)==66 and len(quotes)>=366
fathers=[
 ('Афанасій Великий · Про воплочення Слова, 54.3','Він став людиною, щоб ми обожилися.','https://www.newadvent.org/fathers/2802.htm'),
 ('Іоан Золотоустий · Бесіди на Євангеліє від Матфея, 50.3','Хочеш ушанувати тіло Христове? Не зневажай його, коли бачиш його нагим.','https://www.newadvent.org/fathers/200150.htm'),
 ('Василій Великий · Бесіди на Шестоднев, I.1','Яке ж вухо гідне почути таку розповідь?','https://www.newadvent.org/fathers/32011.htm')]
for i,(by,text,url) in enumerate(fathers):
    quotes.insert(35+i*110,dict(id='father-'+str(i+1),text=text,by=by,source=url,translation='Редакційний український переклад'))
dump(base/'quotes.json',quotes);dump(out/'index.json',manifest)
print(len(quotes),'quotations;',len(manifest),'books')
