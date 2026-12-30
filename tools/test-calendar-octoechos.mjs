// Release boundary: daily Scripture remains available without the archived service books.
import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import {groupFiles} from '../docs/offline-packs.mjs';
import {inlineOffice} from '../docs/service-reader.mjs';
const read=path=>readFileSync(new URL('../'+path,import.meta.url),'utf8');
const files=JSON.parse(read('docs/sw.js').match(/^const PRECACHE = (\[.*\]);$/m)[1]);
assert(!files.some(path=>path.includes('octoechos')));
const groups=groupFiles(files,[{id:'pascha'}],[]);
assert(!('octoechos' in groups));
const ui=read('docs/calendar.mjs');
assert.doesNotMatch(ui,/showOctoechos|openOffice|serviceChoices|data-action="office:/);
assert.match(ui,/serviceRead:/);
for(const lang of ['uk','en']){
  for(const book of ['readings','psalter'])assert(groups[lang].includes('./data/'+book+'-'+lang+'.json'));
  for(const j of [200,201]){
    const html=inlineOffice(j,{tr:x=>x,esc:x=>x,styleIndex:()=>0,state:{lang,j:200},fd:String,
      rec:n=>({civil:n}),exactTitles:()=>['tomorrow'],hasReading:t=>t==='Gospel'||t==='Epistle',
      servicePlan:()=>JSON.stringify({sections:[
        {title:'Readings',rows:['Epistle','Gospel'],type:1},
        {title:'Rule',rows:['rule'],type:0},
        {title:'Choir',rows:['chant'],type:2}]})});
    assert.equal(html.includes('tomorrow'),j===201);
    assert.equal(html.match(/data-action="passage"/g)?.length,2);
    assert(html.includes('rule')&&!html.includes('chant'));
  }
}
console.log('Daily Scripture, evening preview and offline inventory verified');
