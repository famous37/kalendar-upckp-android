// English labels for legacy records without title_en, aligned with Artwork.title.
const legacyTitles = {
  nativity:'Nativity of Christ', baptism:'Theophany', meeting:'Meeting of the Lord',
  annunciation:'Annunciation', peter_paul:'Apostles Peter and Paul',
  transfiguration:'Transfiguration of the Lord', dormition:'Dormition of the Theotokos',
  nativity_mary:'Nativity of the Theotokos', cross:'Exaltation of the Precious Cross',
  presentation:'Entry of the Theotokos into the Temple', nicholas:'St Nicholas',
  palm:'Entry of the Lord into Jerusalem', pascha:'Resurrection of Christ · Descent into Hades',
  ascension:'Ascension of the Lord', pentecost:'Descent of the Holy Spirit',
  all_saints:'Synaxis of All Saints', john:'St John the Forerunner', george:'St George',
  basil:'St Basil the Great', apostles:'Synaxis of the Twelve Apostles'
};
export const artistEn = w => w.artist_en || (w.artist || '')
  .replace('Монастир Хора · фото','Chora Monastery · photo')
  .replace('Автор невідомий','Unknown artist')
  .replace('Никола Образописов','Nikola Obrazopisov')
  .replace('Майстерня Даниїла Чорного й Андрія Рубльова','Workshop of Daniil Chorny and Andrei Rublev');
