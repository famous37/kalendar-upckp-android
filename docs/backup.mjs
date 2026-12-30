import {dietKey} from './fasting.mjs';
import {ALERT_KEY,lastAlerts,validAlerts,parishKey} from './alerts.mjs';
import {sanitiseLayout} from './day-layout.mjs';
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

const DAILY='upckp_daily_v2',LAYOUT='upckp_day_layout_v1',ANDROID='upckp_android_display_v2';
const minutes=n=>Number.isInteger(n)&&n>=0&&n<1440;
const clock=n=>[Math.floor(n/60),n%60].map(v=>String(v).padStart(2,'0')).join(':');
const bool=v=>typeof v==='boolean';
function validDaily(d){
  return (exactKeys(d,['minutes'])||exactKeys(d,['minutes','enabled'])&&bool(d.enabled))&&minutes(d.minutes);
}
function daily(storage){
  try{const d=JSON.parse((storage||localStorage).getItem(DAILY));if(validDaily(d))return d}catch{}
  return {minutes:480};
}
export function dailyTime(){return clock(daily().minutes)}
export function rememberDaily(value){
  if(minutes(value))try{localStorage.setItem(DAILY,JSON.stringify({...daily(),minutes:value}))}catch{}
}
const settingsKeys=['language','style','church','theme','scale','order','hidden','evening','minutes'];
// This is the selected church date, independent of the ICS reminder.
const PARISH='upckp_parish_date';
const parishLabel=n=>parishKey(Math.floor(n/100),n%100);
const validParishDate=n=>Number.isInteger(n)&&(n===0||!!parishLabel(n));
function validateOptions({settings:s,daily:d,alerts:a}){
  requireValid(validDaily(d)&&validAlerts(a));
  requireValid(s&&typeof s==='object'&&!Array.isArray(s));
  const keys=[...settingsKeys];
  if(Object.hasOwn(s,'decor')||Object.hasOwn(s,'seasonal')){
    requireValid(bool(s.decor)&&bool(s.seasonal));keys.push('decor','seasonal');
  }
  if(Object.hasOwn(s,'hideDiet')){requireValid(bool(s.hideDiet));keys.push('hideDiet')}
  if(Object.hasOwn(s,'parish_date')){requireValid(validParishDate(s.parish_date));keys.push('parish_date')}
  requireValid(exactKeys(s,keys));
  requireValid(['system','uk','en'].includes(s.language)&&['julian','revised','gregorian'].includes(s.style)&&
    ['auto','light','dark','black'].includes(s.theme)&&bool(s.church)&&bool(s.evening)&&minutes(s.minutes)&&
    Number.isInteger(s.scale)&&s.scale>=85&&s.scale<=150&&s.scale%5===0);
  const sections=sanitiseLayout(null).order;
  for(const keys of [s.order,s.hidden])
    requireValid(Array.isArray(keys)&&keys.length<=sections.length&&new Set(keys).size===keys.length&&keys.every(k=>sections.includes(k)));
  requireValid(s.order.length===sections.length);
  return {settings:s,daily:d,alerts:a};
}
export function fullBackup(storage){
  const read=(name,fallback)=>JSON.parse(storage.getItem('upckp_'+name))??fallback;
  const settings={language:read('lang','system'),style:read('style','julian'),church:read('church',true),
    theme:read('theme','auto'),scale:read('scale',100),
    ...sanitiseLayout(JSON.parse(storage.getItem(LAYOUT)),read('icons',true))};
  // Omit absent preferences so an older or unset device cannot erase a choice.
  const localValue=k=>{try{return JSON.parse(storage.getItem(k))}catch{return null}};
  const diet=localValue(dietKey),feast=localValue(PARISH);
  if(bool(diet))settings.hideDiet=diet;
  if(validParishDate(feast))settings.parish_date=feast;
  const android=JSON.parse(storage.getItem(ANDROID));
  if(android)Object.assign(settings,{decor:android.decor,seasonal:android.seasonal});
  return {...snapshot(storage).data,version:2,...validateOptions({settings,daily:daily(storage),alerts:lastAlerts(storage)})};
}

