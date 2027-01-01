import {gJdn,jdnToGreg,encodeDate,styleDate,mdays,MIN_JDN,MAX_JDN} from './calendar-core.mjs';
import {validPersonalList,personalDates} from './personal.mjs';
import {dayHash} from './day-links.mjs';

// One floating local event per civil day. No names, identifiers, notes or private
// labels are passed from the prayer list to the file writer.
const leads=[0,1,3,7];
export const ALERT_KEY='upckp_alerts_v2';
export function parishKey(month,day){
  if(!Number.isInteger(month)||month<1||month>12||!Number.isInteger(day)||day<1||day>mdays(2000,'gregorian')[month-1])return '';
  return two(month)+'-'+two(day);
}
export function validAlerts(a){
  if(!a||!Number.isInteger(a.minutes)||a.minutes<0||a.minutes>=1440||!leads.includes(a.lead))return false;
  const flags=['great','fasts','bookmarks','personal'];
  // Earlier v2 files used one combined personal category.
  if(Object.keys(a).length===10){
    flags.push('namedays','memorial','gospel');
    if(typeof a.parish!=='string'||(a.parish&&(!/^\d{2}-\d{2}$/.test(a.parish)||parishKey(...a.parish.split('-').map(Number))!==a.parish)))return false;
  }else if(Object.keys(a).length!==6)return false;
  return flags.every(k=>typeof a[k]==='boolean')&&(flags.some(k=>a[k])||!!a.parish);
}
export function lastAlerts(storage){
  try{
    const a=JSON.parse((storage||localStorage).getItem(ALERT_KEY));
    if(validAlerts(a))return a;
  }catch{}
  return {minutes:480,lead:0,great:true,fasts:true,bookmarks:false,personal:false};
}
const multiDay=new Map([
  ['Великий піст',0],['Great Lent',0],['Петрів піст',1],['Apostles’ Fast',1],
  ['Успенський піст',2],['Dormition Fast',2],['Різдвяний піст',3],['Nativity Fast',3]
]);
const fastNames=[
  ['Початок Великого посту','Great Lent begins'],
  ['Початок Петрового посту','Apostles’ Fast begins'],
  ['Початок Успенського посту','Dormition Fast begins'],
  ['Початок Різдвяного посту','Nativity Fast begins']
];

export function personalReminderDays(entries,first,last,includeNames=true,includeRepose=true){
  if(!validPersonalList(entries))throw new Error('Invalid prayer list');
  const dates=new Set();
  for(const row of entries){
    if(row.type==='health'||(row.type==='nameday'?!includeNames:!includeRepose))continue;
    let cursor=first;
    while(cursor<=last){
      const events=personalDates(row,cursor);
      for(const e of events)if(e.j>=first&&e.j<=last)dates.add(e.j);
      const annual=events.find(e=>e.kind==='anniversary'||e.kind==='nameday');
      if(!annual||annual.j<cursor)break;
      cursor=annual.j+1;
    }
  }
  return dates;
}

