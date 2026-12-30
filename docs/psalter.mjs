function psalmRow([number,text],esc,tr){
  const label=String(number??'');
  if(label==='0')return '<p><em>'+esc(text)+'</em></p>';
  if(label==='-1')return '<p class="rubric-meta"><strong>'+tr('Примітка','Note')+'</strong> · '+esc(text)+'</p>';
  return '<p>'+(label?'<span class="verse-label">'+esc(label)+'</span> ':'')+esc(text)+'</p>';
}

export async function showPsalter(j,{state,open,esc,tr,fd,weekday,rec,styleIndex,serviceTexts,psalmSets}){
  const style=styleIndex();
  const item=JSON.parse(serviceTexts(j,style,state.lang)).find(g=>g.title.startsWith(tr('Псалтир ·','Psalter ·')));
  open(tr('Псалтир','Psalter'),'<article class="rubrics"><h3>'+esc(weekday(j)+' · '+fd(rec(j).civil))+'</h3>'+
    (style===2&&!item?'<p class="rubric-meta">'+tr('Для григоріанського календаря немає щоденного розкладу читання. Доступні всі 20 кафизм.',
      'The Gregorian calendar has no daily reading schedule here. All 20 kathismas are available.')+'</p>':'')+
    (item?.rows||[]).map(line=>'<p>'+esc(line)+'</p>').join('')+
    '<section id="kathismas" aria-live="polite">'+tr('Завантаження…','Loading…')+'</section></article>','psalter');
  const root=document.querySelector('#kathismas');
  try{
    const response=await fetch('./data/psalter-'+(state.lang==='en'?'en':'uk')+'.json');
    if(!response.ok)throw Error();
    const groups=await response.json();
    if(!root.isConnected)return;
    if(groups.length!==20)throw Error();
    const name=i=>tr('Кафизма ','Kathisma ')+(i+1);
    const psalms=groups.flat();
    const sets=psalmSets?JSON.parse(psalmSets(state.lang)):[];
    if(psalmSets&&(psalms.length!==150||psalms.some(([n,rows],i)=>n!==i+1||!rows.length)))throw Error();
    root.innerHTML='<form id="openPsalm" novalidate><label>'+tr('Номер псалма · 1–150','Psalm number · 1–150')+
      '<input name="psalm" type="text" inputmode="numeric" autocomplete="off" required></label>'+
      '<button type="submit" class="text-button">'+tr('Відкрити псалом','Open psalm')+'</button><p role="alert"></p></form>'+
      '<h3>'+tr('Утреня та звичайні часи','Matins and the ordinary Hours')+'</h3><p class="rubric-meta">'+
      tr('Нумерація Септуаґінти. Тексти для довідки. Царські та Пасхальні часи мають інший чин.',
        'Septuagint numbering. Reference texts only. The Royal and Paschal Hours have a different order.')+'</p>'+
      sets.map(([label,nums],i)=>'<button type="button" class="result" data-psalm-set="'+i+'"><span class="name">'+esc(label)+
        '<small>'+nums.join(', ')+'</small></span></button>').join('')+
      '<h3>'+tr('Усі кафизми','All kathismas')+'</h3>'+groups.map((group,i)=>{
      const first=group[0][0],last=group[group.length-1][0];
      const title=first===last?tr('Псалом ','Psalm ')+first:tr('Псалми ','Psalms ')+first+'–'+last;
      return '<button type="button" class="result" data-kathisma="'+i+'"><span class="name">'+esc(name(i)+' · '+title)+'</span></button>';
    }).join('');
    const read=(title,group)=>{
      open(title,'<article class="rubrics">'+group.map(([n,rows])=>'<h3>'+tr('Псалом ','Psalm ')+esc(n)+'</h3>'+
        rows.map(row=>psalmRow(row,esc,tr)).join('')).join('')+
        '<p class="rubric-meta">'+tr('Біблія в перекладі Патріарха Філарета · УПЦ Київського Патріархату','Updated Brenton English Septuagint')+'</p></article>','kathisma');
    };
    const form=document.querySelector('#openPsalm');
    if(form)form.onsubmit=e=>{
      e.preventDefault();
      const input=form.elements.psalm,value=input.value.trim(),n=Number(value);
      const valid=/^[0-9]+$/.test(value)&&Number.isInteger(n)&&n>=1&&n<=150;
      input.setAttribute('aria-invalid',String(!valid));
      form.querySelector('[role=alert]').textContent=valid?'':tr('Уведіть число від 1 до 150.','Enter a number from 1 to 150.');
      if(!valid){input.focus();return}
      read(tr('Псалом ','Psalm ')+n,[psalms[n-1]]);
    };
    root.onclick=e=>{
      const b=e.target.closest('[data-kathisma],[data-psalm-set]');
      if(!b)return;
      if(b.dataset.psalmSet!==undefined){
        const [label,nums]=sets[Number(b.dataset.psalmSet)];
        read(label,nums.map(n=>psalms[n-1]));
      }else{
        const i=Number(b.dataset.kathisma);
        read(name(i),groups[i]);
      }
    };
  }catch{root.textContent=tr('Псалтир недоступний.','Psalter unavailable.')}
}
