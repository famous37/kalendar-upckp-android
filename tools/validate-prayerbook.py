#!/usr/bin/env python3
"""Offline structural, source-scope, rights and canonical-control checks.
A validator cannot replace the source-by-source editorial review; the frozen
manifest records that reviewed corpus and detects subsequent changes."""
import argparse,collections,hashlib,json,re,unicodedata
from pathlib import Path
LANGS=('uk','cu','en')
EXPECTED_IDS=set('''morning-rule morning-1917-short evening-rule evening-1917-short
daily-initial daily-meals daily-study daily-simeon daily-creed daily-heavenly-king daily-trisagion daily-trinity daily-doxology daily-lords-prayer daily-ephrem daily-worship daily-travel
communion-metaphrastes-1917 communion-preparation communion-thanksgiving repentance-ephrem
theotokos-angelic-greeting theotokos-axion theotokos-more-honourable
canon-communion canon-guardian-angel canon-theotokos canon-cross canon-archangel canon-precursor canon-all-saints akathist-theotokos akathist-jesus
psalm-50 psalm-22 psalm-26 psalm-90 psalm-102 psalm-130 psalm-142
needs-patron-saint needs-country needs-living needs-guardian-angel needs-family needs-sick-afflicted needs-enemies needs-return-to-faith
departed-prayer departed-parents departed-all paschal-hours'''.split())
CATEGORIES=set('morning evening daily communion repentance theotokos canons akathists psalms needs departed feasts'.split())
URL_PREFIXES=('https://parafia.org.ua/wp-content/','https://ponomar.net/maktabah/','https://archive.org/details/cu31924029363128','https://www.ccel.org/ccel/shann/euchology','https://ru.wikisource.org/w/index.php?title=','https://famous37.github.io/bibliia-upckp-android/')
SOURCE_FIELDS=('title','edition','locator','url','rights','method')
SEASONAL_IDS={'morning-rule','evening-rule','morning-1917-short','evening-1917-short','daily-initial','daily-heavenly-king','canon-communion','communion-preparation'}
ODE_PREFIX={'uk':'Пісня ','en':'Ode ','cu':'Пѣ́снь '}
AK_PREFIX={'uk':('Кондак ','Ікос '),'en':('Kontakion ','Ikos '),'cu':('Конда́къ ','І҆́косъ ')}
def fail(msg):raise ValueError(msg)
def require(x,msg):
 if not x:fail(msg)
