import {MIN_JDN,MAX_JDN,jdnToGreg} from './calendar-core.mjs';

// Only public calendar data is projected onto a Monday–Sunday civil week.
export function bulletinWeek(anchor,rec,exactTitles){
  if(!Number.isInteger(anchor)||anchor<MIN_JDN||anchor>MAX_JDN)throw new RangeError('Invalid date');
  const monday=anchor-anchor%7;
  const days=[];
  for(let j=Math.max(MIN_JDN,monday);j<=Math.min(MAX_JDN,monday+6);j++){
    const e=rec(j);
    const title=exactTitles(e).filter(Boolean).join(' · ')||e.saints?.[0]||e.note||'';
    days.push({j,title,fast:e.fasting||''});
  }
  return days;
}

const style=`
@page {size:A4 portrait; margin:13mm 14mm}
*{box-sizing:border-box}
body{margin:0;color:#222124;background:#f3f1ef;font:11.5pt/1.3 Georgia,"DejaVu Serif",serif;overflow-wrap:anywhere}
header{position:sticky;top:0;text-align:center;background:#f3f1ef;padding:12px}
button{font:600 16px system-ui;color:white;background:#692438;border:none;padding:14px 22px;border-radius:10px;cursor:pointer}
main{margin:0 auto;width:210mm;max-width:100%;padding:13mm 14mm;background:white}
h1,h2,h3,p{margin:0}
h1{font-size:1.65em;line-height:1.2;font-weight:600}
h2{font-size:1.1em;line-height:1.25;color:#692438;margin-bottom:.3em}
h3{font-size:1em;line-height:1.25}
small,.meta,.date,.label{font-family:Arial,"DejaVu Sans",sans-serif}
.label{font-size:.83em;margin:0 0 .7em;text-transform:uppercase;letter-spacing:.1em;color:#692438;font-weight:bold}
.meta{font-size:.86em;line-height:1.45;color:#494447;margin:.65em 0 .8em}
article{border-top:2px solid #692438}
.row{display:grid;grid-template-columns:24% minmax(0,1fr);gap:1em;padding:.6em 0;border-bottom:.55pt solid #c8bbb0;break-inside:avoid}
.date{color:#692438;font-weight:bold;font-size:.9em}
small{display:block;font-size:.81em;color:#494447;line-height:1.35;margin-top:.25em;font-weight:400}
.note{margin-top:1em;break-inside:avoid}
.note p{white-space:pre-wrap;font-size:.96em;line-height:1.32}
footer{margin-top:1.3em;padding-top:.8em;border-top:1px solid #692438;font:9pt Arial,"DejaVu Sans",sans-serif;color:#494447;break-inside:avoid}
@media screen and (max-width:720px){main{padding:20px 16px}.row{grid-template-columns:1fr;gap:.3em}.date small{display:inline;margin-left:.6em}}
@media print{header{display:none}body{background:white}main{padding:0;margin:0;width:100%;max-width:none}aside{break-after:avoid}footer{break-before:avoid-page;page-break-before:avoid}}
`;

export function drawDateCode(bits){
  const n=Math.sqrt(bits.length);
  if(!Number.isInteger(n)||n<21||n>177||/[^01]/.test(bits))throw Error('Invalid date code');
  let path='';
  for(let y=0;y<n;y++){
    let x=0;
    while(x<n){
      if(bits[y*n+x]==='0'){x++;continue}
      const start=x++;
      while(x<n&&bits[y*n+x]==='1')x++;
      path+='M'+(start+4)+' '+(y+4)+'h'+(x-start)+'v1H'+(start+4)+'z';
    }
  }
  return {size:n+8,path};
}

