// Ask the controlling worker for its exact cache and precache list. Never scan
// unrelated sites under the same origin or report a stale release as available.
function activeInventory(worker){
  return new Promise((resolve,reject)=>{
    const channel=new MessageChannel();
    const close=()=>{clearTimeout(timeout);channel.port1.close()};
    const timeout=setTimeout(()=>{close();reject(Error('Worker not ready'))},4000);
    channel.port1.onmessage=event=>{
      close();
      if(typeof event.data?.name!=='string'||!/^upckp-site-[a-zA-Z0-9_-]+$/.test(event.data.name)||
         !Array.isArray(event.data.files))return reject(Error('Invalid inventory'));
      resolve(event.data);
    };
    try{worker.postMessage('calendar-offline-v1',[channel.port2])}
    catch(error){close();reject(error)}
  });
}

export function groupFiles(precache,credits,printArt){
  const data={core:[],uk:[],en:[],pdf:[],art:[],print:[]};
  for(const path of new Set(precache)){
    if(typeof path!=='string'||!/^\.\/(?:[a-zA-Z0-9_-]+\/)*[a-zA-Z0-9_.-]+$/.test(path)||path.includes('..'))throw Error('Invalid path');
    const lang=path.match(/^\.\/data\/(?:readings|psalter)-(uk|en)\.json$/);
    if(lang)data[lang[1]].push(path);
    else if(path.startsWith('./data/print-art/'))data.print.push(path);
    else if(/^\.\/(?:pdf|print-|vfs_fonts|data\/(?:print-|fonts\/))/.test(path))data.pdf.push(path);
    else data.core.push(path);
  }
  for(const lang of ['uk','en'])if(!data[lang].length)data[lang].push('./data/readings-'+lang+'.json');
  const seen=new Set();
  if(!Array.isArray(credits)||credits.length===0)throw Error('No artwork catalogue');
  for(const row of credits){
    if(typeof row?.id!=='string'||!/^[a-z0-9_]+$/.test(row.id)||seen.has(row.id))throw Error('Invalid catalogue');
    seen.add(row.id);data.art.push('./data/art/'+row.id+'.webp');
  }
  if(!Array.isArray(printArt)||!printArt.length)data.print=null;
  else{
    for(const file of printArt){
      if(typeof file!=='string'||!/^print-art\/[a-z0-9_]+\.webp$/.test(file))throw Error('Invalid print catalogue');
      data.print.push('./data/'+file);
    }
    data.print=[...new Set(data.print)];
  }
  return data;
}

// Count decoded asset bytes rather than guessing storage cost from transfer headers.
export async function cachedBytes(cache,url){
  const response=await cache.match(url);
  if(!response?.ok||response.status!==200)return 0;
  if(!url.endsWith('.html')&&/text\/html/i.test(response.headers.get('content-type')||''))return 0;
  const data=await response.blob();
  if(url.endsWith('.webp')){
    const header=new Uint8Array(await data.slice(0,12).arrayBuffer());
    if(String.fromCharCode(...header.slice(0,4))!=='RIFF'||String.fromCharCode(...header.slice(8))!=='WEBP')return 0;
  }
  return data.size;
}

export async function auditFiles(cache,base,paths,signal){
  const missing=[];
  let bytes=0;
  for(const file of paths){
    if(signal.aborted)throw Error('Cancelled');
    const url=new URL(file,base).href;
    let size=0;
    try{size=await cachedBytes(cache,url)}catch{}
    if(size>0)bytes+=size;else missing.push(url);
  }
  return {total:paths.length,count:paths.length-missing.length,bytes,missing};
}

