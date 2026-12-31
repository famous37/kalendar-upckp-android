// Offline source index shared with Android. References document provenance;
// they do not grant a blanket licence over source texts.
export const sourceTitle=(lang)=>lang==='en'?'Sources and licences':'Джерела та ліцензії';
export const aboutText={
 uk:{
  summary:'Православний календар на основі місяцеслова Української Православної Церкви Київського Патріярхату українською й англійською мовами.',
  features:'Свята, житія святих, богослужбові читання, пости, уставні настанови, історичні ікони, пошук, нагадування, календарі для друку та тримовний православний молитовник. Основні календарні матеріяли доступні без мережі; обсяг текстів залежить від установленого офлайн-видання.',
  traditions:'Юліянський і новоюліянський стилі використовують традиційну православну пасхалію; григоріянський — пасхалію Фінляндської Православної Церкви. Читання й пісні приписи на 2027 рік звірено з фінляндськими джерелами; для інших років подано розрахункові дані. Місяцеслов УПЦ КП збережено в усіх стилях; календар не замінює місцевого уставу.',
  dedication:'Присвячено пам’яті Святійшого Патріярха Філарета, який до останніх днів свого життя дотримувався юліянського календаря.',
  credit:'Розробник: Василь Шлемко',
 },
 en:{
  summary:'An Orthodox calendar in Ukrainian and English based on the menologion of the Ukrainian Orthodox Church of the Kyiv Patriarchate.',
  features:'Feasts, lives of the saints, liturgical readings, fasting, rubrics, historical icons, search, reminders, printable calendars and a trilingual Orthodox prayer book. Core calendar materials are available without a connection; text coverage depends on the installed offline edition.',
  traditions:'The Julian and Revised Julian systems use the traditional Orthodox Paschalion; the Gregorian system uses that of the Orthodox Church of Finland. Readings and fasting prescriptions for 2027 were checked against Finnish sources; other years use calculated data. The UOC-KP menologion is retained in all systems; the calendar does not replace local rubrics.',
  dedication:'Dedicated to the memory of His Holiness Patriarch Filaret, who remained faithful to the Julian calendar until the final days of his life.',
  credit:'Developer: Vasyl Shlemko',
 }
};
const text=(row,field,lang)=>{
 const value=row?.[field]?.[lang];
 if(typeof value!=='string'||!value.trim())throw Error('Invalid source field: '+field);
 return value;
};
const https=url=>{
 if(typeof url!=='string')throw Error('Missing source URL');
 const link=new URL(url);
 if(link.protocol!=='https:'||!link.hostname||link.username||link.password||link.port)throw Error('Invalid source URL');
 return url;
};
export function validateSourceRegister(data){
 if(data?.version!==1||!Array.isArray(data.groups)||!data.groups.length||
    !Array.isArray(data.lifeStages)||!data.lifeStages.length||
    !Array.isArray(data.printArt)||!data.printArt.length)throw Error('Missing source register');
 const link=row=>{for(const l of ['uk','en'])text(row,'label',l);https(row.url)};
 const ids=new Set();
 for(const l of ['uk','en'])text(data,'notice',l);
 for(const row of data.groups){
  if(typeof row.id!=='string'||ids.has(row.id)||!Array.isArray(row.links))throw Error('Invalid source group');
  ids.add(row.id);
  for(const l of ['uk','en']){text(row,'title',l);text(row,'text',l)}
  row.links.forEach(link);
 }
 for(const id of ['calendar','finnish','fasting','lives','scripture','patristic-daily-thoughts','prayerbook'])if(!ids.has(id))throw Error('Incomplete source groups');
 data.lifeStages.forEach(link);
 const subjects=new Set();
 for(const row of data.printArt){
  if(!/^[a-z_]+$/.test(row.id)||subjects.has(row.id)||!Array.isArray(row.entries)||!row.entries.length)throw Error('Invalid print attribution');
  subjects.add(row.id);
  for(const l of ['uk','en'])text(row,'title',l);
  for(const entry of row.entries){
   https(entry.url);if(entry.licenseUrl)https(entry.licenseUrl);
   if(typeof entry.artist!=='string'||!entry.artist.trim()||typeof entry.license!=='string'||!entry.license.trim())throw Error('Incomplete attribution');
   for(const l of ['uk','en'])text(entry,'changes',l);
  }
 }
 return data;
}
let register;
export async function loadSourceRegister(){
 // Keep a successfully validated snapshot, but retry a failed load later.
 if(register)return register;
 const response=await fetch('./data/source-register.json');
 if(!response.ok)throw Error('Source register unavailable');
 register=validateSourceRegister(await response.json());
 return register;
}
const escape=value=>String(value??'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
const link=(label,url)=>'<a rel="noopener noreferrer" target="_blank" href="'+escape(https(url))+'">'+escape(label)+'</a>';
const button=(action,label)=>'<button class="result" type="button" data-action="'+escape(action)+'"><span class="name">'+escape(label)+'</span></button>';
const t=(lang,uk,en)=>lang==='en'?en:uk;
export function aboutHtml(lang,version){
 const a=aboutText[lang];
 return '<div class="rubrics"><p class="muted">'+escape(t(lang,'Версія ','Version ')+version)+'</p><p>'+escape(a.summary)+'</p>'+
 '<h3>'+t(lang,'Можливості','Features')+'</h3><p>'+escape(a.features)+'</p>'+
 '<h3>'+t(lang,'Календарні стилі','Calendar systems')+'</h3><p>'+escape(a.traditions)+'</p>'+
 '<h3>'+t(lang,'Присвята','Dedication')+'</h3><p>'+escape(a.dedication)+'</p><p class="muted">'+escape(a.credit)+'</p>'+
 button('sourceRegister',sourceTitle(lang))+button('article',t(lang,'Церковні календарі','Church calendars'))+
 '<p><a href="./privacy-calendar.html#'+lang+'">'+t(lang,'Політика конфіденційности','Privacy policy')+'</a></p></div>';
}
const links=(rows,lang)=>rows.map(row=>'<p>'+link(text(row,'label',lang),row.url)+'</p>').join('');
export const notices={
 font:{title:{uk:'Noto Serif · The Noto Project Authors',en:'Noto Serif · The Noto Project Authors'}, licence:'SIL Open Font License 1.1',path:'./data/fonts/LICENSE.txt'},
 qr:{title:{uk:'QR Code generator · Project Nayuki',en:'QR Code generator · Project Nayuki'},licence:'MIT License',path:'./qr-license.txt'},
 prayerbook:{title:{uk:'Джерела й права молитовника',en:'Prayer book sources and rights'},path:'./data/prayerbook-rights.md'},
 patristic:{title:{uk:'Джерела та права цитат',en:'Quotation sources and rights'},path:'./data/daily-thoughts-rights.md'},
 print:{title:{uk:'Ориґінальний реєстр з контрольними сумами',en:'Original register with verification hashes'},path:'./data/print-art-attribution.md'},
 pdfmake:{title:{uk:'pdfmake · правовий текст',en:'pdfmake · licence notice'},path:'./pdfmake-LICENSE.txt'},
 pdfkit:{title:{uk:'PDFKit · правовий текст',en:'PDFKit · licence notice'},path:'./pdfkit-LICENSE.txt'},
 pdfjs:{title:{uk:'PDF.js · правовий текст',en:'PDF.js · licence notice'},path:'./pdfjs-LICENSE.txt'}
};
const moreSources=(id,lang)=>{
 const actions={
  calendar:['sourceCalendarArticle','Джерела та видання статті про календарі','Sources and edition of the calendar article'],
  scripture:['sourceCommentaries','Джерела святоотцівських тлумачень','Patristic commentary sources'],
  lives:['sourceHistory','Джерела церковної історії та житій','Church history and profile sources'],
  prayerbook:['sourcePrayerEntries','Джерела окремих молитов','Sources for individual prayers']
 };
 const spec=actions[id];return spec?button(spec[0],t(lang,spec[1],spec[2])):'';
};
export function sourcesHtml(data,lang){
 validateSourceRegister(data);
 const groups=data.groups.map(row=>'<details class="rubric-guidance"><summary>'+escape(text(row,'title',lang))+'</summary>'+
 '<p>'+escape(text(row,'text',lang))+'</p>'+links(row.links,lang)+moreSources(row.id,lang)+(row.id==='lives'?
 button('sourceLifeStages',t(lang,'Поетапні джерельні реєстри','Stage-by-stage source registers')+' · '+data.lifeStages.length):row.id==='patristic-daily-thoughts'?button('sourceNotice:patristic',notices.patristic.title[lang]):row.id==='prayerbook'?button('sourceNotice:prayerbook',notices.prayerbook.title[lang]):'')+'</details>').join('');
 return '<article class="rubrics"><p>'+escape(text(data,'notice',lang))+'</p>'+groups+
 '<h3>'+t(lang,'Іконографія й репродукції','Iconography and reproductions')+'</h3>'+
 '<p>'+t(lang,'Авторство, джерело, ліцензію та зміни подано для кожного зображення окремо. Списки екранних і друкованих репродукцій різняться.',
 'Attribution, source, licence and adaptations are recorded for each image. The screen and print reproduction catalogues are distinct.')+'</p>'+
 button('sourceScreenArt',t(lang,'Ікони на екрані','Screen artwork'))+
 button('sourcePrintArt',t(lang,'Репродукції для друку','Print artwork')+' · '+data.printArt.length)+
 '<h3>'+t(lang,'Шрифти й програмні компоненти','Fonts and software components')+'</h3>'+
 Object.entries(notices).filter(([id])=>id!=='print'&&id!=='patristic'&&id!=='prayerbook').map(([id,spec])=>button('sourceNotice:'+id,spec.title[lang]+(spec.licence?' · '+spec.licence:''))).join('')+'</article>';
}
export function stagesHtml(data,lang){return '<article class="rubrics">'+links(data.lifeStages,lang)+'</article>'}
export function artworkCreditsHtml(credits,lang,titleEn,artistEn){
 const title=w=>lang==='en'?titleEn(w):w.title;
 const artist=w=>lang==='en'?artistEn(w):w.artist;
 const collator=new Intl.Collator(lang==='en'?'en-GB':'uk-UA');
 if(!Array.isArray(credits)||!credits.length)throw Error('Artwork catalogue unavailable');
 return '<article class="rubrics">'+[...credits].sort((a,b)=>collator.compare(title(a),title(b))).map(w=>{
  const changes=lang==='en'?w.changes_en:w.changes;
  return '<details class="rubric-guidance"><summary>'+escape(title(w))+'</summary>'+
  '<p>'+escape(artist(w)+' · '+w.license)+'</p>'+
  (changes?'<p>'+escape(changes)+'</p>':'')+'<p>'+link(t(lang,'Джерело','Source'),w.source)+
  (w.licenseUrl?' · '+link(t(lang,'Ліцензія','Licence'),w.licenseUrl):'')+'</p></details>';
 }).join('')+'</article>';
}
export function printCreditsHtml(data,lang){
 return '<article class="rubrics">'+button('sourceNotice:print',notices.print.title[lang])+
 data.printArt.map(row=>'<details class="rubric-guidance"><summary>'+escape(text(row,'title',lang))+'</summary>'+
 row.entries.map(item=>'<p>'+escape((lang==='en'&&item.artist==='Не зазначено в метаданих'?'Not specified in source metadata':item.artist)+' · '+item.license)+'</p>'+
 '<p>'+escape(text(item,'changes',lang))+'</p><p>'+link(t(lang,'Джерело','Source'),item.url)+
 (item.licenseUrl?' · '+link(t(lang,'Ліцензія','Licence'),item.licenseUrl):'')+'</p>').join('')+'</details>').join('')+'</article>';
}

// Keep file-specific rights accessible if older or damaged cached data lacks the new index.
export function sourceFallbackHtml(lang){
 return '<article class="rubrics"><p>'+t(lang,'Не вдалося прочитати джерельний реєстр цього видання.','The source register for this edition could not be read.')+'</p>'+
 button('sourceScreenArt',t(lang,'Ікони на екрані','Screen artwork'))+
 ['calendar','scripture','lives','prayerbook'].map(id=>moreSources(id,lang)).join('')+
 Object.entries(notices).map(([id,spec])=>button('sourceNotice:'+id,spec.title[lang]+(spec.licence?' · '+spec.licence:''))).join('')+'</article>';
}

function sourceValue(value){return typeof value==='string'&&value.trim()?escape(value):''}
function safeSourceLink(url,label){
 try{return link(label||url,https(url))}catch{return sourceValue(label||url)}
}
function sourceParagraphs(values){return [...new Set(values.filter(v=>typeof v==='string'&&v.trim()))].map(v=>'<p style="white-space:pre-wrap">'+escape(v)+'</p>').join('')}
function sourceDetail(title,body){return '<details class="rubric-guidance"><summary>'+escape(title)+'</summary>'+body+'</details>'}
export function commentarySourcesHtml(data,lang){
 if(!Array.isArray(data?.works))throw Error('Missing commentary sources');
 const authors=new Map(),seen=new Set();
 for(const w of data.works){
  if(typeof w?.author!=='string'||typeof w?.title!=='string')continue;
  const key=JSON.stringify([w.author,w.title,w.edition,w.source,w.license,w.url]);if(seen.has(key))continue;seen.add(key);
  if(!authors.has(w.author))authors.set(w.author,[]);authors.get(w.author).push(w);
 }
 const order=new Intl.Collator(lang==='en'?'en-GB':'uk-UA');
 return '<article class="rubrics">'+[...authors].sort(([a],[b])=>order.compare(a,b)).map(([author,works])=>
  sourceDetail(author,works.map(w=>sourceDetail(w.title,sourceParagraphs([w.edition,w.source,w.license])+
   (w.url?'<p>'+safeSourceLink(w.url,t(lang,'Джерело','Source'))+'</p>':''))).join(''))).join('')+'</article>';
}
export function historySourcesHtml(history,profiles,lang){
 if(!Array.isArray(history)||!Array.isArray(profiles))throw Error('Missing historical sources');
 const citation=s=>s?.title?'<p>'+safeSourceLink(s.url,s.title)+'</p>':'';
 return '<article class="rubrics"><h3>'+t(lang,'Історія Церкви','Church history')+'</h3>'+
 history.map(h=>sourceDetail(h[lang]||h.uk||h.en,sourceParagraphs([h.date,h.calendar])+citation(h.source))).join('')+
 '<h3>'+t(lang,'Житія святих','Lives of the saints')+'</h3>'+
 profiles.map(p=>sourceDetail(p[lang]?.name||p.uk?.name||p.en?.name||p.key,(p.sources||[]).map(citation).join('')+(p.history||[]).map(h=>sourceDetail(h[lang]||h.uk||h.en||h.date,citation(h.source))).join(''))).join('')+'</article>';
}
export function calendarArticleSourcesHtml(article,lang){
 if(!Array.isArray(article?.sections))throw Error('Missing article sources');
 const rows=article.sections.flatMap(section=>section.blocks.filter(b=>b.kind==='sources').flatMap(b=>b.links||[]));
 const editorial=article.sections.flatMap(section=>section.blocks.filter(b=>b.kind==='p'&&/^(Survey compiled|Дата укладання)/.test(b.text)).map(b=>b.text));
 return '<article class="rubrics"><h3>'+escape(article.title)+'</h3>'+sourceParagraphs([article.author,article.edition,...editorial])+
 rows.map(r=>'<p>'+safeSourceLink(r.url,r.text)+'</p>').join('')+'</article>';
}
export function prayerEntrySourcesHtml(book,lettering,overrides,lang){
 if(!Array.isArray(book?.prayers)||!overrides?.prayers)throw Error('Missing prayer sources');
 const names={uk:t(lang,'Українська','Ukrainian'),en:t(lang,'Англійська','English'),cu:t(lang,'Церковнослов’янська','Church Slavonic'),'cu-uk':t(lang,'Церковнослов’янська українськими літерами','Church Slavonic in Ukrainian lettering')};
 const hidden=(id,key)=>{
  const patch=overrides.prayers[id]?.[key];
  if(!patch)return '';
  const entries=[patch.title?.source,...Object.values(patch.blocks||{}).map(b=>b.source)].filter(v=>typeof v==='string');
  return entries.length?'<h4>'+t(lang,'Ориґінальні редакційні позначення','Original editorial notes')+'</h4>'+sourceParagraphs(entries):'';
 };
 return '<article class="rubrics">'+book.prayers.map(p=>sourceDetail(p.languages[lang]?.title||p.languages.uk?.title||p.id,
  ['uk','cu','cu-uk','en'].map(key=>{
   const v=p.languages[key==='cu-uk'?'cu':key];if(!v)return '';
   const s=v.source;if(!s)return '';
   const extra=key==='cu-uk'?[lettering?.method?.[lang],lettering?.rights?.[lang]]:[];
   return sourceDetail(names[key],sourceParagraphs([s.author,s.title,s.edition,s.locator,s.rights,s.license,s.method,s.sourceBlob,...extra])+
    (s.url?'<p>'+safeSourceLink(s.url,t(lang,'Джерело','Source'))+'</p>':'')+[s.licenseUrl,...(s.editorialSources||[]),...(s.additionalSources||[])].filter(Boolean).map(u=>'<p>'+safeSourceLink(u,u)+'</p>').join('')+hidden(p.id,key));
  }).join(''))).join('')+'</article>';
}
