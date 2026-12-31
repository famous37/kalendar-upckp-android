from pathlib import Path
import argparse
import json,re,hashlib,unicodedata as U,collections,difflib
ROOT=Path(__file__).resolve().parents[1]
parser=argparse.ArgumentParser(description="Derive Ukrainian-letter reading from exact Church Slavonic prayerbook asset")
parser.add_argument("--source", type=Path, default=ROOT/"app/src/main/assets/prayerbook.json")
parser.add_argument("--out", type=Path, default=ROOT/"app/src/main/assets/prayerbook-translit-uk.json")
parser.add_argument("--audit", type=Path, default=ROOT/"audit/prayerbook-translit-abbreviations.tsv")
args=parser.parse_args()
SOURCE=args.source
P=Path(__file__).parent
J=json.loads(SOURCE.read_text())
W=re.compile(r'[\u0400-\u052f\u0300-\u036f\u1c80-\u1c8f\u2de0-\u2dff\ua640-\ua69f]+')
TITLE_SIG='҃҇ⷢⷣⷪⷬⷭ'
# Keep the historical abbreviation boundary (titlo/pokrytie and superscript),
# never infer a contraction simply from an ordinary sequence of characters.
MARKS=set('̀́̑̾҆')
NUM=dict(zip('авгдєѕзиѳіклмнѯѻпчрстуфхѱѡц', [1,2,3,4,5,6,7,8,9,10,20,30,40,50,60,70,80,90,100,200,300,400,500,600,700,800,900]))
NUM_FORMS=set('а҃ в҃ г҃ д҃ є҃ ѕ҃ з҃ и҃ ѳ҃ і҃ а҃і в҃і г҃і д҃і є҃і ѕ҃і з҃і и҃і ѳ҃і к҃ к҃а к҃в к҃г к҃ѕ м҃ ч҃ р҃в р҃л рє҃і рм҃в'.split())
# The source uses these precisely documented conventional contractions.
# Longest prefix first distinguishes бгъ/бжїй, чист/чест, цар/церковь, etc.
EXP={
 'архагг҃л':'архангел','агг҃л':'ангел','апⷭ҇л':'апостол',
 'бг҃':'бог','бж҃':'бож','бз҃':'боз',
 'бл҃г':'благ','бл҃ж':'блаж','бцⷣ':'богородиц',
 'влⷣчц':'владычиц','влⷣ':'влады','воскр҃с':'воскрес','воскрⷭ҇нетъ':'воскреснетъ','воскрⷭ҇н':'воскресен','воскрⷭ҇':'воскрес',
 'чл҃в':'челов','гдⷭ҇ви':'господеви','гдⷭ҇нь':'господень','гдⷭ҇':'господ',
 'гпⷭ҇ж':'госпож','дв҃д':'давид','дв҃':'дѣв','дх҃':'дух','дш҃':'душ',
 'имⷬ҇къ':'имярекъ','кр҃щ':'крещ','крⷭ҇т':'крест','мл҃тв':'молитв','млⷣнцъ':'младенецъ','млⷣнц':'младенц',
 'млⷭ҇рд':'милосерд','млⷭ҇т':'милост','мр҃':'мар','мт҃р':'матер','мт҃и':'мати','мцⷭ҇':'мѣсяц',
 'мч҃нк':'мученик','мч҃нц':'мучениц','нб҃с':'небес','нб҃':'неб','нбⷭ҇н':'небесн',
 'првⷣнъ':'праведенъ','првⷣн':'праведн','прпⷣб':'преподоб','прⷣтеч':'предтеч','прⷪ҇р':'прор','прⷭ҇т':'прест',
 'ржⷭ҇тв':'рождеств','сл҃н':'солн','сн҃':'сын','сп҃с':'спас','стрⷭ҇т':'страст',
 'сщ҃':'свящ','ст҃':'свят','трⷪ҇ц':'троиц','трⷪ҇ч':'троич','хрⷭ҇т':'христ',
 'цр҃кв':'церкв','цр҃ков':'церков','цр҃':'цар','црⷭ҇тв':'царств',
 'чⷭ҇тн':'честн','чⷭ҇т':'чист','єѵⷢ҇л':'євангел',
 'іерⷭ҇лим':'іерусалим','іи҃л':'ізраил','іи҃с':'ісус',
 'ѻц҃ъ':'отецъ','ѻц҃':'отц','ѻч҃':'отч','ᲂуч҃нк':'ᲂученик','ᲂуч҃нц':'ᲂучениц','ᲂуч҃н':'ᲂучен',
}
# Exact exceptions and dictionary-authorised source grammatical forms.
# Written forms (without accent) and specific contextual rules are recorded separately.
EXACT_EXP={
 'ст҃а':'свята','ст҃о':'свято','ст҃ъ':'святъ','сщ҃ениї':'священиї',
}
EXP_ORDER=sorted(EXP,key=len,reverse=True)
A=collections.Counter(); LOC=collections.defaultdict(list); EXPANDED={}; UNKNOWN=collections.Counter(); NUMBERS=collections.Counter()
ALIGN=collections.Counter(); LOST=collections.Counter()
def plain(w):
 # Grave vowels written as separate Unicode letters in the source.
 w=w.replace('ѐ','ѐ').replace('ѝ','ѝ').replace('Ѐ','Ѐ').replace('Ѝ','Ѝ')
 return ''.join(c for c in w if c not in MARKS).lower()
