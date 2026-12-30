// Discretionary breaks only in labels. The source and selectable hymns stay unchanged.
export function bookLabel(title){
  return title.replace('Хрестовоскресний','Хресто\u00adвоскресний')
    .replace('Хрестобогородичний','Хресто\u00adбого\u00adродичний')
    .replace('Богородичний','Бого\u00adродичний');
}
const text=x=>typeof x==='string' && x.trim().length>0;
export function validBookList(list){
  if(!Array.isArray(list)||list.length!==33)return false;
  const keys=new Set(),tones=new Array(9).fill(0);
  for(const b of list){
    if(!b||!Number.isInteger(b.tone)||b.tone<1||b.tone>8||!text(b.key)||!text(b.title)||
       !text(b.source)||!b.source.startsWith('https://')||!Array.isArray(b.groups)||!b.groups.length)return false;
    const id=b.key+'/'+b.tone;
    if(keys.has(id))return false;
    keys.add(id);tones[b.tone]++;
    if(!b.groups.every(g=>Array.isArray(g)&&text(g[0])&&Array.isArray(g[1])&&g[1].length&&
      g[1].every(v=>Array.isArray(v)&&text(v[0])&&text(v[1])&&typeof v[2]==='boolean')))return false;
  }
  return tones.slice(1).every((n,i)=>n===(i===0?12:3));
}

export async function showOctoechos(tone,{lang,open,tr,esc}){
  const title=tr('Октоїх','Octoechos');
  const toneLabel=tr('Глас','Tone');
  open(title,'<article id="octoechos" class="rubrics"><p role="status">'+tr('Завантаження…','Loading…')+'</p></article>','octoechos');
  const host=document.getElementById('octoechos');
  try{
    const response=await fetch('./data/octoechos-'+(lang==='en'?'en':'uk')+'.json');
    if(!response.ok)throw Error('Octoechos');
    const list=await response.json();
    if(!validBookList(list))throw Error('Octoechos');
    if(!host.isConnected)return;
    const hint=tr('Переклади для читання, що проходять редакційну перевірку. Подано окремі тексти без уставних повторів.','Reading translations under editorial review. Selected texts are given without prescribed repetitions.');
    const lead=tone?tr('Глас рядової недільної утрені','Tone of ordinary Sunday Matins')+' · '+tone:
      tr('Виберіть глас для перегляду.','Choose a tone to browse.');
    host.innerHTML='<p class="rubric-meta">'+hint+'</p><p>'+lead+'</p><label>'+toneLabel+
      '<select id="octoechosTone">'+Array.from({length:8},(_,i)=>'<option value="'+(i+1)+'">'+toneLabel+' '+(i+1)+'</option>').join('')+
      '</select></label><section data-texts></section>';
    const selector=host.querySelector('select'),area=host.querySelector('[data-texts]');
    selector.value=String(tone||1);
    const paint=()=>{
      const selected=list.filter(b=>b.tone===Number(selector.value));
      area.innerHTML=selected.map((b,i)=>'<button type="button" class="result" data-canon="'+i+'"><span class="name">'+esc(bookLabel(b.title))+'</span></button>').join('');
      area.onclick=e=>{
        const button=e.target.closest('[data-canon]');
        if(!button)return;
        const b=selected[Number(button.dataset.canon)];
        const source=new URL(b.source);
        const mark=tr('Варіянт ірмосу потребує звірення.','This variant of the irmos awaits verification.');
        const content=b.groups.map(([section,rows])=>'<details class="rubric-guidance"><summary>'+esc(section)+'</summary>'+
          rows.map(([label,line,provisional])=>'<h4>'+esc(bookLabel(label))+'</h4>'+
          (provisional?'<p class="rubric-meta">'+mark+'</p>':'')+'<p>'+esc(line)+'</p>').join('')+'</details>').join('');
        const link=source.protocol==='https:'&&!source.username&&!source.password&&!source.port?
          '<p><a href="'+esc(source.href)+'" rel="noopener noreferrer" target="_blank">'+tr('Джерело','Source')+'</a></p>':'';
        open(bookLabel(b.title),'<article class="rubrics" id="octoechosText"><h3>'+toneLabel+' '+b.tone+
          '</h3><p class="rubric-meta">'+hint+'</p>'+content+link+'</article>','canon');
      };
    };
    selector.onchange=paint;
    paint();
  }catch{
    if(host.isConnected)host.textContent=tr('Октоїх недоступний. Перевірте офлайн-пакети.','Octoechos unavailable. Check the offline packs.');
  }
}
