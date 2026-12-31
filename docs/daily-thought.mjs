import {jdnToGreg,styleDate,easter,mod,MIN_JDN,MAX_JDN} from './calendar-core.mjs';
const weekdayBucket=id=>{
 let hash=2166136261;
 for(let i=0;i<id.length;i++)hash=Math.imul(hash^id.charCodeAt(i),16777619);
 return (hash>>>0)%14;
};
const styles=['julian','revised','gregorian'];
const weight=(weights,score,...tags)=>{for(const tag of tags)weights.set(tag,Math.max(weights.get(tag)||0,score))};
function gospelThemes(weights,first){
 const m=String(first||'').match(/\b(Mt|Mk|Lk|Jn)\s+(\d+):/);
 if(!m)return;
 const c=+m[2],add=(...tags)=>weight(weights,65,...tags);
 switch(m[1]){
 case 'Mt':
  if(c<=2)add('incarnation','nativity');
  else if(c<=4)add('repentance','theophany','discipleship');
  else if(c===5)add('humility','love','mercy');
  else if(c===6)add('prayer','fasting','charity');
  else if(c===7)add('mercy','faith','discipleship');
  else if(c<=9)add('faith','mercy');
  else if(c===10)add('discipleship','martyrdom');
  else if(c<=13)add('faith','repentance','scripture');
  else if(c===14||c===15)add('faith','charity');
  else if(c===16)add('faith','cross');
  else if(c===17)add('transfiguration','faith');
  else if(c===18)add('humility','love','mercy');
  else if(c<=23)add('humility','discipleship','repentance');
  else if(c===24)add('hope','patience');
  else if(c===25)add('charity','mercy','hope');
  else if(c===26)add('eucharist','prayer','cross');
  else if(c===27)add('cross','martyrdom');
  else add('resurrection','discipleship');break;
 case 'Mk':
  if(c<=2)add('repentance','faith');
  else if(c<=5)add('faith','mercy');
  else if(c===6)add('discipleship','charity');
  else if(c<=10)add('faith','humility','discipleship');
  else if(c<=13)add('prayer','hope','repentance');
  else if(c<=15)add('cross','eucharist');
  else add('resurrection');break;
 case 'Lk':
  if(c<=2)add('incarnation','nativity','theotokos');
  else if(c<=4)add('repentance','theophany');
  else if(c<=9)add('faith','mercy','discipleship');
  else if(c===10)add('charity','love','discipleship');
  else if(c===11)add('prayer','faith');
  else if(c<=14)add('humility','charity','patience');
  else if(c===15)add('repentance','mercy');
  else if(c===16)add('charity','mercy');
  else if(c===17)add('faith','humility');
  else if(c===18)add('prayer','humility');
  else if(c===19)add('repentance','charity');
  else if(c<=21)add('faith','patience');
  else if(c===22)add('eucharist','prayer','cross');
  else if(c===23)add('cross','mercy');
  else add('resurrection','scripture');break;
 case 'Jn':
  if(c===1)add('incarnation','scripture','theophany');
  else if(c===2||c===3)add('faith','theophany');
  else if(c===4)add('prayer','faith');
  else if(c===5)add('faith','mercy');
  else if(c===6)add('eucharist','faith');
  else if(c<=10)add('faith','scripture','discipleship');
  else if(c===11)add('resurrection','hope');
  else if(c===12)add('cross','discipleship');
  else if(c<=17)add('love','peace','pentecost','prayer');
  else if(c<=19)add('cross','martyrdom');
  else add('resurrection','faith');break;
 }
}
export function thoughtWeights(jdn,delta,month,day,firstGospel=''){
 const weights=new Map(),fixed=month*100+day,put=(score,...tags)=>weight(weights,score,...tags);
 if(delta===-7)put(120,'discipleship','faith');
 if(delta===-3)put(130,'eucharist');
 if(delta===-2||delta===-1||delta===-28)put(130,'cross');
 if(delta===0)put(140,'resurrection');
 else if(delta>=1&&delta<=6)put(115,'resurrection');
 else if(delta>=7&&delta<=38)put(60,'resurrection','hope');
 if(delta===39){put(140,'ascension');put(130,'resurrection')}
 else if(delta>=40&&delta<=47)put(90,'ascension','resurrection');
 if(delta===49||delta===50)put(130,'pentecost');
 else if(delta>=51&&delta<=55)put(90,'pentecost','peace');
 if(delta===56||delta===63)put(110,'saints','martyrdom');
 if(delta===-15)put(120,'theotokos');
 if(fixed===1225){put(145,'nativity');put(140,'incarnation')}
 else if(fixed>=1224||fixed===101)put(105,'nativity','incarnation');
 if(fixed===106)put(140,'theophany');
 else if(fixed>=105&&fixed<=114)put(100,'theophany','faith');
 if(fixed===202){put(140,'presentation');put(130,'incarnation','theotokos')}
 if(fixed===325){put(140,'annunciation');put(130,'incarnation','theotokos')}
 if(fixed===806)put(140,'transfiguration');
 if(fixed===815)put(145,'dormition');
 if([815,908,1001,1121].includes(fixed))put(140,'theotokos');
 if(fixed===914)put(140,'cross');
 if([624,629,630].includes(fixed))put(115,'saints','discipleship');
 if(fixed===829)put(130,'martyrdom','repentance');
 if(delta===-49)put(110,'mercy','repentance','love');
 else if(delta>=-77&&delta<=-49)put(75,'repentance','humility');
 else if(delta>=-48&&delta<=-8)put(80,'repentance','fasting','prayer');
 if(delta>=-6&&delta<=-1)put(90,'cross','prayer','repentance');
 if(fixed>=1115&&fixed<=1223)put(80,'fasting','prayer','incarnation');
 if(fixed>=801&&fixed<=814)put(80,'fasting','theotokos');
 if(delta>=57&&fixed<629)put(80,'fasting','prayer','discipleship');
 gospelThemes(weights,firstGospel);
 const weekday=mod(jdn,14);
 if(weekday===2||weekday===4)put(45,'cross','fasting','prayer');
 if(weekday===6)put(45,'resurrection','faith');
 const ordinary=['love','charity','prayer','patience','humility','faith','hope','peace','scripture','discipleship','repentance','mercy'];
 put(35,ordinary[mod(jdn,ordinary.length)]);put(10,'general');
 return weights;
}
export function validateThoughts(input,requireAttribution=false){
 const rows=Array.isArray(input)?input:input?.quotes;
 if(!Array.isArray(rows)||!rows.length)return [];
 const ids=new Set(),periods=Array.isArray(input)?null:input?.authorPeriods;
 for(const row of rows){
  if(!row||!['id','authorUk','authorEn','workUk','workEn','uk','en'].every(k=>typeof row[k]==='string'&&row[k].trim()&&!/https?:\/\//.test(row[k]))||
     ids.has(row.id)||!Array.isArray(row.tags)||!row.tags.length||!row.tags.every(t=>typeof t==='string'&&t.trim()))return [];
  ids.add(row.id);
 }
 const attributions=Array.isArray(input)?null:input?.shareAttributions;
 if(requireAttribution||attributions!==undefined&&attributions!==null||input?.shareAttributionCount!==undefined){
  if(!attributions||typeof attributions!=='object'||Array.isArray(attributions)||!Number.isInteger(input.shareAttributionCount)||input.shareAttributionCount!==Object.keys(attributions).length||(requireAttribution&&input.shareAttributionCount!==167))return [];
  for(const [id,v] of Object.entries(attributions)){
   if(!ids.has(id)||!v||!['project','perseus','ogl'].includes(v.kind)||typeof v.edition!=='string'||!v.edition.trim()||typeof v.url!=='string')return [];
   const publicSource=v.kind==='project'&&v.url==='https://github.com/famous37/kalendar-upckp-android/blob/dev/calendar-next/audit/daily-thoughts-provenance.json'||v.kind==='perseus'&&v.url.startsWith('https://beta.perseus.tufts.edu/')||v.kind==='ogl'&&v.url.startsWith('https://github.com/OpenGreekAndLatin/First1KGreek/');
   if(!publicSource||/\s/.test(v.url)||/corpus\/edition-|https?:\/\//.test(v.edition))return [];
  }
 }
 const withCredit=row=>({...row,shareAttribution:attributions?.[row.id]||null});
 if(periods){
  for(const row of rows){
   const p=periods[row.authorEn];
   if(!Array.isArray(p)||p.length!==2||!p.every(v=>typeof v==='string'&&v.trim()&&!/https?:\/\//.test(v)))return [];
  }
  return rows.map(row=>({...withCredit(row),periodUk:periods[row.authorEn][0],periodEn:periods[row.authorEn][1]}));
 }
 return rows.map(withCredit);
}
export function rankedThoughts(rows,jdn,style,delta,month,day,firstGospel=''){
 if(!rows.length)return [];
 const weights=thoughtWeights(jdn,delta,month,day,firstGospel),themes=new Map();
 let best=0;
 for(const quote of rows)for(const tag of new Set(quote.tags)){
   const score=weights.get(tag)||0;
   if(score>best){themes.clear();best=score}
   if(score===best&&score>0){
     if(!themes.has(tag))themes.set(tag,[]);
     themes.get(tag).push(quote);
   }
 }
 if(!themes.size)themes.set('',[...rows]);
 const keys=[...themes.keys()].sort(),themeIndex=mod(jdn+17*style,keys.length),preferred=new Map(),fallback=new Map();
 const weekday=mod(jdn,14);
 for(let i=0;i<keys.length;i++){
   const pool=themes.get(keys[(i+themeIndex)%keys.length]).sort((a,b)=>a.id<b.id?-1:a.id>b.id?1:0);
   const addPool=(map,items,offset)=>{if(!items.length)return;const start=mod(offset,items.length);for(let n=0;n<items.length;n++){const q=items[(n+start)%items.length];if(!map.has(q.id))map.set(q.id,q)}};
   addPool(preferred,pool.filter(q=>weekdayBucket(q.id)===weekday),Math.floor(jdn/14)+104729*style);
   addPool(fallback,pool.filter(q=>weekdayBucket(q.id)!==weekday),jdn+104729*style);
 }
 return [...preferred.values(),...fallback.values()];
}
export function selectThought(rows,jdn,style,delta,month,day,firstGospel=''){
 return rankedThoughts(rows,jdn,style,delta,month,day,firstGospel)[0]||null;
}
export function selectThoughtAvoiding(rows,jdn,style,delta,month,day,firstGospel,previousEven,nextEven){
 const suitable=rankedThoughts(rows,jdn,style,delta,month,day,firstGospel);
 if(!suitable.length)return null;
 const neighbors=[previousEven,nextEven].filter(Boolean),ids=new Set(neighbors.map(q=>q.id)),authors=new Set(neighbors.map(q=>q.authorEn));
 return suitable.find(q=>!ids.has(q.id)&&!authors.has(q.authorEn))||
   suitable.find(q=>!ids.has(q.id))||suitable.find(q=>previousEven&&q.id!==previousEven.id)||suitable[0];
}
let pending;
async function corpus(){
 if(!pending)pending=fetch(new URL('./data/daily-thoughts.json',import.meta.url))
  .then(r=>{if(!r.ok)throw Error('Offline thought collection unavailable');return r.json()})
  .then(data=>validateThoughts(data,true)).catch(()=>{pending=null;return []});
 return pending;
}
const gospelCache=new Map();
function firstGospel(highlights,j,style){
 const key=4*j+style;if(gospelCache.has(key))return gospelCache.get(key);
 let first='';
 try{
   if(typeof highlights==='function')first=JSON.parse(highlights(j,style,'en',4))[0]||'';
   if(gospelCache.size>=96)gospelCache.delete(gospelCache.keys().next().value);
   gospelCache.set(key,first);
 }catch{}
 return first;
}
export function selectThoughtForDate(rows,j,style,first){
 const [year]=jdnToGreg(j),[,month,day]=styleDate(j,styles[style]);
 return selectThought(rows,j,style,j-easter(year,styles[style]),month,day,first);
}
export function selectThoughtForDay(rows,j,style,gospel){
 if(mod(j,2)===0)return selectThoughtForDate(rows,j,style,gospel(j,style));
 const before=j>MIN_JDN?selectThoughtForDate(rows,j-1,style,gospel(j-1,style)):null;
 const after=j<MAX_JDN?selectThoughtForDate(rows,j+1,style,gospel(j+1,style)):null;
 const [year]=jdnToGreg(j),[,month,day]=styleDate(j,styles[style]);
 return selectThoughtAvoiding(rows,j,style,j-easter(year,styles[style]),month,day,gospel(j,style),before,after);
}
export async function thoughtForDay({j,style,highlights}){
 const rows=await corpus();
 return rows.length?selectThoughtForDay(rows,j,style,(date,s)=>firstGospel(highlights,date,s)):null;
}
export function localizedThought(q,lang){
 if(!q)return null;
 const en=lang==='en',quote=en?q.en:q.uk,name=en?q.authorEn:q.authorUk,work=en?q.workEn:q.workUk;
 const period=en?q.periodEn:q.periodUk,author=name+(period?' ('+period+')':'');
 const full=quote+'\n\n'+author+'\n('+work+')',a=q.shareAttribution;
 let shareFull=full;
 if(a){
  const credit=a.kind==='project'?(en?'Bibliotheca Patrum (Vasyl Shlemko); Open Greek and Latin':'Патрологія — Bibliotheca Patrum (Василь Шлемко); Open Greek and Latin'):a.kind==='perseus'?'Perseus Digital Library / First1KGreek':'Open Greek and Latin / First1KGreek';
  const changes=a.kind==='project'?(en?'Selected excerpt; new English rendering.':'Вибір уривка з перекладу.'):(en?'Selected excerpt; new English translation.':'Вибір уривка; новий український переклад.');
  shareFull+='\n\n'+(en?'Source: ':'Джерело: ')+credit+' · '+a.edition+'\n'+a.url+(a.kind==='project'?'\n'+(en?'Quotation ID: ':'Ідентифікатор цитати: ')+q.id:'')+'\n'+changes+'\nCC BY-SA 4.0: https://creativecommons.org/licenses/by-sa/4.0/';
 }
 return {quote,author,work,full,shareFull};
}
async function copyThought(button,full,done){
 try{
   if(navigator.share){await navigator.share({text:full});return}
   await navigator.clipboard.writeText(full);button.textContent=done;
 }catch(error){
   if(error.name==='AbortError')return;
   // Local fallback is selectable text, never a remote service.
   const textarea=document.createElement('textarea');textarea.readOnly=true;textarea.value=full;textarea.setAttribute('aria-label','Quote');
   textarea.style.cssText='width:100%;min-height:7rem';button.after(textarea);textarea.focus();textarea.select();
 }
}
function fullThoughtMarkup(q,date,tr,esc){
 return '<article class="rubrics daily-thought-full"><p class="rubric-meta">'+esc(date)+'</p><blockquote>'+esc(q.quote)+'</blockquote><p class="daily-thought-citation">'+esc(q.author)+'<br>('+esc(q.work)+')</p><button class="text-button" type="button" data-share-thought>'+tr('Поділитися','Share')+'</button></article>';
}
function wireThought(root,q,tr){const button=root?.querySelector('[data-share-thought]');if(button)button.onclick=()=>copyThought(button,q.shareFull,tr('Скопійовано','Copied'))}
export async function showDailyThought(opts){
 const {j,lang,tr,esc,fd,open}=opts,title=tr('Святоотцівська думка','Patristic thought');
 open(title,'<section id="dailyThoughtReader" aria-live="polite"><p>'+tr('Завантаження…','Loading…')+'</p></section>','reader');
 const root=document.querySelector('#dailyThoughtReader'),q=localizedThought(await thoughtForDay(opts),lang);
 if(!root?.isConnected)return;
 if(!q){root.textContent=tr('Цитата недоступна.','Quotation unavailable.');return}
 root.innerHTML=fullThoughtMarkup(q,fd(jdnToGreg(j)),tr,esc);wireThought(root,q,tr);
}
/** A selected-date quotation, never an external commentary or source link. */
export async function attachDailyThought(opts){
 const {root,j,lang,tr,esc,fd,expanded=false}=opts;
 if(!root)return;
 const q=localizedThought(await thoughtForDay(opts),lang);
 if(!root.isConnected)return;
 if(!q){root.remove();return}
 const title=tr('Святоотцівська думка','Patristic thought'),date=fd(jdnToGreg(j));
 if(expanded){
  root.innerHTML='<h3>'+title+' · '+esc(date)+'</h3>'+fullThoughtMarkup(q,date,tr,esc);wireThought(root,q,tr);
 }else{
  root.innerHTML='<button class="daily-thought-card" type="button" data-open-thought><span class="daily-thought-label">'+title+'</span><span class="daily-thought-quote">'+esc(q.quote)+'</span><span class="daily-thought-citation">'+esc(q.author)+'<br>('+esc(q.work)+')</span></button>';
  root.querySelector('[data-open-thought]').onclick=()=>showDailyThought(opts);
 }
}
