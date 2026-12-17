import {day,details} from './android-engine.mjs';
import {gJdn,mdays,jdnToGreg,mod} from './calendar-core.mjs';
const styles=['julian','revised','gregorian'], $=id=>document.getElementById(id);
let activeURL,lib,viewer;
function scripts(){
 const script=src=>new Promise((resolve,reject)=>{const el=document.createElement('script');el.src=src;el.onload=resolve;el.onerror=reject;document.head.append(el)});
 return lib??=script('./pdfmake.min.js').then(()=>script('./vfs_fonts.js')).then(()=>script('./print-fonts.js')).catch(e=>{lib=null;throw e});
}
export function printForm(state,open,tr){
 const [year,month]=jdnToGreg(state.j);
 const option=(a,i)=>a.map((x,n)=>'<option value="'+n+'" '+(i===n?'selected':'')+'>'+x+'</option>').join('');
 const field=(label,id,html)=>'<label>'+label+'<select id="'+id+'">'+html+'</select></label>';
 const months=l=>Array.from({length:12},(_,i)=>new Intl.DateTimeFormat(l,{month:'long'}).format(new Date(2024,i,1)));
 const editions=[tr('Богослужбовий календар','Liturgical book'),tr('Перекидний календар','Flip calendar'),tr('Настінний календар','Wall calendar'),tr('Місяцеслов','Calendar of saints')];
 const labels=[tr('Юліанський','Julian'),tr('Новоюліанський','Revised Julian'),tr('Григоріанський','Gregorian')];
 open(tr('Календар для друку','Printable calendar'),'<form id="pdfForm"><label>'+tr('Рік','Year')+'<input id="py" type="number" min="2" max="9998" required value="'+year+'"></label>'+
 field(tr('Період','Period'),'pm',option([tr('Увесь рік','Entire year'),...months(state.lang)],0))+
 field(tr('Тип видання','Edition'),'pe',option(editions,0))+field(tr('Формат паперу','Paper size'),'ps','')+
 field(tr('Календарний стиль','Calendar style'),'pc',option(labels,styles.indexOf(state.style)))+
 field(tr('Мова видання','Edition language'),'pl',option(['Українська','English'],+(state.lang==='en')))+
 field(tr('Друк','Printing'),'pb',option([tr('Кольоровий','Color'),tr('Чорно-білий','Black and white')],0))+
 '<button class="paperBtn" type="submit">'+tr('Створити й переглянути PDF','Create and preview PDF')+'</button><output aria-live="polite" id="pdfResult"></output></form>');
 const form=$('pdfForm'),out=$('pdfResult'),button=form.querySelector('button');
 $('pe').onchange=()=>{const k=+$('pe').value;$('ps').innerHTML=[['A5','A4'],['A5','A4','A3','A4 · 2 × A5'],($('pm').value==='0'?['A3','A2','A1']:['A5','A4','A3','A2','A1']),['A2','A1']][k].map(s=>'<option>'+s+'</option>').join('')};
 $('pm').onchange=()=>{const old=$('ps').value;$('pe').onchange();if([...$('ps').options].some(o=>o.value===old))$('ps').value=old};
 $('pe').onchange();
 const reset=()=>{if(activeURL)URL.revokeObjectURL(activeURL);activeURL=null;viewer?.destroy().catch(()=>{});viewer=null;out.replaceChildren()};
 form.oninput=reset;
 $('dialog').addEventListener('close',reset,{once:true});
 form.onsubmit=async ev=>{
 ev.preventDefault();reset();const y=+$('py').value,m=+$('pm').value,k=+$('pe').value,size=$('ps').value,style=+$('pc').value,en=+$('pl').value,bw=+$('pb').value;
 const l=en?'en':'uk',t=(a,b)=>en?b:a;
 const token=()=>form.isConnected;
 const controls=[...form.elements].filter(x=>!x.disabled);controls.forEach(x=>x.disabled=true);
 out.textContent=tr('Створення PDF…','Preparing PDF…');
 try{
 await scripts();
 const locale=en?'en-US':'uk-UA',names=months(locale),ink=bw?'#111111':'#742033',gold=bw?'#444444':'#95662d';
 const title=t(['Православний богослужбовий календар','Церковний календар','Православний календар','Місяцеслов'],['Orthodox Liturgical Calendar','Church Calendar','Orthodox Calendar','Calendar of Saints'])[k];
 const subtitle=t(['Юліанський','Новоюліанський','Григоріанський'],['Julian','Revised Julian','Gregorian'])[style];
 const two=size.includes('×'),paper=size.slice(0,2),[short,long]={A5:[419.53,595.28],A4:[595.28,841.89],A3:[841.89,1190.55],A2:[1190.55,1683.78],A1:[1683.78,2383.94]}[paper],land=k!==0&&!two;
 const width=land?long:short,height=land?short:long,unit=width/595;
 const content=[],center=(text,fontSize,color=ink)=>({text,font:'NotoSerif',fontSize,bold:true,color,alignment:'center'});
 const cross=(scale)=>({alignment:'center',canvas:[[0,0,0,44],[-9,7,9,7],[-16,16,16,16],[-10,29,10,37]].map(([a,b,c,d])=>({type:'line',x1:(a+16)*scale,y1:b*scale,x2:(c+16)*scale,y2:d*scale,lineWidth:2*scale,lineColor:gold}))});
 const heading=[center(title+'  ·  '+y,20*unit),center(subtitle,8*unit,gold)];
 const art=async(id,w,h)=>{
 const img=new Image();img.src='./data/print-art/'+id+'.webp';await img.decode();
 const c=document.createElement('canvas'),ratio=Math.min(1,(paper==='A1'||paper==='A2'?2400:1600)/Math.max(img.width,img.height));c.width=img.width*ratio;c.height=img.height*ratio;
 const ctx=c.getContext('2d');ctx.fillStyle='white';ctx.fillRect(0,0,c.width,c.height);ctx.drawImage(img,0,0,c.width,c.height);
 if(bw){let buf=ctx.getImageData(0,0,c.width,c.height),p=buf.data;for(let a=0;a<p.length;a+=4)p[a]=p[a+1]=p[a+2]=Math.round(p[a]*.299+p[a+1]*.587+p[a+2]*.114);ctx.putImageData(buf,0,0)}
 return {image:c.toDataURL('image/jpeg',.89),fit:[w,h],alignment:'center'}};
 if(!k)content.push({stack:[cross(unit*2),{...center(title,29*unit),margin:[0,28,0,8]},center(String(y),58*unit),center(subtitle,17*unit,gold),center(m?names[m-1]:'',15*unit),{...center(t('Місяцеслов · читання · богослужбовий устав','Menologion · readings · liturgical rubrics'),11*unit,gold),margin:[0,28*unit,0,0]}],margin:[0,height*.19,0,0],pageBreak:'after'});
 if(k>=2)content.push(...heading);
 let grids=[],flips=[],wallArt,wallCaption;
 for(let i=m||1;i<=(m||12);i++){
 if(!token())return;
 out.textContent=tr('Створення PDF','Preparing PDF')+' · '+months(state.lang)[i-1];
 await new Promise(r=>setTimeout(r,1));
 const start=gJdn(y,i,1),days=Array.from({length:mdays(y,'gregorian')[i-1]},(_,a)=>JSON.parse(day(start+a,style,l)));
 const name=names[i-1][0].toUpperCase()+names[i-1].slice(1),label=name+' '+y;
 const summary=d=>d.titles.join(' · ');
 const chosen=days.reduce((best,d)=>d.printArtPriority>(best?.printArtPriority||0)?d:best,null);
 const fasting=d=>d.fastDegree!=='FREE';
 if(k===0){
 content.push({...center(label,19*unit),pageBreak:i===(m||1)?undefined:'before',margin:[0,0,0,8]});
 for(const d of days){
 const rows=JSON.parse(details(d.j,style,l)).rows;
 const weekday=new Intl.DateTimeFormat(locale,{weekday:'long',timeZone:'UTC'}).format(new Date((d.j-2440588)*86400000));
 const date=weekday[0].toUpperCase()+weekday.slice(1)+' · '+(en?name+' '+d.civil[2]:d.civil[2]+' '+new Intl.DateTimeFormat('uk',{day:'numeric',month:'long',timeZone:'UTC'}).formatToParts(new Date((d.j-2440588)*86400000)).find(x=>x.type==='month').value);
 const first=rows.findIndex(r=>r.kind==='heading');
 content.push({text:date+'   ·   '+subtitle+' '+d.old[2]+'.'+d.old[1],fontSize:13*unit+2,bold:true,color:ink,margin:[0,8,0,4]},
 ...[summary(d),d.note,d.saints.filter(x=>!summary(d).includes(x)).join(' · '),d.fasting].filter(Boolean).map(text=>({text,margin:[0,0,0,3]})),
 ...rows.slice(Math.max(0,first)).filter(r=>r.kind!=='link').map(r=>({text:r.text,bold:r.kind.includes('heading'),color:r.kind.includes('heading')?ink:'#222222',margin:[0,1,0,1]})));
 }continue}
 const daysOfWeek=t(['Пн','Вт','Ср','Чт','Пт','Сб','Нд'],['Mo','Tu','We','Th','Fr','Sa','Su']);
 const u=k===1?width/595:k===2?(m?width/595:width/2050):width/1684;
 let node;
 if(k===3){
   const cols=m?3:1, colW=m?(width-54*unit)/3:(width-48*unit)/6;
   const maxH=m?height-90*unit:(height-100*unit)/2;
   const rows=days.map(d=>({d,label:[...new Set([...d.titles,...(m?d.saints:d.saints.slice(0,1)),...(m&&d.note?[d.note]:[])])].join(' · ')||'—'}));
   const ctx=document.createElement('canvas').getContext('2d');let fs=(m?12:8.5)*u;
   // Fit measured text to each column; do not cut saint names or feast titles.
   const lines=(label,sz)=>{ctx.font=sz+'px serif';let n=1,line='';for(const word of label.split(/\s+/)){if(line&&ctx.measureText(line+' '+word).width>colW-30*u){n++;line=word}else line+=(line?' ':'')+word}return n};
   const groups=m?[rows.slice(0,11),rows.slice(11,22),rows.slice(22)]:[rows];
   while(fs>(m?7:4.5)*u&&groups.some(group=>group.reduce((sum,{label})=>sum+(lines(label,fs)*1.45+.6)*fs,16*u)>maxH))fs-=.2*u;
   const column=group=>({stack:group.map(({d,label})=>({columns:[{text:String(d.civil[2])+(style===2?'':' / '+d.old[2]),width:28*u,bold:true,color:d.great||mod(d.j,7)===6?ink:gold},{text:label,font:'NotoSerif'}],columnGap:1*u,fontSize:fs,color:d.great?ink:'#302923',margin:[0,0,0,.8*u]}))});
   node={stack:[{...center(name,13*u),margin:[0,0,0,3*u]},m?{columns:groups.map(column),columnGap:8*u}:column(rows)]};
 }else{
 const body=[daysOfWeek.map(x=>center(x,11*u,gold))];
 for(let row=0;row<6;row++)body.push(Array.from({length:7},(_,col)=>{const n=row*7+col-mod(start,7),d=days[n];return !d?'':{fillColor:fasting(d)?(bw?'#ededed':'#f3ebdf'):'#ffffff',stack:[center(String(n+1),16*u,col===6||d.great?ink:'#242124'),center(style===2?' ':d.old[2]+'.'+d.old[1],9*u,gold)]}}));
 const feasts=days.filter(d=>d.great).map(d=>d.civil[2]+' · '+summary(d)).join('  |  ');
 node={stack:[{...center(label,17*u),margin:[0,0,0,3*u]},{table:{widths:Array(7).fill('*'),body},layout:{hLineWidth:()=>.4,vLineWidth:()=>0,hLineColor:()=>'#d6c9bb',paddingLeft:()=>0,paddingRight:()=>0,paddingTop:()=>2*u,paddingBottom:()=>2*u}},...(feasts?[{text:feasts,fontSize:8.5*u,color:ink,margin:[0,3*u,0,0]}]:[])]};
 }
 if(k===2&&m&&chosen){wallArt=await art(chosen.printArt,width*.28,height*.55);wallCaption=chosen.printArtTitle}
 if(k===1){
 const pic=chosen?await art(chosen.printArt,width*.32,width*.44):cross(unit*3);
 const caption=chosen?.printArtTitle||'';
 const block={stack:[center(title+' · '+subtitle,13*u,gold),{margin:[0,8*u,0,0],columns:[{width:'36%',stack:[pic,center(caption,10*u)]},node],columnGap:10*u},center(t('Великі цифри — цивільна дата · Тло — піст','Large numbers: civil date · Shaded: fast'),9*u,gold)]};
 if(two&&flips.length%2)block.margin=[0,55,0,0];else if(flips.length)block.pageBreak='before';flips.push(block);
 }else grids.push(node);
 }
 content.push(...flips);
 if(grids.length){
 const grouping=(cols,items)=>{let rows=[];for(let n=0;n<items.length;n+=cols)rows.push({columns:items.slice(n,n+cols),columnGap:6*unit,margin:[0,5*unit,0,0]});return rows};
 if(k===2){
   if(!m){wallArt=await art('pascha',width*.21,height*.55);wallCaption=t('Воскресіння Христове','Resurrection of Christ')}
   content.push({columns:[...(wallArt?[{width:m?'32%':'23%',stack:[wallArt,center(wallCaption,9*unit)],margin:[0,8*unit,0,0]}]:[]),{width:'*',stack:m?grids:grouping(4,grids)}],columnGap:7*unit});
   content.push({...center(t('Великі цифри — цивільна дата · Малі — церковна · Тло — піст','Large numbers: civil date · Small: church date · Shaded: fast'),7*unit,gold),margin:[0,4*unit,0,0]})
 }else content.push(...(m?grids:grouping(6,grids)));
 }
 const doc={info:{title:title+' '+y},pageSize:paper,pageOrientation:land?'landscape':'portrait',pageMargins:k===0?[30,32,30,36]:[18*unit,18*unit,18*unit,18*unit],defaultStyle:{font:'NotoSerif',fontSize:paper==='A5'?9:11,lineHeight:1.12},content};
 if(!k)doc.footer=n=>n===1?'':center(String(n),9,gold);else doc.footer=()=>center(t('Уклав і розробив Василь Шлемко','Compiled and designed by Vasyl Shlemko'),5.5*unit,gold);
 doc.background=()=>({canvas:[{type:'rect',x:8,y:8,w:width-16,h:height-16,lineWidth:.85,lineColor:gold},{type:'rect',x:11,y:11,w:width-22,h:height-22,lineWidth:.35,lineColor:ink}]});
 const blob=await new Promise((resolve,reject)=>{const timeout=setTimeout(()=>reject(Error('timeout')),150000);window.pdfMake.createPdf(doc).getBlob(b=>{clearTimeout(timeout);resolve(b)})});
 if(!token())return;
 activeURL=URL.createObjectURL(blob);out.replaceChildren();
 const preview=document.createElement('button');preview.type='button';preview.className='paperBtn';preview.textContent=tr('Попередній перегляд PDF','PDF preview');preview.onclick=()=>showPreview(blob,out,tr,preview);out.append(preview);
 for(const download of [false,true]){let a=document.createElement('a');a.href=activeURL;a.className='paperBtn';a.textContent=download?tr('Зберегти PDF','Save PDF'):tr('Переглянути й друкувати','Preview and print');if(download)a.download='Calendar-'+y+'-'+(m||'annual')+'-'+paper+'.pdf';else{a.target='_blank';a.rel='noopener'}out.append(a)}
 if(k){const credits=document.createElement('a');credits.className='credit';credits.href='./data/print-art-attribution.md';credits.target='_blank';credits.rel='noopener';credits.textContent=tr('Джерела історичних ікон','Historical icon sources');out.append(credits)}
 }catch(err){console.error(err);out.textContent=tr('Не вдалося створити PDF. Спробуйте коротший період або перевірте підключення.','Could not create PDF. Try a shorter period or check your connection.')}
 finally{controls.forEach(x=>x.disabled=false)}
 };
}

