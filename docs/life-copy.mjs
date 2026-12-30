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
export async function pairedCopy(aliases,input){
 const {uk,en}=input;
 validate(uk,aliases);validate(en,aliases);
 if(Object.keys(uk).length!==aliases.size||Object.keys(en).length!==aliases.size)throw Error('coverage');
 for(const key of aliases.keys()){
  if(uk[key].length!==en[key].length||!/[А-Яа-яІіЇїЄєҐґ]/u.test(uk[key][0])||
     !/[A-Za-z]/.test(en[key][0])||en[key].some(line=>/[А-Яа-яІіЇїЄєҐґ]/u.test(line)))throw Error('pair');
 }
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
