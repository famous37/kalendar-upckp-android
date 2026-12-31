import assert from 'node:assert/strict';
import fs from 'node:fs';
import {aboutText,aboutHtml,validateSourceRegister,sourcesHtml,stagesHtml,artworkCreditsHtml,printCreditsHtml,sourceFallbackHtml,notices} from '../docs/source-register.mjs';
import {titleEn,artistEn} from '../docs/gallery.mjs';
const root=new URL('../',import.meta.url);
const read=p=>fs.readFileSync(new URL(p,root),'utf8');
const data=validateSourceRegister(JSON.parse(read('app/src/main/assets/source-register.json')));
const art=JSON.parse(read('app/src/main/assets/art/credits.json'));
for(const lang of ['uk','en']){
 const xml=read('app/src/main/res/values'+(lang==='en'?'-en':'')+'/strings.xml');
 for(const key of ['summary','features','traditions','dedication','credit']){
  const name=key==='dedication'?key:key==='credit'?'developer_credit':'about_'+key;
  assert.equal(xml.match(new RegExp('<string name="'+name+'">([^<]*)</string>'))[1],aboutText[lang][key]);
 }
 const about=aboutHtml(lang,'4.3.0-test');
 assert.ok(about.includes('data-action="sourceRegister"'));
 assert.ok(about.includes('privacy-calendar.html#'+lang));
 assert.ok(!/HPLT|OPUS|Editorial review is ongoing|Триває редакційна перевірка/.test(about));
 const source=sourcesHtml(data,lang);
 assert.equal((source.match(/target="_blank"/g)||[]).length,data.groups.reduce((n,g)=>n+g.links.length,0));
 assert.equal((stagesHtml(data,lang).match(/target="_blank"/g)||[]).length,data.lifeStages.length);
 assert.equal((artworkCreditsHtml(art,lang,titleEn,artistEn).match(/<summary>/g)||[]).length,art.length);
 assert.equal((printCreditsHtml(data,lang).match(/<summary>/g)||[]).length,35);
 for(const key of Object.keys(notices))assert.ok(sourceFallbackHtml(lang).includes('sourceNotice:'+key));
}
let bad=structuredClone(data);bad.groups[0].links[0].url='javascript:alert(1)';assert.throws(()=>validateSourceRegister(bad));
bad=structuredClone(data);bad.groups[0].title.en='';assert.throws(()=>validateSourceRegister(bad));
bad=structuredClone(data);bad.printArt[0].entries=[];assert.throws(()=>validateSourceRegister(bad));
bad=structuredClone(data);bad.groups=bad.groups.filter(g=>g.id!=='fasting');assert.throws(()=>validateSourceRegister(bad));
console.log('Android/web About parity, bilingual source render and malformed registry rejection passed');
