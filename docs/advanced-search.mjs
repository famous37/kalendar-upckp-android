import {gJdn,jdnToGreg,MIN_JDN,MAX_JDN} from './calendar-core.mjs';
import {readingKeys} from './scripture-reader.mjs';

const books = new Map();
const aliases = [
  "1cor 1кор 1коринфян 1corinthians",
  "2cor 2кор 2коринфян 2corinthians",
  "1thess 1сол 1солунян 1thessalonians",
  "2thess 2сол 2солунян 2thessalonians",
  "1tim 1тим 1тимофія 1timothy",
  "2tim 2тим 2тимофія 2timothy",
  "1pet 1пет 1петра 1peter",
  "2pet 2пет 2петра 2peter",
  "1jn 1ін 1ів 1йо 1іоан 1іоана 1івана 1йоана 1john",
  "2jn 2ін 2ів 2йо 2іоан 2іоана 2івана 2йоана 2john",
  "3jn 3ін 3ів 3йо 3іоан 3іоана 3івана 3йоана 3john",
  "prov притч притчі proverbs",
  "joel іоїл йоіл йоіла",
  "zech зах захарії zechariah",
  "ezek єз єзекиїля ezekiel",
  "job іов йов іова",
  "jonah іона йона іони",
  "zeph соф софонії zephaniah",
  "jer єр єремії jeremiah",
  "gen бут буття genesis",
  "ex вих вихід exodus",
  "num чис числа numbers",
  "josh нав навина joshua",
  "judg суд судді judges",
  "1kgs 3цар 1kings",
  "2kgs 4цар 2kings",
  "isa іс ісаї isaiah",
  "mic мих михея micah",
  "bar вар варуха baruch",
  "dan дан даниїла daniel",
  "acts діян ді дії діяння",
  "rom рим римлян romans",
  "heb євр єв євреїв hebrews",
  "gal гал галатів galatians",
  "eph еф ефесян ефес ephesians",
  "phil флп фил филипян philippians",
  "col кол колосян colossians",
  "tit тит тита titus",
  "jas як якова james",
  "jude іуд юд юди іуди",
  "mt мф мт матея матфея matt matthew",
  "mk мк мр марка mark",
  "lk лк луки luke",
  "jn ін ів йо іоан іоана івана йоана john"
];
for(const row of aliases) {
  const [key,...other]=row.split(' ');
  for(const token of [key,...other]) books.set(token,key);
}

