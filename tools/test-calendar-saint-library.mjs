import assert from 'node:assert/strict';
import {existsSync,readFileSync} from 'node:fs';
import {join} from 'node:path';
import {fileURLToPath} from 'node:url';
import {gJdn,styleDate,MIN_JDN,MAX_JDN} from '../docs/calendar-core.mjs';
import {eventTarget,fixedTarget,saintIndex,lifePeriod,profileArtId,linkDay,dayLifeTarget} from '../docs/saint-library.mjs';

const data=JSON.parse(readFileSync(new URL('../app/src/main/assets/saints-starter.json',import.meta.url),'utf8'));
assert.ok(data.length>=66);
const links=JSON.parse(readFileSync(new URL('../app/src/main/assets/saint-links.json',import.meta.url),'utf8'));
// All transferred February 29 commemorations retain their own article links
// in common church years, in both languages and all supported styles.
for(const style of ['julian','revised','gregorian']){
  for(const [name,id] of Object.entries(links['02-29'])){
    assert.deepEqual(dayLifeTarget(links,[2027,2,28],name,style),id);
    assert.deepEqual(dayLifeTarget(links,[2028,2,29],name,style),id);
    assert.deepEqual(dayLifeTarget(links,[2028,2,28],name,style),links['02-28']?.[name]);
    assert.equal(dayLifeTarget(links,[2027,3,1],name,style),links['03-01']?.[name]??links['*']?.[name]);
  }
  for(const [name,id] of Object.entries(links['02-28']))assert.deepEqual(dayLifeTarget(links,[2027,2,28],name,style),id);
}
const transferTest={'02-28':{same:'direct'},'02-29':{same:'duplicate',x:'transferred'},'*':{x:'global',moving:'movable'}};
assert.equal(dayLifeTarget(transferTest,[1900,2,28],'x','julian'),undefined);
assert.equal(dayLifeTarget(transferTest,[1900,2,28],'x','gregorian'),'transferred');
assert.equal(dayLifeTarget(transferTest,[2800,2,28],'x','revised'),'transferred');
assert.equal(dayLifeTarget(transferTest,[2800,2,28],'x','gregorian'),undefined);
assert.equal(dayLifeTarget(transferTest,[2027,2,28],'same','julian'),'direct');
assert.equal(dayLifeTarget(transferTest,[2028,2,28],'same','julian'),'direct');
assert.equal(dayLifeTarget(transferTest,[2028,2,28],'moving','gregorian'),'movable');
assert.equal(dayLifeTarget(transferTest,[2028,2,29],'x','revised'),'transferred');
const stories=JSON.parse(readFileSync(new URL('../app/src/main/assets/saint-lives-uk.json',import.meta.url),'utf8'));
const translated=JSON.parse(readFileSync(new URL('../app/src/main/assets/saint-lives-en.json',import.meta.url),'utf8'));
assert.deepEqual(Object.keys(translated).sort(),Object.keys(stories).sort());
for(const [id,article] of Object.entries(translated)){
  assert.equal(article.length,stories[id].length,id);
  assert(article.every(line=>line.trim()&&!/[А-Яа-яІіЇїЄєҐґ]|<|https?:/u.test(line)),id);
}
const editions=JSON.parse(readFileSync(new URL('../app/src/main/assets/saint-editions.json',import.meta.url),'utf8'));
const targets=new Set(), shelf=new Set();
const {targets:aliasesFor,combine,validate}=await import('../docs/life-copy.mjs');
const aliases=aliasesFor(links,editions);
assert.equal(aliases.size,1667);
const copy={[editions['@basil']]:['Василій','Житіє святителя']};
const restored=Object.create(null);
combine(restored,validate(copy,aliases),aliases);
assert.equal(restored['@basil'][0],'Василій');
for(const bad of [null,{},[],{'bad':['A','B']},{[editions['@basil']]:['A','<script>']}])assert.throws(()=>validate(bad,aliases));
for(const [id,entry] of Object.entries(stories)){
  assert(entry.length>=3&&entry.every(line=>typeof line==='string'&&line.trim()&&!/<|https?:|редагувати|ще в розробці/i.test(line)),id);
  assert.equal(new Set(entry).size,entry.length,id);
}
const linked=new Set();
for(let i=0;i<366;i++){
  const date=new Date(Date.UTC(2024,0,1+i)).toISOString().slice(5,10);
  for(const re of [/[А-ЯІЄЇ]/i,/[a-z]{3}/i])assert(Object.keys(links[date]).some(label=>re.test(label)),date);
}
for(const [day,entries] of Object.entries(links))for(const [label,value] of Object.entries(entries)){
  let last=-1;
  for(const [start,id] of Array.isArray(value)?value:[[0,value]]){
    assert(start>last&&start<label.length&&(last!==-1||start===0),day+' '+label);
    last=start;
    const slug=editions[id]??id;
    targets.add(id);
    assert(stories[id]||slug,id);
    if(slug){
      assert.match(slug,/^[a-z0-9_-]+(?:\/[a-z0-9_-]+)*$/);
      assert(slug.length<=210);
      shelf.add(slug);
    }
    if(id.startsWith('@')){
      const item=data.find(s=>s.key===id.slice(1));
      const synaxis=day==='08-28'&&Array.isArray(value)&&['@theodosius_caves','@amphilochius_volhynia'].includes(id);
      assert(item&&(item.dates.includes(day)||synaxis||
        (day==='*'&&['@gregory_palamas','@john_climacus','@mary_egypt','@thomas_apostle'].includes(id))),day+' '+id);
      linked.add(item.key);
    }else if(id.startsWith('https://')){
      assert(['parafia.org.ua','bogoslov.kharkov.ua','www.oca.org','www.keuapc.org'].includes(new URL(id).hostname));
    }else assert.match(id,/^[a-z0-9_-]+(?:\/[a-z0-9_-]+)*$/);
  }
}
// Some long lists are split into two printed lines. The Far Caves
// English combined legacy label remains a lookup alias, not a second
// displayed list; the two presentation segments preserve that sequence.
for(const [day,people] of [['01-04',72],['08-28',52],['08-30',13]]){
  const sequence=latin=>{
    const rows=Object.entries(links[day]).filter(([text,value])=>Array.isArray(value)&&/^[A-Z]/.test(text)===latin);
    const flatten=items=>items.flatMap(([,parts])=>parts.map(([,key])=>key));
    if(day==='08-28'&&latin){
      const legacy=rows.filter(([,parts])=>parts.length===people+1);
      const segments=rows.filter(([,parts])=>parts.length<people+1);
      assert.equal(legacy.length,1);
      assert.equal(segments.length,2);
      assert.deepEqual(flatten(segments),flatten(legacy),day+' legacy alias');
      return flatten(segments);
    }
    return flatten(rows);
  };
  assert.equal(sequence(false).length,people+1);
  assert.deepEqual(sequence(true),sequence(false),day);
}
const builtIn=new Set([...Object.keys(stories),...data.map(s=>'@'+s.key)]);
assert.equal(builtIn.size,101);
for(const key of ['01-01','01-08','12-06','12-26']){
 for(const value of Object.values(links[key])){
  for(const [,id] of Array.isArray(value)?value:[[0,value]])assert(builtIn.has(id),key+' '+id);
 }
}
assert.equal(targets.size,1691);
assert.equal(shelf.size,1667);
assert(Object.keys(stories).every(id=>targets.has(id)));
assert(Object.keys(editions).every(id=>targets.has(id)));
assert.equal(linked.size,data.length);
assert.equal(new Set(Object.values(links['12-26'])).size,4);
for(const [title,parts] of Object.entries(links['06-30'])){
  if(!Array.isArray(parts))continue;
  assert.equal(parts.length,13,title);
  assert.equal(new Set(parts.slice(1).map(([,id])=>id)).size,12);
  for(const [offset,id] of parts.slice(1))assert(id.startsWith('@')&&title[offset].trim());
}
for(const parts of Object.values(links['10-25']).filter(Array.isArray)){
  assert(parts[0][1].includes('dyiakon'));
  assert(parts[1][1].includes('zatvornyk'));
}
assert.equal(new Set(data.map(s=>s.key)).size,data.length);
const artDir=process.env.ART_DIR||fileURLToPath(new URL('../app/src/main/assets/art/',import.meta.url));
// Explicitly reviewed individual depictions. Exclude shared scenes and namesakes.
const matches=Object.fromEntries([
  'basil','gregory_theologian','chrysostom','theodosius_caves','agapitus_kyiv_caves',
  'anthony_kyiv_caves_svensk','olga','nestor_chronicler','gregory_nyssa','leo_great',
  'gregory_dialogist','cyril_jerusalem','gregory_palamas','anthony_great',
  'maximus_confessor','john_climacus','mary_egypt','andrew','james_zebedee','john_theologian','jude_apostle','luke_evangelist',
  'mark_evangelist','matthew_evangelist','thomas_apostle','job_pochaiv','theodosius_chernihiv'
].map(key=>[key,key]));
matches.damian_healer_caves='damian_kyiv_caves';
matches.sava_sanctified='sabbas_sanctified';
const packaged=existsSync(join(artDir,'credits.json'));
if(process.env.CI||process.env.ART_DIR)assert.ok(packaged,'Expected the packaged artwork catalogue');
if(!packaged)console.warn('Local catalogue unavailable. Set ART_DIR to verify the packaged images.');
const credits=packaged?JSON.parse(readFileSync(join(artDir,'credits.json'),'utf8')):
  Object.values(matches).map(id=>({id}));
