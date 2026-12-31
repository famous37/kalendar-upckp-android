import assert from 'node:assert/strict';
import {gJdn,MAX_JDN,MIN_JDN} from '../docs/calendar-core.mjs';
import {dayHash,parseDay,nextFeasts,calendarInputDate,favoriteOccurrences,favoriteMatches,favoriteDates} from '../docs/day-links.mjs';
for(const j of [MIN_JDN,MAX_JDN,gJdn(2028,2,29),gJdn(2027,1,7)])
  for(const style of ['julian','revised','gregorian'])assert.deepEqual(parseDay(dayHash(j,style)),{j,style});
assert.equal(parseDay('#date=2027-01-07').style,null);
assert.equal(parseDay('#date=2027-01-07&style=oops').style,null);
for(const v of ['#date=2027-02-29','#date=2027-01-07abc','#date=0000-01-01','#date=2027-01-07&date=2028-01-07'])assert.equal(parseDay(v),null);
assert.deepEqual(nextFeasts(MAX_JDN,MAX_JDN,()=>assert.fail(),()=>[]),[]);
assert.deepEqual(nextFeasts(98,101,j=>j,j=>[j===99?'Bright Week':'Test']).map(x=>x.e),[100,101]);
console.log('Day link round trips, legacy links and upcoming feast bounds passed');

// Calendar navigation should keep the same absolute day on input-style changes.
assert.deepEqual(calendarInputDate([2027,1,7],'gregorian','julian'),[2026,12,25]);
assert.deepEqual(calendarInputDate([2026,12,25],'julian','gregorian'),[2027,1,7]);
assert.deepEqual(calendarInputDate([2100,2,29],'gregorian','julian'),[2100,2,29]);
assert.deepEqual(calendarInputDate([2800,2,29],'gregorian','revised'),[2800,3,1]);

// The actual engine returns first matching dates; stub those known results
// so the saved-view logic is tested independently of generated TeaVM code.
const leapTransfer=gJdn(2027,2,28),fixedOnMovable=gJdn(2027,4,25);
const firstFor=(k,j)=>({'02-28':leapTransfer,'02-29':leapTransfer,'04-12':fixedOnMovable,
  'pascha:-7':fixedOnMovable,'12-31':gJdn(400,1,1)})[k]||0;
assert.ok(favoriteMatches('02-29',{j:leapTransfer},'02-28','gregorian',firstFor));
assert.ok(favoriteMatches('04-12',{j:fixedOnMovable},'pascha:-7','julian',firstFor));
assert.deepEqual(favoriteDates(['02-29','02-28'],leapTransfer,'gregorian',firstFor),[leapTransfer]);
assert.deepEqual(favoriteDates(['04-12','pascha:-7'],fixedOnMovable,'julian',firstFor),[fixedOnMovable]);
const first=gJdn(400,1,1),last=gJdn(400,12,31);
assert.deepEqual(favoriteOccurrences('12-31',first,'revised',firstFor),[first,last]);
assert.ok(favoriteMatches('12-31',{j:last},'pascha:0','revised',firstFor));
assert.deepEqual(favoriteDates(['unknown'],first,'revised',firstFor),[]);
console.log('Calendar input style conversion, leap transfer, collisions and double fixed-date bookmarks passed');
