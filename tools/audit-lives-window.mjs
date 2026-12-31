/** Independent life coverage, paired identity and chronology preflight against
 * exact source records and the actual print payload adapter over 2027–2040. */
import assert from 'node:assert/strict';
import {readFileSync,writeFileSync} from 'node:fs';
import {resolve} from 'node:path';
import {pathToFileURL} from 'node:url';
import {createHash} from 'node:crypto';
const [docsArg,pairArg,firstArg='2027',lastArg='2040',reportArg]=process.argv.slice(2);
const first=Number(firstArg),last=Number(lastArg);
if(!docsArg||!pairArg||!Number.isInteger(first)||!Number.isInteger(last)||first<1902||last>2099||first>last)
 throw Error('Usage: node tools/audit-lives-window.mjs <source-built docs> <authorized paired collection JSON> [first] [last] [report path]');
const fixture=resolve(docsArg);
const {initialize,day}=await import(pathToFileURL(fixture+'/android-engine.mjs'));
const {gJdn}=await import(pathToFileURL(fixture+'/calendar-core.mjs'));
const {dayLifeTarget}=await import(pathToFileURL(fixture+'/saint-library.mjs'));
const {printLivesData,validatePair,targets}=await import(pathToFileURL(fixture+'/life-copy.mjs'));
const read=n=>readFileSync(fixture+'/data/'+n+'.json','utf8'),data=n=>JSON.parse(read(n));
initialize(...['calendar','calendar_en_2027','lectionary_cycle'].map(read));
const links=data('saint-links'),editions=data('saint-editions'),periods=data('saint-periods'),errata=data('saint-life-errata');
const copy=JSON.parse(readFileSync(resolve(pairArg),'utf8')),builtins={uk:data('saint-lives-uk'),en:data('saint-lives-en')};
validatePair(targets(links,editions),copy);
const hash=o=>createHash('sha256').update(JSON.stringify(o)).digest('hex');
const ids=[...new Set(Object.values(links).flatMap(x=>Object.values(x)).flatMap(r=>typeof r==='string'?[r]:r.map(x=>x[1])))];
const article=new Map(),keyDigest=new Map(),identityLabels=new Map();
for(const id of ids){
 const slug=editions[id]??id,key=slug||id;
 const original=slug?{uk:copy.uk[key],en:copy.en[key]}:{uk:builtins.uk[key],en:builtins.en[key]};
 const corrected=errata[key]??original;
 assert(corrected.uk&&corrected.en&&corrected.uk.length>1&&corrected.uk.length===corrected.en.length,id);
 assert(corrected.uk.every(s=>typeof s==='string'&&s.trim())&&corrected.en.every(s=>typeof s==='string'&&s.trim()),id);
 assert(periods[key]?.[0]&&periods[key]?.[1],key+' period');
 const canonical=hash([corrected.uk,corrected.en]),labels=periods[key].slice(0,2);
 if(identityLabels.has(canonical))assert.deepEqual(identityLabels.get(canonical),labels);
 identityLabels.set(canonical,labels);
 const decorated={uk:[corrected.uk[0]+' · '+labels[0],...corrected.uk.slice(1)],en:[corrected.en[0]+' · '+labels[1],...corrected.en.slice(1)]};
 const digests={uk:hash(decorated.uk),en:hash(decorated.en)};
 article.set(id,{canonical,key,digests,length:corrected.uk.length});keyDigest.set(key,digests);
}
const styles=['julian','revised','gregorian'],langs=['uk','en'];
const leap=y=>y%4===0; // 1901–2099 civil window: all styles agree on century-free church-year leap rule
function manual(d){
 const [y,m,dd]=d.old,date=[m,dd].map(n=>String(n).padStart(2,'0')).join('-');
 const names=[...new Set([d.moving,d.feast||d.fixedSaint,...d.saints])].filter(Boolean),raw=[];
 let transferred=0;
 for(const name of names){
  let r=links[date]?.[name];
  if(r==null&&date==='02-28'&&!leap(y)){r=links['02-29']?.[name];if(r!=null)transferred++}
  if(r==null)r=links['*']?.[name];
  if(r==null)continue;
  const rows=typeof r==='string'?[[0,r]]:r;
  assert(rows.length&&rows[0][0]===0&&rows.every(([o,id],i)=>Number.isInteger(o)&&o>=0&&o<name.length&&(!i||o>rows[i-1][0])&&article.has(id)),JSON.stringify({date,name,rows}));
  raw.push(...rows.map(x=>article.get(x[1])));
 }
 const seen=new Set(),unique=[];
 for(const a of raw)if(!seen.has(a.canonical)){seen.add(a.canonical);unique.push(a)}
 assert(unique.length,JSON.stringify(d));
 return {unique,raw:raw.length,transferred};
}
const report={years:last-first+1,styleYears:(last-first+1)*3,languageYears:(last-first+1)*6,sourceRawIds:ids.length,sourceArticleIdentities:identityLabels.size,dateStyles:0,languageDates:0,expectedArticleOccurrences:0,verifiedArticleOccurrences:0,verifiedParagraphs:0,verifiedPeriodLabels:0,transferRows:0,bilingualOrderDifferences:[],perStyleYear:[],errors:[]};
for(let year=first;year<=last;year++)for(let style=0;style<3;style++){
 const expected={uk:[],en:[]},records={uk:[],en:[]};
 for(let j=gJdn(year,1,1);j<gJdn(year+1,1,1);j++){
  for(const lang of langs){
   const d=JSON.parse(day(j,style,lang));records[lang].push(d);expected[lang].push(manual(d));
   report.languageDates++;
  }
  const a=expected.uk.at(-1).unique.map(x=>x.canonical),b=expected.en.at(-1).unique.map(x=>x.canonical);
  if(JSON.stringify(a)!==JSON.stringify(b)){
   const issue={year,style,civil:records.uk.at(-1).civil,uk:expected.uk.at(-1).unique.map(r=>r.key),en:expected.en.at(-1).unique.map(r=>r.key)};
   report.bilingualOrderDifferences.push(issue);if(JSON.stringify([...a].sort())!==JSON.stringify([...b].sort()))report.errors.push(issue);
  }
  report.dateStyles++;
 }
 const totals={year,style:styles[style],days:records.uk.length,occurrences:0,paras:0,distinct:0,transfers:0};
 for(const lang of langs){
  const payload=printLivesData({links,editions,copy,builtins,records:records[lang],style:styles[style],lang,target:dayLifeTarget,periods,errata});
  const digests=new Map(Object.entries(payload.articles).map(([key,body])=>[key,hash(body)]));
  assert.equal(Object.keys(payload.days).length,records[lang].length);
  const unique=new Set();
  let occurrences=0;
  for(let i=0;i<records[lang].length;i++){
   const rec=records[lang][i],want=expected[lang][i].unique,actual=payload.days[rec.j];
   const exp=want.map(x=>x.digests[lang]),got=actual.map(key=>digests.get(key));
   try{assert.deepEqual(got,exp)}catch{report.errors.push({year,style,lang,civil:rec.civil,want:want.map(x=>x.key),actual});continue}
   report.expectedArticleOccurrences+=want.length;report.verifiedArticleOccurrences+=got.length;
   report.verifiedPeriodLabels+=got.length;report.verifiedParagraphs+=want.reduce((n,x)=>n+x.length-1,0);
   occurrences+=want.length;report.transferRows+=expected[lang][i].transferred;
   if(lang==='uk'){totals.occurrences+=want.length;totals.paras+=want.reduce((n,x)=>n+x.length-1,0);totals.transfers+=expected[lang][i].transferred}
   for(const x of want)unique.add(x.canonical);
  }
  assert.equal(payload.total,occurrences);
  assert.equal(Object.keys(payload.articles).length,unique.size);
  if(lang==='uk')totals.distinct=unique.size;
 }
 report.perStyleYear.push(totals);
 console.log(year,styles[style],totals.days,totals.occurrences,totals.distinct,totals.transfers);
}
if(reportArg)writeFileSync(resolve(reportArg),JSON.stringify(report,null,2));
console.log(JSON.stringify({...report,perStyleYear:undefined,bilingualOrderDifferences:report.bilingualOrderDifferences.slice(0,10),errors:report.errors.slice(0,10)},null,2));
assert.equal(report.errors.length,0);
assert.equal(report.bilingualOrderDifferences.length,0);
