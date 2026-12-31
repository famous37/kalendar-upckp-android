"""Normalize only biblical references and office markers; source prose/text is never exported."""
import json,glob,re,pathlib,collections,datetime as dt
R=pathlib.Path(__file__).resolve().parent
BOOKS={
 '1. Moos.':'Gen','2. Moos.':'Ex','3. Moos.':'Lev','4. Moos.':'Num','5. Moos.':'Deut',
 'Joos.':'Josh','Tuom.':'Judg','Ruut':'Ruth','1. Sam.':'1Sam','2. Sam.':'2Sam','1. Kun.':'1Kgs','2. Kun.':'2Kgs',
 '1. Aik.':'1Chr','2. Aik.':'2Chr','Esra':'Ezra','Neh.':'Neh','Est.':'Esth','Job':'Job','Ps.':'Ps',
 'Sananl.':'Prov','Saar.':'Eccl','Laul. l.':'Song','Laul.':'Song','Jes.':'Isa','Jer.':'Jer','Valit.':'Lam',
 'Hes.':'Ezek','Dan.':'Dan','Hoos.':'Hos','Joel':'Joel','Aam.':'Amos','Ob.':'Obad','Joona':'Jonah','Joona.':'Jonah',
 'Miika':'Mic','Miik.':'Mic','Nah.':'Nah','Hab.':'Hab','Sef.':'Zeph','Hagg.':'Hag','Sak.':'Zech','Mal.':'Mal',
 'Viis.':'Wis','Viis. k.':'Wis','Sir.':'Sir','Bar.':'Bar','Tob.':'Tob','Jud.':'Jdt',
 '1. Makk.':'1Macc','2. Makk.':'2Macc',
 'Ap. t.':'Acts','Apt. t.':'Acts','Room.':'Rom','1. Kor.':'1Cor','2. Kor.':'2Cor','Gal.':'Gal','Ef.':'Eph','Fil.':'Phil','Kol.':'Col',
 '1. Tess.':'1Thess','2. Tess.':'2Thess','1. Tim.':'1Tim','2. Tim.':'2Tim','Tit.':'Tit','Filem.':'Phlm','Filemon':'Phlm','Hepr.':'Heb',
 'Jaak.':'Jas','1. Piet.':'1Pet','2. Piet.':'2Pet','1. Joh.':'1Jn','2. Joh.':'2Jn','3. Joh.':'3Jn','Juud.':'Jude',
 'Matt.':'Mt','Mark.':'Mk','Luuk.':'Lk','Joh.':'Jn','Ilm.':'Rev',
 # source typo variants and explicit long book names, if present
 'Joos':'Josh','Hoos':'Hos','Sananl':'Prov','Mark':'Mk','Matt':'Mt','Luuk':'Lk','Joh':'Jn'
}
canon=lambda x:re.sub(r'[.\s:]','',x).casefold()
BM={canon(k):v for k,v in BOOKS.items()}
def flex(b):return r'\s*'.join(re.escape(t).replace(r'\.',r'[.:]?') for t in b.split())
aliases='|'.join(flex(x) for x in sorted(BOOKS,key=lambda a:-len(a)))
verse=r'\d+[ab]?'
term=r'(?:\d+\s*:\s*)?'+verse+r'(?:\s*[-–—]\s*(?:\d+\s*:\s*)?'+verse+r')?'
span=r'\d+\s*:\s*'+verse+r'(?:\s*[-–—]\s*(?:\d+\s*:\s*)?'+verse+r')?(?:\s*[,;]\s*'+term+r')*'
ref_re=re.compile(r'(?<![\w.])(?P<book>'+aliases+r')\s*[:.]?\s*(?P<span>'+span+r')',re.I)
one=['Filem.','2. Joh.','3. Joh.','Juud.','Ob.']
one_re=re.compile(r'(?<![\w.])(?P<book>'+'|'.join(flex(b) for b in one)+r')\s*[:.]?\s*(?P<span>\d+[ab]?\s*[-–—]\s*\d+[ab]?)(?!\s*:)',re.I)
markers=[
 (r'(?<!\w)(?:Aamupalvelus|Aamup\.\s*|Ap\.(?!\s*t\.)(?=\s*(?:'+aliases+r')\s*\d))','Matins'),
 (r'(?<!\w)(?:Ehtoopalvelus|Ehtoop\.\s*|Ep\.)','Vespers'),
 (r'(?<!\w)(?:Liturgia|Lit\.)','Liturgy'),
 (r'(?<!\w)(?:Ensimmäinen|1\.|I)\s*(?:hetki|hetken|hetkellä)','First Hour'),
 (r'(?<!\w)(?:Kolmas|3\.|III)\s*(?:hetki|hetken|hetkellä)','Third Hour'),
 (r'(?<!\w)(?:Kuudes|6\.|VI)\s*(?:hetki|hetken|hetkellä)','Sixth Hour'),
 (r'(?<!\w)(?:Yhdeksäs|9\.|IX)\s*(?:hetki|hetken|hetkellä)','Ninth Hour'),
 (r'(?<!\w)(?:Ristisaatto|Vedenpyhitys|suuri vedenpyhitys|vesperalin)','Other')
]
mark_re=[(re.compile(p,re.I),o) for p,o in markers]
def parse(txt):
 out=[]
 for m in ref_re.finditer(txt):
  book=BM.get(canon(m['book']))
  if not book:continue
  val=re.sub(r'\s+','',m['span']).replace('–','-').replace('—','-').replace(';',',')
  out.append((m.start(),m.end(),book+' '+val))
 for m in one_re.finditer(txt):
  if any(a<=m.start()<b for a,b,_ in out):continue
  book=BM[canon(m['book'])];val=re.sub(r'\s+','',m['span']).replace('–','-').replace('—','-')
  out.append((m.start(),m.end(),book+' 1:'+val))
 return sorted(out)
