/** Reproducible stage400 audit. Usage: node audit-calendar-window.mjs /path/to/docs FIRST_YEAR LAST_YEAR
 * This audit covers full civil years in the 13-day-offset era (1901–2099).
 * Requires exact source-built TeaVM and its data, not static date snapshots.
 * Orthodox published date anchors: https://dioceseorthodoxe.ch/xrhsima/pascha-21oy-aiona/
 * OCA: https://www.oca.org/fs/paschal-cycle, https://www.oca.org/fs/icons-of-twelve-great-feasts
 * Calendar arithmetic independently uses ECMAScript UTC and Explanatory Supplement
 * §15.11.5 algorithms 9 and 10; published anchors are checked separately.
 */
import {readFileSync} from 'node:fs';
import {resolve} from 'node:path';
import {pathToFileURL} from 'node:url';
const [docsArg,startArg='2027',lastArg='2040']=process.argv.slice(2);
const startYear=Number(startArg),lastYear=Number(lastArg);
if(!docsArg||!Number.isInteger(startYear)||!Number.isInteger(lastYear)||startYear<1901||lastYear>2099||lastYear<startYear)throw new Error('Usage: node audit-calendar-window.mjs /path/to/generated/docs FIRST_YEAR LAST_YEAR (1901–2099)');
const docs=resolve(docsArg);
const engine=await import(pathToFileURL(docs+'/android-engine.mjs'));
const core=await import(pathToFileURL(docs+'/calendar-core.mjs'));
engine.initialize(...['calendar','calendar_en_2027','lectionary_cycle'].map(n=>readFileSync(docs+'/data/'+n+'.json','utf8')));
const dayMs=86400000,epoch=2440588;
const jd=(y,m,d)=>Date.UTC(y,m-1,d)/dayMs+epoch;
const native=j=>{let t=new Date((j-epoch)*dayMs);return [t.getUTCFullYear(),t.getUTCMonth()+1,t.getUTCDate()]};
const wday=j=>(new Date((j-epoch)*dayMs).getUTCDay()+6)%7;
const F=Math.floor,mod=(x,y)=>((x%y)+y)%y;
const names=['julian','revised','gregorian'],langs=['uk','en'];
const offset=s=>s===0?13:0;
const local=(y,m,d,s)=>jd(y,m,d)+offset(s);
const leap=y=>new Date(Date.UTC(y,2,0)).getUTCDate()===29;
function eastern(y){const spring=22+mod(225-11*(y%19),30),t=spring+mod(56+6*y-F(y/4)-spring,7);return jd(y,3+F(t/32),1+mod(t-1,31))+13}
function western(y){const c=F(y/100),solar=c-F(c/4),golden=y%19,z=mod(15+19*golden+solar-F((c-F((c-17)/25))/3),30),epact=z-F((golden+11*z)/319),t=22+epact+mod(140004-y-F(y/4)+solar-epact,7);return jd(y,3+F(t/32),1+mod(t-1,31))}
const pascha=(y,s)=>s===2?western(y):eastern(y);
const publishedE=['05-02','04-16','04-08','04-28','04-13','05-02','04-24','04-09','04-29','04-20','04-05','04-25','04-17','05-06'];
// Gregorian computus cross-check against USNO: https://aa.usno.navy.mil/data/christian_observances
const publishedW=['03-28','04-16','04-01','04-21','04-13','03-28','04-17','04-09','03-25','04-13','04-05','04-25','04-10','04-01'];
const counters={},fails=[],failTally={};
function check(ok,k,detail){counters[k]=(counters[k]||0)+1;if(!ok){failTally[k]=(failTally[k]||0)+1;if(failTally[k]<=12)fails.push([k,detail])}}
const eq=(a,b)=>JSON.stringify(a)===JSON.stringify(b);
const norm=s=>String(s||'').toLocaleLowerCase().replaceAll('’',"'").replace(/\s+/g,' ').trim();
const equal=(a,b)=>norm(a)===norm(b);
const has=(a,b)=>norm(a).includes(norm(b));
const mov=new Map([
[-77,['Неділя про Закхея','Sunday of Zacchaeus']],[-70,['Неділя про митаря і фарисея','Sunday of the Publican and the Pharisee']],
[-63,['Неділя про блудного сина','Sunday of the Prodigal Son']],[-56,['Неділя м’ясопусна','Sunday of the Last Judgement']],
[-49,['Неділя сиропусна · Прощена неділя','Forgiveness Sunday']],[-57,['Вселенська м’ясопусна поминальна субота','Universal Memorial Saturday of Meatfare']],
[-50,['Собор усіх преподобних отців','Synaxis of All Venerable Fathers']],[-43,['Пам’ять великомученика Феодора Тирона','Great Martyr Theodore the Recruit']],
[-42,['Торжество Православ’я','Triumph of Orthodoxy']],[-36,['Поминальна субота другого тижня','Memorial Saturday of the Second Week']],
[-35,['Святителя Григорія Палами','St Gregory Palamas']],[-29,['Поминальна субота третього тижня','Memorial Saturday of the Third Week']],
[-28,['Хрестопоклонна неділя','Sunday of the Veneration of the Cross']],[-22,['Поминальна субота четвертого тижня','Memorial Saturday of the Fourth Week']],
[-21,['Преподобного Іоана Ліствичника','Venerable John Climacus']],[-17,['Стояння преподобної Марії Єгипетської','Standing of St Mary of Egypt']],
[-15,['Похвала Пресвятої Богородиці','Praise of the Most Holy Theotokos']],[-14,['Преподобної Марії Єгипетської','Venerable Mary of Egypt']],
[-8,['Лазарева субота','Lazarus Saturday']],[-7,['Вхід Господній у Єрусалим · Вербна неділя','Entry of the Lord into Jerusalem · Palm Sunday']],
[-6,['Великий понеділок','Great and Holy Monday']],[-5,['Великий вівторок','Great and Holy Tuesday']],[-4,['Велика середа','Great and Holy Wednesday']],
[-3,['Великий четвер','Great and Holy Thursday']],[-2,['Велика п’ятниця','Great and Holy Friday']],[-1,['Велика субота','Great and Holy Saturday']],
[0,['Світле Христове Воскресіння · Пасха','Bright Resurrection of Christ · Pascha']],
[7,['Антипасха · Фомина неділя','Antipascha · Thomas Sunday']],[9,['Радониця','Radonitsa']],[14,['Неділя святих жінок-мироносиць','Sunday of the Holy Myrrh-bearing Women']],
[21,['Неділя про розслабленого','Sunday of the Paralytic']],[24,['Переполовення П’ятидесятниці','Mid-Pentecost']],[28,['Неділя про самарянку','Sunday of the Samaritan Woman']],
[31,['Віддання Переполовення П’ятидесятниці','Leavetaking of Mid-Pentecost']],[35,['Неділя про сліпого','Sunday of the Blind Man']],
[38,['Віддання Пасхи','Leavetaking of Pascha']],[39,['Вознесіння Господнє','Ascension of Our Lord']],
[42,['Неділя святих отців Першого Вселенського Собору','Sunday of the Holy Fathers of the First Ecumenical Council']],
[47,['Віддання свята Вознесіння Господнього','Leavetaking of Ascension']],[48,['Троїцька поминальна субота','Trinity Memorial Saturday']],
[49,['День Святої Тройці · П’ятидесятниця','Holy Trinity · Pentecost']],[50,['День Святого Духа','Day of the Holy Spirit']],
[55,['Віддання П’ятидесятниці','Leavetaking of Pentecost']],[56,['Неділя всіх святих','Sunday of All Saints']],[63,['Неділя всіх святих землі Української','Sunday of All Saints of Ukraine']]
]);for(let n=1;n<=6;n++)mov.set(n,['Світлий тиждень','Bright Week']);
const fixed=new Map([
[101,['Обрізання','Circumcision']],[105,['Навечір’я Богоявлення','Eve of Theophany']],[106,['Богоявлення','Theophany']],
[202,['Стрітення','Meeting of']],[325,['Благовіщення','Annunciation']],[624,['Різдво чесного славного Пророка, Предтечі','Nativity of the honourable and glorious Prophet, Forerunner']],
[629,['Петра і Павла','Peter and Paul']],[806,['Преображення','Transfiguration']],[815,['Успіння','Dormition']],
[829,['Усікновення','Beheading']],[901,['Початок індикту','Beginning of the Indiction']],[908,['Різдво Пресвятої','Nativity of the Most Holy Theotokos']],
[914,['Воздвиження','Exaltation']],[1001,['Покрова','Protection']],[1121,['Введення','Entry of']],
[1224,['Навечір’я Різдва','Eve of the Nativity']],[1225,['Різдво Господа','Nativity of']],[1226,['Собор Пресвятої','Synaxis of']]
]);
const greatFixed=new Set([101,106,202,325,624,629,806,815,829,908,914,1001,1121,1225]),greatMov=new Set([-7,0,39,49]);
const basicFast=[
['Страсний тиждень','Holy Week'],['Великий піст','Great Lent'],['Успенський піст','Dormition Fast'],['Різдвяний піст','Nativity Fast'],
['Петрів піст','Apostles’ Fast'],['Одноденний піст','One-day fast'],['Святки · суцільний період','Fast-free period'],['Суцільний тиждень','Fast-free period'],
['Сирний тиждень · без м’яса','Cheesefare · no meat'],['Середа · піст за загальним правилом','Wednesday fast'],
['П’ятниця · піст за загальним правилом','Friday fast'],['','']];
function fast(j,s){const [y,]=native(j),[oy,m,d]=native(j-offset(s)),n=j-pascha(y,s),md=m*100+d;
 // Calendar dates of the fasts and exemptions, not food permissions of the Typikon.
 if(n>=-6&&n<=-1)return 0;if(n>=-48&&n<=-1)return 1;if(md>=801&&md<=814)return 2;if(md>=1115&&md<=1224)return 3;
 if(j>=pascha(y,s)+57&&j<local(oy,6,29,s))return 4;if([105,829,914].includes(md))return 5;
 if(md>=1225||md<=104)return 6;if((n>=-70&&n<=-64)||(n>=0&&n<=6)||(n>=49&&n<=55))return 7;
 if(n>=-55&&n<=-49)return 8;if(md===106)return 11;if(wday(j)===2)return 9;if(wday(j)===4)return 10;return 11;
}
const fixedRelated=[[217,-43],[1114,-35],[330,-21],[401,-14]];
const leapNames=[['Касіяна Римлянина','John Cassian the Roman'],['Феокториста','Theocteristus'],['Варсонофієм','named Barsanuphius']];
const weekdaySearch=(j,w,dir)=>{do{j+=dir}while(wday(j)!==w);return j};
function firstWeekday(j,w){while(wday(j)!==w)j++;return j}
function prev(j,w){return weekdaySearch(j,w,-1)}function next(j,w){return weekdaySearch(j,w,1)}
const localRules=[
 [ (y,s)=>prev(local(y,12,25,s),6)-7, ['Неділя святих праотців','Sunday of the Holy Forefathers']],
 [ (y,s)=>prev(local(y,12,25,s),6), ['Неділя святих отців перед Різдвом Христовим','Sunday of the Holy Fathers before the Nativity']],
 [ (y,s)=>prev(local(y,12,25,s),5)-(wday(local(y,12,25,s))===6?7:0), ['Субота перед Різдвом Христовим','Saturday before the Nativity']],
 [ (y,s)=>next(local(y,12,25,s),5), ['Субота після Різдва Христового','Saturday after the Nativity']],
 [ (y,s)=>wday(local(y,12,25,s))===6?local(y,12,26,s):next(local(y,12,25,s),6), ['Йосифа Обручника, Давида, царя, і Якова','Joseph the Betrothed, King David, and James']],
 [ (y,s)=>prev(local(y,1,6,s),5), ['Субота перед Богоявленням','Saturday before Theophany']],
 [ (y,s)=>prev(local(y,1,6,s),6), ['Неділя перед Богоявленням','Sunday before Theophany']],
 [ (y,s)=>next(local(y,1,6,s),5), ['Субота після Богоявлення','Saturday after Theophany']],
 [ (y,s)=>next(local(y,1,6,s),5), ['Пахомія Кенського','Pachomius of Kena']],
 [ (y,s)=>next(local(y,1,6,s),6), ['Неділя після Богоявлення','Sunday after Theophany']],
 [ (y,s)=>next(local(y,4,23,s),6), ['Львівської ікони Божої Матері','Lviv Icon of the Mother of God']],
 [ (y,s)=>firstWeekday(local(y,7,13,s),6), ['шістьох Вселенських соборів','Six Ecumenical Councils']],
 [ (y,s)=>firstWeekday(local(y,10,8,s),6), ['VII Вселенського собору','Seventh Ecumenical Council']],
 [ (y,s)=>prev(local(y,10,26,s),5), ['Димитрівська поминальна субота','Demetrius Memorial Saturday']],
 [ (y)=>prev(jd(y,6,1),6), ['Відновлення Михайлівського Золотоверхого собору','Restoration of St Michael’s Golden-Domed Cathedral']],
 [ (y)=>jd(y,4,26), ['Поминання жертв Чорнобильської аварії','Commemoration of the victims of the Chornobyl disaster']],
 [ (y)=>jd(y,5,9), ['Поминання спочилих воїнів','Commemoration of departed soldiers']],
 [ (y)=>firstWeekday(jd(y,11,22),5), ['Поминання всіх, в Україні голодом заморених','Commemoration of the victims of the Holodomor in Ukraine']],
 [ (y)=>jd(y,6,11), ['День упокоєння Патріарха Мстислава','Anniversary of the repose of Patriarch Mstyslav']],
 [ (y)=>jd(y,7,14), ['День упокоєння Патріарха Володимира','Anniversary of the repose of Patriarch Volodymyr']],
 [ (y)=>jd(y,10,22), ['День інтронізації Патріарха Філарета','Anniversary of the enthronement of Patriarch Filaret']],
 [ (y,s)=>local(y,12,1,s), ['День тезоіменитства Патріарха Філарета','Name day of Patriarch Filaret']],
 ...[
 [-52,'Шіо Мгвимського','Shio of Mgvime'],[-42,'Кіпрської ікони Божої Матері в с. Стромині','Cyprus Icon of the Mother of God in Stromyn'],
 [-35,'усіх преподобних отців Києво-Печерських','All Venerable Fathers of the Kyiv Caves'],[2,'Іверської та Шуйської','Iveron and Shuya'],[2,'Давидо-Гареджийських','Fathers of David Gareji'],
 [3,'на горі Синай','Fathers of Mount Sinai'],[3,'Касперівської','Kasperov Icon'],[5,'«Живоносне джерело»','Life-Giving Spring Icon'],
 [14,'Марії Магдалини','Mary Magdalene'],[14,'Тамари, цариці Грузинської','Queen Tamar of Georgia'],[21,'Авраамія Болгарського','Abraham of Bulgaria'],[21,'Прав. Тавифи','Righteous Tabitha'],
 [24,'Моздокської та Дубенсько-Красногорської','Mozdok and Dubno-Krasnogorsk'],[42,'Челнської ікони','Cheln Icon'],[45,'Додо Давидо-Гареджийського','Dodo of David Gareji'],
 [46,'Давида Гареджийського','David of Gareji'],[50,'Тупічевської та Кіпрської','Tupichev and Cyprus'],[56,'Пом’якшення злих сердець','Softener of Evil Hearts'],
 [61,'Табинської та Курсько-Корінної','Tabyn and Kursk Root'],[63,'Новомучеників та сповідників, які в Україні','New Martyrs and Confessors who suffered'],[63,'Оскольда','Askold, first martyr'],[63,'на Святій Горі Афонській','Fathers of Mount Athos']
 ].map(([n,uk,en])=>[(y,s)=>pascha(y,s)+n,[uk,en]])
];
const first=jd(startYear,1,1),end=jd(lastYear+1,1,1);
const expectedLocal=new Map;
for(let y=startYear-1;y<=lastYear+1;y++)for(let s=0;s<3;s++)for(const [fn,n] of localRules){const j=fn(y,s);if(j>=first&&j<end){let k=s+':'+j;let list=expectedLocal.get(k)||[];if(!list.some(x=>eq(x,n)))list.push(n);expectedLocal.set(k,list)}}
const collisions=[],yearCounts={};
for(let y=startYear;y<=lastYear;y++){
 for(let s=0;s<3;s++){
 const p=pascha(y,s),style=names[s],a=local(y,3,25,s),endOfApostles=local(y,6,29,s),fastDays=Math.max(0,endOfApostles-(p+57));
 if(y>=2027&&y<=2040)check(p===jd(y,...(s===2?publishedW:publishedE)[y-2027].split('-').map(Number)),'published Pascha',[y,style,native(p)]);
 check(wday(p)===6,'Pascha Sunday',[y,style,native(p)]);check(core.easter(y,style)===p,'web calculator Pascha',[y,style,native(p),core.easter(y,style)]);
 check(core.leap(y,style)===leap(y),'web years leap',[y,style]);check(core.mdays(y,style).reduce((a,b)=>a+b)===365+Number(leap(y)),'web year length',[y,style]);
 const es=core.feastEvents(y,style);
 let expected=[0,-7,39,49,-48,-8,48,9].map(n=>p+n);
 for(const md of [1225,101,106,202,325,624,629,806,815,829,908,914,1001,1121]){let m=F(md/100),d=md%100,j=local(y,m,d,s);if(j>=jd(y+1,1,1))j=local(y-1,m,d,s);expected.push(j)}
 check(eq(es.map(e=>e.j),expected.sort((a,b)=>a-b)),'feast calculator full order',[y,style,es,expected]);
 const yc=yearCounts[y+':'+style]={pascha:native(p).join('-'),days:0,labeledMovable:0,apostles:fastDays,actualApostles:0};
 if(a===p||greatMov.has(a-p)||[-18,-17,-15,-6,-5,-4,-3,-2,-1,1,2,3,4,5,6].includes(a-p))collisions.push([y,style,native(a).join('-'),a-p,fastDays]);
 for(let j=jd(y,1,1);j<jd(y+1,1,1);j++){
  yc.days++;
  const civil=native(j),old=native(j-offset(s)),md=old[1]*100+old[2],n=j-p,transfer=s!==2&&[-18,-17].includes(a-p),w=wday(j);
  check(core.gJdn(...civil)===j&&eq(core.jdnToGreg(j),civil),'web UTC conversion',[y,style,civil]);
  check(core.styleJdn(...old,style)===j&&eq(core.styleDate(j,style),old),'web styled conversion',[y,style,civil,old]);
  check(mod(j,7)===w,'all weekdays (UTC reference)',[civil,style,w]);
  let records=[];
  for(let l=0;l<2;l++){
    let d=JSON.parse(engine.day(j,s,langs[l])),tag=[civil,style,langs[l]];
    records.push(d);
    check(eq(d.civil,civil),'engine civil date',[...tag,d.civil]);
    check(eq(d.old,old),'engine church date',[...tag,d.old,old]);
    
    let expected=mov.get(n)?.[l]||'';
    if(transfer&&n===-19)expected=l?'Standing of St Mary of Egypt · transferred':'Стояння преподобної Марії Єгипетської · перенесено';
    if(transfer&&n===-17)expected='';
    check(equal(d.moving,expected),'every movable title',[...tag,d.moving,expected]);
    const mdKey=String(old[1]).padStart(2,'0')+'-'+String(old[2]).padStart(2,'0');
    const movingKey=expected&&(n===-17||n===-19)?'pascha:canon':expected?'pascha:'+n:mdKey;
    check(d.favorite===movingKey,'favorite key',[...tag,d.favorite,movingKey]);
    check(engine.favoriteDate(movingKey,j,s,langs[l])===j,'favorite primary date roundtrip',[...tag,movingKey]);
    check(engine.favoriteDate(mdKey,j,s,langs[l])===j,'fixed date lookup even when movable title present',[...tag,mdKey]);
    if(md===228&&!leap(old[0]))check(engine.favoriteDate('02-29',j,s,langs[l])===j,'transferred leap favorite',[...tag]);
    if(l===0&&d.moving)yc.labeledMovable++;
    if(fixed.has(md))check(has(d.feast,fixed.get(md)[l]),'fixed feast title',[...tag,d.feast,fixed.get(md)[l]]);
    check(d.great===(greatFixed.has(md)||greatMov.has(n)),'great feast flag',[...tag,d.great]);
    if(d.moving&&d.feast)check(d.titles?.some(t=>has(t,d.moving))&&d.titles?.some(t=>has(t,d.feast)),'coincident feast titles',[...tag,d.moving,d.feast,d.titles]);
    let f=fast(j,s);check(equal(d.fasting,basicFast[f][l]),'all fasting summaries',[...tag,d.fasting,basicFast[f][l]]);
    if(l===0&&equal(d.fasting,basicFast[4][0]))yc.actualApostles++;
    let related=[];
    for(const [k,o] of fixedRelated){
      if(n===o){const f=local(old[0],F(k/100),k%100,s);if(f!==j)related.push(f)}
      if(md===k&&p+o!==j)related.push(p+o);
    }
    check(eq(d.related?.map(r=>r.j).sort((a,b)=>a-b)||[],related.sort((a,b)=>a-b)),'related commemoration dates',[...tag,d.related,related]);
    if(md===228||md===229)for(const names of leapNames){const should=md===(leap(old[0])?229:228);check(d.saints?.some(t=>has(t,names[l]))===should,'leap commemoration transfer',[...tag,names[l],should,d.saints])}
    for(const names of expectedLocal.get(s+':'+j)||[])check(d.saints?.some(t=>has(t,names[l])),'local commemorative observance',[...tag,names[l],d.saints]);
  }
  check(eq(records[0].civil,records[1].civil)&&eq(records[0].old,records[1].old)&&records[0].great===records[1].great&&eq(records[0].related?.map(r=>r.j),records[1].related?.map(r=>r.j)),'bilingual semantic parity',[civil,style]);
 }
 check(yc.actualApostles===fastDays,'Apostles Fast length',[y,style,yc.actualApostles,fastDays]);
 console.log('year',y,style,JSON.stringify(yc));
 }
}
console.log('TOTAL',JSON.stringify({civilDays:end-first,styleDays:(end-first)*3,bilingualRecords:(end-first)*6,counters,checks:Object.values(counters).reduce((a,b)=>a+b,0),failTally,failures:Object.values(failTally).reduce((a,b)=>a+b,0),collisions,yearCounts},null,2));
if(fails.length)console.log('FAILURES',JSON.stringify(fails,null,2));
process.exit(fails.length?1:0);
