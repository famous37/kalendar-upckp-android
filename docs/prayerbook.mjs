// The reader uses only explicitly attested editions of Orthodox prayers.
// The chosen text language is independent of the calendar's interface language.
const LANGS=['uk','cu','en'];
const escape=value=>String(value??'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
const id=v=>typeof v==='string'&&/^[a-z0-9][a-z0-9_-]{0,79}$/.test(v);
const content=v=>typeof v==='string'&&v.trim().length>0;
function secureSource(value){try{const u=new URL(value);return u.protocol==='https:'&&!!u.hostname&&!u.username&&!u.password&&(!u.port||u.port==='443')}catch{return false}}
const PREF='upckp_prayer_language',FONT_PREF='upckp_prayer_font',SCRIPT_PREF='upckp_prayer_cu_uk_letters',FONTS=[16,18,20,22,24,28,32];
let cached,loading,sourceSha,translitCache,translitLoading,presentationCache,presentationLoading,presentationSha,sectionsCache,sectionsLoading;
async function rawSha(bytes){try{return [...new Uint8Array(await crypto.subtle.digest('SHA-256',bytes))].map(x=>x.toString(16).padStart(2,'0')).join('')}catch{return null}}
export function validatePrayerbook(data){
 if(data?.version!==1||!Array.isArray(data.categories)||!Array.isArray(data.prayers)||!data.categories.length||!data.prayers.length)throw Error('Invalid prayerbook');
 const categories=new Set(),prayers=new Set();
 for(const c of data.categories){
  if(!id(c?.id)||c.id==='all'||categories.has(c.id)||!content(c.uk)||!content(c.en))throw Error('Invalid prayer category');
  categories.add(c.id);
 }
 for(const p of data.prayers){
  if(!id(p?.id)||prayers.has(p.id)||!categories.has(p.category)||!p.languages||Array.isArray(p.languages)||typeof p.languages!=='object')throw Error('Invalid prayer entry');
  prayers.add(p.id);
  const langs=Object.keys(p.languages);
  if(!langs.length||langs.some(l=>!LANGS.includes(l)))throw Error('Invalid prayer language');
  for(const t of Object.values(p.languages)){
   if(!content(t?.title)||!Array.isArray(t.blocks)||!t.blocks.some(b=>b?.type==='text')||
      t.blocks.some(b=>!['text','heading','rubric'].includes(b?.type)||!content(b.text)))throw Error('Invalid prayer text');
   if(['title','edition','locator','url','rights','method'].some(k=>!content(t.source?.[k]))||(t.source.shareable!==undefined&&typeof t.source.shareable!=='boolean')||
      !secureSource(t.source.url))throw Error('Missing prayer provenance');
  }
 }
 return data;
}
// A separate script edition must match these exact original byte contents
// and every CU text block. A bad or missing derivative cannot hide the original.
export function validatePrayerbookTransliteration(data,book,sha){
 if(typeof sha!=='string'||!/^([0-9a-f]{64})$/.test(sha)||data?.version!==1||data.sourceSha256!==sha||
    !Array.isArray(data.prayers)||!['uk','en'].every(l=>content(data.method?.[l])&&content(data.rights?.[l])))throw Error('Unverified prayer transliteration');
 const originals=new Map(book.prayers.filter(p=>p.languages.cu).map(p=>[p.id,p.languages.cu]));
 const seen=new Set();
 for(const row of data.prayers){
  const source=originals.get(row?.id);
  if(!source||seen.has(row.id)||!content(row.title)||/[\u0000\ufffd]/.test(row.title)||!Array.isArray(row.blocks)||row.blocks.length!==source.blocks.length||
     row.blocks.some((b,i)=>b?.type!==source.blocks[i].type||!content(b.text)||/[\u0000\ufffd]/.test(b.text)))throw Error('Unverified prayer transliteration entry');
  seen.add(row.id);
 }
 if(!originals.size||seen.size!==originals.size)throw Error('Incomplete prayer transliteration');
 return data;
}
async function loadPrayerbook(){
 if(cached)return cached;
 if(!loading)loading=fetch('./data/prayerbook.json').then(async r=>{
  if(!r.ok)throw Error('Prayerbook unavailable');
  const bytes=await r.arrayBuffer(),data=validatePrayerbook(JSON.parse(new TextDecoder('utf-8',{fatal:true}).decode(bytes)));
  // Original texts stay readable even in a browser lacking the digest API.
  sourceSha=await rawSha(bytes)
  return data;
 }).then(data=>cached=data).finally(()=>loading=null);
 return loading;
}
async function loadTransliteration(book){
 if(translitCache)return translitCache;
 if(!translitLoading)translitLoading=fetch('./data/prayerbook-translit-uk.json').then(async r=>{
  if(!r.ok)throw Error('Prayer lettering unavailable');
  const bytes=await r.arrayBuffer(),data=validatePrayerbookTransliteration(JSON.parse(new TextDecoder('utf-8',{fatal:true}).decode(bytes)),book,sourceSha);
  return translitCache={data,sha:await rawSha(bytes),byId:new Map(data.prayers.map(p=>[p.id,p]))};
 }).finally(()=>translitLoading=null);
 return translitLoading;
}
// Presentation-only changes are source-bound and may modify headings/rubrics,
// never the text of an actual prayer. The canonical assets remain untouched.
const variantKeys=new Set(['uk','en','cu','cu-uk']);
const plain=o=>o&&typeof o==='object'&&!Array.isArray(o);
function validViewPatch(entry,edition){
 if(!plain(entry)||Object.keys(entry).some(k=>!['title','blocks'].includes(k)))return false;
 if(entry.title&&(!plain(entry.title)||!content(entry.title.source)||!content(entry.title.text)||
    edition&&entry.title.source!==edition.title))return false;
 if(entry.blocks!==undefined){
  if(!plain(entry.blocks))return false;
  for(const [index,change] of Object.entries(entry.blocks)){
   if(!/^(0|[1-9]\d*)$/.test(index)||!plain(change)||!content(change.source)||typeof change.text!=='string')return false;
   if(edition){const b=edition.blocks[Number(index)];if(!b||!['rubric','heading'].includes(b.type)||change.source!==b.text)return false}
  }
 }
 return true;
}
export function validatePrayerPresentation(data,book,sha){
 if(data?.version!==1||!sha||data.sourceSha256!==sha||!/^([0-9a-f]{64})$/.test(data.translitSha256)||!plain(data.prayers))throw Error('Invalid prayer presentation');
 const prayers=new Map(book.prayers.map(p=>[p.id,p]));
 for(const [id,versions] of Object.entries(data.prayers)){
  const p=prayers.get(id);
  if(!p||!plain(versions))throw Error('Invalid prayer presentation entry');
  for(const [key,entry] of Object.entries(versions)){
   const edition=p.languages[key==='cu-uk'?'cu':key];
   if(!variantKeys.has(key)||!edition||!validViewPatch(entry,key==='cu-uk'?null:edition))throw Error('Prayer presentation does not match original');
  }
 }
 return data;
}
export function presentedPrayer(id,key,edition,presentation,translitSha=null){
 if(!edition)return edition;
 const change=presentation?.prayers?.[id]?.[key];
 if(!change||key==='cu-uk'&&presentation.translitSha256!==translitSha||!validViewPatch(change,edition))return edition;
 return {...edition,title:change.title?.text??edition.title,blocks:edition.blocks.map((b,index)=>{
  const replacement=change.blocks?.[index];return replacement&&replacement.text===''?null:{...b,index,text:replacement?.text??b.text};
 }).filter(Boolean)};
}
async function loadPresentation(book){
 if(presentationCache)return presentationCache;
 if(!presentationLoading)presentationLoading=fetch('./data/prayerbook-reading-overrides.json').then(async r=>{
  if(!r.ok)throw Error();const bytes=await r.arrayBuffer();presentationSha=await rawSha(bytes);return JSON.parse(new TextDecoder('utf-8',{fatal:true}).decode(bytes));
 }).then(data=>validatePrayerPresentation(data,book,sourceSha)).then(data=>presentationCache=data).catch(()=>null).finally(()=>presentationLoading=null);
 return presentationLoading;
}
// The sectional catalogue is a separate, reviewed index over the three
// immutable prayer/script/presentation assets. Ranges always address raw blocks.
export function validatePrayerSections(data,book,sha,lettering,presentation,presSha){
 if(data?.version!==1||!sha||data.sourceSha256!==sha||!lettering?.sha||data.translitSha256!==lettering.sha||
    !presSha||data.presentationSha256!==presSha||!plain(data.prayers))throw Error('Unverified prayer section index');
 const expected=new Set(book.prayers.map(p=>p.id));
 if(Object.keys(data.prayers).length!==expected.size||Object.keys(data.prayers).some(k=>!expected.has(k)))throw Error('Incomplete prayer sections');
 for(const p of book.prayers){
  const versions=data.prayers[p.id],keys=Object.keys(p.languages);
  if(lettering.byId.has(p.id))keys.push('cu-uk');
  if(!plain(versions)||Object.keys(versions).length!==keys.length||Object.keys(versions).some(k=>!keys.includes(k)))throw Error('Incomplete prayer section languages');
  for(const key of keys){
   const raw=key==='cu-uk'?lettering.byId.get(p.id):p.languages[key],view=presentedPrayer(p.id,key,raw,presentation,lettering.sha),sections=versions[key],ids=new Set();
   if(!Array.isArray(sections)||!sections.length)throw Error('Missing prayer sections');
   let cursor=0;
   for(const section of sections){
    if(!id(section?.id)||ids.has(section.id)||!content(section.title)||section.start!==cursor||
       !Number.isInteger(section.end)||section.end<=cursor||section.end>raw.blocks.length||
       !Number.isInteger(section.titleBlock))throw Error('Invalid prayer section');
    const title=section.titleBlock===-1?view.title:
     (section.titleBlock>=section.start&&section.titleBlock<section.end?view.blocks.find((b,i)=>(b.index??i)===section.titleBlock)?.text:null);
    if(!title||!title.includes(section.title)||!view.blocks.some((b,i)=>(b.index??i)>=section.start&&(b.index??i)<section.end))throw Error('Prayer section title/text mismatch');
    ids.add(section.id);cursor=section.end;
   }
   if(cursor!==raw.blocks.length)throw Error('Incomplete prayer section range');
  }
 }
 return data;
}
export function prayerSectionView(edition,section){
 if(!edition||!section)return edition;
 return {...edition,title:section.title,blocks:edition.blocks.map((b,i)=>({...b,index:b.index??i})).filter(b=>b.index>=section.start&&b.index<section.end)};
}
async function loadSections(book,presentation){
 if(sectionsCache)return sectionsCache;
 if(!sectionsLoading)sectionsLoading=Promise.all([loadTransliteration(book),fetch('./data/prayerbook-sections.json').then(async r=>{
  if(!r.ok)throw Error('Prayer sections unavailable');return r.json();
 })]).then(([letters,data])=>validatePrayerSections(data,book,sourceSha,letters,presentation,presentationSha)).then(data=>sectionsCache=data)
 .finally(()=>sectionsLoading=null);
 return sectionsLoading;
}
function currentLang(fallback){
 try{const lang=JSON.parse(localStorage.getItem(PREF));if(LANGS.includes(lang))return lang}catch{}
 return LANGS.includes(fallback)?fallback:'uk';
}
function keepLang(lang){try{localStorage.setItem(PREF,JSON.stringify(lang))}catch{}}
function currentFont(){try{const n=JSON.parse(localStorage.getItem(FONT_PREF));if(FONTS.includes(n))return n}catch{}return 18}
function keepFont(n){try{localStorage.setItem(FONT_PREF,JSON.stringify(n))}catch{}}
function currentScript(){try{return JSON.parse(localStorage.getItem(SCRIPT_PREF))===true}catch{return false}}
function keepScript(value){try{localStorage.setItem(SCRIPT_PREF,JSON.stringify(value))}catch{}}

function folded(text){
 return String(text??'').normalize('NFKD').toLowerCase().replace(/\p{M}+/gu,'')
  .replace(/['’ʼ‘]/g,'').replace(/[^\p{L}\p{N}]+/gu,' ').trim();
}
export function visibleTitle(prayer,language,interfaceLanguage,lettering=null,presentation=null){
 if(language==='cu'&&prayer.languages.cu&&lettering?.byId.has(prayer.id))return {title:presentedPrayer(prayer.id,'cu-uk',lettering.byId.get(prayer.id),presentation,lettering.sha).title,language:'cu',available:true};
 for(const l of [language,interfaceLanguage,...LANGS]){
  const text=prayer.languages[l];
  if(text)return {title:presentedPrayer(prayer.id,l,text,presentation).title,language:l,available:l===language};
 }
 return null;
}
const indexes=new WeakMap();
function searchText(p,language,presentation){
 let versions=indexes.get(p);
 if(!versions){versions=new Map();indexes.set(p,versions)}
 const key=language+(presentation?':clean':'');
 if(!versions.has(key)){
  const local=presentedPrayer(p.id,language,p.languages[language],presentation);
  const titles=Object.entries(p.languages).flatMap(([l,t])=>[t.title,presentedPrayer(p.id,l,t,presentation).title]);
  versions.set(key,folded(titles.concat(local?.blocks.map(b=>b.text)||[]).join(' ')));
 }
 return versions.get(key);
}
const translitIndexes=new WeakMap();
function translitText(variant,presentation,sha){
 if(!variant)return '';
 let versions=translitIndexes.get(variant);if(!versions){versions=new Map();translitIndexes.set(variant,versions)}
 const key=presentation?':clean':'';
 if(!versions.has(key)){const view=presentedPrayer(variant.id,'cu-uk',variant,presentation,sha);versions.set(key,folded([variant.title,view.title,...view.blocks.map(b=>b.text)].join(' ')))}
 return versions.get(key);
}
export function searchPrayers(data,category,language,query,lettering=null,presentation=null){
 const words=folded(query).split(' ').filter(Boolean);
 return data.prayers.filter(p=>{
  if(category!=='all'&&p.category!==category)return false;
  if(!words.length)return true;
  // Search all attested titles and the chosen language's body, never an
  // invisible alternative translation.
  const haystack=searchText(p,language,presentation);
  const alternative=language==='cu'?translitText(lettering?.byId.get(p.id),presentation,lettering?.sha):'';
  return words.every(w=>haystack.includes(w)||alternative.includes(w));
 });
}
// Copy only the visible prayer. A direct licensed CU transcription (including
// the lettering view) carries the required licence; fresh UA/EN translations
// and public-domain source texts need no technical metadata in the payload.
export function prayerShareText(edition,script=null,language='uk'){
 if(edition.source?.shareable!==true)return '';
 const tail=language==='cu'&&content(edition.source.license)?
  [...(script&&/CC BY-SA|Creative Commons/i.test(edition.source.license)?[script.changed]:[]),edition.source.license]:[];
 const text=[edition.title,...edition.blocks.map(b=>b.text),...tail.filter(content)].join('\n\n');
 return text.length<=50000?text:'';
}

export function createPrayerbook({state,tr,open,ico,close,back,print}){
 let language,font=currentFont(),category='all',query='',catalogueRoot,groupScroll=0;
 let ukrainianLetters=currentScript(),lettering=null,presentation=null,scriptStatus='idle',activeReader=null,activeSections=null,sectionIndex=null;
 const name=()=>tr('Молитовник','Prayer book');
 const langName=l=>({uk:tr('Українська','Ukrainian'),cu:tr('Церковнослов’янська','Church Slavonic'),en:tr('Англійська','English')})[l];
 const selectedLanguage=()=>tr('Мова тексту','Text language')+' · '+langName(language);
 const langControl=()=>'<div class="prayer-language-picker"><p class="prayer-language-caption" aria-live="polite">'+escape(selectedLanguage())+'</p>'+
  '<div class="prayer-langs" role="group" aria-label="'+escape(tr('Мова молитов','Prayer language'))+'">'+
  LANGS.map(l=>'<button type="button" data-prayer-language="'+l+'" aria-label="'+escape(langName(l))+'" aria-pressed="'+(language===l)+'">'+({uk:'UA',cu:state.lang==='en'?'CS':'ЦСЛ',en:'EN'})[l]+'</button>').join('')+'</div></div>';
 function updateLanguage(root){
  for(const b of root?.querySelectorAll('.prayer-langs [data-prayer-language]')||[])b.setAttribute('aria-pressed',String(b.dataset.prayerLanguage===language));
  for(const caption of root?.querySelectorAll('.prayer-language-caption')||[])caption.textContent=selectedLanguage();
 }
 function selectLanguage(lang){if(!LANGS.includes(lang))return false;language=lang;keepLang(lang);return true}
 const selectedLettering=()=>language==='cu'&&ukrainianLetters?lettering:null;
 const scriptLabel=()=>tr('Церковнослов’янський текст українськими літерами · транслітерація, не переклад','Church Slavonic in Ukrainian lettering · transliteration, not translation');
 function scriptMeta(){
  return {changed:tr('Церковнослов’янський текст передано українськими літерами.','Ukrainian-letter rendering of the Church Slavonic text.')};
 }
 function scriptMarkup(){
  if(language!=='cu')return '';
  const derived=Boolean(selectedLettering());
  const status=scriptStatus==='loading'?tr('Завантаження перевіреного тексту…','Loading verified lettering…'):
   scriptStatus==='unavailable'?tr('Перевірений текст українськими літерами недоступний. Показано ориґінал.','Verified Ukrainian lettering is unavailable. The original is shown.'):'';
  return '<p class="prayer-script-caption">'+escape(tr('Письмо церковнослов’янського тексту','Church Slavonic script'))+'</p>'+
   '<div class="prayer-scripts" role="group" aria-label="'+escape(tr('Письмо тексту','Text script'))+'">'+
   '<button type="button" data-prayer-script="original" aria-pressed="'+!derived+'">'+escape(tr('Ориґінал','Original'))+'</button>'+
   '<button type="button" data-prayer-script="uk" aria-pressed="'+derived+'"'+(lettering?'':' disabled')+'>'+escape(tr('Українські літери','Ukrainian lettering'))+'</button></div>'+
   (derived?'<p class="prayer-script-note">'+escape(scriptLabel())+'</p>':'')+
   (status?'<p class="prayer-script-status" role="status">'+escape(status)+'</p>':'')+
   (scriptStatus==='unavailable'?'<button class="text-button" type="button" data-prayer-script-retry>'+escape(tr('Спробувати ще раз','Try again'))+'</button>':'');
 }
 const scriptHost=()=>'<div class="prayer-script-host">'+scriptMarkup()+'</div>';
 function updateScript(root){const host=root?.querySelector('.prayer-script-host');if(host)host.innerHTML=scriptMarkup()}
 function refreshScriptViews(){
  if(catalogueRoot?.isConnected&&cached){updateScript(catalogueRoot);results(cached,catalogueRoot)}
  if(activeSections?.root.isConnected)renderSections(activeSections.p,activeSections.root);
  if(activeReader?.root.isConnected&&language==='cu'){
   const view=selectedLettering()?'uk':'original';
   if(activeReader.root.dataset.prayerScriptView===view)updateScript(activeReader.root);
   else refreshReader(activeReader.p,activeReader.root,true);
  }
 }
 function ensureTranslit(retry=false){
  if(language!=='cu'||!cached||scriptStatus==='ready'||scriptStatus==='loading'||scriptStatus==='unavailable'&&!retry)return;
  scriptStatus='loading';refreshScriptViews();
  void loadTransliteration(cached).then(value=>{
   lettering=value;scriptStatus='ready';refreshScriptViews();
  }).catch(()=>{lettering=null;scriptStatus='unavailable';refreshScriptViews()});
 }
 function chooseScript(value,root){
  if(language!=='cu'||!['original','uk'].includes(value)||value==='uk'&&!lettering)return;
  const next=value==='uk';if(next===ukrainianLetters)return;
  ukrainianLetters=next;keepScript(ukrainianLetters);
  refreshScriptViews();
  root.querySelector('.prayer-scripts [aria-pressed=true]')?.focus({preventScroll:true});
 }
 const localizedCategory=c=>state.lang==='en'?c.en:c.uk;
 // Printing belongs to the visible page's toolbar, not the scrolling text.
 const printLabel=scope=>scope==='all'?tr('Молитовник для друку · PDF','Printable prayer book · PDF'):scope==='rule'?tr('Розділ для друку · PDF','Printable rule · PDF'):tr('Молитва для друку · PDF','Printable prayer · PDF');
 function cataloguePrint(root,ready=false){
  const btn=document.querySelector('#prayerbookPrint');if(!btn)return;
  const active=state.view==='prayerbook'&&root?.isConnected&&root===catalogueRoot;
  btn.hidden=!active;btn.disabled=!active||!ready||typeof print!=='function';
  btn.onclick=btn.disabled?null:()=>printOptions('all');
  if(active){const label=printLabel('all');btn.innerHTML=ico('print');btn.setAttribute('aria-label',label);btn.title=label}
 }
 function headerPrint(root,scope,p,section=null){
  const head=root.closest('dialog').querySelector('.dialog-head');head.querySelector('[data-prayer-print]')?.remove();
  if(!sectionIndex||typeof print!=='function'||scope==='section'&&!section)return;
  const btn=document.createElement('button'),label=printLabel(scope);
  btn.type='button';btn.className='icon-button prayer-print-action';btn.dataset.prayerPrint=scope;btn.setAttribute('aria-label',label);btn.title=label;btn.innerHTML=ico('print');
  btn.onclick=()=>printOptions(scope,p,section);head.querySelector('[data-action=close]').before(btn);
 }
 function printOptions(scope,p=null,section=null){
  if(!sectionIndex||typeof print!=='function')return;
  const languageKey=selectedLettering()?'cu-uk':language;
  const title=p?visibleTitle(p,language,state.lang,selectedLettering(),presentation).title:'';
  const sectionModes=section&&p?Object.entries(sectionIndex.prayers[p.id]).filter(([,rows])=>rows.some(row=>row.id===section.id)).map(([mode])=>mode):[];
  print({language:languageKey,scope,entryId:p?.id||null,entryTitle:title,sectionId:section?.id||null,sectionTitle:section?.title||'',sectionModes});
 }
 function display(data,root){
  if(!root.isConnected)return;
  if(!data.categories.some(c=>c.id===category))category='all';
  cataloguePrint(root,Boolean(sectionIndex));
  root.innerHTML='<h1>'+escape(name())+'</h1>'+langControl()+scriptHost()+
   (!sectionIndex?'<p class="muted" role="status">'+escape(tr('Покажчик окремих молитов недоступний. Збережено повний текст.','Individual prayer index unavailable. The complete text is retained.'))+'</p>':'')+
   '<label class="prayer-search-label"><span>'+escape(tr('Пошук молитов','Search prayers'))+'</span><span class="search-field">'+ico('search')+
   '<input type="search" maxlength="256" data-prayer-search value="'+escape(query)+'" placeholder="'+escape(tr('Назва або слова молитви','Title or words of a prayer'))+'"></span></label>'+
   '<div class="prayer-category-name"></div><p class="prayer-count muted" role="status"></p><div class="prayer-results"></div>';
  const filter=()=>results(data,root);
  root.oninput=e=>{if(e.target.matches('[data-prayer-search]')){query=e.target.value;filter()}};
  root.onclick=e=>{
   const b=e.target.closest('button');if(!b)return;
   if(b.dataset.prayerLanguage){if(selectLanguage(b.dataset.prayerLanguage)){updateLanguage(root);updateScript(root);filter();ensureTranslit()}return}
   if(b.dataset.prayerScript){chooseScript(b.dataset.prayerScript,root);return}
   if(b.hasAttribute('data-prayer-script-retry')){ensureTranslit(true);return}
   if(b.dataset.prayerCategory){
    groupScroll=window.scrollY;category=b.dataset.prayerCategory;filter();window.scrollTo(0,0);
    root.querySelector('[data-prayer-groups]')?.focus({preventScroll:true});return;
   }
   if(b.hasAttribute('data-prayer-groups')){
    const prev=category;category='all';query='';root.querySelector('[data-prayer-search]').value='';filter();
    root.querySelector('[data-prayer-category="'+prev+'"]')?.focus({preventScroll:true});window.scrollTo(0,groupScroll);return;
   }
   if(b.dataset.prayerId){
    const p=data.prayers.find(p=>p.id===b.dataset.prayerId);
    if(p)openPrayer(p);
   }
  };
  filter();ensureTranslit();
 }
 function results(data,root){
  const groupTitle=root.querySelector('.prayer-category-name'),status=root.querySelector('.prayer-count'),list=root.querySelector('.prayer-results');
  if(category==='all'&&!folded(query)){
   groupTitle.innerHTML='';
   status.textContent=tr('Розділи молитовника','Prayer book categories')+' · '+data.categories.length;
   list.innerHTML=data.categories.map(c=>{
    const rows=data.prayers.filter(p=>p.category===c.id),available=rows.filter(p=>p.languages[language]).length;
    return '<button type="button" class="result prayer-group" data-prayer-category="'+c.id+'"><span class="name">'+escape(localizedCategory(c))+
     '<small>'+(available===rows.length?String(available):escape(tr('Доступно вибраною мовою','Available in selected language'))+' · '+available+'/'+rows.length)+'</small></span>'+ico('right')+'</button>';
   }).join('');
   return;
  }
  const rows=searchPrayers(data,category,language,query,lettering,presentation),available=rows.filter(p=>p.languages[language]).length;
  groupTitle.innerHTML=category==='all'?'':'<button class="text-button" type="button" data-prayer-groups>'+ico('left')+' '+escape(tr('Усі розділи','All categories'))+'</button><h2>'+escape(localizedCategory(data.categories.find(c=>c.id===category)))+'</h2>';
  status.textContent=tr('Доступно вибраною мовою','Available in selected language')+' · '+available+'/'+rows.length;
  root.querySelector('.prayer-results').innerHTML=rows.length?rows.map(p=>{
   const title=visibleTitle(p,language,state.lang,selectedLettering(),presentation);
   const c=data.categories.find(c=>c.id===p.category);
   const languages=LANGS.filter(l=>p.languages[l]).map(langName).join(' · ');
   const status=title.available?'':tr('Назва','Title')+': '+langName(title.language)+' · '+tr('Текст доступний лише','Text available only in')+': '+languages;
   const detail=[category==='all'?localizedCategory(c):'',title.available?languages:''].filter(Boolean).join(' · ');
   return '<button type="button" class="result prayer-row" data-prayer-id="'+p.id+'"><span class="name"><span lang="'+title.language+'" class="prayer-row-title">'+escape(title.title)+
    '</span>'+(detail?'<small>'+escape(detail)+'</small>':'')+(status?'<small class="prayer-missing">'+escape(status)+'</small>':'')+'</span>'+ico('right')+'</button>';
  }).join(''):'<p class="muted">'+escape(tr('Не знайдено молитов.','No prayers found.'))+'</p>';
 }
 function fontControls(){
  return '<div class="prayer-font-controls" lang="'+state.lang+'" role="group" aria-label="'+escape(tr('Розмір тексту молитви','Prayer text size'))+'">'+
   '<button type="button" class="text-button" data-prayer-font="-1" aria-label="'+escape(tr('Зменшити текст','Decrease text size'))+'">−</button>'+
   '<span class="prayer-font-value" aria-live="polite"></span>'+
   '<button type="button" class="text-button" data-prayer-font="1" aria-label="'+escape(tr('Збільшити текст','Increase text size'))+'">+</button></div>';
 }
 function applyFont(root){
  const article=root.querySelector('.prayer-text'),row=root.querySelector('.prayer-font-controls');
  if(!row||!article)return;
  article.style.setProperty('--prayer-font',font+'px');
  row.querySelector('.prayer-font-value').textContent=tr('Розмір тексту','Text size')+' · '+font;
  row.querySelector('[data-prayer-font="-1"]').disabled=font===FONTS[0];
  row.querySelector('[data-prayer-font="1"]').disabled=font===FONTS[FONTS.length-1];
 }
 // Keep the paragraph at the top of the scroll viewport when a saved
 // script choice becomes available, or an explicit script switch is made.
 function refreshReader(p,root,preserve){
  const scroller=root.closest('.dialog-body'),viewport=scroller.getBoundingClientRect(),oldScroll=scroller.scrollTop;
  const anchor=preserve&&oldScroll>0?[...root.querySelectorAll('[data-prayer-block]')].find(b=>{const r=b.getBoundingClientRect();return r.bottom>viewport.top+1&&r.top<viewport.bottom}):null;
  const index=anchor?.dataset.prayerBlock,offset=anchor?anchor.getBoundingClientRect().top-viewport.top:0;
  readerContent(p,root,activeReader?.sectionId);
  const target=index!==undefined?root.querySelector('[data-prayer-block="'+index+'"]'):null;
  if(target)scroller.scrollTop+=target.getBoundingClientRect().top-viewport.top-offset;
  else if(preserve)scroller.scrollTop=oldScroll;
 }
 function rowsFor(p){
  const key=selectedLettering()?'cu-uk':language;
  return sectionIndex?.prayers?.[p.id]?.[key]||[];
 }
 function syncCatalogue(){
  if(catalogueRoot?.isConnected){updateLanguage(catalogueRoot);updateScript(catalogueRoot);results(cached,catalogueRoot)}
 }
 function renderSections(p,root){
  root.dataset.prayerVersion=selectedLettering()?'cu-uk':language;
  const title=visibleTitle(p,language,state.lang,selectedLettering(),presentation),rows=rowsFor(p);
  root.innerHTML=langControl()+scriptHost()+'<h3 class="prayer-rule-title">'+escape(title.title)+'</h3>'+
    '<p class="muted" role="status">'+escape(tr('Молитви','Prayers')+' · '+rows.length)+'</p>'+
    '<div class="prayer-section-list">'+rows.map((s,i)=>'<button type="button" class="result prayer-section-row" data-prayer-section="'+s.id+'"><span class="name">'+escape(s.title)+'</span>'+ico('right')+'</button>').join('')+'</div>'+
    (!rows.length?'<p class="muted">'+escape(tr('Цією мовою розділи недоступні. Виберіть іншу мову.','Sections are unavailable in this language. Choose another language.'))+'</p>':'');
  headerPrint(root,'rule',p);
  root.onclick=event=>{
   const b=event.target.closest('button');if(!b)return;
   if(b.dataset.prayerLanguage){if(selectLanguage(b.dataset.prayerLanguage)){syncCatalogue();renderSections(p,root);ensureTranslit();root.closest('.dialog-body').scrollTop=0;root.querySelector('.prayer-langs [aria-pressed=true]')?.focus({preventScroll:true})}return}
   if(b.dataset.prayerScript){chooseScript(b.dataset.prayerScript,root);return}
   if(b.hasAttribute('data-prayer-script-retry')){ensureTranslit(true);return}
   if(b.dataset.prayerSection)readPrayer(p,b.dataset.prayerSection);
  };
 }
 function openSections(p){
  activeReader=null;open(name(),'<section id="prayerSections" class="prayer-reader"></section>','prayerSections');
  const root=document.querySelector('#prayerSections'),d=root.closest('dialog');activeSections={p,root};
  renderSections(p,root);ensureTranslit();installReaderBack(root,d,back||close);
  root.addEventListener('prayerresume',()=>{const previous=activeReader?.sectionId;activeReader=null;activeSections={p,root};
   if(root.dataset.prayerVersion!==(selectedLettering()?'cu-uk':language)){renderSections(p,root);(root.querySelector('[data-prayer-section="'+previous+'"]')||root.querySelector('[data-prayer-section]'))?.focus({preventScroll:true})}
   ensureTranslit()});
 }
 function headerShare(root,edition,text){
  const head=root.closest('dialog').querySelector('.dialog-head');head.querySelector('[data-prayer-share]')?.remove();
  if(!edition||!text)return;
  const btn=document.createElement('button'),label=tr('Поділитися текстом','Share text');
  btn.type='button';btn.className='icon-button prayer-share';btn.setAttribute('data-prayer-share','');btn.setAttribute('aria-label',label);btn.title=label;btn.innerHTML=ico('share');
  // Reject accidental release after a drag; preserve authentic taps, keyboard,
  // screen-reader activation and the actual share payload.
  let start=null,drag=false;
  btn.addEventListener('pointerdown',e=>{start={x:e.clientX,y:e.clientY};drag=false});
  btn.addEventListener('pointermove',e=>{if(start&&Math.hypot(e.clientX-start.x,e.clientY-start.y)>10)drag=true});
  btn.addEventListener('pointerup',e=>{if(start&&Math.hypot(e.clientX-start.x,e.clientY-start.y)>10)drag=true;start=null});
  btn.addEventListener('pointercancel',()=>{drag=true;start=null});
  btn.onclick=e=>{if(e.detail&&drag){drag=false;return}void share(edition,root,text)};
  head.querySelector('[data-action=close]').before(btn);
 }
 // Follow the visible catalogue and section order, skipping unavailable translations.
 function prayerTurns(p,rows,section){
  const index=rows.indexOf(section),turns={};
  let results;
  for(const step of [-1,1]){
   const row=rows[index+step];
   if(row){turns[step]={p,row};continue}
   results??=searchPrayers(cached,category,language,query,lettering,presentation);
   const at=results.indexOf(p);if(at<0)continue;
   for(let i=at+step;results[i];i+=step){
    const next=results[i],sections=rowsFor(next);
    if(!next.languages[language]||!sections.length)continue;
    turns[step]={p:next,row:sections[step>0?0:sections.length-1]};break;
   }
  }
  return turns;
 }
 function turnButtons(turns){
  const button=(step,text,icon)=>{
   const target=turns[step],label=escape(target?text+' · '+target.row.title:text);
   return '<button type="button" class="icon-button" data-prayer-turn="'+step+'" title="'+label+'" aria-label="'+label+'"'+(target?'':' disabled')+'>'+ico(icon)+'</button>';
  };
  return '<div class="prayer-turns">'+button(-1,tr('Попередня молитва','Previous prayer'),'left')+
   '<button type="button" class="text-button" data-prayer-turn="0">'+tr('До списку','Back to list')+'</button>'+
   button(1,tr('Наступна молитва','Next prayer'),'right')+'</div>';
 }
 function turnPrayer(p,root,target){
  if(!target)return;
  if(target.p===p)readerContent(p,root,target.row.id);
  else{
   // Drop the old list before opening another rule so Back returns to its own sections.
   if(activeReader?.fromList)close();
   if(rowsFor(target.p).length>1)openSections(target.p);else activeSections=null;
   readPrayer(target.p,target.row.id);
   root=activeReader.root;
  }
  root.closest('.dialog-body').scrollTop=0;
  root.querySelector('article h3')?.focus({preventScroll:true});
 }
 function readerContent(p,root,sectionId){
  const original=p.languages[language],variant=selectedLettering()?.byId.get(p.id);
  const script=original&&variant?scriptMeta():null,sourceEdition=script?{...original,title:variant.title,blocks:variant.blocks}:original;
  const whole=presentedPrayer(p.id,script?'cu-uk':language,sourceEdition,presentation,lettering?.sha);
  const rows=rowsFor(p),section=rows.find(r=>r.id===sectionId)||rows[0]||null,edition=prayerSectionView(whole,section);
  if(activeReader?.root===root)activeReader.sectionId=section?.id||null;
  root.dataset.prayerEntry=p.id;
  root.dataset.prayerSection=section?.id||'whole';
  const turns=edition&&section?prayerTurns(p,rows,section):null;
  const shared=edition?prayerShareText(edition,script,language):'',title=visibleTitle(p,language,state.lang,selectedLettering(),presentation);
  root.dataset.prayerScriptView=script?'uk':'original';
  root.innerHTML=langControl()+scriptHost()+
   '<article lang="'+title.language+'" class="prayer-text"><h3 tabindex="-1">'+escape(edition?.title||title.title)+'</h3>'+
   (edition?fontControls()+edition.blocks.map((b,index)=>b.type==='heading'?'<h4 data-prayer-block="'+(b.index??index)+'">'+escape(b.text)+'</h4>':
    '<p data-prayer-block="'+(b.index??index)+'" class="'+(b.type==='rubric'?'prayer-rubric':'prayer-paragraph')+'">'+escape(b.text)+'</p>').join(''):'')+'</article>'+
   (edition?'<p class="prayer-share-status muted" role="status"></p>':
    '<p class="prayer-missing" role="status">'+escape(tr('Перевіреного тексту цією мовою в збірці немає. Виберіть іншу доступну мову.','This collection has no verified text in that language. Choose another available language.'))+' '+escape(tr('Назва подана мовою','Title is shown in')+': '+langName(title.language))+'.</p>'+
    '<div class="prayer-alternatives">'+LANGS.filter(l=>p.languages[l]).map(l=>'<button class="text-button" type="button" data-prayer-language="'+l+'">'+escape(langName(l))+'</button>').join('')+'</div>');
  if(turns)root.insertAdjacentHTML('beforeend',turnButtons(turns));
  headerShare(root,edition,shared);headerPrint(root,'section',p,edition?section:null);applyFont(root);
  root.onclick=e=>{
   const b=e.target.closest('button');if(!b)return;
   if(b.hasAttribute('data-prayer-turn')){
    const step=Number(b.dataset.prayerTurn);
    if(step)turnPrayer(p,root,turns[step]);else (back||close)();
    return;
   }
   if(b.dataset.prayerLanguage){
    if(!selectLanguage(b.dataset.prayerLanguage))return;
    syncCatalogue();
    const row=activeReader?.sectionId,alternatives=rowsFor(p);
    if(row&&alternatives.length&&!alternatives.some(a=>a.id===row)){
     // Different witnesses may not contain this prayer at all. Return to their
     // own catalogue instead of pretending an unrelated prayer is equivalent.
     if(activeReader?.fromList&&back)back();else openSections(p);
     return;
    }
    readerContent(p,root,row);ensureTranslit();
    root.closest('.dialog-body').scrollTop=0;
    root.querySelector('.prayer-langs [aria-pressed=true]')?.focus({preventScroll:true});
   }else if(b.dataset.prayerScript){chooseScript(b.dataset.prayerScript,root);
   }else if(b.hasAttribute('data-prayer-script-retry'))ensureTranslit(true);
   else if(b.dataset.prayerFont){
    font=FONTS[Math.max(0,Math.min(FONTS.length-1,FONTS.indexOf(font)+Number(b.dataset.prayerFont)))];
    keepFont(font);applyFont(root);
   }
  };
 }
 async function share(edition,root,text){
  const status=root.querySelector('.prayer-share-status');
  if(navigator.share)try{await navigator.share({title:edition.title,text});return}catch(e){if(e?.name==='AbortError')return}
  if(!root.isConnected||!status?.isConnected)return;
  try{await navigator.clipboard.writeText(text);if(status.isConnected)status.textContent=tr('Текст скопійовано.','Text copied.');return}catch{}
  if(!status.isConnected)return;
  const ta=document.createElement('textarea');ta.readOnly=true;ta.value=text;ta.setAttribute('aria-label',tr('Текст молитви для копіювання','Prayer text to copy'));ta.className='prayer-copy';
  status.replaceChildren(ta);ta.focus();ta.select();
 }
 // Keep edge swipes for Back and use horizontal swipes within the page for turning.
 let watchedDialog;
 function installReaderBack(root,d,navigateBack){
  if(watchedDialog!==d){
   watchedDialog=d;
   d.addEventListener('keydown',e=>{
    if(!activeReader?.root.isConnected||e.defaultPrevented||e.altKey||e.metaKey||e.ctrlKey||e.shiftKey||e.target.closest('input,select,textarea,[contenteditable]')||window.getSelection()?.toString().trim())return;
    const step=e.key==='ArrowLeft'?-1:e.key==='ArrowRight'?1:0;
    if(step){e.preventDefault();activeReader.root.querySelector('[data-prayer-turn="'+step+'"]')?.click()}
   });
   d.addEventListener('close',()=>{
    if(d.open)return;
    const p=activeReader?.p||activeSections?.p;activeReader=null;activeSections=null;
    if(p&&catalogueRoot?.isConnected)(catalogueRoot.querySelector('[data-prayer-id="'+p.id+'"]')||catalogueRoot.querySelector('[data-prayer-search]'))?.focus({preventScroll:true});
   });
  }
  let start=null;
  root.addEventListener('touchstart',event=>{
   start=null;
   if(event.touches.length!==1||event.target.closest?.('button,a,input,textarea,summary,[contenteditable]')||window.getSelection()?.toString().trim())return;
   const t=event.touches[0],r=d.getBoundingClientRect(),edge=r.right-t.clientX<=32?-1:t.clientX-r.left<=32?1:0;
   start={x:t.clientX,y:t.clientY,t:performance.now(),edge};
  },{passive:true});
  root.addEventListener('touchmove',event=>{
   if(!start)return;
   const t=event.touches[0];
   if(event.touches.length!==1||Math.abs(t.clientY-start.y)>Math.max(12,Math.abs(t.clientX-start.x)*.75))start=null;
  },{passive:true});
  root.addEventListener('touchcancel',()=>{start=null},{passive:true});
  root.addEventListener('touchend',event=>{
   const a=start;start=null;if(!a||event.touches.length||event.changedTouches.length!==1||!root.isConnected||!d.open)return;
   const t=event.changedTouches[0],dx=t.clientX-a.x,dy=t.clientY-a.y;
   if(Math.abs(dx)<72||Math.abs(dx)<=Math.abs(dy)*1.6||performance.now()-a.t>=1000||window.getSelection()?.toString().trim())return;
   if(a.edge*dx>0||root!==activeReader?.root&&dx>0)navigateBack?.();
   else root.querySelector('[data-prayer-turn="'+(dx<0?1:-1)+'"]')?.click();
  },{passive:true});
 }
 function openPrayer(p){
  const rows=rowsFor(p);if(rows.length>1)openSections(p);else{activeSections=null;readPrayer(p,rows[0]?.id||null)}
 }
 function readPrayer(p,sectionId){
  const fromList=Boolean(activeSections?.p===p&&activeSections.root.isConnected);
  open(name(),'<section id="prayerReader" class="prayer-reader"></section>','prayerText');
  const root=document.querySelector('#prayerReader'),d=root.closest('dialog');
  activeReader={p,root,sectionId,fromList};readerContent(p,root,sectionId);ensureTranslit();installReaderBack(root,d,back||close);
 }
 async function mount(root){
  if(!root)return;
  catalogueRoot=root;cataloguePrint(root);
  // Default to the interface language only on first use, then independently.
  if(!language){language=currentLang(state.lang);keepLang(language)}
  root.innerHTML='<h1>'+escape(name())+'</h1><p class="muted" role="status">'+escape(tr('Завантаження молитовника…','Loading prayer book…'))+'</p>';
  try{const book=await loadPrayerbook();presentation=await loadPresentation(book);
   // On a missing/corrupt index keep the genuine text usable; explicitly label the fallback.
   sectionIndex=await loadSections(book,presentation).catch(()=>null);
   if(sectionIndex&&translitCache){lettering=translitCache;scriptStatus='ready'}
   display(book,root)}catch{
   if(!root.isConnected)return;
   root.innerHTML='<h1>'+escape(name())+'</h1><p class="muted" role="status">'+escape(tr('Молитовник недоступний у цьому офлайн-виданні.','The prayer book is unavailable in this offline edition.'))+'</p>'+
   '<button type="button" class="text-button" data-prayer-retry>'+escape(tr('Спробувати ще раз','Try again'))+'</button>';
   root.querySelector('[data-prayer-retry]').onclick=()=>mount(root);
  }
 }
 return {mount,deactivate:()=>cataloguePrint(null)};
}
