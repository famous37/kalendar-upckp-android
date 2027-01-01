import {artistEn} from './gallery.mjs';
import {encodeDate} from './calendar-core.mjs';

export const cardSizes=[[1080,1080],[1080,1350],[1080,1920],[3840,2160]];
const ivory='#fff4de',gold='#ecc889',muted='#dec8ad';
const serif='CalendarSerif, Georgia, serif';

export function cardCredit(work,en){
  if(!work)return '';
  const artist=en?artistEn(work):work.artist;
  return [artist,work.license,...(/^CC BY/.test(work.license)?
    [work.source,work.licenseUrl,(en?work.changes_en:work.changes)]:[])].filter(Boolean).join(' · ');
}

// Fit complete lines without stretching the type or truncating references.
function block(c,text,x,y,width,height,size,color,font=serif){
  if(!text)return;
  const words=text.trim().split(/\s+/);
  let rows;
  do{
    c.font=size+'px '+font;
    rows=[];
    let line='';
    for(const word of words){
      if(line&&c.measureText(line+' '+word).width>width){rows.push(line);line=''}
      if(c.measureText(word).width<=width)line+=(line?' ':'')+word;
      else for(const letter of word){
        if(line&&c.measureText(line+letter).width>width){rows.push(line);line=''}
        line+=letter;
      }
    }
    if(line)rows.push(line);
    if(rows.length*size*1.30<=height)break;
    size--;
  }while(size>=4);
  if(size<4)throw new Error('Text does not fit');
  c.textAlign='center';c.textBaseline='middle';c.fillStyle=color;
  rows.forEach((line,i)=>c.fillText(line,x,y+(i-(rows.length-1)/2)*size*1.30));
}

export function drawCard(canvas,data,image,size,preview=false){
  const [w,h]=cardSizes[size];
  const fit=preview?Math.min(1,930/Math.max(w,h)):1;
  canvas.width=Math.round(w*fit);canvas.height=Math.round(h*fit);
  const W=w*1080/Math.min(w,h),H=h*1080/Math.min(w,h),wide=W>H,story=H>1600;
  const c=canvas.getContext('2d',{alpha:false});
  if(!c)throw new Error('Canvas unavailable');
  c.scale(canvas.width/W,canvas.height/H);
  c.imageSmoothingEnabled=true;c.imageSmoothingQuality='high';
  const bg=c.createLinearGradient(0,0,W,H);
  bg.addColorStop(0,'#542633');bg.addColorStop(1,'#231620');
  c.fillStyle=bg;c.fillRect(0,0,W,H);
  const frame=(x,y,a,b,t,color)=>{
    c.strokeStyle=color;c.lineWidth=t;c.strokeRect(x,y,a,b);
  };
  const line=(x1,y1,x2,y2,t=2,color=gold)=>{
    c.beginPath();c.moveTo(x1,y1);c.lineTo(x2,y2);c.lineWidth=t;c.strokeStyle=color;c.stroke();
  };
  const cross=(x,y,r)=>{
    line(x,y-r,x,y+r,.105*r);line(x-.66*r,y-.15*r,x+.66*r,y-.15*r,.105*r);
    line(x-.36*r,y-.68*r,x+.36*r,y-.68*r,.095*r);
    line(x-.4*r,y+.34*r,x+.4*r,y+.65*r,.095*r);
  };
  frame(31,31,W-62,H-62,2,gold);frame(42,42,W-84,H-84,1,'#ad8760');
  for(const x of [42,W-42])for(const y of [42,H-42]){
    c.save();c.translate(x,y);c.rotate(Math.PI/4);c.fillStyle=gold;c.fillRect(-6,-6,12,12);c.restore();
  }
  const cx=wide?.705*W:W/2,tw=wide?.46*W:.82*W;
  const custom=!!data.caption,long=custom&&data.title.length>110;
  const header=wide?H*(custom?.119:.162):H*(story?.107:.093);
  block(c,data.brand,cx,header,tw,54,wide?29:25,gold,'system-ui, sans-serif');
  const ax=wide?.255*W:W/2,ay=H*(wide?.473:custom?(story?.301:long?.266:.289):story?.361:.34);
  const aw=wide?.368*W:.79*W,ah=H*(wide?.727:custom?(story?.301:long?.234:.285):story?.406:.392);
  if(image){
    const f=Math.min(aw/image.naturalWidth,ah/image.naturalHeight);
    const a=image.naturalWidth*f,b=image.naturalHeight*f,x=ax-a/2,y=ay-b/2;
    frame(x-11,y-11,a+22,b+22,2,gold);
    c.drawImage(image,x,y,a,b);
  }else{
    const r=Math.min(aw,ah)*.43;
    for(const radius of [r,r*.92]){
      c.strokeStyle=gold;c.lineWidth=2;c.beginPath();c.arc(ax,ay,radius,0,2*Math.PI);c.stroke();
    }
    cross(ax,ay,.61*r);
  }
  const ornament=H*(custom?(wide?.214:story?.491:long?.43:.481):wide?.265:story?.612:.59);
  line(cx-155,ornament,cx-42,ornament);line(cx+42,ornament,cx+155,ornament);
  cross(cx,ornament,wide?33:23);
  if(custom){
    const start=wide?.26:story?.514:long?.462:.512;
    block(c,data.title,cx,(start+(wide?.58:.697))*H/2,tw,((wide?.58:.697)-start)*H,wide?54:46,ivory);
    block(c,data.caption,cx,H*(wide?.629:.745),tw,.067*H,wide?29:25,gold,'system-ui, sans-serif');
  }else block(c,data.title,cx,(wide?.456:story?.70:.694)*H,tw,(wide?.268:story?.129:.145)*H,wide?68:58,ivory);
  block(c,data.date,cx,(wide?(custom?.728:.681):story?.805:.816)*H,tw,.061*H,wide?45:37,gold);
  block(c,data.church,cx,(wide?(custom?.81:.771):story?.849:.869)*H,tw,.045*H,wide?32:27,ivory);
  const credits=[image&&data.credit,data.textCredit].filter(Boolean).join(' · ');
  if(credits)block(c,credits,W/2,H*.925,W*.855,H*.056,wide?20:18,muted,'system-ui, sans-serif');
}

