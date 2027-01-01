/** Presentation for the daily Scripture reader only. The shared engine
 * supplies actual service blocks, and no references or source caveats are
 * reconstructed from the browser's locale or date. */
import {hasReading} from './scripture-reader.mjs';

// Match the native concise source presentation, without losing appointment
// status, parish conditions or references required for actual worship.
export function withoutProvenance(value,tr){
 const line=String(value||'');
 if(line===tr('Ранґи служб Мінеї · Типікон, глава 47','Menaion ranks · Typikon, chapter 47'))return '';
 const winter=tr('Лише довідково · ','Reference only · '),notAppointment=tr(' · не уставне призначення УПЦ КП',' · not a UOC-KP appointment');
 if(line.startsWith(winter)&&line.includes(notAppointment)){
  const condition=tr(' · якщо немає призначених читань святому',' · if no saint reading is appointed');
  return winter.slice(0,-3)+(line.includes(condition)?condition:'')+line.slice(line.indexOf(notAppointment));
 }
 const mark=tr(' · Типікон, глава 48: ',' · Typikon, chapter 48: '),chapter=line.indexOf(mark);
 return chapter>=0?line.slice(0,chapter)+tr(' · звірте Маркову главу',' · consult the Mark chapter'):line;
}
export function buildReadingScreen(plan,{tr,esc,ico,j,kathismas=false}){
  const groupHasReading=g=>g.rows.some(r=>hasReading(r.text));
  const displayGroup=(g,parent='')=>{
    const duplicate=g.title===parent||(parent===tr('Божественна літургія','Divine Liturgy')&&g.title===tr('Літургія','Liturgy'));
    const heading=withoutProvenance(g.title,tr);
    let html='<div class="reading-group">'+(!duplicate&&heading?'<h4>'+esc(heading)+'</h4>':'');
    for(const row of g.rows){
      if(row.kind==='cue'&&(row.text===g.title||row.text===parent))continue;
      if(hasReading(row.text)){
        // Preserve the original disjoint key in the existing passage click path.
        html+='<button type="button" class="reading-reference scripture-ref" data-action="passage" data-reading="'+esc(row.text)+'">'+
          '<span>'+esc(row.caption||row.text)+'</span>'+ico('right')+'</button>';
      }else{const shown=withoutProvenance(row.text,tr);if(shown)html+='<p class="'+(row.kind==='cue'||row.kind==='note'?'reading-context':'reading-detail')+'">'+esc(shown)+'</p>';}
    }
    return html+'</div>';
  };
  const expand=(label,content,open=false)=>'<details class="reading-card reading-expand"'+(open?' open':'')+'><summary>'+esc(label)+'</summary>'+content+'</details>';
  const source=String(plan.source||''),warning=/not a published annual appointment|не річне уставне призначення|not UOC-KP appointments|не уставні призначення УПЦ КП/.test(source)?source:'';
  const notes=[...new Set([warning,...(plan.notices||[])].map(n=>withoutProvenance(n,tr)).filter(Boolean))];
  let html='';
  html+='<p class="reading-instruction">'+esc(tr('Торкніться біблійного покликання, щоб відкрити текст. Час початку богослужінь уточнюйте в парафії.',
    'Tap a Bible reference to open the text. Confirm service times with your parish.'))+'</p>';
  if(notes.length)html+='<aside class="reading-notices">'+notes.map(n=>'<p>'+esc(n)+'</p>').join('')+'</aside>';
  let found=false;
  for(const office of plan.offices||[]){
    if(!office.groups.length)continue;
    found||=office.groups.some(groupHasReading);
    html+='<section class="reading-card"><h3>'+esc(office.title)+'</h3>'+office.groups.map(g=>displayGroup(g,office.title)).join('')+'</section>';
  }
  const directions=plan.general||[];
  if(directions.length){
    const generalReadings=directions.some(groupHasReading);
    const noLiturgy=!(plan.offices||[]).some(o=>o.id===4);
    html+=expand(tr('Порядок богослужінь і примітки','Order of services and notes'),directions.map(g=>displayGroup(g)).join(''),
      !found||generalReadings||noLiturgy);
    found||=generalReadings;
  }
  if(!found)html+='<p class="reading-context">'+esc(tr('У звірених джерелах для цього дня окремих біблійних читань не зазначено.',
    'No separate Scripture readings are listed for this day in the verified sources.'))+'</p>';
  html+='<div class="reading-card reading-psalter"><button type="button" class="result" data-action="psalter:'+j+'">'+ico('book')+
    '<span class="name">'+esc(tr('Псалтир','Psalter'))+'<small>'+esc(kathismas?tr('Кафизми дня · усі 150 псалмів офлайн','Daily kathismas · all 150 psalms offline'):
      tr('Усі 150 псалмів · офлайн','All 150 psalms · offline'))+'</small></span>'+ico('right')+'</button></div>';
  return html;
}
