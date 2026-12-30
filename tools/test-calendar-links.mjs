import assert from 'node:assert/strict';
import {gJdn,MAX_JDN,MIN_JDN} from '../docs/calendar-core.mjs';
import {dayHash,parseDay,nextFeasts} from '../docs/day-links.mjs';
for(const j of [MIN_JDN,MAX_JDN,gJdn(2028,2,29),gJdn(2027,1,7)])
  for(const style of ['julian','revised','gregorian'])assert.deepEqual(parseDay(dayHash(j,style)),{j,style});
assert.equal(parseDay('#date=2027-01-07').style,null);
assert.equal(parseDay('#date=2027-01-07&style=oops').style,null);
for(const v of ['#date=2027-02-29','#date=2027-01-07abc','#date=0000-01-01','#date=2027-01-07&date=2028-01-07'])assert.equal(parseDay(v),null);
assert.deepEqual(nextFeasts(MAX_JDN,MAX_JDN,()=>assert.fail(),()=>[]),[]);
assert.deepEqual(nextFeasts(98,101,j=>j,j=>[j===99?'Bright Week':'Test']).map(x=>x.e),[100,101]);
console.log('Day link round trips, legacy links and upcoming feast bounds passed');
