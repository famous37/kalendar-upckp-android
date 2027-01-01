// On a first visit the page can render before the offline worker finishes installing.
// Wait only for this tab to be controlled. A registration on its own cannot answer.
export async function waitForCalendarWorker(service,signal,timeout=15000){
  if(!service||signal.aborted)throw Error('Offline worker unavailable');
  if(service.controller)return service.controller;
  return new Promise((resolve,reject)=>{
    const finish=worker=>{
      clearTimeout(timer);
      service.removeEventListener('controllerchange',changed);
      signal.removeEventListener('abort',cancel);
      if(worker)resolve(worker);
      else reject(Error('Offline worker unavailable'));
    };
    const changed=()=>{if(service.controller)finish(service.controller)};
    const cancel=()=>finish(null);
    const timer=setTimeout(cancel,timeout);
    signal.addEventListener('abort',cancel,{once:true});
    service.addEventListener('controllerchange',changed);
    changed();
  });
}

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
    // The previous worker can still control an open tab during an upgrade.
    if(/^\.\/(?:octoechos\.mjs|data\/octoechos-(uk|en)\.json)$/.test(path))continue;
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
export async function cachedBytes(cache,url,hash){
  return responseBytes(await cache.match(url),url,hash);
}
async function responseBytes(response,url,hash){
  if(!response?.ok||response.status!==200)return 0;
  if(!url.endsWith('.html')&&/text\/html/i.test(response.headers.get('content-type')||''))return 0;
  const data=await response.blob();
  if(hash){
    const digest=new Uint8Array(await crypto.subtle.digest('SHA-256',await data.arrayBuffer()));
    if('sha256-'+btoa(String.fromCharCode(...digest))!==hash)return 0;
  }
  if(url.endsWith('.json')){
    const value=JSON.parse(await data.text());
    if(!value||typeof value!=='object')return 0;
  }
  if(url.endsWith('.webp')){
    const header=new Uint8Array(await data.slice(0,12).arrayBuffer());
    if(String.fromCharCode(...header.slice(0,4))!=='RIFF'||String.fromCharCode(...header.slice(8))!=='WEBP')return 0;
  }
  return data.size;
}

// Never remove the installation manifest, its minimum artwork, reading
// indexes, startup modules or any other file required by this worker.
export function optionalPaths(id,paths,precache){
  const match={
    art:/^\.\/data\/art\/[a-z0-9_]+\.webp$/,
    print:/^\.\/data\/print-art\/[a-z0-9_]+\.webp$/,
    notesuk:/^\.\/data\/patristic-uk\/[0-9a-f]{24}\.json$/,
    notesen:/^\.\/data\/patristic-en\/[0-9a-f]{24}\.json$/
  };
  if(!Object.hasOwn(match,id))return [];
  const required=new Set(precache);
  return paths.filter(p=>!required.has(p)&&match[id].test(p));
}

// Recheck both the worker and the allowlist at the point of mutation.
// A cancelled refresh never removes an existing good file.
export async function updateOptional({cache,base,files},id,paths,mode,signal,active,progress,request=fetch){
  const targets=optionalPaths(id,paths,files);
  if(targets.length!==paths.length||!['remove','reload'].includes(mode))throw Error('Protected pack');
  let failed=0,changed=0;
  const guard=()=>{if(signal.aborted||!active())throw Error('Cancelled')};
  for(let i=0;i<targets.length;i++){
    guard();
    const url=new URL(targets[i],base).href;
    progress(i+1,targets.length);
    try{
      if(mode==='remove'){
        if(await cache.delete(url))changed++;
      }else{
        const response=await request(url,{mode:'same-origin',redirect:'error',cache:'no-store',signal,
          headers:{'X-UPCKP-Pack':'refresh'}});
        if(!await responseBytes(response.clone(),url))throw Error('Invalid file');
        guard();
        await cache.put(url,response);
        changed++;
      }
    }catch{
      guard();
      if(++failed>=3)break;
    }
  }
  return {changed,failed};
}

export async function auditFiles(cache,base,paths,signal,optional=[],integrity={}){
  const missing=[];
  let bytes=0,extraBytes=0,extraCount=0;
  const extra=new Set(optional);
  for(const file of paths){
    if(signal.aborted)throw Error('Cancelled');
    const url=new URL(file,base).href;
    let size=0;
    try{size=await cachedBytes(cache,url,integrity[file])}catch{}
    if(size>0){
      bytes+=size;
      if(extra.has(file)){extraBytes+=size;extraCount++}
    }else missing.push(url);
  }
  return {total:paths.length,count:paths.length-missing.length,bytes,missing,extraBytes,extraCount};
}

