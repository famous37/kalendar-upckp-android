import {dietKey,hideDiet} from './fasting.mjs';
import {MAX_JDN} from './calendar-core.mjs';

const key='upckp_day_layout_v1',iconKey='upckp_icons';
const sections=['icons','readings','service','fasting','personal','saints'];
const presets={
  full:{order:sections,hidden:[]},
  compact:{order:sections,hidden:['readings','service','personal','saints']},
  liturgical:{order:['service','readings','fasting','saints','icons','personal'],hidden:['personal']}
};

export function sanitiseLayout(value,icons=true){
  const valid=Array.isArray(value?.order)&&value.order.length===sections.length&&sections.every(s=>value.order.includes(s));
  const hidden=sections.filter(k=>k==='icons'?!icons:Array.isArray(value?.hidden)&&value.hidden.includes(k));
  const minutes=value?.minutes;
  return {order:valid?value.order.slice():sections.slice(),hidden,evening:value?.evening===true,
    minutes:Number.isInteger(minutes)&&minutes>=0&&minutes<1440?minutes:1080};
}
function current(icons){
  let value;
  try{value=JSON.parse(localStorage.getItem(key))}catch{}
  return sanitiseLayout(value,icons);
}
export function offerTomorrow(layout,j,today,minutes){
  return layout.evening&&j===today&&j<MAX_JDN&&minutes>=layout.minutes&&minutes<1440;
}
const clock=now=>now.getHours()*60+now.getMinutes();
let timer;
export function inlineEnabled(layout){
  return layout.order[0]==='service'&&!layout.hidden.includes('service');
}
function schedule(layout,j,today,inline){
  clearTimeout(timer);
  if(!layout.evening||j!==today()||j>=MAX_JDN)return;
  const refresh=()=>{
    const row=document.getElementById('tomorrowService');
    if(!row||j!==Number(row.dataset.evening))return;
    const now=new Date();
    const offered=offerTomorrow(layout,j,today(),clock(now));
    row.style.display=offered?'':'none';
    const box=document.getElementById('officeSheet'),target=offered?j+1:j;
    if(inline&&box&&Number(box.dataset.date)!==target){
      box.innerHTML=inline(target);box.dataset.date=String(target);
    }
    if(j===today())timer=setTimeout(refresh,60050-now.getSeconds()*1000-now.getMilliseconds());
  };
  queueMicrotask(refresh);
}
export function dayContent({state,today,tr,esc,fd,ico,jdnToGreg,inline},parts){
  const layout=current(state.icons),j=state.j;
  const expanded=inlineEnabled(layout)&&inline;
  schedule(layout,j,today,expanded);
  const offer=layout.evening&&j===today()&&j<MAX_JDN?
    '<button type="button" id="tomorrowService" class="result rubric-link" style="display:none" data-evening="'+j+'" data-action="serviceRead:'+(j+1)+'"><span class="name">'+
    tr('Читання на завтра','Tomorrow’s readings')+'<small>'+esc(fd(jdnToGreg(j+1)))+'</small></span>'+ico('right')+'</button>':'';
  // The original icon block also contains related-day navigation, which stays available.
  const date=expanded&&layout.evening&&offerTomorrow(layout,j,today(),clock(new Date()))?j+1:j;
  const sheet=expanded?'<div id="officeSheet" data-date="'+date+'">'+expanded(date)+'</div>':'';
  const grouped=layout.order.every((k,i)=>k===sections[i])&&layout.hidden.every(k=>k==='icons');
  if(grouped&&parts.extras){
    return offer+parts.icons()+parts.readings()+parts.fasting()+parts.extras()+parts.saints();
  }
  return offer+sheet+layout.order.map(k=>k==='icons'||!layout.hidden.includes(k)?parts[k]():'').join('');
}
export function showDayLayout({state,tr,open,render,back}){
  const draft=current(state.icons);
  const labels={
    icons:tr('Ікони','Icons'),readings:tr('Читання дня','Daily readings'),
    service:tr('Псалтир','Psalter'),fasting:tr('Піст','Fasting'),
    personal:tr('Пом’яник та іменини','Prayer list and name days'),saints:tr('Святі та пам’яті дня','Saints and commemorations')
  };
  const hhmm=[Math.floor(draft.minutes/60),draft.minutes%60].map(n=>String(n).padStart(2,'0')).join(':');
  open(tr('Вигляд дня','Day layout'),'<form class="personal" id="dayLayout">'+
    '<h3>'+tr('Вибрати готовий вигляд','Choose a preset')+'</h3><div class="personal-controls">'+
    Object.entries({full:tr('Звичайний','Standard'),compact:tr('Стислий','Compact'),liturgical:tr('З читаннями','With readings')})
      .map(([name,label])=>'<button class="text-button" type="button" data-preset="'+name+'">'+label+'</button>').join('')+'</div>'+
    '<section class="personal-section"><h3>'+tr('Розділи','Sections')+'</h3><p>'+tr('Виберіть, що показувати. Змініть число, щоб пересунути розділ.',
      'Choose what to display. Change a number to move a section.')+'</p><div id="layoutRows"></div></section>'+
    '<label class="layout-check"><input type="checkbox" id="hideDiet" '+(hideDiet()?'checked':'')+'>'+
    tr('Приховати відомості про їжу','Hide dietary details')+'</label>'+
    '<p class="muted">'+tr('У календарі й уставі залишаться назви та дати постів.',
      'Keep fasting dates and periods in the calendar and rubrics.')+'</p>'+
    '<section class="personal-section"><h3>'+tr('Вечірня підготовка','Evening preparation')+'</h3>'+
    '<label class="layout-check"><input type="checkbox" id="dayEvening" '+(draft.evening?'checked':'')+'>'+tr('Читання на завтра','Tomorrow’s readings')+'</label>'+
    '<p class="muted">'+tr('О вибраній годині з’явиться посилання на завтра. У вигляді «З читаннями» текст на головній сторінці зміниться автоматично. Цивільна дата залишиться.',
      'At the chosen time, show a link to tomorrow’s readings. Choose With readings to switch the readings automatically. The civil date stays unchanged.')+'</p>'+
    '<label id="eveningLabel">'+tr('Від','From')+'<input id="eveningTime" type="time" value="'+hhmm+'"></label></section>'+
    '<p class="personal-error" role="alert"></p><div class="personal-controls"><button type="submit" class="text-button">'+tr('Зберегти','Save')+
    '</button><button type="button" class="text-button" id="layoutCancel">'+tr('Скасувати','Cancel')+'</button></div></form>','dayLayout');
  const form=document.getElementById('dayLayout'),rows=form.querySelector('#layoutRows');
  const enabled=form.querySelector('#dayEvening'),time=form.querySelector('#eveningTime');
  function updateTime(){
    time.disabled=!enabled.checked;time.required=enabled.checked;
    form.querySelector('#eveningLabel').style.display=enabled.checked?'':'none';
  }
  function rebuild(focus){
    const movable=draft.order.filter(key=>!['service','personal'].includes(key));
    rows.innerHTML=movable.map((k,i)=>'<div class="layout-row"><select aria-label="'+tr('Пересунути розділ · ','Move section · ')+labels[k]+'" data-move="'+k+'">'+
      movable.map((_,n)=>'<option value="'+n+'" '+(n===i?'selected':'')+'>'+(n+1)+'</option>').join('')+'</select>'+
      '<label class="layout-check"><input type="checkbox" data-section="'+k+'" '+(draft.hidden.includes(k)?'':'checked')+'>'+labels[k]+'</label></div>').join('');
    if(focus)rows.querySelector('[data-move="'+focus+'"]').focus({preventScroll:true});
  }
  rows.onchange=e=>{
    const {move,section}=e.target.dataset;
    if(move){
      const movable=draft.order.filter(key=>!['service','personal'].includes(key));
      movable.splice(movable.indexOf(move),1);
      movable.splice(+e.target.value,0,move);
      let slot=0;
      draft.order=draft.order.map(key=>movable.includes(key)?movable[slot++]:key);
      rebuild(move);
    }else if(section){
      draft.hidden=draft.hidden.filter(key=>key!==section);
      if(!e.target.checked)draft.hidden.push(section);
    }
  };
  form.querySelectorAll('[data-preset]').forEach(button=>button.onclick=()=>{
    const preset=presets[button.dataset.preset];
    draft.order=preset.order.slice();draft.hidden=preset.hidden.slice();rebuild();
  });
  enabled.onchange=updateTime;
  form.querySelector('#layoutCancel').onclick=back;
  updateTime();rebuild();
  form.onsubmit=e=>{
    e.preventDefault();
    draft.evening=enabled.checked;
    if(time.value){const [h,m]=time.value.split(':').map(Number);draft.minutes=h*60+m}
    const icons=!draft.hidden.includes('icons');
    try{
      const old=localStorage.getItem(iconKey),before=localStorage.getItem(dietKey);
      localStorage.setItem(iconKey,JSON.stringify(icons));
      try{
        localStorage.setItem(dietKey,JSON.stringify(form.querySelector('#hideDiet').checked));
        localStorage.setItem(key,JSON.stringify(draft));
      }catch(error){
        if(old===null)localStorage.removeItem(iconKey);else localStorage.setItem(iconKey,old);
        if(before===null)localStorage.removeItem(dietKey);else localStorage.setItem(dietKey,before);
        throw error;
      }
    }catch{
      form.querySelector('.personal-error').textContent=tr('Не вдалося зберегти вигляд дня. Перевірте доступ до сховища.',
        'Unable to save the layout. Check storage access.');
      return;
    }
    state.icons=icons;render();back();
    const field=document.querySelector('#dialog [data-setting="icons"]');
    if(field)field.value=String(icons);
  };
}
