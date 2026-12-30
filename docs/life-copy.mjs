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
   if(!shelf[id]||shelf[id].join('').length<lines.join('').length)shelf[id]=lines;
  }
 }
}
export async function localCopy(aliases,input=null,language='uk'){
 const slot=language==='en'?'private-en':'private';
 const db=await new Promise((resolve,reject)=>{
  const r=indexedDB.open('upckp-ukrainian-lives',1);
  r.onupgradeneeded=()=>r.result.createObjectStore('shelf');
  r.onsuccess=()=>resolve(r.result);
  r.onerror=()=>reject(r.error);
 });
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