def get_stress(w):
 result=[];i=-1
 for c in w:
  if c=='ѐ':i+=1;result.append(i)
  elif c=='ѝ':i+=1;result.append(i)
  elif U.category(c).startswith('L'):i+=1
  elif c in '́̀̑':result.append(i)
 return result
def raw_letters(w):return ''.join(c for c in w.replace('ѐ','е').replace('ѝ','и') if U.category(c).startswith('L')).lower()
def expand(w,ctx):
 k=plain(w)
 if k in NUM_FORMS:
  n=sum(NUM[c] for c in k.replace('҃',''));NUMBERS[k]+=1;return str(n),True
 if any(c in k for c in TITLE_SIG):
  A[k]+=1
  if len(LOC[k])<3:LOC[k].append(ctx)
  # Titlo clean/honourable distinctions: n suffix marks honourable, non-n marks pure.
  # Chstěi without n is pure (including hands and feet on Cross).
  if 'єдиночⷭ҇тне' in k:k=k.replace('єдиночⷭ҇тне','єдиночестне')
  if k in EXACT_EXP:k=EXACT_EXP[k]
  for a in EXP_ORDER:k=k.replace(a,EXP[a])
  if any(c in k for c in TITLE_SIG):UNKNOWN[k]+=1
  EXPANDED[plain(w)]=k
 return k,False