assert.deepEqual(Object.fromEntries(data.filter(s=>s.artId).map(s=>[s.key,s.artId])),matches);
assert.equal(profileArtId({key:'basil'},credits),null);
assert.equal(profileArtId({artId:'basil'},undefined),null);
assert.equal(profileArtId({artId:'../basil'},[{id:'../basil'}]),null);
for(const saint of data){
  assert.equal(profileArtId(saint,credits),matches[saint.key]??null);
  assert.equal(profileArtId(saint,[]),null);
  if(saint.artId&&packaged){
    const found=credits.filter(w=>w.id===saint.artId);
    assert.equal(found.length,1);
    assert.ok(found[0].title && found[0].source.startsWith('https://'));
    assert.doesNotMatch(JSON.stringify(found[0]),/KP-215|КП-215/i);
    assert.equal(readFileSync(join(artDir,saint.artId+'.webp')).toString('ascii',8,12),'WEBP');
  }
  assert.match(saint.key,/^[a-z0-9_]+$/);
  assert.ok(saint.years && saint.dates.length && saint.sources.length);
  const categories={hierarch:'Святитель',venerable:'Преподобн',equal_apostles:'Рівноапостольн',apostle:'Апостол',hieromartyr:'Священномученик'};
  assert.ok(saint.uk.name.startsWith(categories[saint.category]));
  const years=saint.years.match(/\d+/g)?.map(Number);
  if(years)assert.deepEqual(saint.lifeYears,[years.length>1?years[0]:null,years.at(-1)]);
  else{
    assert.deepEqual(saint.lifeYears,[null,null]);
    assert.match(saint.yearsEn,/centur/);
  }
  for(const field of ['name','life','works'])for(const lang of ['uk','en'])assert.ok(saint[lang][field].trim());
  for(const src of saint.sources){
    const url=new URL(src.url);
    assert.ok(src.title.trim() && url.protocol==='https:' && !url.port && !url.username && !url.password);
  }
  for(const entry of saint.history||[]){
    assert.ok(entry.uk && entry.en && eventTarget(entry)!==null);
    assert.deepEqual(styleDate(eventTarget(entry),entry.calendar),entry.date.split('-').map(Number));
  }
  for(const key of saint.dates)for(const style of ['julian','gregorian','revised']){
    const j=fixedTarget(2028,key,style);
    for(const lang of ['uk','en'])assert.ok(j!==null && saintIndex(data,{j,style,lang}).fixed.includes(saint));
  }
}
const day=(m,d,style='julian',q='')=>saintIndex(data,{j:gJdn(2027,m,d),style,lang:'en'},q);
const keys=items=>items.map(s=>s.key).sort();
const filter=(category,period='',query='')=>keys(saintIndex(data,{j:gJdn(2027,1,1),style:'julian',lang:'uk'},query,{category,period}).saints);
assert.equal(filter('venerable').length,32);
assert.equal(filter('hierarch').length,15);
assert.equal(filter('equal_apostles').length,3);
assert.equal(filter('apostle').length,15);
assert.deepEqual(filter('apostle','44'),['james_zebedee']);
assert.equal(filter('apostle','45').length,0);
const twelve=keys(day(6,30,'revised').fixed.filter(s=>s.category==='apostle'));
assert.equal(twelve.length,12);
assert(twelve.includes('matthias_apostle') && twelve.includes('jude_apostle') && !twelve.includes('paul_apostle'));
assert.deepEqual(keys(day(6,29,'revised').fixed.filter(s=>s.category==='apostle')),['paul_apostle','peter_apostle']);
assert.deepEqual(filter('hierarch','360'),['ambrose_milan','athanasius_alexandria','basil','chrysostom','cyril_jerusalem','gregory_nyssa','gregory_theologian']);
assert.deepEqual(filter('venerable','350 – 380'),['anthony_great','ephrem_syrian','macrina_younger']);
assert.deepEqual(filter('hierarch','1600-1640','Peter'),['petro_mohyla']);
assert.deepEqual(filter('equal_apostles','960'),['olga','volodymyr']);
assert.deepEqual(filter('venerable','1094','Agapitus'),[]);
assert.deepEqual(filter('venerable','1095','Agapitus'),['agapitus_kyiv_caves']);
assert.deepEqual(filter('hierarch','438'),['cyril_alexandria']);
for(const bad of ['0','200-100','10000','330-','-12','2027.5'])assert.equal(lifePeriod(bad),null);
assert.deepEqual(keys(day(1,14).fixed),['basil','petro_mohyla']);
assert.deepEqual(keys(day(1,1,'revised').fixed),['basil','petro_mohyla']);
assert.deepEqual(keys(day(1,30,'gregorian').fixed),['basil','chrysostom','gregory_theologian']);
assert.deepEqual(keys(day(1,1,'revised','могила Peter').saints),['petro_mohyla']);
assert.deepEqual(keys(day(1,1,'julian',"СЛОВ'ЯНСЬКИЙ Кирило").saints),['cyril_slavs']);
assert.ok(day(9,27,'gregorian').anniversaries.some(r=>r.event.date==='0407-09-14'));
assert.equal(day(9,14,'gregorian').anniversaries.length,0);
for(const query of ['438','мощі Золотоустий','Chrysostom relics']){
  const events=day(1,1,'julian',query).events;
  assert.deepEqual(events.map(r=>r.event.date),['0438-01-27']);
}
assert.equal(day(1,1,'julian','Chrysostom').events.length,2);
assert.equal(saintIndex(data,{j:fixedTarget(406,'09-14','julian'),style:'julian',lang:'uk'}).anniversaries.length,0);
assert.equal(fixedTarget(2027,'02-29','revised'),null);
assert.equal(fixedTarget(2027,'01-30','other'),null);
assert.equal(eventTarget({date:'1024-02-30',calendar:'julian'}),null);
for(const j of [MIN_JDN,MAX_JDN])for(const style of ['julian','revised','gregorian']){
  const {church}=saintIndex(data,{j,style,lang:'uk'});
  for(const date of ['01-01','12-31']){
    const target=fixedTarget(church[0],date,style);
    assert.ok(target===null || target>=MIN_JDN && target<=MAX_JDN);
  }
}
console.log('Synaxarion verified across three calendar styles and both languages.');
// A shared first name must not merge two different people or their dates.
assert.deepEqual(keys(day(1,1,'julian','Амфілохій').saints),['amphilochius_pochaiv','amphilochius_volhynia']);
assert.deepEqual(keys(day(5,12,'julian','Amphilochius').fixed),['amphilochius_pochaiv']);
assert.deepEqual(keys(day(10,23,'julian','Amphilochius').fixed),['amphilochius_volhynia']);
assert.deepEqual(day(5,12,'revised','Amphilochius').anniversaries.map(e=>e.event.date),['2002-05-12']);
assert.deepEqual(day(2,18,'revised','Theodosius').anniversaries.map(e=>e.event.date),['1696-02-05']);
const milestones=JSON.parse(readFileSync(new URL('../app/src/main/assets/church-history.json',import.meta.url),'utf8'));
for(const style of ['julian','revised','gregorian'])for(const lang of ['uk','en']){
 const index=(j,q='')=>saintIndex(data,{j,style,lang,milestones},q);
 const j=gJdn(2027,10,20);
 assert.equal(index(j,'1995').events.length,2);
 assert(index(j).anniversaries.some(e=>e.event.date==='1995-10-20'&&e.saint===null));
 assert(!index(gJdn(1920,10,20)).anniversaries.some(e=>e.event.date==='1995-10-20'));
 for(const event of milestones){
    assert(event.uk&&event.en&&event.source.url.startsWith('https://'));
    const target=eventTarget(event);
    assert(target&&index(target).anniversaries.some(e=>e.event===event));
 }
}

