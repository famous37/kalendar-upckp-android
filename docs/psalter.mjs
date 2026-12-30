export async function showPsalter(j,{state,open,esc,tr,fd,weekday,rec,styleIndex,serviceTexts}){
  const item=JSON.parse(serviceTexts(j,styleIndex(),state.lang)).find(g=>g.title.startsWith(tr('Псалтир ·','Psalter ·')));
  open(tr('Псалтир','Psalter'),'<article class="rubrics"><h3>'+esc(weekday(j)+' · '+fd(rec(j).civil))+'</h3>'+
    (item?.rows||[]).map(line=>'<p>'+esc(line)+'</p>').join('')+
    '<h3>'+tr('Усі кафизми','All kathismas')+'</h3><section id="kathismas" aria-live="polite">'+tr('Завантаження…','Loading…')+'</section></article>','psalter');
  const root=document.querySelector('#kathismas');
  try{
    const response=await fetch('./data/psalter-'+(state.lang==='en'?'en':'uk')+'.json');
    if(!response.ok)throw Error();
    const groups=await response.json();
    if(!root.isConnected)return;
    if(groups.length!==20)throw Error();
    const name=i=>tr('Кафизма ','Kathisma ')+(i+1);
    root.innerHTML=groups.map((group,i)=>{
      const first=group[0][0],last=group[group.length-1][0];
      const title=first===last?tr('Псалом ','Psalm ')+first:tr('Псалми ','Psalms ')+first+'–'+last;
      return '<button type="button" class="result" data-kathisma="'+i+'"><span class="name">'+esc(name(i)+' · '+title)+'</span></button>';
    }).join('');
    root.onclick=e=>{
      const button=e.target.closest('[data-kathisma]');
      if(!button)return;
      const i=Number(button.dataset.kathisma);
      open(name(i),'<article class="rubrics">'+groups[i].map(([n,rows])=>'<h3>'+tr('Псалом ','Psalm ')+esc(n)+'</h3>'+
        rows.map(([v,t])=>'<p>'+(v&&String(v)!=='0'?'<span class="verse-label">'+esc(v)+'</span> ':'')+esc(t)+'</p>').join('')).join('')+
        '<p class="rubric-meta">'+tr('Біблія в перекладі Патріарха Філарета · УПЦ Київського Патріархату','Updated Brenton English Septuagint')+'</p></article>','kathisma');
    };
  }catch{root.textContent=tr('Псалтир недоступний.','Psalter unavailable.')}
}
