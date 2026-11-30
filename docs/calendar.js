'use strict';
const book=CalendarBook, main=document.querySelector('#main'), panel=document.querySelector('#panel');
let months=['січня','лютого','березня','квітня','травня','червня','липня','серпня','вересня','жовтня','листопада','грудня'];
let monthTitles=['Січень','Лютий','Березень','Квітень','Травень','Червень','Липень','Серпень','Вересень','Жовтень','Листопад','Грудень'];
let weekdays=['Понеділок','Вівторок','Середа','Четвер','П’ятниця','Субота','Неділя'];
const assets=['saints','events','names','hymns','lives','quotes','lectionary','source2018','sources','reference2027','localization','english-scripture','modern-plans','english-saints'];
const tabs=['day','month','search','saved','pascha'];
const esc=s=>String(s??'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
const fd=a=>a[2]+' '+months[a[1]-1]+' '+a[0];
const today=()=>{const n=new Date();return book.jdn(n.getFullYear(),n.getMonth()+1,n.getDate(),false)};
function get(k,d){try{return JSON.parse(localStorage.getItem('upckp_'+k))??d}catch{return d}}
function put(k,v){try{localStorage.setItem('upckp_'+k,JSON.stringify(v))}catch{}}
const state={j:today(),view:'day',anchor:today(),year:book.parts(today(),false)[0],q:'',filter:'',limit:50,saved:get('saved',[]),theme:get('theme','auto'),scale:get('scale',100)};
state.style=get('style','julian');state.paschalion=get('paschalion','orthodox');state.lang=get('lang','uk');
book.configure(state.style==='both'?'julian':state.style,state.paschalion,state.lang);
let art=[],ready=false;
const bookFiles=new Map();
const media=matchMedia('(prefers-color-scheme: dark)');
function theme(){const mode=state.theme==='auto'?(media.matches?'dark':'light'):state.theme;document.documentElement.dataset.theme=mode;document.documentElement.style.setProperty('--scale',Math.max(.85,Math.min(1.5,state.scale/100)));}
media.addEventListener?.('change',theme);theme();
async function json(path){const r=await fetch(path);if(!r.ok)throw Error(path);return r.json()}
function card(title,body){return body?'<section class="card"><h2>'+esc(title)+'</h2>'+body+'</section>':''}
function btn(action,label){return '<button type="button" data-action="'+action+'">'+esc(label)+'</button>'}
function goDate(j,label,caption){return '<button class="entry" data-j="'+j+'">'+esc(label)+(caption?'<small>'+esc(caption)+'</small>':'')+'</button>'}
function dateEntry(j){const d=book.day(j,false);return goDate(j,d.title,weekdays[d.weekday]+' · '+fd(d.civil)+' · '+fd(d.old)+' ст. ст.')}
function showDialog(html){const content=document.querySelector('#panel-content');content.innerHTML=html;localize(content);if(!panel.open)panel.showModal()}
function refLink(id){const s=book.data.sources[id];return s?'<a href="'+esc(s[1])+'" target="_blank" rel="noopener noreferrer">'+esc(s[0])+'</a>':''}
function sectionDetails(title,content){return '<details><summary>'+esc(title)+'</summary>'+content+'</details>'}
function fastText(d){return [d.fast.label,d.fast.degree!==d.fast.label&&d.fast.degree].filter(Boolean).join(' · ')}
function dayPage(){
    const d=book.day(state.j,true), plan=book.readings(state.j), work=art.find(a=>a.id===d.icon);
    const key=book.parts(state.j,true).slice(1).join('-'),pin=state.saved.includes(key);
    let comparison='';
    if(state.style==='both'){book.configure('revised',state.paschalion,state.lang);try{const other=book.day(state.j,false);comparison=card('Новоюліанський календар',other.events.concat(other.saints).map(x=>'<p>'+esc(x.title)+'</p>').join('')+'<p>'+esc(other.fast.label)+'</p>');}finally{book.configure('julian',state.paschalion,state.lang);}}
    const hero='<div class="hero"><div class="weekday">'+esc(weekdays[d.weekday])+'</div><h1>'+esc(d.old[2]+' '+months[d.old[1]-1])+'</h1><div>'+d.old[0]+' · '+esc(state.style==='revised'?'новоюліанський':state.style==='gregorian'?'григоріанський':'юліанський')+'</div><p>'+esc(fd(d.civil))+' · цивільна дата</p>'+(work?'<button class="art-open" data-art="'+esc(work.id)+'" aria-label="Відкрити ікону"><img class="art" src="art/'+esc(work.id)+'.webp" alt="'+esc(work.title)+'"></button>':'')+'</div>';
    const controls='<div class="controls">'+btn('prev','‹ Назад')+'<input id="date" type="date" min="1583-01-01" max="9999-12-31" aria-label="Цивільна дата" value="'+book.iso(d.civil)+'">'+btn('next','Далі ›')+'</div>';
    const actions='<div class="links">'+btn('today','Сьогодні')+btn('pin',pin?'Вилучити з вибраного':'До вибраного')+btn('share','Поділитися')+btn('copy','Копіювати')+btn('print','Друк')+'</div>';
    const dayRules='<p>'+esc(d.week.text)+(d.tone?' · '+esc(d.tone.label)+' '+d.tone.value:'')+'</p><p>'+esc(fastText(d))+'</p>'+d.notes.map(x=>'<p class="minor">'+esc(x)+'</p>').join('');
    const people=d.saints.map(r=>'<li>'+(r.original?sectionDetails(r.title,'<p lang="uk">'+esc(r.original)+'</p>'):esc(r.title))+'</li>').join('');
    const events=d.events.map(e=>'<p class="reading">'+esc(e.title)+'</p>').join('');
    const archive=plan.archive?'<p class="minor">Календар УПЦ КП 2018 · с. '+esc([...new Set(plan.archive.pages)].join('–'))+'</p><p class="verses">'+esc(plan.archive.text)+'</p>':'';
    const reference=d.reference2027?sectionDetails('Календар-зразок 2027 · PDF '+d.reference2027.page,'<p class="verses">'+esc(d.reference2027.text)+'</p>'):'';
    const selected=(plan.selected||[]).map(r=>'<p>'+esc(r.title+' · '+r.ref+' (PDF '+r.page+')')+'</p>').join('');
    const readings=plan.rows.map(r=>'<button class="entry" data-reading="'+esc(r.id)+'">'+esc(r.ref)+'<small>'+esc([r.service,r.occasion,r.numberLabel].filter(Boolean).join(' · '))+'</small></button>').join('');
    const hymns=d.hymns.map(({event,hymn:h})=>sectionDetails(event,'<h3>Тропар · глас '+h.troparionTone+'</h3><p class="reading">'+esc(h.troparion)+'</p><h3>Кондак · глас '+h.kontakionTone+'</h3><p class="reading">'+esc(h.kontakion)+'</p><p class="minor">'+esc(state.lang==='en'?'Editorial English translation of the Ukrainian text':'Редакційний український переклад')+'</p>')).join('');
    const lives=d.lives.map(l=>sectionDetails(l.title,'<p>'+esc(l.years)+'</p><p class="reading">'+esc(l.body)+'</p><small>'+refLink(l.source)+'</small>')).join('');
    const quote=d.quote?'<blockquote>'+esc(d.quote.text)+'</blockquote><p class="minor">'+esc(d.quote.by)+' · '+esc(d.quote.translation||'Переклад П. Куліша та І. Пулюя')+'</p>':'';
    return '<div class="day-layout"><div>'+hero+controls+actions+card('Церковний день',events+dayRules)+card('Святі та ікони дня',people?'<ul class="saints">'+people+'</ul>':'')+card('Тропарі й кондаки',hymns)+card('Житія святих',lives)+comparison+'</div><aside>'+card('Читання дня',archive+selected+(plan.unverifiedStyle?'<p class="minor">Читання для цього стилю ще не звірено.</p>':'<p class="minor">Слов’янський лекціонарій</p>'+readings))+reference+card('Іменини',esc(d.names.join(', ')))+card('Цитата дня',quote)+'</aside></div>';
}
function monthPage(){
    const [y,m]=book.parts(state.anchor,false), first=book.jdn(y,m,1,false),end=book.jdn(y+(m===12),m===12?1:m+1,1,false);
    let cells=(state.lang==='en'?['Mon','Tue','Wed','Thu','Fri','Sat','Sun']:['Пн','Вт','Ср','Чт','Пт','Сб','Нд']).map(x=>'<b>'+x+'</b>').join('')+'<span></span>'.repeat(book.mod(first,7)), events='';
    for(let j=first;j<end;j++){const d=book.day(j,false);cells+='<button class="cell '+(d.great?'great ':'')+(['fast','cheese'].includes(d.fast.type)?'fast ':'')+(j===state.j?'selected':'')+'" data-j="'+j+'" aria-label="'+esc(fd(d.civil)+', '+d.title)+'">'+d.civil[2]+'<small>'+d.old[2]+'</small></button>';if(d.events.some(e=>e.type!=='phase'))events+=goDate(j,d.events.filter(e=>e.type!=='phase').map(e=>e.title).join(' · '),fd(d.civil));}
    return '<div class="controls">'+btn('m-prev','‹')+'<h1>'+monthTitles[m-1]+' '+y+'</h1>'+btn('m-next','›')+'</div><section class="card"><div class="grid">'+cells+'</div><p class="minor">Верхнє число — цивільна дата, нижнє — за вибраним церковним стилем.</p></section>'+card('Свята та пам’яті місяця',events);
}
function searchResults(){const hits=book.search(book.parts(state.j,false)[0],state.q,state.filter);return '<p role="status" class="minor">'+(hits.length?'Знайдено · '+hits.length:'Нічого не знайдено')+'</p>'+hits.slice(0,state.limit).map(r=>goDate(r.jdn,r.title,fd(book.parts(r.jdn,false))+' · '+fd(book.parts(r.jdn,true))+' ст. ст.')).join('')+(hits.length>state.limit?btn('more','Показати ще'):'')}
function searchPage(){
    const options=[['','Усі'],['saint','Святі та іменини'],['feast','Свята'],['icon','Ікони Богородиці'],['memorial','Поминальні дні']];
    return '<h1>Пошук</h1><div class="searchline"><input type="search" id="query" aria-label="Ім’я святого або назва" placeholder="Ім’я святого або назва" value="'+esc(state.q)+'"><select id="filter" aria-label="Категорія">'+options.map(([k,v])=>'<option value="'+k+'" '+(k===state.filter?'selected':'')+'>'+v+'</option>').join('')+'</select></div><div id="results">'+searchResults()+'</div>';
}
function savedPage(){const y=book.parts(state.j,true)[0];return '<h1>Вибрані дні</h1>'+(state.saved.length?state.saved.map(k=>{const [m,d]=k.split('-').map(Number);return book.jdn(y,m,m===2&&d===29&&y%4?28:d,true)}).filter(Boolean).sort((a,b)=>a-b).map(dateEntry).join(''):'<p>Торкніться «До вибраного» на сторінці дня.</p>');}
function paschaPage(){
    const start=book.parts(today(),false)[0], selected=state.year, options=[];
    for(let y=Math.min(start,selected);y<=Math.max(start+99,selected);y++)options.push('<option '+(selected===y?'selected':'')+'>'+y+'</option>');
    const t=book.table(selected),days=[['lent','Початок Великого посту'],['palm','Вербна неділя'],['pascha','Пасха'],['ascension','Вознесіння'],['pentecost','П’ятидесятниця']];
    if(t.days)days.push(['apostles','Початок Петрового посту']);
    return '<h1>Пасхалія</h1><label>Рік <select id="year">'+options.join('')+'</select></label>'+card('Перехідні дати',days.map(([k,v])=>goDate(t[k],v,fd(book.parts(t[k],false))+' · '+fd(book.parts(t[k],true))+' ст. ст.')).join('')+'<p>Тривалість Петрового посту (днів) · '+t.days+'</p>');
}
function render(){if(!ready)return;book.configure(state.style==='both'?'julian':state.style,state.paschalion,state.lang);localizeHeader();document.querySelectorAll('.tabs a').forEach(a=>a.setAttribute('aria-current',a.hash==='#'+state.view?'page':'false'));const pages={day:dayPage,month:monthPage,search:searchPage,saved:savedPage,pascha:paschaPage};main.innerHTML=pages[state.view]();localize(main);}
function route(){const hash=location.hash.slice(1),match=/^date=(\d{4})-(\d\d)-(\d\d)$/.exec(hash);if(match){const y=+match[1],m=+match[2],d=+match[3],j=book.jdn(y,m,d,false);if(y>=1583&&book.iso(book.parts(j,false))===hash.slice(5)){state.j=j;state.anchor=j;state.year=y;}state.view='day';}else state.view=tabs.includes(hash)?hash:'day';render();}
function select(j){const civil=book.parts(j,false);if(civil[0]<1583||civil[0]>9999)return;const hash='#date='+book.iso(civil);if(location.hash===hash)route();else location.hash=hash;}
async function openReading(id){
    const r=book.readingRow(id.slice(1)), books={}, en=state.lang==='en';
    const directory=en?'english-books':'bible', index=en?book.data.englishIndex:book.data.bibleIndex;
    for(const code of new Set(r.ranges.map(a=>a[0]))){
        if(en?!index.includes(code):!index[code])continue;
        const key=directory+'/'+code;
        if(!bookFiles.has(key))bookFiles.set(key,json('edition/'+key+'.json').catch(e=>{bookFiles.delete(key);throw e}));
        books[code]=await bookFiles.get(key);
    }
    const text=book.passage(r,books);
    const credit=en?'World English Bible':'Переклад П. Куліша та І. Пулюя · історичний правопис';
    showDialog('<h2>'+esc(r.ref)+'</h2><p class="minor">'+esc(r.service)+'</p><p class="reading verses">'+esc(text||(en?'Scripture reference only.':'Для цього зачала подано біблійне посилання.'))+'</p>'+(text?'<p class="minor">'+credit+'</p>':''));

}
function settings(){showDialog('<h2>Налаштування</h2><label>Календарний стиль <select id="style">'+[['julian','Юліанський'],['revised','Новоюліанський'],['gregorian','Григоріанський'],['both','Обидва']].map(([k,v])=>'<option value="'+k+'" '+(state.style===k?'selected':'')+'>'+v+'</option>').join('')+'</select></label><label>Пасхалія <select id="paschalion">'+[['orthodox','Православна'],['western','Григоріанська']].map(([k,v])=>'<option value="'+k+'" '+(state.paschalion===k?'selected':'')+'>'+v+'</option>').join('')+'</select></label><fieldset><label>Оформлення <select id="theme">'+[['auto','Як у системі'],['light','Світла'],['dark','Темна'],['amoled','AMOLED']].map(([k,v])=>'<option value="'+k+'" '+(state.theme===k?'selected':'')+'>'+v+'</option>').join('')+'</select></label></fieldset><label>Розмір тексту <input id="scale" type="range" min="85" max="150" step="5" value="'+state.scale+'"></label><h3>Про календар</h3><p>На основі календаря УПЦ Київського Патріархату та в пам’ять Патріарха Філарета.</p><p>Розробник: Василь Шлемко · 4.1.0</p>'+sectionDetails('Джерела та ліцензії',Object.keys(book.data.sources).map(id=>'<p>'+refLink(id)+'</p>').join('')+art.map(w=>'<p><a href="'+esc(w.source)+'">'+esc(w.title)+'</a> · '+esc(w.artist)+' · '+esc(w.license)+'</p>').join('')));}
function shareText(){const d=book.day(state.j,true);return [fd(d.civil),fd(d.old)+' ст. ст.',d.week.text,...d.events.map(e=>e.title),...d.saints.map(s=>s.title),fastText(d)].join('\n');}
const uiTranslations={'День':'Day','Місяць':'Month','Пошук':'Search','Вибране':'Saved','Пасхалія':'Paschalion','Налаштування':'Settings','Закрити':'Close','Сьогодні':'Today','‹ Назад':'‹ Previous','Далі ›':'Next ›','До вибраного':'Save','Вилучити з вибраного':'Remove from saved','Поділитися':'Share','Копіювати':'Copy','Друк':'Print','Церковний день':'Church day','Святі та ікони дня':'Saints and icons of the day','Читання дня':'Daily readings','Тропарі й кондаки':'Troparia and Kontakia','Житія святих':'Lives of the Saints','Іменини':'Name days','Цитата дня':'Quote of the day','Календарний стиль':'Calendar style','Юліанський':'Julian','Новоюліанський':'Revised Julian','Григоріанський':'Gregorian','Обидва':'Both calendars','Православна':'Orthodox','Григоріанська':'Gregorian','Оформлення':'Theme','Як у системі':'System','Світла':'Light','Темна':'Dark','Розмір тексту':'Text size','Про календар':'About the calendar','Джерела та ліцензії':'Sources and licences','Свята та пам’яті місяця':'Feasts and commemorations','Вибрані дні':'Saved days','Перехідні дати':'Movable dates','Нічого не знайдено':'No results','Показати ще':'Show more','Ім’я святого або назва':'Saint or feast name','Усі':'All','Святі та іменини':'Saints and name days','Свята':'Feasts','Ікони Богородиці':'Icons of the Theotokos','Поминальні дні':'Memorial days','Новоюліанський календар':'Revised Julian calendar','Читання для цього стилю ще не звірено.':'Readings for this style are not yet verified.'};
function localize(root){if(state.lang!=='en')return;const walker=document.createTreeWalker(root,NodeFilter.SHOW_TEXT);let node;while(node=walker.nextNode()){const value=node.nodeValue.trim();if(uiTranslations[value])node.nodeValue=node.nodeValue.replace(value,uiTranslations[value]);}root.querySelectorAll('[aria-label],[placeholder]').forEach(el=>{for(const attr of ['aria-label','placeholder']){const value=el.getAttribute(attr);if(uiTranslations[value])el.setAttribute(attr,uiTranslations[value]);}});}
function localizeHeader(){const en=state.lang==='en';months=en?['January','February','March','April','May','June','July','August','September','October','November','December']:['січня','лютого','березня','квітня','травня','червня','липня','серпня','вересня','жовтня','листопада','грудня'];monthTitles=en?months:['Січень','Лютий','Березень','Квітень','Травень','Червень','Липень','Серпень','Вересень','Жовтень','Листопад','Грудень'];weekdays=en?['Monday','Tuesday','Wednesday','Thursday','Friday','Saturday','Sunday']:['Понеділок','Вівторок','Середа','Четвер','П’ятниця','Субота','Неділя'];document.documentElement.lang=state.lang;document.title=en?'Orthodox Church Calendar':'Церковний календар';const brand=document.querySelector('.brand');brand.lastChild.nodeValue=en?'Orthodox Church Calendar':'Церковний календар';document.querySelector('#language').textContent=en?'EN':'UA';document.querySelector('#settings').textContent=en?'Settings':'Налаштування';document.querySelector('#settings').setAttribute('aria-label',en?'Settings':'Налаштування');document.querySelectorAll('.tabs a').forEach((a,i)=>a.textContent=(en?['Day','Month','Search','Saved','Paschalion']:['День','Місяць','Пошук','Вибране','Пасхалія'])[i]);const close=panel.querySelector('form button');close.textContent=en?'Close':'Закрити';close.setAttribute('aria-label',close.textContent);}
document.querySelector('#language').addEventListener('click',()=>{state.lang=state.lang==='uk'?'en':'uk';put('lang',state.lang);render();});
document.querySelector('#settings').addEventListener('click',()=>{if(ready)settings()});
document.addEventListener('click',async e=>{
    const b=e.target.closest('button');if(!b||!ready)return;
    if(b.dataset.j){select(+b.dataset.j);return;}
    if(b.dataset.art){const w=art.find(a=>a.id===b.dataset.art);showDialog('<h2>'+esc(w.title)+'</h2><img class="readerimg" src="art/'+esc(w.id)+'.webp" alt="'+esc(w.title)+'"><p>'+esc(w.artist)+' · '+esc(w.license)+'</p>');return;}
    if(b.dataset.reading){try{await openReading(b.dataset.reading)}catch{showDialog('<p>Не вдалося завантажити текст читання.</p>')}return;}
    switch(b.dataset.action){
        case 'prev': select(state.j-1);break;case 'next':select(state.j+1);break;case 'today':select(today());break;
        case 'm-prev': case 'm-next': {let [y,m]=book.parts(state.anchor,false);m+=b.dataset.action==='m-next'?1:-1;if(m>12){m=1;y++;}if(m<1){m=12;y--;}if(y>=1583&&y<=9999){state.anchor=book.jdn(y,m,1,false);render();}break;}
        case 'pin':{const d=book.parts(state.j,true),k=d[1]+'-'+d[2];state.saved=state.saved.includes(k)?state.saved.filter(t=>t!==k):state.saved.concat(k);put('saved',state.saved);render();break;}
        case 'more':state.limit+=50;document.querySelector('#results').innerHTML=searchResults();break;
        case 'print':window.print();break;
        case 'share':case 'copy':{const msg=shareText();try{if(b.dataset.action==='share'&&navigator.share)await navigator.share({text:msg,url:location.href});else{await navigator.clipboard.writeText(msg);b.textContent='Скопійовано';}}catch(err){if(err.name!=='AbortError')showDialog('<p class="verses">'+esc(msg)+'</p>');}break;}
    }
});
document.addEventListener('input',e=>{if(e.target.id==='query'){state.q=e.target.value;state.limit=50;document.querySelector('#results').innerHTML=searchResults();}if(e.target.id==='scale'){state.scale=+e.target.value;put('scale',state.scale);theme();}});
document.addEventListener('change',e=>{const v=e.target.value;switch(e.target.id){case 'date':{const [y,m,d]=v.split('-').map(Number);if(y&&m&&d)select(book.jdn(y,m,d,false));break;}case 'filter':state.filter=v;state.limit=50;document.querySelector('#results').innerHTML=searchResults();break;case 'year':state.year=+v;render();break;case 'style':case 'paschalion':state[e.target.id]=v;put(e.target.id,v);book.configure(state.style==='both'?'julian':state.style,state.paschalion,state.lang);render();break;case 'theme':state.theme=v;put('theme',v);theme();break;}});
window.addEventListener('hashchange',()=>{route();window.scrollTo(0,0)});
async function boot(){
    try{const rows=await Promise.all(assets.map(name=>json('edition/'+name+'.json')));assets.forEach((n,i)=>book.install(n,rows[i]));book.data.bibleIndex=await json('edition/bible/index.json');book.data.englishIndex=await json('edition/english-books/index.json');art=await json('art/credits.json');ready=true;route();
        if('serviceWorker' in navigator){navigator.serviceWorker.register('./sw.js',{updateViaCache:'none'}).catch(()=>{});}
    }catch{main.innerHTML='<p role="alert">Не вдалося відкрити календар. Перевірте з’єднання та оновіть сторінку.</p>';}
}
boot();
