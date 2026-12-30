import assert from 'node:assert/strict';
import {createRequire} from 'node:module';
import {readFileSync} from 'node:fs';
import {createPersonal,personalDates,readCivil,validPersonalList} from '../docs/personal.mjs';
import {gJdn,styleJdn,MAX_JDN,MIN_JDN} from '../docs/calendar-core.mjs';

const departure=readCivil('2024-12-30');
const repose={id:'1',name:'Марія',type:'repose',saint:'',jdn:departure,style:'gregorian'};
const saint={id:'2',name:'Василь',type:'nameday',saint:'Василій',style:'julian',jdn:gJdn(2026,1,14)};
const health={id:'3',name:'Дмитро',type:'health',saint:'',jdn:0,style:'gregorian'};
assert(validPersonalList([health,saint,repose]));
assert(validPersonalList([{...repose,jdn:0}]));
for(const list of [null,{},[null],[repose,repose],[{...saint,style:'x'}],[{...saint,saint:' '}],
  [{...health,jdn:departure}],[{...repose,jdn:-1}],[{...repose,name:' '}],[{...repose,name:'a'.repeat(101)}],
  Array.from({length:501},(_,i)=>({...health,id:String(i)}))])assert(!validPersonalList(list));
for(const bad of ['0000-01-01','2100-02-29','2026-04-31','2026-07-00','2026-13-01','2026-01-01T00:00',''])assert.equal(readCivil(bad),0);
assert.equal(readCivil('0001-01-01'),MIN_JDN);
assert.deepEqual(personalDates(repose,departure),[
  {kind:'3',j:gJdn(2025,1,1)},{kind:'9',j:gJdn(2025,1,7)},
  {kind:'40',j:gJdn(2025,2,7)},{kind:'anniversary',j:gJdn(2025,12,30)}]);
assert.equal(personalDates({...repose,jdn:gJdn(2024,2,29)},gJdn(2025,1,1)).at(-1).j,gJdn(2025,2,28));
assert.equal(personalDates({...repose,jdn:gJdn(2024,2,29)},gJdn(2027,3,1)).at(-1).j,gJdn(2028,2,29));
assert.deepEqual(personalDates({...repose,jdn:MAX_JDN},MAX_JDN),[]);
assert.equal(personalDates(saint,gJdn(2100,12,1))[0].j,gJdn(2101,1,15));
assert.equal(personalDates({...saint,jdn:styleJdn(2024,2,29,'julian')},gJdn(2025,1,1))[0].j,styleJdn(2025,2,28,'julian'));
assert.deepEqual(personalDates(health,departure),[]);
const api=createPersonal({tr:uk=>uk});
assert.deepEqual(api.onDay(departure),[]); // unavailable storage must not break the main page
globalThis.localStorage={getItem:()=>JSON.stringify([saint,health,repose])};
assert.deepEqual(api.onDay(departure),[]);
assert.deepEqual(api.onDay(departure+2),['3-й день · Марія']);
assert.deepEqual(api.onDay(gJdn(2027,1,14)),['Іменини · Василь']);
assert.deepEqual(api.onDay(gJdn(2027,12,30)),['Роковини · Марія']);
globalThis.localStorage.getItem=()=>'{';
assert.deepEqual(api.onDay(departure),[]);
delete globalThis.localStorage;
console.log('Personal calendar dates and validation passed');

if(process.argv.includes('--browser')){
  const {chromium}=createRequire(import.meta.url)('playwright');
  const browser=await chromium.launch({executablePath:process.env.CHROMIUM_PATH});
  try{
    for(const lang of ['uk','en']){
      const page=await browser.newPage({viewport:{width:320,height:700}});
      page.on('pageerror',err=>{throw err});
      await page.route('**/*',route=>{
        const file=new URL(route.request().url()).pathname.slice(1);
        if(!file)return route.fulfill({contentType:'text/html',body:'<!doctype html><meta charset="utf-8"><link rel="stylesheet" href="/calendar.css"><link rel="stylesheet" href="/personal.css"><dialog id="dialog"></dialog>'});
        if(!['calendar.css','personal.css','calendar-core.mjs','personal.mjs'].includes(file))return route.abort();
        return route.fulfill({contentType:file.endsWith('css')?'text/css':'text/javascript',body:readFileSync(new URL('../docs/'+file,import.meta.url))});
      });
      await page.goto('http://calendar.test/');
      await page.evaluate(async lang=>{
        const {createPersonal,readCivil}=await import('/personal.mjs');
        const d=document.querySelector('dialog');
        const esc=s=>String(s).replaceAll('&','&amp;').replaceAll('<','&lt;').replaceAll('"','&quot;');
        window.api=createPersonal({state:{j:readCivil('2026-01-14'),lang,style:'julian'},tr:(uk,en)=>lang==='uk'?uk:en,
          open:(title,html)=>{d.innerHTML='<div class="dialog-head"><h2>'+title+'</h2></div><div class="dialog-body">'+html+'</div>';if(!d.open)d.showModal()},
          rec:()=>({saints:['Василій','Григорій']}),fd:date=>date.join('-'),render:()=>{},esc});
        window.api.addSaint('Василій');
      },lang);
      const click=key=>page.locator('[data-personal="'+key+'"]').first().click();
      const save=()=>page.locator('button[type=submit]').click();
      const name=text=>page.locator('#personal-name').fill(text);
      await name('<img src=x>');await save();
      assert.equal(await page.locator('img').count(),0);
      await click('edit');await name('Василь');await save();
      await page.locator('[data-type=repose]').click();
      await name('Марія');await page.locator('#personal-date').fill('9998-12-30');await save();
      assert.equal(await page.evaluate(()=>JSON.parse(localStorage.getItem('upckp_personal_v1')).length),1);
      assert.equal(await page.locator('[role=alert]').innerText(),lang==='uk'?
        'Виберіть сьогоднішню або ранішу дату.':'Please choose today or an earlier date.');
      await name('Марія');await page.locator('#personal-date').fill('2024-12-30');await save();
      await page.locator('[data-type=health]').click();await name('Дмитро');await save();
      assert.equal(await page.locator('[data-j]').count(),5);
      assert(await page.evaluate(()=>{const b=document.querySelector('.dialog-body');return b.scrollWidth<=b.clientWidth+1}));
      const popup=page.waitForEvent('popup');await click('print');
      const preview=await popup;
      assert.equal(await preview.locator('section').count(),2);
      assert.equal(await preview.locator('section p').count(),2);
      assert(!(await preview.locator('body').innerText()).includes('Василь'));
      await preview.close();
      await click('edit');page.once('dialog',d=>d.accept());await click('remove');
      assert.equal(await page.locator('.personal-entry').count(),2);
      await click('edit');
      await page.evaluate(()=>localStorage.setItem('upckp_personal_v1','[]'));
      await save();
      assert(await page.locator('[role=alert]').innerText());
      assert.equal(await page.evaluate(()=>localStorage.getItem('upckp_personal_v1')),'[]');
      await page.close();
    }
    console.log('Personal calendar browser interaction passed (UK, EN)');
  }finally{await browser.close()}
}
