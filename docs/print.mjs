import {day,details} from './android-engine.mjs';
import {gJdn,mdays,jdnToGreg,mod} from './calendar-core.mjs';
const styles=['julian','revised','gregorian'], $=id=>document.getElementById(id);
let activeURL,lib;
function scripts(){
 const script=src=>new Promise((resolve,reject)=>{const el=document.createElement('script');el.src=src;el.onload=resolve;el.onerror=reject;document.head.append(el)});
 return lib??=script('./pdfmake.min.js').then(()=>script('./vfs_fonts.js')).catch(e=>{lib=null;throw e});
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
 $('pe').onchange=()=>{const k=+$('pe').value;$('ps').innerHTML=[['A5','A4'],['A5','A4','A3','A4 · 2 × A5'],['A3','A2','A1'],['A2','A1']][k].map(s=>'<option>'+s+'</option>').join('');if(k>=2)$('pm').value=0;$('pm').disabled=k>=2};
 $('pe').onchange();
 const reset=()=>{if(activeURL)URL.revokeObjectURL(activeURL);activeURL=null;out.replaceChildren()};
 form.oninput=reset;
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
 const two=size.includes('×'),paper=size.slice(0,2),short={A5:419,A4:595,A3:842,A2:1191,A1:1684}[paper],land=k===1&&!two;
 const width=land?short*1.414:short,height=land?short:short*1.414,unit=width/595;
 const content=[],center=(text,fontSize,color=ink)=>({text,fontSize,bold:true,color,alignment:'center'});
 const cross=(scale)=>({alignment:'center',canvas:[[0,0,0,44],[-9,7,9,7],[-16,16,16,16],[-10,29,10,37]].map(([a,b,c,d])=>({type:'line',x1:(a+16)*scale,y1:b*scale,x2:(c+16)*scale,y2:d*scale,lineWidth:2*scale,lineColor:gold}))});
 const heading=[center(title+'  ·  '+y,21*unit),center(subtitle,12*unit,gold)];
 const art=async(id,w,h)=>{
 const img=new Image();img.src='./data/print-art/'+id+'.webp';await img.decode();
 const c=document.createElement('canvas'),ratio=Math.min(1,1200/Math.max(img.width,img.height));c.width=img.width*ratio;c.height=img.height*ratio;
 const ctx=c.getContext('2d');ctx.fillStyle='white';ctx.fillRect(0,0,c.width,c.height);ctx.drawImage(img,0,0,c.width,c.height);
 if(bw){let buf=ctx.getImageData(0,0,c.width,c.height),p=buf.data;for(let a=0;a<p.length;a+=4)p[a]=p[a+1]=p[a+2]=Math.round(p[a]*.299+p[a+1]*.587+p[a+2]*.114);ctx.putImageData(buf,0,0)}
 return {image:c.toDataURL('image/jpeg',.89),fit:[w,h],alignment:'center'}};
 if(!k)content.push({stack:[cross(unit*2),{...center(title,29*unit),margin:[0,28,0,8]},center(String(y),58*unit),center(subtitle,17*unit,gold),center(m?names[m-1]:'',15*unit)],margin:[0,height*.19,0,0],pageBreak:'after'});
 if(k>=2){content.push(...heading);if(k===2)content.push({...await art('pascha',width*.45,height*.22),margin:[0,9,0,9]})}
 let grids=[],flips=[];
 for(let i=m||1;i<=(m||12);i++){
 if(!token())return;
 out.textContent=tr('Створення PDF','Preparing PDF')+' · '+months(state.lang)[i-1];
 await new Promise(r=>setTimeout(r,1));
 const start=gJdn(y,i,1),days=Array.from({length:mdays(y,'gregorian')[i-1]},(_,a)=>JSON.parse(day(start+a,style,l)));
 const name=names[i-1][0].toUpperCase()+names[i-1].slice(1),label=name+' '+y;
 const summary=d=>[d.moving,d.feast,d.fixedSaint].filter(Boolean).filter((x,a,b)=>b.indexOf(x)===a).join(' · ');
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
 const u=k===1?width/595:k===2?width/1250:width/1450;
 let node;
 if(k===3){
 node={stack:[center(name,15*u),...days.map(d=>{let line=summary(d)||d.saints[0]||'—';return {text:d.civil[2]+'  '+line.split(/[.;]/)[0].slice(0,60)+(line.split(/[.;]/)[0].length>60?'…':''),fontSize:9*u,margin:[0,1*u,0,1*u],color:summary(d)?ink:'#222222'}})]};
 }else{
 const body=[daysOfWeek.map(x=>center(x,11*u,gold))];
 for(let row=0;row<6;row++)body.push(Array.from({length:7},(_,col)=>{const n=row*7+col-mod(start,7),d=days[n];return !d?'':{stack:[center(String(n+1),16*u,col===6||summary(d)?ink:'#242124'),center(style===2?' ':d.old[2]+'.'+d.old[1],9*u,gold)]}}));
 node={stack:[center(label,17*u),{table:{widths:Array(7).fill('*'),body},layout:{hLineWidth:()=>.4,vLineWidth:()=>0,hLineColor:()=>'#d6c9bb',paddingLeft:()=>0,paddingRight:()=>0,paddingTop:()=>3*u,paddingBottom:()=>3*u}}]};
 }
 if(k===1){
 const available=['nativity','meeting','annunciation','pascha','ascension','pentecost','peter_paul','transfiguration','nativity_mary','pokrov','archangel_michael','nicholas'];
 const id=days.map(d=>d.art).find(id=>id==='pascha')||days.map(d=>d.art).find(id=>available.includes(id))||available[i-1];
 const pic=await art(id,width*.32,width*.48);
 const caption=t(['Різдво Христове','Стрітення','Благовіщення','Пасха','Вознесіння','П’ятдесятниця','Апостоли Петро і Павло','Преображення','Різдво Богородиці','Покрова','Архангел Михаїл','Святитель Миколай'],['Nativity','Meeting of the Lord','Annunciation','Pascha','Ascension','Pentecost','Peter and Paul','Transfiguration','Nativity of Mary','Protection of the Theotokos','Archangel Michael','St Nicholas'])[available.indexOf(id)];
 const block={stack:[center(title+' · '+subtitle,13*u,gold),{margin:[0,12*u,0,0],columns:[{width:'36%',stack:[pic,center(caption,10*u)]},node],columnGap:10*u},center(t('Великі цифри — цивільна дата','Large numbers show the civil date'),9*u,gold)]};
 if(two&&flips.length%2)block.margin=[0,95,0,0];else if(flips.length)block.pageBreak='before';flips.push(block);
 }else grids.push(node);
 }
 content.push(...flips);
 if(grids.length){const cols=3;for(let n=0;n<12;n+=cols)content.push({columns:grids.slice(n,n+cols),columnGap:7*unit,margin:[0,6*unit,0,0]});if(k===2&&style!==2)content.push(center(t('Великі цифри — цивільна дата, малі — церковна','Large numbers show civil dates, small numbers show church dates'),8*unit,gold))}
 const doc={info:{title:title+' '+y},pageSize:paper,pageOrientation:land?'landscape':'portrait',pageMargins:k===0?[30,32,30,36]:[18*unit,18*unit,18*unit,18*unit],defaultStyle:{fontSize:paper==='A5'?9:11},content};
 if(!k)doc.footer=n=>n===1?'':center(String(n),9,gold);
 doc.background=()=>({canvas:[{type:'rect',x:8,y:8,w:width-16,h:height-16,lineWidth:.85,lineColor:gold},{type:'rect',x:11,y:11,w:width-22,h:height-22,lineWidth:.35,lineColor:ink}]});
 const blob=await new Promise((resolve,reject)=>{const timeout=setTimeout(()=>reject(Error('timeout')),150000);window.pdfMake.createPdf(doc).getBlob(b=>{clearTimeout(timeout);resolve(b)})});
 if(!token())return;
 activeURL=URL.createObjectURL(blob);out.replaceChildren();
 for(const download of [false,true]){let a=document.createElement('a');a.href=activeURL;a.className='paperBtn';a.textContent=download?tr('Зберегти PDF','Save PDF'):tr('Переглянути й друкувати','Preview and print');if(download)a.download='Calendar-'+y+'-'+(m||'annual')+'-'+paper+'.pdf';else{a.target='_blank';a.rel='noopener'}out.append(a)}
 }catch(err){console.error(err);out.textContent=tr('Не вдалося створити PDF. Спробуйте коротший період або перевірте підключення.','Could not create PDF. Try a shorter period or check your connection.')}
 finally{controls.forEach(x=>x.disabled=false)}
 };
}
