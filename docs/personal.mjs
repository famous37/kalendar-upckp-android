// Integer day numbers keep all memorial dates independent of DST and time zones.
import {styleDate,styleJdn,jdnToGreg,gJdn,mdays,MIN_JDN,MAX_JDN} from './calendar-core.mjs';

const KEY='upckp_personal_v1';
const TYPES=['nameday','health','repose'];
const STYLES=['julian','revised','gregorian'];
const validDay=j=>Number.isInteger(j)&&j>=MIN_JDN&&j<=MAX_JDN;
const iso=j=>j?jdnToGreg(j).map((n,i)=>String(n).padStart(i?2:4,'0')).join('-'):'';

export function readCivil(text){
  if(!/^\d{4}-\d\d-\d\d$/.test(text))return 0;
  const j=gJdn(...text.split('-').map(Number));
  return validDay(j)&&iso(j)===text?j:0;
}

export function validPersonalList(list){
  if(!Array.isArray(list)||list.length>500)return false;
  const ids=new Set();
  for(const r of list){
    if(!r||typeof r.id!=='string'||!r.id||ids.has(r.id)||r.id.length>80||
       !TYPES.includes(r.type)||!STYLES.includes(r.style)||
       typeof r.name!=='string'||!r.name.trim()||r.name.length>100||
       typeof r.saint!=='string'||r.saint.length>500)return false;
    if(r.type==='nameday'){
      if(!validDay(r.jdn)||!r.saint.trim())return false;
    }else if(r.style!=='gregorian'||r.saint||(r.jdn!==0&&(r.type!=='repose'||!validDay(r.jdn))))return false;
    ids.add(r.id);
  }
  return true;
}

// Keep namedays in the saved calendar style when the viewing style changes.
export function personalDates(r,from){
  if(!validDay(r.jdn)||!validDay(from)||r.type==='health')return [];
  const nameday=r.type==='nameday';
  const events=nameday?[]:[3,9,40].map(n=>({kind:String(n),j:r.jdn+n-1})).filter(e=>validDay(e.j));
  const style=nameday?r.style:'gregorian';
  const [year,m,d]=styleDate(r.jdn,style);
  let y=Math.max(styleDate(from,style)[0],nameday?1:year+1);
  for(;y<=9999;y++){
    const j=styleJdn(y,m,Math.min(d,mdays(y,style)[m-1]),style);
    if(j<from)continue;
    if(validDay(j))events.push({kind:nameday?'nameday':'anniversary',j});
    break;
  }
  return events;
}

function read(){
  try{
    const raw=localStorage.getItem(KEY);
    const list=raw===null?[]:JSON.parse(raw);
    return validPersonalList(list)?{raw,list}:null;
  }catch{return null} // Never overwrite unreadable entries.
}

