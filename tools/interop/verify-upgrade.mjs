// Use extracted official previews. No user files, network access or browser storage.
import assert from 'node:assert/strict';
import {resolve} from 'node:path';
import {pathToFileURL} from 'node:url';
const [prior,current]=process.argv.slice(2);
assert(prior&&current,'Pass paths to the alpha.2 and alpha.3 previews');
const load=dir=>import(pathToFileURL(resolve(dir,'backup.mjs')));
const old=await load(prior),now=await load(current);
const copy=(map,fail)=>({
  getItem:k=>map.get(k)??null,
  setItem(k,v){if(k===fail)throw Error('Quota');map.set(k,v)},
  removeItem:k=>map.delete(k)
});
for(const size of [0,1,5,500]){
  const entries=Array.from({length:size},(_,i)=>{
    const type=['health','repose','nameday','nameday','nameday'][i%5];
    return {id:'test_'+i,type,name:'Тест “A” '+i,saint:type==='nameday'?'Святий '+i:'',
      style:type==='nameday'?['julian','revised','gregorian'][i%5-2]:'gregorian',
      jdn:type==='health'?0:2461831+i};
  });
  const original=old.portable(entries,['02-29','1-7','pascha:0','pascha:canon']);
  const bytes=old.encodeBackup(original);
  const imported=now.parseBackup(bytes);
  assert.deepEqual(imported,original);
  const fields=new Map([['upckp_lang','"en"'],['upckp_style','"revised"'],['upckp_parish_date','229']]);
  const target=copy(fields),before=now.snapshot(target),settings=now.fullBackup(target).settings;
  const plan=now.mergeBackup(before.data,imported);
  const initial=new Map(fields);
  if(size){
    assert.throws(()=>now.applyBackup(copy(fields,'upckp_personal_v1'),before,plan),/Quota/);
    assert.deepEqual(fields,initial);
  }
  assert(now.applyBackup(target,before,plan));
  assert.deepEqual(now.snapshot(target).data,original);
  const restored=now.parseBackup(now.encodeBackup(now.fullBackup(target)));
  assert.equal(restored.version,2);
  assert.deepEqual(restored.settings,settings);
  assert.deepEqual(restored.entries,entries);
  assert.deepEqual(restored.favourites,original.favourites);
  const repeat=now.mergeBackup(now.snapshot(target).data,imported);
  assert.equal(repeat.added+repeat.bookmarks+repeat.conflicts,0);
  assert.throws(()=>now.parseBackup(bytes.slice(0,bytes.length-1)));
  assert.deepEqual(now.snapshot(target).data,original);
  console.log('Restored',size,'entries and',original.favourites.length,'favourites without duplicates');
}
