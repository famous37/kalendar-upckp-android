import assert from 'node:assert/strict';
import {restoreCursor,serviceChoices} from '../docs/service-reader.mjs';
const c='2460000/1/uk';
const saved={context:c,office:4,progress:0.71,zoom:2};
assert.deepEqual(restoreCursor(saved,c),{office:4,progress:.71,zoom:2});
assert.deepEqual(restoreCursor(saved,'2460001/1/uk'),{office:0,progress:0,zoom:2});
assert.deepEqual(restoreCursor(saved,'2460000/1/en'),{office:0,progress:0,zoom:2});
assert.deepEqual(restoreCursor({context:c,office:9,progress:NaN,zoom:-1},c),{office:0,progress:0,zoom:0});
for(const lang of [0,1]){
  const choices=serviceChoices(2460000,(...args)=>args[lang],String,()=>'-');
  assert.equal((choices.match(/data-action="office:2460000:/g)||[]).length,3);
  assert(choices.includes(lang?'Choir director':'Реґент'));
}
