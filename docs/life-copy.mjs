// The website ships the same books as Android. Keep each text once even if
// several calendar keys address it. Load the other language only on demand.
const bundles = new Map();
function bundledFile(name) {
 if(!bundles.has(name)){
  const response=fetch(new URL('./data/'+name+'.json',import.meta.url))
   .then(r=>{if(!r.ok)throw Error(name);return r.json()})
   .catch(error=>{bundles.delete(name);throw error});
  bundles.set(name,response);
 }
 return bundles.get(name);
}
export async function loadBundledLives(lang){
 if(lang!=='uk'&&lang!=='en')throw Error('language');
 const [index,texts]=await Promise.all([bundledFile('lives-index'),bundledFile('lives-'+lang)]);
 const articles=Object.create(null),codes=new Set();
 for(const [id,[code,uk,dates,en]] of Object.entries(index)){
  const rows=texts[code];
  if(!/^\d{4}$/.test(code)||!Array.isArray(dates)||!Array.isArray(rows)||rows.length<2||
     rows[0]!== (lang==='uk'?uk:en)||rows.some(row=>typeof row!=='string'||!row.trim()))throw Error('invalid life');
  articles[id]=rows;
  codes.add(code);
 }
 if(codes.size!==1675||Object.keys(texts).length!==codes.size||Object.keys(index).length!==1691)
  throw Error('incomplete lives');
 return {index,articles};
}

// A single IDB transaction preserves the previous copy on failure. Keys come from the installed calendar.
export function targets(links,editions){
 const aliases=new Map();
 for(const date of Object.values(links))for(const row of Object.values(date)){
  for(const [,id] of Array.isArray(row)?row:[[0,row]]){
   const slug=editions[id]??id;
   if(!slug)continue;
   if(!aliases.has(slug))aliases.set(slug,new Set());
   aliases.get(slug).add(id);
  }
 }
 return aliases;
}
export function validate(copy,aliases){
 if(!copy||typeof copy!=='object'||Array.isArray(copy)||!Object.keys(copy).length)throw Error('copy');
 for(const [key,lines] of Object.entries(copy)){
  if(!aliases.has(key)||!Array.isArray(lines)||lines.length<2||lines.length>2500||
    lines.some(s=>typeof s!=='string'||!s.trim()||s.includes('<')||s.includes('://'))||
    lines[0].length>600||lines.join('').length>401000)throw Error('entry');
 }
 return copy;
}
export function combine(shelf,copy,aliases){
 for(const [key,lines] of Object.entries(copy)){
  for(const id of aliases.get(key)??[]){
   shelf[id]=lines;
  }
 }
}
function openShelf(){
 return new Promise((resolve,reject)=>{
  const r=indexedDB.open('upckp-ukrainian-lives',1);
  r.onupgradeneeded=()=>r.result.createObjectStore('shelf');
  r.onsuccess=()=>resolve(r.result);
  r.onerror=()=>reject(r.error);
 });
}
export async function localCopy(aliases,input=null,language='uk'){
 const slot=language==='en'?'private-en':'private';
 const db=await openShelf();
 try{
  return await new Promise((resolve,reject)=>{
   const t=db.transaction('shelf',input?'readwrite':'readonly'),store=t.objectStore('shelf');
   const r=store.get(slot);
   let result;
   t.oncomplete=()=>resolve(result);
   t.onabort=()=>reject(t.error);
   r.onsuccess=()=>{
    result=Object.create(null);
    for(const [key,lines] of Object.entries(r.result||{})){
     if(aliases.has(key))result[key]=lines;
    }
    if(input){
     try{
      validate(input,aliases);
      for(const [title] of Object.values(input)){
       if(language==='en'?/[А-Яа-яІіЇїЄєҐґ]/u.test(title):!/[А-Яа-яІіЇїЄєҐґ]/u.test(title))throw Error('language');
      }
      Object.assign(result,input);
      store.put(result,slot);
     }catch{t.abort()}
    }
   };
  });
 }finally{db.close()}
}

