import {encodeDate} from './calendar-core.mjs';

export const cardSizes=[[1080,1080],[1080,1350],[1080,1920],[3840,2160]];
const ivory='#fff4de',gold='#ecc889',muted='#dec8ad';
const serif='CalendarSerif, Georgia, serif';

export function cardCredit(work,en){
  if(!work)return '';
  const artist=en?(work.artist_en||work.artist||'').replace('Автор невідомий','Unknown artist')
    .replace('Никола Образописов','Nikola Obrazopisov').replace('Майстерня Даниїла Чорного й Андрія Рубльова','Workshop of Daniil Chorny and Andrei Rublev')
    .replace('Монастир Хора · фото','Chora Monastery · photo'):work.artist;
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
  const header=wide?H*.162:H*(story?.107:.093);
  block(c,data.brand,cx,header,tw,54,wide?29:25,gold,'system-ui, sans-serif');
  const ax=wide?.255*W:W/2,ay=wide?.473*H:(story?.361:.34)*H;
  const aw=wide?.368*W:.79*W,ah=H*(wide?.727:story?.406:.392);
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
  const ornament=wide?.265*H:(story?.612:.59)*H;
  line(cx-155,ornament,cx-42,ornament);line(cx+42,ornament,cx+155,ornament);
  cross(cx,ornament,wide?33:23);
  block(c,data.title,cx,(wide?.456:story?.70:.694)*H,tw,(wide?.268:story?.129:.145)*H,wide?68:58,ivory);
  block(c,data.date,cx,(wide?.681:story?.805:.816)*H,tw,.061*H,wide?45:37,gold);
  block(c,data.church,cx,(wide?.771:story?.849:.869)*H,tw,.045*H,wide?32:27,ivory);
  if(image)block(c,data.credit,W/2,H*.925,W*.855,H*.056,wide?20:18,muted,'system-ui, sans-serif');
}

export function showCard({state,tr,open,esc,credits,rec,exactTitles,styleLabel,fd,weekday}){
  const e=rec(state.j),en=state.lang==='en';
  const art=credits.find(w=>w.id===e.art&&/^[a-z0-9_]+$/.test(w.id));
  const brand=tr('Церковний календар','Orthodox Church Calendar');
  const title=exactTitles(e).join(' · ')||e.saints[0]||e.note||brand;
  const data={brand:brand.toUpperCase(),title,date:weekday(e.j)+' · '+fd(e.civil),church:styleLabel()+' · '+fd(e.old),
    credit:cardCredit(art,en)};
  const names=[tr('Квадрат','Square'),tr('Вертикальна','Portrait'),tr('Історія','Story'),tr('Альбомна 4K','Landscape 4K')];
  const options=cardSizes.map(([w,h],i)=>'<option value="'+i+'">'+esc(names[i])+' · '+w+' × '+h+'</option>').join('');
  const icon=art?'<label class="share-card-option"><input type="checkbox" '+(state.icons===false?'':'checked')+'>'+tr('З іконою','Include icon')+'</label>':'';
  open(tr('Листівка дня','Card of the day'),'<section class="share-card"><label>'+tr('Формат','Format')+
    '<select>'+options+'</select></label>'+icon+'<canvas aria-label="'+esc(data.date+' · '+title)+'"></canvas>'+
    '<p role="status"></p><button type="button" class="text-button" disabled>'+tr('Зберегти PNG','Save PNG')+'</button></section>','share-card');
  const box=document.querySelector('#dialog .share-card');
  const size=box.querySelector('select'),check=box.querySelector('input'),save=box.querySelector('button');
  const canvas=box.querySelector('canvas'),status=box.querySelector('[role=status]');
  let generation=0,readyArt=null;
  const failure=tr('Не вдалося створити листівку. Спробуйте менший формат.','The card could not be created. Try a smaller size.');
  async function preview(){
    const token=++generation;
    save.disabled=true;
    status.textContent=tr('Підготовка…','Preparing…');
    let image=null;
    if(check?.checked){
      image=new Image();
      image.src='./data/art/'+art.id+'.webp';
      try{await image.decode()}catch{image=null}
    }
    try{await document.fonts.load('32px CalendarSerif')}catch{/* System serif fallback. */}
    if(!box.isConnected||token!==generation)return;
    if(check?.checked&&!image){
      check.checked=false;
      status.textContent=tr('Ікона недоступна. Показано варіянт із хрестом.','Icon unavailable. Showing the cross design.');
    }else status.textContent='';
    try{
      drawCard(canvas,data,image,+size.value,true);
      readyArt=image;save.disabled=false;
    }catch{status.textContent=failure}
  }
  size.onchange=preview;
  if(check)check.onchange=preview;
  save.onclick=async()=>{
    save.disabled=true;size.disabled=true;if(check)check.disabled=true;
    const index=+size.value,full=document.createElement('canvas');
    status.textContent=tr('Створюємо PNG…','Creating PNG…');
    try{
      drawCard(full,data,readyArt,index);
      const file=await new Promise(resolve=>full.toBlob(resolve,'image/png'));
      if(!box.isConnected)return;
      if(!file)throw new Error('No PNG');
      const link=document.createElement('a'),url=URL.createObjectURL(file);
      link.href=url;link.download='calendar-'+encodeDate(e.civil)+'-'+cardSizes[index].join('x')+'-'+(en?'en':'uk')+'.png';
      box.append(link);link.click();link.remove();
      setTimeout(()=>URL.revokeObjectURL(url),60000);
      status.textContent='';
    }catch{status.textContent=failure}
    finally{full.width=full.height=1;save.disabled=false;size.disabled=false;if(check)check.disabled=false}
  };
  preview();
}
