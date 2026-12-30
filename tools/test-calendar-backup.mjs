import assert from 'node:assert/strict';
import {BACKUP_LIMIT,portable,parseBackup,encodeBackup,mergeBackup,applyBackup,snapshot} from '../docs/backup.mjs';
const person=(id,name)=>({id,name,type:'health',saint:'',jdn:0,style:'gregorian'});
const local=portable([person('a','Богдан')],['1-7','02-29','pascha:canon']);
const source=portable([person('a','Other'),person('b','Богдан'),person('c','Ірина')],['01-07','pascha:0','pascha:0']);
assert.deepEqual(parseBackup(encodeBackup(source)),source);
const plan=mergeBackup(local,source);
assert.deepEqual([plan.added,plan.bookmarks,plan.duplicates,plan.conflicts],[1,1,1,1]);
assert.equal(plan.data.entries[0].name,'Богдан');
assert.equal(local.entries.length,1);
assert.equal(mergeBackup(plan.data,source).added,0);
for(const key of ['0-7','04-31','pascha:64','pascha:-78','not-a-date','pascha:canon '])
  assert.throws(()=>portable([],[key]));
const bytes=data=>new TextEncoder().encode(JSON.stringify(data));
const textBytes=text=>new TextEncoder().encode(text);
const raw=JSON.stringify(local);
assert.throws(()=>parseBackup(textBytes(raw.replace('"version":1','"version":1.00000000000000001'))));
assert.throws(()=>parseBackup(textBytes(raw.replace('"jdn":0','"jdn":1e-999'))));
assert.throws(()=>parseBackup(textBytes(raw.replace('"version":1','"version":2,"version":1'))));
assert.throws(()=>parseBackup(textBytes(raw.replace('"name":','"name":"Other","name":'))));
const quoted=portable([person('q','Name "a": "б" \\ :')],[]);
assert.deepEqual(parseBackup(encodeBackup(quoted)),quoted);
const spaced=parseBackup(bytes({...local,entries:[person('spaced',' Богдан ')]}));
assert.equal(mergeBackup(local,spaced).duplicates,1);
for(const bad of [{...source,version:2},{...source,unknown:1},{...local,entries:[person('!','A')]},
  {...local,entries:[person('x','A'),person('x','B')]},{...local,entries:[{...person('x','A'),extra:1}]},
  {...local,entries:[{...person('x','A'),jdn:2450000}]},{...source,favourites:Array(513).fill('01-01')}])
  assert.throws(()=>parseBackup(bytes(bad)));
assert.throws(()=>parseBackup(new Uint8Array(BACKUP_LIMIT+1)));
assert.throws(()=>parseBackup(new Uint8Array([255,254])));
const full=portable(Array.from({length:500},(_,i)=>person('id'+i,'Name'+i)),[]);
assert.throws(()=>mergeBackup(local,full));
const data=new Map(),storage={
  getItem:key=>data.get(key)??null,
  setItem:(key,val)=>data.set(key,val),
  removeItem:key=>data.delete(key)
};
const before=snapshot(storage),initial=mergeBackup(before.data,local);
const limited={...storage,setItem:(k,v)=>{if(k==='upckp_personal_v1')throw Error('quota');storage.setItem(k,v)}};
assert.throws(()=>applyBackup(limited,before,initial));
assert.equal(data.size,0);
assert.equal(applyBackup(storage,before,initial),true);
assert.equal(applyBackup(storage,before,initial),false);
assert.deepEqual(snapshot(storage).data,local);
console.log('Calendar backup tests passed');
