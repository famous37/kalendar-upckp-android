// node tools/audit-offline-lives.mjs preview
// Count unique entries, screen labels and possible personal downloads separately.
// This is entirely local. It must not imply that any remote pages have been downloaded.
import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import {join,resolve} from 'node:path';
import {pathToFileURL} from 'node:url';
const preview=resolve(process.argv[2]||'docs');
const read=name=>readFileSync(join(preview,'data',name+'.json'),'utf8');
const data=name=>JSON.parse(read(name));
const load=name=>import(pathToFileURL(join(preview,name+'.mjs')));
const {initialize,day}=await load('android-engine');
const {gJdn}=await load('calendar-core');
const {targets}=await load('life-copy');
const {dayLifeTarget}=await load('saint-library');
initialize(...['calendar','calendar_en_2027','lectionary_cycle'].map(read));
const links=data('saint-links'),editions=data('saint-editions');
const local=new Set([...Object.keys(data('saint-lives-uk')),...data('saints-starter').map(s=>'@'+s.key)]);
const personal=targets(links,editions),known=new Set([...personal.values()].flatMap(group=>[...group]));
const expand=entry=>Array.isArray(entry)?entry.map(part=>part[1]):[entry];
const index=new Set();
let fixedDates=0,withLocal=0,allLocal=0,comparisons=0;
for(const [key,rows] of Object.entries(links)){
  const distinct=new Set(Object.values(rows).flatMap(expand));
  for(const id of distinct){
    assert(local.has(id)||known.has(id),key+' '+id);
    index.add(id);
  }
  if(key==='*')continue;
  assert(distinct.size>0,key);
  fixedDates++;
  const count=[...distinct].filter(id=>local.has(id)).length;
  if(count)withLocal++;
  if(count===distinct.size)allLocal++;
}
assert.equal(fixedDates,366);
for(const id of local)assert(index.has(id),id);
for(let j=gJdn(2026,1,1);j<gJdn(2031,1,1);j++)for(let style=0;style<3;style++){
  function ids(lang){
    const entry=JSON.parse(day(j,style,lang));
    const key=entry.old.slice(1).map(n=>String(n).padStart(2,'0')).join('-');
    const labels=new Set([entry.moving,entry.feast||entry.fixedSaint,...entry.saints].filter(Boolean));
    // The same saint may appear as both a fixed and a moving title and again in the list.
    // Match the display rule. Do not collapse individual members of a group.
    const single=new Set();
    const values=[...labels].map(label=>dayLifeTarget(links,entry.old,label,['julian','revised','gregorian'][style])).filter(id=>{
      if(!id)return false;
      if(Array.isArray(id))return true;
      if(single.has(id))return false;
      single.add(id);
      return true;
    }).flatMap(expand);
    assert(values.length>0,key);
    return values;
  }
  const uk=ids('uk'),en=ids('en');
  assert.deepEqual(uk.sort(),en.sort(),j+' '+style);
  comparisons++;
}
console.log(JSON.stringify({indexKeys:index.size,installedEntries:local.size,fixedDates,
 datesWithAtLeastOneInstalledEntry:withLocal,datesWithAllFixedEntriesInstalled:allLocal,
 optionalArticleAddresses:personal.size,bilingualComparisons:comparisons},null,2));
