import fs from 'node:fs';
import assert from 'node:assert/strict';
import {initialize,details,readingPresentation} from '../../docs/android-engine.mjs';
import {gJdn} from '../../docs/calendar-core.mjs';
import {readingKeys} from '../../docs/scripture-reader.mjs';
const read=n=>fs.readFileSync(new URL('../../docs/data/'+n,import.meta.url),'utf8');
initialize(read('calendar.json'),read('calendar_en_2027.json'),read('lectionary_cycle.json'));
const countKeys=rows=>{
  const map=new Map();
  for(const row of rows)for(const key of readingKeys(row))map.set(key,(map.get(key)||0)+1);
  return map;
};
let tested=0,refs=0;
for(const y of [2027,2035])for(let style=0;style<3;style++)for(const lang of ['uk','en']){
  for(let j=gJdn(y,1,1);j<gJdn(y+1,1,1);j++){
    const flat=JSON.parse(details(j,style,lang)),p=JSON.parse(readingPresentation(j,style,lang));
    const offices=p.offices.map(o=>o.id);
    assert.equal(new Set(offices).size,offices.length);
    const groups=[...p.general,...p.offices.flatMap(o=>o.groups),...p.supplement];
    assert.ok(groups.every(g=>g.rows.length>0));
    const rows=groups.flatMap(g=>g.rows);
    const raw=countKeys(flat.rows.map(r=>r.text));
    const shown=countKeys([...rows.map(r=>r.text),...p.notices]);
    for(const [k,n] of raw){
      assert.ok((shown.get(k)||0)>=n,`lost ${j}/${style}/${lang} ${k}`);refs+=n;
    }
    for(const row of rows)assert.deepEqual(readingKeys(row.caption),readingKeys(row.text));
    if(style===2)assert.match(p.source,y===2027?/2027/:lang==='en'?/Reference Byzantine/:/Довідковий візантійський/);
    assert.ok(p.guidance.length>0);
    tested++;
  }
}
console.log(`Browser reading presentation: ${tested} dates/styles/languages, ${refs} source reference occurrences preserved.`);