export function showBulletin({state,tr,open,esc,fd,rec,exactTitles,styleLabel,weekday,toast,parishRange,parishQr,styleIndex}){
  const options=[tr('Тиждень','Week'),tr('Місяць','Month'),tr('Великий піст · Чотиридесятниця','Great Lent · Forty Days'),tr('Страсна седмиця','Holy Week')];
  const indices=styleIndex(),anchor=state.j;
  const period=mode=>JSON.parse(parishRange(anchor,indices,mode));
  const label=mode=>period(mode).map(j=>fd(jdnToGreg(j))).join(' – ');
  const title=tr('Парафіяльний вісник','Parish bulletin');
  const range=label(0);
  const heading=styleLabel(state.style)+' · '+tr('Цивільні дати','Civil dates');
  const fields=[
    ['parish',tr('Назва парафії','Parish name'),90,1],
    ['times',tr('Розклад богослужінь','Service times'),260,4],
    ['notices',tr('Оголошення','Announcements'),400,6]
  ];
  const input=([id,label,max,lines])=>'<label>'+label+(lines===1?
    '<input type="text" name="'+id+'" maxlength="'+max+'">':
    '<textarea rows="'+lines+'" name="'+id+'" maxlength="'+max+'" style="box-sizing:border-box;width:100%;max-width:100%"></textarea>')+'</label>';
  open(title,'<form id="parishBulletin" class="personal" autocomplete="off"><h3>'+esc(range)+'</h3>'+
    '<p class="muted">'+esc(heading)+'</p><p>'+tr('Усі поля можна залишити порожніми. Заповнені поля з’являться тільки у віснику.',
      'All fields are optional. The text you enter appears only in the bulletin.')+'</p>'+
    '<label>'+tr('Період','Period')+'<select name="period">'+options.map((text,i)=>'<option value="'+i+'">'+esc(text)+'</option>').join('')+'</select></label>'+
    '<label>'+tr('Формат паперу','Paper size')+'<select name="paper"><option>A4</option><option>A5</option><option>A6</option></select></label>'+
    '<label class="layout-check"><input type="checkbox" name="qr">'+tr('QR-код на кожен день','QR code for each day')+'</label>'+
    '<small>'+tr('Код містить лише посилання на дату й календарний стиль.','Each code links only to the public date and calendar style.')+'</small>'+
    fields.map(input).join('')+'<p class="personal-error" role="alert"></p><button type="submit" class="text-button">'+
    tr('Попередній перегляд','Preview')+'</button></form>','parishBulletin');
  const form=document.getElementById('parishBulletin');
  const choice=form.elements.namedItem('period');
  choice.onchange=()=>{form.querySelector('h3').textContent=label(choice.selectedIndex)};
  form.onsubmit=event=>{
    const mode=choice.selectedIndex,[start,end]=period(mode),range=options[mode]+' · '+label(mode);
    const paper=form.elements.namedItem('paper').selectedIndex,printCode=form.elements.namedItem('qr').checked;
    const [format,width,height,padding,initial]=[['A4',210,297,13,11.5],['A5',148,210,9,10.5],['A6',105,148,7,10]][paper];
    const week=[];
    for(let j=start;j<=end;j++){
      const e=rec(j);
      week.push({j,title:exactTitles(e).filter(Boolean).join(' · ')||e.saints?.[0]||e.note||'',fast:e.fasting||''});
    }
    event.preventDefault();
    const values=fields.map(([id])=>form.elements.namedItem(id).value.trim());
    const error=form.querySelector('.personal-error');
    error.textContent='';
    for(let i=0;i<fields.length;i++){
      if(values[i].split(/\r\n?|\n/).length>fields[i][3]){
        error.textContent=fields[i][1]+' · '+tr('допустима кількість рядків','maximum lines')+' '+fields[i][3];
        form.elements.namedItem(fields[i][0]).focus();return;
      }
    }
    const popup=window.open('','_blank');
    if(!popup){error.textContent=tr('Дозвольте відкрити вікно попереднього перегляду.','Allow the preview window to open.');return}
    popup.opener=null;
    const doc=popup.document;
    doc.documentElement.lang=state.lang;
    doc.title=title;
    const viewport=doc.createElement('meta');viewport.name='viewport';viewport.content='width=device-width, initial-scale=1';
    const css=doc.createElement('style');css.textContent=style+
      '@page{size:'+width+'mm '+height+'mm;margin:'+padding+'mm}'+
      'main{width:'+width+'mm;padding:'+padding+'mm}.date-code{width:21mm;height:21mm;float:right;margin-left:2mm}'+
      '.row>div+div{display:flow-root}.row{break-inside:avoid-page}'+
      (paper===2?'.row{grid-template-columns:1fr;gap:.3em}.date small{display:inline;margin-left:.6em}':'')+
      '@media print{main{width:100%;padding:0}}';doc.head.append(viewport,css);
    const node=(parent,tag,text,cls)=>{
      const el=doc.createElement(tag);if(text)el.textContent=text;if(cls)el.className=cls;parent.append(el);return el;
    };
    const print=node(node(doc.body,'header'),'button',tr('Друкувати або зберегти PDF','Print or save as PDF'));
    print.onclick=()=>popup.print();
    const main=node(doc.body,'main'),top=node(main,'aside');
    node(top,'p',values[0]?title:tr('Церковний календар','Orthodox Church Calendar'),'label');
    node(top,'h1',values[0]||title);
    node(top,'p',range+'\n'+heading,'meta').style.whiteSpace='pre-line';
    const article=node(main,'article');
    for(const d of week){
      const row=node(article,'section','','row');
      const date=node(row,'div',weekday(d.j),'date');node(date,'small',fd(jdnToGreg(d.j),false));
      const text=node(row,'div');
      if(printCode){
        const {size,path}=drawDateCode(parishQr(d.j,indices));
        const svg=doc.createElementNS('http://www.w3.org/2000/svg','svg');
        svg.setAttribute('viewBox','0 0 '+size+' '+size);
        svg.setAttribute('class','date-code');svg.setAttribute('role','img');
        svg.setAttribute('aria-label','QR · '+fd(jdnToGreg(d.j)));
        const ink=doc.createElementNS(svg.namespaceURI,'path');
        ink.setAttribute('d',path);ink.setAttribute('fill','black');svg.append(ink);text.append(svg);
      }
      if(d.title)node(text,'h3',d.title);
      if(d.fast)node(text,'small',d.fast);
    }
    for(let i=1;i<3;i++)if(values[i]){
      const note=node(main,'section','','note');node(note,'h2',fields[i][1]);node(note,'p',values[i]);
    }
    node(main,'footer',tr('Церковний календар · Василь Шлемко','Orthodox Church Calendar · Vasyl Shlemko'));
    // Measure using paper dimensions even when the preview is open on a phone.
    const probe=main.cloneNode(true);
    probe.style.cssText='position:absolute;left:-10000px;top:0;width:'+(width-2*padding)+'mm;max-width:none;visibility:hidden;padding:0';
    if(paper!==2)for(const row of probe.querySelectorAll('.row'))row.style.cssText='grid-template-columns:24% minmax(0,1fr);gap:1em';
    if(paper!==2)for(const label of probe.querySelectorAll('.date small'))label.style.cssText='display:block;margin-left:0';
    doc.body.append(probe);
    for(let pt=initial;pt>=9.5;pt-=.5){
      doc.body.style.fontSize=pt+'pt';
      if(week.length>7||probe.offsetHeight<=(height-2*padding-3)*96/25.4)break;
    }
    probe.remove();
  };
}
