import {countdown,displayFast,visibleRubrics} from './fasting.mjs';
import {gJdn,jdnToGreg,mdays,encodeDate,MIN_JDN,MAX_JDN} from './calendar-core.mjs';
import {dayHash} from './day-links.mjs';

const styles=['julian','revised','gregorian'];
const supported=j=>Number.isInteger(j)&&j>=MIN_JDN&&j<=MAX_JDN;
const dateCode=j=>encodeDate(jdnToGreg(j)).replaceAll('-','');
const fastFreePeriod=/^(?:Святки|Суцільн|Fast[- ]free|Christmastide)/iu;
const ordinaryDay=/^(?:Посту немає|Пісний період не позначено|No fast)/iu;
const memorialTitle=/поминальна субота|memorial saturday/iu;

// LiturgicalCalendar supplies the movable names. Demetrius Saturday is an
// additional Menologion2019 commemoration and need not be the day's headline.
function memorialOf(e){
  if(e.j%7!==5)return '';
  return [e.moving,...(e.saints||[])].find(name=>name&&memorialTitle.test(name))||'';
}
const brightWeek=/^(Світлий тиждень|Світла седмиця|Bright Week)$/iu;

// Use the same liturgical records as Day. Distinguish a fast-free period from a fast.
export function summaryOf(e,exactTitles){
  const titles=exactTitles(e).filter(t=>t&&!brightWeek.test(t.trim()));
  const fast=e.fasting?.trim()||'';
  const free=fastFreePeriod.test(fast)?fast:'';
  return {j:e.j,feast:titles.join(' · '),fast:free||ordinaryDay.test(fast)?'':fast,
    free,memorial:memorialOf(e),
    great:!!e.great&&titles.length>0,saint:e.saints?.[0]||''};
}

export function monthDays(y,m,rec,titles){
  if(!Number.isInteger(y)||y<1||y>9999||!Number.isInteger(m)||m<1||m>12)return [];
  const first=gJdn(y,m,1),last=Math.min(MAX_JDN,first+mdays(y,'gregorian')[m-1]-1);
  const days=[];
  for(let j=Math.max(first,MIN_JDN);j<=last;j++)days.push(summaryOf(rec(j),titles));
  return days;
}

// Monday starts a civil week. Clip the first and last rows to the actual month.
export function weeksOf(days){
  const weeks=[];
  for(const day of days){
    if(!weeks.length||day.j%7===0)weeks.push([]);
    weeks.at(-1).push(day);
  }
  return weeks;
}

export function overviewEvents(days,{feasts,fasts}){
  const events=[];
  let period;
  for(const {j,feast,fast} of days){
    if(feasts&&feast)events.push({type:'feast',start:j,end:j+1,title:feast});
    if(fasts&&fast){
      if(period?.title===fast&&period.end===j)period.end++;
      else{
        period={type:'fast',start:j,end:j+1,title:fast};
        events.push(period);
      }
    }else period=null;
  }
  return events;
}

// RFC 5545 line folding counts octets, not UTF-16 code units.
function fold(line){
  let out='',length=0;
  for(const c of line){
    const cp=c.codePointAt(0),n=cp<128?1:cp<2048?2:cp<65536?3:4;
    if(length+n>75){out+='\r\n ';length=1}
    out+=c;length+=n;
  }
  return out;
}
const icsText=text=>text.replace(/\\/g,'\\\\').replace(/\r\n?|\n/g,'\\n')
  .replace(/[;,]/g,c=>'\\'+c).replace(/[\x00-\x08\x0b-\x1f\x7f]/g,'');

export function overviewIcs(events,style,lang,now=new Date()){
  if(!styles.includes(style))throw new RangeError('Invalid calendar style');
  const timestamp=now.toISOString().replace(/[-:]/g,'').replace(/\.\d+Z$/,'Z');
  const lines=['BEGIN:VCALENDAR','VERSION:2.0','PRODID:-//Vasyl Shlemko//Orthodox Church Calendar//EN','CALSCALE:GREGORIAN'];
  for(const event of events){
    const {type,start,end,title}=event;
    if(!supported(start)||!supported(end-1)||end<=start||!['feast','fast'].includes(type))throw new RangeError('Invalid event');
    const category=type==='feast'?(lang==='en'?'Feasts':'Свята'):(lang==='en'?'Fasts':'Пости');
    lines.push('BEGIN:VEVENT','UID:'+type+'-'+style+'-'+start+'@kalendar-upckp-android.famous37.github.io',
      'DTSTAMP:'+timestamp,'DTSTART;VALUE=DATE:'+dateCode(start),
      jdnToGreg(end)[0]>9999?'DURATION:P'+(end-start)+'D':'DTEND;VALUE=DATE:'+dateCode(end),
      'SUMMARY:'+icsText(title),'CATEGORIES:'+category,'TRANSP:TRANSPARENT',
      'URL:https://famous37.github.io/kalendar-upckp-android/'+dayHash(start,style),'END:VEVENT');
  }
  lines.push('END:VCALENDAR');
  return lines.map(fold).join('\r\n')+'\r\n';
}

