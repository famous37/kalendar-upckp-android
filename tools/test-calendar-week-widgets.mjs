import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import {join} from 'node:path';
import {weekThought,monthCells} from '../docs/week-widgets.mjs';
import {gJdn,MAX_JDN,MIN_JDN} from '../docs/calendar-core.mjs';

const first=gJdn(2027,2,1);
assert.equal(monthCells(first).length,28);
assert.equal(monthCells(first)[0],first);
assert.equal(monthCells(first,true)[1],first);
assert.equal(monthCells(gJdn(2028,2,1)).filter(Boolean).length,29);
assert.equal(monthCells(MAX_JDN).filter(Boolean).at(-1),MAX_JDN);
assert.equal(monthCells(MIN_JDN).filter(Boolean)[0],MIN_JDN);
const row=text=>({kind:'text',text});
const work={asset:'text.json',title:'Work',author:'Author',source:'Edition'};
const index={version:1,works:[work],readings:{'Mt3:13-17':[[0,'3:13','']]}};
const ref=row('Mt 3:13–17');
assert.equal(weekThought([ref],index).title,'Work');
assert.equal(weekThought([ref],index).quote,'');
assert.equal(weekThought([row('Mt 3:1–7')],index),null);
assert.equal(weekThought([{kind:'heading',text:ref.text}],index),null);
assert.equal(weekThought([ref],{...index,works:[{...work,author:''}]}),null);
assert.equal(weekThought([ref],null),null);
assert.equal(weekThought([ref],index,{'text.json':'Test'}).quote,'Test');

// With a built data directory, every selected excerpt must be an exact
// substring of a packaged paragraph of the attributed work.
if(process.argv[2]){
  const data=process.argv[2];
  const json=name=>JSON.parse(readFileSync(join(data,name),'utf8'));
  const quotes=process.argv[3]?JSON.parse(readFileSync(process.argv[3],'utf8')):json('widget-thoughts.json');
  const verified=new Set();
  for(const lang of ['uk','en']){
    const bibliography=json('patristic-'+lang+'.json');
    for(const [i,w] of bibliography.works.entries()){
      const quote=quotes[w.asset];
      if(!quote)continue;
      assert.ok(w.author&&w.title&&w.source&&w.license);
      assert.ok(Object.values(bibliography.readings).some(rows=>rows.some(r=>r[0]===i)));
      assert.ok(json(w.asset).some(para=>para.includes(quote)),w.asset);
      verified.add(w.asset);
    }
    const text=lang==='uk'?'Мф. 3:13–17':'Mt 3:13–17';
    const found=weekThought([row(text)],bibliography,quotes);
    assert.ok(found?.quote&&found.author&&found.source);
  }
  assert.deepEqual([...verified].sort(),Object.keys(quotes).sort());
  console.log('Verified excerpts',verified.size);
}
console.log('Civil month and commentary selection checks passed');
