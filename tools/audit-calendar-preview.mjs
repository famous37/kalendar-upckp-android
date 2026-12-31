// Run with Node.js against an unpacked Actions preview or a complete local web build.
// node tools/audit-calendar-preview.mjs docs 2026 2030
import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import {resolve} from 'node:path';
import {pathToFileURL} from 'node:url';
const site=resolve(process.argv[2]||'docs');
const from=Number(process.argv[3]||2027),to=Number(process.argv[4]||from);
assert(Number.isInteger(from)&&Number.isInteger(to)&&from>0&&from<=to&&to<=9999,'Expected years 1–9999');
const mod=name=>import(pathToFileURL(resolve(site,name)));
const {initialize,day,details,serviceTexts}=await mod('android-engine.mjs');
const {readingKeys}=await mod('scripture-reader.mjs');
const {gJdn,jdnToGreg,styleDate}=await mod('calendar-core.mjs');
const file=name=>readFileSync(resolve(site,'data',name+'.json'),'utf8');
initialize(file('calendar'),file('calendar_en_2027'),file('lectionary_cycle'));
const locales=['uk','en'],styles=['julian','revised','gregorian'];
const inventories=locales.map(lang=>({
  lang,pack:JSON.parse(file('readings-'+lang)),notes:JSON.parse(file('patristic-'+lang)).readings,
  missing:new Map(),codes:new Set(),mapped:new Set(),edition:0,comparison:0,ok:0,total:0,days:0,groups:0
}));
const known={
  uk:new Set(['Рим14:19-23,16:25-27']),
  en:new Set(['Rom14:19-23,16:25-27','Joel3:12-21','Prov1:1-20','Prov3:34-4:22','Prov8:32-9:11',
    'Prov10:31-11:12','Prov12:23-13:9','Prov15:20-16:9','Prov21:3-21','Prov23:15-24:5',
    'Ezek1:1-20','Acts8:26-39','Acts15:5-34','Lk17:26-37'])
};
// New published 2027 Finnish readings (stage 407) have five precise
// EN edition gaps, documented in audit/finnish-readings-2027.json.
// Permit context-only navigation ONLY on those published dates, with
// the exact edition gap and chapter context still checked below.
const finnishContextOnly={
 'Lk17:1-24:3':{gap:['17:36'],count:1},
 'Dan3:46-88':{gap:['3:67–70'],count:1},
 'Prov10:31-32,11:1-12':{gap:['11:4'],count:3},
 '1Kgs7:51,8:1,3-7,9-11':{gap:['7:51'],count:1},
 'Lk17:26-37,18:8':{gap:['17:36'],count:1}
};
for(let s=0;s<styles.length;s++){
  for(let j=gJdn(from,1,1);j<gJdn(to+1,1,1);j++){
    let expected;
    for(const bag of inventories){
      const {lang,pack,notes,missing,codes,mapped}=bag;
      const d=JSON.parse(day(j,s,lang));
      assert.equal(d.j,j);
      assert.deepEqual(d.civil,jdnToGreg(j));
      assert.deepEqual(d.old,styleDate(j,styles[s]));
      const info=JSON.parse(details(j,s,lang));
      assert(info.rows.length>0&&!info.rows.some(x=>/^(Readings unavailable|Читання недоступні)/.test(x.text)));
      const services=JSON.parse(serviceTexts(j,s,lang));
      if(s===2){
        // Stage 407: source-verified Finnish Psalter notes only; no
        // inferred Slavonic hymn/rank sections in the Gregorian edition.
        assert.equal(services.length,1);
        assert.equal(services[0].title,lang==='en'?'Psalter · ordinary rule':'Псалтир · рядовий устав');
        assert(services[0].rows.length>0);
      }
      else assert(services.every(group=>group.title&&group.rows.length));
      const shared=[d.great,d.fastDegree,info.rank,info.fast,d.art];
      if(expected)assert.deepEqual(shared,expected,'Language-dependent calendar data at '+d.civil+' '+styles[s]);
      expected=shared;
      bag.groups+=services.length;
      for(const {kind,text} of info.rows){
        if(kind==='meta')continue;
        const keys=readingKeys(text);
        if(!keys.length)continue;
        bag.total++;
        if(keys.every(k=>Object.hasOwn(pack,k)))bag.ok++;
        if(keys.every(k=>Object.hasOwn(pack,k)||pack.$chapters?.[k]?.[6]))bag.edition++;
        if(keys.every(k=>Object.hasOwn(pack,k)||pack.$chapters?.[k]?.[6]||pack.$chapters?.[k]?.[7]))bag.comparison++;
        for(const k of keys){
          codes.add(k);
          if(pack.$chapters){
            const entry=pack.$chapters[k];
            assert(entry?.[2]?.length,'No source chapter navigation for '+k);
            if(!pack[k])assert.equal(entry[5]?.length,entry[2].length,'Missing offline context for '+k);
          }
          if(notes[k])mapped.add(k);
          if(!pack[k]){
            if(lang==='en'&&Object.hasOwn(finnishContextOnly,k)){
              assert.equal(s,2,k);
              assert.equal(d.civil[0],2027,k);
              assert.deepEqual(pack.$chapters[k][3],finnishContextOnly[k].gap,k);
            }
            missing.set(k,(missing.get(k)||0)+1);
          }
        }
      }
      bag.days++;
    }
  }
}
for(const {lang,days,groups,ok,edition,comparison,total,codes,mapped,missing} of inventories){
  console.log(JSON.stringify({lang,from,to,days,groups,resolvedRows:ok,withEditionNumbering:edition,includingComparison:comparison,referenceRows:total,
    references:codes.size,withCommentary:mapped.size,unresolved:Object.fromEntries(missing)}));
  for(const label of missing.keys())assert(known[lang].has(label)||(lang==='en'&&Object.hasOwn(finnishContextOnly,label)),'New unrecognised reading '+label);
  if(lang==='en'&&from<=2027&&to>=2027)for(const [key,entry] of Object.entries(finnishContextOnly))
    assert.equal(missing.get(key),entry.count,key);
}