// Use the same references as the Gospel widget. Some days provide only a
// link to the rubrics. Never treat a fallback message as a Gospel reading.
export function gospelLabel(lines,en){
  if(!lines.some(line=>/(?:Mt|Mk|Lk|Jn|Мф\.|Мк\.|Лк\.|Ін\.) [0-9]+:/u.test(line)))return '';
  const label=lines.join(' · ');
  return /^(?:Gospel|Євангеліє): /u.test(label)?label:(en?'Gospel · ':'Євангеліє · ')+label;
}
export async function alertDays({year,style,lang,great,fasts,bookmarks,personal,namedays=personal,memorial,gospel,parish=''},
  {rec,exactTitles,saved,favoriteDate,readPersonal,gospelRows,yieldToUi}){
  if(!Number.isInteger(year)||year<1||year>9999)throw new RangeError('Invalid year');
  const first=Math.max(gJdn(year,1,1),MIN_JDN),last=Math.min(gJdn(year,12,31),MAX_JDN);
  const privateDates=personal||namedays?personalReminderDays(readPersonal(),first,last,!!namedays,!!personal):new Set();
  const [month,day]=parish.split('-').map(Number);
  if(parish&&(!['julian','revised','gregorian'].includes(style)||parishKey(month,day)!==parish))throw new RangeError('Invalid parish date');
  const savedDates=bookmarks?new Set(saved.map(k=>favoriteDate(k,first))):new Set();
  // The engine returns the first match. A fixed date can occur twice only
  // 365 days apart at opposite ends of a leap year, e.g. Revised Julian 2800.
  if(style==='revised'&&last-first===365&&savedDates.has(first)){
    const [,m,d]=styleDate(first,style),[,endMonth,endDay]=styleDate(last,style);
    if(m===endMonth&&d===endDay)savedDates.add(last);
  }
  const en=lang==='en';
  let previous=fasts&&first>MIN_JDN?multiDay.get(rec(first-1).fasting):undefined;
  const rows=[];
  for(let j=first;j<=last;j++){
    if(yieldToUi&&(j-first)%(gospel?8:24)===0)await yieldToUi();
    const e=great||fasts||(memorial&&j%7===5)?rec(j):null;
    const labels=[];
    if(great&&e.great)labels.push(exactTitles(e).join(' · ')||(en?'Great feast':'Велике свято'));
    if(fasts){
      const current=multiDay.get(e.fasting);
      if(current!=null&&current!==previous&&j>MIN_JDN)labels.push(fastNames[current][en?1:0]);
      previous=current;
    }
    if(memorial&&j%7===5){
      const name=[e.moving,...(e.saints||[])].find(v=>v&&/поминальна субота|memorial saturday/iu.test(v));
      if(name&&!labels.some(t=>t.includes(name)))labels.push(name);
    }
    if(gospel){
      const reading=gospelLabel(gospelRows(j),en);
      if(reading)labels.push(reading);
    }
    let parishDay=false;
    if(parish){
      const [y,m,d]=styleDate(j,style);
      parishDay=m===month&&d===Math.min(day,mdays(y,style)[m-1]);
      if(parishDay)labels.push(en?'Parish feast':'Храмове свято');
    }
    if(savedDates.has(j)&&!labels.length)labels.push(en?'Saved calendar date':'Дата з вибраного');
    const privateDay=privateDates.has(j)||savedDates.has(j)||parishDay;
    if(privateDates.has(j))labels.push(en?'Personal commemoration':'Особистий день пам’яті');
    if(labels.length)rows.push({j,title:labels.join(' · '),privateDay});
  }
  return rows;
}

function fold(s){
  let bytes=0,line='';
  for(const chr of s){
    const cp=chr.codePointAt(0);
    if((cp<32&&cp!==9)||cp===127)continue;
    const n=cp<=127?1:cp<=2047?2:cp<=65535?3:4;
    if(bytes+n>75){line+='\r\n ';bytes=1}
    bytes+=n;line+=chr;
  }
  return line;
}
const safe=s=>s.replace(/\\/g,'\\\\').replace(/\r\n?|\n/g,'\\n').replace(/[,;]/g,c=>'\\'+c);
const two=n=>String(n).padStart(2,'0');

export function alertIcs(rows,style,minutes,lead,now=new Date()){
  if(!['julian','revised','gregorian'].includes(style)||!Number.isInteger(minutes)||minutes<0||minutes>1439||!leads.includes(lead))
    throw new RangeError('Invalid reminder options');
  const stamp=now.toISOString().replace(/[-:]/g,'').replace(/\.\d+Z$/,'Z');
  const lines=['BEGIN:VCALENDAR','VERSION:2.0','PRODID:-//Vasyl Shlemko//Church Calendar Reminders//EN','CALSCALE:GREGORIAN'];
  const clock=two(Math.floor(minutes/60))+two(minutes%60)+'00';
  for(const {j,title,privateDay} of rows){
    if(!Number.isInteger(j)||j>MAX_JDN||j<MIN_JDN||j-lead<MIN_JDN)throw new RangeError('Invalid reminder date');
    const date=encodeDate(jdnToGreg(j)).replaceAll('-','');
    lines.push('BEGIN:VEVENT','UID:alert-'+style+'-'+j+'@kalendar-upckp-android.famous37.github.io',
      'DTSTAMP:'+stamp,'DTSTART:'+date+'T'+clock,'DURATION:PT1M','TRANSP:TRANSPARENT','SUMMARY:'+safe(title));
    if(privateDay)lines.push('CLASS:PRIVATE');
    else lines.push('URL:https://famous37.github.io/kalendar-upckp-android/'+dayHash(j,style));
    lines.push('BEGIN:VALARM','TRIGGER:'+(lead?'-P'+lead+'D':'PT0M'),'ACTION:DISPLAY',
      'DESCRIPTION:'+safe(title),'END:VALARM','END:VEVENT');
  }
  return [...lines,'END:VCALENDAR',''].map(fold).join('\r\n');
}