def strip_marks(x):return ''.join(ch for ch in unicodedata.normalize('NFD',x) if not unicodedata.combining(ch)).casefold()
def norm_sha(x):return hashlib.sha256(json.dumps(x,ensure_ascii=False,sort_keys=True,separators=(',',':')).encode()).hexdigest()
def validate(path,manifest=None):
 data=path.read_bytes();j=json.loads(data); require(j.get('version')==1,'version')
 cats=j['categories']; ids_c=[x['id'] for x in cats]
 require(set(ids_c)==CATEGORIES and len(cats)==len(CATEGORIES),'category coverage')
 for c in cats:
  require(all(isinstance(c.get(l),str) and c[l].strip() for l in ('uk','en')),'category title')
 seen=set();blockcounts=collections.Counter();wordcounts=collections.Counter();sourcecounts=collections.Counter();result={};entries={}
 for p in j['prayers']:
  id=p['id'];require(id not in seen and re.fullmatch('[a-z0-9]+(?:-[a-z0-9]+)*',id),f'{id}: invalid or duplicate ID');seen.add(id);entries[id]=p
  require(p['category'] in CATEGORIES,f'{id}: unknown category')
  require(set(p['languages'])==set(LANGS),f'{id}: incomplete multilingual edition')
  for l in LANGS:
   v=p['languages'][l];s=v['source'];key=f'{id}:{l}'
   require(isinstance(v['title'],str) and v['title'].strip(),f'{key}: title')
   require(all(isinstance(s.get(k),str) and s[k].strip() for k in SOURCE_FIELDS),f'{key}: source incomplete')
   require(any(s['url'].startswith(x) for x in URL_PREFIXES),f'{key}: unknown source family')
   require(s.get('shareable') is True,f'{key}: missing source share authorization')
   rights=s['rights'].lower()
   require(not any(x in rights for x in ('all rights reserved','unknown rights','personal use only','copyright restricted')),f'{key}: unsupported rights')
   if 'ponomar.net/' in s['url']:
    lic=s.get('license','')
    require('Copyright (c) 2018 Slavonic Computing Initiative' in lic and 'Permission is hereby granted' in lic and 'THE SOFTWARE IS PROVIDED "AS IS"' in lic and 'OTHER DEALINGS IN' in lic,f'{key}: full MIT notice')
   if 'wikisource.org/' in s['url']:
    require('5667455' in s['url'] and 'Wikisource contributors' in s.get('license','') and 'https://creativecommons.org/licenses/by-sa/4.0/' in s.get('license',''),f'{key}: CC BY-SA attribution')
   require(isinstance(v['blocks'],list) and v['blocks'],f'{key}: empty body')
   for n,b in enumerate(v['blocks']):
    require(set(b)=={'type','text'} and b['type'] in ('text','heading','rubric'),f'{key}: invalid block {n}')
    t=b['text'];require(isinstance(t,str) and t.strip()==t and t and not any(x in t for x in ('\x00','\ufffd')),f'{key}: corrupt block {n}')
    require(not re.search(r'(?i)<(?:script|iframe|img|style|html|div|br\b)\b|https?://|\b(?:TODO|TBD|PLACEHOLDER)\b',t),f'{key}: non-prayer/unfinished block {n}')
    # Private-reader body must not contain priestly absolution or a priest's opening formula.
    if b['type']=='text':
     require(not re.search(r'(?i)^\s*(?:priest:|deacon:|i absolve thee|i absolve you|священник:|священик:|диякон:|я розрішаю тебе)',t),f'{key}: clergy formula {n}')
   require(any(x['type']=='text' for x in v['blocks']),f'{key}: no actual prayer body')
   body='\n'.join(x['text'] for x in v['blocks'] if x['type']=='text')
   heads=[x['text'] for x in v['blocks'] if x['type']=='heading']
   blockcounts[l]+=len(v['blocks']);wordcounts[l]+=len(body.split());sourcecounts[s['url']]+=1
   if id.startswith('canon-'):
    odes=[h[len(ODE_PREFIX[l]):].strip('.: ') for h in heads if h.startswith(ODE_PREFIX[l])]
    require(len(odes)==8,f'{key}: missing canonical ode')
    if l=='uk':require(odes==list('13456789'),f'{key}: ode order')
    if l=='en':
     first=[o.split('.')[0].strip() for o in odes]
     require(first in [list('13456789'),['I','III','IV','V','VI','VII','VIII','IX']],f'{key}: ode order')
    if l=='cu':require(odes==['а҃','г҃','д҃','є҃','ѕ҃','з҃','и҃','ѳ҃'],f'{key}: ode order')
   if id.startswith('akathist-'):
    ts=[b['text'] for b in v['blocks']];kc=sum(t.startswith(AK_PREFIX[l][0]) for t in ts);ic=sum(t.startswith(AK_PREFIX[l][1]) for t in ts)
    require(ic==13 and (kc==14 or (l=='cu' and id=='akathist-jesus' and kc==13 and ts[1]==ts[-1])),f'{key}: 13 kontakia+12 ikoi+repeats, got {kc}/{ic}')
    require(len(body)>5000,f'{key}: truncated akathist')
   if id in ('morning-rule','evening-rule','communion-preparation','communion-thanksgiving','paschal-hours'):
    minima={'morning-rule':10000,'evening-rule':12500,'communion-preparation':20000,'communion-thanksgiving':3500,'paschal-hours':1500}
    require(len(body)>=minima[id],f'{key}: unexpectedly short full rule')
   if id in SEASONAL_IDS:
    rnotes=' '.join(b['text'] for b in v['blocks'] if b['type']=='rubric').casefold()
    require(any(x in rnotes for x in ('п’ятдесятниц','пʼятдесятниц','пятдесятниц','pentecost','pents','пѧтдесѧ','пѧтдесѧтниц')),f'{key}: missing seasonal instruction')
   result[key]={'blocks':len(v['blocks']),'bodyWords':len(body.split()),'blockSha256':norm_sha(v['blocks']),'sourceUrl':s['url'],'locator':s['locator'],'sourceSha256':norm_sha(s)}
 require(seen==EXPECTED_IDS,f'entry inventory missing/extra: {EXPECTED_IDS^seen}')
 # Content checks for the Orthodox Creed, Trisagion and Lord's Prayer as printed.
 creed={l:' '.join(x['text'] for x in entries['daily-creed']['languages'][l]['blocks']) for l in LANGS}
 require('від Отця виходить' in creed['uk'] and 'від Отця і Сина виходить' not in creed['uk'] and 'односущного' in creed['uk'],'UA Creed differs')
 require('иже отъ Отца исходящаго' in creed['cu'] and 'отъ Отца и Сына исходящаго' not in creed['cu'] and 'единосущна' in creed['cu'],'CU Creed differs')
 require('who proceeds from the Father,' in creed['en'] and 'proceeds from the Father and' not in creed['en'] and 'of one essence with the Father' in creed['en'],'EN Creed differs')
 for id,required in [('daily-trisagion',{'uk':'Святий Боже, Святий Кріпкий, Святий Безсмертний','en':'Holy God, Holy Mighty, Holy Immortal','cu':'Ст҃ы́й бж҃е, ст҃ы́й крѣ́пкїй, ст҃ы́й безсме́ртный'}),('daily-lords-prayer',{'uk':'але визволи нас від лукавого','en':'deliver us from the Evil One','cu':'но и҆зба́ви на́съ ѿ лꙋка́вагѡ'})]:
  for l,fragment in required.items():
   require(any(fragment in b['text'] for b in entries[id]['languages'][l]['blocks']),f'{id}:{l}: missing canonical phrase')
 if manifest is not None:
  m=json.loads(manifest.read_text());require(m['runtimeSha256']==hashlib.sha256(data).hexdigest(),'frozen file SHA mismatch')
  require(m['variants']==result,'frozen reviewed text/source boundaries differ')
 return {'runtimeSha256':hashlib.sha256(data).hexdigest(),'uniqueIds':len(seen),'languages':list(LANGS),'categories':len(cats),'variantCount':len(result),'blocks':dict(blockcounts),'bodyWords':dict(wordcounts),'sourceUrls':len(sourcecounts),'variants':result}

def main():
 p=argparse.ArgumentParser();p.add_argument('path',nargs='?',type=Path,default=Path('app/src/main/assets/prayerbook.json'));p.add_argument('--manifest',type=Path);p.add_argument('--write-manifest',type=Path);a=p.parse_args()
 x=validate(a.path,a.manifest)
 if a.write_manifest:a.write_manifest.write_text(json.dumps(x,ensure_ascii=False,indent=2)+'\n')
 print('PASS',json.dumps({k:v for k,v in x.items() if k!='variants'},ensure_ascii=False))
if __name__=='__main__':main()
