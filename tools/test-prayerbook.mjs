import assert from 'node:assert/strict';
import {existsSync,readFileSync} from 'node:fs';
import {createHash} from 'node:crypto';
import {validatePrayerbook,validatePrayerbookTransliteration,visibleTitle,searchPrayers,prayerShareText,validatePrayerPresentation,presentedPrayer,validatePrayerSections,prayerSectionView} from '../docs/prayerbook.mjs';
import {groupFiles,optionalPaths} from '../docs/offline-packs.mjs';

// Structural data only: these tokens are not prayers or liturgical material.
const edition=(title,text,shareable=true)=>({title,blocks:[{type:'heading',text:'SECTION'},{type:'rubric',text:'RUBRIC'},{type:'text',text}],source:{title:'TEST SOURCE',edition:'TEST EDITION',locator:'TEST LOCATOR',url:'https://example.com',rights:'TEST RIGHTS',method:'TEST METHOD',shareable}});
const data={version:1,categories:[{id:'one',uk:'1',en:'One'},{id:'two',uk:'2',en:'Two'}],prayers:[
 {id:'a',category:'one',languages:{uk:edition('TEST УКА','BODY УКБ'),cu:edition('TEST СЛА','А́БВ'),en:edition('TEST ENA','BODY ENB')}},
 {id:'b',category:'two',languages:{uk:edition('TEST УКВ','BODY УКГ',false)}}
]};
assert.equal(validatePrayerbook(data),data);
assert.equal(visibleTitle(data.prayers[0],'en','uk').title,'TEST ENA');
assert.deepEqual(visibleTitle(data.prayers[1],'cu','en'),{title:'TEST УКВ',language:'uk',available:false});
assert.deepEqual(searchPrayers(data,'one','cu','абв').map(p=>p.id),['a']);
assert.deepEqual(searchPrayers(data,'all','en','укг'),[]);
assert.deepEqual(searchPrayers(data,'all','en','укв').map(p=>p.id),['b']);
assert.deepEqual(searchPrayers(data,'two','en','').map(p=>p.id),['b']);
assert.equal(prayerShareText(data.prayers[0].languages.uk),'TEST УКА\n\nSECTION\n\nRUBRIC\n\nBODY УКБ');
assert.equal(prayerShareText(data.prayers[1].languages.uk),'');
for(const mutate of [
 d=>d.version=2,d=>d.prayers[0].category='missing',d=>d.prayers[1].id='a',d=>d.prayers[0].languages.fr=edition('X','Y'),
 d=>d.prayers[0].languages.uk.blocks=[],d=>d.prayers[0].languages.uk.source.url='javascript:alert(1)',d=>delete d.prayers[0].languages.uk.source.rights,
 d=>d.prayers[0].languages.uk.source.shareable='true',d=>d.prayers[0].languages.uk.title=''
]){
 const copy=structuredClone(data);mutate(copy);assert.throws(()=>validatePrayerbook(copy));
}
const core=['./prayerbook.mjs','./data/prayerbook.json','./data/prayerbook-translit-uk.json','./data/prayerbook-reading-overrides.json','./data/prayerbook-rights.md'];
assert.deepEqual(groupFiles(core,[{id:'test'}],['print-art/test.webp']).core,core);
assert.deepEqual(optionalPaths('art',core,core),[]);
console.log('PASS prayerbook structural validation, language isolation, missing editions, search and allowed sharing');

