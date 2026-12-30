import {gJdn,jdnToGreg,mdays,MIN_JDN,MAX_JDN} from './calendar-core.mjs';
import {readingKeys} from './scripture-reader.mjs';

// Select only works that the offline edition indexes for an actual reading.
// An excerpt belongs to its work, not necessarily to an individual verse.
export function weekThought(rows,index,quotes={}){
  if(index?.version!==1||!index.readings||!Array.isArray(index.works))return null;
  let first=null;
  for(const {kind,text} of rows){
    if(!['text','note'].includes(kind)||typeof text!=='string')continue;
    for(const key of readingKeys(text)){
      const entries=index.readings[key];
      if(!Array.isArray(entries))continue;
      for(const entry of entries){
        if(!Array.isArray(entry)||entry.length!==3||!Number.isInteger(entry[0])||!entry[1]?.trim())continue;
        const w=index.works[entry[0]];
        if(!w||!['author','title','source'].every(k=>typeof w[k]==='string'&&w[k].trim()))continue;
        const quote=Object.hasOwn(quotes,w.asset)&&typeof quotes[w.asset]==='string'?quotes[w.asset]:'';
        const current={key,text,author:w.author,title:w.title,source:w.source,quote};
        if(quote)return current;
        first??=current;
      }
    }
  }
  return first;
}

export function monthCells(j,sundayFirst=false){
  const [y,m]=jdnToGreg(j),first=gJdn(y,m,1);
  const offset=(first+(sundayFirst?1:0))%7;
  const length=mdays(y,'gregorian')[m-1];
  return Array.from({length:Math.ceil((offset+length)/7)*7},(_,i)=>{
    const current=first+i-offset;
    return i<offset||i>=offset+length||current<MIN_JDN||current>MAX_JDN?null:current;
  });
}

const display=key=>{try{return localStorage.getItem('upckp_week_'+key)==='1'}catch{return false}};
function save(key,value){try{localStorage.setItem('upckp_week_'+key,value?'1':'0')}catch{/* Session only. */}}
async function asset(name){
  const response=await fetch(new URL('./data/'+name+'.json',import.meta.url));
  if(!response.ok)throw Error('Unavailable local edition');
  return response.json();
}

export async function attachWeekWidgets({root,j,lang,style,rec,tr,esc,fd,monthNom,androidDetails}){
  if(!root)return;
  const [year,month]=jdnToGreg(j),en=lang==='en';
  const title=monthNom()[month-1]+' '+year;
  const days=en?['Mo','Tu','We','Th','Fr','Sa','Su']:['Пн','Вт','Ср','Чт','Пт','Сб','Нд'];
  const sunday=tr('Тиждень із неділі','Start week on Sunday');
  const only=tr('Лише назва твору','Show title only');
  root.innerHTML='<section data-thought></section><details class="rubric-guidance"><summary>'+
    tr('Мінікалендар','Mini month')+' · '+esc(title)+'</summary>'+
    '<button type="button" class="text-button" data-sunday>'+sunday+'</button><div data-days></div></details>';
  const calendar=root.querySelector('[data-days]'),switchDay=root.querySelector('[data-sunday]');
  let sundayFirst=display('sunday');
  function drawMonth(){
    switchDay.setAttribute('aria-pressed',String(sundayFirst));
    switchDay.textContent=(sundayFirst?'✓ ':'')+sunday;
    const head=days.map((_,i)=>'<th scope="col">'+days[(i+(sundayFirst?6:0))%7]+'</th>').join('');
    const cells=monthCells(j,sundayFirst).map((date,i)=>{
      let html=i%7===0?'<tr>':'';
      if(date===null)html+='<td></td>';
      else{
        const entry=rec(date);
        const marked=entry.great,selected=date===j;
        const label=fd(entry.civil)+(marked?' · '+tr('Велике свято','Great feast'):'');
        html+='<td><button type="button" data-j="'+date+'" aria-label="'+esc(label)+'"'+(selected?' aria-current="date"':'')+
          ' style="width:100%;min-width:0;min-height:38px;padding:0;'+(marked?'color:var(--accent);font-weight:700;':'')+
          (selected?'text-decoration:underline;text-underline-offset:.2em;background:var(--badge)':'')+'">'+entry.civil[2]+'</button></td>';
      }
      return html+(i%7===6?'</tr>':'');
    }).join('');
    calendar.innerHTML='<table style="width:100%;table-layout:fixed;border-spacing:0;font-size:.92rem" aria-label="'+
      esc(title)+'"><thead><tr>'+head+'</tr></thead><tbody>'+cells+'</tbody></table>';
  }
  switchDay.onclick=()=>{sundayFirst=!sundayFirst;save('sunday',sundayFirst);drawMonth()};
  drawMonth();
  const panel=root.querySelector('[data-thought]');
  panel.setAttribute('aria-busy','true');
  let item=null;
  try{
    const rows=JSON.parse(androidDetails(j,style,lang)).rows;
    const [index,quotes]=await Promise.all([asset(en?'patristic-en':'patristic-uk'),asset('widget-thoughts').catch(()=>({}))]);
    item=weekThought(rows,index,quotes);
  }catch{/* A date without commentary still has its calendar. */}
  panel.removeAttribute('aria-busy');
  const dated=' · '+esc(fd(jdnToGreg(j)));
  if(!item){
    panel.innerHTML='<h3>'+tr('Тлумачення','Commentary')+dated+'</h3><p class="muted">'+
      tr('До читань цього дня у збірці немає тлумачення.','No commentary is available for these readings.')+'</p>';
    return;
  }
  let titleOnly=display('titleOnly');
  function drawThought(){
    const quoted=!!item.quote&&!titleOnly;
    panel.innerHTML='<h3>'+(quoted?tr('Святоотцівська думка','Patristic thought'):tr('Тлумачення','Commentary'))+dated+'</h3>'+
      (quoted?'<p class="rubric-text">'+esc(item.quote)+'</p>':'')+
      '<p>'+esc(item.author)+' · '+esc(item.title)+'</p><p class="rubric-meta">'+esc(item.source)+'</p>'+
      '<button type="button" class="scripture-ref" data-action="passage">'+esc(item.text)+'</button>'+
      (item.quote?'<button class="text-button" type="button" data-title-only aria-pressed="'+titleOnly+'">'+(titleOnly?'✓ ':'')+only+'</button>':'');
    const control=panel.querySelector('[data-title-only]');
    if(control)control.onclick=()=>{
      titleOnly=!titleOnly;save('titleOnly',titleOnly);drawThought();
      panel.querySelector('[data-title-only]').focus({preventScroll:true});
    };
  }
  drawThought();
}
