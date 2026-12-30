import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import {createRequire} from 'node:module';
import {summaryOf,monthDays,weeksOf,overviewEvents,overviewIcs} from '../docs/overview.mjs';
import {gJdn,jdnToGreg,MAX_JDN,MIN_JDN,mdays} from '../docs/calendar-core.mjs';

const titles=e=>e.titles;
const fake=j=>({j,titles:[],saints:['a']});
for(const y of [1,1583,1900,2000,2027,2100,9999]){
  const all=[];
  for(let m=1;m<=12;m++){
    const days=monthDays(y,m,fake,titles),weeks=weeksOf(days);
    assert(weeks.length>=4&&weeks.length<=6);
    assert.equal(days.length,Math.min(mdays(y,'gregorian')[m-1],MAX_JDN-gJdn(y,m,1)+1));
    assert.deepEqual(weeks.flat(),days);
    for(const week of weeks.slice(1))assert.equal(week[0].j%7,0);
    assert(weeks.every(w=>w.length>0&&w.length<=7));
    all.push(...days);
  }
  assert.equal(all[0].j,gJdn(y,1,1));
  assert.equal(all.at(-1).j,Math.min(gJdn(y,12,31),MAX_JDN));
}
assert.deepEqual(monthDays(0,12,fake,titles),[]);
assert.deepEqual(monthDays(2027,13,fake,titles),[]);
for(const fasting of ['Fast-free period','Fast-free week','Святки','Суцільний тиждень','No fast marked','']){
  const s=summaryOf({j:MIN_JDN,titles:['Bright Week','Feast'],fasting},titles);
  assert.equal(s.feast,'Feast');
  assert.equal(s.fast,'');
}
for(const [moving,local,free] of [
  ['Троїцька поминальна субота','Димитрівська поминальна субота','Святки · суцільний період'],
  ['Trinity Memorial Saturday','Demetrius Memorial Saturday','Fast-free period']]){
  const saturday=gJdn(2027,6,19);
  const summary=summaryOf({...fake(saturday),moving,fasting:free},titles);
  assert.equal(summary.memorial,moving);
  assert.equal(summary.free,free);
  assert.equal(summary.fast,'');
  const additional=summaryOf({...fake(saturday),saints:['ordinary',local],fasting:'Great Lent'},titles);
  assert.equal(additional.memorial,local);
  assert.equal(additional.fast,'Great Lent');
  assert.equal(additional.free,'');
  assert.equal(summaryOf({...fake(saturday+1),moving},titles).memorial,'');
  assert.equal(summaryOf({...fake(saturday),moving:'Lazarus Saturday'},titles).memorial,'');
  assert.equal(summaryOf({...fake(saturday),fastDegree:'FREE',fasting:'No fast marked'},titles).free,'');
  assert.deepEqual(overviewEvents([summary],{feasts:true,fasts:true}),[]);
}
const j=gJdn(2028,2,28);
const noisy='Свято, неділя; ☦ '+('Воскресіння Христове '.repeat(9))+'\nBEGIN:VEVENT\\test';
const rows=[{j,feast:noisy,fast:'A'},{j:j+1,fast:'A'},{j:j+2,fast:'B'},{j:j+3},{j:j+4,fast:'B'}];
const events=overviewEvents(rows,{feasts:true,fasts:true});
assert.equal(events.length,4);
assert.deepEqual(events[1],{type:'fast',start:j,end:j+2,title:'A'});
assert.equal(overviewEvents(rows,{feasts:true}).length,1);
assert.equal(overviewEvents(rows,{fasts:true}).length,3);
assert.equal(overviewEvents(rows,{}).length,0);
const raw=overviewIcs(events,'julian','uk',new Date('2027-01-01T00:00:00Z'));
const unfolded=raw.replaceAll('\r\n ','');
assert(unfolded.includes('DTSTAMP:20270101T000000Z'));
assert(unfolded.includes('DTSTART;VALUE=DATE:20280228\r\nDTEND;VALUE=DATE:20280301'));
assert(unfolded.includes('UID:feast-julian-'+j+'@kalendar-upckp-android.famous37.github.io'));
assert(unfolded.includes('#date=2028-02-28&style=julian'));
assert(unfolded.includes('Свято\\, неділя\\;'));
assert.equal(unfolded.split('\r\nBEGIN:VEVENT\r\n').length,5);
assert(!raw.replaceAll('\r\n','').includes('\n'));
assert(raw.split('\r\n').every(line=>Buffer.byteLength(line)<=75));
assert(raw.endsWith('END:VCALENDAR\r\n'));
const last=overviewIcs([{type:'fast',start:MAX_JDN-1,end:MAX_JDN+1,title:'B'}],'julian','en');
assert(last.includes('DTEND;VALUE=DATE:99991230'));
assert(!last.includes('10000'));
assert.throws(()=>overviewIcs(events,'x','en'));
console.log('Overview date grouping and RFC 5545 checks passed');

