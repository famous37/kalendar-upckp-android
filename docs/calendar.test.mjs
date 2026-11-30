import assert from 'node:assert/strict';
import fs from 'node:fs';
import {gJdn,jdnToGreg,styleDate,styleJdn,mdays,easter,record} from './calendar-core.mjs';
const uk=JSON.parse(fs.readFileSync(new URL('./data/calendar.json',import.meta.url))),en=JSON.parse(fs.readFileSync(new URL('./data/calendar_en_2027.json',import.meta.url)));
assert.equal(Object.keys(en.fixed).length,366);
assert.deepEqual(styleDate(gJdn(2027,1,19),'julian'),[2027,1,6]);
assert.deepEqual(jdnToGreg(easter(2027,'julian')),[2027,5,2]);
assert.deepEqual(jdnToGreg(easter(2027,'gregorian')),[2027,3,28]);
for(const s of ['julian','revised','gregorian'])for(let y=2026;y<=2028;y++)for(let m=1;m<=12;m++)for(let d=1;d<=mdays(y,s)[m-1];d++){let j=styleJdn(y,m,d,s);assert.deepEqual(styleDate(j,s),[y,m,d]);for(const l of ['uk','en'])assert.ok(Array.isArray(record(j,s,l,uk,en).saints))}
assert.equal(record(gJdn(2027,1,19),'julian','uk',uk,en).art,'baptism');
console.log('Calendar data and date conversions verified');
