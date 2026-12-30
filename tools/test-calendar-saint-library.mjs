import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import {gJdn,styleDate,MIN_JDN,MAX_JDN} from '../docs/calendar-core.mjs';
import {eventTarget,fixedTarget,saintIndex} from '../docs/saint-library.mjs';

const data=JSON.parse(readFileSync(new URL('../app/src/main/assets/saints-starter.json',import.meta.url),'utf8'));
assert.ok(data.length>=12);
assert.equal(new Set(data.map(s=>s.key)).size,data.length);
for(const saint of data){
  assert.match(saint.key,/^[a-z0-9_]+$/);
  assert.ok(saint.years && saint.dates.length && saint.sources.length);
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
    assert.ok(j!==null && saintIndex(data,{j,style,lang:'uk'}).fixed.includes(saint));
  }
}
const day=(m,d,style='julian',q='')=>saintIndex(data,{j:gJdn(2027,m,d),style,lang:'en'},q);
const keys=items=>items.map(s=>s.key).sort();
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
