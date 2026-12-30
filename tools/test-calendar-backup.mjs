import assert from 'node:assert/strict';
import {BACKUP_LIMIT,portable,parseBackup,encodeBackup,mergeBackup,applyBackup,snapshot,fullBackup} from '../docs/backup.mjs';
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
const old=fullBackup(storage);
assert.equal(old.version,2);
assert.deepEqual(old.daily,{minutes:480});
const v2={...source,version:2,
  settings:{...old.settings,style:'revised',theme:'black',language:'en',church:false,scale:135,
    order:[...old.settings.order].reverse(),hidden:['icons','personal'],evening:true,minutes:1170,decor:false,seasonal:true},
  daily:{enabled:true,minutes:540},alerts:{minutes:510,lead:3,great:true,fasts:false,bookmarks:false,personal:true}};
assert.deepEqual(parseBackup(encodeBackup(v2)),v2);
const extended={...v2,alerts:{...v2.alerts,memorial:true,gospel:true,namedays:true,parish:'02-29'}};
assert.deepEqual(parseBackup(encodeBackup(extended)),extended);
assert.throws(()=>parseBackup(bytes({...extended,alerts:{...extended.alerts,parish:'02-30'}})));
assert.throws(()=>parseBackup(textBytes(JSON.stringify(v2).replace('"lead":3','"lead":1,"lead":3'))));
for(const bad of [{version:1},{version:3},{settings:null},{alerts:null},{daily:null},
  ...[{style:'bad'},{church:'true'},{scale:82},{minutes:-1},{hidden:['icons','icons']},{order:[]},{language:'ua'},{widget:5}]
    .map(p=>({settings:{...v2.settings,...p}})),
  ...[{minutes:1440},{enabled:'true'},{minutes:0.5},{permission:true}].map(p=>({daily:{...v2.daily,...p}})),
  ...[{lead:2},{great:false,personal:false},{personal:1},{minutes:1440}].map(p=>({alerts:{...v2.alerts,...p}}))])
  assert.throws(()=>parseBackup(bytes({...v2,...bad})));
const next=mergeBackup(local,v2);
assert(applyBackup(storage,snapshot(storage),next));
assert.deepEqual(fullBackup(storage).daily,old.daily);
assert.deepEqual(fullBackup(storage).settings,old.settings);
assert.deepEqual(fullBackup(storage).alerts,old.alerts);
const same=mergeBackup(snapshot(storage).data,v2),stale=snapshot(storage);
assert.equal(same.added+same.bookmarks,0);
assert(applyBackup(storage,stale,same,{daily:true}));
assert(!applyBackup(storage,stale,same,{daily:true}));
assert.deepEqual(fullBackup(storage).daily,v2.daily);
assert.deepEqual(fullBackup(storage).alerts,old.alerts);
const failLater={...storage,setItem:(key,val)=>{if(key==='upckp_alerts_v2')throw Error('quota');storage.setItem(key,val)}};
assert.throws(()=>applyBackup(failLater,snapshot(storage),same,{settings:true,alerts:true}));
assert.deepEqual(fullBackup(storage).settings,old.settings);
assert(applyBackup(storage,snapshot(storage),same,{settings:true,alerts:true}));
assert.deepEqual(fullBackup(storage).settings,v2.settings);
assert.deepEqual(fullBackup(storage).alerts,v2.alerts);
assert(!data.has('upckp_daily_reminder'));
assert(!('hideDiet' in old.settings)&&!('parish_date' in old.settings));
const parishCopy={...extended,settings:{...v2.settings,hideDiet:true,parish_date:229},
  alerts:{...extended.alerts,parish:'12-25'}};
assert.equal(Object.keys(parishCopy.settings).length,13);
for(const base of [old.settings,v2.settings]){
  for(const optional of [{},{hideDiet:false},{parish_date:0},{parish_date:1231},{hideDiet:true,parish_date:229}]){
    const copy={...v2,settings:{...base,...optional}};
    assert.deepEqual(parseBackup(encodeBackup(copy)),copy);
  }
}
for(const invalid of [
  ...[null,0,1,'false',[],{}].map(hideDiet=>({hideDiet})),
  ...[null,false,'229','02-29',-101,1,100,132,200,230,431,631,931,1131,1232,1301,2.29,20270228].map(parish_date=>({parish_date})),
  {decor:true},{seasonal:false},{hide_diet:true},{parishDate:229},{parish_date:229,hideDiet:true,unknown:1}
]){
  const bad={...v2,settings:{...old.settings,...invalid}};
  assert.throws(()=>parseBackup(bytes(bad)));
  assert.throws(()=>encodeBackup(bad));
}
assert.throws(()=>parseBackup(textBytes(JSON.stringify(parishCopy).replace('"parish_date":229','"parish_date":0,"parish_date":229'))));
const withParish=mergeBackup(snapshot(storage).data,parishCopy);
const first=snapshot(storage);
assert.throws(()=>applyBackup(failLater,first,withParish,{settings:true,alerts:true}));
assert(!data.has('upckp_hide_diet')&&!data.has('upckp_parish_date'));
assert(applyBackup(storage,first,withParish,{alerts:true}));
assert(!data.has('upckp_hide_diet')&&!data.has('upckp_parish_date'));
assert(applyBackup(storage,snapshot(storage),withParish,{settings:true}));
assert.equal(data.get('upckp_hide_diet'),'true');
assert.equal(data.get('upckp_parish_date'),'229');
assert.equal(fullBackup(storage).alerts.parish,'12-25');
assert.deepEqual(fullBackup(storage).settings,parishCopy.settings);
// Old backups must not clear values. Explicit false and zero do clear them.
assert(applyBackup(storage,snapshot(storage),same,{settings:true}));
assert.equal(fullBackup(storage).settings.parish_date,229);
assert.equal(fullBackup(storage).settings.hideDiet,true);
const cleared=mergeBackup(snapshot(storage).data,{...v2,settings:{...v2.settings,hideDiet:false,parish_date:0}});
for(const [key,value] of [['upckp_parish_date','1231'],['upckp_hide_diet','false']]){
  const prev=snapshot(storage);storage.setItem(key,value);
  assert(!applyBackup(storage,prev,cleared,{settings:true}));
}
assert(applyBackup(storage,snapshot(storage),cleared,{settings:true}));
assert.equal(fullBackup(storage).settings.parish_date,0);
assert.equal(fullBackup(storage).settings.hideDiet,false);
storage.setItem('upckp_hide_diet','"true"');storage.setItem('upckp_parish_date','230');
assert(!('hideDiet' in fullBackup(storage).settings)&&!('parish_date' in fullBackup(storage).settings));
console.log('Calendar backups v1/v2, selective restore, validation and rollback passed');

