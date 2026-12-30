import {gJdn,jdnToGreg,encodeDate,styleDate,MIN_JDN,MAX_JDN} from './calendar-core.mjs';
import {validPersonalList,personalDates} from './personal.mjs';
import {dayHash} from './day-links.mjs';

// One floating local event per civil day. No names, identifiers, notes or private
// labels are passed from the prayer list to the file writer.
const leads=[0,1,3,7];
export const ALERT_KEY='upckp_alerts_v2';
export function validAlerts(a){
  return a&&Object.keys(a).length===6&&Number.isInteger(a.minutes)&&a.minutes>=0&&a.minutes<1440&&leads.includes(a.lead)&&
    ['great','fasts','bookmarks','personal'].every(k=>typeof a[k]==='boolean')&&(a.great||a.fasts||a.bookmarks||a.personal);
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

export function personalReminderDays(entries,first,last){
  if(!validPersonalList(entries))throw new Error('Invalid prayer list');
  const dates=new Set();
  for(const row of entries){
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

export async function alertDays({year,style,lang,great,fasts,bookmarks,personal},
  {rec,exactTitles,saved,favoriteDate,readPersonal,yieldToUi}){
  if(!Number.isInteger(year)||year<1||year>9999)throw new RangeError('Invalid year');
  const first=Math.max(gJdn(year,1,1),MIN_JDN),last=Math.min(gJdn(year,12,31),MAX_JDN);
  const privateDates=personal?personalReminderDays(readPersonal(),first,last):new Set();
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
    if(yieldToUi&&(j-first)%24===0)await yieldToUi();
    const e=great||fasts?rec(j):null;
    const labels=[];
    if(great&&e.great)labels.push(exactTitles(e).join(' · ')||(en?'Great feast':'Велике свято'));
    if(fasts){
      const current=multiDay.get(e.fasting);
      if(current!=null&&current!==previous&&j>MIN_JDN)labels.push(fastNames[current][en?1:0]);
      previous=current;
    }
    if(savedDates.has(j)&&!labels.length)labels.push(en?'Saved calendar date':'Дата з вибраного');
    const privateDay=privateDates.has(j);
    if(privateDay)labels.push(en?'Personal commemoration':'Особистий день пам’яті');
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

export function showAlerts({state,tr,open,esc,rec,exactTitles,styleLabel,androidFavoriteDate,styleIndex}){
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
    option('bookmarks',tr('Дати з вибраного','Saved dates'))+
    option('personal',tr('Іменини та дні пам’яті без імен','Name days and commemorations without names'))+'</section>'+
    '<p class="muted">'+tr('Особисті дати потраплять до файлу лише за вашим вибором. У календарі з синхронізацією ці дати можуть зберігатися у хмарі.',
      'Private dates are included only if selected. A synced calendar may store the dates in the cloud.')+'</p>'+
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
  // Require fresh consent before exporting dates linked to this person.
  if(last.bookmarks||last.personal){
    const note=document.createElement('p');
    note.className='muted';
    note.textContent=tr('Виберіть знову для цього файлу · ','Select again for this file · ')+
      [last.bookmarks&&tr('Вибране','Saved dates'),last.personal&&tr('Іменини та дні пам’яті','Name days and commemorations')].filter(Boolean).join(' · ');
    form.querySelector('.ov-export').after(note);
  }
  let busy=false;
  form.onsubmit=async event=>{
    event.preventDefault();
    if(busy)return;
    const options={year:fields.year.valueAsNumber,style,lang,great:fields.great.checked,fasts:fields.fasts.checked,
      bookmarks:fields.bookmarks.checked,personal:fields.personal.checked};
    if(!(options.great||options.fasts||options.bookmarks||options.personal)){
      status.textContent=tr('Виберіть принаймні одну категорію.','Choose at least one category.');return;
    }
    const [h,m]=fields.time.value.split(':').map(Number),lead=Number(fields.lead.value);
    busy=true;
    for(const field of fields)field.disabled=true;
    status.textContent=tr('Готуємо нагадування…','Preparing reminders…');
    try{
      const rows=await alertDays(options,{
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
      const {great,fasts,bookmarks,personal}=options;
      try{localStorage.setItem(ALERT_KEY,JSON.stringify({minutes:h*60+m,lead,great,fasts,bookmarks,personal}))}catch{}
      status.textContent=tr('Нагадувань у файлі','Reminders in the file')+' · '+rows.length;
    }catch{status.textContent=tr('Не вдалося створити нагадування. Перевірте вибрані дати й записи.','Reminders unavailable. Check selected dates and entries.')}
    finally{busy=false;for(const field of fields)field.disabled=false}
  };
}
