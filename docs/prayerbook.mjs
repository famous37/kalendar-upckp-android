// The reader uses only explicitly attested editions of Orthodox prayers.
// The chosen text language is independent of the calendar's interface language.
const LANGS=['uk','cu','en'];
const escape=value=>String(value??'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
const id=v=>typeof v==='string'&&/^[a-z0-9][a-z0-9_-]{0,79}$/.test(v);
const content=v=>typeof v==='string'&&v.trim().length>0;
function secureSource(value){try{const u=new URL(value);return u.protocol==='https:'&&!!u.hostname&&!u.username&&!u.password&&(!u.port||u.port==='443')}catch{return false}}
const PREF='upckp_prayer_language',FONT_PREF='upckp_prayer_font',SCRIPT_PREF='upckp_prayer_cu_uk_letters',FONTS=[16,18,20,22,24,28,32];
let cached,loading,sourceSha,translitCache,translitLoading;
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
  try{sourceSha=[...new Uint8Array(await crypto.subtle.digest('SHA-256',bytes))].map(x=>x.toString(16).padStart(2,'0')).join('')}catch{sourceSha=null}
  return data;
 }).then(data=>cached=data).finally(()=>loading=null);
 return loading;
}
async function loadTransliteration(book){
 if(translitCache)return translitCache;
 if(!translitLoading)translitLoading=fetch('./data/prayerbook-translit-uk.json').then(r=>{
  if(!r.ok)throw Error('Prayer lettering unavailable');return r.json();
 }).then(data=>validatePrayerbookTransliteration(data,book,sourceSha)).then(data=>translitCache={
  data,byId:new Map(data.prayers.map(p=>[p.id,p]))
 }).finally(()=>translitLoading=null);
 return translitLoading;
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
export function visibleTitle(prayer,language,interfaceLanguage,lettering=null){
 if(language==='cu'&&prayer.languages.cu&&lettering?.byId.has(prayer.id))return {title:lettering.byId.get(prayer.id).title,language:'cu',available:true};
 for(const l of [language,interfaceLanguage,...LANGS]){
  const text=prayer.languages[l];
  if(text)return {title:text.title,language:l,available:l===language};
 }
 return null;
}
const indexes=new WeakMap();
function searchText(p,language){
 let versions=indexes.get(p);
 if(!versions){versions=new Map();indexes.set(p,versions)}
 if(!versions.has(language)){
  const local=p.languages[language];
  versions.set(language,folded(Object.values(p.languages).map(t=>t.title).concat(local?.blocks.map(b=>b.text)||[]).join(' ')));
 }
 return versions.get(language);
}
const translitIndexes=new WeakMap();
function translitText(variant){
 if(!variant)return '';
 if(!translitIndexes.has(variant))translitIndexes.set(variant,folded([variant.title,...variant.blocks.map(b=>b.text)].join(' ')));
 return translitIndexes.get(variant);
}
export function searchPrayers(data,category,language,query,lettering=null){
 const words=folded(query).split(' ').filter(Boolean);
 return data.prayers.filter(p=>{
  if(category!=='all'&&p.category!==category)return false;
  if(!words.length)return true;
  // Search all attested titles and the chosen language's body, never an
  // invisible alternative translation.
  const haystack=searchText(p,language);
  const alternative=language==='cu'?translitText(lettering?.byId.get(p.id)):'';
  return words.every(w=>haystack.includes(w)||alternative.includes(w));
 });
}
export function prayerShareText(edition,script=null){
 const s=edition.source,citation=[s.author,s.title,s.edition,s.locator,s.url,s.rights,s.license,s.method].filter(content).join('\n');
 return [edition.title,...(script?[script.label]:[]),...(s.shareable===true?edition.blocks.map(b=>b.text):[]),...(script?[script.method+'\n'+script.rights]:[]),citation].join('\n\n');
}

export function createPrayerbook({state,tr,open,ico}){
 let language,font=currentFont(),category='all',query='',catalogueRoot,groupScroll=0;
 let ukrainianLetters=currentScript(),lettering=null,scriptStatus='idle',activeReader=null;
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
  return {label:scriptLabel(),method:lettering.data.method[state.lang],rights:lettering.data.rights[state.lang]};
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
 function display(data,root){
  if(!root.isConnected)return;
  if(!data.categories.some(c=>c.id===category))category='all';
  root.innerHTML='<h1>'+escape(name())+'</h1>'+langControl()+scriptHost()+
   '<label class="prayer-search-label"><span>'+escape(tr('Пошук молитов','Search prayers'))+'</span><span class="search-field">'+ico('search')+
   '<input type="search" maxlength="256" data-prayer-search value="'+escape(query)+'" placeholder="'+escape(tr('Назва або слова молитви','Title or words of a prayer'))+'"></span></label>'+
   '<div class="prayer-category-name"></div><p class="prayer-count muted" role="status"></p><div class="prayer-results"></div>'+
   '<button type="button" class="result prayer-sources" data-action="sourceRegister"><span class="name">'+escape(tr('Джерела та ліцензії','Sources and licences'))+'</span>'+ico('right')+'</button>';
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
    if(p)readPrayer(p);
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
     '<small>'+escape(tr('Доступно вибраною мовою','Available in selected language'))+' · '+available+'/'+rows.length+'</small></span>'+ico('right')+'</button>';
   }).join('');
   return;
  }
  const rows=searchPrayers(data,category,language,query,lettering),available=rows.filter(p=>p.languages[language]).length;
  groupTitle.innerHTML=category==='all'?'':'<button class="text-button" type="button" data-prayer-groups>'+ico('left')+' '+escape(tr('Усі розділи','All categories'))+'</button><h2>'+escape(localizedCategory(data.categories.find(c=>c.id===category)))+'</h2>';
  status.textContent=tr('Доступно вибраною мовою','Available in selected language')+' · '+available+'/'+rows.length;
  root.querySelector('.prayer-results').innerHTML=rows.length?rows.map(p=>{
   const title=visibleTitle(p,language,state.lang,selectedLettering());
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
 function sourceDetails(source,script){
  const citation=[source.author,source.title,source.edition,source.locator].filter(content).join('\n');
  const rights=[source.rights,source.license,source.method,...(script?[script.method,script.rights]:[])].filter(content).join('\n\n');
  return '<section class="prayer-edition"><h4>'+escape(tr('Джерело й видання','Source and edition'))+'</h4>'+
   (script?'<p class="prayer-script-note">'+escape(script.label)+'</p>':'')+
   '<p class="prayer-source-citation">'+escape(citation)+'</p>'+
   '<details class="prayer-source-details"><summary>'+escape(tr('Права й походження тексту','Rights and text provenance'))+'</summary>'+
   '<p class="prayer-source-rights">'+escape(rights)+'</p>'+
   (secureSource(source.url)?'<a href="'+escape(source.url)+'" target="_blank" rel="noopener noreferrer">'+escape(tr('Відкрити джерело','Open source'))+'</a>':'')+'</details></section>';
 }
 // Keep the paragraph at the top of the scroll viewport when a saved
 // script choice becomes available, or an explicit script switch is made.
 function refreshReader(p,root,preserve){
  const scroller=root.closest('.dialog-body'),viewport=scroller.getBoundingClientRect(),oldScroll=scroller.scrollTop;
  const anchor=preserve&&oldScroll>0?[...root.querySelectorAll('[data-prayer-block]')].find(b=>{const r=b.getBoundingClientRect();return r.bottom>viewport.top+1&&r.top<viewport.bottom}):null;
  const index=anchor?.dataset.prayerBlock,offset=anchor?anchor.getBoundingClientRect().top-viewport.top:0,sourceOpen=root.querySelector('.prayer-source-details')?.open;
  readerContent(p,root);
  if(sourceOpen&&root.querySelector('.prayer-source-details'))root.querySelector('.prayer-source-details').open=true;
  const target=index!==undefined?root.querySelector('[data-prayer-block="'+index+'"]'):null;
  if(target)scroller.scrollTop+=target.getBoundingClientRect().top-viewport.top-offset;
  else if(preserve)scroller.scrollTop=oldScroll;
 }
 function readerContent(p,root){
  const original=p.languages[language],variant=selectedLettering()?.byId.get(p.id);
  const script=original&&variant?scriptMeta():null,edition=script?{...original,title:variant.title,blocks:variant.blocks}:original;
  const title=visibleTitle(p,language,state.lang,selectedLettering());
  root.dataset.prayerScriptView=script?'uk':'original';
  root.innerHTML=langControl()+scriptHost()+
   '<article lang="'+title.language+'" class="prayer-text"><h3 tabindex="-1">'+escape(title.title)+'</h3>'+
   (edition?fontControls()+edition.blocks.map((b,index)=>b.type==='heading'?'<h4 data-prayer-block="'+index+'">'+escape(b.text)+'</h4>':
    '<p data-prayer-block="'+index+'" class="'+(b.type==='rubric'?'prayer-rubric':'prayer-paragraph')+'">'+escape(b.text)+'</p>').join(''):'')+'</article>'+
   (edition?sourceDetails(edition.source,script)+
    '<button type="button" class="text-button" data-prayer-share>'+ico('share')+' '+escape(edition.source.shareable===true?tr('Поділитися текстом','Share text'):tr('Поділитися назвою і джерелом','Share title and source'))+'</button><p class="prayer-share-status muted" role="status"></p>':
    '<p class="prayer-missing" role="status">'+escape(tr('Перевіреного тексту цією мовою в збірці немає. Виберіть іншу доступну мову.','This collection has no verified text in that language. Choose another available language.'))+' '+escape(tr('Назва подана мовою','Title is shown in')+': '+langName(title.language))+'.</p>'+
    '<div class="prayer-alternatives">'+LANGS.filter(l=>p.languages[l]).map(l=>'<button class="text-button" type="button" data-prayer-language="'+l+'">'+escape(langName(l))+'</button>').join('')+'</div>');
  applyFont(root);
  root.onclick=e=>{
   const b=e.target.closest('button');if(!b)return;
   if(b.dataset.prayerLanguage){
    if(!selectLanguage(b.dataset.prayerLanguage))return;
    // Rebuild both views only after explicit selection. No hidden fallback.
    if(catalogueRoot?.isConnected){updateLanguage(catalogueRoot);updateScript(catalogueRoot);results(cached,catalogueRoot)}
    readerContent(p,root);ensureTranslit();
    root.closest('.dialog-body').scrollTop=0;
    root.querySelector('.prayer-langs [aria-pressed=true]')?.focus({preventScroll:true});
   }else if(b.dataset.prayerScript){chooseScript(b.dataset.prayerScript,root);
   }else if(b.hasAttribute('data-prayer-script-retry'))ensureTranslit(true);
   else if(b.dataset.prayerFont){
    font=FONTS[Math.max(0,Math.min(FONTS.length-1,FONTS.indexOf(font)+Number(b.dataset.prayerFont)))];
    keepFont(font);applyFont(root);
   }else if(b.hasAttribute('data-prayer-share')&&edition)void share(edition,root,script);
  };
 }
 async function share(edition,root,script){
  const text=prayerShareText(edition,script),status=root.querySelector('.prayer-share-status');
  if(navigator.share)try{await navigator.share({title:edition.title,text});return}catch(e){if(e?.name==='AbortError')return}
  if(!root.isConnected||!status?.isConnected)return;
  try{await navigator.clipboard.writeText(text);if(status.isConnected)status.textContent=tr('Текст скопійовано.','Text copied.');return}catch{}
  if(!status.isConnected)return;
  const ta=document.createElement('textarea');ta.readOnly=true;ta.value=text;ta.setAttribute('aria-label',tr('Текст молитви для копіювання','Prayer text to copy'));ta.className='prayer-copy';
  status.replaceChildren(ta);ta.focus();ta.select();
 }
 function readPrayer(p){
  open(name(),'<section id="prayerReader" class="prayer-reader"></section>','reader');
  const root=document.querySelector('#prayerReader'),d=root.closest('dialog');
  activeReader={p,root};readerContent(p,root);ensureTranslit();
  d.addEventListener('close',()=>{
   if(activeReader?.root===root)activeReader=null;
   if(!d.open&&catalogueRoot?.isConnected)(catalogueRoot.querySelector('[data-prayer-id="'+p.id+'"]')||catalogueRoot.querySelector('[data-prayer-search]'))?.focus({preventScroll:true});
  },{once:true});
 }
 async function mount(root){
  if(!root)return;
  catalogueRoot=root;
  // Default to the interface language only on first use, then independently.
  if(!language){language=currentLang(state.lang);keepLang(language)}
  root.innerHTML='<h1>'+escape(name())+'</h1><p class="muted" role="status">'+escape(tr('Завантаження молитовника…','Loading prayer book…'))+'</p>';
  try{display(await loadPrayerbook(),root)}catch{
   if(!root.isConnected)return;
   root.innerHTML='<h1>'+escape(name())+'</h1><p class="muted" role="status">'+escape(tr('Молитовник недоступний у цьому офлайн-виданні.','The prayer book is unavailable in this offline edition.'))+'</p>'+
   '<button type="button" class="text-button" data-prayer-retry>'+escape(tr('Спробувати ще раз','Try again'))+'</button>';
   root.querySelector('[data-prayer-retry]').onclick=()=>mount(root);
  }
 }
 return {mount};
}