export function showAlerts({state,tr,open,esc,rec,exactTitles,styleLabel,androidFavoriteDate,styleIndex,highlights}){
  const year=jdnToGreg(state.j)[0],style=state.style,index=styleIndex(),lang=state.lang;
  const names=[tr('Того ж дня','Same day'),tr('Напередодні','One day before'),tr('За три дні','Three days before'),tr('За тиждень','One week before')];
  const option=(name,label,checked=false)=>'<label><input type="checkbox" name="'+name+'" '+(checked?'checked':'')+'>'+esc(label)+'</label>';
  const html='<form id="alertExport"><div><label>'+tr('Цивільний рік','Civil year')+
    '<input name="year" type="number" required min="1" max="9999" value="'+year+'"></label><label>'+
    tr('Місцевий час','Local time')+'<input name="time" type="time" required step="60" value="08:00"></label></div>'+
    '<label>'+tr('Коли нагадувати','When to notify')+'<select name="lead">'+leads.map((n,i)=>
      '<option value="'+n+'">'+names[i]+'</option>').join('')+'</select></label>'+
    '<section class="ov-export">'+option('great',tr('Великі свята','Great feasts'),true)+
    option('fasts',tr('Початок багатоденних постів','Start of multi-day fasts'),true)+
    option('memorial',tr('Поминальні суботи','Memorial Saturdays'))+
    option('gospel',tr('Євангеліє дня за календарем','Gospel readings in the calendar'))+
    option('bookmarks',tr('Дати з вибраного','Saved dates'))+
    option('namedays',tr('Іменини з пом’яника','Name days from the prayer list'))+
    option('personal',tr('За упокій · 3-й, 9-й, 40-й дні та роковини','For repose · 3rd, 9th, 40th days and anniversaries'))+
    option('parish',tr('Храмове свято за церковною датою','Parish feast by church date'))+'</section>'+
    '<section data-parish hidden><label>'+tr('День','Day')+'<select name="parishDay"></select></label>'+
    '<label>'+tr('Місяць','Month')+'<select name="parishMonth"></select></label>'+
    '<p class="muted">'+esc(styleLabel())+' · '+tr('У невисокосні роки 29 лютого переноситься на 28 лютого.',
      'In common years, 29 February is observed on 28 February.')+'</p></section>'+
    '<p class="muted">'+tr('Євангельські читання додаються лише за наявності посилання на уривок.',
      'Gospel reminders are added only when a reading reference is available.')+'</p>'+
    '<p class="muted">'+tr('Дати з вибраного, пом’яника й храмове свято додаються лише за вашою згодою, без імен із пом’яника та вебпосилань. Файл не зашифровано. Синхронізація може передати ці дати у хмару.',
      'Saved dates, prayer list dates and parish feasts require your consent. Prayer list names and web links are omitted for these days. The file is unencrypted and a synced calendar may store dates in the cloud.')+'</p>'+
    '<p class="muted">'+tr('Імпортуйте файл один раз у свій календар. Перевірте сповіщення після імпорту. Деякі календарі ігнорують нагадування з файлу.',
      'Import the file into your calendar once. Check your notifications after import. Some calendars ignore imported alarms.')+'</p>'+
    '<button class="text-button" type="submit">'+tr('Зберегти нагадування · ICS','Save reminders · ICS')+'</button>'+
    '<p role="status"></p></form>';
  open(tr('Вибрані нагадування','Selected reminders')+' · '+styleLabel(),html,'alerts');
  const form=document.getElementById('alertExport'),status=form.querySelector('[role=status]');
  const fields=form.elements;
  const last=lastAlerts();
  fields.time.value=two(Math.floor(last.minutes/60))+':'+two(last.minutes%60);
  fields.lead.value=String(last.lead);
  fields.great.checked=last.great;
  fields.fasts.checked=last.fasts;
  fields.memorial.checked=!!last.memorial;fields.gospel.checked=!!last.gospel;
  let parishDate;
  try{parishDate=JSON.parse(localStorage.getItem('upckp_parish_date'))}catch{}
  const preferred=Number.isInteger(parishDate)?parishKey(Math.floor(parishDate/100),parishDate%100):'';
  const prefill=preferred||last.parish;
  const [month,day]=prefill?prefill.split('-').map(Number):styleDate(state.j,style).slice(1);
  const monthLabel=new Intl.DateTimeFormat(lang==='en'?'en-GB':'uk-UA',{month:'long'});
  for(let d=1;d<=31;d++)fields.parishDay.add(new Option(String(d),String(d),false,d===day));
  for(let m=1;m<=12;m++)fields.parishMonth.add(new Option(monthLabel.format(new Date(2000,m-1,1)),String(m),false,m===month));
  fields.parish.onchange=()=>{form.querySelector('[data-parish]').hidden=!fields.parish.checked};
  // Require fresh consent before exporting dates linked to this person.
  if(last.bookmarks||last.personal||last.namedays||last.parish){
    const note=document.createElement('p');
    note.className='muted';
    note.textContent=tr('Виберіть знову для цього файлу · ','Select again for this file · ')+
      [last.bookmarks&&tr('Вибране','Saved dates'),(last.namedays??last.personal)&&tr('Іменини','Name days'),
       last.personal&&tr('За упокій','For repose'),last.parish&&tr('Храмове свято','Parish feast')].filter(Boolean).join(' · ');
    form.querySelector('.ov-export').after(note);
  }
  let busy=false;
  form.onsubmit=async event=>{
    event.preventDefault();
    if(busy)return;
    const parish=fields.parish.checked?parishKey(Number(fields.parishMonth.value),Number(fields.parishDay.value)):'';
    if(fields.parish.checked&&!parish){
      status.textContent=tr('Перевірте дату храмового свята.','Check the parish feast date.');fields.parishDay.focus();return;
    }
    const choices={great:fields.great.checked,fasts:fields.fasts.checked,memorial:fields.memorial.checked,
      gospel:fields.gospel.checked,bookmarks:fields.bookmarks.checked,personal:fields.personal.checked,namedays:fields.namedays.checked,parish};
    const options={year:fields.year.valueAsNumber,style,lang,...choices};
    if(!Object.values(choices).some(Boolean)){
      status.textContent=tr('Виберіть принаймні одну категорію.','Choose at least one category.');return;
    }
    const [h,m]=fields.time.value.split(':').map(Number),lead=Number(fields.lead.value);
    busy=true;
    for(const field of fields)field.disabled=true;
    status.textContent=tr('Готуємо нагадування…','Preparing reminders…');
    try{
      const getHighlights=choices.gospel?(highlights||(await import('./android-engine.mjs')).highlights):null;
      const rows=await alertDays(options,{
        gospelRows:j=>JSON.parse(getHighlights(j,index,lang,4)),
        rec,exactTitles,saved:state.saved,favoriteDate:(key,j)=>androidFavoriteDate(key,j,index,lang),
        readPersonal:()=>JSON.parse(localStorage.getItem('upckp_personal_v1')??'[]'),
        yieldToUi:async()=>{await new Promise(resolve=>requestAnimationFrame(resolve));if(!form.isConnected)throw new Error('Closed')}
      });
      if(!form.isConnected)return;
      if(!rows.length){status.textContent=tr('Для вибраних категорій немає подій.','No events in the selected categories.');return}
      const blob=new Blob([alertIcs(rows,style,h*60+m,lead)],{type:'text/calendar;charset=utf-8'});
      const url=URL.createObjectURL(blob),link=document.createElement('a');
      link.href=url;link.download='reminders-'+options.year+'-'+style+'-'+lang+'.ics';
      form.append(link);link.click();link.remove();
      setTimeout(()=>URL.revokeObjectURL(url),60000);
      try{localStorage.setItem(ALERT_KEY,JSON.stringify({minutes:h*60+m,lead,...choices}))}catch{}
      status.textContent=tr('Нагадувань у файлі','Reminders in the file')+' · '+rows.length;
    }catch{status.textContent=tr('Не вдалося створити нагадування. Перевірте вибрані дати й записи.','Reminders unavailable. Check selected dates and entries.')}
    finally{busy=false;for(const field of fields)field.disabled=false}
  };
}
