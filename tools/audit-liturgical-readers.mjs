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
const {gJdn}=await load('calendar-core');
initialize(data('calendar'),data('calendar_en_2027'),data('lectionary_cycle'));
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
      if(style===2)assert.deepEqual(readings,[],key);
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
