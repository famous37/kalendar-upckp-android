import {jdnToGreg} from './calendar-core.mjs';
const styles=['julian','revised','gregorian'], $=id=>document.getElementById(id);
let activeURL,viewer;
function pdfActions(tr){
 return '<div class="pdf-actions"><button class="paperBtn" type="button" data-pdf-preview>'+tr('Перегляд PDF','Preview PDF')+'</button>'+
 '<button class="paperBtn" type="submit">'+tr('Створити PDF','Create PDF')+'</button></div><output aria-live="polite" id="pdfResult"></output>';
}
function bindExport(form,create){
 form.onsubmit=ev=>{ev.preventDefault();create(false)};
 form.querySelector('[data-pdf-preview]').onclick=()=>{if(form.reportValidity())create(true)};
}
function clearExport(form,out){
 if(activeURL)URL.revokeObjectURL(activeURL);
 activeURL=null;viewer?.destroy().catch(()=>{});viewer=null;out.replaceChildren();
 form.querySelector('.pdf-actions').style.display='';
}
function offerPdf(form,out,blob,filename,tr,show){
 activeURL=URL.createObjectURL(blob);out.replaceChildren();
 form.querySelector('.pdf-actions').style.display='none';
 const preview=document.createElement('button');preview.type='button';preview.className='paperBtn';
 preview.textContent=tr('Перегляд PDF','Preview PDF');preview.onclick=()=>showPreview(blob,out,tr,preview);out.append(preview);
 for(const download of [false,true]){
  const a=document.createElement('a');a.href=activeURL;a.className='paperBtn';
  a.textContent=download?tr('Зберегти PDF','Save PDF'):tr('Переглянути й друкувати','Preview and print');
  if(download)a.download=filename;else{a.target='_blank';a.rel='noopener'}out.append(a);
 }
 if(show)preview.click();else out.querySelector('a[download]').focus();
}

