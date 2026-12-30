// Compare a preview against the last validated full plan across a date range.
// node tools/audit-daily-plan.mjs preview reference-preview 2026 2030
import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import {resolve} from 'node:path';
import {pathToFileURL} from 'node:url';
const [candidate,reference,first='2026',last='2030']=process.argv.slice(2);
const start=Number(first),end=Number(last);
assert(candidate&&reference&&Number.isInteger(start)&&Number.isInteger(end)&&start>0&&start<=end&&end<9999);
const load=(dir,name)=>import(pathToFileURL(resolve(dir,name+'.mjs')));
const data=(dir,name)=>readFileSync(resolve(dir,'data',name+'.json'),'utf8');
async function engine(dir){
  const api=await load(dir,'android-engine');
  api.initialize(data(dir,'calendar'),data(dir,'calendar_en_2027'),data(dir,'lectionary_cycle'));
  return api;
}
const before=await engine(reference),after=await engine(candidate);
const {gJdn}=await load(candidate,'calendar-core');
const {readingKeys}=await load(candidate,'scripture-reader');
const {inlineOffice}=await load(candidate,'service-reader');
const failures=new Set();
for(const lang of ['uk','en']){
  const contents=data(candidate,'readings-'+lang);
  assert(contents===data(reference,'readings-'+lang),'Scripture pack changed: '+lang);
  const pack=JSON.parse(contents);
  for(const style of [0,1,2]){
    let days=0,refs=0;
    const distinct=new Set();
    for(let j=gJdn(start,1,1);j<gJdn(end+1,1,1);j++){
      const key=[j,style,lang],args=key.join('/');
      const old=JSON.parse(before.servicePlan(...key,0,0)).sections.filter(p=>p.type<=1);
      const plan=JSON.parse(after.dailyPlan(...key)).sections;
      assert.deepEqual(plan,old,args);
      assert(after.details(...key)===before.details(...key),args+' rubrics');
      const psalter=JSON.parse(before.serviceTexts(...key)).find(p=>p.title.startsWith(lang==='uk'?'Псалтир ·':'Psalter ·'));
      assert.deepEqual(JSON.parse(after.psalterNotes(...key)),psalter?.rows||[],args+' Psalter');
      const html=inlineOffice(j,{state:{lang,j},styleIndex:()=>style,esc:String,fd:String,
        rec:()=>({civil:j}),hasReading:t=>readingKeys(t).length>0,dailyPlan:after.dailyPlan});
      let buttons=0;
      for(const section of plan)for(const row of section.rows){
        const keys=readingKeys(row);
        if(keys.length)buttons++;
        for(const k of keys){
          if(!Object.hasOwn(pack.$chapters,k))failures.add(lang+'/'+k);
          distinct.add(k);refs++;
        }
      }
      assert.equal((html.match(/data-action="passage"/g)||[]).length,buttons,args+' links');
      days++;
    }
    console.log(JSON.stringify({lang,style,days,refs,distinct:distinct.size}));
  }
}
assert.deepEqual([...failures],[]);
