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
export function saintIndex(records,{j,style,lang},query='') {
  const church = styleDate(j,style);
  const terms = fold(query).split(/\s+/).filter(Boolean);
  const saints = records.filter(s=>{
    const text = fold([s.years,...s.dates, ...['uk','en'].flatMap(k=>[s[k].name,s[k].life,s[k].works]),
      ...(s.history||[]).flatMap(e=>[e.date,e.uk,e.en])].join(' '));
    return terms.every(term=>text.includes(term));
  }).sort((a,b)=>a[lang].name.localeCompare(b[lang].name,lang));
  const events = saints.flatMap(saint=>(saint.history||[]).map(event=>({saint,event,target:eventTarget(event)})))
    .filter(({target,event,saint})=>{
      if(target===null)return false;
      // A match in one event must not return every event in the saint's life.
      const line=fold([saint.uk.name,saint.en.name,event.date,event.uk,event.en].join(' '));
      return terms.every(term=>line.includes(term));
    }).sort((a,b)=>a.target-b.target);
  return {church,saints,events,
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

export async function showSaintLibrary({state,tr,open,esc,fd,styleLabel}) {
  const {lang,style,j}=state;
  const title=tr('Синаксар','Synaxarion');
  open(title,'<section id="saintLibrary" class="rubrics" style="overflow-wrap:anywhere">'+tr('Завантаження…','Loading…')+'</section>','reader');
  const root=document.getElementById('saintLibrary');
  try {
    const response=await fetch(new URL('./data/saints-starter.json',import.meta.url));
    if(!response.ok) throw Error('synaxarion');
    const records=await response.json();
    if(!root.isConnected) return;
    const today=saintIndex(records,state);
    const hasDay=today.fixed.length || today.anniversaries.length;
    const day=tr('На вибраний день','Selected day');
    const history=tr('Історія Церкви','Church history');
    const index=tr('Покажчик святих','Index of saints');
    const none=tr('У добірці немає записів на цей день.','No entries for this day in this selection.');
    const search=tr('Пошук у житіях і творах','Search lives and works');
    const eventSearch=tr('Пошук за подією, роком або іменем','Search by event, year or name');
    const fixed=tr('Дні пам’яті','Commemorations');
    const dateLabel=(date,calendar)=>esc(fd(date)+' · '+styleLabel(calendar));
    const heading=text=>'<h3 class="rubric-heading">'+esc(text)+'</h3>';
    const line=text=>'<p class="muted">'+esc(text)+'</p>';
    const targetLink=(target,label)=>target===null?line(label):
      '<button type="button" class="result" data-j="'+target+'"><span class="name">'+esc(label)+'<small>'+
      tr('Цивільна дата','Civil date')+' · '+esc(fd(jdnToGreg(target)))+'</small></span></button>';
    const profile=(s,event=null)=>{
      const t=s[lang];
      const summary=event ? dateLabel(parts(event.date),event.calendar)+'<br>'+esc(event[lang]) :
        esc(t.name)+' · '+esc(s.years);
      const dates=s.dates.map(mmdd=>{
        const date=[today.church[0],...parts(mmdd)];
        return targetLink(fixedTarget(date[0],mmdd,style),fd(date)+' · '+styleLabel(style));
      }).join('');
      const events=(s.history||[]).map(e=>{
        const target=eventTarget(e);
        return target===null?'':targetLink(target,fd(parts(e.date))+' · '+styleLabel(e.calendar))+'<p>'+esc(e[lang])+'</p>';
      }).join('');
      return '<details class="rubric-guidance"><summary>'+summary+'</summary>'+
        (event?heading(t.name+' · '+s.years):'')+'<p>'+esc(t.life)+'</p>'+
        heading(tr('Твори та спадщина','Works and legacy'))+'<p>'+esc(t.works)+'</p>'+
        heading(fixed)+dates+(events?heading(history)+events:'')+
        heading(tr('Джерела','Sources'))+s.sources.map(r=>sourceLink(r,esc)).join('')+'</details>';
    };
    root.innerHTML='<p>'+dateLabel(today.church,style)+'</p>'+(hasDay?'':line(none))+
      '<select aria-label="'+esc(title)+'">'+[day,index,history].map(t=>'<option>'+esc(t)+'</option>').join('')+
      '</select><input type="search" maxlength="100" aria-label="'+esc(search)+'" placeholder="'+esc(search)+'">'+
      '<div data-saint-list></div>';
    const select=root.querySelector('select'),input=root.querySelector('input'),list=root.querySelector('[data-saint-list]');
    select.selectedIndex=hasDay?0:1;
    function render(){
      const mode=select.selectedIndex;
      input.hidden=mode===0;
      input.placeholder=mode===2?eventSearch:search;
      input.setAttribute('aria-label',input.placeholder);
      const rows=mode!==0 && input.value ? saintIndex(records,{lang,style,j},input.value) : today;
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
    select.onchange=render;
    input.oninput=render;
    render();
  } catch {
    if(root.isConnected)root.textContent=tr('Не вдалося відкрити Синаксар.','Could not open the Synaxarion.');
  }
}