if(process.argv.includes('--browser')){
  const {createRequire}=await import('node:module'),{readFileSync}=await import('node:fs');
  const {chromium}=createRequire(import.meta.url)('playwright');
  const browser=await chromium.launch({executablePath:process.env.CHROMIUM_PATH});
  try{
    for(const lang of ['uk','en']){
      const page=await browser.newPage({viewport:{width:320,height:720}});
      page.setDefaultTimeout(6000);
      page.on('pageerror',err=>{throw err});
      await page.route('**/*',route=>{
        const file=new URL(route.request().url()).pathname.slice(1);
        if(!file)return route.fulfill({contentType:'text/html',body:'<!doctype html><meta charset="utf-8"><link rel="stylesheet" href="/calendar.css"><link rel="stylesheet" href="/personal.css"><dialog id="dialog"></dialog>'});
        if(!/^[a-z-]+\.(mjs|css)$/.test(file))return route.abort();
        return route.fulfill({contentType:file.endsWith('.css')?'text/css':'text/javascript',body:readFileSync(new URL('../docs/'+file,import.meta.url))});
      });
      await page.goto('http://calendar.test/');
      await page.evaluate(async lang=>{
        const {showBackup}=await import('/backup.mjs'),d=document.querySelector('dialog');
        const esc=s=>s.replaceAll('&','&amp;').replaceAll('<','&lt;');
        showBackup({state:{},tr:(u,e)=>lang==='uk'?u:e,esc,open:(title,html)=>{
          d.innerHTML='<div class="dialog-body">'+html+'</div>';d.showModal();
        },render:()=>{},toast:()=>{},applySettings:s=>{window.display=s}});
      },lang);
      const upload=async json=>{
        await page.locator('#backupFile').setInputFiles({name:'copy.json',mimeType:'application/json',buffer:Buffer.from(JSON.stringify(json))});
        await page.waitForSelector('[data-backup=cancel]');
      };
      const incoming={...parishCopy,entries:[person('q','<img id=private> Ірина')]};
      await upload(incoming);
      assert.equal(await page.locator('#private').count(),0);
      const preview=await page.locator('#localBackup').innerText();
      assert(preview.includes('29.02')&&preview.includes('25.12'));
      assert(preview.includes(lang==='uk'?'Відомості про їжу приховано':'Dietary details hidden'));
      assert(await page.evaluate(()=>{const box=document.querySelector('.dialog-body');return box.scrollWidth<=box.clientWidth+1}));
      assert.deepEqual(await page.locator('[data-restore]').evaluateAll(nodes=>nodes.map(n=>n.checked)),[true,false,false,false]);
      await page.click('[data-backup=cancel]');
      assert.equal(await page.evaluate(()=>localStorage.length),0);
      await upload(incoming);await page.click('[data-backup=apply]');
      assert.equal(await page.evaluate(()=>localStorage.length),2);
      await upload(incoming);
      for(const key of ['settings','alerts','daily'])await page.check('[data-restore='+key+']');
      await page.click('[data-backup=apply]');
      assert.deepEqual(await page.evaluate(()=>window.display),incoming.settings);
      const download=page.waitForEvent('download');
      await page.click('[data-backup=export]');
      assert.deepEqual(parseBackup(readFileSync(await (await download).path())),incoming);
      await upload(local);
      assert.equal(await page.locator('[data-restore]').count(),0);
      await page.click('[data-backup=apply]');
      assert.deepEqual(await page.evaluate(()=>JSON.parse(localStorage.getItem('upckp_daily_v2'))),incoming.daily);
      await page.close();
    }
    console.log('Backup UI, v1 merge, private data and v2 round trip passed in Chromium (UK, EN)');
  }finally{await browser.close()}
}