// Compare the shortcut on the main screen with the actual library contents.
// Exercise both sides of New Year and a leap year without fetching outside data.
const previousFetch=globalThis.fetch;
try{
  globalThis.fetch=async url=>{
    const file=url.pathname.split('/').pop();
    if(!['saints-starter.json','church-history.json'].includes(file))throw Error(file);
    return {ok:true,json:async()=>file==='saints-starter.json'?data:milestones};
  };
  let checked=0;
  for(const style of ['julian','revised','gregorian'])for(const lang of ['uk','en']){
    const tr=(uk,en)=>lang==='uk'?uk:en;
    for(let j=gJdn(2026,1,1);j<gJdn(2031,1,1);j++){
      const root={isConnected:true,parentElement:{hidden:true},innerHTML:''};
      await linkDay(root,{j,style,lang},tr,String,date=>date.join('-'));
      const {fixed,anniversaries}=saintIndex(data,{j,style,lang,milestones});
      const expected=anniversaries.length?tr('Цього дня в історії Церкви','On this day in Church history'):'';
      const dayId=[j,style,lang].join(' ');
      assert.equal(root.innerHTML.includes('data-action="synaxarion"'),!!expected,dayId);
      if(expected){
        assert(root.innerHTML.includes(expected),dayId);
        assert(root.innerHTML.includes(styleDate(j,'gregorian').join('-')),dayId);
        assert.equal(root.parentElement.hidden,false,dayId);
      }
      checked++;
    }
  }
  console.log(checked+' dated links and omissions verified');
}finally{
  globalThis.fetch=previousFetch;
}

