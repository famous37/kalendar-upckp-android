import {fastSummary,jdnToGreg,MIN_JDN,MAX_JDN} from './calendar-core.mjs';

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
const unverified=tr=>tr('Докладний харчовий устав фінської пасхалії в цьому виданні не звірено.',
    'The detailed dietary rules of the Finnish Paschalion have not been verified in this edition.');

// Filter the visible copy only. Search, service calculations and paper
// editions consume the original rows without losing any rubrics.
export function visibleRubrics(rows,e,style,tr,hide=hideDiet()){
  if(!hide&&style!=='gregorian')return rows;
  const visible=[];
  let skip=false;
  for(const row of rows){
    if(row.kind==='link'&&row.text===tr('Настанови щодо посту','Fasting guidance'))continue;
    if(row.kind==='heading'){
      skip=row.text===tr('Піст','Fasting');
      if(skip){
        visible.push(row,{kind:'meta',text:calendarLabel(e,tr,true)});
        if(style==='gregorian')visible.push({kind:'meta',text:unverified(tr)});
        continue;
      }
    }
    if(!skip)visible.push(row);
  }
  return visible;
}
export function dayFasting(e,{state,tr,esc,fd,androidDetails,compact=false}){
  const hide=hideDiet();
  const general=calendarLabel(e,tr,hide);
  const status=countdown(e.j,state.style,tr,fd);
  let html='<section class="fast-note" data-fasting><p>'+esc(general)+'</p>'+
    (status?'<p style="white-space:pre-line">'+esc(status)+'</p>':'');
  if(compact)return html+'</section>';
  if(!hide&&state.style==='gregorian')html+='<p>'+unverified(tr)+'</p>';
  else if(!hide){
    let lines=[],guidance='';
    try{
      // Use the detailed rubric itself: Annunciation can override the baseline.
      const details=JSON.parse(androidDetails(e.j,state.style==='julian'?0:1,state.lang));
      guidance=details.guidance;
      let inFast=false;
      for(const row of details.rows){
        if(row.kind==='heading'){inFast=row.text===tr('Піст','Fasting');continue}
        if(inFast&&row.kind==='text'&&row.text!==general)lines.push(row.text);
      }
    }catch{/* The calendar and countdown remain available. */}
    if(lines.length){
      html+='<details class="rubric-guidance"><summary>'+tr('Ступінь посту й настанови','Fasting degree and guidance')+
        '</summary><strong>'+tr('Типікон · устав дня','Typikon · daily rubric')+'</strong>'+
        lines.map(value=>'<p>'+esc(value)+'</p>').join('')+
        (guidance?'<strong>'+tr('Загальні настанови','General guidance')+'</strong><p>'+esc(guidance)+'</p>':'')+'</details>';
    }
  }
  return html+'</section>';
}