def office_near(txt,index,default):
 ms=[]
 for r,o in mark_re:
  ms.extend((m.start(),o) for m in r.finditer(txt) if m.end()<=index)
 return max(ms)[1] if ms else default
def header_office(cat,txt):
 # Explicit source marker in parenthesis at end.
 labels=re.findall(r'\(([^)]*)\)',txt)
 for lab in reversed(labels):
  val=lab.lower().strip()
  if re.match(r'^(ap\.?|aamupalvelus)$',val) or re.fullmatch(r'(?:[ivx]+|1[01]?|[2-9])',val):return 'Matins'
  if val in ('ep','ep.','ehtoopalvelus'):return 'Vespers'
  if val.startswith('lit.'):return 'Liturgy'
  if 'ristisaatto' in val or 'vedenpyhitys' in val:return 'Other'
  for pattern,of in mark_re:
   if pattern.search(lab):return of
 # Parimias may belong to Vespers or a special office; without label don't invent.
 return None
def same_ref(a,b):return re.sub(r'([0-9])[ab](?=,|$|-)','\\1',a)==re.sub(r'([0-9])[ab](?=,|$|-)','\\1',b)
def build(row):
 refs=[]; seen=set(); issues=[]; unmatched=[]; exact_headers=[]; alternatives=[]
 # Rejoin split citation continuations; headings and saint lines remain separate.
 lead=[]
 for l in row['lead']:
  if lead and re.search(r'[,;]$',lead[-1]) and re.match(r'^\d+(?:[ab])?\s*[:,;–-]',l):
   lead[-1]+=' '+l
  elif lead and '[vaihtoehdot:' in lead[-1] and ']' not in lead[-1]:
   lead[-1]+=' '+l
  else:lead.append(l)
 def add(office,ref,source,raw):
  key=(office,ref)
  if key in seen:return
  # Avoid adding a full verse where source lead specifies a partial boundary.
  if source=='header' and any(o==office and same_ref(x,ref) for o,x,_,_ in refs):return
  refs.append((office,ref,source,raw));seen.add(key)
 current='Liturgy'
 weekdays=['maanantai','tiistai','keskiviikko','torstai','perjantai','lauantai','sunnuntai']
 date=dt.date.fromisoformat(row['date'])
 named=[]
 for line in lead:
  m=re.search(r'(?:^|Lit\.\s*|Ep\.\s*)(?:\d+\.\s*)?('+'|'.join(weekdays)+r')\s*:',line,re.I)
  if m and parse(line):named.append((weekdays.index(m[1].lower()),line))
 if named:
  mismatched=[w for w,l in named if w!=date.weekday()]
  if mismatched:
   issues.append(('multiple weekday reading groups (likely explicit transfer)' if len(named)>1 else 'single weekday heading conflicts with calendar date')+': '+', '.join(weekdays[n] for n in mismatched))
 for i,line in enumerate(lead):
  ps=parse(line)
  if not ps:continue
  for a,b,ref in ps:
   office=office_near(line,a,current)
   # Separate source alternatives from actual simultaneous appointments.
   preceding=line[:a]
   if re.search(r'\btai\s*$',preceding,re.I) or ('[vaihtoehdot:' in preceding and ']' not in preceding.split('[vaihtoehdot:')[-1]):
    alternatives.append([office,ref]);issues.append('explicit alternative, audit only '+ref);continue
   add(office,ref,'lead',line)
   # Explicit abbreviated alternate verse range e.g. Heb13:17–21 [tai 7–16].
   m=re.match(r'\s*\[tai\s*([0-9ab: ,;–—-]+)\]',line[b:],re.I)
   if m:
    val=re.sub(r'\s+','',m[1]).replace('–','-').replace('—','-').replace(';',',')
    alt=(ref.split(' ',1)[0]+' ' if ':' in val.split(',')[0] else ref.split(':',1)[0]+':')+val
    alternatives.append([office,alt]);issues.append('explicit alternative, audit only '+alt)
  # Marker is contextual only for immediate line wrapping.
  current=office_near(line,len(line),current)
  if line.endswith('.') and not line.endswith(';'):current='Liturgy'
 headers=row['headers']
 passion=[v for v in headers if 'Kärsimysevankeliumi' in v[1]]
 if len(passion)>1:
  ordered=iter(sorted(passion,key=lambda v:int(re.search(r'Kärsimysevankeliumi\s*(\d+)',v[1])[1])))
  headers=[next(ordered) if v in passion else v for v in headers]
 for cat,h in headers:
  rs=parse(h)
  if not rs:
   unmatched.append([cat,h]);continue
  explicit=header_office(cat,h)
  for a,b,ref in rs:
   exact_headers.append(ref)
   if any(same_ref(ref,x) for _,x in alternatives):continue
   lead_matches=[o for o,x,_,_ in refs if same_ref(x,ref)]
   if lead_matches:
    # Prefer explicit printed lead when source accordion tag conflicts.
    if explicit and explicit not in lead_matches:issues.append('office conflict '+ref+' lead '+','.join(lead_matches)+' header '+explicit)
    continue
   office=explicit or ('Other' if cat=='pars' else 'Liturgy')
   # New unlabelled reference absent in printed lead isn't silently definitive.
   if not explicit and cat in ('epis','gosps') and refs:
    issues.append('header-only, office unverified; omitted from runtime '+ref);continue
   add(office,ref,'header',h)
 # Where printed guide explicitly directs to separate liturgical instructions,
 # do not invent a date from adjacent source.
 if any('Raamatunluvut liturgisissa ohjeissa' in l for l in row['lead']):
  issues.append('official day directs to liturgical guide')
 if not refs:issues.append('no biblical references on source page')
 if unmatched:issues.append('unparsed citation header')
 partial=[ref for _,ref,_,_ in refs if re.search(r'\d[ab](?:,|$|-)',ref)]
 if partial:issues.append('partial verse boundaries '+', '.join(partial))
 # Runtime uses whole-verse references; preserve exact source suffixes in evidence.
 runtime=[];rseen=set()
 for o,ref,_,_ in refs:
  normalized=re.sub(r'(?<=\d)[ab](?=,|$|-)', '',ref)
  if (o,normalized) not in rseen:rseen.add((o,normalized));runtime.append([o,normalized])
 # Only exact citation strings, office, and provenance; no copied Bible text.
 return {'date':row['date'],'source':row['source'],'sha256':row['sha256'],'paschaDelta':row['paschaDelta'],
         'refs':runtime,'evidence':[[o,x,kind] for o,x,kind,_ in refs],
         'issues':issues,'alternatives':alternatives,'headerReferences':exact_headers,'unmatchedHeaders':unmatched}