const {pairedCopy}=await import('../docs/life-copy.mjs');
const one=new Map([['test',new Set(['id'])]]);
const uk={test:['Святий','Житіє']},en={test:['Saint','Life']};
for(const bad of [{uk,en:uk},{uk,en:{test:['Saint','Житіє']}},{uk,en:{test:['Saint','One','Two']}},{uk,en:{}}]){
 await assert.rejects(pairedCopy(one,bad),/pair|copy/);
}
const updated={id:['Previous longer heading','Previous longer body']};
combine(updated,en,one);
assert.deepEqual(updated.id,en.test);

// The full liturgical print edition reads exact date targets, never short
// profiles or fuzzy name matches. Two equal titles can be different people;
// two distinct keys may be the exact same complete bilingual article.
const {printLivesData}=await import('../docs/life-copy.mjs');
const printLinks={
 '02-28':{Feast:'festal','Saint A / Saint B':[[0,'a'],[10,'b']],Alias:'alias',Twin:'twin'},
 '02-29':{Extra:'extra'},
 '03-01':{Twin:'twin',Other:'other'},
 '*':{Moving:'a'}
};
const printEditions={festal:'',a:'a',alias:'a',b:'b',twin:'twin',extra:'extra',other:'other'};
const printPair={uk:{a:['Святий','Перший абзац','Другий абзац'],b:['Святий','Інша особа'],twin:['Святий','Перший абзац','Другий абзац'],extra:['Пам’ять','Перенесено'],other:['Інший','Текст']},
 en:{a:['Saint','First paragraph','Second paragraph'],b:['Saint','A different person'],twin:['Saint','First paragraph','Second paragraph'],extra:['Memory','Transferred'],other:['Another','Text']}};
