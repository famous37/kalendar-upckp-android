import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import {createHash} from 'node:crypto';
import {verifyPrayerPrintAssets,buildPrayerPrintEdition,CC_PRINT,CC_CREDIT} from '../docs/prayer-print-data.mjs';
import {presentedPrayer,prayerSectionView} from '../docs/prayerbook.mjs';
const base=new URL('../app/src/main/assets/',import.meta.url),load=name=>{
 const raw=readFileSync(new URL(name,base));return {data:JSON.parse(raw),sha:createHash('sha256').update(raw).digest('hex')};
};
const sources=['prayerbook.json','prayerbook-translit-uk.json','prayerbook-reading-overrides.json','prayerbook-sections.json'].map(load);
const verified=verifyPrayerPrintAssets(...sources),totals={uk:1251,en:1057,cu:997,'cu-uk':997};
for(const lang of Object.keys(totals)){
 const model=buildPrayerPrintEdition(verified,{language:lang});
 assert.equal(model.groups.length,12);
 assert.equal(model.groups.flatMap(g=>g.entries).length,52);
 assert.equal(model.en,lang==='en');
 let count=0,sections=0;
 for(const g of model.groups)for(const p of g.entries){
  const original=verified.book.prayers.find(x=>x.id===p.id),variant=lang==='cu-uk'?{...original.languages.cu,...verified.lettering.byId.get(p.id)}:original.languages[lang];
  const view=presentedPrayer(p.id,lang,variant,verified.presentation,verified.lettering.sha);
  assert.equal(p.title,view.title);
  assert.deepEqual(p.sections.map(s=>s.id),verified.index.prayers[p.id][lang].map(s=>s.id));
  assert.deepEqual(p.sections.flatMap(s=>s.blocks),view.blocks.map(({type,text})=>({type,text})));
  count+=p.sections.reduce((n,s)=>n+s.blocks.length,0);sections+=p.sections.length;
 }
 assert.equal(count,totals[lang]);
 const expectedLicences=new Set(verified.book.prayers.map(p=>p.languages[lang==='cu-uk'?'cu':lang].source.license).filter(Boolean));
 for(const license of expectedLicences)assert.equal(model.credits.filter(c=>c===(license.includes('CC BY-SA 4.0')?CC_PRINT:license)).length,1);
 if([...expectedLicences].some(x=>x.includes('CC BY-SA 4.0')))assert.equal(model.credits.filter(c=>c===CC_CREDIT).length,1);
 assert(model.credits.length<=9,'Compact edition bibliography and required legal notices');
 assert(!model.credits.some(c=>/https?:\/\//.test(c)),'No visible raw URLs in printed bibliography');
 assert(!model.credits.some(c=>c.includes('Джерельне формулювання ·')||c.includes('Source wording ·')));
 const rule=buildPrayerPrintEdition(verified,{language:lang,scope:'rule',entryId:'evening-rule'}),entry=rule.groups[0].entries[0];
 assert.equal(rule.groups.length,1);assert.equal(rule.groups[0].entries.length,1);
 const section=entry.sections[1],specific=buildPrayerPrintEdition(verified,{language:lang,scope:'section',entryId:'evening-rule',sectionId:section.id});
 assert.deepEqual(specific.groups[0].entries[0].sections,[section]);
 assert.throws(()=>buildPrayerPrintEdition(verified,{language:lang,scope:'section',entryId:'evening-rule',sectionId:'not-a-real-section'}));
 console.log(lang,sections,'sections;',count,'exact blocks;',model.credits.length,'source paragraphs');
}
const bad=structuredClone(sources);bad[3].data.sourceSha256='0'.repeat(64);
assert.throws(()=>verifyPrayerPrintAssets(...bad));
const unavailable=structuredClone(verified);unavailable.book.prayers[0].languages.uk.source.shareable=false;
assert.throws(()=>buildPrayerPrintEdition(unavailable,{language:'uk'}));
console.log('PASS full/rule/section prayer PDF payload, complete exact text, deduplicated legal rights, invalid source fail-closed');
