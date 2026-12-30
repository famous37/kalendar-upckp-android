import assert from 'node:assert/strict';
import {readFileSync, existsSync} from 'node:fs';
import {searchDays} from '../docs/calendar-search.mjs';

const gJdn = (y,m,d) => Date.UTC(y,m-1,d) / 86400000;
const jdnToGreg = j => [new Date(j*86400000).getUTCFullYear()];
const days = new Map();
function set(y,m,d,fields) {
  const j=gJdn(y,m,d);
  days.set(j, {j, saints:[], ...fields});
}
set(2026,12,31,{saints:['Іоана Золотоустого']});
set(2027,1,1,{saints:['Свт. Іоана Золотоустого', 'Іоана Золотоустого']});
set(2027,1,2,{saints:['Ап. Іоана Богослова','Василя Великого']});
set(2027,1,3,{saints:['Прп. Іоаникія']});
set(2027,1,4,{saints:['Saint John Chrysostom']});
set(2027,1,5,{note:'День святої Тройці'});
set(2027,1,6,{feast:'Nativity of the Most Holy Theotokos'});
set(2027,1,7,{feast:'Різдво Господа нашого Ісуса Христа'});
set(2027,1,8,{moving:'Bright Week'});
set(2027,1,9,{moving:'СВІТЛЕ ХРИСТОВЕ ВОСКРЕСІННЯ · ПАСХА'});
set(2027,1,10,{note:'П’я́тидесятниця'});
set(2027,12,31,{saints:['John Chrysostom']});
set(2028,1,1,{saints:['John Chrysostom']});
set(2028,2,29,{saints:['John Chrysostom']});

const api = {
  rec: j=>days.get(j) || {j, saints:[]},
  exactTitles: e=>[e.moving,e.feast].filter(Boolean),
  gJdn, jdnToGreg, MIN_JDN:gJdn(2026,1,1), MAX_JDN:gJdn(2028,12,31)
};
function results(q,y=2027,yearApi=api) {
  const j=gJdn(y,1,1);
  return searchDays({q,j},yearApi).map(({e})=>e.j-j+1);
}
for (const q of ['Йоан Золотоустий','chrysostom JOHN', '  Іван,  Золотоустий  ', 'Іоан ЗОЛОТОУСТ', 'Іоанн Золотоустого']) {
  const expected = [1,4,365];
  assert.deepEqual(results(q),expected,q);
}
assert.deepEqual(results('Іван'),[1,2,4,365]);
assert.deepEqual(results('John Великий'),[]);
assert.deepEqual(results('JOHN'),[1,2,4,365]);
assert.deepEqual(results('Пʼятидесятниця'),[5,10]);
assert.deepEqual(results("П'ятидесятниця"),[5,10]);
assert.deepEqual(results('Christmas'),[7]);
assert.deepEqual(results('Великдень'),[9]);
assert.deepEqual(results('   '),[6,7,9]);
assert.deepEqual(results('  ,; '),[]);
assert.deepEqual(results('John',2028),[1,60]);
assert.deepEqual(results('John',2027,{...api,MIN_JDN:gJdn(2027,1,2),MAX_JDN:gJdn(2027,1,10)}),[2,4]);
assert.equal(searchDays({j:gJdn(2027,1,1),q:'chrysostom'},api)[0].label,'Свт. Іоана Золотоустого');

set(2027,3,1,{saints:['Свт. Петра Могили, митрополита Київського','Прп. Агапита Печерського']});
set(2027,3,2,{saints:['St Peter Mohyla, Metropolitan of Kyiv','Venerable Agapitus of the Kyiv Caves']});
set(2027,3,3,{saints:['Прп. Нестора Літописця','Рівноап. Кирила, учителя слов’янського']});
for(const q of ['Петро Могила','Peter Mohyla','Агапіт Печерський','Agapitus Caves'])
  assert.deepEqual(results(q),[60,61],q);
for(const q of ['Нестор Літописець','Кирило','Nestor Chronicler'])assert.deepEqual(results(q),[62],q);

// The website build may check out Android in a separate directory.
const android=process.argv[2] || 'app/src/main/java/com/shlemko/upckpcalendar/CalendarIndex.java';
if (process.argv[2] || existsSync(android)) {
  const readAliases = (path) => readFileSync(path,'utf8').match(/ALIASES = [\[{]([^;]+)[\]}];/u)?.[1].trim();
  const a=readAliases(android);
  if (process.argv[2] || a) {
    assert.ok(a,'Missing Android search aliases');
    assert.deepEqual(JSON.parse('['+a+']'),JSON.parse('['+readAliases(new URL('../docs/calendar-search.mjs',import.meta.url))+']'));
  }
}
console.log('Calendar search passed in UA and EN');
