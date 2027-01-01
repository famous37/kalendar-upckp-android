import {jdnToGreg} from './calendar-core.mjs';
// Read the same generated, source-exact text and date selection as Android.
export function quotation({j,lang,style,tr,highlights}){
 let row;try{row=JSON.parse(highlights(j,style,lang,8))}catch{return null}
 if(!Array.isArray(row)||row.length!==5||row.some(v=>typeof v!=='string'||!v))return null;
 const [ref,text,theme,edition,kind]=row;
 if(!['verse','excerpt'].includes(kind))return null;
 return {text,theme,citation:ref+(kind==='excerpt'?tr(' · уривок',' · excerpt'):'')};
}
export async function share(button,text,tr){
 try{
  if(navigator.share){await navigator.share({text});return}
  await navigator.clipboard.writeText(text);button.textContent=tr('Скопійовано','Copied');
 }catch(e){
  if(e?.name==='AbortError')return;
  const area=document.createElement('textarea');area.readOnly=true;area.value=text;area.setAttribute('aria-label',tr('Цитата','Quotation'));
  area.style.cssText='width:100%;min-height:7rem';button.after(area);area.focus();area.select();
 }
}
export function showDailyBible(opts){
 const {tr,esc,open}=opts,q=quotation(opts),title=tr('Цитата зі Святого Письма','Scripture quotation of the day');
 if(!q){open(title,'<p>'+tr('Цитата недоступна.','Quotation unavailable.')+'</p>','reader');return}
 open(title,'<article class="rubrics">'+(opts.fd?'<p class="muted">'+esc(opts.fd(jdnToGreg(opts.j)))+'</p>':'')+'<h3>'+esc(q.theme)+'</h3><blockquote class="article-quote">'+esc(q.text)+'</blockquote>'+
  '<p class="rubric-heading">'+esc(q.citation)+'</p><button type="button" class="text-button" data-share-bible>'+tr('Поділитися','Share')+'</button></article>','reader');
 const button=document.querySelector('#dialog [data-share-bible]');if(button)button.onclick=()=>share(button,q.text+'\n\n'+q.citation,tr);
}
export function attachDailyBible(opts){
 const {root,tr,esc}=opts;if(!root)return;
 const q=quotation(opts);if(!q)return;
 const title=tr('Цитата зі Святого Письма','Scripture quotation of the day');
 root.innerHTML='<article class="panel daily-bible"><h2 class="daily-thought-label">'+esc(title)+'</h2>'+
  '<blockquote class="daily-bible-quote">'+esc(q.text)+'</blockquote>'+
  '<button type="button" class="result daily-bible-open"><span class="daily-thought-citation name">'+esc(q.citation)+'<small>'+esc(q.theme)+'</small></span></button></article>';
 root.querySelector('.daily-bible-open')?.addEventListener('click',()=>showDailyBible(opts));
}