// Only a tagged troparion followed by its complete text is eligible.
// Never infer one from the saint, feast, a rubric or the user's prayer list.
export function cardTroparia(groups,en){
  const result=[],seen=new Set();
  const marker=en?/^Troparion · tone [1-8]$/:/^Тропар · глас [1-8]$/;
  for(const group of groups||[]){
    if(!Array.isArray(group?.rows))continue;
    for(let i=0;i+1<group.rows.length;i++){
      const caption=group.rows[i],title=group.rows[i+1];
      if(typeof caption!=='string'||!marker.test(caption)||typeof title!=='string'||!title.trim())continue;
      const key=caption+'\n'+title;
      if(!seen.has(key))result.push({caption,title});
      seen.add(key);
    }
  }
  return result;
}

const clean=value=>String(value??'').replace(/[\u0000-\u001f\u007f\u200b\u202a-\u202e\u2066-\u2069]/g,' ').replace(/\s+/g,' ').trim();
export function cardMessage(mode,en,{quote,source,name},hymns=[]){
  if(mode===0)return {};
  if(mode===1){
    quote=clean(quote);source=clean(source);
    if(!quote||quote.length>240||!source||source.length>90)return {error:en?
      'Enter a quotation (up to 240 characters) and its source (up to 90).':
      'Введіть цитату (до 240 знаків) і її джерело (до 90).'};
    return {title:en?'“'+quote+'”':'«'+quote+'»',caption:'— '+source};
  }
  if(mode===2){
    name=clean(name);
    if(!name||name.length>40)return {error:en?'Enter a name (up to 40 characters).':'Введіть ім’я (до 40 знаків).'};
    return {title:(en?'Happy name day, ':'З іменинами, ')+name+'!',
      caption:en?'May God grant you many years!':'Нехай Господь дарує Вам многії літа!'};
  }
  return hymns[mode-3]||{error:en?'Troparion unavailable.':'Тропар недоступний.'};
}

