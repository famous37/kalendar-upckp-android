import datetime as dt,json,urllib.request,concurrent.futures,time,re,hashlib,os,pathlib,sys
from lxml import html,etree
R=pathlib.Path(__file__).resolve().parent; R.mkdir(exist_ok=True)
out=R/'days';out.mkdir(exist_ok=True)
agent='Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 Chrome/120.0.0.0 Safari/537.36'
def west(y):
 a=y%19;b=y//100;c=y%100;d=b//4;e=b%4;f=(b+8)//25;g=(b-f+1)//3;h=(19*a+b-d-g+15)%30;i=c//4;k=c%4;l=(32+2*e+2*i-h-k)%7;m=(a+11*h+22*l)//451;n=h+l-7*m+114;return dt.date(y,n//31,n%31+1)
def scope(year):
 start=dt.date(year,1,1);end=dt.date(year+1,1,1)

 # Representative movable, fixed, and seasonal-transition anchors in historical years.
 pascha=west(year)
 days={pascha+dt.timedelta(days=d) for d in list(range(-77,-47,7))+list(range(-48,-7,7))+list(range(-8,8))+list(range(14,57,7))+[9,24,31,38,39,47,48,50,55,57,63]}
 for m,day in [(1,d) for d in (1,4,5,6,7,8,14,17,21,22,23,24,25,28,29,30,31)]+[(2,2),(3,25),(5,8),(5,21),(5,25),(6,24),(6,29),(8,1),(8,6),(8,15),(8,29),(9,8),(9,14),(9,15),(9,16),(9,17),(9,18),(9,19),(9,20),(9,21),(9,22),(9,23),(9,24),(9,25),(11,15),(11,21),(12,20),(12,24),(12,25),(12,26),(12,31)]:
  days.add(dt.date(year,m,day))
 anchors=sorted(x for x in days if start<=x<end)
 if year==2027:
  rest=[start+dt.timedelta(days=i) for i in range((end-start).days) if start+dt.timedelta(days=i) not in days]
  return anchors+rest
 return anchors
def normalize(s):return ' '.join(s.split()).strip()
def extract(d,b,url):
 tree=html.fromstring(b)
 title=normalize(tree.xpath('string(//title)'))
 if not title.startswith(f'{d.day}.{d.month}.{d.year} -'):raise ValueError('unexpected page title '+title)
 lead=tree.xpath('//div[contains(concat(" ",normalize-space(@class)," ")," lead-text ")]')
 if len(lead)!=1:raise ValueError('lead '+str(len(lead)))
 # save only the calendar lines, not Scripture text or lives
 leadlines=[]
 for p in lead[0].xpath('p'):
  raw=etree.tostring(p,method='html',encoding='unicode')
  raw=re.sub(r'<br\s*/?>','\n',raw,flags=re.I)
  raw=html.fragment_fromstring(raw,create_parent='div').text_content()
  leadlines.extend(normalize(k) for k in raw.splitlines() if normalize(k))
 refs=[]
 for acc in tree.xpath('//div[contains(concat(" ",normalize-space(@class)," ")," accordion-flush ")]'):
  id=acc.get('id','')
  if id not in ('epis','gosps','pars','syns') and id:print('other accordion',str(d),id,file=sys.stderr)
  if id not in ('epis','gosps','pars'):continue
  for h in acc.xpath('.//h3/button'):
   text=normalize(h.text_content())
   refs.append([id,text])
 return {'schema':2,'date':str(d),'source':url,'sha256':hashlib.sha256(b).hexdigest(),'paschaDelta':(d-west(d.year)).days,'title':title,'lead':leadlines,'headers':refs}
def fetch(d):
 ymd=d.strftime('%Y%m%d');url='https://ort.fi/kirkkokalenteri/'+ymd+'/'
 path=out/(ymd+'.json')
 if path.exists():
  old=json.loads(path.read_text());
  if old.get('schema')==2:return old
 for n in range(3):
  try:
   if (R/(ymd+'.html')).exists():b=(R/(ymd+'.html')).read_bytes()
   else:
    req=urllib.request.Request(url,headers={'User-Agent':agent,'Accept':'text/html'})
    with urllib.request.urlopen(req,timeout=30) as r:b=r.read()
    time.sleep(.2)
   row=extract(d,b,url)
   path.write_text(json.dumps(row,ensure_ascii=False))
   return row
  except urllib.error.HTTPError as e:
   if e.code==404:return {'date':str(d),'error':'not published','url':url}
   error=str(e);time.sleep(1+n)
  except Exception as e:error=str(e);time.sleep(1+n)
 return {'date':str(d),'error':error,'url':url}
def run(year):
 dates=scope(year); ok=0
 with concurrent.futures.ThreadPoolExecutor(max_workers=int(os.environ.get("FETCH_WORKERS","8"))) as ex:
  for k,row in enumerate(ex.map(fetch,dates),1):
   if not row.get('error'):ok+=1
   if k%20==0 or row.get('error'):print(year,k,len(dates),ok,row.get('error',''),row['date'],flush=True)
 print('DONE',year,len(dates),ok,flush=True)
 rows=[]
 for d in dates:
  p=out/(d.strftime('%Y%m%d')+'.json')
  if p.exists():rows.append(json.loads(p.read_text()))
 with (R/f'source-{year}.json').open('w') as f:json.dump(rows,f,ensure_ascii=False,indent=2)
if __name__=='__main__':
 for y in map(int,sys.argv[1:]):run(y)
