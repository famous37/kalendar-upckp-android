import {convertDate,styleDate,jdnToGreg} from './calendar-core.mjs';

const parts = date => date.split('-').map(Number);
const occurs = ([,m,d],mmdd) => {
  const [month,day] = parts(mmdd);
  return month===m && day===d;
};
const fold = text => text.toLowerCase().replace(/[’ʼ'‘\u0301\u00ad]/g,'').replace(/‑/g,'-').trim();

// A commemoration belongs to the selected church year. A historical date
// retains its own calendar, even when the reader changes calendar styles.
export function fixedTarget(year,mmdd,style) {
  if (!/^\d{2}-\d{2}$/.test(mmdd)) return null;
  return convertDate(year,...parts(mmdd),style);
}
export function eventTarget(event) {
  if (!['julian','gregorian'].includes(event.calendar) || !/^\d{4}-\d{2}-\d{2}$/.test(event.date)) return null;
  return convertDate(...parts(event.date),event.calendar);
}
export function lifePeriod(input){
  const value=input.trim();
  if(!value)return [1,9999];
  const match=value.match(/^(\d{1,4})(?:\s*[-–—]\s*(\d{1,4}))?$/);
  if(!match)return null;
  const start=Number(match[1]),end=Number(match[2]||match[1]);
  return start>0 && end>=start?[start,end]:null;
}

export function saintIndex(records,{j,style,lang,milestones=[]},query='',{category='',period=''}={}) {
  const range=lifePeriod(period);
  const church = styleDate(j,style);
  const terms = fold(query).split(/\s+/).filter(Boolean);
  const saints = records.filter(s=>{
    if(!range || category && s.category!==category)return false;
    if(period.trim()){
      // Unknown birth dates do not imply that every earlier year is a match.
      const [born,died]=s.lifeYears||[];
      if(!died || range[1]<(born??died) || range[0]>died)return false;
    }
    const text = fold([s.years,s.yearsEn||'',...s.dates, ...['uk','en'].flatMap(k=>[s[k].name,s[k].life,s[k].works]),
      ...(s.history||[]).flatMap(e=>[e.date,e.uk,e.en])].join(' '));
    return terms.every(term=>text.includes(term));
  }).sort((a,b)=>a[lang].name.localeCompare(b[lang].name,lang));
  const events = saints.flatMap(saint=>(saint.history||[]).map(event=>({saint,event,target:eventTarget(event)})))
    .concat(milestones.map(event=>({saint:null,event,target:eventTarget(event)})))
    .filter(({target,event,saint})=>{
      if(target===null)return false;
      // A match in one event must not return every event in the saint's life.
      const line=fold([saint?.uk.name,saint?.en.name,event.date,event.uk,event.en].join(' '));
      return terms.every(term=>line.includes(term));
    }).sort((a,b)=>a.target-b.target);
  return {church,saints,events,invalidPeriod:!range,
    fixed: saints.filter(s=>s.dates.some(date=>occurs(church,date))),
    anniversaries: events.filter(({target,event})=>j>=target && occurs(styleDate(j,event.calendar),event.date.slice(5)))};
}

function sourceLink(source,esc) {
  try {
    const url = new URL(source.url);
    if (url.protocol==='https:' && !url.username && !url.password && !url.port)
      return '<p><a target="_blank" rel="noopener noreferrer" href="'+esc(url.href)+'">'+esc(source.title)+'</a></p>';
  } catch { /* Keep a malformed citation readable as plain text. */ }
  return '<p>'+esc(source.title)+'</p>';
}

// Never use the day's artwork as a fallback. Other commemorations can share the day.
export function profileArtId(saint,credits) {
  const id=saint.artId;
  return typeof id==='string' && /^[a-z0-9_]+$/.test(id) &&
    Array.isArray(credits) && credits.some(w=>w?.id===id) ? id : null;
}

export async function showSaintLibrary({state,tr,open,esc,fd,styleLabel,credits,addSaint,back}) {
  const {lang,style,j}=state;
  const title=tr('Синаксар','Synaxarion');
  open(title,'<section id="saintLibrary" class="rubrics" style="overflow-wrap:anywhere">'+tr('Завантаження…','Loading…')+'</section>','reader');
  const root=document.getElementById('saintLibrary');
  try {
    const response=await fetch(new URL('./data/saints-starter.json',import.meta.url));
    if(!response.ok) throw Error('synaxarion');
    const records=await response.json();
    let milestones=[];
    try{
      const extra=await fetch(new URL('./data/church-history.json',import.meta.url));
      if(extra.ok){const items=await extra.json();if(Array.isArray(items))milestones=items}
    }catch{/* Older offline installations still carry the lives. */}
    if(!root.isConnected) return;
    const today=saintIndex(records,{...state,milestones});
    const hasDay=today.fixed.length || today.anniversaries.length;
    const day=tr('На вибраний день','Selected day');
    const history=tr('Історія Церкви','Church history');
    const index=tr('Покажчик святих','Index of saints');
    const none=tr('У добірці немає записів на цей день.','No entries for this day in this selection.');
    const search=tr('Пошук у житіях і творах','Search lives and works');
    const eventSearch=tr('Пошук за подією, роком або іменем','Search by event, year or name');
    const categories={
      '':tr('Усі лики','All categories'),
      hierarch:tr('Святителі','Hierarchs'),
      venerable:tr('Преподобні','Venerable saints'),
      equal_apostles:tr('Рівноапостольні','Equals of the Apostles'),
      apostle:tr('Апостоли','Apostles')
    };
    const fixed=tr('Дні пам’яті','Commemorations');
    const dateLabel=(date,calendar)=>esc(fd(date)+' · '+styleLabel(calendar));
    const heading=text=>'<h3 class="rubric-heading">'+esc(text)+'</h3>';
    const line=text=>'<p class="muted">'+esc(text)+'</p>';
    const targetLink=(target,label)=>target===null?line(label):
      '<button type="button" class="result" data-j="'+target+'"><span class="name">'+esc(label)+'<small>'+
      tr('Цивільна дата','Civil date')+' · '+esc(fd(jdnToGreg(target)))+'</small></span></button>';
    const profile=(s,event=null)=>{
      if(!s&&event){
        const when=fd(parts(event.date))+' · '+styleLabel(event.calendar);
        return '<details class="rubric-guidance"><summary>'+esc(when)+'<br>'+esc(event[lang])+
          '</summary>'+targetLink(eventTarget(event),when)+heading(tr('Джерело','Source'))+
          sourceLink(event.source,esc)+'</details>';
      }
      const t=s[lang];
      const id=profileArtId(s,credits);
      const art=id?'<button type="button" class="result" data-action="plate:'+id+'">'+
        '<img alt="" loading="lazy" width="48" height="60" style="object-fit:contain" src="./data/art/'+id+'.webp">'+
        '<span class="name">'+tr('Відкрити зображення','View artwork')+'<small>'+esc(t.name)+'</small></span></button>':'';
      const years=(lang==='en'&&s.yearsEn)||s.years;
      const summary=event ? dateLabel(parts(event.date),event.calendar)+'<br>'+esc(event[lang]) :
        esc(t.name)+' · '+esc(years);
      const dates=s.dates.map(mmdd=>{
        const date=[today.church[0],...parts(mmdd)];
        const target=fixedTarget(date[0],mmdd,style);
        const link=targetLink(target,fd(date)+' · '+styleLabel(style));
        return target===null?link:link+'<button type="button" class="result" data-action="service:'+target+'">'+
          '<span class="name">'+tr('Богослужіння цього дня','Service on this date')+
          '<small>'+esc(fd(jdnToGreg(target)))+'</small></span></button>'+
          '<button type="button" class="result" data-nameday="'+esc(s.key)+'" data-fixed="'+esc(mmdd)+'">'+
          '<span class="name">'+tr('Додати іменини','Add name day')+
          '<small>'+esc(fd(jdnToGreg(target)))+'</small></span></button>';
      }).join('');
      const events=(s.history||[]).map(e=>{
        const target=eventTarget(e);
        return target===null?'':targetLink(target,fd(parts(e.date))+' · '+styleLabel(e.calendar))+'<p>'+esc(e[lang])+'</p>';
      }).join('');
      return '<details class="rubric-guidance"><summary>'+summary+'</summary>'+
        (event?heading(t.name+' · '+years):'')+art+'<p>'+esc(t.life)+'</p>'+
        heading(tr('Твори та спадщина','Works and legacy'))+'<p>'+esc(t.works)+'</p>'+
        heading(fixed)+dates+(events?heading(history)+events:'')+
        heading(tr('Джерела','Sources'))+s.sources.map(r=>sourceLink(r,esc)).join('')+'</details>';
    };
    root.innerHTML='<p>'+dateLabel(today.church,style)+'</p>'+(hasDay?'':line(none))+
      '<select aria-label="'+esc(title)+'">'+[day,index,history].map(t=>'<option>'+esc(t)+'</option>').join('')+
      '</select><input type="search" maxlength="100" aria-label="'+esc(search)+'" placeholder="'+esc(search)+'">'+
      '<div data-saint-filters>'+
      '<label>'+tr('Лик святости','Category of saints')+'<select name="saintCategory">'+
      Object.entries(categories).map(([key,text])=>'<option value="'+key+'">'+esc(text)+'</option>').join('')+
      '</select></label><label>'+tr('Роки життя','Years of life')+
      '<input type="text" name="lifeYears" maxlength="16" aria-describedby="lifeHint" placeholder="'+
      tr('360 або 350–380','360 or 350–380')+'"></label>'+
      '<small id="lifeHint" class="muted">'+tr('Якщо відомий лише рік упокоєння, пошук враховує цей рік. Житія без років шукайте за іменем. ≈ позначає приблизну дату.',
      'If only the year of death is known, the filter uses that year. Search by name when only the century is known. ≈ marks an approximate date.')+'</small></div>'+
      '<div class="muted" role="status"></div><div data-saint-list></div>';
    const select=root.querySelector('select'),input=root.querySelector('input'),list=root.querySelector('[data-saint-list]');
    const filters=root.querySelector('[data-saint-filters]'),category=filters.querySelector('select');
    const years=filters.querySelector('input'),status=root.querySelector('[role=status]');
    select.selectedIndex=hasDay?0:1;
    function render(){
      const mode=select.selectedIndex;
      input.hidden=mode===0;
      filters.hidden=mode!==1;
      input.placeholder=mode===2?eventSearch:search;
      input.setAttribute('aria-label',input.placeholder);
      const options=mode===1?{category:category.value,period:years.value}:{};
      const rows=mode===0?today:saintIndex(records,{lang,style,j,milestones},input.value,options);
      years.setAttribute('aria-invalid',String(rows.invalidPeriod));
      status.textContent='';
      if(rows.invalidPeriod){
        status.textContent=tr('Уведіть рік або проміжок від 1 до 9999, наприклад 350–380.',
          'Enter a year or range from 1 to 9999, for example 350–380.');
        list.replaceChildren();
        return;
      }
      if(mode===1)status.textContent=tr('Знайдено святих','Saints found')+' · '+rows.saints.length;
      let content='';
      if(mode!==2){
        const people=mode===0?rows.fixed:rows.saints;
        if(people.length) content+=(mode===0?heading(fixed):'')+people.map(s=>profile(s)).join('');
      }
      if(mode!==1){
        const entries=mode===0?rows.anniversaries:rows.events;
        if(entries.length)content+=(mode===0?heading(history):'')+entries.map(({saint,event})=>profile(saint,event)).join('');
      }
      list.innerHTML=content || (mode===0?'':line(tr('Нічого не знайдено.','No matches.')));
    }
    list.addEventListener('click',event=>{
      const button=event.target.closest('button[data-nameday]');
      if(!button)return;
      const {nameday,fixed}=button.dataset;
      const saint=records.find(item=>item.key===nameday);
      if(!saint?.dates.includes(fixed))return;
      const target=fixedTarget(today.church[0],fixed,style);
      if(target!==null)addSaint(saint[lang].name,target,style,back);
    });
    select.onchange=render;
    input.oninput=render;
    category.onchange=render;
    years.oninput=render;
    render();
  } catch {
    if(root.isConnected)root.textContent=tr('Не вдалося відкрити Синаксар.','Could not open the Synaxarion.');
  }
}
