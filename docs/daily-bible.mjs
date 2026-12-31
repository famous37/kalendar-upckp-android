// Read the same generated, source-exact text and date selection as Android.
// Quotes are devotional and independent of the appointed lectionary.
export function attachDailyBible({root,j,lang,style,tr,esc,fd,highlights,open}){
  if(!root)return;
  let row;
  try{row=JSON.parse(highlights(j,style,lang,8))}catch{return}
  if(!Array.isArray(row)||row.length!==5||row.some(v=>typeof v!=='string'||!v))return;
  const [ref,text,theme,edition,kind]=row;
  if(!['verse','excerpt'].includes(kind))return;
  const title=tr('Цитата зі Святого Письма','Scripture quotation of the day');
  const citation=ref+(kind==='excerpt'?tr(' · уривок',' · excerpt'):'');
  root.innerHTML='<article class="panel daily-bible"><h2 class="daily-thought-label">'+esc(title)+'</h2>'+
    '<blockquote class="daily-bible-quote">'+esc(text)+'</blockquote>'+
    '<button type="button" class="result daily-bible-open"><span class="daily-thought-citation name">'+esc(citation)+'<small>'+esc(theme)+'</small></span></button></article>';
  root.querySelector('.daily-bible-open')?.addEventListener('click',()=>{
    const content='<article class="rubrics"><h3>'+esc(theme)+'</h3><blockquote class="article-quote">'+esc(text)+'</blockquote>'+
      '<p class="rubric-heading">'+esc(citation)+'</p><p class="rubric-meta">'+esc(edition)+'</p><p class="rubric-meta">'+
      esc(tr('Цитата для духовного читання; не додаткове уставне читання дня.','A devotional selection; not an additional appointed daily reading.'))+'</p></article>';
    open(title,content,'daily-bible');
  });
}