export const titleEn = w => w.title_en || legacyTitles[w.id] || w.title;
const fold = s => (s || '').toLowerCase().replace(/[’ʼ'‘\u0301\u00ad]/g,'')
  .replace(/[^а-яіїєґa-z0-9]+/g,' ').trim();

// Group only when the source catalogue explicitly identifies the collection.
// A subject's place name is not evidence about the origin of an icon.
export function collection(w) {
  if (w.source?.includes('Menaion_icon_(17_c.')) return 1;
  if (w.artist_en?.includes('Menologion of Basil II')) return 2;
  if (w.artist_en?.includes('Kyiv Caves Patericon')) return 3;
  return 4;
}
// Only a single dated work qualifies. Do not parse photo credits, a saint's
// lifetime, file names, restorations or intervals spanning two centuries.
const datedYears={
  agapitus_kyiv_caves:1661,damian_kyiv_caves:1661,anthony_kyiv_caves_svensk:1288,
  beheading_john:1927,cursing_fig_tree_roslin:1262,czestochowa_historical_copy:1630,
  euthymius_great:1892,healing_man_born_blind:1686,ignatius_kyiv_caves:1830,
  last_supper:1497,leo_catania:1818,luke_evangelist:1650,mark_evangelist:1657,
  nestor_chronicler:1842,nino:1882,onuphrius_great:1662,pamphilus_caesarea:1636,
  pokrov:1399,simeon_anna:1880,spyridon:1720,ten_virgins_millais:1864,tryphon:1857
};
export function century(w){
  const s=w.artist_en||'';
  if(/before |overpainting|\d+(?:st|nd|rd|th)\s*(?:–|-(?!century))/i.test(s))return -1;
  const periods=[...s.matchAll(/\b(\d{1,2})(?:st|nd|rd|th)[ -]century\b/gi)];
  if(periods.length===1)return Number(periods[0][1]);
  if(collection(w)===2&&/(?:circa|c\.) 985\b/.test(s))return 10;
  const year=datedYears[w.id];
  return Number.isInteger(year)&&s.includes(String(year))?Math.ceil(year/100):-1;
}
const roman=['','','','','','','','','','IX','X','XI','XII','XIII','XIV','XV','XVI','XVII','XVIII','XIX','XX'];
function periodLabel(n,tr){
  if(n===-1)return tr('Без однозначного датування','No single century recorded');
  return tr((roman[n]||n)+' ст.',n+'th century');
}
export function galleryEntries(credits, en) {
  const seen=new Set(), rows=[];
  for (const w of credits) {
    if(!/^[a-z0-9_]+$/.test(w.id || '') || seen.has(w.id) || !w.title) continue;
    seen.add(w.id);
    const title=en?titleEn(w):w.title;
    const uk=fold(w.title), english=fold(titleEn(w)), artist=fold([w.artist,artistEn(w)].join(' '));
    rows.push({w,title,group:collection(w),period:century(w),uk,english,full:uk+' '+english+' '+artist});
  }
  const order=new Intl.Collator(en?'en':'uk',{sensitivity:'base',numeric:true});
  return rows.sort((a,b)=>order.compare(a.title,b.title));
}
export function filterGallery(rows, search, group=0, period=0) {
  const q=fold(search), words=q.split(' '), buckets=[[],[],[],[],[]];
  for (const row of rows) {
    if (group && group!==row.group || period && period!==row.period) continue;
    const {uk,english,full}=row;
    if (!words.every(t=>full.includes(t))) continue;
    const rank=!q||uk===q||english===q ? 0 : uk.startsWith(q)||english.startsWith(q) ? 1 :
      uk.includes(q)||english.includes(q) ? 2 : words.every(t=>uk.includes(t)||english.includes(t)) ? 3 : 4;
    buckets[rank].push(row);
  }
  return buckets.flat();
}

export function showGallery({credits,state,tr,open,esc,openArtwork,rec}) {
  const en=state.lang==='en';
  const rows=galleryEntries(credits,en);
  const groups=[tr('Усі збірки','All collections'),tr('Місяцеслов XVII ст.','17th-century Menaion'),
    tr('Менологій Василія II','Menologion of Basil II'),tr('Києво-Печерський патерик','Kyiv Caves Patericon'),
    tr('Інші джерела','Other sources')];
  const options=groups.map((g,i)=>i && !rows.some(r=>r.group===i)?'':
    '<option value="'+i+'">'+esc(g)+'</option>').join('');
  const periods=[...new Set(rows.map(r=>r.period))].sort((a,b)=>(a<0?99:a)-(b<0?99:b));
  const periodOptions='<option value="0">'+tr('Усі століття','All centuries')+'</option>'+
    periods.map(n=>'<option value="'+n+'">'+esc(periodLabel(n,tr))+'</option>').join('');
  const prompt=esc(tr('Назва або автор','Title or artist'));
  open(tr('Галерея ікон','Icon gallery'),
    '<section id="iconGallery"><div class="gallery-fields">'+
    '<input type="search" autocomplete="off" aria-label="'+prompt+'" placeholder="'+prompt+'">'+
    '<select data-collection aria-label="'+tr('Збірка','Collection')+'">'+options+'</select>'+
    '<select data-period aria-label="'+tr('Століття','Century')+'">'+periodOptions+'</select></div>'+
    '<p class="gallery-note">'+tr('Датування наведено за описами творів. Якщо в описі немає однозначного датування, століття не вказано.',
      'Dates follow the artwork credits. Works without a single documented century are grouped separately.')+'</p>'+
    '<div class="gallery-tools" hidden><button type="button" data-compare></button><button type="button" data-reset>'+
      tr('Очистити вибір','Clear selection')+'</button></div>'+
    '<section class="gallery-comparison" aria-live="polite" hidden></section>'+
    '<div class="gallery-info" role="status"></div><div class="gallery-grid"></div>'+
    '<div class="gallery-pages"><button type="button" data-step="-1">'+tr('Назад','Previous')+'</button>'+
    '<span></span><button type="button" data-step="1">'+tr('Далі','Next')+'</button></div></section>','gallery');
  const root=document.getElementById('iconGallery');
  const query=root.querySelector('input'), select=root.querySelector('select');
  const grid=root.querySelector('.gallery-grid'), info=root.querySelector('.gallery-info');
  const pager=root.querySelector('.gallery-pages'),period=root.querySelector('[data-period]');
  const selected=new Map(),tools=root.querySelector('.gallery-tools'),compare=root.querySelector('[data-compare]');
  const pair=root.querySelector('.gallery-comparison');
  // Bound the number of decoded source images, even without native lazy loading.
  let page=0, filtered=rows;
  const pageSize=12;
  const sourceLink=(url,label)=>/^https:\/\/(?:commons\.wikimedia\.org|creativecommons\.org)\//.test(url) ?
    '<a target="_blank" rel="noopener noreferrer" href="'+esc(url)+'">'+esc(label)+'</a>':esc(label);
  function provenance(row){
    const {w,group,period}=row;
    const artist=en?artistEn(w):w.artist,changes=en?w.changes_en:w.changes;
    return '<p>'+esc(periodLabel(period,tr))+(group<4?' · '+esc(groups[group]):'')+'</p>'+
      '<p>'+esc(artist||tr('Автор невідомий','Unknown artist'))+'</p>'+
      (changes?'<p>'+esc(changes)+'</p>':'')+
      '<p>'+sourceLink(w.source,tr('Джерело','Source'))+' · '+sourceLink(w.licenseUrl,w.license||'')+'</p>';
  }
  function updateSelection(){
    pair.hidden=true;pair.replaceChildren();
    tools.hidden=!selected.size;compare.disabled=selected.size!==2;
    compare.textContent=tr('Порівняти','Compare')+' · '+selected.size+'/2';
    for(const input of grid.querySelectorAll('input[data-pick]')){
      input.checked=selected.has(input.dataset.pick);
      input.disabled=!input.checked&&selected.size>=2;
    }
  }
  grid.onchange=ev=>{
    const input=ev.target.closest('input[data-pick]');
    if(!input)return;
    const row=rows.find(r=>r.w.id===input.dataset.pick);
    if(!row)return;
    if(input.checked&&selected.size<2)selected.set(row.w.id,row);
    else selected.delete(row.w.id);
    updateSelection();
  };
  root.querySelector('[data-reset]').onclick=()=>{selected.clear();updateSelection();query.focus()};
  compare.onclick=()=>{
    if(selected.size!==2)return;
    const both=[...selected.values()];
    pair.hidden=false;
    pair.innerHTML='<h3>'+tr('Порівняння ікон','Icon comparison')+'</h3><div class="gallery-pair">'+
      both.map(({w,title},i)=>'<button type="button" data-zoom="'+i+'"><img alt="'+esc(title)+'" src="./data/art/'+w.id+'.webp"><span>'+(i+1)+' · '+esc(title)+'</span></button>').join('')+
      '</div><div class="gallery-provenance">'+both.map((row,i)=>'<article><h4>'+(i+1)+' · '+esc(row.title)+'</h4>'+provenance(row)+
        '<button type="button" class="text-button" data-remove-icon="'+i+'">'+tr('Вилучити з порівняння','Remove from comparison')+'</button></article>').join('')+
      '</div><button type="button" class="text-button">'+tr('Повернутися до галереї','Back to gallery')+'</button>';
    pair.querySelectorAll('[data-zoom]').forEach(button=>button.onclick=()=>view(both[Number(button.dataset.zoom)].w));
    pair.querySelectorAll('[data-remove-icon]').forEach(button=>button.onclick=()=>{
      selected.delete(both[Number(button.dataset.removeIcon)].w.id);
      updateSelection();root.querySelector('[data-reset]').focus();
    });
    pair.lastElementChild.onclick=()=>{updateSelection();compare.focus()};
    pair.querySelector('button').focus({preventScroll:true});
    root.closest('.dialog-body').scrollTop=0;
  };
  function render() {
    const start=page*pageSize, pages=Math.ceil(filtered.length/pageSize);
    const shown=filtered.slice(start,start+pageSize);
    info.textContent=shown.length ? (start+1)+'–'+(start+shown.length)+tr(' із ',' of ')+filtered.length :
      tr('Ікон не знайдено. Спробуйте іншу назву або збірку.','No icons found. Try another title or collection.');
    grid.innerHTML=shown.map((row,i)=>{
      const {w,title}=row;
      return '<article><button class="gallery-icon" type="button" data-icon="'+i+'">'+
        '<img loading="lazy" decoding="async" src="./data/art/'+w.id+'.webp" alt="">'+
        '<span>'+esc(title)+'</span></button>'+
        '<label class="gallery-pick"><input type="checkbox" data-pick="'+w.id+'" aria-label="'+esc(tr('Порівняти · ','Compare · ')+title)+'">'+tr('Порівняти','Compare')+'</label>'+
        '<details><summary>'+tr('Відомості','Details')+'</summary>'+provenance(row)+'</details></article>';
    }).join('');
    updateSelection();
    for(const img of grid.querySelectorAll('img')) img.onerror=()=>{
      img.alt=tr('Зображення недоступне','Image unavailable');
      img.classList.add('unavailable');
    };
    pager.hidden=pages<=1;
    pager.querySelector('span').textContent=(page+1)+' / '+pages;
    pager.firstElementChild.disabled=!page;
    pager.lastElementChild.disabled=page+1>=pages;
  }
  const filter=()=>{page=0;filtered=filterGallery(rows,query.value,Number(select.value),Number(period.value));render()};
  query.oninput=filter;
  select.onchange=period.onchange=filter;
  pager.onclick=ev=>{
    const step=ev.target.closest('[data-step]');
    if(!step||step.disabled)return;
    page+=Number(step.dataset.step);
    render();
    root.closest('.dialog-body').scrollTop=0;
    grid.querySelector('button')?.focus({preventScroll:true});
  };
  grid.onclick=ev=>{
    const button=ev.target.closest('button[data-icon]');
    if(!button)return;
    const {w}=filtered[page*pageSize+Number(button.dataset.icon)];
    view(w);
  };
  function view(w){
    openArtwork({...w,title_en:titleEn(w),artist:en?artistEn(w):w.artist},rec(state.j));
    const credit=document.querySelector('#dialog[data-panel="art"] p.credit');
    if(credit){
      const details=document.createElement('details'), summary=document.createElement('summary');
      details.className='gallery-credit';
      summary.textContent=tr('Відомості про ікону','About the icon');
      credit.replaceWith(details);
      details.append(summary,credit);
    }
  };
  render();
}