// Both languages are committed in one transaction so an interrupted import
// can never leave the two shelves at different revisions.
export function validatePair(aliases,input){
 const {uk,en}=input;
 validate(uk,aliases);validate(en,aliases);
 if(Object.keys(uk).length!==aliases.size||Object.keys(en).length!==aliases.size)throw Error('coverage');
 for(const key of aliases.keys()){
  if(uk[key].length!==en[key].length||!/[А-Яа-яІіЇїЄєҐґ]/u.test(uk[key][0])||
     !/[A-Za-z]/.test(en[key][0])||en[key].some(line=>/[А-Яа-яІіЇїЄєҐґ]/u.test(line)))throw Error('pair');
 }
 return {uk,en};
}
export async function pairedCopy(aliases,input){
 const {uk,en}=validatePair(aliases,input);
 const db=await openShelf();
 try{
  await new Promise((resolve,reject)=>{
   const t=db.transaction('shelf','readwrite'),store=t.objectStore('shelf');
   t.oncomplete=resolve;t.onabort=()=>reject(t.error);
   try{store.put(uk,'private');store.put(en,'private-en')}catch(e){t.abort();reject(e)}
  });
 }finally{db.close()}
 return {uk,en};
}


// Read both languages from one read-only transaction, not from the
// in-memory reader (which can contain short public fallback biographies).
// A partial copy, old index or mismatched language pair is not sufficient
// for the complete liturgical PDF.
async function readImportedPair(aliases){
 const db=await openShelf();
 try{
  const copy=await new Promise((resolve,reject)=>{
   const t=db.transaction('shelf','readonly'),store=t.objectStore('shelf');
   const uk=store.get('private'),en=store.get('private-en');
   t.oncomplete=()=>resolve({uk:uk.result,en:en.result});
   t.onabort=()=>reject(t.error||Error('copy'));
  });
  return validatePair(aliases,copy);
 }finally{db.close()}
}

// A complete personal edition takes precedence if the reader imported one.
// A fresh browser or private mode can print the shipped edition without IDB.
export async function readPairedCopy(aliases,builtins){
 const imported=await readImportedPair(aliases).catch(()=>null);
 const books=await Promise.all(['uk','en'].map(loadBundledLives)).catch(error=>{
  if(!imported)throw error;
  return null;
 });
 if(!books)return imported;
 const copy={uk:Object.create(null),en:Object.create(null)};
 for(const [i,lang] of ['uk','en'].entries()){
  const {articles}=books[i];
  if(builtins?.[lang])for(const id of Object.keys(builtins[lang])){
   if(articles[id])builtins[lang][id]=articles[id];
  }
  if(!imported)for(const [slug,ids] of aliases){
   const [id]=ids;
   copy[lang][slug]=articles[id];
  }
 }
 return imported||validatePair(aliases,copy);
}

// A complete PDF includes the reviewed chronology and identity corrections.
// Keep metadata optional only for legacy callers/testing that explicitly
// request raw article data; the actual worker always requires both assets.
function validatePrintMetadata(periods,errata,keys,required){
 if(!required&&periods===null&&errata===null)return;
 const object=v=>v!==null&&typeof v==='object'&&!Array.isArray(v);
 if(!object(periods)||!object(errata)||Object.keys(periods).length!==keys.size)
  throw Error('reviewed chronology or corrections unavailable');
 // The reviewed stage-400 edition has twelve identity corrections.
 // Update this count together with the next reviewed errata asset.
 if(required&&Object.keys(errata).length!==12)throw Error('reviewed corrections incomplete');
 for(const key of keys){
  const row=Object.hasOwn(periods,key)&&periods[key];
  if(!Array.isArray(row)||row.length!==3||
    !row.every(v=>typeof v==='string'&&v.trim())||
    row.slice(0,2).some(v=>v.length>100)||
    /[А-Яа-яІіЇїЄєҐґ]/u.test(row[1])||
    !/[А-Яа-яІіЇїЄєҐґ]|[0-9]/u.test(row[0])||
    !['range','century','death','event','unknown'].includes(row[2]))
   throw Error('invalid reviewed chronology');
 }
 for(const [key,correction] of Object.entries(errata)){
  if(!keys.has(key)||!object(correction)||Object.keys(correction).length!==2||
    !Object.hasOwn(correction,'uk')||!Object.hasOwn(correction,'en'))
   throw Error('invalid reviewed correction');
  validatePair(new Map([[key,new Set([key])]]),{uk:{[key]:correction.uk},en:{[key]:correction.en}});
 }
}

