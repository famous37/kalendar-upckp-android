import fs from 'node:fs';
import assert from 'node:assert/strict';
import {initialize,day,details,favoriteDate,highlights,serviceTexts,servicePlan,dailyPlan,psalterNotes,serviceBooks,explainDay,parishQr,parishRange} from '../../docs/android-engine.mjs';
import {gJdn,easter,styleDate,styleJdn} from '../../docs/calendar-core.mjs';
const read=n=>fs.readFileSync(new URL('../../docs/data/'+n,import.meta.url),'utf8');
initialize(read('calendar.json'),read('calendar_en_2027.json'),read('lectionary_cycle.json'));
const styles=['julian','revised','gregorian'];
for(let style=0;style<3;style++)for(const lang of ['uk','en']){
  for(const year of [1900,2018,2019,2027,2035,2100,2800]){
    const p=easter(year,styles[style]);
    for(const n of [-77,-49,-43,-42,-35,-28,-21,-17,-14,-8,-7,-3,-2,-1,0,1,7,14,24,39,49,56,63]){
      const d=JSON.parse(day(p+n,style,lang));assert.deepEqual(d.old,styleDate(p+n,styles[style]));assert.ok(Array.isArray(d.saints));
      const r=JSON.parse(details(p+n,style,lang));assert.ok(r.rows.length>3);assert.ok(r.guidance.length>0);
      assert.ok(!r.rows.some(x=>/^(Readings unavailable|Читання недоступні)/.test(x.text)));
    }
  }
}
// Confirm that omitting the books does not lose a Scripture row or a parish condition.
for(const style of [0,1,2])for(const lang of ['uk','en']){
  for(const n of [-49,-7,-3,-1,0,1,7,39,49,60,112]){
    const j=easter(2027,styles[style])+n;
    const baseline=JSON.parse(servicePlan(j,style,lang,0,0)).sections.filter(p=>p.type<=1);
    assert.deepEqual(JSON.parse(dailyPlan(j,style,lang)).sections,baseline);
    const psalm=JSON.parse(serviceTexts(j,style,lang)).find(p=>p.title.startsWith(lang==='uk'?'Псалтир ·':'Psalter ·'));
    assert.deepEqual(JSON.parse(psalterNotes(j,style,lang)),psalm?.rows||[]);
  }
}
const mary=JSON.parse(day(gJdn(2027,4,18),0,'uk'));
assert.equal(mary.movingCategory,'Неділя 5-та Великого посту');
assert.ok(mary.related.some(x=>x.j===gJdn(2027,4,14)));
assert.equal(favoriteDate(mary.favorite,mary.j,0,'uk'),mary.j);
const pascha=JSON.parse(details(gJdn(2027,5,2),0,'en'));
assert.ok(pascha.rows.some(x=>/John|Jn 1|Pascha/i.test(x.text)));
console.log('Shared Android liturgical engine: calendar, paired dates, readings, rubrics and fasting guidance verified.');

for(const lang of ['uk','en']){
  for(const style of [0,1]){
    const parts=JSON.parse(serviceTexts(gJdn(2027,5,2),style,lang));
    assert.ok(parts.some(x=>x.rows.some(t=>t.includes(lang==='en'?'Troparion':'Тропар'))));
  }
  assert(JSON.parse(serviceTexts(gJdn(2027,5,2),2,lang)).every(part=>part.title.startsWith(lang==='uk'?'Псалтир ·':'Psalter ·')));
}