def main():
 overrides=json.loads((R/'guide-overrides.json').read_text())
 adjudications=json.loads((R/'reference-adjudications.json').read_text())
 rows=[json.load(open(p)) for p in sorted(glob.glob(str(R/'days/*.json'))) if json.load(open(p)).get('schema')==2]
 groups=collections.defaultdict(list)
 for row in rows:
  r=build(row)
  if r['date'] in overrides:
   ov=overrides[r['date']]
   r['websiteRefs']=r['refs']
   r['refs']=[[office,re.sub(r'(?<=\d)[ab](?=,|$|-)', '',ref)] for office,ref in ov['refs']]
   r['evidence']=[[office,ref,'official printed guide'] for office,ref in ov['refs']]
   r['issues'].append(ov['note'])
   r['guide']={'url':'https://ort.fi/wp-content/uploads/2026/08/Liturgiset_ohjeet_2027.pdf','pages':ov['pages']}
  # Correct only demonstrated source errors. Evidence retains source notation.
  for a in adjudications:
   if a.get('date') not in (None,r['date']):continue
   if not any(ref==a['old'] for _,ref in r['refs']):continue
   r['refs']=[[o,a['new'] if ref==a['old'] else ref] for o,ref in r['refs'] if ref!=a['old'] or a['new']]
   r.setdefault('adjudications',[]).append(a)
   r['issues'].append(a['note'])
  groups[row['date'][:4]].append(r)
 for y,rs in groups.items():
  if y=='2027':
   from merge_guide import supplement
   supplement({r['date']:r for r in rs},overrides)
  result={r['date']:r['refs'] for r in rs}
  audit={r['date']:{k:v for k,v in r.items() if k not in ('date','refs')} for r in rs}
  (R/f'normalized-{y}.json').write_text(json.dumps(result,ensure_ascii=False,indent=2))
  (R/f'provenance-{y}.json').write_text(json.dumps(audit,ensure_ascii=False,indent=2))
  print(y,len(rs),sum(len(r['refs']) for r in rs),'unparsed',sum(len(r['unmatchedHeaders']) for r in rs),'no refs',sum(not r['refs'] for r in rs),'issues',sum(len(r['issues']) for r in rs))
if __name__=='__main__':main()