export function createPersonal({state,tr,open,esc,rec,recForStyle,fd,render,dayHeader=()=>''}){
  const section=type=>({
    nameday:tr('Іменини та дні пам’яті','Name days and commemorations'),
    health:tr('За здоров’я','For health'),repose:tr('За упокій','For repose')
  })[type];
  const label=kind=>({
    nameday:tr('Іменини','Name day'),'3':tr('3-й день','3rd day'),'9':tr('9-й день','9th day'),
    '40':tr('40-й день','40th day'),anniversary:tr('Роковини','Anniversary')
  })[kind];
  const styleLabel=s=>({
    julian:tr('Юліянський','Julian'),revised:tr('Новоюліянський','Revised Julian'),gregorian:tr('Григоріянський','Gregorian')
  })[s];
  const onDay=j=>(read()?.list||[]).flatMap(r=>personalDates(r,j).filter(e=>e.j===j).map(e=>label(e.kind)+' · '+r.name));
  const button=(key,text,extra='')=>'<button type="button" class="text-button" data-personal="'+key+'" '+extra+'>'+esc(text)+'</button>';
  const wrap=html=>'<section class="personal">'+html+'<p class="personal-error" role="alert"></p></section>';
  const root=()=>document.querySelector('#dialog .personal');
  const error=text=>{
    const node=root().querySelector('.personal-error');
    node.textContent=text;
    node.scrollIntoView({block:'nearest'});
  };
  function commit(snapshot,list){
    if(!validPersonalList(list))return error(tr('Перевірте записи. Максимум 500 імен.','Check the entries. Up to 500 names are supported.'));
    try{
      if(localStorage.getItem(KEY)!==snapshot.raw)return error(tr('Список змінено в іншій вкладці. Відкрийте його знову.','The list changed in another tab. Reopen it before saving.'));
      if(list.length)localStorage.setItem(KEY,JSON.stringify(list));
      else localStorage.removeItem(KEY);
    }catch{return error(tr('Не вдалося зберегти. Перевірте доступ до сховища та вільне місце.','Could not save. Check storage permissions and free space.'))}
    render();
    show();
  }
  function row(r,i,anchor){
    const detail=r.type==='nameday'?esc(r.saint)+' · '+styleLabel(r.style)+' · '+fd(styleDate(r.jdn,r.style),false)
      :r.jdn?tr('Дата упокоєння','Date of repose')+' · '+fd(jdnToGreg(r.jdn)):'';
    const dates=personalDates(r,anchor).map(e=>
      '<button type="button" data-j="'+e.j+'"><span>'+label(e.kind)+'</span><span>'+fd(jdnToGreg(e.j))+' ›</span></button>'
    ).join('');
    return '<article class="personal-entry"><div class="personal-line"><h4>'+esc(r.name)+'</h4>'+
      button('edit',tr('Змінити','Edit'),'data-index="'+i+'" aria-label="'+esc(tr('Змінити запис','Edit entry')+' · '+r.name)+'"')+'</div>'+
      (detail?'<p class="muted">'+detail+'</p>':'')+(dates?'<div class="personal-dates">'+dates+'</div>':'')+'</article>';
  }

  function show(){
    const snapshot=read();
    const title=tr('Пом’яник та іменини','Prayer list and name days');
    if(!snapshot)return open(title,wrap('<p>'+tr('Не вдалося прочитати записи. Перевірте доступ до сховища браузера. Дані збережено без змін.',
      'Local entries could not be read. Check browser storage permissions. Nothing has been changed.')+'</p>'),'personal');
    const {list}=snapshot,anchor=state.j;
    const privacy=tr('Імена зберігаються лише в цьому браузері. Їх бачать інші користувачі цього профілю. Очищення даних сайту вилучить усі записи.',
      'Names stay in this browser. Anyone using this browser profile can see them. Clearing site data removes them.');
    const groups=TYPES.map(type=>{
      const items=list.map((r,i)=>({r,i})).filter(x=>x.r.type===type);
      if(type==='nameday')items.sort((a,b)=>
        (personalDates(a.r,anchor)[0]?.j??Infinity)-(personalDates(b.r,anchor)[0]?.j??Infinity));
      const add=button('add',tr('Додати','Add'),'data-type="'+type+'" aria-label="'+esc(tr('Додати','Add')+' · '+section(type))+'"');
      return '<section class="personal-section"><div class="personal-line"><h3>'+section(type)+'</h3>'+add+'</div>'+
        items.map(({r,i})=>row(r,i,anchor)).join('')+'</section>';
    }).join('');
    const print=list.some(r=>r.type!=='nameday')?button('print',tr('Друк записок · A4','Print prayer slips · A4')):'';
    const help=list.length?'':'<p>'+tr('Тут можна записати імена для молитви за здоров’я й за упокій або зберегти дату іменин.',
      'Save names for prayers for the living and the departed, or add a name day.')+'</p>';
    open(title,wrap(dayHeader(state.j)+help+'<p class="muted">'+privacy+'</p>'+print+groups),'personal');
    root().onclick=event=>{
      const b=event.target.closest('[data-personal]');
      if(!b)return;
      const {personal,type,index}=b.dataset;
      if(personal==='add')edit(snapshot,type);
      if(personal==='edit')edit(snapshot,list[index].type,list[index]);
      if(personal==='print'){
        if(read()?.raw!==snapshot.raw)return show();
        printSlips(list,section,state.lang,tr,esc,error);
      }
    };
  }

  function edit(snapshot,type,current,saint='',anchor=state.j,styleAtOpen=state.style,cancel=show){
    if(!snapshot)return show();
    const nameday=type==='nameday',repose=type==='repose';
    const j=current?current.jdn:nameday?anchor:0;
    const style=current?.style||(nameday?styleAtOpen:'gregorian');
    const name='<label>'+tr('Ім’я','Name')+'<input id="personal-name" required maxlength="100" autocomplete="off" value="'+esc(current?.name||'')+'"></label>';
    const slipNote=nameday?'':'<p class="muted">'+tr('Запишіть ім’я в родовому відмінку, як для церковної записки.','Enter the name as it should appear on a prayer slip.')+'</p>';
    const date=type==='health'?'':'<label>'+(nameday?tr('Цивільна дата іменин','Civil date of the name day')
      :tr('Дата упокоєння, за бажанням','Date of repose, optional'))+
      '<input type="date" id="personal-date" min="'+iso(MIN_JDN)+'" max="'+iso(MAX_JDN)+'" '+(nameday?'required':'')+' value="'+iso(j)+'"></label>';
    const saintField=nameday?
      '<label>'+tr('Щороку за вибраним стилем','Repeat annually in')+'<select id="personal-style">'+
        STYLES.map(s=>'<option value="'+s+'" '+(s===style?'selected':'')+'>'+styleLabel(s)+'</option>').join('')+'</select></label>'+
      '<label>'+tr('Святий або день пам’яті','Saint or commemoration')+'<textarea id="personal-saint" required rows="2" maxlength="500" autocomplete="off">'+esc(current?.saint||saint)+'</textarea></label>'+
      '<details id="personal-choices"><summary>'+tr('Вибрати з пам’ятей дня','Choose from the commemorations of the day')+'</summary><div></div></details>':'';
    const note=(repose?tr('День упокоєння рахуємо за перший день. ','The day of repose counts as day one. '):'')+
      (nameday||repose?tr('У невисокосні роки день пам’яті з 29 лютого припадає на 28 лютого.','In common years, 29 February is observed on 28 February.'):'');
    const buttons='<div class="personal-controls"><button type="submit" class="text-button">'+tr('Зберегти','Save')+'</button>'+
      button('cancel',tr('Скасувати','Cancel'))+(current?button('remove',tr('Вилучити','Remove')):'')+'</div>';
    open(section(type),wrap('<form autocomplete="off">'+name+slipNote+date+saintField+
      (note?'<p class="muted">'+note+'</p>':'')+buttons+'</form>'),'personal');
    const form=root().querySelector('form'),get=key=>form.querySelector('#personal-'+key);
    if(nameday){
      const choices=get('choices'),options=choices.querySelector('div');
      function updateOptions(){
        const day=readCivil(get('date').value);
        const selectedStyle=get('style').value;
        choices.hidden=!day||(!recForStyle&&selectedStyle!==state.style);
        if(choices.hidden)return;
        const e=selectedStyle===state.style?rec(day):recForStyle(day,selectedStyle);
        const names=[...new Set([e.fixedSaint,...e.saints].filter(s=>s&&s.length<=500))];
        choices.hidden=!names.length;
        options.innerHTML=names.map((s,i)=>button('choose',s,'data-index="'+i+'"')).join('');
        options.onclick=ev=>{
          const selected=ev.target.closest('[data-index]');
          if(!selected)return;
          get('saint').value=names[selected.dataset.index];
          choices.open=false;
          get('saint').focus();
        };
      }
      get('date').onchange=updateOptions;
      get('style').onchange=updateOptions;
      updateOptions();
    }
    form.querySelector('[data-personal="cancel"]').onclick=cancel;
    if(current)form.querySelector('[data-personal="remove"]').onclick=()=>{
      if(window.confirm(tr('Вилучити запис?','Remove this entry?')+'\n'+current.name))
        commit(snapshot,snapshot.list.filter(r=>r.id!==current.id));
    };
    form.onsubmit=event=>{
      event.preventDefault();
      const dateText=get('date')?.value||'';
      const record={id:current?.id||globalThis.crypto?.randomUUID?.()||Date.now().toString(36)+'-'+Math.random().toString(36).slice(2),
        type,name:get('name').value.trim(),saint:get('saint')?.value.trim()||'',jdn:readCivil(dateText),style:get('style')?.value||'gregorian'};
      if(!record.name||(nameday&&!record.saint))return error(tr('Заповніть обов’язкові поля.','Complete the required fields.'));
      if((nameday||dateText)&&!record.jdn)return error(tr('Перевірте дату.','Check the date.'));
      if(repose&&record.jdn){
        const now=new Date();
        if(record.jdn>gJdn(now.getFullYear(),now.getMonth()+1,now.getDate())){
          get('date').focus();
          return error(tr('Виберіть сьогоднішню або ранішу дату.','Please choose today or an earlier date.'));
        }
      }
      const list=current?snapshot.list.map(r=>r.id===current.id?record:r):[...snapshot.list,record];
      commit(snapshot,list);
    };
  }
  return {show,addSaint:(name,anchor,style,cancel)=>edit(read(),'nameday',null,name,anchor,style,cancel),onDay};
}