export function showOfflinePacks({tr,open,credits}){
  const labels={
    core:tr('Календар, 1 675 житій, устав і молитовник','Calendar, 1,675 lives, rubrics and prayer book'),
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
    tr('Базові файли календаря захищені. Можна вилучити додаткові ікони, ілюстрації та тлумачення. Пом’яник, вибране й налаштування залишаться без змін.',
       'Core calendar files are protected. Extra icons, illustrations and commentaries can be removed. Your prayer list, favourites and settings are kept.')+
    '</p><p role="status" id="packStatus" aria-live="polite"></p><div class="personal-controls">'+
    '<button type="button" class="text-button" id="packAll" hidden>'+tr('Зберегти все офлайн','Save everything offline')+'</button>'+
    '<button type="button" class="text-button" id="packRefresh">'+tr('Перевірити ще раз','Check again')+'</button>'+
    '<button type="button" class="text-button" id="packStop">'+tr('Скасувати','Cancel')+'</button></div>'+
    '<div id="packRows"></div><p class="muted" style="margin-top:1rem">'+
    tr('Показано обсяг вмісту збережених файлів. Вилучені матеріяли можна завантажити знову. Браузер може зберегти їх під час перегляду онлайн.',
       'Sizes refer to saved file contents. You can download removed files again. Viewing them online may also cache them again.')+'</p></section>','offlinePacks');
  const root=document.getElementById('offlinePacks');
  const rows=root.querySelector('#packRows'),status=root.querySelector('#packStatus');
  const all=root.querySelector('#packAll');
  const refresh=root.querySelector('#packRefresh'),stop=root.querySelector('#packStop');
  const size=n=>n<1024?n+tr(' Б',' B'):(n/(n<1048576?1024:1048576)).toLocaleString(tr('uk-UA','en-GB'),
    {maximumFractionDigits:2,minimumFractionDigits:2})+(n<1048576?tr(' КіБ',' KiB'):tr(' МіБ',' MiB'));
  const children=(parent,tag,title,cls)=>{
    const el=document.createElement(tag);el.textContent=title;
    if(cls)el.className=cls;parent.append(el);return el;
  };
  let current=null;
  function active(signal){return root.isConnected&&!signal.aborted}
  function busy(controller){
    current=controller;
    stop.style.display=controller?'':'none';
    refresh.disabled=all.disabled=!!controller;
    if(controller)all.hidden=true;
    for(const button of rows.querySelectorAll('button'))button.disabled=!!controller;
  }
  const observer=new MutationObserver(()=>{
    if(!root.isConnected){current?.abort();observer.disconnect()}
  });
  observer.observe(document.getElementById('dialog'),{childList:true,subtree:true});
  stop.onclick=()=>{
    current?.abort();busy(null);
    rows.replaceChildren();
    status.textContent=tr('Скасовано. Уже внесені зміни збережено. Перевірте стан ще раз.','Cancelled. Completed changes remain. Check the files again.');
  };
  async function connect(signal){
    if(!globalThis.caches)throw Error('Storage unavailable');
    const service=navigator.serviceWorker;
    if(service&&!service.controller)status.textContent=tr('Готуємо календар для роботи без мережі…','Preparing the calendar for offline use…');
    const worker=await waitForCalendarWorker(service,signal);
    if(!active(signal))throw Error('Cancelled');
    status.textContent=tr('Перевіряємо файли…','Checking files…');
    const {name,files,packRefresh,integrity={}}=await activeInventory(worker);
    if(worker!==navigator.serviceWorker.controller||!await caches.has(name))throw Error('Cache changed');
    const cache=await caches.open(name),base=worker.scriptURL;
    return {worker,cache,base,files,packRefresh,integrity};
  }
  const problem=()=>tr('Перезавантажте календар з інтернетом і перевірте доступ до сховища браузера.',
    'Reload the calendar while online and check browser storage access.');
  function row(id,result,packRefresh){
    const box=children(rows,'section','','personal-section');
    box.dataset.collection=id;children(box,'h3',labels[id]);
    if(!result){
      children(box,'p',id==='print'?tr('Спершу відновіть файли для друку.','Restore the print tools first.'):tr('Спершу відновіть базові файли календаря.','Restore the core calendar files first.'));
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
    if(result.extraCount){
      const detail=result.extraCount+' · '+size(result.extraBytes);
      children(box,'p',tr('Можна вилучити','Removable')+' · '+detail,'muted');
      const control=(mode,label)=>{
        const b=children(box,'button',label,'text-button');
        b.type='button';b.disabled=true;b.dataset[mode]=id;
        b.style.cssText='width:100%;white-space:normal;margin:.25rem 0';
        b.setAttribute('aria-label',label+' · '+labels[id]);
        b.onclick=()=>{
          const question=mode==='remove'?
            tr('Вилучити додаткові файли з цього браузера? Щоб відновити їх, потрібен інтернет.',
               'Remove extra files from this browser? You will need internet access to download them again.'):
            tr('Завантажити знову збережені додаткові файли цієї збірки? Можливі витрати мобільного трафіку.',
               'Download the saved extra files again? This may use mobile data.');
          if(window.confirm(labels[id]+' · '+detail+'\n'+question))scan(id,mode,result);
        };
      };
      if(packRefresh)control('reload',tr('Завантажити знову','Download again'));
      control('remove',tr('Вилучити додаткові файли','Remove extra files'));
    }
  }
  async function scan(selected,mode='missing',confirmed){
    if(current)return;
    const controller=new AbortController(),signal=controller.signal;
    busy(controller);
    rows.replaceChildren();
    status.textContent=tr('Перевіряємо файли…','Checking files…');
    try{
      const connection=await connect(signal);
      const {worker,cache,base,files,packRefresh,integrity}=connection;
      const hashes=new Map(files.map(file=>[new URL(file,base).href,integrity[file]]));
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
      let groups=await inventory(),failed=0,changed=0;
      if(selected&&groups[selected]&&mode!=='missing'){
        if(mode==='reload'&&!packRefresh)throw Error('Reload unavailable');
        const paths=optionalPaths(selected,groups[selected],files);
        const checked=await auditFiles(cache,base,paths,signal);
        const missing=new Set(checked.missing),previous=new Set(confirmed.missing);
        const targets=paths.filter(path=>!missing.has(new URL(path,base).href));
        if(checked.bytes!==confirmed.extraBytes||targets.length!==confirmed.extraCount||
           targets.some(path=>previous.has(new URL(path,base).href)))throw Error('Contents changed');
        const result=await updateOptional(connection,selected,targets,mode,signal,
          ()=>root.isConnected&&navigator.serviceWorker.controller===worker,
          (i,n)=>{status.textContent=labels[selected]+' · '+i+' / '+n});
        failed=result.failed;changed=result.changed;
      }else if(selected&&(selected==='all'||groups[selected])){
        const requested=selected==='all'?Object.keys(groups):[selected];
        for(const id of requested){
        if(!groups[id])groups=await inventory();
        if(!groups[id])continue;
        const {missing}=await auditFiles(cache,base,groups[id],signal,[],integrity);
        for(let i=0;i<missing.length&&active(signal);i++){
          if(navigator.serviceWorker.controller!==worker)throw Error('Changed release');
          status.textContent=labels[id]+' · '+(i+1)+' / '+missing.length;
          try{
            // A malformed cached data file must not satisfy its own repair request.
            const hash=hashes.get(missing[i]);
            const direct=packRefresh&&(hash||missing[i].startsWith(new URL('./data/',base).href));
            const response=await fetch(missing[i],{signal,mode:'same-origin',cache:'no-store',redirect:'error',
              integrity:hash||'',headers:direct?{'X-UPCKP-Pack':'refresh'}:{}});
            if(!response.ok)throw Error('Unavailable');
            if(direct){
              if(!await responseBytes(response.clone(),missing[i],hash))throw Error('Invalid file');
              if(!active(signal)||navigator.serviceWorker.controller!==worker)throw Error('Changed release');
              await cache.put(missing[i],response);
            }else await response.arrayBuffer();
            if(!await cachedBytes(cache,missing[i],hash))throw Error('Not cached');
          }catch{
            failed++;
            if(!navigator.onLine||failed>=3)break;
          }
        }
        if(!active(signal))return;
        if(!navigator.onLine||failed>=3)break;
        }
        groups=await inventory();
      }
      let total=0,pending=0;
      for(const [id,paths] of Object.entries(groups)){
        if(!active(signal))return;
        const result=paths?await auditFiles(cache,base,paths,signal,optionalPaths(id,paths,files),integrity):null;
        if(!active(signal))return;
        if(navigator.serviceWorker.controller!==worker)throw Error('Changed release');
        row(id,result,packRefresh);
        if(result)total+=result.bytes;
        if(!result||result.missing.length)pending++;
      }
      all.hidden=!pending;
      const summary=failed?tr('Не всі зміни виконано. Перевірте з’єднання та доступ до сховища.',
        'Some changes failed. Check the connection and storage permissions.'):
        mode==='remove'?tr('Вилучено файлів · ','Files removed · ')+changed:
        mode==='reload'?tr('Оновлено файлів · ','Files refreshed · ')+changed:'';
      status.textContent=(summary?summary+' · ':'')+(pending?tr('Збережено','Saved'):tr('Доступно офлайн','Available offline'))+' · '+size(total);
      if(selected)rows.querySelector('[data-collection="'+selected+'"]')?.scrollIntoView({block:'nearest'});
    }catch{
      if(active(signal)){rows.replaceChildren();status.textContent=problem()}
    }finally{if(current===controller)busy(null)}
  }
  all.onclick=()=>{
    if(!window.confirm(tr('Зберегти всі ікони, ілюстрації для друку й тлумачення на цьому пристрої? Завантаження може потребувати значного обсягу мобільних даних.',
      'Save all icons, print illustrations and commentaries on this device? The download may use considerable mobile data.')))return;
    navigator.storage?.persist?.().catch(()=>{});
    scan('all');
  };
  refresh.onclick=()=>scan();
  scan();
}
