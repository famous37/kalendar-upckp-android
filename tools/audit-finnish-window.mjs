/** Audit rendered Finnish/Gregorian details against the actual offline packs. */
import fs from 'node:fs';
import path from 'node:path';
import {pathToFileURL} from 'node:url';
import assert from 'node:assert/strict';
const root=path.resolve(process.argv[2]||'docs');
const E=await import(pathToFileURL(path.join(root,'android-engine.mjs')));
const {gJdn,easter}=await import(pathToFileURL(path.join(root,'calendar-core.mjs')));
const {readingKeys}=await import(pathToFileURL(path.join(root,'scripture-reader.mjs')));
const read=n=>fs.readFileSync(path.join(root,'data',n),'utf8');
const c=JSON.parse(read('lectionary_cycle.json'));
assert.equal(Object.keys(c.finnishPublished).length,365);
assert.equal(Object.values(c.finnishPublished).reduce((n,rows)=>n+rows.length,0),1442);
assert.equal(Object.keys(c.finnishNumbering).length,20);
E.initialize(read('calendar.json'),read('calendar_en_2027.json'),read('lectionary_cycle.json'));
const packs=Object.fromEntries(['uk','en'].map(lang=>[lang,JSON.parse(read('readings-'+lang+'.json'))]));
let views=0,published=0,derived=0,refs=0,exact=0,contexts=0,chapters=0,withoutGospel=0;
for(let year=2027;year<=2040;year++)for(let j=gJdn(year,1,1);j<gJdn(year+1,1,1);j++)for(const lang of ['uk','en']){
 const rows=JSON.parse(E.details(j,2,lang)).rows,p=packs[lang],en=lang==='en';
 assert(!rows.some(row=>/Readings unavailable|Читання недоступні|Gregorian Paschalion is not verified|Григоріанська пасхалія не звірена/.test(row.text)),[year,j,lang]);
 const qualifier=rows.some(row=>row.kind==='heading'&&row.text.startsWith(en?'Reference readings · Byzantine cycle':'Довідкові читання · візантійський цикл'));
 assert.equal(qualifier,year!==2027,[year,j,lang]);
 if(qualifier)derived++;else published++;
 const keys=rows.flatMap(row=>readingKeys(row.text));
 for(const key of keys){
   const entry=p.$chapters[key];assert(entry,[year,j,lang,key]);
   refs++;chapters+=entry[2].length;
   if(Object.hasOwn(p,key))exact++;
   else{assert(entry[5]?.length===entry[2].length,[lang,key]);contexts++;}
 }
 if(!keys.some(key=>/^(Mt|Mk|Lk|Jn|Мф|Мк|Лк|Ін)\d/.test(key))){
   withoutGospel++;
   // Legitimate weekday Lenten hours/vespers or aliturgical Cheesefare days.
   const d=j-easter(year,'gregorian');
   assert(d===-53||d===-51||d>=-48&&d<=-9&&j%7<5,[year,j,lang]);
 }
 views++;
}
assert.equal(views,10228);assert.equal(published,730);assert.equal(derived,9498);
console.log(JSON.stringify({views,published,derived,refs,exact,contexts,chapters,withoutGospel},null,2));