async function showPreview(blob,out,tr,button){
 button.disabled=true;
 const view=document.createElement('section');view.className='pdfPreview';view.innerHTML='<div class="previewBar"><button type="button" id="pdfPrev" aria-label="'+tr('Попередня сторінка','Previous page')+'">‹</button><span aria-live="polite" id="pdfPage">…</span><button type="button" id="pdfNext" aria-label="'+tr('Наступна сторінка','Next page')+'">›</button></div><canvas aria-label="'+tr('Сторінка PDF','PDF page')+'"></canvas>';
 out.append(view);const label=view.querySelector('span'),canvas=view.querySelector('canvas'),prev=view.querySelector('#pdfPrev'),next=view.querySelector('#pdfNext');
 try{
 const pdfjs=await import('./pdf-viewer.mjs');pdfjs.GlobalWorkerOptions.workerSrc=new URL('./pdf.worker.mjs',import.meta.url).href;
 const task=pdfjs.getDocument({data:new Uint8Array(await blob.arrayBuffer()),isEvalSupported:false});
 viewer=task;const pdf=await task.promise;let n=1,running=false;
 const render=async()=>{if(running||!view.isConnected)return;running=true;prev.disabled=next.disabled=true;try{
 const page=await pdf.getPage(n),box=page.getViewport({scale:1}),w=Math.max(100,view.clientWidth),scale=Math.min(3,w/box.width*Math.min(devicePixelRatio||1,2)),vp=page.getViewport({scale});
 canvas.width=Math.ceil(vp.width);canvas.height=Math.ceil(vp.height);await page.render({canvasContext:canvas.getContext('2d'),viewport:vp}).promise;
 label.textContent=n+' / '+pdf.numPages;prev.disabled=n===1;next.disabled=n===pdf.numPages;
 }finally{running=false}};
 prev.onclick=()=>{if(n>1){n--;render().catch(console.error)}};next.onclick=()=>{if(n<pdf.numPages){n++;render().catch(console.error)}};
 await render();view.scrollIntoView({block:'nearest'});
 }catch(err){console.error(err);view.remove();button.disabled=false;button.textContent=tr('Відкрити PDF у браузері','Open PDF in browser');button.onclick=()=>window.open(activeURL,'_blank','noopener')}
}