const printBuiltins={uk:{festal:['Свято','Повне джерельне житіє']},en:{festal:['Feast','Full reviewed life']}};
const printRecords=[{j:1,old:[2027,2,28],moving:'Moving',feast:'Feast',saints:['Alias','Saint A / Saint B','Twin','Extra','rubric without a life']},{j:2,old:[2027,3,1],saints:['Twin','Other']}];
const printFixture={links:printLinks,editions:printEditions,copy:printPair,builtins:printBuiltins,records:printRecords,style:'julian',lang:'uk',target:dayLifeTarget};
const result=printLivesData(printFixture);
assert.deepEqual(result.days[1],['a','festal','b','extra']);
assert.deepEqual(result.days[2],['a','other']);
assert.equal(result.total,6);
assert.equal(Object.keys(result.articles).length,5);
assert.deepEqual(result.articles.a,printPair.uk.a);
assert.deepEqual(result.articles.b,printPair.uk.b);
assert.deepEqual(result.articles.festal,printBuiltins.uk.festal);
assert.deepEqual(printLivesData({...printFixture,lang:'en'}).articles.a,printPair.en.a);
const failPrint=patch=>assert.throws(()=>printLivesData({...printFixture,...patch}));
failPrint({copy:{uk:printPair.uk,en:{...printPair.en,twin:['Saint','Missing paragraph']}}});
const missing=structuredClone(printPair);delete missing.en.extra;failPrint({copy:missing});
failPrint({builtins:{uk:printBuiltins.uk,en:{}}});
failPrint({records:[printRecords[0],printRecords[0]]});
failPrint({records:[{j:3,old:[2027,3,2],saints:['rubric only']}]});
failPrint({target:()=>[[1,'a']]});
failPrint({target:()=>[[0,'not-linked']]});
// Chronology and paired corrections are mandatory for the actual print
// worker. A metadata-bearing caller also rejects missing periods or malformed
// corrections, even if the damaged identity falls outside the selected month.
const printPeriods=Object.fromEntries(['a','b','twin','extra','other','festal'].map(id=>[id,['IV століття','4th century','century']]));
const printErrata={b:{uk:['Інший святий','Виправлений текст'],en:['Different saint','Corrected text']}};
const withMetadata={...printFixture,periods:printPeriods,errata:printErrata};
assert.deepEqual(printLivesData(withMetadata).articles.b,['Інший святий · IV століття','Виправлений текст']);
assert.deepEqual(printLivesData({...withMetadata,lang:'en'}).articles.b,['Different saint · 4th century','Corrected text']);
const failMetadata=patch=>assert.throws(()=>printLivesData({...withMetadata,...patch}));
failMetadata({periods:null});failMetadata({errata:null});
const missingPeriod={...printPeriods};delete missingPeriod.b;failMetadata({periods:missingPeriod});
failMetadata({periods:{...printPeriods,b:['','4th century','century']}});
failMetadata({periods:{...printPeriods,b:['IV століття','ІV століття','century']}});
failMetadata({periods:{...printPeriods,b:['IV століття','4th century','invalid']}});
failMetadata({errata:{b:{uk:['Святий',''],en:['Saint','Life']}}});
failMetadata({errata:{b:{uk:['Святий','Житіє'],en:['Saint']}}});
failMetadata({errata:{b:{uk:['Святий','Житіє'],en:['Saint','Житіє']}}});
failMetadata({errata:{unknown:printErrata.b}});
failMetadata({requireMetadata:true,errata:{}}); // incomplete reviewed edition
failPrint({requireMetadata:true,periods:null,errata:null}); // worker cannot bypass via JSON null
const leapPrint=printLivesData({...printFixture,records:[{...printRecords[0],old:[2028,2,28]}]});
assert(!leapPrint.days[1].includes('extra'));
console.log('Exact print-lives coverage, ordering, deduplication, leap transfer and fail-closed validation verified.');
