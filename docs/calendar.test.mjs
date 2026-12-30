import assert from 'node:assert/strict';
import fs from 'node:fs';
import {feastEvents,convertDate,gJdn,jdnToGreg,styleDate,styleJdn,mdays,easter,record} from './calendar-core.mjs';
const uk=JSON.parse(fs.readFileSync(new URL('./data/calendar.json',import.meta.url))),en=JSON.parse(fs.readFileSync(new URL('./data/calendar_en_2027.json',import.meta.url)));
assert.equal(Object.keys(en.fixed).length,366);
assert.deepEqual(styleDate(gJdn(2027,1,19),'julian'),[2027,1,6]);
assert.deepEqual(jdnToGreg(easter(2027,'julian')),[2027,5,2]);
assert.deepEqual(jdnToGreg(easter(2027,'gregorian')),[2027,3,28]);
for(const s of ['julian','revised','gregorian'])for(let y=2026;y<=2028;y++)for(let m=1;m<=12;m++)for(let d=1;d<=mdays(y,s)[m-1];d++){let j=styleJdn(y,m,d,s);assert.deepEqual(styleDate(j,s),[y,m,d]);for(const l of ['uk','en'])assert.ok(Array.isArray(record(j,s,l,uk,en).saints))}
assert.equal(record(gJdn(2027,1,19),'julian','uk',uk,en).art,'baptism');
console.log('Calendar data and date conversions verified');

assert.equal(convertDate(1900,2,29,'gregorian'),null);
assert.equal(convertDate(1900,2,29,'julian'),gJdn(1900,3,13));
assert.deepEqual(styleDate(convertDate(1582,10,4,'julian'),'gregorian'),[1582,10,14]);
assert.deepEqual(styleDate(convertDate(2800,3,1,'revised'),'gregorian'),[2800,2,29]);
for(const y of [1,325,1000,1582,1700,1800,1900,2000,2100,2800,9000,9998])for(const s of ['julian','revised','gregorian'])for(let m=1;m<=12;m++)for(let d=1;d<=mdays(y,s)[m-1];d++){const j=convertDate(y,m,d,s);if(j!==null)assert.deepEqual(styleDate(j,s),[y,m,d])}

// Verify first and last day of every month across all supported years.
let boundaryChecks=0;
for(const s of ['julian','revised','gregorian'])for(let y=1;y<=9999;y++)for(let m=1;m<=12;m++)for(const d of [1,mdays(y,s)[m-1]]){const j=convertDate(y,m,d,s);if(j===null)continue;assert.deepEqual(styleDate(j,s),[y,m,d]);boundaryChecks++}
assert.equal(boundaryChecks,719921);
console.log('Verified '+boundaryChecks+' calendar boundary round-trips');

// Check the shipped UI contract as well as calendar calculations.
const ui=fs.readFileSync(new URL('./calendar.mjs',import.meta.url),'utf8');
assert.ok(!ui.includes('<span class="expand">'));
assert.ok(ui.includes('class="artViewport"'));assert.ok(ui.includes('id="artPlus"'));assert.ok(ui.includes("btn('close','close'"));
assert.ok(ui.includes("style:read('style','julian')"));
const previewVersion=ui.match(/const PREVIEW_VERSION='([^']+)'/)[1];
assert.match(previewVersion,/^\d+\.\d+\.\d+-(alpha|beta|rc)\.\d+$/);
assert.equal(record(gJdn(2026,12,4),'julian','uk',uk,en).art,'presentation');
console.log('v'+previewVersion+' artwork and default calendar UI contract verified');

const events=feastEvents(2027,'julian');
assert.equal(events.length,22);
assert.deepEqual(jdnToGreg(events.find(e=>e.en==='Pascha').j),[2027,5,2]);
assert.deepEqual(jdnToGreg(events.find(e=>e.en==='Nativity of Christ').j),[2027,1,7]);
assert.deepEqual(jdnToGreg(events.find(e=>e.en==='Beginning of Great Lent').j),[2027,3,15]);
assert.deepEqual(jdnToGreg(feastEvents(2027,'revised').find(e=>e.en==='Nativity of Christ').j),[2027,12,25]);
assert.deepEqual(jdnToGreg(feastEvents(2027,'gregorian').find(e=>e.en==='Pascha').j),[2027,3,28]);
assert.equal(record(gJdn(2027,3,15),'julian','en',uk,en).moving,'Beginning of Great Lent');
assert.equal(record(styleJdn(2027,1,5,'julian'),'julian','en',uk,en).feast,'Eve of Theophany');
assert.equal(record(styleJdn(2027,9,1,'julian'),'julian','en',uk,en).feast,'Beginning of the Indiction · Church New Year');
assert.equal(record(styleJdn(2027,12,24,'julian'),'julian','en',uk,en).feast,'Eve of the Nativity of Christ (Christmas Eve)');
for(const y of [1,325,1582,1900,2027,2100,2800,9999])for(const s of ['julian','revised','gregorian']){let a=feastEvents(y,s);assert.ok(a.every(e=>jdnToGreg(e.j)[0]===y));assert.ok(a.every((e,i)=>!i||a[i-1].j<=e.j))}
console.log('Android v'+previewVersion+' feast catalogue and localized dates verified');

for(const s of ['julian','revised','gregorian'])for(const l of ['uk','en'])for(let y=2024;y<=2035;y++){for(const [k,n] of [[217,-43],[1114,-35],[330,-21],[401,-14]]){const a=record(easter(y,s)+n,s,l,uk,en),b=record(styleJdn(y,Math.floor(k/100),k%100,s),s,l,uk,en);assert.ok(a.movingCategory);assert.ok(b.fixedSaint);if(a.j!==b.j){assert.ok(a.related.some(r=>r.j===b.j));assert.ok(b.related.some(r=>r.j===a.j))}}}
const mary=record(gJdn(2027,4,18),'julian','uk',uk,en);assert.equal(mary.movingCategory,'Неділя 5-та Великого посту');assert.equal(mary.art,'mary_egypt');assert.equal(mary.related[0].j,gJdn(2027,4,14));assert.equal(mary.fasting,'Великий піст');
console.log('Verified four pairs of fixed/movable commemorations across 3 styles and 2 languages');