if(process.argv.includes('--browser')){
  const {chromium}=createRequire(import.meta.url)('playwright');
  const browser=await chromium.launch({executablePath:process.env.CHROMIUM_PATH});
  try{
    for(const lang of ['uk','en']){
      const page=await browser.newPage({viewport:{width:lang==='uk'?320:1250,height:700}});
      page.setDefaultTimeout(8000);
      page.on('pageerror',err=>{throw err});
      await page.route('**/*',route=>{
        const file=new URL(route.request().url()).pathname.slice(1);
        if(!file)return route.fulfill({contentType:'text/html',body:'<!doctype html><meta charset="utf-8"><link rel="stylesheet" href="/calendar.css"><link rel="stylesheet" href="/overview.css"><dialog id="dialog"></dialog>'});
        if(!['calendar.css','overview.css','calendar-core.mjs','day-links.mjs','fasting.mjs','overview.mjs'].includes(file))return route.abort();
        return route.fulfill({contentType:file.endsWith('css')?'text/css':'text/javascript',body:readFileSync(new URL('../docs/'+file,import.meta.url))});
      });
      await page.goto('http://calendar.test/');
      await page.evaluate(async lang=>{
        const {createOverview}=await import('/overview.mjs');
        const {gJdn,jdnToGreg,styleDate}=await import('/calendar-core.mjs');
        const d=document.querySelector('dialog');
        const rec=j=>({j,titles:['День пам’яті святителя'],fasting:j%3===0?'Great Lent':(lang==='en'?'Fast-free period':'Суцільний тиждень'),
          saints:j%7===5?[lang==='en'?'Demetrius Memorial Saturday':'Димитрівська поминальна субота']:[]});
        const state=window.state={j:gJdn(2026,12,30),lang,style:'julian'};
        window.api=createOverview({state,tr:(uk,en)=>lang==='uk'?uk:en,
          open:(title,html,panel)=>{d.dataset.panel=panel;d.innerHTML='<div class="dialog-head"><h2>'+title+'</h2></div><div class="dialog-body">'+html+'</div>';if(!d.open)d.showModal()},
          rec,fd:date=>date.join('-'),exactTitles:e=>e.titles,esc:s=>s,weekday:j=>'Day '+(j%7),styleLabel:(s=state.style)=>s,
          androidDay:(j,i)=>JSON.stringify({...rec(j),old:styleDate(j,['julian','revised','gregorian'][i])}),
          androidDetails:(j,i)=>JSON.stringify({rows:[{kind:'heading',text:'Gospel '+i},{kind:'text',text:'Text'}]})});
        document.addEventListener('click',e=>{if(e.target.dataset.j)window.opened=+e.target.dataset.j});
        window.api.show();
      },lang);
      const checkWidth=async()=>assert(await page.evaluate(()=>{const b=document.querySelector('.dialog-body');return b.scrollWidth<=b.clientWidth+1}));
      await page.locator('[data-shift="1"]').click();
      await page.waitForSelector('.ov-month:nth-child(12)');
      await checkWidth();
      assert.equal(await page.locator('.ov-month').count(),12);
      assert.equal(await page.locator('.ov-key li').count(),4);
      assert(await page.locator('.ov-bands .is-free').count()>0);
      assert(await page.locator('.ov-bands .is-memorial').count()>0);
      assert((await page.locator('.ov-month>summary').first().innerText()).includes(lang==='en'?'Memorial Saturdays':'Поминальні суботи'));
      await page.locator('.ov-month>summary').first().click();
      await page.locator('.ov-week>summary').first().click();
      await page.locator('.ov-week [data-compare]').first().click();
      assert.equal(await page.locator('.ov-card').count(),3);
      await page.locator('.ov-card summary').last().click();
      await page.getByText('Gospel 2').waitFor();
      await checkWidth();
      await page.locator('[data-overview-back]').click();
      await page.locator('.ov-week [data-j]').first().click();
      assert.equal(await page.evaluate(()=>window.opened),gJdn(2027,1,1));
      assert.equal(await page.evaluate(()=>window.state.style),'julian');
      await page.locator('.ov-export summary').click();
      await page.locator('[name=feasts]').uncheck();
      await page.locator('[name=fasts]').uncheck();
      assert(await page.locator('[data-ics]').isDisabled());
      await page.locator('[name=feasts]').check();
      const download=page.waitForEvent('download');
      await page.locator('[data-ics]').click();
      const file=await download;
      assert.equal(file.suggestedFilename(),'orthodox-2027-julian-'+lang+'.ics');
      const ics=readFileSync(await file.path(),'utf8');
      assert.equal(ics.split('BEGIN:VEVENT').length-1,365);
      assert(!ics.includes('UID:fast-'));
      // The passage reader parks the parent panel outside the document.
      await page.evaluate(async()=>{
        window.api.compare();
        const body=document.querySelector('.dialog-body');
        const parent=body.parentElement;
        body.remove();
        await new Promise(requestAnimationFrame);
        parent.append(body);
        body.querySelector('[data-overview-back]').click();
      });
      await page.waitForSelector('.ov-month:nth-child(12)');
      assert.equal(await page.locator('.ov-month').count(),12);
      await page.close();
    }
    console.log('Overview browser checks passed (UK, EN)');
  }finally{await browser.close()}
}
