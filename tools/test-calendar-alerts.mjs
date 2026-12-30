import assert from 'node:assert/strict';
import fs from 'node:fs';
import {createRequire} from 'node:module';
import {alertDays,alertIcs,personalReminderDays} from '../docs/alerts.mjs';
import {gJdn} from '../docs/calendar-core.mjs';

const first=gJdn(2028,1,1),last=gJdn(2028,12,31);
const names=[
  {id:'99988',type:'nameday',style:'julian',name:'PrivatePerson',saint:'PrivateSaint',jdn:first+13},
  {id:'99989',type:'repose',style:'gregorian',name:'PrivateRepose',saint:'',jdn:first-2}
];
const privateDates=personalReminderDays(names,first,last);
assert.deepEqual([...privateDates].sort(),[first,first+6,first+13,first+37,last-1].sort());
const noisy='Воскресіння Христове, свято; ☦ '.repeat(5)+'\nBEGIN:VEVENT';
const engine={
  saved:['pascha:0','02-29'],favoriteDate:key=>key==='pascha:0'?first+100:gJdn(2028,2,29),exactTitles:e=>e.titles,
  rec:j=>({j,great:j===first+100,titles:[noisy],fasting:j<first+7?'Nativity Fast':
    j===first+12?'Wednesday fast':j>=first+50&&j<first+90?'Great Lent':j===last?'Nativity Fast':''}),
  readPersonal:()=>{throw Error('No consent for private reminders')}
};
const options={year:2028,lang:'uk',great:true,fasts:true,bookmarks:true,personal:false};
const publicOnly=await alertDays(options,engine);
assert.deepEqual(publicOnly.map(e=>e.j),[first+50,gJdn(2028,2,29),first+100,last]);
// Both ends of civil 2800 fall on 1 January in the Revised Julian calendar.
const bookmarksOnly={year:2800,style:'revised',lang:'en',bookmarks:true};
const savedJanuary={saved:['01-01'],favoriteDate:()=>gJdn(2800,1,1)};
assert.deepEqual((await alertDays(bookmarksOnly,savedJanuary)).map(e=>e.j),
  [gJdn(2800,1,1),gJdn(2800,12,31)]);
assert.equal((await alertDays({...bookmarksOnly,style:'gregorian'},savedJanuary)).length,1);
const rows=await alertDays({...options,personal:true},{...engine,readPersonal:()=>names});
assert.equal(rows.length,9);
for(const lead of [0,1,3,7]){
  const file=alertIcs(rows,'julian',8*60+5,lead,new Date(0));
  const text=file.replaceAll('\r\n ','');
  assert.equal(text.split('\r\nBEGIN:VEVENT').length-1,rows.length);
  assert.equal(text.split('\r\nBEGIN:VALARM').length-1,rows.length);
  assert.equal(text.split('\r\nCLASS:PRIVATE').length-1,5);
  assert.equal(text.split('\r\nURL:').length-1,4);
  assert(!text.includes('Private'));
  assert(text.includes('DTSTART:20280229T080500'));
  assert(text.includes('TRIGGER:'+(lead?'-P'+lead+'D':'PT0M')));
  assert(text.includes('Воскресіння Христове\\, свято\\;'));
  assert(text.includes('DTSTAMP:19700101T000000Z'));
  assert(file.split('\r\n').every(s=>Buffer.byteLength(s)<=75));
}
assert.throws(()=>alertIcs(rows,'revised',1440,0));
assert.throws(()=>alertIcs(rows,'julian',0,-1));
assert.throws(()=>alertIcs(rows,'invalid',0,0));
assert.equal((await alertDays({...options,great:false,fasts:false,bookmarks:false},engine)).length,0);
console.log('Selective reminders, privacy, time, deduplication and ICS checks passed');

if(process.argv.includes('--browser')){
 const {chromium}=createRequire(import.meta.url)('playwright');
 const browser=await chromium.launch({executablePath:process.env.CHROMIUM_PATH});
 try{
  for(const lang of ['uk','en']){
    const page=await browser.newPage({viewport:{width:320,height:740}});
    page.setDefaultTimeout(6000);
    page.on('pageerror',e=>{throw e});
    await page.route('**/*',route=>{
      const file=new URL(route.request().url()).pathname.slice(1);
      if(!file)return route.fulfill({contentType:'text/html',body:'<!doctype html><meta charset="utf-8"><link rel="stylesheet" href="/calendar.css"><link rel="stylesheet" href="/overview.css"><dialog id="dialog"></dialog>'});
      if(!['calendar.css','overview.css','calendar-core.mjs','alerts.mjs','day-links.mjs','personal.mjs'].includes(file))return route.abort();
      return route.fulfill({contentType:file.endsWith('css')?'text/css':'text/javascript',body:fs.readFileSync(new URL('../docs/'+file,import.meta.url))});
    });
    await page.goto('http://calendar.test/');
    await page.evaluate(async({lang,names,first})=>{
      const {showAlerts}=await import('/alerts.mjs');
      localStorage.setItem('upckp_personal_v1',JSON.stringify(names));
      const d=document.querySelector('dialog');
      showAlerts({state:{lang,j:first,style:'julian',saved:['01-14']},tr:(uk,en)=>lang==='uk'?uk:en,
        open:(title,html,panel)=>{d.dataset.panel=panel;d.innerHTML='<div class="dialog-head"><h2>'+title+'</h2></div><div class="dialog-body">'+html+'</div>';d.showModal()},
        rec:j=>({j,fasting:'',great:j===first+12}),exactTitles:()=>['Great feast'],styleLabel:()=> 'Julian',esc:s=>s,styleIndex:()=>0,androidFavoriteDate:()=>first+20});
    },{lang,names,first});
    assert(!(await page.locator('[name=personal]').isChecked()));
    assert(!(await page.locator('[name=bookmarks]').isChecked()));
    await page.locator('[name=personal]').check();
    await page.locator('[name=bookmarks]').check();
    await page.locator('[name=time]').fill('22:17');
    await page.locator('[name=lead]').selectOption('3');
    const downloading=page.waitForEvent('download');
    await page.locator('button[type=submit]').click();
    const download=await downloading;
    assert.equal(download.suggestedFilename(),'reminders-2028-julian-'+lang+'.ics');
    const raw=fs.readFileSync(await download.path(),'utf8');
    assert(!raw.includes('PrivatePerson'));
    assert.equal(raw.split('BEGIN:VALARM').length-1,7);
    assert(raw.includes('T221700'));
    assert(raw.includes('TRIGGER:-P3D'));
    assert.deepEqual(await page.evaluate(()=>JSON.parse(localStorage.getItem('upckp_alerts_v2'))),
      {minutes:1337,lead:3,great:true,fasts:true,bookmarks:true,personal:true});
    assert(await page.evaluate(()=>{const d=document.querySelector('.dialog-body');return d.scrollWidth<=d.clientWidth+1}));
    await page.close();
  }
  console.log('Reminder exports passed in Chromium (UK, EN)');
 }finally{await browser.close()}
}
