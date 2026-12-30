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
export function galleryEntries(credits, en) {
  const seen=new Set(), rows=[];
  for (const w of credits) {
    if(!/^[a-z0-9_]+$/.test(w.id || '') || seen.has(w.id) || !w.title) continue;
    seen.add(w.id);
    const title=en?titleEn(w):w.title;
    const uk=fold(w.title), english=fold(titleEn(w)), artist=fold([w.artist,artistEn(w)].join(' '));
    rows.push({w,title,group:collection(w),uk,english,full:uk+' '+english+' '+artist});
  }
  const order=new Intl.Collator(en?'en':'uk',{sensitivity:'base',numeric:true});
  return rows.sort((a,b)=>order.compare(a.title,b.title));
}
export function filterGallery(rows, search, group=0) {
  const q=fold(search), words=q.split(' '), buckets=[[],[],[],[],[]];
  for (const row of rows) {
    if (group && group!==row.group) continue;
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
  const prompt=esc(tr('Назва або автор','Title or artist'));
  open(tr('Галерея ікон','Icon gallery'),
    '<section id="iconGallery"><div class="gallery-fields">'+
    '<input type="search" autocomplete="off" aria-label="'+prompt+'" placeholder="'+prompt+'">'+
    '<select aria-label="'+tr('Збірка','Collection')+'">'+options+'</select></div>'+
    '<div class="gallery-info" role="status"></div><div class="gallery-grid"></div>'+
    '<div class="gallery-pages"><button type="button" data-step="-1">'+tr('Назад','Previous')+'</button>'+
    '<span></span><button type="button" data-step="1">'+tr('Далі','Next')+'</button></div></section>','gallery');
  const root=document.getElementById('iconGallery');
  const query=root.querySelector('input'), select=root.querySelector('select');
  const grid=root.querySelector('.gallery-grid'), info=root.querySelector('.gallery-info');
  const pager=root.querySelector('.gallery-pages');
  // Bound the number of decoded source images, even without native lazy loading.
  let page=0, filtered=rows;
  const pageSize=12;
  const sourceLink=(url,label)=>/^https:\/\/(?:commons\.wikimedia\.org|creativecommons\.org)\//.test(url) ?
    '<a target="_blank" rel="noopener noreferrer" href="'+esc(url)+'">'+esc(label)+'</a>':esc(label);
  function render() {
    const start=page*pageSize, pages=Math.ceil(filtered.length/pageSize);
    const shown=filtered.slice(start,start+pageSize);
    info.textContent=shown.length ? (start+1)+'–'+(start+shown.length)+tr(' із ',' of ')+filtered.length :
      tr('Ікон не знайдено. Спробуйте іншу назву або збірку.','No icons found. Try another title or collection.');
    grid.innerHTML=shown.map(({w,title},i)=>{
      const artist=en?artistEn(w):w.artist;
      const changes=en?w.changes_en:w.changes;
      return '<article><button class="gallery-icon" type="button" data-icon="'+i+'">'+
        '<img loading="lazy" decoding="async" src="./data/art/'+w.id+'.webp" alt="">'+
        '<span>'+esc(title)+'</span></button>'+
        '<details><summary>'+tr('Відомості','Details')+'</summary><p>'+esc(artist||'')+'</p>'+
        (changes?'<p>'+esc(changes)+'</p>':'')+
        '<p>'+sourceLink(w.source,tr('Джерело','Source'))+' · '+sourceLink(w.licenseUrl,w.license||'')+'</p></details></article>';
    }).join('');
    for(const img of grid.querySelectorAll('img')) img.onerror=()=>{
      img.alt=tr('Зображення недоступне','Image unavailable');
      img.classList.add('unavailable');
    };
    pager.hidden=pages<=1;
    pager.querySelector('span').textContent=(page+1)+' / '+pages;
    pager.firstElementChild.disabled=!page;
    pager.lastElementChild.disabled=page+1>=pages;
  }
  const filter=()=>{page=0;filtered=filterGallery(rows,query.value,Number(select.value));render()};
  query.oninput=filter;
  select.onchange=filter;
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
