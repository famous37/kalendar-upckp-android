import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import {gJdn} from '../docs/calendar-core.mjs';
import {validateThoughts,localizedThought,selectThought,selectThoughtAvoiding,selectThoughtForDay,thoughtWeights} from '../docs/daily-thought.mjs';
const q=(id,authorEn,tags)=>({id,authorEn,authorUk:authorEn,workEn:'Work, § 1',workUk:'Твір, § 1',uk:'Текст',en:'Text',tags});
const a=q('a','Author A',['charity']),b=q('b','Author A',['charity']),c=q('c','Author B',['charity']);
const all=[a,b,c,q('d','Author A',['resurrection']),q('e','Author B',['annunciation']),q('f','Author C',['dormition'])];
assert.equal(validateThoughts({version:1,quotes:all}).length,all.length);
const withPeriod=validateThoughts({version:1,quotes:[a],authorPeriods:{'Author A':['II ст.','2nd c.']}})[0];
assert.equal(localizedThought(withPeriod,'uk').author,'Author A (II ст.)');
assert.equal(localizedThought(withPeriod,'en').full,'Text\n\nAuthor A (2nd c.)\n(Work, § 1)');
assert.equal(validateThoughts({version:1,quotes:[a],authorPeriods:{}}).length,0);

assert.equal(validateThoughts([...all,a]).length,0);
assert.equal(validateThoughts([{...a,workEn:'https://example.invalid'}]).length,0);
const j=gJdn(2027,4,1);
assert.equal(selectThought(all,j,0,0,4,1,'Mt 25:31-46').id,'d');
assert.equal(selectThought(all,j,0,-20,3,25,'Mt 25:31-46').id,'e');
assert.equal(selectThought(all,j,0,100,8,15,'Mt 25:31-46').id,'f');
assert.equal(selectThoughtAvoiding(all,j,0,170,10,3,'Mt 25:31-46',a,b).id,'c');
assert.equal(selectThought([a,b],j,0,170,10,3,'Mt 25:31-46').id,
 selectThought([b,a],j,0,170,10,3,'Mt 25:31-46').id);
if(process.argv[2]){
 const data=JSON.parse(readFileSync(process.argv[2],'utf8')),rows=validateThoughts(data,true);
 assert.equal(data.shareAttributionCount,167);
 let shares=0;for(const q of rows)for(const lang of ['uk','en']){const local=localizedThought(q,lang),a=data.shareAttributions[q.id];
 assert(!local.full.includes('https://'));
 if(a){assert(local.shareFull.startsWith(local.full+'\n\n'));assert(local.shareFull.includes(a.url));assert(local.shareFull.includes(a.edition));assert(local.shareFull.endsWith('CC BY-SA 4.0: https://creativecommons.org/licenses/by-sa/4.0/'));shares++;}
 else assert.equal(local.shareFull,local.full);
 }assert.equal(shares,334);
 let bad=structuredClone(data);delete bad.shareAttributions;assert.equal(validateThoughts(bad,true).length,0);
 bad=structuredClone(data);const first=Object.keys(bad.shareAttributions)[0];bad.shareAttributions[first].url='https://example.invalid';assert.equal(validateThoughts(bad,true).length,0);
 console.log('PASS',rows.length*2,'localized exports;',shares,'CC BY-SA share-only attributions');
 assert.ok(rows.length>=366,'Distinct source-verified bilingual quote corpus');
 let n=0;
 for(let year=2027;year<=2040;year++)for(let style=0;style<3;style++)
 for(let date=gJdn(year,1,1);date<gJdn(year+1,1,1);date++){
  const quote=selectThoughtForDay(rows,date,style,()=> 'Mt 5:1-12');
  assert.ok(quote?.id&&quote.authorUk&&quote.authorEn&&quote.workUk&&quote.workEn);
  n++;
 }
 console.log('PASS',n,'calendar/style selections; source corpus',rows.length);
}
console.log('PASS daily thought themes, identity and neighbor avoidance');