export function showOfflinePacks({tr,open,credits}){
  const labels={
    core:tr('Календар та устав','Calendar and rubrics'),
    uk:tr('Читання українською','Readings in Ukrainian'),
    en:tr('Читання англійською','Readings in English'),
    notesuk:tr('Тлумачення українською','Commentaries in Ukrainian'),
    notesen:tr('Тлумачення англійською','Commentaries in English'),
    pdf:tr('Засоби друку та шрифти','Print tools and typefaces'),
    art:tr('Галерея ікон','Icon gallery'),
    print:tr('Ілюстрації для друку','Print illustrations')
  };
  const title=tr('Матеріяли офлайн','Offline content');
  open(title,'<section class="personal" id="offlinePacks"><p class="muted">'+
    tr('Перевірка читає лише файли цього календаря у сховищі браузера. Для кожної збірки можна дозавантажити відсутні файли.',
       'The check reads only this calendar’s files in browser storage. Download missing files for each collection separately.')+
    '</p><p role="status" id="packStatus" aria-live="polite"></p><div class="personal-controls">'+
    '<button type="button" class="text-button" id="packRefresh">'+tr('Перевірити ще раз','Check again')+'</button>'+
    '<button type="button" class="text-button" id="packStop">'+tr('Скасувати','Cancel')+'</button></div>'+
    '<div id="packRows"></div><p class="muted" style="margin-top:1rem">'+
    tr('Обсяг стосується вже збережених файлів. Після оновлення або очищення сховища перевірте доступність знову.',
       'Sizes cover files already saved. Check again after an update or after clearing site data.')+'</p></section>','offlinePacks');
  const root=document.getElementById('offlinePacks');
  const rows=root.querySelector('#packRows'),status=root.querySelector('#packStatus');
  const refresh=root.querySelector('#packRefresh'),stop=root.querySelector('#packStop');
  const size=n=>(n/1048576).toLocaleString(tr('uk-UA','en-GB'),{maximumFractionDigits:2,minimumFractionDigits:2})+tr(' МіБ',' MiB');
  const children=(parent,tag,title,cls)=>{
    const el=document.createElement(tag);el.textContent=title;
    if(cls)el.className=cls;parent.append(el);return el;
  };
  let current=null;
  function active(signal){return root.isConnected&&!signal.aborted}
  function busy(controller){
    current=controller;
    stop.style.display=controller?'':'none';
    refresh.disabled=!!controller;
    for(const button of rows.querySelectorAll('button'))button.disabled=!!controller;
  }
  const observer=new MutationObserver(()=>{
    if(!root.isConnected){current?.abort();observer.disconnect()}
  });
  observer.observe(document.getElementById('dialog'),{childList:true,subtree:true});
  stop.onclick=()=>{
    current?.abort();busy(null);
    rows.replaceChildren();
    status.textContent=tr('Скасовано. Збережені файли залишилися у браузері.','Cancelled. Files already saved remain in the browser.');
  };
  async function connect(){
    const worker=navigator.serviceWorker?.controller;
    if(!worker||!globalThis.caches)throw Error('No active offline worker');
    const {name,files}=await activeInventory(worker);
    if(worker!==navigator.serviceWorker.controller||!await caches.has(name))throw Error('Cache changed');
    const cache=await caches.open(name),base=worker.scriptURL;
    return {worker,cache,base,files};
  }
  const problem=()=>tr('Перезавантажте календар з інтернетом і перевірте доступ до сховища браузера.',
    'Reload the calendar while online and check browser storage access.');
  function row(id,result){
    const box=children(rows,'section','','personal-section');
    children(box,'h3',labels[id]);
    if(!result){
      children(box,'p',tr('Спершу відновіть файли для друку.','Restore the print tools first.'));
      return;
    }
    const {total,count,bytes,missing}=result;
    children(box,'p',(missing.length?tr('Збережено','Saved'):tr('Доступно офлайн','Available offline'))+
      ' · '+count+' / '+total+' · '+size(bytes));
    if(missing.length){
      const button=children(box,'button',tr('Дозавантажити','Download missing files')+' · '+missing.length,'text-button');
      button.type='button';button.dataset.pack=id;button.disabled=true;
      button.onclick=()=>scan(id);
    }
  }
  async function scan(selected){
    if(current)return;
    const controller=new AbortController(),signal=controller.signal;
    busy(controller);
    rows.replaceChildren();
    status.textContent=tr('Перевіряємо файли…','Checking files…');
    try{
      const {worker,cache,base,files}=await connect();
      if(!active(signal))return;
      let printArt=null;
      async function inventory(){
        const response=await cache.match(new URL('./data/print-files.json',base).href);
        if(response?.ok)try{printArt=await response.json()}catch{}
        const groups=groupFiles(files,credits,printArt);
        for(const lang of ['uk','en']){
          const key='notes'+lang;
          groups[key]=null;
          try{
            const index=await cache.match(new URL('./data/patristic-'+lang+'.json',base).href);
            const {works}=await index.json();
            const assets=works.map(w=>w.asset);
            if(assets.length&&assets.every(v=>v.startsWith('patristic-'+lang+'/')&&/^patristic-(uk|en)\/[a-f0-9]{24}\.json$/.test(v))){
              groups[key]=[...new Set(assets)].map(v=>'./data/'+v);
            }
          }catch{}
        }
        return groups;
      }
      let groups=await inventory(),failed=0;
      if(selected&&groups[selected]){
        const {missing}=await auditFiles(cache,base,groups[selected],signal);
        for(let i=0;i<missing.length&&active(signal);i++){
          if(navigator.serviceWorker.controller!==worker)throw Error('Changed release');
          status.textContent=labels[selected]+' · '+(i+1)+' / '+missing.length;
          try{
            // The active service worker stores successful responses before returning them.
            const response=await fetch(missing[i],{signal,cache:'no-store',redirect:'error'});
            if(!response.ok)throw Error('Unavailable');
            await response.arrayBuffer();
            if(!await cachedBytes(cache,missing[i]))throw Error('Not cached');
          }catch{
            failed++;
            if(!navigator.onLine||failed>=3)break;
          }
        }
        if(!active(signal))return;
        groups=await inventory();
      }
      let total=0,pending=0;
      for(const [id,paths] of Object.entries(groups)){
        if(!active(signal))return;
        const result=paths?await auditFiles(cache,base,paths,signal):null;
        if(!active(signal))return;
        if(navigator.serviceWorker.controller!==worker)throw Error('Changed release');
        row(id,result);
        if(result)total+=result.bytes;
        if(!result||result.missing.length)pending++;
      }
      status.textContent=(failed?tr('Деякі файли не збережено. Перевірте з’єднання й вільне місце.',
        'Some files were not saved. Check your connection and free space.'):
        pending?tr('Збережено','Saved'):tr('Доступно офлайн','Available offline'))+' · '+size(total);
    }catch{
      if(active(signal)){rows.replaceChildren();status.textContent=problem()}
    }finally{if(current===controller)busy(null)}
  }
  refresh.onclick=()=>scan();
  scan();
}