# These exact inflection/recension readings preserve the lexical identity of CS.
# Dictionary entries do not replace words with modern Ukrainian translations.
LEX={
 'аминь':'амінь','амінь':'амінь','есмь':'єсьм','єсмь':'єсьм','имя':'ім’я',
 'присно':'присно','мя':'м’я','мѧ':'м’я','ми':'мі','ти':'ті','вси':'всі',
 'дни':'дні','врази':'вразі','друзи':'друзі','нощи':'нощі','полунощи':'полунощі',
 'пꙋночщи':'пунощі','очи':'очі','немощи':'немощі','жизни':'жизні','плоти':'плоті','крови':'крові',
 'земли':'землі','стези':'стезі','чаши':'чаші','родители':'родителі','ангели':'ангели',
 'слави':'слави','милости':'милости','чести':'чести','любви':'любви','благости':'благости','любови':'любови','радости':'радости',
 'нашя':'наша','вашя':'ваша','наша':'наша','ваша':'ваша',
 'тельцы':'тельці','отцы':'отці','старцы':'старці','вдовицы':'вдовиці','души':'душі','душы':'душі','тысящы':'тисящі',
 'богородицы':'богородиці','троицы':'тройці','богородицу':'богородицю','троицу':'тройцю','троице':'тройце','троицѣ':'тройці','троицею':'тройцею','троиченъ':'тройчен','троическою':'тройческою',
 'богородица':'богородиця','владычица':'владичиця','царица':'цариця','дѣвица':'дівиця','царице':'царице',
 'пріими':'прийми','прїими':'прийми','пріидите':'прийдіте','прїидите':'прийдіте','пріиди':'прийди','прїиди':'прийди',
 'пріиде':'прийде','прїиде':'прийде','пріидетъ':'прийдеть','прїидетъ':'прийдеть',
 'возмемъ':'возьмем','вонми':'воньми','седмь':'седьм','седмъ':'седьм',
 'мѣсяцы':'місяці','мѣсяцъ':'місяць','іисусе':'ісусе','іисуса':'ісуса','іисусу':'ісусу','іисусъ':'ісус',
 'іисус':'ісус','ісусъ':'ісус','іисусѣ':'ісусі',
}
# exact forms whose conventional nominal inflection ends in і
FINAL_I=set('вси дни врази друзи ночи нощи полунощи очи немощи жизни плоти крови земли стези чаши вещи власти лучи плещи свети небеси уди отцы родителеи стъпени славословии причащении прощении помышлении деянии цари двери кости рани сети печали отрасли сени песни матери прегрешении вѣки'.split())
# Standalone forms ending in -и which denote imperatives remain source-faithful.
# Pronunciation of borrowed ѵ/ѷ and ѳ by historically attested Ukrainian variant.
def convert_izhitsa(k):
 # double-marked ѷ and compound words explicitly verified in corpus
 k=k.replace('мѡѷс','моїс').replace('трїѷпостас','триїпостас')
 k=k.replace('мѷр','мир').replace('сѷмеон','симеон').replace('сѷмеѡн','симеон').replace('вавѷл','вавил').replace('кѷпар','кипар')
 k=k.replace('єѵ','єв').replace('еѵ','ев').replace('аѵ','ав')
 k=k.replace('наѵин','навин').replace('пресвѵтер','пресвитер').replace('мѵр','мир').replace('єгѵп','єгип').replace('егѵп','егип')
 k=k.replace('ѵпостас','іпостас').replace('ѵпакои','іпакої').replace('ѵсс','ісс')
 k=k.replace('ѷ','и').replace('ѵ','и')
 return k.replace('ѳ','ф')
