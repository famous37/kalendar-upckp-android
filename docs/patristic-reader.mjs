import {readingKeys} from './scripture-reader.mjs';

const sources=new Set(['parafia.org.ua','www.parafia.org.ua','blagovist.info','www.blagovist.info','sophiascriptura.com']);
function external(raw,bible=false){
  if(typeof raw!=='string'||!raw.startsWith('https://'))return '';
  if(bible)return /^https:\/\/famous37\.github\.io\/bibliia-upckp-android\/#read\/\d+\/\d+\/\d+\?lang=(?:uk|en)$/.test(raw)?raw:'';
  try{
    const url=new URL(raw);
    if(url.username||url.password||url.port||/\.(apk|aab|apks|xapk)$/i.test(url.pathname))return '';
    if(sources.has(url.hostname)||url.hostname==='github.com'&&/^\/(HistoricalChristianFaith\/Writings-Database|famous37\/tertullian-ua)\//.test(url.pathname))return url.href;
  }catch{/* Invalid metadata cannot produce a link. */}
  return '';
}
function validAsset(name,lang){
  return typeof name==='string'&&new RegExp('^patristic-'+lang+'/[a-f0-9]{24}[.]json$').test(name);
}

// A commentary link belongs only to the edition and reading key verified at build time.
// Multiple parts of a composite passage may lead to the same work.
export function resolveCommentaries(data,queries,lang){
  if(data?.version!==1||!Array.isArray(data.works)||!data.readings)return [];
  const found=new Map();
  for(const [key,heading] of queries){
    const rows=Object.hasOwn(data.readings,key)?data.readings[key]:null;
    if(!Array.isArray(rows))continue;
    for(const row of rows){
      if(!Array.isArray(row)||row.length!==3)continue;
      const [id,label,bible]=row;
      if(!Number.isInteger(id)||id<0||id>=data.works.length||typeof label!=='string'||!label.trim())continue;
      const w=data.works[id];
      if(!w||!['author','title','edition'].every(k=>typeof w[k]==='string'&&w[k].trim()))continue;
      if(!found.has(id))found.set(id,{
        author:w.author,title:w.title,edition:w.edition,url:external(w.url),
        asset:validAsset(w.asset,lang)?w.asset:'',
        credit:[...new Set([w.edition,w.source,w.license].filter(s=>typeof s==='string'&&s.trim()))],
        citations:[]
      });
      const record=found.get(id),title=heading+' '+label;
      if(!record.citations.some(c=>c.title===title))record.citations.push({title,url:external(bible,true)});
    }
  }
  const groups=new Map();
  for(const work of found.values()){
    const key=JSON.stringify([work.author,work.title]);
    if(!groups.has(key))groups.set(key,[]);
    groups.get(key).push(work);
  }
  for(const group of groups.values()){
    if(group.length<2)continue;
    group.forEach((work,i)=>{
      work.excerpt=lang==='en'?'Excerpt '+(i+1)+' of '+group.length:'Уривок '+(i+1)+' із '+group.length;
    });
  }
  return [...found.values()];
}

let indexKey='',indexPromise,bodyKey='',bodyPromise;
async function json(name){
  const response=await fetch(new URL('./data/'+name,import.meta.url));
  if(!response.ok)throw new Error('Missing optional commentary resource');
  return response.json();
}
async function resolveRequest({lang,queries,asset}){
  if(lang!=='uk'&&lang!=='en')return [];
  if(queries){
    if(!indexPromise||indexKey!==lang){
      indexKey=lang;
      indexPromise=json('patristic-'+lang+'.json').catch(()=>{
        if(indexKey===lang)indexPromise=null;
        return null;
      });
    }
    return resolveCommentaries(await indexPromise,queries,lang);
  }
  if(!validAsset(asset,lang))return [];
  if(!bodyPromise||bodyKey!==asset){
    bodyKey=asset;
    bodyPromise=json(asset).then(rows=>{
      if(!Array.isArray(rows)||!rows.length||!rows.every(p=>typeof p==='string'&&p.trim()))throw new Error('Invalid text');
      return rows;
    }).catch(()=>{
      if(bodyKey===asset)bodyPromise=null;
      return [];
    });
  }
  return bodyPromise;
}

// Keep the index and JSON parsing in one module worker where available. Only
// the matching bibliography and an explicitly opened work cross to the UI.
const inWorker=typeof WorkerGlobalScope!=='undefined'&&self instanceof WorkerGlobalScope;
if(inWorker)self.onmessage=async({data})=>{
  let result=[];
  try{result=await resolveRequest(data)}catch{/* Optional pack. */}
  self.postMessage({id:data.id,result});
};
let worker,serial=0,unsupported=false;
const requests=new Map();
function fallback(){
  unsupported=true;
  if(worker)worker.terminate();
  worker=null;
  const jobs=[...requests.values()];
  requests.clear();
  for(const job of jobs){
    clearTimeout(job.timer);
    resolveRequest(job.message).catch(()=>[]).then(job.finish);
  }
}
function request(message){
  if(unsupported||typeof Worker!=='function')return resolveRequest(message).catch(()=>[]);
  if(!worker){
    try{
      worker=new Worker(import.meta.url,{type:'module',name:'calendar-patristic-reader'});
      worker.onerror=event=>{event.preventDefault();fallback()};
      worker.onmessageerror=fallback;
      worker.onmessage=({data})=>{
        const entry=requests.get(data.id);
        if(!entry)return;
        requests.delete(data.id);clearTimeout(entry.timer);entry.finish(data.result);
      };
    }catch{fallback();return resolveRequest(message).catch(()=>[])}
  }
  return new Promise(finish=>{
    const id=++serial;
    requests.set(id,{finish,message,timer:setTimeout(fallback,20000)});
    try{worker.postMessage({...message,id})}catch{fallback()}
  });
}

function element(tag,text='',className=''){
  const node=document.createElement(tag);
  node.textContent=text;
  if(className)node.className=className;
  return node;
}
function citation(label,url){
  if(!url)return element('span',label);
  const a=element('a',label);
  a.href=url;a.target='_blank';a.rel='noopener noreferrer';
  return a;
}

function workPanel(work,lang){
  const en=lang==='en';
  const root=element('details','','rubric-guidance');
  const toggle=element('summary');
  toggle.append(element('strong',work.author),element('br'),element('span',work.title));
  if(work.excerpt)toggle.append(element('br'),element('strong',work.excerpt));
  toggle.append(element('br'),element('span',work.citations.map(c=>c.title).join(' · '),'rubric-meta'));
  root.append(toggle);
  const refs=element('p');
  refs.append(document.createTextNode(en?'Bible online · ':'Біблія онлайн · '));
  work.citations.forEach((r,i)=>{
    if(i)refs.append(document.createTextNode(' · '));
    refs.append(citation(r.title,r.url));
  });
  const info=element('details');
  info.append(element('summary',en?'Source and edition':'Джерело та видання'),
    element('p',work.credit.join('\n'),'rubric-meta'));
  if(work.url)info.append(citation(en?'Open source online':'Відкрити джерело онлайн',work.url));
  const content=element('section');
  root.append(refs,info,content);
  let busy=false,done=false;
  async function load(){
    if(busy||done||!root.open)return;
    busy=true;
    content.replaceChildren(element('p',en?'Opening text…':'Відкриваємо текст…','rubric-meta'));
    const rows=await request({lang,asset:work.asset});
    busy=false;
    if(!root.isConnected||!root.open){content.replaceChildren();return}
    if(!rows.length){
      const message=element('p',en?'The text is unavailable offline. See the source and edition.':
        'Текст недоступний офлайн. Перегляньте джерело та видання.','rubric-meta');
      content.replaceChildren(message);
      if(work.asset){
        const retry=element('button',en?'Try again':'Спробувати знову','text-button');
        retry.type='button';retry.onclick=load;content.append(retry);
      }
      return;
    }
    done=true;
    content.replaceChildren();
    let i=0;
    const more=element('button',en?'Continue reading':'Читати далі','text-button');
    more.type='button';
    function appendPage(){
      const part=document.createDocumentFragment();
      let count=0;
      do{
        const paragraph=rows[i++];
        part.append(element('p',paragraph,'rubric-text'));count+=paragraph.length;
      }while(i<rows.length&&count+rows[i].length<=8000);
      more.remove();
      content.append(part);
      if(i<rows.length)content.append(more);
      else{
        const back=element('button',en?'Back to Scripture':'До Святого Письма','text-button');
        back.type='button';back.onclick=()=>{
          root.open=false;
          toggle.focus({preventScroll:true});
          toggle.scrollIntoView({block:'center'});
        };
        content.append(back);
      }
    }
    more.onclick=appendPage;
    appendPage();
  }
  root.ontoggle=load;
  return root;
}

/** Attach to the existing passage after all its Scripture rows were resolved. */
export async function appendPatristic(node,text,lang,sections){
  if(!node?.isConnected||!sections?.length||!['uk','en'].includes(lang))return;
  const keys=readingKeys(text);
  if(keys.length!==sections.length)return;
  const queries=keys.map((key,i)=>[key,sections[i].heading]);
  const works=await request({lang,queries});
  if(!works.length||!node.isConnected||node.querySelector('[data-patristic]'))return;
  const area=element('section');
  area.dataset.patristic=lang;
  area.append(element('h3',lang==='en'?'Patristic commentaries':'Святоотцівські тлумачення','rubric-heading'));
  for(const work of works)area.append(workPanel(work,lang));
  node.append(area);
}