export function printForm(state,open,tr){
 const [year,month]=jdnToGreg(state.j);
 const option=(a,i)=>a.map((x,n)=>'<option value="'+n+'" '+(i===n?'selected':'')+'>'+x+'</option>').join('');
 const field=(label,id,html)=>'<label>'+label+'<select id="'+id+'">'+html+'</select></label>';
 const months=l=>Array.from({length:12},(_,i)=>new Intl.DateTimeFormat(l,{month:'long'}).format(new Date(2024,i,1)));
 const editions=[tr('Богослужбовий календар','Liturgical book'),tr('Перекидний календар','Flip calendar'),tr('Настінний календар','Wall calendar'),tr('Місяцеслов','Calendar of saints'),tr('Богослужбовий календар із житіями','Liturgical book with lives')];
 const labels=[tr('Юліянський','Julian'),tr('Новоюліянський','Revised Julian'),tr('Григоріянський (фінська пасхалія)','Gregorian (Finnish Paschalion)')];
 open(tr('Календар для друку','Printable calendar'),'<form id="pdfForm"><label>'+tr('Рік','Year')+'<input id="py" type="number" min="2" max="9998" required value="'+year+'"></label>'+
 field(tr('Період','Period'),'pm',option([tr('Увесь рік','Entire year'),...months(state.lang)],0))+
 field(tr('Тип видання','Edition'),'pe',option(editions,0))+field(tr('Формат паперу','Paper size'),'ps','')+
 field(tr('Календарний стиль','Calendar style'),'pc',option(labels,styles.indexOf(state.style)))+
 field(tr('Мова видання','Edition language'),'pl',option(['Українська','English'],+(state.lang==='en')))+
 field(tr('Іконографія','Iconography'),'pa',option([tr('З іконами','With icons'),tr('Без ікон','Without icons')],0))+
 field(tr('Друк','Printing'),'pb',option([tr('Кольоровий','Color'),tr('Чорно-білий','Black and white')],0))+
 '<p id="pdfLivesHint" hidden>'+tr('Видання містить повні житія святих за вибраний період. Створення річного тому потребує більше часу й пам’яті.','The book includes full lives for the selected period. A full year takes more time and memory.')+'</p>'+
 pdfActions(tr)+'</form>');
 const form=$('pdfForm'),out=$('pdfResult'),button=form.querySelector('button[type=submit]'),idleLabel=button.textContent;let busy=false;
 $('pe').onchange=()=>{const k=+$('pe').value;$('pa').parentElement.style.display=k>0&&k<4?'':'none';$('pdfLivesHint').hidden=k!==4;$('ps').innerHTML=[['A5','A4'],['A5','A4','A3','A4 · 2 × A5'],($('pm').value==='0'?['A3','A2','A1']:['A5','A4','A3','A2','A1']),['A2','A1'],['A5','A4']][k].map(s=>'<option>'+s+'</option>').join('')};
 $('pm').onchange=()=>{const old=$('ps').value;$('pe').onchange();if([...$('ps').options].some(o=>o.value===old))$('ps').value=old};
 $('pe').onchange();
 const reset=()=>clearExport(form,out);
 form.oninput=()=>{if(!busy)reset()};
 form.addEventListener('dispose',reset,{once:true});
 bindExport(form,async show=>{
 if(busy)return;busy=true;reset();form.setAttribute('aria-busy','true');button.textContent=tr('Створення PDF…','Creating PDF…');const y=+$('py').value,m=+$('pm').value,k=+$('pe').value,size=$('ps').value,style=+$('pc').value,en=+$('pl').value,bw=+$('pb').value;
 const paper=size.slice(0,2),paperIndex=size.includes('×')?3:['A5','A4','A3','','A2','A1'].indexOf(paper);
 const controls=[...form.querySelectorAll('input,select,button')];
 controls.forEach(x=>x.disabled=true);
 const status=document.createElement('span'),cancel=document.createElement('button');
 status.textContent=k===4?tr('Перевірка повної збірки житій…','Checking the complete lives collection…'):tr('Створення PDF…','Preparing PDF…');
 cancel.type='button';cancel.className='paperBtn';cancel.textContent=tr('Скасувати','Cancel');
 out.append(status,cancel);
 const abort=new AbortController();
 cancel.onclick=()=>abort.abort();
 const stop=()=>abort.abort();
 form.addEventListener('dispose',stop,{once:true});
 let worker,missingIcons=0;
 try{
 const blob=await new Promise((resolve,reject)=>{
   worker=new Worker('./print-worker.js');
   abort.signal.onabort=()=>reject(new DOMException('Cancelled','AbortError'));
   worker.onerror=e=>reject(Error(e.message));
   worker.onmessage=async({data})=>{
    if(data.error)return reject(Object.assign(Error(data.error),{code:data.code}));
    if(data.blob)return resolve(data.blob);
    try{
     const images=new Map();let attempted=0;
     for(const id of data.ids){
      if(abort.signal.aborted)return;
      status.textContent=tr('Підготовка ікон','Preparing icons')+' '+(++attempted)+' / '+data.ids.length;
      const img=new Image();img.src='./data/print-art/'+id+'.webp';
      try{await img.decode()}catch{
       img.removeAttribute('src');if(abort.signal.aborted)return;
       missingIcons++;continue; // optional unavailable/corrupt artwork only
      }
      if(abort.signal.aborted){img.removeAttribute('src');return;}
      const c=document.createElement('canvas'),ratio=Math.min(1,(k===1?800:1400)/Math.max(img.width,img.height));
      c.width=Math.round(img.width*ratio);c.height=Math.round(img.height*ratio);
      const ctx=c.getContext('2d');ctx.fillStyle='white';ctx.fillRect(0,0,c.width,c.height);ctx.drawImage(img,0,0,c.width,c.height);
      if(bw){const buf=ctx.getImageData(0,0,c.width,c.height),p=buf.data;for(let a=0;a<p.length;a+=4)p[a]=p[a+1]=p[a+2]=Math.round(p[a]*.299+p[a+1]*.587+p[a+2]*.114);ctx.putImageData(buf,0,0)}
      const jpeg=await new Promise(r=>c.toBlob(r,'image/jpeg',.94));
      images.set(id,{width:img.width,height:img.height,bytes:await jpeg.arrayBuffer()});
      c.width=c.height=0;img.removeAttribute('src');
     }
     if(abort.signal.aborted)return;
     status.textContent=tr('Верстка сторінок…','Laying out pages…');
     worker.postMessage({images},Array.from(images.values(),v=>v.bytes));
    }catch(e){reject(e)}
   };
   worker.postMessage({args:[y,m,k,paperIndex,style,!!en,!bw,k!==4&&$('pa').value==='0']});
 });
 if(!form.isConnected||abort.signal.aborted)return;
 if(!(blob instanceof Blob)||blob.type!=='application/pdf'||blob.size<16||await blob.slice(0,5).text()!=='%PDF-')throw Error('Invalid PDF output');
 if(!form.isConnected||abort.signal.aborted)return;
 const filename='Calendar-'+y+'-'+(m||'annual')+'-'+['liturgical','flip','wall','classic','liturgical-lives'][k]+'-'+(paperIndex===3?'A4-2up':paper)+'-'+styles[style]+'-'+(en?'en':'uk')+(bw?'-mono':'')+'.pdf';
 offerPdf(form,out,blob,filename,tr,show);
 if(missingIcons){const warning=document.createElement('p');warning.className='muted';warning.textContent=tr('Деякі ікони недоступні. Використано наявні образи або православний хрест.','Some icons were unavailable. Available artwork or the Orthodox cross was used.');out.append(warning)}
 }catch(err){if(abort.signal.aborted){if(form.isConnected)out.textContent=tr('Створення PDF скасовано.','PDF creation cancelled.');return}if(err.code==='livesUnavailable'){out.textContent=tr('Не вдалося відкрити повну збірку житій. Під’єднайтеся до Інтернету та спробуйте ще раз. Неповний PDF не створено.','Could not open the complete lives collection. Reconnect to the internet and try again. No incomplete PDF was created.')}else{console.error(err);out.textContent=tr('Не вдалося створити PDF. Спробуйте коротший період або перевірте підключення.','Could not create PDF. Try a shorter period or check your connection.')}}
 finally{worker?.terminate();form.removeEventListener('dispose',stop);busy=false;form.removeAttribute('aria-busy');button.textContent=idleLabel;controls.forEach(x=>x.disabled=false)}
 });
}