def spoken(k,ctx):
 # Keep source words, particles, old inflection and lexical distinctions.
 if k in ('мы','ты'):return 'ми' if k=='мы' else 'ти'
 k=convert_izhitsa(k)
 # Native Cyrillic equivalents in modern Ukrainian alphabet.
 # ᲂу and Оу are historic digraphs for one vowel. От ligature is two letters.
 k=k.replace('ᲂу','у').replace('ᲂ','о')
 if k.startswith('оу'):k='у'+k[2:]
 k=k.replace('ѿ','от').replace('ѡ','о').replace('ѻ','о').replace('ѽ','о').replace('ꙋ','у').replace('ꙗ','я').replace('ѧ','я').replace('ѕ','з').replace('ѱ','пс')
 if k.startswith('ѣ'):k='ї'+k[1:]
 k=k.replace('ѣ','і')
 # Initial е/є, and intervocalic е, are iotated in Ukrainian reading.
 a=list(k)
 for i,c in enumerate(a):
  if c in 'еє':
   a[i]='є' if i==0 or a[i-1] in 'аеиієїоуяю' else 'е'
 k=''.join(a)
 # Recover conventional apostrophe and short form of Jesus. Keep source roots.
 k=k.replace('іисус','ісус').replace('иисус','ісус')
 k=k.replace('пріи','прий').replace('прїи','прий').replace('пріем','приєм').replace('прїем','приєм').replace('прієм','приєм').replace('прїєм','приєм')
 k=k.replace('ієрусалим','ієрусалим').replace('іерусалим','ієрусалим')
 k=k.replace('ізраил','ізраїл').replace('израил','ізраїл')
 k=k.replace('габриил','гавриїл').replace('гавриил','гавриїл')
 # Whole-word lexical exceptions must apply before generic inflection changes.
 if k in LEX:return LEX[k]
 # Historic decimal i/yï. Use Ukrainian и between consonants, і before
 # vowels/at word initial, ї after another vowel. ѣ already mapped to і;
 # distinguish it by preserving its original index through the next loop.
 # Mark genuine yat-derived i before this stage by deriving from original,
 # but plain modern і in source may be lexically i at any position.
 # Therefore map only source ї to contextual и/і/ї, leaving original і.
 a=list(k)
 for i,c in enumerate(a):
  if c=='ї':
   bef=a[i-1] if i else ''; aft=a[i+1] if i+1<len(a) else ''
   if i==0:a[i]='і'
   elif bef in 'аеиієїоуяю':a[i]='ї'
   elif aft and aft in 'аеиієїоуяю':a[i]='і'
   elif aft=='й':
    a[i]='і' if k.endswith(('нїй','тїй','лїй')) or k in ('сїй','сїя') else 'и'
   elif aft=='':a[i]='і'
   else:a[i]='и'
 k=''.join(a)
 # Greek loanword, iotation and adjective declension. Preserve -ія in nouns.
 k=re.sub(r'(христі|ді)а',lambda m:'христия' if m[1]=='христі' else 'дия',k)
 k=k.replace('євангеліа','євангелія').replace('маріа','марія').replace('іудеа','іудея').replace('єлеа','єлея')
 k=k.replace('троиц','тройц').replace('троич','тройч').replace('господеви','господеві').replace('цареви','цареві')
 if k=='господне':k='господнє'
 if k=='господни':k='господні'
 # Postvocalic historical и is likewise iotated. Preserve the hiatus at
 # attested prefix boundaries and separate conventional words.
 k=k.replace('воистин','воістин').replace('неизреч','неізреч').replace('наипаче','найпаче')
 k=re.sub(r'(?<=[аеєиіїоуяю])и(?![и])','ї',k)
 k=k.replace('прийдите','прийдіте').replace('поклонимся','поклонімся')
 k=k.replace('акафист','акафіст').replace('богоприимц','богоприймц').replace('богопріимц','богоприймц')
 k=k.replace('богоприймца','богоприймця').replace('богоприймцу','богоприймцю')

 # Word-initial и is pronounced і, not Russian ы; initial ни-/николи-
 if k.startswith('и'):k='і'+k[1:]
 if k.startswith(('николи','ничто','ниже','нико','нимало','ниедин','ниєдин')):k='ні'+k[2:]
 # Historical ы is the Ukrainian и, with conventional soft nominal endings.
 k=k.replace('ы','и')
 if k in LEX:return LEX[k]
 # Soft c in Ukrainian recensional stem inflections, not "цар", "царь",
 # or the plural of nouns with stem -к. Exact source forms only.
 k=re.sub(r'(отц|сердц|младенц|конц|творц|спасителниц|богородиц|вдовиц|владичиц|цариц|девиц|дарохранителниц)а',r'\1я',k)
 k=re.sub(r'(отц|сердц|младенц|конц|творц|богородиц|вдовиц|владичиц|цариц|девиц)у',r'\1ю',k)
 # The source -ски/-ская is read with the Ukrainian soft s. Keep the
 # corresponding CS ending (-скаго, not Ukrainian -ського).
 k=re.sub(r'(?<=[а-яіїє])ск(?=(?:[ии]й|[иа]я|ая|аго|ому|имъ?|ихъ?|о[еє]|ую|ою|ими|омъ?|ія|ію|іе|ії|им|има|и)$)','ськ',k)
 k=re.sub(r'(?<=[а-яіїє])цк(?=(?:ий|ия|ая|аго|ому|имъ?|ихъ?|ое|ую|ою|ими|омъ?|ія|ію|іе|ії|и)$)','цьк',k)
 # ъ final omitted unless c or third-person present t; historical internal
 # ъ is rendered apostrophe only before iotated vowels.
 k=re.sub(r'ъ(?=[яюєї])','’',k)
 if k.endswith('цъ'):k=k[:-1]+'ь'
 elif k.endswith('тъ') and k not in {'світъ','совітъ','отвітъ','завітъ','обітъ','предметъ','вратъ','градъ','цвітъ','плотъ','животъ','вертъ','путьтъ','святъ','отъ','крестъ','щедротъ','устъ','отпустъ','чистъ','пустъ','зачатъ','пріятъ','прїятъ','приятъ','воспріятъ','восприятъ','обрітъ','єлисаветъ','щитъ','запятъ','кратъ','акафістъ','акафистъ'}:
  k=k[:-1]+'ь'
 else:k=k.replace('ъ','')
 k=k.replace('ъ','')
 k=k.replace('тся','ться').replace('четиредесятницу','четиредесятницю')
 if k in ('подобаєт','подобает'):k='подобаєть'
 # Attested epenthetic л in recensional present and participial verb stems.
 k=re.sub(r'(славослов|слав|терп|люб)я', r'\1ля', k)
 # Apostrophe in the traditional reading for labials ahead of iotated
 # vowels; do not insert after r, or after an existing soft marker.
 k=re.sub(r'([бпвмф])(?=[яюєї])',r'\1’',k)
 # Traditional non-separated soft labials in specific source words.
 for a,b in [('б’я','бя'),('в’ящ','вящ'),('св’ят','свят'),('всп’ять','вспять'),('св’ящ','свящ'),('св’яз','связ'),('м’л','мл')]:k=k.replace(a,b)
 k=re.sub(r'([жчшщбпвмфр])ь',r'\1',k)
 if k in LEX:return LEX[k]
 # Direct modern spelling of words whose Slavic stem is the same.
 if k in FINAL_I or k in ('тройци','богородици','души','владичици','царици','младенци','місяци','ученици'):k=k[:-1]+'і'
 # The source -ши/щи is normally pronounced -ши/-щі depending on part of
 # speech; exact wording remains if ambiguous.
 k=k.replace('шя','ша')
 return k
