// Count optional content separately from broken files. Works on an unpacked preview.
import assert from 'node:assert/strict';
import {readFileSync,statSync} from 'node:fs';
import {resolve} from 'node:path';
import {pathToFileURL} from 'node:url';
const root=resolve(process.argv[2]||'docs'),year=Number(process.argv[3]||2027);
assert(Number.isInteger(year)&&year>=1&&year<=9999);
const mod=name=>import(pathToFileURL(resolve(root,name)));
const data=name=>readFileSync(resolve(root,'data',name+'.json'),'utf8');
const {initialize,day,details,highlights,serviceTexts}=await mod('android-engine.mjs');
const {gJdn,encodeDate}=await mod('calendar-core.mjs');
initialize(data('calendar'),data('calendar_en_2027'),data('lectionary_cycle'));
const credits=JSON.parse(data('art/credits'));
const images=new Set(credits.map(row=>row.id));
assert.equal(images.size,credits.length);
for(const id of images)assert(statSync(resolve(root,'data/art',id+'.webp')).size>0);
const gospel=/(?:^|[^\p{L}\d])(?:Мф|Лк|Ін|Мк|Mt|Jn|Mk|Lk)\.? \d+:/u;
const missingGospels=[];
for(const [index,style] of ['julian','revised','gregorian'].entries()){
  for(const lang of ['uk','en']){
    const missing=new Map();
    const totals={days:0,icon:0,unmatched:0,rank:0,withServices:0,seeReadings:0,missed:0};
    for(let j=gJdn(year,1,1);j<gJdn(year+1,1,1);j++){
      const d=JSON.parse(day(j,index,lang));
      const info=JSON.parse(details(j,index,lang));
      totals.days++;
      if(d.art&&images.has(d.art))totals.icon++;
      else if(d.art){
        totals.unmatched++;
        if(!missing.has(d.art))missing.set(d.art,[]);
        missing.get(d.art).push(encodeDate(d.civil));
      }
      if(info.rank)totals.rank++;
      if(JSON.parse(serviceTexts(j,index,lang)).length)totals.withServices++;
      const refs=JSON.parse(highlights(j,index,lang,4));
      assert(refs.length);
      if(refs.some(t=>/See readings|Див\. читання/.test(t))){
        totals.seeReadings++;
        const found=info.rows.filter(r=>gospel.test(r.text.replace(/(?:[123] )(?=Jn |Ін\. )/g,'Epistle')));
        if(found.length){
          missingGospels.push([lang,style,encodeDate(d.civil),found[0].text]);
          totals.missed++;
        }
      }
    }
    console.log(JSON.stringify({year,style,lang,...totals,unmatchedKeys:missing.size}));
    if(lang==='uk')console.log(JSON.stringify(Object.fromEntries(missing)));
  }
}
if(missingGospels.length){
  console.error(JSON.stringify(missingGospels.slice(0,12)));
  throw Error('Inspect missing Gospel highlights: '+missingGospels.length);
}