export function createOverview({state,tr,open,esc,rec,exactTitles,styleLabel,fd,weekday,androidDay,androidDetails,hasReading}){
  const labelFeasts=()=>tr('Свята','Feasts');
  const labelFasts=()=>tr('Пости','Fasts');
  const compareLabel=()=>tr('Порівняти стилі','Compare styles');
  const monthLabel=m=>(state.lang==='en'?
    ['January','February','March','April','May','June','July','August','September','October','November','December']:
    ['Січень','Лютий','Березень','Квітень','Травень','Червень','Липень','Серпень','Вересень','Жовтень','Листопад','Грудень'])[m-1];
  const civil=(j,year=false)=>fd(jdnToGreg(j),year);
  function marks(days){
    const free=days.filter(d=>d.free).length;
    const dates=days.filter(d=>d.memorial).map(d=>civil(d.j));
    return [free?tr('Днів у суцільних періодах','Days in fast-free periods')+' · '+free:'',
      dates.length?tr('Поминальні суботи','Memorial Saturdays')+' · '+dates.join(', '):''].filter(Boolean).join(' · ');
  }
  const memorialLine=(name,title)=>name&&!title.includes(name)?'<p class="ov-memorial">'+esc(name)+'</p>':'';
  const calendarButton=j=>'<button type="button" class="text-button" data-j="'+j+'">'+tr('Відкрити день','Open day')+'</button>';
  const compareButton=j=>'<button type="button" class="text-button" data-compare="'+j+'">'+compareLabel()+'</button>';
  const failed=()=>tr('Бракує даних для цієї дати.','Data is unavailable for this date.');
  function compare(j){
    const blocks=styles.map((style,i)=>{
      const heading='<h3>'+esc(styleLabel(style))+'</h3>';
      try{
        const e=JSON.parse(androidDay(j,i,state.lang));
        const names=exactTitles(e).join(' · ')||e.saints[0]||tr('Без окремого свята','No special feast');
        const fast=displayFast(e.fasting||tr('Піст не зазначено','No fast marked'));
        const status=countdown(j,style,tr,fd);
        return '<section class="ov-card">'+heading+'<p class="ov-date">'+esc(fd(e.old))+'</p>'+
          '<p>'+esc(names)+'</p>'+memorialLine(memorialOf(e),names)+'<p class="muted">'+tr('За календарем · ','Calendar · ')+esc(fast)+'</p>'+
          (status?'<p class="muted" style="white-space:pre-line">'+esc(status)+'</p>':'')+
          (style==='gregorian'?'<p class="muted">'+tr('Фінська православна пасхалія. Читання й устав подано в межах звірених джерел.',
            'Finnish Orthodox Paschalion. Readings and rubrics are shown as far as the available sources establish them.')+'</p>':'')+
          '<details data-rubrics="'+i+'"><summary>'+tr('Читання та устав','Readings and rubrics')+'</summary><div></div></details></section>';
      }catch{return '<section class="ov-card">'+heading+'<p>'+failed()+'</p></section>'}
    });
    return '<button type="button" class="text-button" data-overview-back>‹ '+tr('До огляду року','Back to year')+'</button>'+
      '<h3 class="ov-civil">'+esc(weekday(j))+' · '+civil(j,true)+'</h3>'+calendarButton(j)+'<div class="ov-styles">'+blocks.join('')+'</div>';
  }
  function renderReadings(j,slot){
    const target=slot.querySelector('div');
    if(target.childElementCount)return;
    try{
      const r=JSON.parse(androidDetails(j,+slot.dataset.rubrics,state.lang));
      const style=styles[+slot.dataset.rubrics],day=JSON.parse(androidDay(j,+slot.dataset.rubrics,state.lang));
      target.innerHTML=visibleRubrics(r.rows,day,style,tr).map(row=>{
        if(row.kind==='link')return '<details><summary>'+esc(row.text)+'</summary><p>'+esc(r.guidance)+'</p></details>';
        if(['heading','subheading'].includes(row.kind))return '<h4>'+esc(row.text)+'</h4>';
        if(row.kind!=='meta'&&hasReading?.(row.text))return '<button type="button" class="rubric-text scripture-ref" data-action="passage">'+esc(row.text)+'</button>';
        return '<p>'+esc(row.text)+'</p>';
      }).join('');
    }catch{target.textContent=failed()}
  }
  function weekRows(days){
    return days.map(({j,feast,fast,free,memorial,saint,great})=>
      '<article'+(j===state.j?' class="ov-current"':'')+'><strong>'+esc(weekday(j))+' · '+civil(j)+'</strong>'+
      (feast||saint?'<p'+(great?' class="ov-major"':'')+'>'+esc(feast||saint)+'</p>':'')+
      memorialLine(memorial,feast||saint)+
      (fast?'<p class="ov-fast">'+esc(displayFast(fast))+'</p>':'')+
      (free?'<p class="ov-free">'+esc(free)+'</p>':'')+
      '<div class="ov-actions">'+calendarButton(j)+compareButton(j)+'</div></article>').join('');
  }
  function monthCard(m,days){
    const card=document.createElement('details');
    card.className='ov-month';
    const count=days.filter(d=>d.feast).length,fast=days.filter(d=>d.fast).length;
    const extra=marks(days);
    const bands=days.map(d=>'<i class="'+(d.feast?'is-feast ':'')+(d.great?'is-major ':'')+
      (d.fast?'is-fast ':'')+(d.free?'is-free ':'')+(d.memorial?'is-memorial':'')+'"></i>').join('');
    card.innerHTML='<summary><strong>'+monthLabel(m)+'</strong>'+
      '<span class="ov-count">'+tr('Днів зі святами','Feast days')+' '+count+' · '+tr('Пісних днів','Fasting days')+' '+fast+'</span>'+
      (extra?'<span class="ov-count">'+esc(extra)+'</span>':'')+
      '<span class="ov-bands" aria-hidden="true">'+bands+'</span></summary>';
    card.addEventListener('toggle',()=>{
      if(!card.open||card.childElementCount>1)return;
      for(const week of weeksOf(days)){
        const row=document.createElement('details');
        const end=week.at(-1).j;
        const range=civil(week[0].j)+(week.length>1?' – '+civil(end):'');
        const major=week.find(d=>d.great&&d.feast)||week.find(d=>d.feast);
        row.className='ov-week';
        const labels=marks(week);
        row.innerHTML='<summary>'+range+(major?'<span>'+esc(major.feast)+'</span>':'')+
          (labels?'<span>'+esc(labels)+'</span>':'')+'</summary>';
        row.addEventListener('toggle',()=>{
          if(row.open&&row.childElementCount===1)row.insertAdjacentHTML('beforeend',weekRows(week));
        });
        card.append(row);
      }
    });
    return card;
  }

  function show(){
    let year=state.view==='month'?state.month[0]:jdnToGreg(state.j)[0];
    const field=(name,label)=>'<label><input type="checkbox" name="'+name+'" checked>'+label+'</label>';
    const html='<div class="overview"><section class="ov-home"><form class="ov-year">'+
      '<button type="button" class="text-button" data-shift="-1" aria-label="'+tr('Попередній рік','Previous year')+'">‹</button>'+
      '<input aria-label="'+tr('Рік','Year')+'" type="number" inputmode="numeric" name="year" min="1" max="9999" required value="'+year+'">'+
      '<button type="button" class="text-button" data-shift="1" aria-label="'+tr('Наступний рік','Next year')+'">›</button>'+
      '<button class="text-button" type="submit">'+tr('Перейти','Go')+'</button></form>'+
      '<div class="ov-actions ov-selected"><span>'+civil(state.j,true)+'</span>'+compareButton(state.j)+'</div>'+
      '<details class="ov-export"><summary>'+tr('Експорт календаря · ICS','Export calendar · ICS')+'</summary>'+
      '<div class="ov-actions">'+field('feasts',labelFeasts())+field('fasts',labelFasts())+'</div>'+
      '<p class="muted">'+tr('Події за цивільний рік. Імпортуйте файл у свій календар один раз.','Events for the civil year. Import the file into your calendar once.')+'</p>'+
      '<button type="button" class="text-button" data-ics disabled>'+tr('Зберегти файл ICS','Save ICS file')+'</button></details>'+
      '<ul class="ov-key">'+[['feast',labelFeasts()],['fast',labelFasts()],
        ['free',tr('Суцільні тижні та Святки','Fast-free weeks and Christmastide')],
        ['memorial',tr('Поминальні суботи','Memorial Saturdays')]].map(([k,label])=>
          '<li><i aria-hidden="true" class="is-'+k+'"></i>'+esc(label)+'</li>').join('')+'</ul>'+
      '<p class="ov-status" role="status"></p><div class="ov-months"></div></section>'+
      '<section class="ov-compare" hidden></section></div>';
    open(tr('Огляд року','Year overview')+' · '+styleLabel(),html,'overview');
    const root=document.querySelector('#dialog .overview');
    const body=root.closest('.dialog-body'),home=root.querySelector('.ov-home'),panel=root.querySelector('.ov-compare');
    const input=root.querySelector('[name=year]'),grid=root.querySelector('.ov-months');
    const status=root.querySelector('.ov-status'),save=root.querySelector('[data-ics]');
    const feasts=root.querySelector('[name=feasts]'),fasts=root.querySelector('[name=fasts]');
    let version=0,all=[],ready=false,position=0,invoker=null,resume=null;
    const enableSave=()=>{save.disabled=!ready||(!feasts.checked&&!fasts.checked)||input.valueAsNumber!==year};
    function load(y){
      if(!Number.isInteger(y)||y<1||y>9999)return;
      const token=++version;
      year=y;input.value=y;all=[];ready=false;resume=null;enableSave();
      root.querySelector('[data-shift="-1"]').disabled=y===1;
      root.querySelector('[data-shift="1"]').disabled=y===9999;
      status.textContent=tr('Завантаження…','Loading…');
      grid.replaceChildren();
      grid.setAttribute('aria-busy','true');
      let m=1;
      function next(){
        if(token!==version)return;
        // Opening a passage temporarily detaches the comparison panel.
        // Resume the remaining months when the reader returns to the year.
        if(home.hidden){resume=next;return}
        if(!root.isConnected)return;
        try{
          const days=monthDays(y,m,rec,exactTitles);
          all.push(...days);
          grid.append(monthCard(m,days));
          if(++m<=12){requestAnimationFrame(next);return}
          status.textContent=tr('Кожна смужка позначає один день. Розгорніть місяць, щоб побачити дати.',
            'Each bar represents one day. Expand a month to see the dates.');
          ready=true;enableSave();
        }catch{status.textContent=failed()}
        grid.removeAttribute('aria-busy');
      }
      requestAnimationFrame(next);
    }
    root.querySelector('form').onsubmit=event=>{
      event.preventDefault();
      load(input.valueAsNumber);
    };
    input.oninput=enableSave;
    feasts.onchange=fasts.onchange=enableSave;
    save.onclick=()=>{
      if(save.disabled)return;
      const events=overviewEvents(all,{feasts:feasts.checked,fasts:fasts.checked});
      if(!events.length){status.textContent=tr('Для вибраних категорій немає подій.','No events in the selected categories.');return}
      try{
        const blob=new Blob([overviewIcs(events,state.style,state.lang)],{type:'text/calendar;charset=utf-8'});
        const url=URL.createObjectURL(blob),link=document.createElement('a');
        link.download='orthodox-'+year+'-'+state.style+'-'+state.lang+'.ics';
        link.href=url;
        root.append(link);link.click();link.remove();
        setTimeout(()=>URL.revokeObjectURL(url),60000);
        status.textContent=tr('Подій у файлі','Events in the file')+' · '+events.length;
      }catch{status.textContent=tr('Не вдалося створити файл.','Could not create the file.')}
    };
    root.addEventListener('click',event=>{
      const b=event.target.closest('button');
      if(!b)return;
      if(b.hasAttribute('data-shift'))load(year+Number(b.dataset.shift));
      if(b.hasAttribute('data-compare')){
        const j=Number(b.dataset.compare);
        if(!supported(j))return;
        position=body.scrollTop;invoker=b;
        panel.innerHTML=compare(j);
        for(const entry of panel.querySelectorAll('[data-rubrics]')){
          entry.ontoggle=()=>{if(entry.open)renderReadings(j,entry)};
        }
        home.hidden=true;panel.hidden=false;
        body.scrollTop=0;
        panel.querySelector('[data-overview-back]').focus({preventScroll:true});
      }
      if(b.hasAttribute('data-overview-back')){
        panel.hidden=true;home.hidden=false;panel.replaceChildren();
        if(resume){requestAnimationFrame(resume);resume=null}
        body.scrollTop=position;
        invoker?.focus({preventScroll:true});
      }
    });
    load(year);
  }
  return {show,compare:()=>{
    show();
    document.querySelector('#dialog .overview .ov-selected [data-compare]').click();
  }};
}