// Structural script-view tokens only, never prayer text.
const sha='a'.repeat(64), script={version:1,sourceSha256:sha,method:{uk:'METHOD UK',en:'METHOD EN'},rights:{uk:'RIGHTS UK',en:'RIGHTS EN'},prayers:[
 {id:'a',title:'LETTER TITLE',blocks:[{type:'heading',text:'LETTER HEADING'},{type:'rubric',text:'LETTER RUBRIC'},{type:'text',text:'LETTER BODY'}]}
]};
assert.equal(validatePrayerbookTransliteration(script,data,sha),script);
const lettering={data:script,byId:new Map(script.prayers.map(p=>[p.id,p]))};
assert.equal(visibleTitle(data.prayers[0],'cu','uk',lettering).title,'LETTER TITLE');
assert.equal(visibleTitle(data.prayers[0],'uk','uk',lettering).title,'TEST УКА');
assert.deepEqual(searchPrayers(data,'one','cu','letter body',lettering).map(p=>p.id),['a']);
assert.deepEqual(searchPrayers(data,'one','cu','абв letter',lettering).map(p=>p.id),['a']);
assert.deepEqual(searchPrayers(data,'all','uk','letter body',lettering),[]);
assert.deepEqual(searchPrayers(data,'all','en','letter body',lettering),[]);
assert.equal(data.prayers[0].languages.cu.title,'TEST СЛА');
const letterEdition={...data.prayers[0].languages.cu,title:script.prayers[0].title,blocks:script.prayers[0].blocks};
const shared=prayerShareText(letterEdition,{label:'TRANSLITERATION NOT TRANSLATION',method:'METHOD',rights:'RIGHTS'});
assert.equal(shared,'LETTER TITLE\n\nLETTER HEADING\n\nLETTER RUBRIC\n\nLETTER BODY');
assert.ok(!shared.includes('А́БВ'));
for(const mutate of [
 d=>d.sourceSha256='b'.repeat(64),d=>d.prayers=[],d=>d.prayers.push(d.prayers[0]),
 d=>d.prayers[0].id='b',d=>d.prayers[0].blocks.pop(),d=>d.prayers[0].blocks[1].type='text',
 d=>d.prayers[0].blocks[1].text='',d=>d.prayers[0].title='\ufffd',d=>delete d.method.en
]){const copy=structuredClone(script);mutate(copy);assert.throws(()=>validatePrayerbookTransliteration(copy,data,sha))}
console.log('PASS source-bound transliteration validation, immutable originals, chosen title/search and labelled sharing');
const installed=new URL('../app/src/main/assets/prayerbook.json',import.meta.url);
if(existsSync(installed)){
 const raw=readFileSync(installed),book=validatePrayerbook(JSON.parse(raw.toString('utf8')));
 const counts={uk:0,cu:0,en:0};
 for(const p of book.prayers)for(const l of ['uk','cu','en']){
  const expected=visibleTitle(p,l),v=p.languages[l];
  assert.equal(expected.available,Boolean(v));
  assert(searchPrayers(book,p.category,l,expected.title).some(row=>row.id===p.id));
  if(v)counts[l]++;
 }
 for(const count of Object.values(counts))assert(count>0);
 console.log('PASS installed prayerbook:',book.prayers.length,'prayers,',book.categories.length,'categories, editions',counts);
 const derivative=new URL('../app/src/main/assets/prayerbook-translit-uk.json',import.meta.url);
 if(existsSync(derivative)){
  const d=validatePrayerbookTransliteration(JSON.parse(readFileSync(derivative,'utf8')),book,createHash('sha256').update(raw).digest('hex'));
  const alt={data:d,byId:new Map(d.prayers.map(p=>[p.id,p]))};
  for(const p of book.prayers.filter(p=>p.languages.cu)){
   const v=alt.byId.get(p.id);assert.equal(visibleTitle(p,'cu','uk',alt).title,v.title);
   assert(searchPrayers(book,p.category,'cu',v.title,alt).some(row=>row.id===p.id));
  }
  console.log('PASS installed lettering:',d.prayers.length,'texts,',d.prayers.reduce((n,p)=>n+p.blocks.length,0),'source-aligned blocks');
 }
}

