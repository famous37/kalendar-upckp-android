import assert from 'node:assert/strict';
import {resolve} from 'node:path';
import {pathToFileURL} from 'node:url';
import {execFileSync} from 'node:child_process';
// Use the web engine compiled from the same Java revision as the test app.
const [, ,file,web]=process.argv;
assert(file&&web,'Expected a private APK and the matching calendar-web-preview directory');
const moduleFor=name=>import(pathToFileURL(resolve(web,name+'.mjs')));
const {initialize,day}=await moduleFor('android-engine');
const {gJdn}=await moduleFor('calendar-core');
const extract=n=>execFileSync('unzip',['-p',resolve(file),'assets/'+n+'.json'],{encoding:'utf8',maxBuffer:24000000});
initialize(...['calendar','calendar_en_2027','lectionary_cycle'].map(extract));
const links=JSON.parse(extract('saint-links')),idx=JSON.parse(extract('lives-uk/index'));
for(const [key,entry] of Object.entries(idx)){
 assert.equal(entry.length,4,key);
 assert.match(entry[1],/[А-Яа-яЇїІіЄєҐґ]/u);
 assert.match(entry[3],/[a-zA-Z]/u);
 assert.doesNotMatch(entry[3],/[А-Яа-яЇїІіЄєҐґ]/u);
}
const tested=new Set(),unlinked=new Set(),days=new Set(),ids=new Set();
const person=/^(?:Апп?\.|Апостол|Мчч?\.|Мцц?\.|Прпп?\.|Вм[чц]|Сщмч|Прм[чц]|Свтт?\.|Рівноап|Блгв\.|Блж\.|Прав\.|Прор\.|Новомученик|СВЯТИТЕЛЯ |Apostles? |Martyrs? |Hieromartyrs? |(?:Great |Venerable )?Martyrs? |Venerable |Sts? |Prophet |New Martyrs )/u;
let total=0,n=0;
for(let year of [2024,2025,2026,2027,2028,2029,2030,2099,2100,2101])for(let j=gJdn(year,1,1);j<gJdn(year+1,1,1);j++)for(let style=0;style<3;style++){
 const reading=lang=>{
  const e=JSON.parse(day(j,style,lang));const d=e.old.slice(1).map(n=>('0'+n).slice(-2)).join('-');days.add(d);
  const keys=new Set();
  for(let label of [e.moving,e.feast||e.fixedSaint,...e.saints].filter(Boolean)){
   const ref=links[d][label]??links['*'][label];
   if(!ref&&person.test(label))unlinked.add(label);
   if(!ref)continue;
   for(let [,key] of Array.isArray(ref)?ref:[[0,ref]]){
    assert(idx[key]&&(idx[key][2].includes(d)||idx[key][2].includes('*')),d+' '+key);
    tested.add(idx[key][0]);ids.add(key);keys.add(key);n++;
   }
  }
  assert(keys.size,j+' '+d);total++;return [...keys].sort();
 };
 assert.deepEqual(reading('uk'),reading('en'),year+' '+j+' '+style);
}
const unseen=Object.keys(idx).filter(k=>!ids.has(k));
assert.deepEqual([...unlinked],[]);
assert.deepEqual(unseen,[]);
assert.equal(days.size,366);
assert.equal(total,21912);
console.log(JSON.stringify({dayViews:total,links:n,texts:tested.size,dates:days.size,ids:ids.size,
                            unlinked:unlinked.size,unseen:unseen.length}));
