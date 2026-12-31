import assert from 'node:assert/strict';
import fs from 'node:fs';
import {initialize,highlights} from '../../docs/android-engine.mjs';
import {gJdn,easter,styleJdn} from '../../docs/calendar-core.mjs';
const read=n=>fs.readFileSync(new URL('../../docs/data/'+n,import.meta.url),'utf8');
initialize(read('calendar.json'),read('calendar_en_2027.json'),read('lectionary_cycle.json'));
let dates=0;
const styles=['julian','revised','gregorian'];
const value=(j,style,lang)=>JSON.parse(highlights(j,style,lang,8));
for(let y=2027;y<=2040;y++)for(let style=0;style<3;style++)for(const lang of ['uk','en']){
 const seen=new Set();
 for(let j=gJdn(y,1,1);j<gJdn(y+1,1,1);j++){
  const row=value(j,style,lang);
  assert.equal(row.length,5);assert(row.every(x=>typeof x==='string'&&x.trim()));
  assert(['verse','excerpt'].includes(row[4]));assert(!seen.has(row[1]),`Repeated quote ${y}/${style}/${lang}: ${row[0]}`);
  seen.add(row[1]);dates++;
 }
 assert.match(value(easter(y,styles[style]),style,lang)[2],lang==='uk'?/Воскресіння/:/Resurrection/);
}
console.log(`Actual TeaVM Scripture cycle: ${dates} bilingual date/style selections; no repeated quote within any civil year/style/language; Pascha themes verified.`);
