import {validPersonalList} from './personal.mjs';

export const BACKUP_LIMIT=2*1024*1024;
const PERSONAL='upckp_personal_v1',SAVED='upckp_saved';
const format='upckp-calendar';
const noControls=/[\u0000-\u0008\u000b\u000c\u000e-\u001f\u007f\ud800-\udfff]/u;
const exactKeys=(o,keys)=>o&&typeof o==='object'&&!Array.isArray(o)&&
  Object.keys(o).length===keys.length&&keys.every(k=>Object.hasOwn(o,k));
function requireValid(valid){if(!valid)throw new Error('Invalid calendar backup')}

function normalise(key){
  requireValid(typeof key==='string');
  if(key==='pascha:canon')return key;
  if(/^pascha:-?(?:0|[1-9][0-9]?)$/.test(key)){
    const n=Number(key.slice(7));requireValid(n>=-77&&n<=63);return 'pascha:'+n;
  }
  requireValid(/^\d{1,2}-\d{1,2}$/.test(key));
  const [m,d]=key.split('-').map(Number);
  requireValid(m>0&&m<=12&&d>0&&d<=[0,31,29,31,30,31,30,31,31,30,31,30,31][m]);
  return [m,d].map(n=>String(n).padStart(2,'0')).join('-');
}

export function portable(entries,favourites){
  requireValid(validPersonalList(entries)&&Array.isArray(favourites)&&favourites.length<=512);
  for(const r of entries){
    requireValid(exactKeys(r,['id','type','name','saint','jdn','style'])&&/^[a-zA-Z0-9_-]{1,80}$/.test(r.id)
      &&!noControls.test(r.name)&&!noControls.test(r.saint));
  }
  return {format,version:1,entries,favourites:[...new Set(favourites.map(normalise))]};
}

export function parseBackup(bytes){
  requireValid(bytes.byteLength>0&&bytes.byteLength<=BACKUP_LIMIT);
  const text=new TextDecoder('utf-8',{fatal:true}).decode(bytes);
  const data=JSON.parse(text);
  requireValid(exactKeys(data,['format','version','entries','favourites'])&&data.format===format&&data.version===1);
  const result=portable(data.entries,data.favourites);
  // JSON.parse silently overwrites duplicate keys. The validated schema has
  // four root fields and six per entry, with no other objects. Count actual
  // key delimiters, skipping string contents (including escaped quotes).
  let fields=0,quoted=false;
  for(let i=0;i<text.length;i++){
    if(quoted&&text[i]==='\\')i++;
    else if(text[i]==='"')quoted=!quoted;
    else if(!quoted&&text[i]===':')fields++;
    // Android reads decimal integers. Reject fractional and exponential
    // notation before a rounded version or day can pass as a valid integer.
    else if(!quoted&&(text[i]==='.'||text[i]==='e'||text[i]==='E'))requireValid(false);
  }
  requireValid(fields===4+6*result.entries.length);
  // Match Android's PersonalEntry constructor before comparing imported rows.
  for(const row of result.entries){
    row.name=row.name.trim();
    row.saint=row.saint.trim();
  }
  return result;
}
export function encodeBackup(data){
  const bytes=new TextEncoder().encode(JSON.stringify(portable(data.entries,data.favourites)));
  requireValid(bytes.length<=BACKUP_LIMIT);
  return bytes;
}
const fields=r=>JSON.stringify([r.type,r.name,r.saint,r.jdn,r.style]);
export function mergeBackup(local,incoming){
  const ids=new Map(local.entries.map(r=>[r.id,fields(r)]));
  const known=new Set(ids.values());
  const entries=local.entries.slice(),favourites=new Set(local.favourites);
  let duplicates=0,conflicts=0;
  for(const entry of incoming.entries){
    const value=fields(entry);
    if(ids.has(entry.id)&&ids.get(entry.id)!==value){conflicts++;continue}
    if(known.has(value)){duplicates++;continue}
    entries.push(entry);known.add(value);
  }
  for(const key of incoming.favourites)favourites.add(key);
  return {data:portable(entries,[...favourites]),added:entries.length-local.entries.length,
    bookmarks:favourites.size-local.favourites.length,duplicates,conflicts};
}

export function snapshot(storage){
  const names=storage.getItem(PERSONAL),saved=storage.getItem(SAVED);
  const data=portable(names===null?[]:JSON.parse(names),saved===null?[]:JSON.parse(saved));
  return {names,saved,data};
}
export function applyBackup(storage,before,plan){
  const names=JSON.stringify(plan.data.entries),saved=JSON.stringify(plan.data.favourites);
  if(storage.getItem(PERSONAL)!==before.names||storage.getItem(SAVED)!==before.saved)return false;
  // Save bookmarks first and undo only our own write if the larger private list exceeds quota.
  if(plan.bookmarks)storage.setItem(SAVED,saved);
  try{
    if(plan.added)storage.setItem(PERSONAL,names);
  }catch(error){
    if(plan.bookmarks&&storage.getItem(SAVED)===saved){
      if(before.saved===null)storage.removeItem(SAVED);
      else storage.setItem(SAVED,before.saved);
    }
    throw error;
  }
  return true;
}