// The prayerbook uses the same cancellable PDF worker, result links and
// internal-link preview as the calendar. Its options are independent of dates.
export function prayerPrintForm(state,open,tr,{language='uk',entryId=null,sectionId=null,sectionModes=[],entryTitle='',sectionTitle='',scope='all'}={}){
 const labels={uk:tr('Українська','Ukrainian'),en:tr('Англійська','English'),cu:tr('Церковнослов’янська · ориґінал','Church Slavonic · original'),'cu-uk':tr('Церковнослов’янська · українські літери','Church Slavonic · Ukrainian lettering')};
 const esc=value=>String(value??'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
 const opt=(key,title,selected)=>'<option value="'+esc(key)+'" '+(selected?'selected':'')+'>'+esc(title)+'</option>';
 const field=(label,id,html)=>'<label>'+esc(label)+'<select id="'+id+'">'+html+'</select></label>';
 const scopes=[['all',tr('Увесь молитовник','Entire prayer book')]];
 if(entryId)scopes.push(['rule',tr('Вибраний розділ','Selected rule')+' · '+entryTitle]);
 if(entryId&&sectionId)scopes.push(['section',tr('Вибрана молитва','Selected prayer')+' · '+sectionTitle]);
 open(tr('Молитовник для друку','Printable prayer book'),'<form id="pdfForm" data-prayer-print-form>'+
  field(tr('Обсяг видання','Edition scope'),'ppscope',scopes.map(([k,t])=>opt(k,t,k===scope)).join(''))+
  field(tr('Мова тексту','Text language'),'ppmode',Object.entries(labels).map(([k,t])=>opt(k,t,k===language)).join(''))+
  field(tr('Формат паперу','Paper size'),'ppsize',opt('A5','A5',true)+opt('A4','A4',false))+
  '<p id="ppMissing" class="muted" role="status" hidden>'+esc(tr('Ця молитва відсутня у вибраному джерелі. Виберіть іншу мову або весь розділ.','This prayer is absent from the selected source. Choose another language or the whole rule.'))+'</p>'+
  pdfActions(tr)+'</form>','prayerPrint');
 const form=$('pdfForm'),out=$('pdfResult'),button=form.querySelector('button[type=submit]'),idleLabel=button.textContent;
 let busy=false;
 const reset=()=>clearExport(form,out);
 const valid=()=>$('ppscope').value!=='section'||sectionModes.includes($('ppmode').value);
 const update=()=>{$('ppMissing').hidden=valid();form.querySelector('[data-pdf-preview]').disabled=button.disabled=busy||!valid()};
 form.oninput=()=>{if(!busy){reset();update()}};
 form.addEventListener('dispose',reset,{once:true});update();
 bindExport(form,async show=>{
  if(busy||!valid())return;
  const mode=$('ppmode').value,size=$('ppsize').value,kind=$('ppscope').value;
  const selection={language:mode,scope:kind,entryId,sectionId};
  busy=true;reset();form.setAttribute('aria-busy','true');button.textContent=tr('Створення PDF…','Creating PDF…');
  const controls=[...form.querySelectorAll('input,select,button')];controls.forEach(x=>x.disabled=true);
  const status=document.createElement('span'),cancel=document.createElement('button');
  status.textContent=tr('Перевірка текстів молитовника…','Checking prayer book texts…');
  cancel.type='button';cancel.className='paperBtn';cancel.textContent=tr('Скасувати','Cancel');out.append(status,cancel);
  const abort=new AbortController(),stop=()=>abort.abort();cancel.onclick=stop;
  form.addEventListener('dispose',stop,{once:true});let worker;
  try{
   const blob=await new Promise((resolve,reject)=>{
    worker=new Worker('./print-worker.js');abort.signal.onabort=()=>reject(new DOMException('Cancelled','AbortError'));
    worker.onerror=e=>reject(Error(e.message));worker.onmessage=({data})=>{
     if(data.error)return reject(Error(data.error));
     if(data.phase==='layout')status.textContent=tr('Верстка молитовника…','Laying out the prayer book…');
     if(data.blob)resolve(data.blob);
    };
    worker.postMessage({prayer:{selection,paper:size==='A5'?0:1}});
   });
   if(!form.isConnected||abort.signal.aborted)return;
   if(!(blob instanceof Blob)||blob.type!=='application/pdf'||blob.size<16||await blob.slice(0,5).text()!=='%PDF-')throw Error('Invalid PDF output');
   if(!form.isConnected||abort.signal.aborted)return;
   const filename='Orthodox-Prayerbook-'+mode+'-'+size+(kind==='all'?'':'-'+entryId+(kind==='section'?'-'+sectionId:''))+'.pdf';
   offerPdf(form,out,blob,filename,tr,show);
  }catch(err){
   if(form.isConnected)out.textContent=abort.signal.aborted?tr('Створення PDF скасовано.','PDF creation cancelled.'):tr('Не вдалося створити молитовник. Перевірте наявність повного офлайн-видання та спробуйте ще раз.','Could not create the prayer book. Check that the complete offline edition is available and try again.');
   if(!abort.signal.aborted)console.error(err);
  }finally{
   worker?.terminate();form.removeEventListener('dispose',stop);busy=false;form.removeAttribute('aria-busy');button.textContent=idleLabel;controls.forEach(x=>x.disabled=false);if(form.isConnected)update();
  }
 });
}

async function showPreview(blob,out,tr,button){
 button.disabled=true;
 const view=document.createElement('section');view.className='pdfPreview';view.tabIndex=-1;
 view.setAttribute('aria-label',tr('Перегляд PDF','PDF preview'));
 view.innerHTML='<div class="previewBar"><button type="button" id="pdfPrev" aria-label="'+tr('Попередня сторінка','Previous page')+'">‹</button><span aria-live="polite" id="pdfPage">…</span><button type="button" id="pdfNext" aria-label="'+tr('Наступна сторінка','Next page')+'">›</button></div><div class="previewJump"><label for="pdfJump">'+tr('Сторінка','Page')+'</label><input id="pdfJump" type="number" inputmode="numeric" min="1" step="1" aria-label="'+tr('Номер сторінки','Page number')+'"><button type="button" id="pdfGo">'+tr('Перейти','Go')+'</button></div><div class="previewSheet"><canvas aria-label="'+tr('Сторінка PDF','PDF page')+'"></canvas><div class="previewLinks"></div></div>';
 out.append(view);const label=view.querySelector('span'),canvas=view.querySelector('canvas'),prev=view.querySelector('#pdfPrev'),next=view.querySelector('#pdfNext'),jump=view.querySelector('#pdfJump'),go=view.querySelector('#pdfGo'),links=view.querySelector('.previewLinks'),jumpRow=view.querySelector('.previewJump');
 // The preview is inside the print form. Entering a page must not reset or resubmit the export.
 jumpRow.addEventListener('input',ev=>ev.stopPropagation());
 try{
 const pdfjs=await import('./pdf-viewer.mjs');pdfjs.GlobalWorkerOptions.workerSrc=new URL('./pdf.worker.mjs',import.meta.url).href;
 const data=new Uint8Array(await blob.arrayBuffer());if(!view.isConnected)return;
 const task=pdfjs.getDocument({data,isEvalSupported:false});
 viewer=task;const pdf=await task.promise;let n=1,running=false;
 jump.max=pdf.numPages;
 const navigate=target=>{if(running||!Number.isInteger(target)||target<1||target>pdf.numPages||target===n)return;n=target;render().catch(err=>{if(view.isConnected)console.error(err)})};
 const render=async()=>{if(running||!view.isConnected)return;running=true;prev.disabled=next.disabled=jump.disabled=go.disabled=true;links.replaceChildren();try{
 const page=await pdf.getPage(n),box=page.getViewport({scale:1}),w=Math.max(100,view.clientWidth),scale=Math.min(3,w/box.width*Math.min(devicePixelRatio||1,2)),vp=page.getViewport({scale});
 canvas.width=Math.ceil(vp.width);canvas.height=Math.ceil(vp.height);
 await page.render({canvasContext:canvas.getContext('2d'),viewport:vp}).promise;
 // Overlay only actual PDF internal links: never navigate to a remote URI from a preview.
 const annotations=await page.getAnnotations({intent:'display'});
 for(const a of annotations){
 if(a.subtype!=='Link'||!a.dest||!a.rect)continue;
 try{
 const dest=typeof a.dest==='string'?await pdf.getDestination(a.dest):a.dest;
 if(!Array.isArray(dest)||!dest.length)continue;
 const target=typeof dest[0]==='number'?dest[0]+1:(await pdf.getPageIndex(dest[0]))+1;
 if(target<1||target>pdf.numPages)continue;
 const rect=vp.convertToViewportRectangle(a.rect),x=Math.min(rect[0],rect[2]),y=Math.min(rect[1],rect[3]),width=Math.abs(rect[2]-rect[0]),height=Math.abs(rect[3]-rect[1]);
 if(!width||!height)continue;
 const link=document.createElement('button');link.type='button';link.className='pdfInternalLink';
 link.style.cssText='left:'+100*x/vp.width+'%;top:'+100*y/vp.height+'%;width:'+100*width/vp.width+'%;height:'+100*height/vp.height+'%';
 link.setAttribute('aria-label',tr('Перейти до сторінки ','Go to page ')+target);link.dataset.page=target;
 link.onclick=()=>navigate(target);links.append(link);
 }catch(err){console.warn('PDF destination unavailable',err)}
 }
 label.textContent=n+' / '+pdf.numPages;jump.value=n;prev.disabled=n===1;next.disabled=n===pdf.numPages;
 }finally{running=false;jump.disabled=go.disabled=false}};
 prev.onclick=()=>navigate(n-1);next.onclick=()=>navigate(n+1);
 view.onkeydown=ev=>{
  if(ev.target===jump||ev.altKey||ev.metaKey||ev.ctrlKey||ev.shiftKey)return;
  const step=ev.key==='ArrowLeft'?-1:ev.key==='ArrowRight'?1:0;
  if(step){ev.preventDefault();navigate(n+step)}
 };
 const goTo=()=>{if(jump.reportValidity())navigate(jump.valueAsNumber)};
 go.onclick=goTo;jump.onkeydown=ev=>{if(ev.key==='Enter'){ev.preventDefault();ev.stopPropagation();goTo()}};
 await render();if(view.isConnected){view.focus({preventScroll:true});view.scrollIntoView({block:'start'})}
 }catch(err){if(!view.isConnected)return;console.error(err);view.remove();button.disabled=false;button.textContent=tr('Відкрити PDF у браузері','Open PDF in browser');button.onclick=()=>window.open(activeURL,'_blank','noopener')}
}