// Build a compact, exact day-to-article index from the same localized
// day records and link resolver as the interactive reader. Each complete
// article crosses the renderer boundary just once, even if commemorated
// on several dates. No lookups by first name or guessed saint identity.
export function printLivesData({links,editions,copy,builtins,records,style,lang,target,periods=null,errata=null,requireMetadata=false}){
 if(!['julian','revised','gregorian'].includes(style)||!['uk','en'].includes(lang)||
   !Array.isArray(records)||!records.length||typeof target!=='function')throw Error('print index');
 const aliases=targets(links,editions);
 validatePair(aliases,copy);
 // Only the explicit reviewed bundled entries are eligible here. The
 // abbreviated saint profiles are never used to fill missing full texts.
 const publicIds=new Map(Object.keys(editions).filter(k=>editions[k]==='').map(k=>[k,new Set([k])]));
 const publicCopy={uk:Object.create(null),en:Object.create(null)};
 for(const id of publicIds.keys())for(const l of ['uk','en']){
  if(!Object.hasOwn(builtins[l],id))throw Error('bundled life missing');
  publicCopy[l][id]=builtins[l][id];
 }
 if(publicIds.size)validatePair(publicIds,publicCopy);
 validatePrintMetadata(periods,errata,new Set([...aliases.keys(),...publicIds.keys()]),requireMetadata);
 const days=Object.create(null),articles=Object.create(null);
 const resolved=new Map(),identities=new Map();
 let total=0;
 const articleKey=id=>{
  if(resolved.has(id))return resolved.get(id);
  const slug=Object.hasOwn(editions,id)?editions[id]:id;
  const key=slug||id,shelf=slug?copy:publicCopy;
  if(!Object.hasOwn(shelf[lang],key))throw Error('linked life missing');
  const lines=errata?.[key]?.[lang]||shelf[lang][key];
  // Twelve distinct source slugs in the reviewed corpus share an exact
  // paired article. Deduplicate only when BOTH full texts are identical.
  const identity=JSON.stringify([errata?.[key]?.uk||shelf.uk[key],errata?.[key]?.en||shelf.en[key]]);
  let canonical=identities.get(identity);
  if(canonical===undefined){
   canonical=key;
   if(Object.hasOwn(articles,key))throw Error('conflicting article key');
   identities.set(identity,key);
   const label=periods?.[key]?.[lang==='en'?1:0];
   articles[key]=label?[lines[0]+" · "+label,...lines.slice(1)]:lines;
  }
  resolved.set(id,canonical);
  return canonical;
 };
 for(const r of records){
  if(!Number.isInteger(r?.j)||Object.hasOwn(days,String(r.j))||!Array.isArray(r.old)||r.old.length!==3||
    !r.old.every(Number.isInteger)||!Array.isArray(r.saints)||r.saints.some(s=>typeof s!=='string'))throw Error('invalid day');
  const seen=new Set();
  // Visible order: moving heading, fixed heading, then the day's saints.
  for(const name of new Set([r.moving,r.feast||r.fixedSaint,...r.saints])){
   if(!name)continue;
   if(typeof name!=='string')throw Error('invalid label');
   const link=target(links,r.old,name,style);
   if(link==null)continue; // not every festal/rubrical title has a life
   const parts=typeof link==='string'?[[0,link]]:link;
   if(!Array.isArray(parts)||!parts.length||parts[0]?.[0]!==0)throw Error('invalid life link');
   let previous=-1;
   for(const part of parts){
    if(!Array.isArray(part)||part.length!==2||!Number.isInteger(part[0])||part[0]<=previous||
      part[0]<0||part[0]>=name.length||typeof part[1]!=='string'||!part[1])throw Error('invalid life link');
    previous=part[0];seen.add(articleKey(part[1]));
   }
  }
  if(!seen.size)throw Error('no linked life for selected date');
  days[r.j]=[...seen];total+=seen.size;
 }
 return {days,articles,total};
}

// The reader and native share menu use the same complete, corrected life.
export function lifeHeading(title,reviewedPeriod){
 const name=String(title??'').trim(),period=String(reviewedPeriod??'').trim();
 if(!period||name===period||name.endsWith(' · '+period))return name;
 return name?name+' · '+period:period;
}
export function lifeShareText(lines,reviewedPeriod){
 if(!Array.isArray(lines)||!lines.length)return '';
 return [lifeHeading(lines[0],reviewedPeriod),...lines.slice(1).map(t=>String(t??'').trim()).filter(Boolean)]
  .filter(Boolean).join('\n\n');
}