export function showBackup({state,tr,open,esc,render,toast}){
  const button=(id,title)=>'<button type="button" class="text-button" data-backup="'+id+'">'+esc(title)+'</button>';
  const title=tr('Резервна копія','Local backup');
  open(title,'<section class="personal" id="localBackup">'+
    '<h3>'+tr('Пом’яник, іменини та вибране','Prayer list, name days and favourites')+'</h3>'+
    '<p>'+tr('Файл JSON містить імена й дати у відкритому вигляді. Збережіть його у приватній теці на пристрої. Кожен, хто має файл, зможе його прочитати.',
      'This JSON file contains names and dates in plain text. Save it to a private folder on your device. Anyone with the file can read it.')+'</p>'+
    button('export',tr('Зберегти копію','Save a copy'))+
    '<div class="personal-section"><p class="muted">'+tr('Перед відновленням перегляньте доповнення. Наявні записи збережуться. Розмір файлу до 2 МіБ.',
      'Review the additions before restoring. Existing entries are kept. Maximum file size 2 MiB.')+'</p>'+
    button('select',tr('Вибрати копію','Choose a backup'))+
    '<input id="backupFile" type="file" hidden style="display:none" accept=".json,application/json">'+
    '<div id="backupPreview"></div><p class="personal-error" id="backupStatus" role="status"></p></div></section>','backup');
  const root=document.querySelector('#dialog #localBackup');
  const file=root.querySelector('#backupFile'),preview=root.querySelector('#backupPreview'),status=root.querySelector('#backupStatus');
  const action=key=>root.querySelector('[data-backup="'+key+'"]');
  const failure=()=>{status.textContent=tr('Перевірте формат, обсяг файлу та вільне місце. Дозволено до 500 імен і 512 вибраних дат.',
      'Check the file format, size and available space. Up to 500 names and 512 favourites are supported.')};
  let generation=0;
  function cancel(){
    generation++;preview.replaceChildren();file.value='';status.textContent='';
  }
  action('export').onclick=()=>{
    try{
      const bytes=encodeBackup(snapshot(localStorage).data);
      const url=URL.createObjectURL(new Blob([bytes],{type:'application/json'}));
      const link=document.createElement('a');
      link.href=url;link.download='calendar-backup.json';
      try{root.appendChild(link);link.click()}finally{link.remove();setTimeout(()=>URL.revokeObjectURL(url),30000)}
    }catch{failure()}
  };
  action('select').onclick=()=>{cancel();file.click()};
  file.onchange=async()=>{
    const item=file.files?.[0];
    cancel();
    const token=generation;
    if(!item)return;
    if(!item.size||item.size>BACKUP_LIMIT)return failure();
    try{
      const raw=await item.arrayBuffer();
      if(generation!==token||!root.isConnected)return;
      const before=snapshot(localStorage);
      const plan=mergeBackup(before.data,parseBackup(raw));
      const {added,bookmarks,duplicates,conflicts}=plan;
      const labels={health:tr('За здоров’я','For health'),repose:tr('За упокій','For repose'),nameday:tr('Іменини','Name day')};
      const sample=plan.data.entries.slice(before.data.entries.length,before.data.entries.length+5);
      preview.innerHTML='<section class="personal-section"><h3>'+tr('Перегляд доповнень','Review additions')+'</h3>'+
        '<p>'+tr('Нових записів · ','New entries · ')+added+'</p>'+
        (sample.length?'<ul>'+sample.map(e=>'<li>'+esc(e.name)+' · '+labels[e.type]+'</li>').join('')+'</ul>':'')+
        (added>5?'<p>'+tr('Ще ','And ')+(added-5)+'</p>':'')+
        '<p>'+tr('Нових вибраних дат · ','New favourites · ')+bookmarks+'</p>'+
        '<p class="muted">'+tr('Повторних записів · ','Duplicate entries · ')+duplicates+'<br>'+
        tr('Розбіжностей · ','Conflicting entries · ')+conflicts+'</p>'+
        '<p>'+tr('Наявні записи мають перевагу. Додамо лише нові записи.','Existing records take precedence. Only new items will be added.')+'</p>'+
        '<div class="personal-controls">'+(added+bookmarks?button('apply',tr('Додати нові записи','Add new items')):'')+
        button('cancel',tr('Скасувати','Cancel'))+'</div></section>';
      action('cancel').onclick=()=>{cancel();action('select').focus()};
      if(added+bookmarks)action('apply').onclick=()=>{
        if(generation!==token||!root.isConnected)return;
        try{
          if(!applyBackup(localStorage,before,plan)){
            cancel();
            status.textContent=tr('Список змінився. Відкрийте файл знову.','The list has changed. Reopen the file.');
            return;
          }
        }catch{failure();return}
        state.saved=plan.data.favourites;
        cancel();render();
        const success=tr('Нові записи додано','New items added');
        status.textContent=success;toast(success);
      };
      preview.scrollIntoView({block:'nearest'});
      action('cancel').focus({preventScroll:true});
    }catch{if(token===generation)failure()}
  };
}