const overridesPath=new URL('../app/src/main/assets/prayerbook-reading-overrides.json',import.meta.url);
if(existsSync(overridesPath)){
 const raw=readFileSync(installed),b=validatePrayerbook(JSON.parse(raw)),dRaw=readFileSync(new URL('../app/src/main/assets/prayerbook-translit-uk.json',import.meta.url)),d=JSON.parse(dRaw);
 const originalHash=createHash('sha256').update(raw).digest('hex'),derivedHash=createHash('sha256').update(dRaw).digest('hex');
 const patch=validatePrayerPresentation(JSON.parse(readFileSync(overridesPath)),b,originalHash);
 assert.equal(patch.translitSha256,derivedHash);
 let views=0,changed=0;
 for(const p of b.prayers)for(const lang of ['uk','en','cu','cu-uk']){
  const v=lang==='cu-uk'?{...p.languages.cu,...d.prayers.find(x=>x.id===p.id)}:p.languages[lang],view=presentedPrayer(p.id,lang,v,patch,derivedHash);
  assert.deepEqual(view.blocks.filter(x=>x.type==='text').map(x=>x.text),v.blocks.filter(x=>x.type==='text').map(x=>x.text));
  if(patch.prayers[p.id]?.[lang]){assert.notEqual(view,v);changed++;}
  const share=prayerShareText(view,lang==='cu-uk'?{changed:'Changed lettering'}:null,lang==='cu-uk'?'cu':lang);
  assert(share.startsWith([view.title,...view.blocks.map(x=>x.text)].join('\n\n')));
  if((lang==='cu'||lang==='cu-uk')&&v.source.license)assert(share.endsWith(v.source.license));
  else assert.equal(share,[view.title,...view.blocks.map(x=>x.text)].join('\n\n'));
  views++;
 }
 console.log('PASS',views,'presentations preserving all sacred text;',changed,'exact matched overrides; legal sharing only');
}

const sectionsPath=new URL('../app/src/main/assets/prayerbook-sections.json',import.meta.url);
if(existsSync(sectionsPath)){
 const raw=readFileSync(installed),book=validatePrayerbook(JSON.parse(raw)),sha=createHash('sha256').update(raw).digest('hex');
 const dr=readFileSync(new URL('../app/src/main/assets/prayerbook-translit-uk.json',import.meta.url)),d=validatePrayerbookTransliteration(JSON.parse(dr),book,sha),letters={data:d,sha:createHash('sha256').update(dr).digest('hex'),byId:new Map(d.prayers.map(p=>[p.id,p]))};
 const pr=readFileSync(overridesPath),presentation=validatePrayerPresentation(JSON.parse(pr),book,sha),presSha=createHash('sha256').update(pr).digest('hex');
 const sections=validatePrayerSections(JSON.parse(readFileSync(sectionsPath)),book,sha,letters,presentation,presSha);
 let views=0,pages=0,blocks=0;
 for(const p of book.prayers)for(const [key,rows] of Object.entries(sections.prayers[p.id])){
  const edition=key==='cu-uk'?{...p.languages.cu,...letters.byId.get(p.id)}:p.languages[key];
  const whole=presentedPrayer(p.id,key,edition,presentation,letters.sha),expected=whole.blocks.map((b,i)=>({...b,index:b.index??i}));
  const sliced=rows.flatMap(s=>{
    const view=prayerSectionView(whole,s);assert.equal(view.title,s.title);assert(view.blocks.length>0);
    const payload=prayerShareText(view,key==='cu-uk'?{changed:'Changed lettering'}:null,key==='cu-uk'?'cu':key);
    assert(payload.startsWith([s.title,...view.blocks.map(b=>b.text)].join('\n\n')));return view.blocks;
  });
  assert.deepEqual(sliced,expected,'Every visible block occurs exactly once: '+p.id+'/'+key);
  views++;pages+=rows.length;blocks+=sliced.length;
 }
 const bad=structuredClone(sections);bad.prayers[book.prayers[0].id].uk[0].end++;
 assert.throws(()=>validatePrayerSections(bad,book,sha,letters,presentation,presSha));
 assert.throws(()=>validatePrayerSections(sections,book,sha,letters,presentation,'0'.repeat(64)));
 console.log('PASS verified sections: '+views+' views, '+pages+' pages, '+blocks+' visible blocks with no omission or duplication');
}