# Stress projection via monotonic alignment of the exact source graphemes
# and resulting letters. Grave and inverted breve are stress signs and
# normalized to acute; aspiration/paerok/titla are not accents.
def with_stress(w,out):
 accents=get_stress(w)
 if not accents:return out
 if not out:return out
 # Align pre-existing source letters to modern letters by approximate
 # grapheme equivalences (mapped archaic alphabet and inserted expansions).
 orig=raw_letters(w)
 def equivalent(s):
  return s.translate(str.maketrans({'ѣ':'и','і':'и','ѧ':'я','ꙋ':'у','ꙗ':'я','ѻ':'о','ѡ':'о','ѽ':'о','ᲂ':'о','ы':'и','ѵ':'и','ѷ':'и','ѳ':'ф','ѕ':'з','ї':'и','є':'е','ѐ':'е','ѝ':'и'})).replace('ъ','ъ')
 out_bases=[(i,c) for i,c in enumerate(out) if U.category(c).startswith('L')]
 t=''.join(c for i,c in out_bases)
 a=equivalent(orig);b=equivalent(t)
 mapidx={}
 for m in difflib.SequenceMatcher(a=a,b=b,autojunk=False).get_matching_blocks():
  for d in range(m.size):mapidx[m.a+d]=m.b+d
 vowels='аеєиіїоуяю'
 # An accent is on a vowel in source (except typographic anomalies). If
 # matching glyph changes, pick the corresponding vowel ordinal guided by
 # nearby matched letters, never add an accent without source accent.
 chosen=set()
 for z in accents:
  if z in mapidx and mapidx[z]<len(t) and t[mapidx[z]] in vowels:
   chosen.add(mapidx[z]);continue
  left=max([i for i in mapidx if i<z],default=-1)
  right=min([i for i in mapidx if i>z],default=len(orig))
  lo=mapidx[left]+1 if left!=-1 else 0
  hi=mapidx[right] if right!=len(orig) else len(t)
  poss=[k for k in range(lo,hi) if t[k] in vowels and k not in chosen]
  if not poss:
   poss=[k for k,c in enumerate(t) if c in vowels and k not in chosen]
  if poss:
   # pick the positional nearest vowel (source existing accent)
   at=min(poss,key=lambda k:abs(k-(len(t)-1)*z/max(1,len(orig)-1)))
   chosen.add(at);ALIGN[(orig,out)]+=1
  else:LOST[(orig,out)]+=1
 inds={out_bases[i][0] for i in chosen}
 return ''.join(c+('́' if i in inds else '') for i,c in enumerate(out))
