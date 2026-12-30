const scale=[100,118,140,165];
export function restoreCursor(value,context){
  const zoom=Number.isInteger(value?.zoom)&&scale[value.zoom]?value.zoom:0;
  if(value?.context!==context)return {office:0,progress:0,zoom};
  return {office:Number.isInteger(value.office)&&value.office>=0&&value.office<6?value.office:0,
          progress:Number.isFinite(value.progress)&&value.progress>=0&&value.progress<=1?value.progress:0,zoom};
}
export function serviceChoices(j,tr,esc,ico){
  const labels=[tr('Священник','Priest'),tr('Дяк','Cantor'),tr('Реґент','Choir director')];
  const notes=[tr('Устав і особливості служби','Rubrics and special orders'),
    tr('Читання й кафизми','Readings and kathismas'),tr('Гласи та піснеспіви','Tones and chants')];
  return '<h3>'+tr('Читання за службами','Service reader')+'</h3>'+labels.map((t,i)=>
    '<button type="button" class="result" data-action="office:'+j+':'+i+'"><span class="name">'+esc(t)+
    '<small>'+esc(notes[i])+'</small></span>'+ico('right')+'</button>').join('');
}
export function openOffice(j,role,{bookShelf,state,open,read,save,tr,esc,weekday,fd,rec,exactTitles,servicePlan,accentHymn,styleIndex,hasReading}){
  if(!Number.isInteger(j)||!Number.isInteger(role)||role<0||role>2)return;
  const style=styleIndex(),lang=state.lang,key='office_'+role,context=[j,style,lang].join('/');
  const date=rec(j);
  const cursor=restoreCursor(read(key,null),context);
  const getPlan=()=>JSON.parse(servicePlan(j,style,lang,role,cursor.office));
  let plan=getPlan();
  const options=(list,selected)=>list.map((t,i)=>'<option value="'+i+'"'+(selected===i?' selected':'')+'>'+esc(t)+'</option>').join('');
  const title=plan.roles[role],choices=options(plan.offices,cursor.office);
  open(title,'<article id="serviceReader" class="rubrics"><div class="office-controls">'+
    '<label>'+tr('Богослужіння','Service')+'<select id="officeSelect">'+choices+'</select></label>'+
    '<label>'+tr('Розмір тексту','Text size')+'<select id="officeScale">'+options(scale.map(n=>n+'%'),cursor.zoom)+'</select></label></div>'+
    '<h3>'+esc(weekday(j)+' · '+fd(date.civil))+'</h3>'+exactTitles(date).map(t=>'<p>'+esc(t)+'</p>').join('')+
    '<p class="rubric-meta">'+tr('Поєднання та перенесення служб звіряйте з приписами парафії.',
      'Check combinations and transfers with your parish.')+'</p>'+
    '<div id="officeParts"></div><button type="button" class="text-button" data-action="serviceRead:'+j+'">'+
    tr('Читання та устав','Readings and rubrics')+'</button><button type="button" class="text-button" data-action="psalter:'+j+'">'+
    tr('Псалтир','Psalter')+'</button>'+bookShelf(j)+'</article>','office');
  const root=document.getElementById('serviceReader'),body=root.closest('.dialog-body'),parts=root.querySelector('#officeParts');
  const paint=()=>{
    const specific=plan.sections.some(p=>!cursor.office||p.office===cursor.office||cursor.office===5&&p.type===0);
    const note=plan.sections.length?tr('Окремої добірки для цієї служби немає. Нижче подано матеріяли дня.',
      'No separate selection for this service. See the daily material below.'):
      tr('У цьому виданні немає окремої добірки для вибраної служби.','This edition has no separate selection for the chosen service.');
    const variants=[];
    const reading=t=>{
      const marked=lang==='uk'?accentHymn(t):t;
      if(marked===t)return '<p>'+esc(t)+'</p>';
      const id=variants.push([t,marked])-1;
      return '<p data-variant="'+id+'">'+esc(t)+'</p>';
    };
    const jumpTitle=tr('Перейти до розділу','Go to section');
    const contents=plan.sections.length>1?'<div class="office-controls"><label>'+jumpTitle+
      '<select id="officeJump"><option value="">'+tr('Зміст служби','Service contents')+'</option>'+
      options(plan.sections.map((p,i)=>(i+1)+'. '+p.title),-1)+'</select></label></div>':'';
    parts.innerHTML=contents+(specific?'':'<p class="rubric-meta">'+note+'</p>'+
      (cursor.office?'<button type="button" class="text-button" data-show-day>'+tr('Показати весь день','Show whole day')+'</button>':''))+
      plan.sections.map(p=>'<section data-office="'+p.office+'"><h3 tabindex="-1">'+esc(p.title)+'</h3>'+p.rows.map(t=>
        p.type<=1&&hasReading(t)?'<button type="button" class="rubric-text scripture-ref" data-action="passage">'+esc(t)+'</button>':
        reading(t)).join('')+'</section>').join('')+
      (contents?'<button type="button" class="text-button" data-contents>'+tr('До змісту служби','Back to contents')+'</button>':'');
    if(variants.length){
      parts.insertAdjacentHTML('afterbegin','<label class="accent-choice"><input type="checkbox" id="officeAccents">Наголоси для читання у воскресних тропарях і кондаках</label>');
      const box=parts.querySelector('#officeAccents');
      const update=()=>parts.querySelectorAll('[data-variant]').forEach(p=>{
        p.textContent=variants[Number(p.dataset.variant)][box.checked?1:0];
      });
      box.checked=read('office_accents',false)===true;
      box.onchange=()=>{save('office_accents',box.checked);update();remember()};
      update();
    }
    const jump=parts.querySelector('#officeJump');
    if(jump){
      const focus=element=>{
        element.focus({preventScroll:true});
        body.scrollTop+=element.getBoundingClientRect().top-body.getBoundingClientRect().top-8;
        remember();
      };
      jump.onchange=()=>{
        if(jump.value==='')return;
        const section=parts.querySelectorAll('section[data-office] h3')[Number(jump.value)];
        jump.value='';
        if(section)focus(section);
      };
      parts.querySelector('[data-contents]').onclick=()=>focus(jump);
    }
    const all=parts.querySelector('[data-show-day]');
    if(all)all.onclick=()=>{
      const select=root.querySelector('#officeSelect');select.value='0';
      select.dispatchEvent(new Event('change'));select.focus({preventScroll:true});
    };
    resize();
  };
  const resize=()=>{
    parts.style.fontSize=scale[cursor.zoom]+'%';
    body.scrollTop=cursor.progress*Math.max(0,body.scrollHeight-body.clientHeight);
  };
  const remember=()=>{
    if(!root.isConnected)return;
    cursor.progress=Math.max(0,Math.min(1,body.scrollTop/Math.max(1,body.scrollHeight-body.clientHeight)));
    save(key,{context,...cursor});
  };
  root.querySelector('#officeSelect').onchange=e=>{
    cursor.office=Number(e.target.value);cursor.progress=0;plan=getPlan();paint();remember();
  };
  root.querySelector('#officeScale').onchange=e=>{
    remember();cursor.zoom=Number(e.target.value);resize();remember();
  };
  paint();
  let timer;
  body.addEventListener('scroll',()=>{clearTimeout(timer);timer=setTimeout(remember,180)},{passive:true});
  let lock=null,active=false,generation=0;
  function release(){generation++;lock?.release().catch(()=>{});lock=null}
  async function wake(){
    if(!active||!root.isConnected||document.hidden||!navigator.wakeLock||lock)return;
    const id=++generation;
    try{
      const handle=await navigator.wakeLock.request('screen');
      if(id!==generation||!active||!root.isConnected)await handle.release();
      else {lock=handle;handle.addEventListener('release',()=>{if(lock===handle)lock=null})}
    }catch{/* Screen wake lock is optional. */}
  }
  function visibility(){if(document.hidden){remember();release()}else wake()}
  function pause(){
    active=false;clearTimeout(timer);remember();release();
    document.removeEventListener('visibilitychange',visibility);
    window.removeEventListener('pagehide',remember);
  }
  function resume(){
    active=true;document.addEventListener('visibilitychange',visibility);
    window.addEventListener('pagehide',remember);wake();
  }
  root.addEventListener('pause',pause);root.addEventListener('resume',resume);
  resume();
}

// Keep the evening sheet independent of the selected civil day.
export function inlineOffice(j,{tr,esc,servicePlan,styleIndex,state,fd,rec,exactTitles,hasReading}){
  const date=rec(j);
  const {sections}=JSON.parse(servicePlan(j,styleIndex(),state.lang,0,0));
  const title=j===state.j?'':exactTitles(date).map(t=>'<p>'+esc(t)+'</p>').join('');
  const section=p=>'<section><h4>'+esc(p.title)+'</h4>'+p.rows.map(t=>p.type<=1&&hasReading(t)?
    '<button class="scripture-ref" data-action="passage">'+esc(t)+'</button>':'<p>'+esc(t)+'</p>').join('')+'</section>';
  const more=sections.filter(p=>p.type>1).map(section).join('');
  return '<article class="rubrics inline-office"><h3>'+esc(fd(date.civil))+'</h3>'+title+
    sections.filter(p=>p.type<=1).map(section).join('')+(more?
      '<details class="rubric-guidance"><summary>'+tr('Піснеспіви й устав Псалтиря','Hymns and Psalter rule')+'</summary>'+more+'</details>':'')+'</article>';
}
