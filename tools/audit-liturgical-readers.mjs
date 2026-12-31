// node tools/audit-liturgical-readers.mjs preview 2026 2030
import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import {resolve} from 'node:path';
import {pathToFileURL} from 'node:url';
const root=resolve(process.argv[2]||'docs');
const start=Number(process.argv[3]||2026),end=Number(process.argv[4]||2030);
assert(Number.isInteger(start)&&start>0&&Number.isInteger(end)&&end>=start&&end<9999);
const load=name=>import(pathToFileURL(resolve(root,name+'.mjs')));
const data=name=>readFileSync(resolve(root,'data',name+'.json'),'utf8');
const {initialize,psalterReadings,serviceTexts,servicePlan,accentHymn}=await load('android-engine');
const {gJdn,jdnToGreg,easter}=await load('calendar-core');
initialize(data('calendar'),data('calendar_en_2027'),data('lectionary_cycle'));
// Ascension Vespers is on the preceding civil evening. No whole kathisma
// link for an antiphon or where the local vigil determines the reading.
for(const [y,m,d,style,variant] of [[2027,6,9,0,0],[2027,6,9,1,0],[2027,6,10,0,1],[2027,6,10,1,1],
    [2026,5,20,0,2],[2026,5,20,1,2],[2028,5,24,1,3],[2035,6,6,0,3]]){
  for(const lang of ['uk','en']){
    const j=gJdn(y,m,d), en=lang==='en';
    const rows=JSON.parse(servicePlan(j,style,lang,2,0)).sections.find(p=>p.type===2).rows.join(' ');
    const links=JSON.parse(psalterReadings(j,style,lang));
    assert(!links.some(([office])=>office.startsWith(en?'Vespers':'Вечірня')));
    assert(rows.includes((en?['Psalm 103','no vigil','first antiphon','locally']:
      ['103-го псалма','бдіння не було','перший антифон','в парафії'])[variant]),rows);
    if(variant===0)assert.deepEqual(links.map(r=>r[1]),[[17],[10,11]]);
    if(variant===3)assert(!rows.includes(en?'first antiphon':'перший антифон'));
  }
}
// In each role, qualifications travel with the readings even when filtered.
for(const [y,m,d,style,conditional] of [[2028,5,25,1,[2,4]],[2035,6,7,0,[2,4]],
    [1993,6,8,0,[4]],[2019,6,7,0,[]]]){
  for(const lang of ['uk','en'])for(let role=0;role<3;role++)for(const office of [0,2,4]){
    const sections=JSON.parse(servicePlan(gJdn(y,m,d),style,lang,role,office)).sections;
    const finding=sections.filter(p=>p.type===1&&p.title.startsWith(lang==='en'?'Third Finding':'Третє знайдення'));
    assert.deepEqual(finding.map(p=>p.office).sort(),office?[office]:[2,4]);
    for(const p of finding)assert.equal(p.title.includes(lang==='en'?'If appointed in the parish':'Якщо призначено в парафії'),
      conditional.includes(p.office),[y,lang,role,p.title,p.office].join('/'));
  }
}
const result={start,end,views:0,links:0,properSections:0,stressedRows:0};
const variants=new Set();
for(const [style,name] of ['julian','revised','gregorian'].entries()){
  for(let j=gJdn(start,1,1);j<gJdn(end+1,1,1);j++){
    let ordered;
    for(const lang of ['uk','en']){
      const en=lang==='en',key=[j,name,lang].join('/');
      const plan=JSON.parse(servicePlan(j,style,lang,2,0)).sections;
      const service=JSON.parse(serviceTexts(j,style,lang));
      const proper=en?'Menaion · proper hymns':'Мінея · окремі піснеспіви';
      const hymns=sections=>sections.filter(p=>p.title===proper).map(p=>p.rows);
      assert.deepEqual(hymns(plan),hymns(service),key);
      result.properSections+=hymns(plan).length;
      const readings=JSON.parse(psalterReadings(j,style,lang));
      const schedule=plan.find(p=>p.type===2);
      // Finnish 2027 guide directly attests Great Saturday kathisma 17;
      // no other numerical daily assignment has been verified (stage 407).
      if(style===2){
        const greatSaturday=j===easter(jdnToGreg(j)[0],name)-1;
        assert.deepEqual(readings,greatSaturday?[[en?'Matins':'Утреня',[17]]]:[],key);
      }
      const numbers=readings.map(r=>r[1]);
      if(en)assert.deepEqual(numbers,ordered,key);
      else ordered=numbers;
      for(const [title,ids] of readings){
        assert(title.trim()&&ids.length&&schedule,key);
        const ordinary=title+': '+ids.join(', ');
        const holySaturday=en?'Matins: kathisma 17 with the Praises.':'Утреня: 17-та кафизма з похвалами.';
        assert(schedule.rows.includes(ordinary)||(ids.length===1&&ids[0]===17&&schedule.rows.includes(holySaturday)),key);
        for(const n of ids){
          assert(Number.isInteger(n)&&n>0&&n<=20,key);
          result.links++;
        }
      }
      for(const part of plan)for(const line of part.rows){
        const marked=accentHymn(line);
        if(marked===line)continue;
        assert(!en,key);
        assert.equal(marked.replaceAll('\u0301',''),line,key);
        variants.add(line);
        result.stressedRows++;
      }
      result.views++;
    }
  }
}
result.uniqueStressedHymns=variants.size;
if(start<=2026&&end>=2030)assert.equal(variants.size,16);
console.log(JSON.stringify(result));