for(const lang of ['uk','en']){
  for(const kind of [1,2,3,4])assert.ok(JSON.parse(highlights(gJdn(2027,5,2),0,lang,kind)).length);
  assert.match(JSON.parse(highlights(gJdn(2027,5,2),0,lang,1))[0],/Pascha today|Сьогодні Пасха/);
  assert.match(JSON.parse(highlights(gJdn(2027,5,1),0,lang,1))[0],/· 1$/);
}
for(const lang of ['uk','en']){
  assert.equal(JSON.parse(details(gJdn(2027,1,7),0,lang)).rank,1);
  assert.equal(JSON.parse(details(gJdn(2027,12,25),1,lang)).rank,1);
  assert.equal(JSON.parse(details(gJdn(2027,5,2),0,lang)).fast,1);
  assert.equal(JSON.parse(details(gJdn(2027,12,25),2,lang)).rank,0);
  assert.equal(JSON.parse(details(gJdn(2027,12,25),2,lang)).fast,1);
}
for(const lang of ['uk','en']){
  const eve=JSON.parse(highlights(gJdn(2026,1,18),0,lang,4));
  assert.match(eve[0],/(?:Sunday|Неділя).*1:1–8/);
  assert(eve.some(line=>/(?:Vespers|вечірня).*3:1–18/.test(line)));
  assert(eve.some(line=>/(?:Blessing of Water|освячення води).*1:9–11/.test(line)));
  const forty=JSON.parse(highlights(gJdn(2027,3,22),0,lang,4));
  assert.match(forty[0],/(?:If appointed at the Presanctified Liturgy|Якщо призначено на літургії Передосвячених Дарів).*20:1–16/);
  for(const year of [2026,2037])for(let role=0;role<3;role++)for(let office=1;office<=5;office++){
    const rows=JSON.parse(servicePlan(gJdn(year,4,7),0,lang,role,office)).sections.flatMap(s=>s.rows);
    assert.equal(rows.some(row=>row.includes('1:39–49, 56')),office===2);
    assert.equal(rows.some(row=>row.includes('1:24–38')),office===4);
    assert.equal(rows.some(row=>row.includes(year===2026?'24:36–26:2':'24:12–35')),office===4);
  }
  for(const [m,d] of [[1,2],[1,6],[1,23],[4,26],[4,27],[4,28],[4,30]]){
    const row=JSON.parse(highlights(gJdn(2027,m,d),0,lang,4));
    assert(row.some(t=>/(?:Mt|Mk|Lk|Jn|Мф[.]|Мк[.]|Лк[.]|Ін[.]) [0-9]+:/.test(t)),[lang,m,d,row]);
  }
  const revised=JSON.parse(highlights(gJdn(2027,1,24),1,lang,4));
  assert.match(revised[0],/Matins Gospel .* · Mt 28:|утрені .* · Мф. 28:|Matins Gospel .* · Mk 16:|утрені .* · Мк. 16:/);
  const finnish=JSON.parse(highlights(gJdn(2027,3,28),2,lang,4));
  assert(finnish.some(line=>/(?:Jn|Ін\.) 1:1–17/.test(line)));
  assert(!finnish.some(line=>/not verified|не звірена/.test(line)));
  const big=JSON.parse(highlights(gJdn(2027,1,1),0,lang,3));
  assert.equal(big.length,4);
  assert.match(big[0],/Nativity|Різдво/);
}
for(const lang of ['uk','en']){
  for(let i=0;i<3;i++)for(const [m,d] of [[4,30],[5,2],[11,20]]){
    const [title,note,...items]=JSON.parse(serviceBooks(gJdn(2027,m,d),i,lang));
    assert(title&&note);
    const links=items.filter((v,k)=>k%2);
    assert.equal(new Set(links).size,lang==='en'?6:7);
    for(const link of links)assert.match(link,/^https:\/\/(?:www\.st-sergius\.org|www\.oca\.org|parafia\.org\.ua)\//);
    if(i!==2&&m===5)assert.match(items[0],/Pentecostarion|Квітна/);
    if(i!==2&&m===4)assert.match(items[0],/Lenten Triodion|Постова/);
  }
  const explain=(d,style=0,parish=1225)=>JSON.parse(explainDay(d,style,lang,parish)).join(' ');
  assert.match(explain(gJdn(2027,1,7)),/Храмове свято|Parish feast/);
  assert.match(explain(gJdn(2027,1,7)),/Велике свято|Great feast/);
  assert.doesNotMatch(explain(gJdn(2027,1,7),1),/Храмове свято|Parish feast/);
  assert.match(explain(gJdn(2027,12,25),1),/Храмове свято|Parish feast/);
  assert.doesNotMatch(explain(gJdn(2027,12,25),2),/47|48/);
  assert.doesNotMatch(explain(gJdn(2027,2,28),1,229),/Храмове свято|Parish feast/);
  assert.match(explain(gJdn(2028,2,29),1,229),/Храмове свято|Parish feast/);
  assert.match(explain(gJdn(2027,4,7)),/48/);
  const plan=(month,day,role,office,style=0)=>JSON.parse(servicePlan(gJdn(2027,month,day),style,lang,role,office));
  const sections=(...args)=>plan(...args).sections;
  const lines=(...args)=>sections(...args).flatMap(x=>x.rows);
  const same=lines(1,7,0,0).sort();
  for(let role=0;role<3;role++){
    assert.deepEqual(lines(1,7,role,0).sort(),same);
    assert(lines(1,7,role,2).some(x=>x.includes('1:18–25')));
    assert(!lines(1,7,role,2).some(x=>x.includes('2:1–12')));
    assert(lines(1,7,role,4).some(x=>x.includes('2:1–12')));
    assert(lines(1,6,role,3).some(x=>x.includes('2:13–23')));
    assert(lines(1,6,role,1).some(x=>x.includes('1:1–13')));
    assert.equal(lines(4,30,role,2).filter(x=>/^\d+\. /.test(x)&&/\d+:/.test(x)).length,12);
    assert(lines(5,2,role,4).some(x=>x.includes('1:1–17')));
    assert(sections(1,24,role,0,2).some(x=>x.type===2));
    assert(!sections(1,24,role,0,2).some(x=>x.type>2));
  }
  assert.equal(sections(1,7,0,0)[0].type,0);
  assert.equal(sections(1,7,1,0)[0].type,1);
  assert.equal(sections(1,7,2,0)[0].type,3);
}
for(const [i,s] of ['julian','revised','gregorian'].entries()){
  const anchor=gJdn(2028,2,29),p=easter(2028,s);
  assert.deepEqual(JSON.parse(parishRange(anchor,i,1)),[anchor-28,anchor]);
  assert.deepEqual(JSON.parse(parishRange(anchor,i,2)),[p-48,p-9]);
  assert.deepEqual(JSON.parse(parishRange(anchor,i,3)),[p-6,p-1]);
  const bits=parishQr(anchor,i);
  assert(bits.startsWith('11111110')&&Number.isInteger(Math.sqrt(bits.length)));
  assert.notEqual(bits,parishQr(anchor+1,i));
}
