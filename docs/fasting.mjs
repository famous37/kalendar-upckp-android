import {fastSummary,jdnToGreg,MIN_JDN,MAX_JDN} from './calendar-core.mjs';
import {withoutProvenance} from './readings-layout.mjs';

export const dietKey='upckp_hide_diet';
export function hideDiet(){
  try{return localStorage.getItem(dietKey)==='true'}catch{return false}
}
export function displayFast(text,hide=hideDiet()){
  return hide ? text.replace(/(Сирний тиждень|Cheesefare(?: week)?) · (?:без м’яса|no meat)/gu,'$1') : text;
}

// Use the existing calendar engine. Counting boundaries from the selected
// day covers the December/January transition and years with no Apostles’ Fast.
function period(j,style){
  const label=fastSummary(j,style,'uk');
  switch(label){
    case 'Страсний тиждень':case 'Великий піст':return 'Великий піст';
    case 'Петрів піст':case 'Успенський піст':case 'Різдвяний піст':return label;
    default:return '';
  }
}
export function fastingPeriod(j,style){
  if(!Number.isInteger(j)||j<MIN_JDN||j>MAX_JDN||!['julian','revised','gregorian'].includes(style))return null;
  const current=period(j,style);
  for(let days=1;days<=366&&j+days<=MAX_JDN;days++){
    const next=period(j+days,style);
    if(next!==current)return {active:!!current,days,boundary:j+days-(current?1:0),name:current||next};
  }
  return null;
}
export function countdown(j,style,tr,fd){
  const p=fastingPeriod(j,style);
  if(!p)return '';
  const date=fd(jdnToGreg(p.boundary));
  if(p.active)return tr('Залишилося днів разом із цим днем · ','Days left including this date · ')+p.days+
      (fastSummary(j,style,'uk')==='Великий піст'?tr(' (зі Страсним тижнем)',' (including Holy Week)'):'')+'\n'+
      tr('Останній день посту · ','Last fasting day · ')+date;
  return tr('Наступний багатоденний піст · ','Next multi-day fast · ')+tr(p.name,fastSummary(p.boundary,style,'en'))+'\n'+
    tr('Днів до початку · ','Days until it begins · ')+p.days+' · '+date;
}
const calendarLabel=(e,tr,hide)=>displayFast(e.fasting||tr('Піст не зазначено','No fast marked'),hide);

// Filter the visible copy only. Search, service calculations and paper
// editions consume the original rows without losing any rubrics.
export function visibleRubrics(rows,e,style,tr,hide=hideDiet()){
  if(!hide)return rows;
  const visible=[];
  let skip=false;
  for(const row of rows){
    if(row.kind==='link'&&row.text===tr('Настанови щодо посту','Fasting guidance'))continue;
    if(row.kind==='heading'){
      skip=row.text===tr('Піст','Fasting');
      if(skip){
        visible.push(row,{kind:'meta',text:calendarLabel(e,tr,true)});
        continue;
      }
    }
    if(!skip)visible.push(row);
  }
  return visible;
}
// Shared bilingual guidance is exported by the Android engine. Its paragraphs
// remain selectable and readable offline, without duplicating the fasting rules.
export function guidanceMarkup(guidance,esc){
  return String(guidance||'').trim().split(/\n{2,}/).filter(Boolean).map(block=>{
    const split=block.indexOf('\n');
    return split<0?'<p>'+esc(block)+'</p>':
      '<strong>'+esc(block.slice(0,split))+'</strong><p>'+esc(block.slice(split+1))+'</p>';
  }).join('');
}
function fastingRows(plan){return (plan?.supplement||[]).find(g=>g.fasting)?.rows||[]}
function degreeRows(plan,general){return [...new Set(fastingRows(plan).map(r=>r.text).filter(t=>t&&t!==general))]}
export function dayFasting(e,{state,tr,esc,fd,ico,readingPresentation}){
 const hide=hideDiet(),general=calendarLabel(e,tr,hide),status=countdown(e.j,state.style,tr,fd);
 let degree='';
 if(!hide)try{
  const plan=JSON.parse(readingPresentation(e.j,state.style==='julian'?0:state.style==='revised'?1:2,state.lang));
  // First distinct daily degree is the actual source row, not an inferred diet.
  degree=degreeRows(plan,calendarLabel(e,tr,false))[0]||'';
 }catch{/* The season and countdown still remain tappable. */}
 return '<button type="button" class="result fasting-row" data-fasting data-action="fasting"><span class="name"><strong>'+esc(general)+'</strong>'+
  (status?'<small class="fast-countdown">'+esc(status)+'</small>':'')+
  (degree?'<small class="fast-degree">'+esc(degree)+'</small>':'')+
  '</span>'+ico('right')+'</button>';
}
// Guidance owns the supplement that previously occupied the Scripture reader.
// Preserve every source-specific caveat; do not repeat identical degree text
// when it is already the first rubric in the full guidance.
export function buildFastingScreen(plan,e,{state,tr,esc,fd,hide=hideDiet()}){
 const general=calendarLabel(e,tr,hide),status=countdown(e.j,state.style,tr,fd);
 let html='<section class="fasting-summary"><h3>'+esc(general)+'</h3>'+
  (status?'<p class="fast-countdown">'+esc(status)+'</p>':'')+'</section>';
 const guidance=hide?'':String(plan.guidance||'');
 if(!hide){
  const extra=degreeRows(plan,calendarLabel(e,tr,false)).filter(t=>!guidance.includes(t)).map(t=>withoutProvenance(t,tr)).filter(Boolean);
  if(extra.length)html+='<div class="fasting-caveats">'+extra.map(t=>'<p>'+esc(t)+'</p>').join('')+'</div>';
  if(guidance)html+='<section class="reading-guidance">'+guidanceMarkup(guidance,esc)+'</section>';
 }
 for(const g of (plan.supplement||[]).filter(g=>!g.psalter&&!g.fasting)){
  const title=withoutProvenance(g.title,tr),rows=g.rows.map(r=>withoutProvenance(r.text,tr)).filter(Boolean);
  if(rows.length)html+='<section class="fasting-supplement">'+(title?'<h3>'+esc(title)+'</h3>':'')+rows.map(t=>'<p>'+esc(t)+'</p>').join('')+'</section>';
 }
 return html;
}
