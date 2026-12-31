// node tools/audit-service-roles.mjs <unpacked preview> 2027
import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import {resolve} from 'node:path';
import {pathToFileURL} from 'node:url';
const root=resolve(process.argv[2]||'docs'),year=Number(process.argv[3]||2027);
assert(Number.isInteger(year)&&year>0&&year<9999);
const mod=name=>import(pathToFileURL(resolve(root,name)));
const read=name=>readFileSync(resolve(root,'data',name+'.json'),'utf8');
const {initialize,servicePlan,explainDay,serviceTexts}=await mod('android-engine.mjs');
const {gJdn,styleDate}=await mod('calendar-core.mjs');
initialize(read('calendar'),read('calendar_en_2027'),read('lectionary_cycle'));
const styles=['julian','revised','gregorian'];
const canonical=parts=>parts.map(p=>JSON.stringify(p)).sort();
for(const [style,calendar] of styles.entries())for(const lang of ['uk','en']){
  let total=0,dates=0,sections=0,withReadings=0,empty=0;
  for(let j=gJdn(year,1,1);j<gJdn(year+1,1,1);j++){
    const [,month,day]=styleDate(j,calendar);
    const guide=key=>JSON.parse(explainDay(j,style,lang,key));
    const base=guide(0),local=guide(month*100+day);
    assert(base.length&&base.every(line=>line.trim()));
    assert.equal(local.length,base.length+1);
    assert.deepEqual(local.slice(1),base);
    // Gregorian service notes may include only the verified Finnish Psalter
    // schedule (no imported Slavonic numerical rule or Menaion chants).
    const psalterTitle=lang==='en'?'Psalter · ordinary rule':'Псалтир · рядовий устав';
    const psalterPlanTitle=lang==='en'?'Psalter · ordinary rule for the day':'Псалтир · рядовий устав дня';
    let psalterRows;
    if(style===2){
      const source=JSON.parse(serviceTexts(j,style,lang));
      assert.equal(source.length,1);
      assert.equal(source[0].title,psalterTitle);
      assert(source[0].rows.length);
      psalterRows=source[0].rows;
    }
    let whole;
    for(let office=0;office<=5;office++){
      let expected;
      for(let role=0;role<3;role++){
        const context=[year,calendar,lang,j,role,office].join('/');
        const plan=JSON.parse(servicePlan(j,style,lang,role,office));
        assert.equal(plan.offices.length,6);assert.equal(plan.roles.length,3);
        const parts=plan.sections;
        if(!parts.length)empty++;
        for(const p of parts){
          assert(p.title.trim()&&p.rows.length&&p.rows.every(x=>x.trim()),context);
          if(style===2){
            assert(p.type<=2,context);
            if(p.type===2){
              assert.equal(p.office,0,context);
              assert.equal(p.title,psalterPlanTitle,context);
              assert.deepEqual(p.rows,psalterRows,context);
            }
          }
          if(office!==0&&p.office!==0)assert.equal(p.office,office,context);
        }
        if(style===2)assert.equal(parts.filter(p=>p.type===2).length,office<=3?1:0,context);
        if(office===0&&role===0){
          whole=parts;
          if(parts.some(p=>p.type===1))withReadings++;
          sections+=parts.length;
        }
        if(role===0){
          expected=canonical(parts);
          if(office)assert.deepEqual(canonical(parts.filter(p=>p.office!==0)),
            canonical(whole.filter(p=>p.office===office)),context);
        }else assert.deepEqual(canonical(parts),expected,context);
        total++;
      }
    }
    dates++;
  }
  console.log(JSON.stringify({year,calendar,lang,dates,total,sections,withReadings,empty}));
}
