// The reader uses only explicitly attested editions of Orthodox prayers.
// The chosen text language is independent of the calendar's interface language.
const LANGS=['uk','cu','en'];
const escape=value=>String(value??'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
const id=v=>typeof v==='string'&&/^[a-z0-9][a-z0-9_-]{0,79}$/.test(v);
const content=v=>typeof v==='string'&&v.trim().length>0;
function secureSource(value){try{const u=new URL(value);return u.protocol==='https:'&&!!u.hostname&&!u.username&&!u.password&&(!u.port||u.port==='443')}catch{return false}}
const PREF='upckp_prayer_language',FONT_PREF='upckp_prayer_font',FONTS=[16,18,20,22,24,28,32];
let cached,loading;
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
async function loadPrayerbook(){
 if(cached)return cached;
 if(!loading)loading=fetch('./data/prayerbook.json').then(r=>{
  if(!r.ok)throw Error('Prayerbook unavailable');return r.json();
 }).then(validatePrayerbook).then(data=>cached=data).finally(()=>loading=null);
 return loading;
}
function currentLang(fallback){
 try{const lang=JSON.parse(localStorage.getItem(PREF));if(LANGS.includes(lang))return lang}catch{}
 return LANGS.includes(fallback)?fallback:'uk';
}
function keepLang(lang){try{localStorage.setItem(PREF,JSON.stringify(lang))}catch{}}
function currentFont(){try{const n=JSON.parse(localStorage.getItem(FONT_PREF));if(FONTS.includes(n))return n}catch{}return 18}
function keepFont(n){try{localStorage.setItem(FONT_PREF,JSON.stringify(n))}catch{}}

function folded(text){
 return String(text??'').normalize('NFKD').toLowerCase().replace(/\p{M}+/gu,'')
  .replace(/['’ʼ‘]/g,'').replace(/[^\p{L}\p{N}]+/gu,' ').trim();
}
export function visibleTitle(prayer,language,interfaceLanguage){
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
export function searchPrayers(data,category,language,query){
 const words=folded(query).split(' ').filter(Boolean);
 return data.prayers.filter(p=>{
  if(category!=='all'&&p.category!==category)return false;
  if(!words.length)return true;
  // Search all attested titles and the chosen language's body, never an
  // invisible alternative translation.
  const haystack=searchText(p,language);
  return words.every(w=>haystack.includes(w));
 });
}
export function prayerShareText(edition){
 const s=edition.source,citation=[s.author,s.title,s.edition,s.locator,s.url,s.rights,s.license,s.method].filter(content).join('\n');
 return [edition.title,...(s.shareable===true?edition.blocks.map(b=>b.text):[]),citation].join('\n\n');
}

export function createPrayerbook({state,tr,open,ico}){
 let language,font=currentFont(),category='all',query='',catalogueRoot,groupScroll=0;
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
 const localizedCategory=c=>state.lang==='en'?c.en:c.uk;
 function display(data,root){
  if(!root.isConnected)return;
  if(!data.categories.some(c=>c.id===category))category='all';
  root.innerHTML='<h1>'+escape(name())+'</h1>'+langControl()+
   '<label class="prayer-search-label"><span>'+escape(tr('Пошук молитов','Search prayers'))+'</span><span class="search-field">'+ico('search')+
   '<input type="search" maxlength="256" data-prayer-search value="'+escape(query)+'" placeholder="'+escape(tr('Назва або слова молитви','Title or words of a prayer'))+'"></span></label>'+
   '<div class="prayer-category-name"></div><p class="prayer-count muted" role="status"></p><div class="prayer-results"></div>'+
   '<button type="button" class="result prayer-sources" data-action="sourceRegister"><span class="name">'+escape(tr('Джерела та ліцензії','Sources and licences'))+'</span>'+ico('right')+'</button>';
  const filter=()=>results(data,root);
  root.oninput=e=>{if(e.target.matches('[data-prayer-search]')){query=e.target.value;filter()}};
  root.onclick=e=>{
   const b=e.target.closest('button');if(!b)return;
   if(b.dataset.prayerLanguage){if(selectLanguage(b.dataset.prayerLanguage)){updateLanguage(root);filter()}return}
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
  filter();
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
  const rows=searchPrayers(data,category,language,query),available=rows.filter(p=>p.languages[language]).length;
  groupTitle.innerHTML=category==='all'?'':'<button class="text-button" type="button" data-prayer-groups>'+ico('left')+' '+escape(tr('Усі розділи','All categories'))+'</button><h2>'+escape(localizedCategory(data.categories.find(c=>c.id===category)))+'</h2>';
  status.textContent=tr('Доступно вибраною мовою','Available in selected language')+' · '+available+'/'+rows.length;
  root.querySelector('.prayer-results').innerHTML=rows.length?rows.map(p=>{
   const title=visibleTitle(p,language,state.lang);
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
 function sourceDetails(source){
  const citation=[source.author,source.title,source.edition,source.locator].filter(content).join('\n');
  const rights=[source.rights,source.license,source.method].filter(content).join('\n\n');
  return '<section class="prayer-edition"><h4>'+escape(tr('Джерело й видання','Source and edition'))+'</h4>'+
   '<p class="prayer-source-citation">'+escape(citation)+'</p>'+
   '<details class="prayer-source-details"><summary>'+escape(tr('Права й походження тексту','Rights and text provenance'))+'</summary>'+
   '<p class="prayer-source-rights">'+escape(rights)+'</p>'+
   (secureSource(source.url)?'<a href="'+escape(source.url)+'" target="_blank" rel="noopener noreferrer">'+escape(tr('Відкрити джерело','Open source'))+'</a>':'')+'</details></section>';
 }
 function readerContent(p,root){
  const edition=p.languages[language],title=visibleTitle(p,language,state.lang);
  root.innerHTML=langControl()+
   '<article lang="'+title.language+'" class="prayer-text"><h3 tabindex="-1">'+escape(title.title)+'</h3>'+
   (edition?fontControls()+edition.blocks.map(b=>b.type==='heading'?'<h4>'+escape(b.text)+'</h4>':
    '<p class="'+(b.type==='rubric'?'prayer-rubric':'prayer-paragraph')+'">'+escape(b.text)+'</p>').join(''):'')+'</article>'+
   (edition?sourceDetails(edition.source)+
    '<button type="button" class="text-button" data-prayer-share>'+ico('share')+' '+escape(edition.source.shareable===true?tr('Поділитися текстом','Share text'):tr('Поділитися назвою і джерелом','Share title and source'))+'</button><p class="prayer-share-status muted" role="status"></p>':
    '<p class="prayer-missing" role="status">'+escape(tr('Перевіреного тексту цією мовою в збірці немає. Виберіть іншу доступну мову.','This collection has no verified text in that language. Choose another available language.'))+' '+escape(tr('Назва подана мовою','Title is shown in')+': '+langName(title.language))+'.</p>'+
    '<div class="prayer-alternatives">'+LANGS.filter(l=>p.languages[l]).map(l=>'<button class="text-button" type="button" data-prayer-language="'+l+'">'+escape(langName(l))+'</button>').join('')+'</div>');
  applyFont(root);
  root.onclick=e=>{
   const b=e.target.closest('button');if(!b)return;
   if(b.dataset.prayerLanguage){
    if(!selectLanguage(b.dataset.prayerLanguage))return;
    // Rebuild both views only after explicit selection. No hidden fallback.
    if(catalogueRoot?.isConnected){updateLanguage(catalogueRoot);results(cached,catalogueRoot)}
    readerContent(p,root);
    root.closest('.dialog-body').scrollTop=0;
    root.querySelector('.prayer-langs [aria-pressed=true]')?.focus({preventScroll:true});
   }else if(b.dataset.prayerFont){
    font=FONTS[Math.max(0,Math.min(FONTS.length-1,FONTS.indexOf(font)+Number(b.dataset.prayerFont)))];
    keepFont(font);applyFont(root);
   }else if(b.hasAttribute('data-prayer-share')&&edition)void share(edition,root);
  };
 }
 async function share(edition,root){
  const text=prayerShareText(edition),status=root.querySelector('.prayer-share-status');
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
  readerContent(p,root);
  d.addEventListener('close',()=>{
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