export function parseBackup(bytes){
  requireValid(bytes.byteLength>0&&bytes.byteLength<=BACKUP_LIMIT);
  const text=new TextDecoder('utf-8',{fatal:true}).decode(bytes);
  const data=JSON.parse(text);
  const keys=['format','version','entries','favourites'],v2=data?.version===2;
  if(v2)keys.push('settings','daily','alerts');
  requireValid(exactKeys(data,keys)&&data.format===format&&(v2||data.version===1));
  const result=portable(data.entries,data.favourites);
  if(v2)Object.assign(result,{version:2},validateOptions(data));
  // JSON.parse silently overwrites duplicate keys. The validated schema has
  // only flat records and primitive arrays inside the root. Count actual
  // key delimiters, skipping string contents (including escaped quotes).
  let fields=0,quoted=false;
  for(let i=0;i<text.length;i++){
    if(quoted&&text[i]==='\\')i++;
    else if(text[i]==='"')quoted=!quoted;
    else if(!quoted&&text[i]===':')fields++;
    // Android reads decimal integers. Reject fractional and exponential
    // notation before a rounded version or day can pass as a valid integer.
    else if(!quoted&&(text[i]==='.'||(text[i]==='e'||text[i]==='E')&&/[0-9]/.test(text[i-1])))requireValid(false);
  }
  const extra=v2?[result.settings,result.daily,result.alerts].reduce((n,o)=>n+Object.keys(o).length,0):0;
  requireValid(fields===keys.length+6*result.entries.length+extra);
  // Match Android's PersonalEntry constructor before comparing imported rows.
  for(const row of result.entries){
    row.name=row.name.trim();
    row.saint=row.saint.trim();
  }
  return result;
}
export function encodeBackup(data){
  const value=portable(data.entries,data.favourites);
  requireValid(data.version===1||data.version===2);
  if(data.version===2)Object.assign(value,{version:2},validateOptions(data));
  const bytes=new TextEncoder().encode(JSON.stringify(value));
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
  return {options:incoming.version===2?validateOptions(incoming):null,data:portable(entries,[...favourites]),added:entries.length-local.entries.length,
    bookmarks:favourites.size-local.favourites.length,duplicates,conflicts};
}

export function snapshot(storage){
  const names=storage.getItem(PERSONAL),saved=storage.getItem(SAVED);
  const data=portable(names===null?[]:JSON.parse(names),saved===null?[]:JSON.parse(saved));
  const previous=new Map([[PERSONAL,names],[SAVED,saved]]);
  for(const k of ['lang','style','church','theme','scale','icons'].map(n=>'upckp_'+n).concat([LAYOUT,DAILY,ALERT_KEY,ANDROID,dietKey,PARISH]))
    previous.set(k,storage.getItem(k));
  return {names,saved,data,previous};
}
export function applyBackup(storage,before,plan,choice={}){
  const writes=new Map(),put=(key,value)=>writes.set(key,JSON.stringify(value));
  if(choice.records!==false){
    if(plan.bookmarks)put(SAVED,plan.data.favourites);
    if(plan.added)put(PERSONAL,plan.data.entries);
  }
  if(plan.options){
    const {settings:s,daily,alerts}=validateOptions(plan.options);
    if(choice.settings===true){
      put('upckp_lang',s.language);
      for(const k of ['style','church','theme','scale'])put('upckp_'+k,s[k]);
      put('upckp_icons',!s.hidden.includes('icons'));
      put(LAYOUT,{order:s.order,hidden:s.hidden,evening:s.evening,minutes:s.minutes});
      if(Object.hasOwn(s,'hideDiet'))put(dietKey,s.hideDiet);
      if(Object.hasOwn(s,'parish_date'))put(PARISH,s.parish_date);
      if(bool(s.decor))put(ANDROID,{decor:s.decor,seasonal:s.seasonal});
    }
    if(choice.daily===true)put(DAILY,daily);
    if(choice.alerts===true)put(ALERT_KEY,alerts);
  }
  const old=before.previous;
  for(const k of new Set([PERSONAL,SAVED,...writes.keys()]))if(storage.getItem(k)!==old.get(k))return false;
  const applied=[];
  try{
    for(const [k,v] of writes){storage.setItem(k,v);applied.push(k)}
  }catch(error){
    for(const k of applied.reverse())try{
      if(storage.getItem(k)===writes.get(k)){
        if(old.get(k)===null)storage.removeItem(k);else storage.setItem(k,old.get(k));
      }
    }catch{}
    throw error;
  }
  return true;
}
function previewOptions(plan,tr,esc){
  if(!plan.options)return '';
  const {settings:s,daily:d,alerts:a}=plan.options;
  const opt=(key,label,detail,checked=false)=>'<label style="display:block;margin:.8em 0"><input type="checkbox" style="width:1.25em;min-height:1.25em;vertical-align:middle" data-restore="'+key+'" '+(checked?'checked':'')+'> '+esc(label)+'<br><small>'+esc(detail)+'</small></label>';
  const on=b=>b?tr('увімкнено','on'):tr('вимкнено','off');
  const lang={uk:'Українська',en:'English',system:tr('Системна','System')};
  const style={julian:tr('Юліанський','Julian'),revised:tr('Новоюліанський','Revised Julian'),gregorian:tr('Григоріанський','Gregorian')};
  const theme={auto:lang.system,light:tr('Світла','Light'),dark:tr('Темна','Dark'),black:tr('Чорна','Black')};
  const cats=[a.great&&tr('Великі свята','Great feasts'),a.fasts&&tr('Пости','Fasts'),a.bookmarks&&tr('Вибране','Saved dates'),a.personal&&tr('За упокій','For repose'),
    (a.namedays??a.personal)&&tr('Іменини','Name days'),a.memorial&&tr('Поминальні суботи','Memorial Saturdays'),
    a.gospel&&tr('Євангеліє','Gospel'),a.parish&&tr('Храмове свято ','Parish feast ')+a.parish.slice(3)+'.'+a.parish.slice(0,2)].filter(Boolean);
  return '<h3>'+tr('Що відновити','Choose what to restore')+'</h3>'+
    (plan.added+plan.bookmarks?opt('records',tr('Додати нові записи та вибране','Add new entries and favourites'),'',true):'')+
    opt('settings',tr('Замінити оформлення, мову й вигляд дня','Replace display, language and day layout'),
      [lang[s.language],style[s.style],s.church?tr('Церковна дата','Church date'):tr('Цивільна дата','Civil date'),theme[s.theme],s.scale+'%',
        tr('Видимих розділів ','Visible sections ')+(6-s.hidden.length)+'/6',tr('Вечірній перегляд ','Evening preview ')+(s.evening?clock(s.minutes):on(false)),
        bool(s.hideDiet)?(s.hideDiet?tr('Відомості про їжу приховано','Dietary details hidden'):tr('Відомості про їжу показано','Dietary details shown')):'',
        validParishDate(s.parish_date)?tr('Храмове свято (церковна дата) · ','Parish feast (church date) · ')+
          (s.parish_date?parishLabel(s.parish_date).split('-').reverse().join('.'):tr('скасувати вибір','clear date')):''].filter(Boolean).join(' · '))+
    opt('daily',tr('Замінити час щоденного нагадування','Replace daily reminder time'),clock(d.minutes)+
      (bool(d.enabled)?' · Android '+on(d.enabled):'')+' · '+tr('Для сповіщень імпортуйте ICS окремо.','Import an ICS file separately to receive alerts.'))+
    opt('alerts',tr('Замінити параметри експорту ICS','Replace ICS export choices'),[clock(a.minutes),tr('Днів до події ','Days before ')+a.lead,...cats].join(' · '))+
    '<p class="muted">'+tr('Сповіщення не вмикаються автоматично. Для особистих дат щоразу потрібна згода.',
      'Alerts are never activated automatically. Personal dates require consent for each export.')+'</p>';
}

