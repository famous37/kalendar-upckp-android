import assert from 'node:assert/strict';
import fs from 'node:fs';
import {convertDate,gJdn,jdnToGreg,styleDate,styleJdn,mdays,easter,record} from './calendar-core.mjs';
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
assert.ok(ui.includes('class="art-dismiss" data-action="close"'));
assert.ok(ui.includes("style:read('style','julian')"));
assert.ok(ui.includes('4.1.0-beta.10'));
assert.equal(record(gJdn(2026,12,4),'julian','uk',uk,en).art,'presentation');
console.log('Beta 10 artwork and default calendar UI contract verified');