// Compare chapter and verse numbers, never substrings ("Jn 3:1" is not "Jn 3:16").
// Disjoint lections retain their gaps and the first and last chapter separately.
export function parseReference(text) {
  const clean=text.toLowerCase().replace(/[.\s’'ʼ\u0301]/g,'').replace(/[–—]/g,'-');
  const match=clean.match(/^([1-4]?[a-zа-яіїєґ]+)(.*)$/);
  const book=match && books.get(match[1]);
  if(!book)return null;
  const tail=match[2], ranges=[];
  if(!tail)return {book,ranges:[[0,999999]]};
  const chapters=tail.match(/^([1-9]\d{0,2})(?:-([1-9]\d{0,2}))?$/);
  if(chapters){
    const first=+chapters[1],last=+(chapters[2]||first);
    return last<first?null:{book,ranges:[[first*1000,last*1000+999]]};
  }
  let chapter=0;
  for(const token of tail.split(/[,;]/)){
    const m=token.match(/^(?:([1-9]\d{0,2}):)?([1-9]\d{0,2})(?:-(?:([1-9]\d{0,2}):)?([1-9]\d{0,2}))?$/);
    if(!m)return null;
    const first=+(m[1]||chapter);
    if(!first)return null;
    chapter=+(m[3]||first);
    const lo=first*1000+Number(m[2]),hi=chapter*1000+Number(m[4]||m[2]);
    if(lo>hi)return null;
    ranges.push([lo,hi]);
  }
  return {book,ranges};
}
export function containsReference(line,query) {
  if(!query || !line.includes(':')&&!/1[-–]4/.test(line))return false;
  return readingKeys(line).some(key=>{
    const ref=parseReference(key);
    return ref && ref.book===query.book && ref.ranges.some(([lo,hi])=>query.ranges.some(([a,b])=>a<=hi&&b>=lo));
  });
}

// Recognise only appointments actually emitted by LiturgicalDetails.collect.
// No implicit "ordinary" liturgy on a date with no explicit assignment.
export function appointment(s) {
  if(s==='Liturgy of the Presanctified Gifts'||s==='Літургія Передосвячених Дарів')return 3;
  if(s==='No Liturgy under the ordinary seasonal rule.'||s==='За звичайним уставом дня літургія не звершується.'||
     s.endsWith('no Liturgy on that Friday.')||s.endsWith('літургія цієї п’ятниці не звершується.'))return 4;
  if(s.startsWith('Hours and Vespers; the Presanctified Liturgy may be appointed')||
     s.startsWith('Часи та вечірня; у разі святкової служби можливе'))return 5;
  if(s.includes('Liturgy of St Basil the Great')||s.includes('літургією святителя Василія Великого')||
     s.toLowerCase().includes('літургія святителя василія великого'))return 1;
  if(s.includes('Liturgy of St John Chrysostom')||s.includes('літургії святителя Іоана Золотоустого')||
     s.toLowerCase().includes('літургія святителя іоана золотоустого'))return 2;
  return 0;
}
export function matchDetails(rows,{ref,kind,wedding,gregorian}){
  let verse='',liturgy='',allowed=false,review=gregorian,failed=false;
  for(const {text:s,kind:role} of rows){
    if(!s || role==='heading'||role==='link'||role==='subheading')continue;
    if(s==='Readings unavailable.'||s==='Читання недоступні.')failed=true;
    if(s.startsWith('For the complete order of readings')||s.startsWith('Повний порядок читань')||
       s.includes('if appointed')||s.includes('якщо призначено')||s.includes('якщо вони передбачені')||
       s==='According to the local service appointment.'||s==='За призначенням служби в парафії.')review=true;
    if(s==='Permitted by general rules; arrange with your parish.'||
       s==='За загальним правилом дозволено; узгодьте з парафією.')allowed=true;
    if(ref&&!verse&&containsReference(s,ref))verse=s;
    if(kind&&!liturgy&&appointment(s)===kind)liturgy=s;
  }
  if(failed&&(ref||kind))return {failed:true};
  if(ref&&!verse||kind&&!liturgy||wedding&&!allowed)return null;
  return {verse,liturgy,review:!!(gregorian||ref&&review)};
}

export function showAdvancedSearch({state,tr,open,esc,fd,weekday,androidDetails,rec,styleLabel,exactTitles}){
  const en=state.lang==='en',style=['julian','revised','gregorian'].indexOf(state.style);
  const [initialYear]=jdnToGreg(state.j);
  const months=[tr('Увесь рік','Entire year'),...Array.from({length:12},(_,i)=>
    new Intl.DateTimeFormat(en?'en-GB':'uk-UA',{month:'long'}).format(new Date(2024,i,15)))];
  const ranks=[tr("Усі ранґи","All ranks"),
                tr("Велике свято","Great feast"),
                tr("Бдінна служба","Vigil service"),
                tr("Полієлейна служба","Polyeleos service"),
                tr("Славословна служба","Doxology service"),
                tr("Шестерична служба","Six-stichera service")];
  const fasts=[tr("Усі дні","All days"),
                tr("Без обмежень","No restriction"),
                tr("Без м’яса","Meatless, dairy permitted"),
                tr("Дозволено рибу","Fish permitted"),
                tr("З олією","Oil permitted"),
                tr("Рибна ікра","Fish roe"),
                tr("Сухоїдіння","Dry eating"),
                tr("Варена їжа без олії","Cooked food without oil"),
                tr("Суворий піст","Strict fast")];
  const kinds=[tr('Усі дні','All days'),tr('Свт. Василія Великого','St Basil the Great'),
    tr('Свт. Іоана Золотоустого','St John Chrysostom'),tr('Передосвячених Дарів','Presanctified Gifts'),
    tr('Літургії немає','No Liturgy'),tr('Можлива літургія Передосвячених Дарів','Presanctified Liturgy possible')];
  const options=names=>names.map((n,i)=>'<option value="'+i+'">'+esc(n)+'</option>').join('');
  const hint=tr('Лише прямо зазначені служби. Можливі дні вінчання звірте зі своєю парафією.',
    'Only explicitly listed services are shown. Confirm possible wedding dates with your parish.');
  const prompt=tr('Наприклад, Ін. 3:16 або 1 Кор. 13','For example, Jn 3:16 or 1 Cor 13');
  const submit=tr('Знайти дні','Find dates');
  open(tr('Розширений пошук','Advanced search'),
    '<form id="advancedCalendar" novalidate><p class="muted">'+esc(styleLabel())+'</p>'+
    '<label>'+tr('Цивільний рік','Civil year')+'<input name="lookupYear" type="number" min="1" max="9999" required value="'+initialYear+'"></label>'+
    '<label>'+tr('Місяць','Month')+'<select name="month">'+options(months)+'</select></label>'+
    '<label>'+tr('Біблійне покликання','Scripture reference')+'<input name="bible" type="text" maxlength="96" autocomplete="off" placeholder="'+esc(prompt)+'"></label>'+
    '<label>'+tr('Літургія','Liturgy')+'<select name="kind">'+options(kinds)+'</select></label>'+
    (style===2?'':'<label>'+tr('Ранґ служби Мінеї','Menaion rank')+'<select name="rank">'+options(ranks)+'</select></label>'+
    '<label>'+tr('Ступінь посту','Fasting degree')+'<select name="fast">'+options(fasts)+'</select></label>')+
    '<label style="display:flex;align-items:center;gap:.7rem"><input name="wedding" type="checkbox" style="width:1.4rem;height:1.4rem;min-height:0;flex:none">'+
    tr('Лише можливі дні вінчання','Possible wedding dates only')+'</label>'+
    '<p class="muted">'+hint+(style===2?' '+tr('Фінська православна пасхалія: пошук охоплює лише наявні джерельні дані.',
      'Finnish Orthodox Paschalion: search covers only the available sourced data.'):'')+'</p>'+
    '<button class="paperBtn" type="submit">'+submit+'</button><p role="status"></p><div class="lookup-results"></div></form>','advanced');
  const form=document.getElementById('advancedCalendar'),f=form.elements;
  const status=form.querySelector('[role=status]'),results=form.querySelector('.lookup-results'),button=form.querySelector('button');
  let running=false,job=0;
  const reset=()=>{job++;running=false;button.textContent=submit;results.replaceChildren();status.textContent=''};
  form.oninput=reset;
  form.onsubmit=async ev=>{
    ev.preventDefault();
    if(running){reset();return}
    reset();
    const year=Number(f.lookupYear.value), m=Number(f.month.value);
    const bible=f.bible.value.trim(), ref=bible?parseReference(bible):null;
    const rank=Number(f.rank?.value||0),fast=Number(f.fast?.value||0);
    const kind=Number(f.kind.value),wedding=f.wedding.checked;
    if(!Number.isInteger(year)||year<1||year>9999){status.textContent=tr('Введіть рік від 1 до 9999.','Enter a year from 1 to 9999.');return}
    if(bible&&!ref){status.textContent=tr('Перевірте покликання. ','Check the reference. ')+prompt;return}
    if(!ref&&!kind&&!wedding&&!rank&&!fast){status.textContent=tr('Виберіть фільтр або введіть покликання.','Choose a filter or enter a reference.');return}
    const first=Math.max(MIN_JDN,gJdn(year,m||1,1));
    const end=Math.min(MAX_JDN+1,!m||m===12?gJdn(year+1,1,1):gJdn(year,m+1,1));
    const turn=job;
    const live=()=>turn===job && form.isConnected && form.closest('dialog')?.open;
    const criterion={ref,kind,wedding,gregorian:style===2};
    running=true;button.textContent=tr('Зупинити пошук','Stop search');
    let j=first,unavailable=0;
    const out=[];
    while(j<end){
      if(!live())return;
      status.textContent=tr('Перевірено днів · ','Dates checked · ')+(j-first)+' / '+(end-first);
      await new Promise(resolve=>setTimeout(resolve,0));
      if(!live())return;
      const started=performance.now();
      do {
        try{
          const dayDetails=JSON.parse(androidDetails(j,style,state.lang));
          const info=(rank&&dayDetails.rank!==rank||fast&&dayDetails.fast!==fast)?null:matchDetails(dayDetails.rows,criterion);
          if(info?.failed)unavailable++;
          else if(info){
            const day=rec(j);
            const caption=info.verse||info.liturgy||exactTitles(day).join(' · ')||weekday(j);
            let when=weekday(j)+' · '+fd(day.civil);
            if(day.old.join()!==day.civil.join())when+=' · '+fd(day.old);
            out.push('<button type="button" class="result" data-j="'+j+'"><span class="name">'+esc(when)+
              (caption===weekday(j)?'':'<small>'+esc(caption)+'</small>')+
              (info.review?'<small>'+tr('Звірте з парафіяльним календарем','Check the parish calendar')+'</small>':'')+
              '</span></button>');
          }
        }catch{unavailable++}
        j++;
      }while(j<end&&performance.now()-started<8);
    }
    if(!live())return;
    status.textContent=(out.length?tr('Знайдено днів · ','Days found · ')+out.length:
      tr('У вибраному періоді немає підтверджених збігів.','No confirmed matches for this period.'))+
      (unavailable?tr(' Не вдалося перевірити днів · ',' Unavailable days · ')+unavailable:'');
    results.innerHTML=out.join('');
    running=false;button.textContent=submit;
    status.scrollIntoView({block:'nearest'});
  };
}