def transliterate(t,id,typ):
 # Already Ukrainian editorial notes remain exactly as supplied.
 if t.startswith('Редакційна примітка (українською)'):return t
 # Exact lexical contraction, not numerical 40 plus suffix (Holy Quadragesima).
 t=t.replace('м҃-цꙋ','четыредесятницу')
 def sub(m):
  w=m.group();ctx=t[max(0,m.start()-38):min(len(t),m.end()+55)]
  k,numeric=expand(w,ctx)
  if numeric:return k
  if not k:return w
  o=spoken(k,ctx)
  o=with_stress(w,o.lower())
  if w and w[0].isupper() and o:o=o[0].upper()+o[1:]
  if len(raw_letters(w))>1 and all(c.isupper() for c in w if U.category(c).startswith('L')):o=o.upper()
  return o
 return U.normalize('NFC',W.sub(sub,t))
rows=[]
for p in J['prayers']:
 v=p['languages']['cu']
 rows.append({'id':p['id'],'title':transliterate(v['title'],p['id'],'title'),'blocks':[{'type':b['type'],'text':transliterate(b['text'],p['id'],b['type'])} for b in v['blocks']]})
# Record complete abbreviation audit with source context and result.
with args.audit.open('w') as f:
 f.write('contracted_form\tcount\texpanded_source\treading\tcontexts\n')
 for k,n in sorted(A.items()):f.write(k+'\t'+str(n)+'\t'+EXPANDED[k]+'\t'+spoken(EXPANDED[k],LOC[k][0])+'\t'+' | '.join(LOC[k]).replace('\n',' ').replace('\t',' ')+'\n')
print('Unknown contractions',UNKNOWN)
print('Numeric forms',dict(NUMBERS))
print('Source stress fallback/removed',sum(ALIGN.values()),sum(LOST.values()))
print('Lost',LOST.most_common(25))
print('Align examples',ALIGN.most_common(40))
if UNKNOWN:raise SystemExit(1)
out={'version':1,'sourceSha256':hashlib.sha256(SOURCE.read_bytes()).hexdigest(),'method':{'uk':'Церковнослов’янський текст українськими літерами: практичне читання за київською традицією із збереженням слів і граматики джерела. Титла розкрито, числа подано арабськими цифрами; скорочення чотиридесятниці розгорнуто як слово; наявні знаки наголосу передано знаком гострого наголосу. Це не переклад українською і не реконструкція давнього історичного тексту. Правописні варіянти української редакції допускають різні форми; джерельний текст завжди доступний.','en':'Church Slavonic in Ukrainian letters: a practical Ukrainian-recension reading that retains the source words and grammar. Conventional contractions are expanded, numerals shown in Arabic digits, and source stress signs represented by an acute accent. This is not a Ukrainian translation or a reconstruction of an earlier historical text. Reading traditions differ; the original is always available.'},'rights':{'uk':'Власна редакційна транслітерація історичних текстів, із чинними правами на вихідні видання. Джерела правил: І. Огієнко (1921); А. Геращенко (1917); Г. Куземська (2012); сучасні правила Київського ізводу. Тексти сучасного молитовника не копійовано.','en':'Independent editorial transliteration of the source texts; their original edition licences and attribution remain in force. Reading guidance: I. Ohienko (1921), A. Herashchenko (1917), H. Kuzemska (2012) and contemporary Ukrainian-recension rules. No modern prayerbook text was copied.'},'prayers':rows}
args.out.write_text(json.dumps(out,ensure_ascii=False,indent=2)+'\n')
print('52 titles/blocks',len(rows),sum(len(x['blocks']) for x in rows),'SHA',hashlib.sha256(args.out.read_bytes()).hexdigest())