// Create an isolated local preview only on request. Do not copy dates, identifiers,
// saint names or other private data into the document, its URL or its title.
function printSlips(list,section,lang,tr,esc,error){
  const popup=window.open('','_blank');
  if(!popup)return error(tr('Дозвольте відкрити вікно попереднього перегляду.','Allow the print preview window to open.'));
  popup.opener=null;
  const doc=popup.document;
  doc.documentElement.lang=lang;
  doc.title=tr('Записки до храму','Prayer slips');
  const style=doc.createElement('style');
  style.textContent='@page{size:A4 portrait;margin:9mm}*{box-sizing:border-box}body{margin:0;color:#171214;background:#eee;font:16pt/1.27 Georgia,serif}header{position:sticky;top:0;background:#eee;text-align:center;padding:10px}button{font:16px system-ui;padding:12px 24px}main{display:grid;grid-template-columns:95mm 95mm;grid-auto-rows:138mm;width:190mm;margin:0 auto 8mm;background:white;break-after:page}main:last-child{break-after:auto}section{border:.2mm dashed #aaa;padding:6mm;text-align:center;overflow-wrap:anywhere}h1{font-size:18pt;line-height:1.2;margin:0 0 5mm}p{margin:0}@media print{header{display:none}main{margin:0 auto}body{background:white}}';
  doc.head.append(style);
  const toolbar=doc.createElement('header'),print=doc.createElement('button');
  print.textContent=tr('Друкувати або зберегти PDF','Print or save as PDF');
  print.onclick=()=>popup.print();
  toolbar.append(print);
  doc.body.append(toolbar);
  let page;
  function slip(type){
    if(!page||page.childElementCount===4){
      page=doc.createElement('main');
      doc.body.append(page);
    }
    const box=doc.createElement('section');
    box.innerHTML='<h1>☦ '+esc(section(type))+'</h1>';
    page.append(box);
    return box;
  }
  for(const type of ['health','repose']){
    let box;
    for(const r of list.filter(r=>r.type===type)){
      if(!box||box.childElementCount>12)box=slip(type);
      const line=doc.createElement('p');
      line.textContent=r.name;
      box.append(line);
      if(box.scrollHeight>box.clientHeight&&box.childElementCount>2){
        box=slip(type);
        box.append(line);
      }
    }
  }
}