export function showCard({state,tr,open,esc,credits,rec,exactTitles,styleLabel,fd,weekday,serviceTexts,styleIndex,citations,preset}){
  const e=rec(state.j),en=state.lang==='en';
  const art=credits.find(w=>w.id===e.art&&/^[a-z0-9_]+$/.test(w.id));
  const brand=tr('Церковний календар','Orthodox Church Calendar');
  const title=exactTitles(e).join(' · ')||e.saints?.[0]||e.note||brand;
  const base={brand:brand.toUpperCase(),title,date:weekday(e.j)+' · '+fd(e.civil),church:styleLabel()+' · '+fd(e.old),
    credit:cardCredit(art,en)};
  const names=[tr('Квадрат','Square'),tr('Вертикальна','Portrait'),tr('Історія','Story'),tr('Альбомна 4K','Landscape 4K')];
  const options=cardSizes.map(([w,h],i)=>'<option value="'+i+'">'+esc(names[i])+' · '+w+' × '+h+'</option>').join('');
  let hymns=[];
  try{if(serviceTexts)hymns=cardTroparia(JSON.parse(serviceTexts(e.j,styleIndex(),state.lang)),en)}catch{/* Optional service data. */}
  const modes=[tr('Подія дня','Calendar day'),tr('Цитата з джерелом','Quotation with source'),tr('Привітання з іменинами','Name day greeting'),
    ...hymns.map((h,i)=>h.caption+(hymns.length>1?' · '+(i+1)+'/'+hymns.length:''))];
  const icon=art?'<label class="share-card-option"><input type="checkbox" '+(state.icons===false?'':'checked')+'>'+tr('З іконою','Include icon')+'</label>':'';
  open(tr('Листівка дня','Card of the day'),'<section class="share-card"><label>'+tr('Формат','Format')+
    '<select data-size>'+options+'</select></label><label>'+tr('Зміст','Content')+
    '<select data-mode>'+modes.map((name,i)=>'<option value="'+i+'">'+esc(name)+'</option>').join('')+'</select></label>'+
    '<div data-quotation hidden><label>'+tr('Цитата · до 240 знаків','Quotation · up to 240 characters')+
    '<textarea data-quote rows="3" autocomplete="off"></textarea></label><label>'+tr('Джерело · до 90 знаків','Source · up to 90 characters')+
    '<input data-source autocomplete="off"></label></div>'+
    '<div data-greeting hidden><label>'+tr('Ім’я у кличному відмінку · до 40 знаків','Name · up to 40 characters')+
    '<input data-name autocomplete="off" spellcheck="false"></label><small>'+tr('Ім’я вводиться вручну й буде видиме на листівці.','Only the name you type will appear on this card.')+'</small></div>'+
    icon+'<p role="status"></p><canvas role="img"></canvas><button type="button" class="text-button" disabled>'+
    tr('Зберегти PNG','Save PNG')+'</button></section>','share-card');
  const box=document.querySelector('#dialog .share-card'),field=key=>box.querySelector('[data-'+key+']');
  const size=field('size'),mode=field('mode'),check=box.querySelector('input[type=checkbox]'),save=box.querySelector('button');
  const canvas=box.querySelector('canvas'),status=box.querySelector('[role=status]');
  let generation=0,ready=null,imagePromise=null,timer;
  const daily=new Map();
  function addCitation(id,item){
    if(!item||!box.isConnected)return;
    daily.set(id,item);
    mode.add(new Option(item.label,id),mode.options[id==='scripture'?1:(daily.has('scripture')?2:1)]);
    if(preset?.label===item.label)mode.value=id;
  }
  if(citations){
    addCitation('scripture',citations.scripture);
    if(preset&&preset.label!==citations.scripture?.label)addCitation('fathers',preset);
    else citations.fathers.then(item=>addCitation('fathers',item));
  }
  const failure=tr('Не вдалося створити листівку. Спробуйте менший формат.','The card could not be created. Try a smaller size.');
  async function preview(){
    clearTimeout(timer);
    const token=++generation;
    save.disabled=true;ready=null;
    field('quotation').hidden=+mode.value!==1;field('greeting').hidden=+mode.value!==2;
    const item=daily.get(mode.value);
    const message=item?{title:en?'“'+item.text+'”':'«'+item.text+'»',caption:'— '+item.source,textCredit:item.credit||''}:cardMessage(+mode.value,en,{quote:field('quote').value,source:field('source').value,name:field('name').value},hymns);
    if(message.error){status.textContent=message.error;canvas.hidden=true;canvas.removeAttribute('aria-label');return}
    const data={...base,...message},index=+size.value;
    status.textContent=tr('Підготовка…','Preparing…');
    let image=null;
    if(check?.checked){
      if(!imagePromise){
        const icon=new Image();icon.src='./data/art/'+art.id+'.webp';
        imagePromise=icon.decode().then(()=>icon).catch(()=>null);
      }
      image=await imagePromise;
    }
    try{await document.fonts.load('32px CalendarSerif')}catch{/* System serif fallback. */}
    if(!box.isConnected||token!==generation)return;
    if(check?.checked&&!image){
      check.checked=false;imagePromise=null;
      status.textContent=tr('Ікона недоступна. Показано варіянт із хрестом.','Icon unavailable. Showing the cross design.');
    }else status.textContent='';
    try{
      drawCard(canvas,data,image,index,true);
      canvas.hidden=false;
      canvas.setAttribute('aria-label',[data.date,data.title,data.caption].filter(Boolean).join(' · '));
      ready={data,image,index};save.disabled=false;
    }catch{canvas.hidden=true;status.textContent=failure}
  }
  size.onchange=mode.onchange=preview;
  if(check)check.onchange=preview;
  for(const key of ['name','quote','source'])field(key).oninput=()=>{
    generation++;save.disabled=true;ready=null;
    clearTimeout(timer);timer=setTimeout(preview,125);
  };
  save.onclick=async()=>{
    if(!ready)return;
    const {data,image,index}=ready,full=document.createElement('canvas');
    const controls=box.querySelectorAll('button,input,select,textarea');
    controls.forEach(control=>control.disabled=true);
    status.textContent=tr('Створюємо PNG…','Creating PNG…');
    try{
      drawCard(full,data,image,index);
      const file=await new Promise(resolve=>full.toBlob(resolve,'image/png'));
      if(!box.isConnected)return;
      if(!file)throw new Error('No PNG');
      const link=document.createElement('a'),url=URL.createObjectURL(file);
      link.href=url;link.download='calendar-'+encodeDate(e.civil)+'-'+cardSizes[index].join('x')+'-'+(en?'en':'uk')+'.png';
      box.append(link);link.click();link.remove();
      setTimeout(()=>URL.revokeObjectURL(url),60000);
      status.textContent='';
    }catch{status.textContent=failure}
    finally{full.width=full.height=1;controls.forEach(control=>control.disabled=false)}
  };
  preview();
}