export function showBackup({state,tr,open,esc,render,toast,applySettings}){
  const button=(id,title)=>'<button type="button" class="text-button" data-backup="'+id+'">'+esc(title)+'</button>';
  const title=tr('Резервна копія','Local backup');
  open(title,'<section class="personal" id="localBackup">'+
    '<h3>'+tr('Пом’яник, іменини, вибране, налаштування й нагадування','Prayer list, name days, favourites, settings and reminders')+'</h3>'+
    '<p>'+tr('Календар зберігає записи в цьому браузері. Перш ніж очистити дані сайту, змінити браузер чи пристрій, збережіть копію.',
      'The calendar stores these records in this browser. Save a copy before clearing site data, switching browsers or changing devices.')+'</p>'+
    '<p>'+tr('Файл JSON не зашифровано. Кожен, хто має доступ до файлу, може прочитати імена й дати. Виберіть приватну теку без хмарної синхронізації.',
      'The JSON file is not encrypted. Anyone with the file can read the names and dates. Choose a private folder with cloud sync turned off.')+'</p>'+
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
      const bytes=encodeBackup(fullBackup(localStorage));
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
        previewOptions(plan,tr,esc)+
        '<div class="personal-controls">'+(plan.options?button('apply',tr('Застосувати вибране','Apply selection')):added+bookmarks?button('apply',tr('Додати нові записи','Add new items')):'')+
        button('cancel',tr('Скасувати','Cancel'))+'</div></section>';
      action('cancel').onclick=()=>{cancel();action('select').focus()};
      if(plan.options||added+bookmarks)action('apply').onclick=()=>{
        if(generation!==token||!root.isConnected)return;
        const choice=plan.options?Object.fromEntries([...preview.querySelectorAll('[data-restore]')].map(c=>[c.dataset.restore,c.checked])):{records:true};
        if(!Object.values(choice).some(Boolean)){
          status.textContent=tr('Виберіть, що відновити.','Choose what to restore.');return;
        }
        try{
          if(!applyBackup(localStorage,before,plan,choice)){
            cancel();
            status.textContent=tr('Дані змінилися. Відкрийте файл знову.','Data has changed. Reopen the file.');
            return;
          }
        }catch{failure();return}
        if(choice.records)state.saved=plan.data.favourites;
        if(choice.settings)applySettings?.(plan.options.settings);
        cancel();render();
        const success=tr('Вибрані дані відновлено','Selected data restored');
        status.textContent=success;toast(success);
      };
      preview.scrollIntoView({block:'nearest'});
      action('cancel').focus({preventScroll:true});
    }catch{if(token===generation)failure()}
  };
}
