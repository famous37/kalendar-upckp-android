import {dayFasting,buildFastingScreen,displayFast,hideDiet} from './fasting.mjs';
import {buildReadingScreen} from './readings-layout.mjs';
import {sourceTitle,aboutHtml,sourcesHtml,stagesHtml,artworkCreditsHtml,printCreditsHtml,sourceFallbackHtml,notices,loadSourceRegister,commentarySourcesHtml,historySourcesHtml,calendarArticleSourcesHtml,prayerEntrySourcesHtml} from './source-register.mjs';
import {attachWeekWidgets} from './week-widgets.mjs';
import {thoughtForDay,localizedThought} from './daily-thought.mjs';
import {quotation,share as shareQuote} from './daily-bible.mjs';
import {createPrayerbook} from './prayerbook.mjs';
import {inlineOffice} from './service-reader.mjs';
import {targets,localCopy,pairedCopy,combine,lifeHeading,lifeShareText,loadBundledLives} from './life-copy.mjs';
import {showOfflinePacks} from './offline-packs.mjs';
import {showPsalter} from './psalter.mjs';
import {linkDay,showSaintLibrary,dayLifeTarget} from './saint-library.mjs';
import {appendPatristic} from './patristic-reader.mjs';
import {showBulletin} from './bulletin.mjs';
import {showAlerts} from './alerts.mjs';
import {showAdvancedSearch} from './advanced-search.mjs';
import {dayContent,showDayLayout} from './day-layout.mjs';
import {showCard} from './share-card.mjs';
import {showBackup,dailyTime,rememberDaily} from './backup.mjs';
import {showGallery,artistEn,titleEn,century} from './gallery.mjs';
import {createOverview} from './overview.mjs';
import {hasReading, readPassageDetails, appendChapterLinks} from './scripture-reader.mjs';
import {createPersonal} from './personal.mjs';
import {dayHash,parseDay,nextFeasts,calendarInputDate,favoriteMatches,favoriteDates} from './day-links.mjs';
import {searchDays} from './calendar-search.mjs';
import {printForm,prayerPrintForm} from './print.mjs';
import {initialize as initializeAndroid,highlights,serviceTexts,psalterNotes,dailyPlan,psalmSets,psalterReadings,parishRange,parishQr,day as androidDay,details as androidDetails,readingPresentation,favoriteDate as androidFavoriteDate} from './android-engine.mjs';
import {feastTitles,systemLanguage,favoriteKey,feastEvents,convertDate,MIN_JDN,MAX_JDN,gJdn,jdnToGreg,encodeDate,styleDate,styleJdn,mdays,leap,easter,record,key,mod} from './calendar-core.mjs';
const WEB_VERSION='4.3.0';
const ICON={"book":"M12,6.1 Q7.3,3.1 2.3,5.1 V18.5 Q7.3,16.7 12,19.8 Q16.7,16.7 21.7,18.5 V5.1 Q16.7,3.1 12,6.1 Z M12,6.1 V19.8 M7.2,8 V14.5 M5.2,10.3 H9.2 M15.2,9.2 L18.5,8.6 M15.2,12.6 L18.5,12","cross_book":"M12,2.75 V21.25 M8.75,6 H15.25 M5,10 H19 M8.25,15 L15.75,18","day_cross":"M12,2.75 V21.25 M8.75,6 H15.25 M5,10 H19 M8.25,15 L15.75,18","month":"M6.5,4.6 H17.5 Q21,4.6 21,8.1 V17.4 Q21,21 17.5,21 H6.5 Q3,21 3,17.4 V8.1 Q3,4.6 6.5,4.6 Z M7.6,2.5 V6.6 M16.4,2.5 V6.6 M3,9.5 H21 M7.5,13.4 H8.1 M11.7,13.4 H12.3 M15.9,13.4 H16.5 M7.5,17 H8.1 M11.7,17 H12.3","settings":"M3,6 H7 M11,6 H21 M3,12 H13 M17,12 H21 M3,18 H6 M10,18 H21 M7,6 A2,2 0,1 0,11,6 A2,2 0,1 0,7,6 M13,12 A2,2 0,1 0,17,12 A2,2 0,1 0,13,12 M6,18 A2,2 0,1 0,10,18 A2,2 0,1 0,6,18","search":"M17.6,10.4 A7.2,7.2 0,1 1,3.2 10.4 A7.2,7.2 0,1 1,17.6 10.4 M15.6,15.6 L21,21","share":"M8.1,10.7 L15.9,6.2 M8.1,13.3 L15.9,17.8 M8.5,12 A2.75,2.75 0,1 1,3,12 A2.75,2.75 0,1 1,8.5,12 M21,4.9 A2.75,2.75 0,1 1,15.5,4.9 A2.75,2.75 0,1 1,21,4.9 M21,19.1 A2.75,2.75 0,1 1,15.5,19.1 A2.75,2.75 0,1 1,21,19.1","bookmark":"M8,3.2 H16 Q19,3.2 19,6.2 V20.1 Q19,21.4 17.9,20.7 L12,16.9 L6.1,20.7 Q5,21.4 5,20.1 V6.2 Q5,3.2 8,3.2 Z","bookmark_saved":"M8,3.2 H16 Q19,3.2 19,6.2 V20.1 Q19,21.4 17.9,20.7 L12,16.9 L6.1,20.7 Q5,21.4 5,20.1 V6.2 Q5,3.2 8,3.2 Z M8.6,10.5 L11,12.9 L15.6,8.2","calculator":"M7,2.8 H17 A3,3 0,0 1,20,5.8 V18.2 A3,3 0,0 1,17,21.2 H7 A3,3 0,0 1,4,18.2 V5.8 A3,3 0,0 1,7,2.8 Z M7.5,7 H16.5 M8,12 H10 M9,11 V13 M14,12 H16 M8,17 L10,19 M10,17 L8,19 M14,17 H16 M14,19 H16","close":"M6,6 L18,18 M18,6 L6,18","expand":"M9,3.5 H5 A1.5,1.5 0,0 0,3.5,5 V9 M15,3.5 H19 A1.5,1.5 0,0 1,20.5,5 V9 M20.5,15 V19 A1.5,1.5 0,0 1,19,20.5 H15 M9,20.5 H5 A1.5,1.5 0,0 1,3.5,19 V15","left":"M15,5 L8,12 L15,19","right":"M9,5 L16,12 L9,19"};
const $=s=>document.querySelector(s),esc=s=>String(s??'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
ICON.date_jump="M7,2.8V6M17,2.8V6M3.5,8.5H20.5M20.5,11V6.5Q20.5,4.5 18.5,4.5H5.5Q3.5,4.5 3.5,6.5V18.5Q3.5,20.5 5.5,20.5H11M16,13.5L20,17.5L16,21.5M12,17.5H20";
ICON.prayerbook='M6.5,3.4 H18.8 Q20.3,3.4 20.3,4.9 V18.2 H6.5 Q3.7,18.2 3.7,20 Q3.7,21 5.1,21 H20.3 M3.7,20 V6.2 Q3.7,3.4 6.5,3.4 M7,3.4 V18.2 M13.5,6.2 V15.6 M11.8,8.2 H15.2 M10,10.5 H17 M11.3,13.1 L15.7,14.9';
ICON.print='M6 8V3h12v5 M6 17H4a2 2 0 0 1-2-2v-5a2 2 0 0 1 2-2h16a2 2 0 0 1 2 2v5a2 2 0 0 1-2 2h-2 M6 14h12v7H6z M17.5 11h1 M9 17.5h6';
ICON.name_days='M5.8,3.4 H18.2 Q20.6,3.4 20.6,5.8 V18.2 Q20.6,20.6 18.2,20.6 H5.8 Q3.4,20.6 3.4,18.2 V5.8 Q3.4,3.4 5.8,3.4 Z M10.7,8.5 A2.2,2.2 0,1 1,6.3 8.5 A2.2,2.2 0,1 1,10.7 8.5 M5.8,16.6 V15.5 Q5.8,12.7 8.5,12.7 Q11.2,12.7 11.2,15.5 V16.6 M14.2,8.7 H17.9 M14.2,12.2 H17.9 M14.2,15.7 H17.9';
ICON.bible_quote='M12,6 Q7.5,3.2 2.8,5.2 V18.4 Q7.5,16.5 12,19.7 Q16.5,16.5 21.2,18.4 V5.2 Q16.5,3.2 12,6 Z M12,6 V19.7 M7.4,8.1 V14.5 M5.5,10.5 H9.3 M15.1,9.2 V11.4 L14.4,12.9 M18.4,9.2 V11.4 L17.7,12.9';
ICON.fathers_quote='M5.5,3.8 H18.5 Q21,3.8 21,6.3 V15.8 Q21,18.3 18.5,18.3 H12.3 L7.4,21 V18.3 H5.5 Q3,18.3 3,15.8 V6.3 Q3,3.8 5.5,3.8 Z M7.5,8.2 H10.6 V11.5 L8.6,13.4 M14,8.2 H17.1 V11.5 L15.1,13.4';
ICON.postcard='M4 4H20Q22 4 22 6V18Q22 20 20 20H4Q2 20 2 18V6Q2 4 4 4Z M2 16L8 10L15 17 M13 15L17 11L22 16 M16 8a1.25 1.25 0 1 1-2.5 0a1.25 1.25 0 1 1 2.5 0';
ICON.info='M21 12a9 9 0 1 1-18 0 9 9 0 1 1 18 0 M10.5 11.5H12V17 M10.5 17h3 M12 7.2v.5';
ICON.bell='M5 11a7 7 0 0 1 14 0v3l2 3H3l2-3z M10 20a2.5 2.5 0 0 0 4 0 M12 2v2';
ICON.download='M12 3v12 M7 10l5 5 5-5 M4 15v4a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-4';
const ico=n=>'<svg aria-hidden="true" viewBox="0 0 24 24"><path d="'+ICON[n]+'"/></svg>';
const tr=(u,e)=>state.lang==='en'?e:u,today=()=>{let d=new Date;return gJdn(d.getFullYear(),d.getMonth()+1,d.getDate())};
function read(k,d){try{return JSON.parse(localStorage.getItem('upckp_'+k))??d}catch{return d}}
function save(k,v){try{localStorage.setItem('upckp_'+k,JSON.stringify(v))}catch{}}
const queryLang=new URL(location.href).searchParams.get('lang');
const initialLanguage=['uk','en'].includes(queryLang)?queryLang:read('lang','system');
function syncLanguageLink(){
 const url=new URL(location.href);
 if(!url.searchParams.has('lang'))return;
 if(state.langPref==='system')url.searchParams.delete('lang');
 else url.searchParams.set('lang',state.lang);
 history.replaceState(history.state,'',url);
}
const state={lang:['uk','en'].includes(initialLanguage)?initialLanguage:systemLanguage(navigator.language),langPref:initialLanguage,style:read('style','julian'),theme:read('theme','auto'),scale:read('scale',100),church:read('church',true),icons:read('icons',true),saved:(Array.isArray(read('saved',[]))?read('saved',[]):[]).filter(x=>typeof x==='string'&&/^(?:\d{1,2}-\d{1,2}|pascha:(?:canon|-?\d{1,2}))$/.test(x)).map(x=>x.startsWith('pascha:')?x:x.split('-').map(y=>y.padStart(2,'0')).join('-')),j:today(),view:'day',month:jdnToGreg(today()).slice(0,2),q:''};
const prayerbook=createPrayerbook({state,tr,open,ico,close,back,print:options=>prayerPrintForm(state,open,tr,options)});
if(!['julian','revised','gregorian'].includes(state.style))state.style='julian';
let uk,en,credits,dialogOrigin;
let preferredStyle=state.style;
let observedToday=today(),followToday=true,rolloverTimer;
let pinnedDate=false,awaySince=0;
function resumeCalendar(){
 if(document.hidden){awaySince=Date.now();return}
 // Keep deep links, readings, drafts and short app switches undisturbed.
 const reset=awaySince&&Date.now()-awaySince>=60000&&!pinnedDate&&!$('#dialog').open&&
   matchMedia('(display-mode: standalone)').matches&&['day','month'].includes(state.view);
 awaySince=0;
 if(reset){
  const current=today();
  pickedMonthDay=null;state.j=current;state.month=jdnToGreg(current).slice(0,2);
  followToday=true;observedToday=current;updateAddress();render();scrollTo(0,0);
 }
 refreshToday();
}
function refreshToday(){
 clearTimeout(rolloverTimer);
 const now=new Date();
 const midnight=new Date(now.getFullYear(),now.getMonth(),now.getDate()+1);
 rolloverTimer=setTimeout(refreshToday,Math.min(60000,Math.max(80,midnight-now+50)));
 const j=today();
 if(observedToday===j||document.hidden||$('#dialog').open)return;
 // Keep explicit links, independently browsed months and unfinished forms intact.
 if((state.view==='search'&&document.activeElement?.id==='q')||(state.view==='prayerbook'&&document.activeElement?.hasAttribute('data-prayer-search')))return;
 const old=observedToday;
 observedToday=j;
 if(followToday&&state.j===old){
   if(state.month.join()===jdnToGreg(old).slice(0,2).join())state.month=jdnToGreg(j).slice(0,2);
   state.j=j;
   if(parseDay(location.hash))updateAddress();
 }
 render();
}
function watchToday(){
 document.addEventListener('visibilitychange',resumeCalendar);
 window.addEventListener('pageshow',e=>{
  refreshToday();
  if(e.persisted){
   const d=$('#dialog');
   if(d?.open&&d.dataset.panel==='settings'){
    for(const group of d.querySelectorAll('.pref-group[open]'))group.open=false;
    const body=d.querySelector('.dialog-body');if(body)body.scrollTop=0;
   }
  }
 });
 window.addEventListener('focus',refreshToday);
 $('#dialog').addEventListener('close',refreshToday);
 document.addEventListener('focusout',event=>{
  if((event.target.id==='q'||event.target.hasAttribute?.('data-prayer-search'))&&observedToday!==today())setTimeout(refreshToday,0);
 });
 refreshToday();
}
function updateAddress(){history.replaceState(null,'',dayHash(state.j,state.style))}
function shareUrl(){return new URL('./',location.href).href+dayHash(state.j,state.style)}
function sharedNotice(){
 if(preferredStyle===state.style)return '';
 return '<button class="result" data-action="restoreStyle"><span class="name">'+
   tr('Стиль за посиланням','Shared calendar style')+' · '+styleLabel()+'<small>'+
   tr('Повернути свій','Restore my style')+' · '+styleLabel(preferredStyle)+'</small></span>'+ico('right')+'</button>'
}
const locale=()=>state.lang==='en'?'en-GB':'uk-UA';
const monthNames=()=>state.lang==='en'?['January','February','March','April','May','June','July','August','September','October','November','December']:['січня','лютого','березня','квітня','травня','червня','липня','серпня','вересня','жовтня','листопада','грудня'];
const monthNom=()=>state.lang==='en'?monthNames():['Січень','Лютий','Березень','Квітень','Травень','Червень','Липень','Серпень','Вересень','Жовтень','Листопад','Грудень'];
const fd=(a,y=true)=>a[2]+' '+monthNames()[a[1]-1]+(y?' '+a[0]:'');
const weekday=j=>(state.lang==='en'?['Monday','Tuesday','Wednesday','Thursday','Friday','Saturday','Sunday']:['Понеділок','Вівторок','Середа','Четвер','П’ятниця','Субота','Неділя'])[mod(j,7)];
const styleLabel=(style=state.style)=>({julian:tr('Юліянський','Julian'),revised:tr('Новоюліянський','Revised Julian'),gregorian:tr('Григоріянський','Gregorian')}[style]);
const styleIndex=()=>['julian','revised','gregorian'].indexOf(state.style);
const recordCache=new Map();
let articles={};
const rec=j=>{const k=[j,state.style,state.lang].join(':');if(recordCache.has(k))return recordCache.get(k);let e=JSON.parse(androidDay(j,styleIndex(),state.lang));e.style=state.style;if(recordCache.size>=1500)recordCache.clear();recordCache.set(k,e);return e};
const overview=createOverview({state,tr,open,esc,rec,exactTitles,styleLabel,fd,weekday,androidDay,androidDetails,hasReading});
const personal=createPersonal({state,tr,open,esc,rec,fd,render,dayHeader,
 recForStyle:(j,s)=>JSON.parse(androidDay(j,['julian','revised','gregorian'].indexOf(s),state.lang))});
function personalLink(e){
 const events=[...new Set(personal.onDay(e.j))];
 return events.length?'<p class="personal-day">'+events.map(esc).join('<br>')+'</p>':'';
}
let livesByDate={},lives={uk:Object.create(null),en:Object.create(null)},lifeAliases=new Map(),lifePeriods=Object.create(null),lifeEditions=Object.create(null),lifeErrata=Object.create(null);
const lifeFull={uk:new Set(),en:new Set()};
const lifeBundles=new Map(),personalLifeKeys={uk:new Set(),en:new Set()};
function ensureLives(lang=state.lang){
 if(!lifeBundles.has(lang)){
  const pending=loadBundledLives(lang).then(({articles,index})=>{
   for(const [key,lines] of Object.entries(articles)){
    if(!personalLifeKeys[lang].has(key))lives[lang][key]=lines;
    lifeFull[lang].add(key);
   }
   return index;
  }).catch(()=>{lifeBundles.delete(lang);return null});
  lifeBundles.set(lang,pending);
 }
 return lifeBundles.get(lang);
}
function mergeLifeCopy(language,copy){
 combine(lives[language],copy,lifeAliases);
 for(const key of Object.keys(copy))for(const id of lifeAliases.get(key)??[]){
  personalLifeKeys[language].add(id);
  lifeFull[language].add(id);
 }
}
function lifeContent(key,lang=state.lang){
 const id=lifeEditions[key]||key;
 const original=lives[lang][key];
 if(!Array.isArray(original)||original.length<2)return null;
 return {lines:lifeErrata[id]?.[lang]||original,period:lifePeriods[id]?.[lang==='en'?1:0]||'',complete:lifeFull[lang].has(key)};
}

function restoreLives(){
 open(tr('Житія офлайн','Offline lives'),'<p>'+tr('Виберіть двомовну збірку житій або збірку українською.','Choose a bilingual collection of lives or one in English.')+
 '</p><input id="lifeFile" type="file" accept=".json,application/json" hidden><button class="result" id="pickLifeFile">'+tr('Відкрити збірку','Open collection')+
 '</button><p role="status" id="lifeResult"></p>','reader');
 const language=state.lang,file=$('#lifeFile'),pick=$('#pickLifeFile'),result=$('#lifeResult');
 pick.onclick=()=>file.click();
 file.onchange=async()=>{
  const input=file.files[0];if(!input)return;
  pick.disabled=true;
  try{
   if(input.size>48*1024*1024)throw Error();
   const parsed=JSON.parse(await input.text());
   if(parsed?.format==='upckp-pair-1'){
    const saved=await pairedCopy(lifeAliases,parsed);
    for(const lang of ['uk','en'])mergeLifeCopy(lang,saved[lang]);
    result.textContent=tr('Збережено обидві мови','Both languages saved');
    return;
   }
   const copy=await localCopy(lifeAliases,parsed,language);
   mergeLifeCopy(language,copy);
   result.textContent=tr('Збережено житій · ','Lives saved · ')+Object.keys(copy).length;
  }catch{result.textContent=tr('Не вдалося відкрити збірку. Попередні тексти збережено.','Could not open this copy. Your previous lives are safe.')}
  finally{pick.disabled=false;file.value=''}
 };
}
async function shareLifeContent(content){
 const title=lifeHeading(content.lines[0],content.period),text=lifeShareText(content.lines,content.period);
 // An offline full life has no public external URL: share the text itself.
 if(navigator.share)try{
  await navigator.share({title,text});return;
 }catch(error){if(error?.name==='AbortError')return;}
 try{
  await navigator.clipboard.writeText(text);toast(tr('Текст скопійовано','Text copied'));return;
 }catch{}
 open(tr('Поділитися','Share'),'<textarea aria-label="'+esc(tr('Текст житія','Life text'))+'" readonly style="width:100%;min-height:240px">'+esc(text)+'</textarea>','reader');
}
async function openLife(key,includeDay=true,lang=state.lang){
 const titleLabel=tr('Житіє','Life of the saint');
 open(titleLabel,'<div role="status" id="openingLife">'+tr('Відкриваємо житіє…','Opening life…')+'</div>','life');
 const pending=$('#openingLife');
 await ensureLives(lang);
 if(!pending.isConnected)return;
 const content=lifeContent(key,lang);
 if(!content){
  pending.textContent=tr('Не вдалося відкрити житіє. Перевірте, чи доступна офлайн-збірка.','Could not open this life. Check that the offline collection is available.');
  const retry=document.createElement('button');
  retry.className='result';retry.textContent=tr('Спробувати знову','Retry');
  retry.onclick=()=>openLife(key,includeDay,lang);
  pending.after(retry);return;
 }
 const [title,...paragraphs]=content.lines,period=content.period;
 let context='';
 if(includeDay){
  const e=rec(state.j),primary=state.church?e.old:e.civil,other=state.church?e.civil:e.old;
  const date=esc(weekday(e.j)+' · '+fd(primary)+(state.church?' · '+styleLabel():''));
  const second=encodeDate(primary)===encodeDate(other)?'':
   '<div class="muted">'+esc((state.church?tr('Цивільна дата','Civil date'):styleLabel())+' · '+fd(other))+'</div>';
  context='<div class="life-date">'+date+second+'</div>';
 }
 const periodHeading=period&&!title.endsWith(' · '+period)?
  ' <span aria-hidden="true">·</span> <span class="life-period">'+esc(period)+'</span>':'';
 open(titleLabel,'<article class="day-life">'+context+'<div lang="'+lang+'"><h3>'+
  esc(title)+periodHeading+'</h3>'+paragraphs.map(t=>'<p>'+esc(t)+'</p>').join('')+'</div></article>','life');
 const label=content.complete?tr('Поділитися житієм','Share life'):tr('Поділитися нарисом','Share profile');
 const share=document.createElement('button');
 share.type='button';share.className='icon-button life-share';share.title=label;
 share.setAttribute('aria-label',label);
 share.innerHTML=ico('share');
 share.onclick=()=>shareLifeContent(content);
 const alternate=document.createElement('button');
 alternate.type='button';alternate.className='icon-button life-language';
 alternate.textContent=lang==='uk'?'EN':'UA';
 alternate.setAttribute('aria-label',lang==='uk'?tr('Читати англійською','Read in English'):tr('Читати українською','Read in Ukrainian'));
 alternate.onclick=()=>openLife(key,includeDay,lang==='uk'?'en':'uk');
 $('#dialog .dialog-head [data-action=close]').before(alternate,share);
 watchHeader($('#dialog'));
}
function lifeTarget(e,name){
 return dayLifeTarget(livesByDate,e.old,name,e.style??state.style);
}
function sameLife(e,first,second){
 if(!first||!second)return false;
 const id=lifeTarget(e,first);
 return first===second||(typeof id==='string'&&id===lifeTarget(e,second));
}
function lifeText(e,name){
 const link=lifeTarget(e,name);
 if(!link)return esc(name);
 const parts=Array.isArray(link)?link:[[0,link]];
 return parts.map(([offset,id],i)=>{
  const label=esc(name.slice(offset,parts[i+1]?.[0])
   .replace('СВЯТИТЕЛЯ МИКОЛАЯ, АРХИЄПИСКОПА МИР ЛIКIЙСЬКИХ, ЧУДОТВОРЦЯ','Святителя Миколая, архиєпископа Мир Лікійських, чудотворця')
   .replace('ПЕРЕНЕСЕННЯ МОЩЕЙ СВЯТИТЕЛЯ I ЧУДОТВОРЦЯ МИКОЛАЯ З МИР ЛIКIЙСЬКИХ У М. БАР','Перенесення мощей святителя і чудотворця Миколая з Мир Лікійських до Барі'));
  return '<button type="button" class="life" data-action="life:'+esc(id.replace(/^@/,''))+'">'+label+'</button>';
 }).join('');
}
function saintRow(e,name){
 return '<div class="saint"><span>'+lifeText(e,name)+'</span></div>';
}
function exactTitles(e){return e.moving||e.feast||e.fixedSaint?(e.titles||feastTitles(e)):[]}
function exactFavorite(e){return e.favorite||favoriteKey(e)}
const firstFavorite=(k,j)=>androidFavoriteDate(k,j,styleIndex(),state.lang);
const matchesSaved=(k,e)=>favoriteMatches(k,e,exactFavorite(e),state.style,firstFavorite);
function savedRows(){
 const dates=favoriteDates(state.saved,state.j,state.style,firstFavorite);
 return dates.length?dates.map(j=>{const e=rec(j);return result(e,exactTitles(e).join(' · ')||e.saints[0]||fd(e.old))}).join(''):'<p class="muted">'+tr('Збережених дат немає.','No saved dates.')+'</p>';
}
function dayHeader(j){
 const e=rec(j),same=encodeDate(e.civil)===encodeDate(e.old);
 const civil=tr('Цивільна дата','Civil date'),church=styleLabel();
 const primary=state.church?e.old:e.civil,secondary=state.church?e.civil:e.old;
 return '<div class="selected-day"><strong>'+esc(weekday(j))+'</strong>'+
   '<div>'+esc((same||state.church?church:civil)+' · '+fd(primary))+'</div>'+
   (same?'':'<div class="muted">'+esc((state.church?civil:church)+' · '+fd(secondary))+'</div>')+
   exactTitles(e).map(t=>'<p>'+esc(t)+'</p>').join('')+'</div>';
}
function parishSetting(){
 const e=rec(state.j),parish=read('parish_date',0),key=e.old[1]*100+e.old[2];
 const current=parish?' · '+esc(fd([2000,Math.floor(parish/100),parish%100],false)):'';
 return '<details class="parish-setting"><summary>'+tr('Храмове свято','Parish feast')+current+'</summary>'+
    (parish===key?'':'<button type="button" class="text-button" data-action="parishDate:'+e.j+'">'+
    tr('Вибрати цей день','Use the selected day')+'<br>'+esc(styleLabel()+' · '+fd(e.old))+
    (encodeDate(e.old)===encodeDate(e.civil)?'':'<br>'+tr('Цивільна дата','Civil date')+' · '+esc(fd(e.civil)))+'</button>')+
    (parish?'<button type="button" class="text-button" data-action="parishClear:'+e.j+'">'+tr('Скасувати вибір','Clear date')+'</button>':'')+'</details>';
}
function openRubrics(j=state.j){
 const plan=JSON.parse(readingPresentation(j,styleIndex(),state.lang));
 const kathismas=JSON.parse(psalterReadings(j,styleIndex(),state.lang)).length>0;
 const content=buildReadingScreen(plan,{tr,esc,ico,j,kathismas});
 open(tr('Читання дня','Daily readings'),'<article class="rubrics reading-screen">'+dayHeader(j)+content+'<button class="result" data-action="fasting:'+j+'"><span class="name">'+tr('Піст і настанови','Fasting and guidance')+'</span>'+ico('right')+'</button></article>','rubrics');
}
async function passage(text){
 const lang=state.lang;
 open(tr('Святе Письмо','Holy Scripture'),'<article class="rubrics"><h3>'+esc(text)+'</h3><section aria-live="polite" id="verses">'+tr('Відкриваємо читання…','Opening reading…')+'</section></article>','passage');
 const node=$('#verses');
 const context=await readPassageDetails(text,lang);
 const {sections}=context;
 if(!node.isConnected)return;
 if(!sections.length){
   node.textContent=tr('Це читання не вдалося точно зіставити з вибраним виданням.','This reading could not be matched exactly in the selected edition.');
   appendChapterLinks(node,context,lang);
   return;
 }
 node.innerHTML=sections.map(s=>'<h4>'+esc(s.heading)+'</h4>'+s.verses.map(([v,t])=>
  '<p><span class="verse-label">'+esc(v)+'</span> '+esc(t)+'</p>').join('')).join('')+
  '';
 appendChapterLinks(node,context,lang);
 void appendPatristic(node,text,lang,sections);
}
function articleBlock(b){if(b.kind==='sources'||b.kind==='h3'&&/^(Джерела та рекомендована література|Sources and recommended reading)$/.test(b.text)||b.kind==='p'&&/^(Дата укладання|Survey compiled)/.test(b.text))return '';if(b.kind==='h3')return '<h3>'+esc(b.text)+'</h3>';if(b.kind==='p'||b.kind==='aside')return '<p class="'+(b.kind==='aside'?'article-quote':'')+'">'+esc(b.text)+'</p>';if(b.kind==='table')return '<div class="article-table"><table><thead><tr>'+b.headers.map(h=>'<th>'+esc(h)+'</th>').join('')+'</tr></thead><tbody>'+b.rows.map(r=>'<tr>'+r.map(c=>'<td>'+esc(c)+'</td>').join('')+'</tr>').join('')+'</tbody></table></div>';if(b.kind==='sources')return b.links.filter(x=>/^https?:\/\//.test(x.url)).map(x=>'<p><a target="_blank" rel="noopener noreferrer" href="'+esc(x.url)+'">'+esc(x.text)+'</a></p>').join('');return b.text?'<p>'+esc(b.text)+'</p>':''}
function article(index=-1){const a=articles[state.lang];if(!a)return;let body=index<0?'<h3>'+esc(a.title)+'</h3><p>'+esc(a.subtitle)+'</p><p>'+esc(a.author)+'</p>'+a.sections.map((s,i)=>'<button class="result" data-action="article:'+i+'"><span class="name">'+esc(i===4?tr('Висновки','Conclusions'):s.toc)+'</span>'+ico('right')+'</button>').join(''):'<button class="text-button" data-action="article">'+tr('Зміст','Contents')+'</button><h3>'+esc(index===4?tr('Висновки','Conclusions'):a.sections[index].title)+'</h3>'+a.sections[index].blocks.map(articleBlock).join('')+(index+1<a.sections.length?'<button class="text-button" data-action="article:'+(index+1)+'">'+tr('Наступний розділ','Next section')+'</button>':'');open(a.title,'<article class="rubrics">'+body+'</article>',index<0?'contents':'chapter')}
const companionArt={"101":["basil"],"104":["seventy_apostles","mark_evangelist","luke_evangelist","stephen","nicanor_deacon","timothy_apostle","onesimus_apostle","andronicus_apostle","jason_sosipater","carpus_apostle","aristarchus_pudens_trophimus"],"108":["gregory_wonderworker_kyiv_caves"],"130":["gregory_theologian","chrysostom"],"205":["theodosius_chernihiv"],"214":["michael_chernihiv_theodore"],"227":["titus_presbyter_kyiv_caves"],"313":["sabinus_martyr"],"503":["timothy_mavra","anthony_theodosius_chernihiv"],"506":["job_pochaiv"],"524":["nicetas_stolpnik"],"525":["third_finding_john"],"601":["agapitus_kyiv_caves"],"624":["nativity_john_baptist"],"630":["andrew","james_zebedee","john_theologian","thomas_apostle","matthew_evangelist","jude_apostle"],"710":["anthony_theodosius_chernihiv","anthony_kyiv_caves_svensk"],"723":["pochaiv_theotokos_vetka"],"728":["nicanor_deacon"],"730":["andronicus_apostle"],"801":["maccabees_seven"],"814":["theodosius_caves"],"816":["mandylion_translation"],"826":["vyshhorod_icon_meeting"],"828":["job_pochaiv","theodosius_caves","ignatius_kyiv_caves"],"902":["theodosius_caves","anthony_theodosius_chernihiv","anthony_kyiv_caves_svensk"],"908":["kursk_root","pochaiv_theotokos_vetka"],"909":["theodosius_chernihiv"],"920":["michael_chernihiv_theodore"],"928":["nikon_kyiv_caves","eustratius_kyiv_caves","agapitus_kyiv_caves","anthony_theodosius_chernihiv","nestor_chronicler","damian_kyiv_caves","jeremiah_kyiv_caves","matthew_kyiv_caves","anthony_kyiv_caves_svensk","gregory_wonderworker_kyiv_caves","titus_presbyter_kyiv_caves","nikon_dry_kyiv_caves","mark_theophilus_john_caves","spyridon_nicodemus_caves"],"1005":["damian_kyiv_caves","jeremiah_kyiv_caves","matthew_kyiv_caves"],"1014":["nazarius_companions"],"1027":["nestor_chronicler"],"1028":["terence_neonilla","job_pochaiv"],"1031":["spyridon_nicodemus_caves"],"1124":["catherine"],"1126":["alypius_stylite"],"1127":["kursk_root"],"1204":["john_damascus"],"1211":["nikon_dry_kyiv_caves"],"1220":["ignatius_kyiv_caves"],"1229":["mark_theophilus_john_caves"]};
function additionalIcon(e){
 if(!state.icons)return '';
 const ids=new Set([e.fixedArt,...(companionArt[100*e.old[1]+e.old[2]]||[])]);
 ids.delete(e.art);
 return [...ids].map(id=>credits.find(x=>x.id===id)).filter(Boolean).map(w=>'<button class="result related companion" data-action="plate:'+w.id+'"><img loading="lazy" width="58" height="72" alt="" src="./data/art/'+w.id+'.webp"><span class="name">'+esc(state.lang==='en'?titleEn(w):w.title)+'</span>'+ico('right')+'</button>').join('')
}

const btn=(action,icon,label)=>'<button type="button" class="icon-button" data-action="'+action+'" aria-label="'+esc(label)+'" title="'+esc(label)+'">'+ico(icon)+'</button>';
const nav=()=>[['day','book',tr('День','Day')],['month','month',tr('Місяць','Month')],['search','search',tr('Пошук','Search')],['saved','bookmark',tr('Вибране','Saved')],['prayerbook','prayerbook',tr('Молитовник','Prayer book')]].map(([v,i,l])=>'<button class="nav-button '+(state.view===v?'active':'')+'" data-view="'+v+'" aria-label="'+esc(l)+'" aria-current="'+(state.view===v?'page':'false')+'"><span class="glyph">'+ico(i)+'</span><span class="label">'+l+'</span></button>').join('');
function theme(){let t=state.theme==='auto'?(matchMedia('(prefers-color-scheme: dark)').matches?'dark':'light'):state.theme;document.documentElement.dataset.theme=t;document.documentElement.style.setProperty('--scale',Math.max(.85,Math.min(1.5,state.scale/100)));$('meta[name=theme-color]').content=t==='light'?'#f7f3eb':t==='black'?'#000000':'#161416';document.documentElement.lang=state.lang;
 const manifest=$('link[rel="manifest"]'),href=tr('./site.webmanifest','./site-en.webmanifest');
 if(manifest.getAttribute('href')!==href)manifest.setAttribute('href',href);
 document.title=tr('Церковний календар УПЦ КП','Orthodox Church Calendar · UOC-KP');
 $('meta[name=description]').content=tr('Церковний календар УПЦ КП. Свята, 1 675 житій святих, пости, читання дня, Псалтир, молитовник, ікони й календарі для друку.',
   'Orthodox feasts, 1,675 lives of saints, fasts, daily readings, Psalter, prayer book, icons and printable calendars.');
}
function setDate(j,live=false){if(!Number.isInteger(j)||j<MIN_JDN||j>MAX_JDN)return;pickedMonthDay=null;pinnedDate=false;followToday=live;positions.set(state.view,scrollY);positions.set('day',0);state.j=j;state.month=jdnToGreg(j).slice(0,2);state.view='day';updateAddress();render();scrollTo(0,0)}
const positions=new Map();
function view(v){
 const prev=state.view;
 if(v==='month'&&prev!=='month'){pickedMonthDay=null;state.month=jdnToGreg(state.j).slice(0,2)}
 positions.set(prev,scrollY);state.view=v;render();
 scrollTo(0,v===prev?0:positions.get(v)||0);
 if(v==='search'&&!state.q)$('#q').focus({preventScroll:true});
}
function saved(e){return state.saved.some(k=>matchesSaved(k,e))}
function quoteContext(){
 return {j:state.j,lang:state.lang,style:styleIndex(),highlights,tr};
}
function dayCitations(){
 const opts=quoteContext(),bible=quotation(opts);
 const scripture=bible&&{label:tr('Святе Письмо','Holy Scripture'),text:bible.text,source:bible.citation};
 const fathers=thoughtForDay(opts).then(row=>{
  const q=localizedThought(row,opts.lang);
  return q&&{label:tr('Святі Отці','Church Fathers'),text:q.quote,source:q.author+' · '+q.work,share:q.shareFull,
    credit:row.shareAttribution?q.shareFull.slice(q.full.length).trim():''};
 }).catch(()=>null);
 return {scripture,fathers};
}
function createCard(preset=null){
 showCard({state,tr,open,esc,credits,rec,exactTitles,styleLabel,fd,weekday,serviceTexts,styleIndex,preset,citations:dayCitations()});
}
async function dailyQuotes(){
 const {scripture,fathers}=dayCitations();
 open(tr('Святе Письмо й Отці Церкви','Scripture and the Church Fathers'),
   '<div id="dayQuotes"><small class="muted">'+esc(fd(jdnToGreg(state.j)))+'</small><div></div><div role="status">'+tr('Завантаження…','Loading…')+'</div></div>','quotes');
 const root=$('#dayQuotes');
 function fill(box,item){
  if(!box.isConnected)return;
  if(!item){box.textContent=tr('Цитата недоступна.','Quotation unavailable.');return}
  box.innerHTML='<h3>'+esc(item.label)+'</h3><blockquote>'+esc(item.text)+'</blockquote><p>'+esc(item.source)+'</p><div>'+
    '<button type="button" class="icon-button" data-quote-card aria-label="'+tr('Створити листівку','Create a card')+'">'+ico('postcard')+'</button>'+
    '<button type="button" class="icon-button" data-quote-share aria-label="'+tr('Поділитися','Share')+'">'+ico('share')+'</button></div>';
  box.querySelector('[data-quote-card]').onclick=()=>createCard(item);
  const share=box.querySelector('[data-quote-share]');
  share.onclick=()=>shareQuote(share,item.share||item.text+'\n\n'+item.source,tr);
 }
 fill(root.children[1],scripture);fill(root.children[2],await fathers);
}
function dayActions(){
 const actions=[
  ['article','info',tr('Церковні календарі','Church calendars')],
  ['pick','date_jump',tr('Перейти до дати','Go to date')],
  ['quotes','bible_quote',tr('Святе Письмо й Отці Церкви','Scripture and the Church Fathers')],
  ['dayCard','postcard',tr('Створити листівку','Create a card')],
  ['calculator','calculator',tr('Калькулятор свят','Feast calculator')],
  ['print','print',tr('Календар для друку · PDF','Printable calendar · PDF')],
  ['personal','name_days',tr('Пом’яник та іменини','Prayer list and name days')],
  ['share','share',tr('Поділитися','Share')]
 ];
 return '<div class="actions" role="group" aria-label="'+tr('Дії з календарем','Calendar tools')+'">'+actions.map(a=>btn(...a)).join('')+'</div>';
}
function day(){let e=rec(state.j),a=state.church?e.old:e.civil,b=state.church?e.civil:e.old,alt=encodeDate(a)!==encodeDate(b)?' · '+fd(b)+' · '+(state.church?tr('Цивільна дата','Civil date'):styleLabel()):'',names=[...new Set(e.saints)].filter(n=>n&&n!==e.note&&!sameLife(e,n,e.moving)&&!sameLife(e,n,e.feast||e.fixedSaint)),work=credits.find(x=>x.id===e.art);return '<div class="day-grid"><section class="day-main">'+sharedNotice()+'<div class="cover"><div class="cover-mark">'+ico('day_cross')+'</div><div class="cover-row"><button class="small" data-action="pick">'+esc(weekday(e.j)+alt)+'</button>'+btn('bookmark',saved(e)?'bookmark_saved':'bookmark',tr('Вибране','Bookmark'))+'</div><button class="cover-date" data-action="pick" aria-label="'+tr('Перейти до дати','Go to date')+'">'+esc(fd(a,false))+'</button><div class="small">'+esc((state.church?styleLabel():tr('Цивільний','Civil'))+' · '+a[0])+'</div></div><div class="day-switch">'+btn('prev','left',tr('Попередній день','Previous day'))+'<button data-action="today"'+(e.j===today()?' aria-current="date"':'')+'>'+tr('Сьогодні','Today')+(e.j===today()?'':' · '+fd(jdnToGreg(today()),false))+'</button>'+btn('next','right',tr('Наступний день','Next day'))+'</div>'+ ([e.moving?[e.movingCategory,e.moving]:null,(e.feast||e.fixedSaint)&&!sameLife(e,e.moving,e.feast||e.fixedSaint)?[e.fixedCategory,e.feast||e.fixedSaint]:null].filter(Boolean).map(([label,name])=>'<div class="band">'+esc(label)+'</div><h1 class="feast">'+lifeText(e,name)+'</h1>').join(''))+(e.note&&![e.feast,e.moving].includes(e.note)?'<p class="art-caption">'+esc(e.note)+'</p>':'') +(read('parish_date',0)===e.old[1]*100+e.old[2]?'<div class="band parish-mark">'+tr('Храмове свято','Parish feast')+'</div>':'')+dayContent({state,today,tr,esc,fd,ico,jdnToGreg,inline:j=>inlineOffice(j,{esc,dailyPlan,styleIndex,state,fd,rec,exactTitles,hasReading})},{
 icons:()=>(state.icons?(work?'<button class="art" style="--art-ratio:'+(work.width/work.height)+'" data-action="art" aria-label="'+tr('Відкрити ікону','Open icon')+'"><img src="./data/art/'+work.id+'.webp" alt="'+esc(state.lang==='uk'?work.title:titleEn(work))+'" width="'+work.width+'" height="'+work.height+'" decoding="async"></button>':''):'')+e.related.map(r=>'<button class="result related" data-j="'+r.j+'"><span class="name">'+esc(r.label)+'<small>'+esc(fd(styleDate(r.j,state.style))+(state.style==='gregorian'?'':' · '+fd(jdnToGreg(r.j))))+'</small></span>'+ico('right')+'</button>').join('') +additionalIcon(e),
 readings:()=>'<button class="result rubric-link" data-action="rubrics"><span class="name">'+tr('Читання дня і піст','Daily readings and fasting')+'</span>'+ico('right')+'</button>',
 service:()=>'',
 fasting:()=>dayFasting(e,{state,tr,esc,fd,ico,readingPresentation}),
 personal:()=>personalLink(e),
 saints:()=>'<section class="saints"'+(names.length?'':' hidden')+'><h2>'+tr('Святі та пам’яті дня','Saints and commemorations')+'</h2><div id="dailyLives"></div>'+names.map(name=>saintRow(e,name)).join('')+'</section>'
})+dayActions()+'</section><aside><section class="panel">'+monthHeader(true)+grid(true)+'</section><section class="panel upcoming"><h2>'+tr('Найближчі свята','Upcoming feasts')+'</h2>'+upcoming()+'</section></aside></div>'}
function monthHeader(mini){let [y,m]=state.month;return '<div class="month-head"><'+(mini?'h2':'h1')+'>'+'<button class="month-jump" data-action="pickMonth">'+esc(monthNom()[m-1]+' '+y)+'</button></'+(mini?'h2':'h1')+'><div>'+btn('monthPrev','left',tr('Попередній місяць','Previous month'))+btn('monthNext','right',tr('Наступний місяць','Next month'))+'</div></div>'}
let pickedMonthDay=null;
function monthSelection(){
 const [y,m]=state.month;
 for(const j of [pickedMonthDay,state.j,today()]){
  if(j==null)continue;
  const [year,month]=jdnToGreg(j);
  if(year===y&&month===m)return j;
 }
 return gJdn(y,m,1);
}
function monthDetail(){
 const j=monthSelection(),e=rec(j),same=encodeDate(e.old)===encodeDate(e.civil);
 const label=exactTitles(e).join(' · ')||e.saints[0]||e.note||weekday(j);
 const when=weekday(j)+' · '+(same?'':fd(e.old)+' · ')+fd(e.civil);
 return '<button class="month-detail" data-j="'+j+'"><span>'+esc(when)+'</span><strong>'+esc(label)+
    '</strong><span>'+tr('Відкрити день','Open day')+ico('right')+'</span></button>';
}
function monthTools(){
 return '<div id="monthSummary" aria-live="polite">'+monthDetail()+'</div>'+
   '<details class="month-key"><summary>'+ico('info')+tr('Умовні позначення','Calendar key')+'</summary><p>'+
   tr('Угорі — цивільна дата. Нижче подано церковну дату, якщо вона відрізняється. Ромбик позначає свято. Торкніться числа, щоб переглянути пам’яті дня.',
      'The civil date appears above the church date when the two differ. A diamond marks a feast. Select a date to see its commemorations.')+'</p></details>'+
   '<button class="result" data-action="calculator">'+ico('calculator')+'<span class="name">'+tr('Калькулятор церковних свят','Feast calculator')+'</span>'+ico('right')+'</button>';
}
function pickCalendarDay(button){
 const j=Number(button.dataset.monthDay);
 if(j===monthSelection()){setDate(j);return}
 pickedMonthDay=j;
 const [y,m]=jdnToGreg(j);
 if(y!==state.month[0]||m!==state.month[1]){
  state.month=[y,m];render();
  document.querySelector('[data-month-day="'+j+'"]')?.focus({preventScroll:true});
 }else{
  for(const cell of document.querySelectorAll('[data-month-day]')){
    cell.classList.toggle('selected',cell===button);cell.setAttribute('aria-pressed',String(cell===button));
  }
  $('#monthSummary').innerHTML=monthDetail();
 }
}
function grid(mini){let [y,m]=state.month,selection=mini?state.j:monthSelection(),first=gJdn(y,m,1),offset=mod(first,7),count=Math.ceil((offset+mdays(y,'gregorian')[m-1])/7)*7,week=state.lang==='en'?['Mo','Tu','We','Th','Fr','Sa','Su']:['Пн','Вт','Ср','Чт','Пт','Сб','Нд'];return '<div class="grid '+(mini?'mini':'')+'">'+week.map(w=>'<span class="week">'+w+'</span>').join('')+Array.from({length:count},(_,i)=>{let j=first-offset+i;if(j<MIN_JDN||j>MAX_JDN)return '<span class="cell out" aria-hidden="true"></span>';let e=rec(j),f=exactTitles(e).join(' · ');return '<button class="cell '+(e.civil[1]!==m?'out ':'')+(e.j===today()?'today ':'')+(e.j===selection?'selected ':'')+(f?'holiday':'')+'"'+(e.j===today()?' aria-current="date"':'')+(mini?' data-j="':' aria-pressed="'+(e.j===selection)+'" data-month-day="')+e.j+'" aria-label="'+esc(fd(e.civil)+' '+f)+'"><span class="number">'+e.civil[2]+'</span>'+ (encodeDate(e.old)!==encodeDate(e.civil)?'<span class="old">'+e.old[2]+'</span>':'')+(f?'<span class="event">'+esc(f)+'</span>':'')+'</button>'}).join('')+'</div>'}
function result(e,n){return '<button class="result" data-j="'+e.j+'"><span class="when">'+esc(fd(e.old,false))+'</span><span class="name">'+esc(n)+'<small>'+esc(fd(e.civil))+'</small></span>'+ico('right')+'</button>'}
function quickWeek(){
 const j=state.j,e=rec(j),w=credits.find(x=>x.id===e.art);
 const groups=[tr('До Пасхи','Pascha countdown'),tr('Пости на сім днів','Fasting · seven days'),tr('Найближчі великі свята','Upcoming great feasts'),tr('Євангеліє дня','Gospel of the day')];
 const html=groups.map((title,i)=>{
   const rows=JSON.parse(highlights(j,styleIndex(),state.lang,i+1)).map(text=>i===1?displayFast(text):text);
   if(!rows.length)return '';
   return '<h3>'+title+'</h3>'+rows.map(t=>i===3&&hasReading(t)?
    '<button type="button" class="scripture-ref" data-action="passage">'+esc(t)+'</button>':'<p>'+esc(t)+'</p>').join('');
 }).join('');
 const art=!w||!state.icons?'':'<h3>'+tr('Ікона дня','Icon of the day')+'</h3><button data-action="art" class="art"><img loading="lazy" style="max-height:38vh;object-fit:contain" src="./data/art/'+esc(w.id)+'.webp" alt="'+esc(state.lang==='en'?titleEn(w):w.title)+'"></button>';
 open(tr('Огляд тижня','Week at a glance'),'<article class="rubrics"><p>'+esc(weekday(j)+' · '+fd(e.civil))+'</p>'+html+'<section data-week-widgets></section>'+art+'</article>','week');
 attachWeekWidgets({root:document.querySelector('#dialog [data-week-widgets]'),j,lang:state.lang,style:styleIndex(),rec,tr,esc,fd,monthNom,androidDetails,highlights,open});
}
function upcoming(){
 return nextFeasts(state.j,MAX_JDN,rec,exactTitles).map(({e,label})=>result(e,label)).join('')||
 '<p class="muted">'+tr('Немає дальших дат у межах календаря.','No further dates in the calendar range.')+'</p>';
}
function target(k){if(k.startsWith('pascha:')){let y=jdnToGreg(state.j)[0],p=easter(y,state.style),v=k.slice(7),ann=styleJdn(y,3,25,state.style)-p,j=p+(v==='canon'?(state.style!=='gregorian'&&[-18,-17].includes(ann)?-19:-17):Number(v));return j>=MIN_JDN&&j<=MAX_JDN?j:null}let [m,d]=k.split('-').map(Number),y=styleDate(state.j,state.style)[0];if(m===2&&d===29&&!leap(y,state.style))d=28;return convertDate(y,m,d,state.style)}
function matches(){
 const rows=searchDays(state,{rec,exactTitles,jdnToGreg,gJdn,MIN_JDN,MAX_JDN});
 return '<p class="muted">'+(state.q.trim()?tr('Знайдено','Results')+' · '+rows.length:tr('Свята року','Feasts of the year'))+' · '+jdnToGreg(state.j)[0]+'</p>'+
 (rows.map(({e,label})=>result(e,label)).join('')||'<p class="muted">'+tr('Нічого не знайдено.','No results.')+'</p>');
}
let lastDay;
function render(){
 const gridDay=state.view==='day'?state.j:null;
 const step=lastDay!=null&&gridDay!=null?Math.sign(gridDay-lastDay):0;
 lastDay=gridDay;
 $('#app').style.setProperty('--day-entry',step*14+'px');
 const active=document.activeElement;
 const restore=active?.closest('nav')?.id;
 const control=active?.closest('#app button[data-action]');
 prayerbook.deactivate();theme();$('#brandText').textContent=state.view==='prayerbook'?tr('Молитовник','Prayer book'):tr('Церковний календар','Orthodox Church Calendar');$('#mark').innerHTML=ico('cross_book');$('#settings').innerHTML=ico('settings');$('#settings').setAttribute('aria-label',tr('Налаштування','Settings'));$('#language').textContent=state.lang==='en'?'UA':'EN';$('#language').setAttribute('aria-label',tr('Перемкнути на англійську','Switch to Ukrainian'));$('#desktopNav').innerHTML=nav();$('#mobileNav').innerHTML=nav();let a=$('#app');if(state.view==='day')a.innerHTML=day();else if(state.view==='month')a.innerHTML='<section class="wide panel">'+monthHeader(false)+grid(false)+monthTools()+'<button class="result" data-action="overview"><span class="name">'+tr('Огляд року','Year overview')+'<small>'+tr('Тижні, пости, стилі та ICS','Weeks, fasts, styles and ICS')+'</small></span>'+ico('right')+'</button></section>';else if(state.view==='search')a.innerHTML='<section class="wide"><h1>'+tr('Пошук святих і свят','Search saints and feasts')+'</h1><label class="search-field">'+ico('search')+'<input type="search" id="q" aria-label="'+tr('Пошук','Search')+'" value="'+esc(state.q)+'" placeholder="'+tr('Ім’я святого або назва свята','Saint or feast')+'"></label><button type="button" data-action="advanced" class="text-button">'+tr('Розширений пошук','Advanced search')+'</button><div id="results">'+matches()+'</div></section>';else if(state.view==='prayerbook'){a.innerHTML='<section class="wide prayerbook" id="prayerbook"></section>';void prayerbook.mount(a.querySelector('#prayerbook'))}else a.innerHTML='<section class="wide"><h1>'+tr('Вибране','Saved')+'</h1>'+savedRows()+'</section>';
 linkDay(document.getElementById('dailyLives'),state,tr,esc,fd);
 if(restore)$('#'+restore+' .active')?.focus({preventScroll:true});
 else if(control)document.querySelector('#app [data-action="'+control.dataset.action+'"]')?.focus({preventScroll:true});
}
const panelObserver=typeof ResizeObserver==='function'?new ResizeObserver(entries=>{
 for(const {target} of entries)if(target.isConnected&&target.offsetHeight)
  target.parentElement.style.setProperty('--panel-height',target.offsetHeight+'px');
}):null;
const parents=[];
function watchHeader(d){
 panelObserver?.disconnect();
 const head=d.querySelector('.dialog-head');
 d.style.setProperty('--panel-height',head.offsetHeight+'px');
 panelObserver?.observe(head);
}
function open(title,html,panel='form'){
 const d=$('#dialog');
 if(!d.open){dialogOrigin=document.activeElement;parents.length=0}
 else if((['prayerSections','prayerText'].includes(d.dataset.panel)&&panel==='prayerPrint')||(d.dataset.panel==='prayerSections'&&panel==='prayerText')||(d.dataset.panel==='reader'&&d.querySelector('#saintLibrary')&&['art','personal','life'].includes(panel))||(['gallery','week'].includes(d.dataset.panel)&&panel==='art')||(d.dataset.panel==='rubrics'&&['psalter','fasting'].includes(panel))||(d.dataset.panel==='psalter'&&panel==='kathisma')||(['rubrics','overview','week'].includes(d.dataset.panel)&&panel==='passage')||(d.dataset.panel==='quotes'&&panel==='share-card')||(d.dataset.panel==='settings'&&panel!=='settings')||(['about','sourceRegister','sourceStages','sourceScreenArt','sourcePrintArt','sourceCommentaries','sourceHistory','sourceCalendarArticle','sourcePrayerEntries'].includes(d.dataset.panel)&&d.dataset.panel!==panel&&['sourceRegister','sourceStages','sourceScreenArt','sourcePrintArt','sourceCommentaries','sourceHistory','sourceCalendarArticle','sourcePrayerEntries','sourceNotice','contents'].includes(panel))||(d.dataset.panel==='contents'&&['chapter','reader','sourceRegister'].includes(panel))){
  d.querySelector('#serviceReader')?.dispatchEvent(new Event('pause'));
  parents.push({nodes:[...d.childNodes],kind:d.dataset.kind,panel:d.dataset.panel,top:d.querySelector('.dialog-body').scrollTop,focus:document.activeElement});
 }
 d.dataset.panel=panel;
 d.classList.toggle('art-dialog',panel==='art');
 d.dataset.kind=panel==='prayerPrint'?'form':['psalter','kathisma','contents','chapter','rubrics','passage','week','life','fasting','prayerSections','prayerText'].includes(panel)?'reader':panel;
 d.setAttribute('aria-labelledby','dialogTitle');
 d.innerHTML='<div class="dialog-head">'+(parents.length?btn('back','left',tr('Назад','Back')):'')+
  '<h2 id="dialogTitle">'+esc(title)+'</h2>'+btn('close','close',tr('Закрити','Close'))+'</div><div class="dialog-body">'+html+'</div>';
 if(!d.open)d.showModal();
 watchHeader(d);
 d.querySelector('.dialog-body').scrollTop=0;
 d.querySelector('.dialog-head button').focus({preventScroll:true});
}
function leavePanel(){
 const d=$('#dialog');
 d.querySelector('#serviceReader')?.dispatchEvent(new Event('pause'));
 d.querySelector('#pdfForm')?.dispatchEvent(new Event('dispose'));
}
function back(){
 if(!parents.length){close();return}
 leavePanel();
 const d=$('#dialog'),parent=parents.pop();
 d.dataset.kind=parent.kind;d.dataset.panel=parent.panel;d.classList.toggle('art-dialog',parent.panel==='art');
 d.replaceChildren(...parent.nodes);
 d.querySelector('#serviceReader')?.dispatchEvent(new Event('resume'));
 d.querySelector('#prayerSections')?.dispatchEvent(new Event('prayerresume'));
 watchHeader(d);
 d.querySelector('.dialog-body').scrollTop=parent.top;
 parent.focus?.focus({preventScroll:true});
}
function close(){
 const d=$('#dialog');
 if(!d.open)return;
 leavePanel();parents.length=0;panelObserver?.disconnect();d.close();
 d.replaceChildren();
 if(dialogOrigin?.isConnected)dialogOrigin.focus({preventScroll:true});
}
function options(items,v){return items.map(([k,n])=>'<option value="'+k+'" '+(v===k?'selected':'')+'>'+esc(n)+'</option>').join('')}
function reminders(){
 open(tr('Щоденне нагадування','Daily reminder'),'<form id="remForm"><label>'+tr('Час за місцевим часом','Local time')+'<input type="time" required value="'+dailyTime()+'"></label><p>'+tr('Імпортуйте файл у календар пристрою один раз. Сповіщення залежать від його налаштувань.','Import the file once into your calendar app. Alerts depend on its settings.')+'</p><button class="paperBtn">'+tr('Зберегти нагадування .ics','Save reminder .ics')+'</button></form>');
 $('#remForm').onsubmit=ev=>{
 ev.preventDefault();const now=new Date(),clock=ev.target.querySelector('input').value.split(':');const start=new Date(now.getFullYear(),now.getMonth(),now.getDate(),+clock[0],+clock[1]);if(start<now)start.setDate(start.getDate()+1);
 const stamp=start.getFullYear()+[start.getMonth()+1,start.getDate()].map(n=>String(n).padStart(2,'0')).join('')+'T'+clock.join('')+'00';
 const name=tr('Церковний календар','Orthodox Church Calendar');
 const body=['BEGIN:VCALENDAR','VERSION:2.0','PRODID:-//Calendar//' + WEB_VERSION + '//EN','BEGIN:VEVENT','UID:calendar-daily@famous37.github.io','DTSTAMP:'+now.toISOString().replace(/[-:]/g,'').split('.')[0]+'Z','DTSTART:'+stamp,'DURATION:PT5M','RRULE:FREQ=DAILY','SUMMARY:'+name,'URL:'+location.origin+location.pathname,'DESCRIPTION:'+location.origin+location.pathname,'BEGIN:VALARM','TRIGGER:PT0M','ACTION:DISPLAY','DESCRIPTION:'+name,'END:VALARM','END:VEVENT','END:VCALENDAR',''].join('\r\n');
 const a=document.createElement('a');a.href=URL.createObjectURL(new Blob([body],{type:'text/calendar;charset=utf-8'}));a.download='calendar-reminder.ics';a.click();rememberDaily(+clock[0]*60 + +clock[1]);setTimeout(()=>URL.revokeObjectURL(a.href),60000)
 }
}
function offline(){showOfflinePacks({tr,open,credits})}
let installPrompt;
window.addEventListener('beforeinstallprompt',event=>{
 event.preventDefault();installPrompt=event;
 const entry=document.querySelector('[data-action="installWeb"]');
 if(entry)entry.hidden=false;
});
window.addEventListener('appinstalled',()=>{
 installPrompt=null;
 const entry=document.querySelector('[data-action="installWeb"]');
 if(entry)entry.hidden=true;
});
async function installWeb(){
 const prompt=installPrompt;
 if(!prompt)return;
 installPrompt=null;
 const entry=document.querySelector('[data-action="installWeb"]');
 if(entry)entry.hidden=true;
 await prompt.prompt();
}
function settings(){
 const field=(key,label,choices,value=state[key])=>
  '<label>'+label+'<select data-setting="'+key+'">'+options(choices,String(value))+'</select></label>';
 const expanded=new Set([...document.querySelectorAll('#dialog .pref-group[open]')].map(el=>el.dataset.group));
 const group=(id,icon,name,body)=>'<details data-group="'+id+'" class="pref-group"'+(expanded.has(id)?' open':'')+'><summary>'+ico(icon)+'<span>'+name+'</span>'+ico('right')+'</summary>'+body+'</details>';
 const tool=(action,icon,label)=>'<button type="button" class="pref-tool" data-action="'+action+'"'+
  (action==='offline'?' id="offlineArt"':action==='installWeb'&&!installPrompt?' hidden':'')+'>'+ico(icon)+'<span>'+label+'</span>'+ico('right')+'</button>';
 const calendar=field('style',tr('Календарний стиль','Calendar style'),['julian','revised','gregorian'].map(k=>[k,k==='gregorian'?tr('Григоріянський (фінська пасхалія)','Gregorian (Finnish Paschalion)'):styleLabel(k)]))+
  field('church',tr('Основна дата','Primary date'),[['true',tr('Церковна','Church')],['false',tr('Цивільна','Civil')]])+
  field('lang',tr('Мова','Language'),[['system',tr('За мовою системи','System default')],['uk','Українська'],['en','English']],state.langPref);
 const display=tool('dayLayout','book',tr('Вигляд дня','Day layout'))+
  field('theme',tr('Тема','Theme'),[['auto',tr('Системна','System')],['light',tr('Світла','Light')],['dark',tr('Темна','Dark')],['black',tr('Чорна','Black')]])+
  field('icons',tr('Ікони','Icons'),[['true',tr('Показувати','Show')],['false',tr('Приховати','Hide')]])+
  '<label class="font-control"><span>'+tr('Розмір шрифту','Text size')+' <output id="scaleValue">'+state.scale+'%</output></span><input type="range" min="85" max="150" step="5" data-setting="scale" value="'+state.scale+'"></label>';
 open(tr('Налаштування','Settings'),'<div class="preferences">'+
  group('calendar','month',tr('Календар і мова','Calendar and language'),calendar)+
  group('appearance','book',tr('Вигляд','Appearance'),display)+
  group('reminders','bell',tr('Нагадування і храмове свято','Reminders and parish feast'),
    tool('reminder','bell',tr('Щоденне нагадування','Daily reminder'))+
    tool('alerts','bell',tr('Вибрані нагадування','Selected reminders'))+parishSetting())+
  group('overview','month',tr('Огляди й дати','Overviews and dates'),tool('week','month',tr('Огляд тижня','Week at a glance'))+
    tool('overview','month',tr('Огляд року','Year overview'))+
    tool('compareDay','date_jump',tr('Порівняти вибраний день','Compare the selected day')))+
  group('library','book',tr('Житія, ікони та друк','Saints, icons and printing'),tool('synaxarion','book',tr('Синаксар','Synaxarion'))+
    tool('fullLives','book',tr('Усі житія · 1 675','All lives · 1,675'))+
    tool('gallery','book',tr('Галерея ікон','Icon gallery'))+
    tool('postcard','share',tr('Створити листівку','Create a card'))+
    tool('bulletin','print',tr('Парафіяльний вісник','Parish bulletin'))+
    tool('print','print',tr('Календар для друку · PDF','Printable calendar · PDF')))+
  group('files','bookmark',tr('Дані й довідка','Data and help'),tool('backup','bookmark',tr('Резервна копія','Local backup'))+
    tool('offline','download',tr('Матеріяли офлайн','Offline content'))+
    tool('installWeb','download',tr('Установити календар','Install calendar'))+
    tool('about','info',tr('Про застосунок','About the app'))+
    tool('article','book',tr('Церковні календарі','Church calendars'))+
    tool('restoreLives','book',tr('Імпортувати власну збірку житій','Import a personal collection of lives')))+
  '<footer class="muted">'+tr('Юліянський календар присвячено пам’яті Патріярха Філарета. Розробник: Василь Шлемко.','The Julian calendar is dedicated to the memory of Patriarch Filaret. Developer: Vasyl Shlemko.')+' · ' + WEB_VERSION + '<br><a href="./privacy-calendar.html">'+tr('Політика конфіденційности','Privacy policy')+'</a></footer></div>','settings');
}
function toast(s){let t=$('#toast');t.textContent=s;t.style.display='block';clearTimeout(toast.timer);toast.timer=setTimeout(()=>t.style.display='none',2300)}
let dateMonth=false,dateInputStyle='gregorian';
function dateDialog(monthOnly){
 dateMonth=monthOnly;dateInputStyle='gregorian';
 const j=monthOnly?Math.max(MIN_JDN,Math.min(MAX_JDN,gJdn(...state.month,1))):state.j;
 const [y,m,d]=jdnToGreg(j);
 open(tr('Перейти до дати','Go to date'),'<label>'+tr('Вхідний календар','Input calendar')+'<select id="dateStyle">'+options([['julian',tr('Юліянський','Julian')],['revised',tr('Новоюліянський','Revised Julian')],['gregorian',tr('Григоріянський','Gregorian')]],'gregorian')+'</select></label><div class="date-fields">'+[['dateYear',tr('Рік','Year'),y,9999],['dateMonth',tr('Місяць','Month'),m,12],['dateDay',tr('День','Day'),d,31]].map(([id,label,v,max])=>'<label>'+label+'<input type="number" inputmode="numeric" step="1" min="1" max="'+max+'" id="'+id+'" value="'+v+'"></label>').join('')+'</div><div id="dateComparison" aria-live="polite"></div><p class="muted">'+tr('До запровадження відповідного календаря дати є пролептичними. Пам’яті святих не є історичним реєстром.','Dates before a calendar’s introduction are proleptic. Commemorations are not historical records.')+'</p><button id="applyDate" class="text-button" data-action="applyDate">'+tr('Відкрити','Open')+'</button>');
 updateComparison();
}
function updateComparison(preserve=false){
 const fields=['dateYear','dateMonth','dateDay'].map(id=>$('#'+id)),style=$('#dateStyle').value;
 if(preserve&&style!==dateInputStyle){
  const values=fields.map(field=>Number(field.value));
  const converted=calendarInputDate(values,dateInputStyle,style);
  if(converted!==values)fields.forEach((field,i)=>{field.value=converted[i]});
 }
 dateInputStyle=style;
 const j=convertDate(...fields.map(field=>Number(field.value)),style),out=$('#dateComparison');
 $('#applyDate').disabled=j===null;
 if(j===null){out.textContent=tr('Некоректна дата або дата поза підтримуваним діапазоном.','Invalid date or date outside the supported range.');return null}
 out.innerHTML=[['julian',tr('Юліянський','Julian')],['revised',tr('Новоюліянський','Revised Julian')],['gregorian',tr('Григоріянський','Gregorian')]].map(([s,l])=>'<div class="date-result"><span>'+l+'</span><strong>'+esc(encodeDate(styleDate(j,s)))+'</strong></div>').join('');
 return j;
}
function calc(){let y=jdnToGreg(state.j)[0];open(tr('Калькулятор свят','Feast calculator'),'<div class="calc-controls"><label>'+tr('Рік','Year')+'<input id="calcYear" type="number" inputmode="numeric" step="1" min="1" max="9999" value="'+y+'"></label><label>'+tr('Календарний стиль','Calendar style')+'<select id="calcStyle">'+options(['julian','revised','gregorian'].map(s=>[s,styleLabel(s)]),state.style)+'</select></label></div><div id="calcResults" aria-live="polite"></div>');calcResults()}
function calcResults(){let y=Number($('#calcYear')?.value),s=$('#calcStyle')?.value,out=$('#calcResults');if(!Number.isInteger(y)||y<1||y>9999){out.textContent=tr('Введіть рік від 1 до 9999.','Enter a year from 1 to 9999.');return}out.innerHTML=feastEvents(y,s).map(e=>{const civil=jdnToGreg(e.j),church=styleDate(e.j,s),alt=encodeDate(civil)===encodeDate(church)?'':' · '+fd(church)+' ('+styleLabel(s)+')';return '<button class="result calc-event" data-j="'+e.j+'"><span class="name">'+esc(state.lang==='en'?e.en:e.uk)+'<small>'+esc(fd(civil)+alt)+'</small></span>'+ico('right')+'</button>'}).join('')}
async function lifeSources(root,read){
 const sources=await read('life-bibliography.json');
 if(!root.isConnected||!Array.isArray(sources))return;
 const details=document.createElement('details');details.className='life-sources';
 details.innerHTML='<summary>'+tr('Бібліографія житій','Bibliography of the lives')+' · '+sources.length+'</summary>'+
  '<input type="search" placeholder="'+tr('Назва або сайт','Title or website')+'" aria-label="'+tr('Пошук джерел','Search sources')+'"><div></div>';
 const input=details.querySelector('input'),list=details.querySelector('div');
 function filter(){
  const term=input.value.trim().toLowerCase(),items=term?sources.filter(row=>row.join(' ').toLowerCase().includes(term)):sources;
  list.replaceChildren();
  if(!items.length)list.textContent=tr('Нічого не знайдено.','No matches.');
  let offset=0;
  const next=document.createElement('button');next.type='button';next.className='text-button';next.textContent=tr('Показати ще','Show more');
  function append(){
   next.remove();
   for(const [label,site,url] of items.slice(offset,offset+40)){
    if(!url.startsWith('https://'))continue;
    const cite=document.createElement('a');cite.href=url;cite.target='_blank';cite.rel='noopener noreferrer';
    cite.textContent=label+' · '+site;list.append(cite);
   }
   offset+=40;
   if(items.length>offset)list.append(next);
  }
  next.onclick=append;append();
 }
 input.oninput=filter;details.ontoggle=()=>{if(details.open&&!list.childElementCount)filter()};root.prepend(details);
}
async function showSourcePanel(kind){
 const lang=state.lang;
 const headings={
  register:sourceTitle(lang),stages:tr('Поетапні джерельні реєстри','Stage-by-stage source registers'),
  screen:tr('Ікони на екрані','Screen artwork'),print:tr('Репродукції для друку','Print artwork'),
  commentaries:tr('Джерела святоотцівських тлумачень','Patristic commentary sources'),
  history:tr('Джерела церковної історії та житій','Church history and profile sources'),
  article:tr('Джерела та видання статті про календарі','Sources and edition of the calendar article'),
  prayers:tr('Джерела окремих молитов','Sources for individual prayers')
 };
 const panels={register:'sourceRegister',stages:'sourceStages',screen:'sourceScreenArt',print:'sourcePrintArt',commentaries:'sourceCommentaries',history:'sourceHistory',article:'sourceCalendarArticle',prayers:'sourcePrayerEntries'};
 open(headings[kind],'<div id="sourceRegisterBody" aria-live="polite"><p>'+tr('Завантаження…','Loading…')+'</p></div>',panels[kind]);
 const body=$('#sourceRegisterBody'),read=async file=>{const r=await fetch('./data/'+file);if(!r.ok)throw Error();return r.json()};
 try{
  let html;
  if(kind==='screen')html=artworkCreditsHtml(credits,lang,titleEn,artistEn);
  else if(kind==='commentaries')html=commentarySourcesHtml(await read('patristic-'+lang+'.json'),lang);
  else if(kind==='history'){const [h,p]=await Promise.all([read('church-history.json'),read('saints-starter.json')]);html=historySourcesHtml(h,p,lang)}
  else if(kind==='article')html=calendarArticleSourcesHtml(articles[lang],lang);
  else if(kind==='prayers'){const [book,lettering,overrides]=await Promise.all([read('prayerbook.json'),read('prayerbook-translit-uk.json'),read('prayerbook-reading-overrides.json')]);html=prayerEntrySourcesHtml(book,lettering,overrides,lang)}
  else{const data=await loadSourceRegister();html=kind==='register'?sourcesHtml(data,lang):kind==='stages'?stagesHtml(data,lang):printCreditsHtml(data,lang)}
  if(body.isConnected){body.innerHTML=html;if(kind==='history')void lifeSources(body,read).catch(()=>{})}
 }catch(error){if(body.isConnected){if(kind==='register')body.innerHTML=sourceFallbackHtml(lang);else body.textContent=tr('Не вдалося прочитати джерельний реєстр цього видання.','The source register for this edition could not be read.')}}
}
async function showSourceNotice(id){
 const spec=notices[id];
 if(!spec)return;
 open(spec.title[state.lang],'<pre id="sourceNoticeBody" class="rubrics" style="white-space:pre-wrap;overflow-wrap:anywhere;font:inherit" aria-live="polite">'+tr('Завантаження…','Loading…')+'</pre>','sourceNotice');
 const body=$('#sourceNoticeBody');
 try{
  const response=await fetch(spec.path);
  if(!response.ok)throw Error('Missing notice');
  const value=await response.text();
  if(!value.trim()||/text\/html/i.test(response.headers.get('content-type')||''))throw Error('Invalid notice');
  if(body.isConnected)body.textContent=value;
 }catch(error){if(body.isConnected)body.textContent=tr('Правовий текст недоступний у цьому виданні.','This notice is unavailable in this edition.')}
}
async function action(a){let e=rec(state.j);if(a==='installWeb')return installWeb();if(a==='restoreLives')return restoreLives();
 if(a==='about')return open(tr('Про застосунок','About the app'),aboutHtml(state.lang,WEB_VERSION),'about');
 if(a==='sourceRegister'||a==='lifeSources')return showSourcePanel('register');
 if(a==='sourceLifeStages')return showSourcePanel('stages');
 if(a==='sourceScreenArt')return showSourcePanel('screen');
 if(a==='sourcePrintArt')return showSourcePanel('print');
 if(a==='sourceCommentaries')return showSourcePanel('commentaries');
 if(a==='sourceHistory')return showSourcePanel('history');
 if(a==='sourceCalendarArticle')return showSourcePanel('article');
 if(a==='sourcePrayerEntries')return showSourcePanel('prayers');
 if(a==='fasting'||a.startsWith('fasting:')){
  const j=a==='fasting'?state.j:Number(a.slice(8)),plan=JSON.parse(readingPresentation(j,styleIndex(),state.lang)),e=rec(j);
  return open(tr('Піст і настанови','Fasting and guidance'),'<article class="rubrics fasting-screen">'+dayHeader(j)+buildFastingScreen(plan,e,{state,tr,esc,fd})+'</article>','fasting');
 }
 if(a==='quotes')return dailyQuotes();
 if(a.startsWith('sourceNotice:'))return showSourceNotice(a.slice(13));
 if(a.startsWith('parishDate:')||a.startsWith('parishClear:')){
 const j=+a.split(':')[1],date=rec(j).old,clear=a.startsWith('parishClear:');
 if(read('parish_date',0)&&!confirm(clear?tr('Скасувати вибір храмового свята?','Clear the parish feast?'):tr('Змінити дату храмового свята?','Replace the parish feast date?')))return;
 const value=clear?0:date[1]*100+date[2];save('parish_date',value);
 if(read('parish_date',0)!==value)alert(tr('Не вдалося зберегти дату.','Could not save the date.'));
 render();settings()
}else if(a.startsWith('psalter:'))showPsalter(+a.slice(8),{state,open,esc,tr,dayHeader,styleIndex,psalterNotes,psalmSets,psalterReadings});else if(a.startsWith('life:')){
 const id=a.slice(5),shelf=lives[state.lang],key=shelf['@'+id]?'@'+id:id;
 return openLife(key);
}else if(a==='synaxarion'||a==='fullLives')showSaintLibrary({allLives:a==='fullLives',ensureLives,profileKey:'',lifeTarget,saintRow,state,tr,open,esc,fd,styleLabel,credits,rec,dayHeader,addSaint:personal.addSaint,back,lifeContent,openFullLife:key=>openLife(key,false)});else if(a==='bulletin')showBulletin({state,tr,open,esc,fd,rec,exactTitles,styleLabel,weekday,toast,parishRange,parishQr,styleIndex});else if(a==='alerts')showAlerts({state,tr,open,esc,toast,rec,exactTitles,styleLabel,fd,androidFavoriteDate,styleIndex});else if(a==='advanced')showAdvancedSearch({state,tr,open,esc,fd,weekday,androidDetails,rec,styleLabel,exactTitles});else if(a==='dayLayout')showDayLayout({state,tr,open,render,back});else if(a==='week')quickWeek();else if(a==='postcard'||a==='dayCard')createCard();else if(a==='backup')showBackup({state,tr,open,esc,render,toast,applySettings:s=>{
  state.langPref=s.language;state.lang=s.language==='system'?systemLanguage(navigator.language):s.language;
  syncLanguageLink();void ensureLives();preferredStyle=state.style=s.style;state.church=s.church;state.theme=s.theme;state.scale=s.scale;
  state.icons=!s.hidden.includes('icons');
  close();updateAddress();
}});else if(a==='gallery')showGallery({credits,state,tr,open,esc,openArtwork,rec});else if(a.startsWith('serviceRead:'))openRubrics(Number(a.slice(12)));else if(a==='overview')overview.show();else if(a==='compareDay')overview.compare();else if(a==='personal')personal.show();else if(a==='restoreStyle'){state.style=preferredStyle;updateAddress();render()}else if(a==='print')printForm(state,open,tr);else if(a==='reminder')reminders();else if(a==='offline')offline();else if(a==='rubrics')openRubrics();else if(a==='back'||(a==='article'&&parents[parents.length-1]?.panel==='contents'))back();else if(a==='article')article();else if(a.startsWith('article:'))article(Number(a.slice(8)));else if(a==='close')close();else if(a==='today')setDate(today(),true);else if(a==='prev'||a==='next')setDate(state.j+(a==='prev'?-1:1));else if(a==='monthPrev'||a==='monthNext'){let [y,m]=state.month;m+=a==='monthPrev'?-1:1;if(m<1){m=12;y--}if(m>12){m=1;y++}if(y>=1&&y<=9999){pickedMonthDay=null;state.month=[y,m];render()}}else if(a==='bookmark'){state.saved=saved(e)?state.saved.filter(k=>!matchesSaved(k,e)):[...state.saved,exactFavorite(e)];save('saved',state.saved);render()}else if(a==='pick'||a==='pickMonth')dateDialog(a==='pickMonth');else if(a==='applyDate'){let j=updateComparison();if(j!==null){close();if(dateMonth){pickedMonthDay=j;state.month=jdnToGreg(j).slice(0,2);render()}else setDate(j)}}else if(a==='art'||a.startsWith('plate:')){let w=credits.find(x=>x.id===(a==='art'?e.art:a.slice(6)));if(w)openArtwork(w,e)}else if(a==='calculator')calc();else if(a==='share'){let text=[fd(e.old)+' · '+styleLabel(),fd(e.civil),...exactTitles(e),e.note,e.fasting,...e.saints].filter(Boolean).join('\n');try{if(navigator.share){await navigator.share({title:tr('Церковний календар','Orthodox Church Calendar'),text,url:shareUrl()});return}await navigator.clipboard.writeText(text+'\n'+shareUrl());toast(tr('Скопійовано','Copied'))}catch(err){if(err.name!=='AbortError')open(tr('Поділитися','Share'),'<textarea readonly style="width:100%;min-height:160px">'+esc(text+'\n'+shareUrl())+'</textarea>')}}}
function applyHash(){
 const target=parseDay(location.hash);
 pinnedDate=!!target;
 if(!target)return;
 followToday=false;
 state.style=target.style||preferredStyle;
 state.j=target.j;
 state.month=jdnToGreg(state.j).slice(0,2);
}
async function init(){theme();$('#brandText').textContent=state.view==='prayerbook'?tr('Молитовник','Prayer book'):tr('Церковний календар','Orthodox Church Calendar');$('#mark').innerHTML=ico('cross_book');$('#settings').innerHTML=ico('settings');$('#language').textContent=state.lang==='en'?'UA':'EN';$('#desktopNav').innerHTML=nav();$('#mobileNav').innerHTML=nav();for(const button of document.querySelectorAll('#desktopNav button,#mobileNav button'))button.disabled=true;try{let data=await Promise.all(['calendar.json','calendar_en_2027.json','art/credits.json','lectionary_cycle.json','articles/calendar-uk.json','articles/calendar-en.json'].map(async n=>{let r=await fetch('./data/'+n);if(!r.ok)throw Error(n);return r.text()}));[uk,en,credits]=data.slice(0,3).map(JSON.parse);articles={uk:JSON.parse(data[4]),en:JSON.parse(data[5])};initializeAndroid(data[0],data[1],data[3]);
try{
 const response=await fetch('./data/saint-links.json');
 if(response.ok)livesByDate=await response.json();
 const [ukStories,enStories,profiles,editions]=await Promise.all(['saint-lives-uk','saint-lives-en','saints-starter','saint-editions'].map(async file=>{
  const r=await fetch('./data/'+file+'.json');if(!r.ok)throw Error(file);return r.json();
 }));
 lifeAliases=targets(livesByDate,editions);lifeEditions=editions;
 // A missing chronology asset in older offline editions must not hide the life itself.
 try{const [periodResponse,errataResponse]=await Promise.all([fetch('./data/saint-periods.json'),fetch('./data/saint-life-errata.json')]);if(periodResponse.ok)lifePeriods=await periodResponse.json();if(errataResponse.ok)lifeErrata=await errataResponse.json()}catch{}
 for(const language of ['uk','en']){
  const shelf=lives[language];
  for(const entry of profiles){
   const profile=entry[language];
   shelf['@'+entry.key]=[profile.name,profile.life,profile.works];
  }
  const stories=language==='en'?enStories:ukStories;
  Object.assign(shelf,stories);
  for(const key of Object.keys(stories))lifeFull[language].add(key);
 }
 try{await Promise.all(['uk','en'].map(async language=>{
  mergeLifeCopy(language,await localCopy(lifeAliases,null,language));
 }))}catch{/* An installed reader also works with browser storage disabled. */}
}catch{/* The rest of the calendar can still be read without the index. */}
applyHash();
const shortcut=location.hash.slice(1);
if(['month','search','saved','prayerbook'].includes(shortcut)){
 state.view=shortcut;history.replaceState(null,'',location.pathname+location.search);
}
render();void ensureLives();watchToday();$('#brand').onclick=e=>{e.preventDefault();view('day')};$('#settings').onclick=settings;$('#language').onclick=()=>{state.lang=state.lang==='en'?'uk':'en';state.langPref=state.lang;save('lang',state.langPref);syncLanguageLink();render();void ensureLives()};document.addEventListener('click',e=>{let b=e.target.closest('[data-view],[data-action],[data-j],[data-month-day]');if(!b)return;if(b.dataset.monthDay)return pickCalendarDay(b);if(b.dataset.view)view(b.dataset.view);else if(b.dataset.j){close();setDate(+b.dataset.j)}else if(b.dataset.action==='passage')passage(b.dataset.reading||b.textContent);else action(b.dataset.action)});document.addEventListener('input',e=>{if(e.target.id==='q'){state.q=e.target.value;$('#results').innerHTML=matches()}else if(e.target.dataset.setting==='scale'){state.scale=+e.target.value;save('scale',state.scale);$('#scaleValue').textContent=state.scale+'%';theme()}else if(e.target.id==='calcYear')calcResults();else if(['dateYear','dateMonth','dateDay'].includes(e.target.id))updateComparison()});document.addEventListener('change',e=>{if(e.target.id==='calcStyle'){calcResults();return}if(e.target.id==='dateStyle'){updateComparison(true);return}let k=e.target.dataset.setting;if(k&&k!=='scale'){let v=e.target.value;if(k==='lang'){state.langPref=v;state.lang=v==='system'?systemLanguage(navigator.language):v;save('lang',v);syncLanguageLink();void ensureLives()}else{state[k]=['church','icons'].includes(k)?v==='true':v;save(k,state[k]);if(k==='style'){preferredStyle=v;updateAddress()}}render();if(k==='lang'){
 const top=$('.dialog-body').scrollTop;settings();$('.dialog-body').scrollTop=top;
 $('[data-setting=lang]').focus({preventScroll:true})
}}});const dlg=$('#dialog');
dlg.addEventListener('keydown',e=>{
 if(e.key!=='Escape'||e.defaultPrevented||e.isComposing)return;
 e.preventDefault();
 if(!e.repeat)back();
});
dlg.addEventListener('cancel',e=>{
 // The browser can issue a non-cancellable close request after repeated Back.
 if(e.cancelable){e.preventDefault();back()}
});
dlg.addEventListener('close',()=>{
 if(dlg.open||!dlg.childElementCount)return;
 if(parents.length){back();dlg.showModal()}
 else{leavePanel();panelObserver?.disconnect();dlg.replaceChildren()}
});$('#dialog').addEventListener('click',e=>{if(e.target===$('#dialog')){let r=e.target.getBoundingClientRect();if(e.clientX<r.left||e.clientX>r.right||e.clientY<r.top||e.clientY>r.bottom)close()}});matchMedia('(prefers-color-scheme: dark)').addEventListener?.('change',theme);
function canStep(){return ['day','month'].includes(state.view)&&!$('#dialog').open}
function stepCalendar(by){
 if(state.view==='month')action(by>0?'monthNext':'monthPrev');
 else setDate(state.j+by);
}
let touch=null;
document.addEventListener('touchstart',e=>{
 touch=null;
 if(!canStep()||e.touches.length!==1||e.target.closest('input,select,textarea,[contenteditable]'))return;
 const t=e.touches[0];
 if(t.clientX<18||t.clientX>innerWidth-18)return;
 touch={x:t.clientX,y:t.clientY,view:state.view};
},{passive:true});
document.addEventListener('touchcancel',()=>{touch=null},{passive:true});
document.addEventListener('touchend',e=>{
 const start=touch;touch=null;
 if(!start||!canStep()||start.view!==state.view||e.touches.length||!e.changedTouches.length)return;
 const t=e.changedTouches[0],dx=t.clientX-start.x,dy=t.clientY-start.y;
 if(Math.abs(dx)>70&&Math.abs(dx)>Math.abs(dy)*1.6)stepCalendar(dx<0?1:-1);
},{passive:true});
document.addEventListener('keydown',e=>{
 if(!canStep()||e.defaultPrevented||e.ctrlKey||e.altKey||e.metaKey||e.shiftKey||
    document.activeElement?.closest('input,select,textarea,[contenteditable],button:not(.cell):not([data-action^="month"])'))return;
 if(e.key==='ArrowLeft'||e.key==='ArrowRight'){
   e.preventDefault();stepCalendar(e.key==='ArrowLeft'?-1:1);
 }
});
window.addEventListener('hashchange',()=>{if($('#dialog').open)close();applyHash();view(['month','search','saved','prayerbook'].includes(location.hash.slice(1))?location.hash.slice(1):'day')});$('#settings').disabled=false;$('#language').disabled=false;$('#brand').removeAttribute('aria-disabled');$('#brand').removeAttribute('tabindex');$('#app').removeAttribute('aria-busy');if('serviceWorker'in navigator){navigator.serviceWorker.register('./sw.js',{updateViaCache:'none'}).then(r=>{r.update().catch(()=>{});document.addEventListener('visibilitychange',()=>{if(!document.hidden)r.update().catch(()=>{})})}).catch(()=>{})}}catch(e){$('#app').removeAttribute('aria-busy');$('#app').textContent=tr('Не вдалося завантажити календар. Оновіть сторінку.','Unable to load calendar. Reload the page.');console.error(e)}}
init();

function openArtwork(w,e){
 const title=state.lang==='uk'?w.title:titleEn(w);
 open(title,'<div class="artViewport" tabindex="0" role="region" aria-label="'+esc(title)+'" aria-describedby="artHelp"><img class="full-art" src="./data/art/'+esc(w.id)+'.webp" alt="'+esc(title)+'" width="'+w.width+'" height="'+w.height+'"></div><div class="artZoom" role="group" aria-label="'+tr('Масштаб','Zoom')+'"><button id="artMinus" type="button" aria-label="'+tr('Зменшити','Zoom out')+'">−</button><button id="artReset" type="button" aria-label="'+tr('Вписати в екран','Fit to screen')+'">100%</button><span id="artStatus" role="status"></span><button id="artPlus" type="button" aria-label="'+tr('Збільшити','Zoom in')+'">+</button></div><p id="artHelp">'+tr('Клавіші + і − змінюють масштаб, 0 вписує в екран, стрілки пересувають зображення.','Use + and − to zoom, 0 to fit and the arrow keys to pan.')+'</p><p class="credit">'+esc(((state.lang==='en'?artistEn(w):w.artist)||tr('Автор невідомий','Unknown artist'))+(century(w)>0?tr(' · '+century(w)+' ст.',' · '+century(w)+(century(w)===21?'st':'th')+' century'):''))+'</p>','art');
 const view=document.querySelector('.artViewport'),img=view.querySelector('img'),minus=document.getElementById('artMinus'),plus=document.getElementById('artPlus'),reset=document.getElementById('artReset');
 const status=document.getElementById('artStatus');
 let zoom=1;
 function set(value,point){
  const old=img.getBoundingClientRect(),box=view.getBoundingClientRect();
  const x=point?.clientX??(box.left+view.clientWidth/2),y=point?.clientY??(box.top+view.clientHeight/2);
  const u=(x-old.left)/(old.width||1),v=(y-old.top)/(old.height||1);
  zoom=Math.max(1,Math.min(4,value));
  img.style.maxWidth=zoom===1?'':'none';
  img.style.maxHeight=zoom===1?'':'none';
  img.style.width=zoom===1?'':'calc(min(100%, '+w.width+'px, var(--art-height) * '+(w.width/w.height)+') * '+zoom+')';
  const now=img.getBoundingClientRect();
  if(zoom===1)view.scrollTo(0,0);
  else view.scrollBy(now.left+u*now.width-x,now.top+v*now.height-y);
  reset.textContent=Math.round(zoom*100)+'%';
  status.textContent=tr('Масштаб ','Zoom ')+reset.textContent;
  if((zoom===1&&document.activeElement===minus)||(zoom===4&&document.activeElement===plus))reset.focus({preventScroll:true});
  minus.disabled=zoom===1;plus.disabled=zoom===4;
 }
 minus.onclick=()=>set(zoom-.5);plus.onclick=()=>set(zoom+.5);reset.onclick=()=>set(1);
 img.addEventListener('dblclick',event=>set(zoom===1?2:1,event));
 view.parentElement.addEventListener('keydown',event=>{
  if(event.altKey||event.ctrlKey||event.metaKey||event.isComposing)return;
  switch(event.key){
   case '+':case '=':set(zoom+.5);break;
   case '-':set(zoom-.5);break;
   case '0':set(1);break;
   case 'ArrowLeft':case 'ArrowRight':case 'ArrowUp':case 'ArrowDown':
    if(zoom===1)return;
    view.scrollBy(event.key==='ArrowLeft'?-48:event.key==='ArrowRight'?48:0,event.key==='ArrowUp'?-48:event.key==='ArrowDown'?48:0);
    break;
   default:return;
  }
  event.preventDefault();
 });
 set(1);view.focus({preventScroll:true});
}
