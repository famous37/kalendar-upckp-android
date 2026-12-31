// Book 27 in both editions of the same Bible used by the offline Psalter.
// Psalm 151 is outside the calendar's twenty kathismas.
export function psalmOnlineUrl(number,lang){
  if(!Number.isInteger(number)||number<1||number>150)return '';
  return 'https://famous37.github.io/bibliia-upckp-android/#read/27/'+number+'?lang='+(lang==='en'?'en':'uk');
}
function onlineLink(number,label,lang,esc,kind){
  const href=psalmOnlineUrl(number,lang);
  return href?'<p><a class="psalter-online" data-psalter-online="'+kind+'" href="'+esc(href)+
    '" target="_blank" rel="noopener noreferrer">'+esc(label)+'</a></p>':'';
}

function psalmRow([number,text],esc,tr){
  const label=String(number??'');
  if(label==='0')return '<p><em>'+esc(text)+'</em></p>';
  if(label==='-1')return '<p class="rubric-meta"><strong>'+tr('Примітка','Note')+'</strong> · '+esc(text)+'</p>';
  return '<p>'+(label?'<span class="verse-label">'+esc(label)+'</span> ':'')+esc(text)+'</p>';
}

// The engine supplies whole kathismas only. Never infer a reading from the
// numbers in a translated rubric (a psalm or a single antiphon may be named).
function readingLinks(readings,name,range,tr,esc){
  if(!readings?.length)return '';
  const links=[];
  for(const [office,nums] of readings){
    for(const number of nums){
      if(!Number.isInteger(number)||number<1||number>20)return '';
      const i=number-1;
      links.push('<button type="button" class="result" data-daily-kathisma="'+number+'"><span class="name">'+
        esc(office+' · '+name(i))+'<small>'+esc(range(i))+'</small></span></button>');
    }
  }
  return '<h3>'+tr('Кафизми дня','Kathismas for the day')+'</h3>'+links.join('');
}

export async function showPsalter(j,{state,open,esc,tr,dayHeader,styleIndex,psalterNotes,psalmSets,psalterReadings}){
  const style=styleIndex();
  const lang=state.lang==='en'?'en':'uk';
  const notes=JSON.parse(psalterNotes(j,style,state.lang));
  const readings=style!==2&&notes.length&&psalterReadings?JSON.parse(psalterReadings(j,style,state.lang)):[];
  const linked=new Set(readings.map(([office,nums])=>office+': '+nums.join(', ')));
  open(tr('Псалтир','Psalter'),'<article class="rubrics">'+dayHeader(j)+
    (style===2&&!notes.length?'<p class="rubric-meta">'+tr('Для григоріанського календаря немає щоденного розкладу читання. Доступні всі 20 кафизм.',
      'The Gregorian calendar has no daily reading schedule here. All 20 kathismas are available.')+'</p>':'')+
    notes.filter(line=>!linked.has(line)).map(line=>'<p>'+esc(line)+'</p>').join('')+
    onlineLink(1,tr('Відкрити Псалтир онлайн · Псалом 1','Open Psalter online · Psalm 1'),lang,esc,'index')+
    '<section id="kathismas" aria-live="polite">'+tr('Завантаження…','Loading…')+'</section></article>','psalter');
  const root=document.querySelector('#kathismas');
  try{
    const response=await fetch('./data/psalter-'+lang+'.json');
    if(!response.ok)throw Error();
    const groups=await response.json();
    if(!root.isConnected)return;
    if(groups.length!==20)throw Error();
    const name=i=>tr('Кафизма ','Kathisma ')+(i+1);
    const range=i=>{
      const group=groups[i],first=group[0][0],last=group[group.length-1][0];
      return first===last?tr('Псалом ','Psalm ')+first:tr('Псалми ','Psalms ')+first+'–'+last;
    };
    const psalms=groups.flat();
    const sets=psalmSets?JSON.parse(psalmSets(state.lang)):[];
    if(psalmSets&&(psalms.length!==150||psalms.some(([n,rows],i)=>n!==i+1||!rows.length)))throw Error();
    const links=readingLinks(readings,name,range,tr,esc);
    root.innerHTML=links+(links?'<details class="psalm-catalogue"><summary>'+
      tr('Усі псалми й кафизми','All psalms and kathismas')+'</summary>':'')+
      '<form id="openPsalm" novalidate><label>'+tr('Номер псалма · 1–150','Psalm number · 1–150')+
      '<input name="psalm" type="text" inputmode="numeric" autocomplete="off" required></label>'+
      '<button type="submit" class="text-button">'+tr('Відкрити псалом','Open psalm')+'</button><p role="alert"></p></form>'+
      '<h3>'+tr('Утреня та звичайні часи','Matins and the ordinary Hours')+'</h3><p class="rubric-meta">'+
      tr('Нумерація Септуаґінти. Тексти для довідки. Царські та Пасхальні часи мають інший чин.',
        'Septuagint numbering. Reference texts only. The Royal and Paschal Hours have a different order.')+'</p>'+
      sets.map(([label,nums],i)=>'<button type="button" class="result" data-psalm-set="'+i+'"><span class="name">'+esc(label)+
        '<small>'+nums.join(', ')+'</small></span></button>').join('')+
      '<h3>'+tr('Усі кафизми','All kathismas')+'</h3>'+groups.map((_,i)=>
        '<button type="button" class="result" data-kathisma="'+i+'"><span class="name">'+esc(name(i)+' · '+range(i))+'</span></button>'
      ).join('')+(links?'</details>':'');
    const read=(title,group)=>{
      open(title,'<article class="rubrics">'+group.map(([n,rows])=>'<h3>'+tr('Псалом ','Psalm ')+esc(n)+'</h3>'+
        onlineLink(n,tr('Відкрити псалом у Біблії онлайн · Псалом ','Open psalm in the Bible online · Psalm ')+n,lang,esc,'chapter')+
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
      const b=e.target.closest('[data-kathisma],[data-daily-kathisma],[data-psalm-set]');
      if(!b)return;
      if(b.dataset.psalmSet!==undefined){
        const [label,nums]=sets[Number(b.dataset.psalmSet)];
        read(label,nums.map(n=>psalms[n-1]));
      }else{
        const i=b.dataset.dailyKathisma===undefined?Number(b.dataset.kathisma):Number(b.dataset.dailyKathisma)-1;
        if(Number.isInteger(i)&&groups[i])read(name(i),groups[i]);
      }
    };
  }catch{
    root.textContent=[...linked,tr('Псалтир недоступний.','Psalter unavailable.')].join(' · ');
  }
}
