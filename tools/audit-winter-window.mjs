// Verify the explicitly source-qualified 2027–2040 winter references in the actual
// compiled engine; corpus contents and source citations are separately reviewed.
import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import {resolve} from 'node:path';
import {pathToFileURL} from 'node:url';
const root=resolve(process.argv[2]||'docs'),src=resolve(process.argv[3]||'app/src/main/java/com/shlemko/upckpcalendar/WinterReferenceReadings.java');
const E=await import(pathToFileURL(resolve(root,'android-engine.mjs')));
const {gJdn,easter}=await import(pathToFileURL(resolve(root,'calendar-core.mjs')));
const {readingKeys}=await import(pathToFileURL(resolve(root,'scripture-reader.mjs')));
const data=n=>readFileSync(resolve(root,'data',n+'.json'),'utf8');
E.initialize(...['calendar','calendar_en_2027','lectionary_cycle'].map(data));
const pack={uk:JSON.parse(data('readings-uk')),en:JSON.parse(data('readings-en'))};
const rows=new Map();
for(const m of readFileSync(src,'utf8').matchAll(/new Entry\((\d{8}), CalendarStyle\.(JULIAN|REVISED_JULIAN), "([^"]+)", (?:true|false), ([^)]+)\)/g)){
 const d=m[1],s=m[2]==='JULIAN'?0:1,j=gJdn(+d.slice(0,4),+d.slice(4,6),+d.slice(6)),refs=[...m[4].matchAll(/"([^"]+)"/g)].map(x=>x[1]);
 assert(refs.length>=2&&refs.length%2===0);rows.set(j+':'+s,{source:m[3],refs});
}
assert.equal(rows.size,47);
const citationSignature=(lang,key)=>{
 const item=pack[lang].$chapters[key];
 assert(item,lang+' '+key);assert(Object.hasOwn(pack[lang],key),lang+' missing exact passage '+key);
 return item[0]+':'+key.match(/\d+:.+$/)[0];
};
let views=0,changed=0,references=0,gospelWidgets=0;
for(let y=2027;y<=2040;y++)for(let j=gJdn(y,1,1);j<gJdn(y+1,1,1);j++)for(let s=0;s<3;s++)for(const lang of ['uk','en']){
 const en=lang==='en',r=JSON.parse(E.details(j,s,lang)).rows,t=rows.get(j+':'+s);
 const header=r.findIndex(x=>x.kind==='heading'&&x.text.startsWith(en?'Reference readings · not a UOC-KP appointment':'Довідкові читання · не уставне призначення УПЦ КП'));
 assert.equal(header>=0,!!t,[y,j,s,lang].join('/'));
 views++;
 if(!t)continue;changed++;
 const note=r[header+1].text;
 assert(note.includes(en?'not a UOC-KP appointment':'не уставне призначення УПЦ КП'));
 assert(note.includes(t.source==='OCA'?(en?'Orthodox Church in America':'Православна Церква в Америці'):t.source==='UPCKP2019'?'2019':t.source));
 const actual=r.slice(header+2,header+2+t.refs.length).flatMap(x=>readingKeys(x.text));
 const expected=t.refs.flatMap(x=>readingKeys(x));
 assert.equal(actual.length,expected.length);
 assert.deepEqual(actual.map(x=>citationSignature(lang,x)),expected.map(x=>citationSignature('en',x)));
 references+=actual.length;
 assert(r.some(x=>x.text.includes(en?'follow your parish’s liturgical calendar':'за богослужбовим календарем парафії')));
 const widgets=JSON.parse(E.highlights(j,s,lang,4));
 assert(widgets.some(x=>x.includes(en?'not a UOC-KP appointment':'не уставне призначення УПЦ КП')));
 gospelWidgets++;
}
assert.equal(views,30684);assert.equal(changed,94);assert.equal(references,192);assert.equal(gospelWidgets,94);
let paschaViews=0;
// The two Eastern styles share the Orthodox Paschalion. For the audited
// years no Pascha falls on the fixed Annunciation itself.
for(let y=2027;y<=2040;y++)for(const s of [0,1])for(const lang of ['uk','en']){
 const j=easter(y,s===0?'julian':'revised'),en=lang==='en';
 const r=JSON.parse(E.details(j,s,lang)).rows;
 const readings=r.filter(x=>/^(?:Apostle:|Gospel:|Апостол:|Євангеліє:)/.test(x.text)).flatMap(x=>readingKeys(x.text));
 const expected=en?['Acts1:1-8','Jn1:1-17']:['Діян1:1-8','Ін1:1-17'];
 assert.deepEqual(readings,expected,[y,s,lang]);paschaViews++;
}
assert.equal(paschaViews,56);
console.log(JSON.stringify({views,sourceQualifiedViews:changed,references,gospelWidgets,paschaViews},null,2));
