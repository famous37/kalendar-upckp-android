import {convertDate,styleDate,jdnToGreg,leap} from './calendar-core.mjs';

const parts = date => date.split('-').map(Number);
const occurs = ([,m,d],mmdd) => {
  const [month,day] = parts(mmdd);
  return month===m && day===d;
};
const fold = text => text.toLowerCase().replace(/[’ʼ'‘\u0301\u00ad]/g,'').replace(/‑/g,'-').trim();

// The shared calendar engine transfers February 29 commemorations to
// February 28 in common church years. Keep links available on that day,
// without looking at other dates or overriding its own commemorations.
export function dayLifeTarget(links,churchDate,name,style) {
  const [year,month,day]=churchDate;
  const key=[month,day].map(n=>String(n).padStart(2,'0')).join('-');
  const direct=links[key]?.[name];
  if(direct!==null&&direct!==undefined)return direct;
  if(key==='02-28'&&['julian','revised','gregorian'].includes(style)){
    const transferred=links['02-29']?.[name];
    // A redundant wildcard alias must not resurrect a leap-day saint on
    // 28 February of a leap church year. The direct fixed-date entry wins.
    if(transferred!==null&&transferred!==undefined)return leap(year,style)?undefined:transferred;
  }
  return links['*']?.[name];
}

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



// Never use the day's artwork as a fallback. Other commemorations can share the day.
export function profileArtId(saint,credits) {
  const id=saint.artId;
  return typeof id==='string' && /^[a-z0-9_]+$/.test(id) &&
    Array.isArray(credits) && credits.some(w=>w?.id===id) ? id : null;
}

let catalogue;
function loadRecords(){
  if(!catalogue){
    const read=async file=>{
      const response=await fetch(new URL('./data/'+file+'.json',import.meta.url));
      if(!response.ok)throw Error(file);
      return response.json();
    };
    catalogue=Promise.all([read('saints-starter'),read('church-history').catch(()=>[])])
      .catch(e=>{catalogue=null;throw e});
  }
  return catalogue;
}

// No empty daily links. The full catalogue is always available in Settings.
export async function linkDay(root,{j,style,lang},tr,esc,fd){
  if(!root)return;
  try{
    const [records,milestones]=await loadRecords();
    if(!root.isConnected)return;
    const anniversary=e=>{
      const target=eventTarget(e);
      return target!==null&&j>=target&&occurs(styleDate(j,e.calendar),e.date.slice(5));
    };
    if(!milestones.some(anniversary)&&!records.some(s=>s.history?.some(anniversary)))return;
    const title=tr('Цього дня в історії Церкви','On this day in Church history');
    root.innerHTML='<button class="result" data-action="synaxarion"><span class="name">'+title+
      '<small>'+esc(fd(jdnToGreg(j)))+'</small></span></button>';
    root.parentElement.hidden=false;
  }catch{/* Optional lives must never block the main calendar. */}
}

// Fixed dates, movable feasts and profile keys may point at the very same
// book. Group only by the Android article code, never by a person's name.
export function fullLifeIndex(index,lifeContent,lang){
  const byCode=new Map();
  for(const [key,[code,uk,dates,en]] of Object.entries(index)){
    if(!byCode.has(code)){
      const article=lifeContent(key,lang);
      if(!article?.complete)continue;
      const {lines,period}=article;
      byCode.set(code,{key,name:lines[0],period,lines,dates:new Set(),labels:[uk,en]});
    }
    const book=byCode.get(code);
    for(const date of dates)if(/^\d\d-\d\d$/.test(date))book.dates.add(date);
  }
  const collator=new Intl.Collator(lang,{sensitivity:'base',numeric:true});
  return [...byCode.values()].sort((a,b)=>collator.compare(a.name,b.name));
}
export function findLives(books,input){
  const terms=fold(input).split(/\s+/).filter(Boolean);
  if(!terms.length)return books;
  const titles=[],body=[];
  for(const book of books){
    book.haystack??=fold([book.name,...book.labels,book.period,...book.dates].join(' '));
    if(terms.every(t=>book.haystack.includes(t)))titles.push(book);
    else{
      book.body??=fold(book.lines.slice(1).join(' '));
      if(terms.every(t=>book.haystack.includes(t)||book.body.includes(t)))body.push(book);
    }
  }
  return titles.concat(body);
}

export async function showSaintLibrary({allLives=false,ensureLives,profileKey,lifeTarget,saintRow,state,tr,open,esc,fd,styleLabel,credits,rec,dayHeader,addSaint,back,lifeContent,openFullLife}) {
  const {lang,style,j}=state;
  const title=profileKey?tr('Житіє','Life of the saint'):allLives?tr('Житія святих','Lives of saints'):tr('Синаксар','Synaxarion');
  open(title,'<section id="saintLibrary" class="rubrics" style="overflow-wrap:anywhere">'+dayHeader(j)+
    tr('Завантаження…','Loading…')+'</section>','reader');
  const root=document.getElementById('saintLibrary');
  const calendar=rec(j);
  try {
    const [[records,milestones],articleIndex]=await Promise.all([loadRecords(),ensureLives?.(lang)]);
    if(!root.isConnected)return;
    const today=saintIndex(records,{lang,style,j,milestones});
    const day=tr('На вибраний день','Selected day');
    const history=tr('Історія Церкви','Church history');
    const index=tr('Твори та спадщина','Works and legacy');
    const completeIndex=tr('Усі житія','All lives');
    const findText=tr('Ім’я або слова з житія','Name or words in a life');
    const lives=tr('Житія дня','Lives for this day');
    const search=tr('Пошук у житіях і творах','Search lives and works');
    const eventSearch=tr('Пошук за подією, роком або іменем','Search by event, year or name');
    const categories={
      '':tr('Усі лики','All categories'),
      hierarch:tr('Святителі','Hierarchs'),
      venerable:tr('Преподобні','Venerable saints'),
      equal_apostles:tr('Рівноапостольні','Equals of the Apostles'),
      apostle:tr('Апостоли','Apostles'),
      hieromartyr:tr('Священномученики','Hieromartyrs')
    };
    const fixed=tr('Дні пам’яті','Commemorations');
    const dateLabel=(date,calendar)=>esc(fd(date)+' · '+styleLabel(calendar));
    const heading=text=>'<h3 class="rubric-heading">'+esc(text)+'</h3>';
    const line=text=>'<p class="muted">'+esc(text)+'</p>';
    const targetLink=(target,label)=>target===null?line(label):
      '<button type="button" class="result" data-j="'+target+'"><span class="name">'+esc(label)+'<small>'+
      tr('Цивільна дата','Civil date')+' · '+esc(fd(jdnToGreg(target)))+'</small></span></button>';
    const profile=(s,event=null,byDay=false)=>{
      if(!s&&event){
        const when=fd(parts(event.date))+' · '+styleLabel(event.calendar);
        return '<details class="rubric-guidance"><summary>'+esc(when)+'<br>'+esc(event[lang])+
          '</summary>'+targetLink(eventTarget(event),when)+'</details>';
      }
      const t=s[lang];
      const id=profileArtId(s,credits);
      const art=id?'<button type="button" class="result" data-action="plate:'+id+'">'+
        '<img alt="" loading="lazy" width="48" height="60" style="object-fit:contain" src="./data/art/'+id+'.webp">'+
        '<span class="name">'+tr('Відкрити зображення','View artwork')+'<small>'+esc(t.name)+'</small></span></button>':'';
      const article=lifeContent?.('@'+s.key),complete=article?.complete===true;
      const name=complete?article.lines[0]:t.name;
      const years=complete?(article.period||''):(article?.period||(lang==='en'&&s.yearsEn)||s.years);
      const completeButton=complete?'<button type="button" class="result" data-library-life="'+esc('@'+s.key)+'">'+
        '<span class="name">'+tr('Читати повне житіє','Read the full life')+'</span></button>':'';
      const civilDates=byDay?[]:s.dates.map(mmdd=>fixedTarget(today.church[0],mmdd,style))
        .filter(t=>t!==null).map(t=>fd(jdnToGreg(t)));
      const summary=event ? dateLabel(parts(event.date),event.calendar)+'<br>'+esc(event[lang]) :
        esc(name)+(years?' · '+esc(years):'')+(civilDates.length?'<br><small>'+esc(civilDates.join(' · '))+'</small>':'');
      const dates=s.dates.map(mmdd=>{
        const date=[today.church[0],...parts(mmdd)];
        const target=fixedTarget(date[0],mmdd,style);
        const link=targetLink(target,fd(date)+' · '+styleLabel(style));
        return target===null?link:link+
          '<button type="button" class="result" data-nameday="'+esc(s.key)+'" data-fixed="'+esc(mmdd)+'">'+
          '<span class="name">'+tr('Додати іменини','Add name day')+
          '<small>'+esc(fd(jdnToGreg(target)))+'</small></span></button>';
      }).join('');
      const events=(s.history||[]).map(e=>{
        const target=eventTarget(e);
        return target===null?'':targetLink(target,fd(parts(e.date))+' · '+styleLabel(e.calendar))+'<p>'+esc(e[lang])+'</p>';
      }).join('');
      const content=
        (event?heading(name+(years?' · '+years:'')):'')+art+
        (complete?completeButton:'<p>'+esc(t.life)+'</p>')+
        heading(tr('Твори та спадщина','Works and legacy'))+'<p>'+esc(t.works)+'</p>'+
        heading(fixed)+dates+(events?heading(history)+events:'');
      return profileKey?heading(name+(years?' · '+years:''))+content:
        '<details class="rubric-guidance"><summary>'+summary+'</summary>'+content+'</details>';
    };
    root.addEventListener('click',event=>{
      const full=event.target.closest('button[data-library-life]');
      if(full){openFullLife?.(full.dataset.libraryLife);return;}
      const button=event.target.closest('button[data-nameday]');
      if(!button)return;
      const {nameday,fixed}=button.dataset;
      const saint=records.find(item=>item.key===nameday);
      if(!saint?.dates.includes(fixed))return;
      const target=fixedTarget(today.church[0],fixed,style);
      if(target!==null)addSaint(saint[lang].name,target,style,back);
    });
    if(profileKey){
      const item=records.find(s=>s.key===profileKey);
      if(!item)throw Error('profile');
      root.innerHTML=profile(item);
      return;
    }
    root.innerHTML=dayHeader(j)+
      '<select aria-label="'+esc(title)+'">'+[day,index,history,completeIndex].map(t=>'<option>'+esc(t)+'</option>').join('')+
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
    select.selectedIndex=allLives?3:0;
    let books;
    function renderBooks(){
      list.replaceChildren();
      if(!articleIndex){
        status.textContent=tr('Повна збірка ще не доступна. Відкрийте календар із доступом до мережі.','The complete collection is not available yet. Open the calendar while connected.');
        return;
      }
      books??=fullLifeIndex(articleIndex,lifeContent,lang);
      const matches=findLives(books,input.value);
      status.textContent=matches.length?tr('Житій знайдено','Lives found')+' · '+matches.length:tr('Нічого не знайдено.','No matches.');
      // Keep even an annual collection cheap to open on a small handset.
      let cursor=0;
      const next=document.createElement('button');
      next.type='button';next.className='text-button';
      next.textContent=tr('Показати ще','Show more');
      function more(){
        const batch=matches.slice(cursor,cursor+50);
        const html=batch.map(({key,name,period,dates})=>{
          const when=[...dates].sort().map(d=>fixedTarget(today.church[0],d,style))
            .filter(j=>j!==null).map(j=>fd(jdnToGreg(j)));
          const extra=[period,when.join(' · ')].filter(Boolean).join(' · ');
          return '<button type="button" class="result" data-library-life="'+esc(key)+'"><span class="name">'+esc(name)+
            (extra?'<small>'+esc(extra)+'</small>':'')+'</span></button>';
        }).join('');
        next.remove();
        list.insertAdjacentHTML('beforeend',html);
        cursor+=batch.length;
        if(cursor<matches.length)list.append(next);
      }
      next.onclick=more;
      more();
    }
    function render(){
      const mode=select.selectedIndex;
      root.querySelector('.selected-day').hidden=mode!==0;
      input.hidden=mode===0;
      filters.hidden=mode!==1;
      input.placeholder=mode===3?findText:mode===2?eventSearch:search;
      input.setAttribute('aria-label',input.placeholder);
      if(mode===3){renderBooks();return;}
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
        if(people.length) content+=(mode===0?heading(lives):'')+people.map(s=>profile(s,null,mode===0)).join('');
      }
      if(mode!==1){
        const entries=mode===0?rows.anniversaries:rows.events;
        if(entries.length)content+=(mode===0?heading(history):'')+entries.map(({saint,event})=>profile(saint,event)).join('');
      }
      if(mode===0){
        const other=[...new Set(calendar.saints)].filter(n=>!String(lifeTarget(calendar,n)).startsWith('@'));
        if(other.length)content+=heading(tr('Пам’яті дня','Calendar commemorations'))+
          other.map(n=>saintRow(calendar,n)).join('');
      }
      list.innerHTML=content || (mode===0?'':line(tr('Нічого не знайдено.','No matches.')));
    }
    select.onchange=render;
    input.oninput=render;
    category.onchange=render;
    years.oninput=render;
    render();
  } catch {
    if(root.isConnected)root.innerHTML=dayHeader(j)+calendar.saints.map(name=>'<p>'+esc(name)+'</p>').join('')+
      '<p class="muted">'+tr('Житія недоступні.','Lives unavailable.')+'</p>';
  }
}
