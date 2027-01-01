import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import {mkdir} from 'node:fs/promises';
import {spawn} from 'node:child_process';
import {chromium,webkit,firefox} from 'playwright';
import {gJdn} from '../docs/calendar-core.mjs';
const lives=JSON.parse(readFileSync(new URL('../app/src/main/assets/saints-starter.json',import.meta.url),'utf8'));
const churchHistory=JSON.parse(readFileSync(new URL('../app/src/main/assets/church-history.json',import.meta.url),'utf8'));
const history1995=churchHistory.filter(event=>event.date.startsWith('1995-'));
const prayerbook=JSON.parse(readFileSync(new URL('../app/src/main/assets/prayerbook.json',import.meta.url),'utf8'));
const prayerSections=JSON.parse(readFileSync(new URL('../app/src/main/assets/prayerbook-sections.json',import.meta.url),'utf8'));
const server=spawn('python3',['-m','http.server','8765','--bind','127.0.0.1','--directory','docs'],{stdio:'ignore'});
const base='http://127.0.0.1:8765/';
let browser;
async function revealSetting(page,selector){
  const section=page.locator('#dialog .pref-group').filter({has:page.locator(selector)});
  await section.locator(':scope > summary').waitFor();
  if(!await section.evaluate(el=>el.open))await section.locator(':scope > summary').click();
  await section.locator(selector).waitFor();
}
// A select may have the right box height with its value painted as a thin line.
// Measure visible glyph rows on the left, excluding the border and dropdown arrow.
async function readableValue(page,selector){
  const value=page.locator(selector);
  const snapshot=await value.screenshot({animations:'disabled',scale:'css'});
  const rows=await page.evaluate(async encoded=>{
    const img=new Image();
    img.src='data:image/png;base64,'+encoded;
    await img.decode();
    const c=document.createElement('canvas');
    c.width=img.width;c.height=img.height;
    const ctx=c.getContext('2d');ctx.drawImage(img,0,0);
    let rows=0;
    for(let y=7;y<c.height-7;y++){
      const data=ctx.getImageData(7,y,c.width-42,1).data;
      let lo=255,hi=0;
      for(let i=0;i<data.length;i+=4){
        const level=(data[i]+data[i+1]+data[i+2])/3;
        lo=Math.min(lo,level);hi=Math.max(hi,level);
      }
      if(hi-lo>48)rows++;
    }
    return rows;
  },snapshot.toString('base64'));
  assert(rows>=7,selector+' rendered only '+rows+' rows of text');
}
try {
  for(let attempt=0;attempt<40;attempt++){
    try{if((await fetch(base)).ok)break}catch{}
    await new Promise(r=>setTimeout(r,150));
  }
  browser=await chromium.launch({headless:true});
  await mkdir('proof/ui',{recursive:true});
  // A cold offline restart must have both complete books and navigable dates.
  {
    const pg=await browser.newPage({locale:'en-GB',viewport:{width:390,height:844},reducedMotion:'reduce'});
    pg.setDefaultTimeout(15000);
    pg.on('pageerror',e=>console.error(e));
    await pg.goto(base+'?lang=uk#date=2027-01-14&style=julian');
    await pg.locator('.day-main .actions').waitFor();
    await pg.evaluate(()=>navigator.serviceWorker.ready.then(()=>true));
    await pg.waitForFunction(()=>!!navigator.serviceWorker.controller);
    await pg.context().setOffline(true);
    await pg.reload();
    await pg.locator('.saint [data-action="life:basil"]').click();
    await pg.locator('.day-life [lang=uk] p').first().waitFor();
    await pg.locator('.life-language').click();
    await pg.locator('.day-life [lang=en] p').first().waitFor();
    await pg.screenshot({path:'proof/ui/english-life.png'});
    await pg.keyboard.press('Escape');
    await pg.locator('#settings').click();await revealSetting(pg,'[data-action=fullLives]');
    await pg.locator('[data-action=fullLives]').click();
    await pg.locator('#saintLibrary [data-library-life]').first().waitFor();
    assert.match(await pg.locator('#saintLibrary [role=status]').innerText(),/1675/);
    await pg.screenshot({path:'proof/ui/lives-library.png'});
    await pg.locator('#dialog [data-action=close]').click();
    await pg.locator('nav:visible [data-view=month]').click();
    await pg.locator('[data-month-day="'+gJdn(2027,1,7)+'"]').click();
    assert.match(await pg.locator('#monthSummary').innerText(),/Різдво/);
    await pg.screenshot({path:'proof/ui/month-uk.png'});
    await pg.locator('#monthSummary button').click();
    await pg.locator('.actions [data-action=quotes]').click();
    const cards=pg.locator('#dayQuotes [data-quote-card]');
    await cards.nth(1).waitFor();
    await pg.screenshot({path:'proof/ui/quotes-uk.png'});
    for(const [index,id] of [[0,'scripture'],[1,'fathers']]){
      await cards.nth(index).click();
      await pg.locator('.share-card button:enabled').waitFor();
      assert.equal(await pg.locator('.share-card [data-mode]').inputValue(),id);
      const caption=await pg.locator('.share-card canvas').getAttribute('aria-label');
      assert(caption.includes('— '));
      await pg.screenshot({path:'proof/ui/card-'+id+'.png'});
      await pg.keyboard.press('Escape');
    }
    await pg.keyboard.press('Escape');
    await pg.locator('nav:visible [data-view=month]').click();
    await pg.locator('.grid').evaluate(grid=>{
      for(const [type,x] of [['touchstart',297],['touchend',72]]){
        const e=new Event(type,{bubbles:true}),point={clientX:x,clientY:350};
        Object.assign(e,{touches:type==='touchstart'?[point]:[],changedTouches:[point]});grid.dispatchEvent(e);
      }
    });
    assert.match(await pg.locator('.month-jump').innerText(),/Лютий 2027/);
    await pg.locator('#language').click();
    assert.match(await pg.locator('.month-jump').innerText(),/February 2027/);
    assert.match(pg.url(),/lang=en/);
    await pg.close();
    console.log('PASS cold offline launch, both complete lives, language switch, 1,675 books and month swipe');
  }
  // A slow first visit must never show tappable navigation with unwired handlers.
  {
    const loading=await browser.newPage({viewport:{width:320,height:710},serviceWorkers:'block'});
    let release;const gate=new Promise(resolve=>{release=resolve});
    await loading.route('**/data/calendar.json',async route=>{await gate;await route.continue()});
    try{
      await loading.goto(base+'#date=2027-04-07&style=julian',{waitUntil:'domcontentloaded'});
      const prayerNav=loading.locator('nav:visible [data-view=prayerbook]');
      await prayerNav.waitFor();
      assert(await prayerNav.isDisabled());
      assert(await loading.locator('#settings').isDisabled());
      assert(await loading.locator('#language').isDisabled());
      assert.equal(await loading.locator('#app').getAttribute('aria-busy'),'true');
      release();
      await loading.locator('.day-main .actions button').first().waitFor();
      assert(await prayerNav.isEnabled());
      assert(await loading.locator('#settings').isEnabled());
      assert(await loading.locator('#language').isEnabled());
      assert.equal(await loading.locator('#app').getAttribute('aria-busy'),null);
      await prayerNav.click();await loading.locator('#prayerbook .prayer-group').first().waitFor();
    }finally{release();await loading.close()}
  }
  for(const locale of ['uk-UA','en-GB']){
    const pg=await browser.newPage({locale,viewport:{width:390,height:840},serviceWorkers:'block',reducedMotion:'reduce'});
    await pg.goto(base+'#date=2027-04-07&style=julian');
    await pg.locator('.actions [data-action=personal]').waitFor();
    await pg.emulateMedia({colorScheme:'dark'});
    await pg.screenshot({path:'proof/ui/'+locale+'-dark.png'});
    await pg.emulateMedia({colorScheme:'light'});
    assert.equal(await pg.locator('.day-main [data-action=personal]').count(),1);
    assert.equal(await pg.locator('.day-main [data-action^="psalter:"]').count(),0);
    assert.equal(await pg.locator('.day-main [data-daily-bible],.day-main [data-daily-thought]').count(),0);
    assert.equal(await pg.locator('.day-main button[data-fasting][data-action=fasting]').count(),1);
    await pg.evaluate(()=>document.fonts.ready);
    await pg.screenshot({path:'proof/ui/'+locale+'-day.png'});
    await pg.locator('#settings').click();
    assert.equal(await pg.locator('.pref-group > summary').count(),6);
    await pg.screenshot({path:'proof/ui/'+locale+'-settings.png'});
    await revealSetting(pg,'[data-setting=lang]');
    await pg.locator('[data-setting=lang]').selectOption(locale==='uk-UA'?'en':'uk');
    assert(await pg.locator('[data-setting=lang]').isVisible());
    await pg.setViewportSize({width:320,height:740});
    await revealSetting(pg,'[data-setting=scale]');
    await pg.locator('[data-setting=scale]').fill('150');
    for(const header of await pg.locator('.pref-group > summary').all()){
      assert(await header.evaluate(el=>el.scrollWidth<=el.clientWidth+2&&el.getBoundingClientRect().height>=44));
    }
    await pg.close();
  }
  for(const locale of ['uk-UA','en-GB']){
    const lang=locale==='uk-UA'?'uk':'en',other=lang==='uk'?'en':'uk';
    const pg=await browser.newPage({locale,viewport:{width:320,height:710},serviceWorkers:'block',reducedMotion:'reduce'});
    await pg.goto(base+'#date=2027-04-07&style=julian');
    await pg.locator('.day-main .actions button').first().waitFor();
    await pg.locator('nav:visible [data-view=prayerbook]').click();
    const catalogue=pg.locator('#prayerbook'),cataloguePrint=pg.locator('header .toolbar #prayerbookPrint');
    await catalogue.locator('.prayer-group').first().waitFor();
    await pg.screenshot({path:'proof/ui/'+locale+'-prayers.png'});
    assert(await cataloguePrint.isEnabled());assert(await cataloguePrint.isVisible());
    assert.equal(await catalogue.locator('[data-prayer-print]').count(),0);
    const checkPrayerOptions=async(scope,scopes)=>{
      const form=pg.locator('[data-prayer-print-form]');assert(await form.isVisible());
      assert.equal(await form.locator('#ppscope').inputValue(),scope);
      assert.deepEqual(await form.locator('#ppscope option').evaluateAll(items=>items.map(x=>x.value)),scopes);
      assert.deepEqual(await form.locator('#ppmode option').evaluateAll(items=>items.map(x=>x.value)),['uk','en','cu','cu-uk']);
      assert.deepEqual(await form.locator('#ppsize option').evaluateAll(items=>items.map(x=>x.value)),['A5','A4']);
      assert.equal(await form.locator('#ppmode').inputValue(),lang);
      assert.equal(await form.locator('#pdfResult a[download]').count(),0,'Printer opens choices, never auto-generates');
      assert.equal(await form.getAttribute('aria-busy'),null);
    };
    await cataloguePrint.click();await checkPrayerOptions('all',['all']);await pg.keyboard.press('Escape');
    assert(await catalogue.isVisible());assert(await cataloguePrint.evaluate(el=>document.activeElement===el));
    await catalogue.locator('[data-prayer-category=morning]').click();await cataloguePrint.click();
    await checkPrayerOptions('all',['all']);await pg.keyboard.press('Escape');
    assert(await catalogue.locator('[data-prayer-groups]').isVisible());await catalogue.locator('[data-prayer-groups]').click();
    const p=prayerbook.prayers.find(p=>p.id==='morning-rule'),rows=prayerSections.prayers[p.id][lang];
    await catalogue.locator('[data-prayer-search]').fill(p.languages[lang].title);
    await catalogue.locator('[data-prayer-id="morning-rule"]').click();
    const list=pg.locator('#prayerSections');assert.equal(await list.locator('[data-prayer-section]').count(),rows.length);
    assert.deepEqual(await list.locator('[data-prayer-section]').allTextContents(),rows.map(r=>r.title));
    const rulePrint=pg.locator('#dialog .dialog-head [data-prayer-print=rule]');assert(await rulePrint.isVisible());
    assert.equal(await list.locator('[data-prayer-print]').count(),0);await rulePrint.click();
    await checkPrayerOptions('rule',['all','rule']);await pg.keyboard.press('Escape');
    assert(await list.isVisible());assert(await rulePrint.evaluate(el=>document.activeElement===el));
    const section=rows[1];await list.locator('[data-prayer-section="'+section.id+'"]').click();
    const reader=pg.locator('#prayerReader');assert.equal(await reader.getAttribute('data-prayer-section'),section.id);
    assert.equal(await reader.locator('article h3').textContent(),section.title);
    await pg.keyboard.press('ArrowRight');assert.equal(await reader.getAttribute('data-prayer-section'),rows[2].id);
    await pg.keyboard.press('ArrowLeft');assert.equal(await reader.getAttribute('data-prayer-section'),section.id);
    await pg.screenshot({path:'proof/ui/'+locale+'-prayer-reader.png'});
    assert(await reader.locator('[data-prayer-block]').evaluateAll((nodes,{start,end})=>nodes.every(n=>+n.dataset.prayerBlock>=start&&+n.dataset.prayerBlock<end),section));
    assert.equal(await pg.locator('#dialog .dialog-head [data-prayer-share]').count(),1);
    assert.equal(await reader.locator('[data-prayer-share]').count(),0);
    const selectedText=(await reader.locator('[data-prayer-block]').allTextContents()).join('');
    assert.equal(await reader.locator('[data-prayer-print]').count(),0);
    const sectionPrint=pg.locator('#dialog .dialog-head [data-prayer-print=section]');assert(await sectionPrint.isVisible());
    await sectionPrint.click();await checkPrayerOptions('section',['all','rule','section']);
    const prayerPrint=pg.locator('[data-prayer-print-form]');
    await prayerPrint.locator('button[type=submit]').click();
    await prayerPrint.locator('#pdfResult a[download]').waitFor({timeout:90000});
    const proof=await pg.evaluate(async({entryId,sectionId})=>{
      const lib=await import('./pdf-viewer.mjs');lib.GlobalWorkerOptions.workerSrc=new URL('./pdf.worker.mjs',location.href).href;
      const blob=await(await fetch(document.querySelector('#pdfResult a[download]').href)).arrayBuffer(),bytes=blob.byteLength;
      const task=lib.getDocument({data:new Uint8Array(blob),isEvalSupported:false}),pdf=await task.promise;
      try{
        const outline=await pdf.getOutline(),flat=[];function walk(items,depth){for(const item of items){flat.push([depth,item.title]);walk(item.items||[],depth+1)}}walk(outline,1);
        const dest=await pdf.getDestination('section-'+entryId+'-'+sectionId);
        const idx=await pdf.getPageIndex(dest[0]),publication=await pdf.getDestination('publication'),colophon=await pdf.getDestination('colophon'),last=await pdf.getPageIndex(colophon[0]);
        const attachments=await pdf.getAttachments(),names=Object.keys(attachments||{}),license=attachments?.['Licenses-and-attribution.txt'];
        let body='';for(let i=idx+1;i<=last;i++){
          const lines=(await(await pdf.getPage(i)).getTextContent()).items.filter(x=>x.str?.trim()).map(x=>x.str);
          body+=lines.slice(2).join('');
        }
        return {flat,body,bytes,pages:pdf.numPages,publication,last:last+1,names,license:license?new TextDecoder('utf-8',{fatal:true}).decode(license.content):''};
      }finally{await task.destroy()}
    },{entryId:p.id,sectionId:section.id});
    const category=prayerbook.categories.find(c=>c.id===p.category)[lang],entryTitle=p.languages[lang].title,merged=category.trim().toLowerCase()===entryTitle.trim().toLowerCase();
    assert.deepEqual(proof.flat,[[1,lang==='en'?'Contents':'Зміст'],[1,category],...(merged?[]:[[2,entryTitle]]),[merged?2:3,section.title],[1,lang==='en'?'Publication details':'Вихідні відомості']]);
    assert.ok(proof.pages>=4&&proof.bytes>1000);
    assert.equal(proof.publication,null,'No printable bibliography destination');assert.equal(proof.last,proof.pages);
    assert.deepEqual(proof.names,['Licenses-and-attribution.txt']);
    assert.ok(proof.license.includes(p.languages[lang].source.license),'Exact original MIT attribution in embedded PDF file');
    const compact=v=>v.normalize('NFC').replace(/\s+/gu,'');
    assert.ok(compact(proof.body).includes(compact(selectedText)),'Exact selected prayer in actual PDF');
    await pg.keyboard.press('Escape');
    assert.equal(await reader.getAttribute('data-prayer-section'),section.id);
    assert(await sectionPrint.evaluate(el=>document.activeElement===el));
    await reader.locator('[data-prayer-font="1"]').click();
    await reader.locator('[data-prayer-language="'+other+'"]').click();
    assert.equal(await reader.getAttribute('data-prayer-section'),section.id,'Shared semantic section survives language switch');
    await pg.keyboard.press('Escape');
    assert.equal(await list.locator('[data-prayer-section]').count(),prayerSections.prayers[p.id][other].length);
    await pg.keyboard.press('Escape');
    assert.equal(await pg.locator('#dialog[open]').count(),0);
    assert.equal(await catalogue.locator('[data-prayer-search]').inputValue(),p.languages[lang].title);
    assert.equal(await pg.evaluate(()=>document.documentElement.scrollWidth>innerWidth+1),false);
    await pg.close();
  }
  for(const locale of ['uk-UA','en-GB']){
    const pg=await browser.newPage({locale,timezoneId:'UTC',viewport:{width:320,height:710},serviceWorkers:'block'});
    await pg.clock.install({time:new Date('2027-01-06T17:59:10Z')});
    await pg.addInitScript(()=>localStorage.setItem('upckp_day_layout_v1',JSON.stringify({
      order:['service','readings','fasting','saints','icons','personal'],hidden:['personal'],evening:true,minutes:1080
    })));
    await pg.goto(base);
    await pg.locator('#officeSheet [data-action=passage]').first().waitFor();
    const before=Number(await pg.getAttribute('#officeSheet','data-date'));
    const cover=await pg.locator('.cover-date').innerText();
    assert(!await pg.locator('#tomorrowService').isVisible());
    await pg.clock.fastForward(56000);
    assert.equal(Number(await pg.getAttribute('#officeSheet','data-date')),before+1);
    assert.equal(await pg.locator('.cover-date').innerText(),cover);
    assert(await pg.locator('#tomorrowService').isVisible());
    await pg.locator('#officeSheet [data-action=passage]').filter({hasText:'2:1–12'}).first().waitFor();
    await pg.close();
  }
  for(const locale of ['uk-UA','en-GB']){
    const pg=await browser.newPage({locale,viewport:{width:320,height:710},serviceWorkers:'block'});
    await pg.goto(base+'#date=2027-08-01&style=julian');
    await pg.locator('.day-main [data-action=rubrics]').waitFor();
    await pg.locator('.day-main [data-action=rubrics]').click();
    await pg.locator('#dialog [data-action^="psalter:"]').click();
    await pg.locator('[data-daily-kathisma]').first().waitFor();
    assert.equal(await pg.locator('[data-action^="office:"],[data-action^="octoechos:"],[data-books],.service,.parish-setting').count(),0);
    assert.equal(await pg.locator('#openPsalm:visible').count(),0);
    const online=pg.locator('#dialog [data-psalter-online="index"]');
    assert(await online.isVisible());
    assert.equal(await online.getAttribute('href'),'https://famous37.github.io/bibliia-upckp-android/#read/27/1?lang='+(locale==='uk-UA'?'uk':'en'));
    assert.equal(await online.getAttribute('target'),'_blank');
    assert.equal(await online.getAttribute('rel'),'noopener noreferrer');
    assert(await pg.locator('#dialog .rubrics').evaluate(el=>el.scrollWidth<=el.clientWidth+2));
    await pg.close();
  }
  for(const locale of ['uk-UA','en-GB']){
    const pg=await browser.newPage({locale,viewport:{width:320,height:710},serviceWorkers:'block'});
    await pg.goto(base+'#date=2027-07-11&style=julian');
    await pg.locator('.day-main [data-action=rubrics]').waitFor();
    await pg.locator('.day-main [data-action=rubrics]').click();
    await pg.locator('#dialog [data-action^="psalter:"]').click();
    await pg.locator('.psalm-catalogue summary').waitFor();
    const buttons=pg.locator('[data-daily-kathisma]');
    assert.deepEqual(await buttons.evaluateAll(nodes=>nodes.map(n=>n.dataset.dailyKathisma)),['2','3']);
    await buttons.first().click();
    assert.equal(await pg.locator('#dialogTitle').textContent(),locale==='uk-UA'?'Кафизма 2':'Kathisma 2');
    assert.deepEqual(await pg.locator('#dialog [data-psalter-online="chapter"]').evaluateAll(nodes=>nodes.map(a=>a.getAttribute('href'))),
      Array.from({length:8},(_,i)=>'https://famous37.github.io/bibliia-upckp-android/#read/27/'+(i+9)+'?lang='+(locale==='uk-UA'?'uk':'en')));
    const text=await pg.locator('#dialog .rubrics').innerText();
    await pg.keyboard.press('Escape');
    await pg.locator('.psalm-catalogue summary').click();
    await pg.locator('[data-kathisma="1"]').click();
    assert.equal(await pg.locator('#dialog .rubrics').innerText(),text);
    await pg.close();
  }
  for(const locale of ['uk-UA','en-GB']){
    const pg=await browser.newPage({locale,viewport:{width:360,height:780},serviceWorkers:'block',reducedMotion:'reduce'});
    const uk=locale==='uk-UA';
    await pg.goto(base+'#date=2027-01-08&style=julian');
    await pg.locator('.saint').first().waitFor();
    await pg.locator('.day-main [data-action=rubrics]').click();
    await pg.locator('#dialog [data-action^="psalter:"]').click();
    await pg.locator('[data-daily-kathisma]').first().waitFor();
    assert.deepEqual(await pg.locator('[data-daily-kathisma]').evaluateAll(nodes=>nodes.map(n=>n.dataset.dailyKathisma)),['17','19','20','18']);
    assert((await pg.locator('.selected-day').innerText()).includes(uk?'8 січня 2027':'8 January 2027'));
    await pg.screenshot({path:'proof/ui/'+locale+'-psalter.png'});
    await pg.keyboard.press('Escape');
    assert.equal(await pg.locator('#dialog .scripture-ref:visible').count(),4);
    assert.equal(await pg.locator('#dialog .reading-expand[open]').count(),0);
    const context=await pg.locator('#dialog .selected-day').innerText();
    assert(context.includes(uk?'26 грудня 2026':'26 December 2026'));
    assert(context.includes(uk?'8 січня 2027':'8 January 2027'));
    await pg.screenshot({path:'proof/ui/'+locale+'-readings.png'});
    assert.equal(await pg.locator('#dialog .reading-expand').filter({has:pg.locator('summary').filter({hasText:uk?'Піст, ранг і вінчання':'Fasting, rank and marriage'})}).count(),0);
    await pg.keyboard.press('Escape');
    await pg.locator('.day-main button[data-fasting]').click();
    assert.equal(await pg.locator('#dialog .selected-day').innerText(),context);
    assert((await pg.locator('#dialog .fasting-supplement').last().innerText()).includes(uk?'Вінчання':'Marriage'));
    assert.equal(await pg.locator('#dialog [data-action^="psalter:"]').count(),0);
    await pg.keyboard.press('Escape');
    await pg.locator('.day-main [data-action=personal]').click();
    assert.equal(await pg.locator('#dialog .selected-day').innerText(),context);
    await pg.keyboard.press('Escape');
    await pg.locator('#settings').click();
    await revealSetting(pg,'[data-action=synaxarion]');
    await pg.locator('#dialog [data-action=synaxarion]').click();
    const root=pg.locator('#saintLibrary');
    await root.locator('select').first().waitFor();
    assert.equal(await root.locator('select').first().evaluate(el=>el.selectedIndex),0);
    assert.equal(await root.locator('input:visible').count(),0);
    const text=await root.innerText();
    for(const value of (uk?['8 січня 2027','26 грудня 2026','Собор Пресвятої Богородиці','Єварест']:
        ['8 January 2027','26 December 2026','Synaxis of the Most Holy Theotokos','Evaristus']))assert(text.includes(value),value);
    assert.equal(await root.locator('details').count(),3);
    await pg.screenshot({path:'proof/ui/'+locale+'-jan8.png'});
    await pg.locator('#dialog [data-action=close]').first().click();
    assert.equal(await pg.locator('.day-main [data-action=synaxarion]').count(),0);
    await pg.goto(base+'#date=2027-01-14&style=julian');
    await pg.locator('.saint [data-action="life:basil"]').click();
    await pg.locator('.day-life p').first().waitFor();
    assert.equal(await pg.locator('.life-period').textContent(),uk?'бл. 329–379':'c. 329–379');
    assert.equal(await pg.locator('.day-life [lang]').getAttribute('lang'),uk?'uk':'en');
    assert.equal(/[А-Яа-яЇїІіЄєҐґ]/u.test(await pg.locator('.day-life p').first().innerText()),!!uk);
    assert.equal(await pg.locator('.day-life a,.day-life details,.day-life button').count(),0);
    assert.equal(await pg.locator('#dialog .dialog-head .life-share').count(),1);
    await pg.keyboard.press('Escape');
    await pg.goto(base+'#date=2026-12-19&style=julian');
    await pg.locator('.saint [data-action="life:nicholas_myra"]').click();
    await pg.locator('.day-life p').first().waitFor();
    assert.equal(await pg.locator('.day-life [lang]').getAttribute('lang'),uk?'uk':'en');
    assert.equal(/[А-Яа-яЇїІіЄєҐґ]/u.test(await pg.locator('.day-life p').first().innerText()),!!uk);
    assert.equal(await pg.locator('.day-life a,.day-life details,.day-life button').count(),0);
    assert.equal(await pg.locator('#dialog .dialog-head .life-share').count(),1);
    await pg.keyboard.press('Escape');
    await pg.goto(base+'#date=2027-01-21&style=julian');
    await pg.locator('.saint [data-action="life:gregory_wonderworker_caves"]').waitFor();
    await pg.context().setOffline(true);
    await pg.locator('.saint [data-action*="hryhoriy-zatvornyk-pecherskyy"]').click();
    await pg.locator('.day-life h3').filter({hasText:uk?/Григорій,? затворник/i:'Gregory the Recluse'}).waitFor();
    assert.equal(await pg.locator('.day-life [lang]').getAttribute('lang'),uk?'uk':'en');
    const paragraphs=await pg.locator('.day-life p').allTextContents();
    assert.equal(paragraphs.length,2);
    assert(paragraphs.every(line=>uk?/[А-Яа-яЇїІіЄєҐґ]/u.test(line):
      /[a-z]/i.test(line)&&!/[А-Яа-яЇїІіЄєҐґ]/u.test(line)));
    await pg.keyboard.press('Escape');
    assert.equal(await pg.locator('.saint a[href]').count(),0);
    assert.equal(await pg.locator('.saint .life').count(),12);
    await pg.context().setOffline(false);
    assert.equal(await pg.locator('.saint [data-action^="saint:"]').count(),0);
    await pg.close();
  }
  // February 29 lives remain selectable when transferred to February 28.
  // In leap years those lives must appear on their own date only.
  for(const locale of ['uk-UA','en-GB']){
    const pg=await browser.newPage({locale,viewport:{width:320,height:710},serviceWorkers:'block'});
    const transferred=['prepodobnyy-kassian-rymlianyn','muchenyk-feoktyryst-spovidnyk','prepodobnyy-ioan-nazvanyy-varsonofiiem-iepyskop-damaskyy'];
    for(const style of ['julian','revised','gregorian']){
      const common=style==='julian'?'2027-03-13':'2027-02-28';
      const leap28=style==='julian'?'2028-03-12':'2028-02-28';
      const leap29=style==='julian'?'2028-03-13':'2028-02-29';
      await pg.goto(base+'#date='+common+'&style='+style);
      for(const id of transferred)await pg.locator('.saint [data-action="life:'+id+'"]').waitFor();
      await pg.locator('.saint [data-action="life:prepodobnyy_vasyliy_spovidnyk"]').waitFor();
      await pg.goto(base+'#date='+leap28+'&style='+style);
      await pg.reload();
      await pg.locator('.saint [data-action="life:prepodobnyy_vasyliy_spovidnyk"]').waitFor();
      for(const id of transferred)assert.equal(await pg.locator('.saint [data-action="life:'+id+'"]').count(),0);
      await pg.goto(base+'#date='+leap29+'&style='+style);
      for(const id of transferred)await pg.locator('.saint [data-action="life:'+id+'"]').waitFor();
    }
    await pg.close();
  }
  // Input-calendar conversions and saved occurrence collisions must agree with Android.
  {
    const expectFields=async(pg,values)=>assert.deepEqual(await Promise.all(['dateYear','dateMonth','dateDay'].map(id=>pg.locator('#'+id).inputValue().then(Number))),values);
    const bookmarked=pg=>pg.locator('.cover [data-action=bookmark] path').getAttribute('d').then(d=>d.includes('M8.6'));
    const saved=pg=>pg.evaluate(()=>JSON.parse(localStorage.getItem('upckp_saved')||'[]'));
    async function openDate(pg,date,style,keys=[]){
     await pg.goto(base+'#date='+date+'&style='+style);
     await pg.evaluate(keys=>localStorage.setItem('upckp_saved',JSON.stringify(keys)),keys);
     await pg.reload();await pg.locator('.cover-date').waitFor();
    }
    async function nav(pg,view){await pg.locator('#mobileNav [data-view='+view+']').click()}
    async function expectSavedRows(pg,js){await nav(pg,'saved');assert.deepEqual(await pg.locator('#app [data-j]').evaluateAll(ns=>ns.map(n=>+n.dataset.j)),js)}
    for(const locale of ['uk-UA','en-GB']){
     const pg=await browser.newPage({locale,viewport:{width:390,height:840},serviceWorkers:'block'});
     await openDate(pg,'2027-01-07','julian');
     await pg.locator('.cover-date').click();await expectFields(pg,[2027,1,7]);
     await pg.locator('#dateStyle').selectOption('julian');await expectFields(pg,[2026,12,25]);
     await pg.locator('#dateStyle').selectOption('revised');await expectFields(pg,[2027,1,7]);
     await pg.locator('#dateStyle').selectOption('gregorian');await expectFields(pg,[2027,1,7]);
     await pg.locator('#applyDate').click();assert.match(pg.url(),/date=2027-01-07&style=julian$/);
     await pg.locator('.cover-date').click();
     for(const [id,v] of [['dateYear','2100'],['dateMonth','2'],['dateDay','29']])await pg.locator('#'+id).fill(v);
     assert(await pg.locator('#applyDate').isDisabled());
     await pg.locator('#dateStyle').selectOption('julian');await expectFields(pg,[2100,2,29]);assert(await pg.locator('#applyDate').isEnabled());
     await pg.keyboard.press('Escape');
     // Transferred date and fixed/movable overlap occur together for Gregorian 2027-02-28.
     await openDate(pg,'2027-02-28','gregorian',['02-29','02-28','pascha:-28']);
     assert(await bookmarked(pg));
     await expectSavedRows(pg,[gJdn(2027,2,28)]);
     await pg.locator('#app [data-j]').click();assert.match(pg.url(),/date=2027-02-28&style=gregorian$/);
     await pg.locator('.cover [data-action=bookmark]').click();assert.deepEqual(await saved(pg),[]);assert(!(await bookmarked(pg)));
     await expectSavedRows(pg,[]);
     // In 2028 the ordinary and leap day remain separate.
     await openDate(pg,'2028-02-28','gregorian',['02-29','02-28']);
     await expectSavedRows(pg,[gJdn(2028,2,28),gJdn(2028,2,29)]);
     await pg.locator('#app [data-j]').first().click();await pg.locator('.cover [data-action=bookmark]').click();assert.deepEqual(await saved(pg),['02-29']);
     await expectSavedRows(pg,[gJdn(2028,2,29)]);
     // Palm Sunday 2027 Julian coincides with a fixed feast; deduplicate but remove both.
     await openDate(pg,'2027-04-25','julian',['04-12','pascha:-7']);
     assert(await bookmarked(pg));await expectSavedRows(pg,[gJdn(2027,4,25)]);
     await pg.locator('#app [data-j]').click();await pg.locator('.cover [data-action=bookmark]').click();assert.deepEqual(await saved(pg),[]);
     // Rare revised year 400 has two December 31 commemorations in civil year.
     await openDate(pg,'0400-01-01','revised',['12-31']);
     assert(await bookmarked(pg));await expectSavedRows(pg,[gJdn(400,1,1),gJdn(400,12,31)]);
     await pg.locator('#app [data-j]').last().click();assert.match(pg.url(),/date=0400-12-31&style=revised$/);assert(await bookmarked(pg));
     await pg.locator('.cover [data-action=bookmark]').click();assert.deepEqual(await saved(pg),[]);await expectSavedRows(pg,[]);
     console.log('PASS',locale,'absolute input-date conversion, invalid-date recovery, common/leap-day bookmark separation, movable/fixed dedup & removal, revised 400 double occurrence');
     await pg.close();
    }
  }
  // A running page must cross midnight including year boundaries. A shared date is fixed.
  for(const pinned of [false,true]){
    const pg=await browser.newPage({locale:'uk-UA',timezoneId:'UTC',serviceWorkers:'block'});
    await pg.clock.install({time:new Date('2026-12-31T23:59:20Z')});
    await pg.goto(base+(pinned?'#date=2026-12-31&style=julian':''));
    await pg.locator('.cover-date').filter({hasText:'18 грудня'}).waitFor();
    if(!pinned){
      await pg.locator('#settings').click();
      await revealSetting(pg,'[data-action=bulletin]');
      await pg.locator('#dialog [data-action=bulletin]').click();
      await pg.locator('#parishBulletin textarea[name=times]').fill('09:30');
    }
    await pg.clock.fastForward(46000);
    if(!pinned){
      assert.equal(await pg.locator('#parishBulletin textarea[name=times]').inputValue(),'09:30');
      await pg.locator('#dialog [data-action=close]').click();
    }
    await pg.locator('.cover-date').filter({hasText:pinned?'18 грудня':'19 грудня'}).waitFor();
    await pg.close();
  }
  console.log('PASS midnight rollover, form preservation and fixed shared dates');
  const context=await browser.newContext({viewport:{width:390,height:844},reducedMotion:'reduce',locale:'uk-UA'});
  const page=await context.newPage();
  const errors=[];page.on('console',m=>{if(m.type()==='error')console.log(m.text())});page.on('pageerror',e=>{errors.push(e.message);console.log(e.message)});
  page.on('pageerror',e=>errors.push(e.message));
  await page.goto(base+'#date=2027-01-07');
  await page.locator('.cover-date').waitFor();
  await page.locator('#mark svg').waitFor();
  assert.ok((await page.locator('.cover-date').textContent()).includes('25'));
  // Day sharing must not replace the recipient's preference or leak private entries.
  await page.goto(base+'#date=2027-01-07&style=revised');
  await page.locator('[data-action=restoreStyle]').waitFor();
  assert.equal(await page.evaluate(()=>localStorage.getItem('upckp_style')),null);
  await page.locator('[data-action=restoreStyle]').click();
  await page.locator('.day-main [data-action=rubrics]').waitFor();
  await page.locator('[data-action=personal]').click();
  await page.locator('[data-personal=add][data-type=health]').click();
  await page.locator('#personal-name').fill('PrivateTestEntry');
  await page.locator('.personal form').evaluate(f=>f.requestSubmit());
  await page.locator('.personal-entry').waitFor();
  await page.locator('#dialog [data-action=close]').click();
  await page.evaluate(()=>Object.defineProperty(navigator,'share',{configurable:true,value:async data=>{window.dayShare=data}}));
  await page.locator('[data-action=share]').click();
  const data=await page.evaluate(()=>window.dayShare);
  assert.equal(data.url,base+'#date=2027-01-07&style=julian');
  assert.ok(!JSON.stringify(data).includes('PrivateTestEntry'));
  await page.evaluate(()=>{localStorage.removeItem('upckp_personal_v1');delete navigator.share});
  // Check the finished build with genuine data, including nested back navigation.
  await page.goto(base+'#date=2027-05-02&style=julian');
  await page.locator('.cover-date').filter({hasText:'19'}).waitFor();
  await page.locator('.day-main [data-action=rubrics]').waitFor();
  await page.locator('#settings').click();
  await revealSetting(page,'.parish-setting');
  await page.locator('.parish-setting summary').click();
  await page.locator('.parish-setting [data-action^="parishDate:"]').click();
  assert.equal(await page.evaluate(()=>localStorage.getItem('upckp_parish_date')),'419');
  await page.locator('#dialog [data-action=close]').click();
  assert.equal(await page.locator('.parish-mark').innerText().then(t=>t.toLowerCase()),'храмове свято');
  await page.locator('[data-action=next]').first().click();
  assert.equal(await page.locator('.parish-mark').count(),0);
  await page.locator('[data-action=prev]').first().click();
  await page.locator('.parish-mark').waitFor();
  await page.locator('.day-main [data-action=rubrics]').click();
    await page.locator('#dialog [data-action^="psalter:"]').click();
  await page.locator('[data-psalm-set="0"]').click();
  assert.deepEqual(await page.locator('#dialog .rubrics h3').allTextContents(),[3,37,62,87,102,142].map(n=>'Псалом '+n));
  await page.keyboard.press('Escape');
  await page.fill('#openPsalm input','151');
  await page.click('#openPsalm button');
  assert.equal(await page.getAttribute('#openPsalm input','aria-invalid'),'true');
  await page.fill('#openPsalm input','50');
  await page.press('#openPsalm input','Enter');
  assert.equal(await page.locator('#dialog .rubrics h3').textContent(),'Псалом 50');
  assert.equal(await page.locator('#dialog [data-psalter-online="chapter"]').getAttribute('href'),
    'https://famous37.github.io/bibliia-upckp-android/#read/27/50?lang=uk');
  await page.keyboard.press('Escape');
  await page.locator('[data-kathisma="16"]').click();
  assert.equal(await page.locator('#dialogTitle').textContent(),'Кафизма 17');
  assert.equal(await page.locator('#dialog .rubrics h3').textContent(),'Псалом 118');
  assert.equal(await page.locator('#dialog [data-psalter-online="chapter"]').getAttribute('href'),
    'https://famous37.github.io/bibliia-upckp-android/#read/27/118?lang=uk');
  await page.keyboard.press('Escape');
  assert.equal(await page.locator('[data-kathisma]').count(),20);
  await page.keyboard.press('Escape');
  await page.locator('.scripture-ref').filter({hasText:'1:1–17'}).last().click();
  await page.locator('#verses .verse-label').first().waitFor();
  assert.equal(await page.locator('#verses .verse-label').count(),17);
  await page.keyboard.press('Escape');
  await page.locator('.rubrics .scripture-ref').first().waitFor();
  await page.keyboard.press('Escape');
  assert.equal(await page.locator('#dialog[open]').count(),0);
  await page.locator('#settings').click();
  assert.equal(await page.locator('#dialog .pref-group').count(),6);
  assert.equal(await page.locator('#dialog .pref-group[open]').count(),0);
  for(const [action,form] of [['dayLayout','#dayLayout'],['bulletin','#parishBulletin'],['alerts','#alertExport'],['synaxarion','#saintLibrary > select']]){
    await revealSetting(page,'[data-action='+action+']');
    await page.locator('#dialog [data-action='+action+']').click();
    await page.locator(form).waitFor();
    if(action==='bulletin'){
      await page.selectOption('#parishBulletin [name=period]','3');
      await page.selectOption('#parishBulletin [name=paper]','A6');
      await page.check('#parishBulletin [name=qr]');
      const [preview]=await Promise.all([page.waitForEvent('popup'),page.click('#parishBulletin button[type=submit]')]);
      await preview.locator('.date-code').first().waitFor();
      assert.equal(await preview.locator('main article .row').count(),6);
      assert.equal(await preview.locator('.date-code path').count(),6);
      await preview.close();
    }
    if(action==='synaxarion'){
      await page.locator(form).selectOption({index:1});
      assert.equal(await page.locator('[data-saint-list] summary').count(),lives.length);
      const filter=page.locator('#saintLibrary [name=saintCategory]');
      await filter.selectOption('apostle');
      assert.equal(await page.locator('[data-saint-list] summary').count(),15);
      await page.fill('#saintLibrary [name=lifeYears]','44');
      assert.equal(await page.locator('[data-saint-list] summary').count(),1);
      await page.fill('#saintLibrary [name=lifeYears]','');
      await filter.selectOption('venerable');
      assert.equal(await page.locator('[data-saint-list] summary').count(),lives.filter(s=>s.category==='venerable').length);
      await filter.selectOption({index:0});
      const life=page.locator('[data-saint-list] details').filter({has:page.locator('[data-action^="plate:"]')}).first();
      await life.locator('summary').first().click();
      assert(await life.locator('button[data-j]').count()>0);
      assert.equal(await life.locator('[data-action^="service:"]').count(),0);
      await life.locator('[data-action^="plate:"]').first().click();
      await page.locator('.full-art').waitFor();
      await page.keyboard.press('Escape');
      assert(await life.evaluate(x=>x.open));
      // Select the second of two fixed commemorations, independent of the day on screen.
      const basil=page.locator('[data-saint-list] details').filter({has:page.locator('[data-nameday=basil]')}).first();
      if(!await basil.evaluate(x=>x.open))await basil.locator('summary').first().click();
      const choice=basil.locator('[data-nameday=basil][data-fixed="01-30"]');
      await choice.click();
      assert.equal(await page.inputValue('#personal-name'),'');
      assert.equal(await page.inputValue('#personal-style'),'julian');
      assert.equal(await page.inputValue('#personal-date'),'2027-02-12');
      assert.equal(await page.inputValue('#personal-saint'),lives.find(s=>s.key==='basil').uk.name);
      await page.click('[data-personal=cancel]');
      assert(await basil.evaluate(x=>x.open));
      assert.equal(await page.evaluate(()=>localStorage.getItem('upckp_personal_v1')),null);
      await page.locator(form).selectOption({index:2});
      assert.equal(await page.locator('[data-saint-list] summary').count(),30);
      await page.fill('#saintLibrary input[type=search]','1995');
      assert.equal(await page.locator('[data-saint-list] summary').count(),2);
      assert.equal(history1995.length,2);
      for(const event of history1995){
        const row=page.locator('[data-saint-list] details').filter({has:page.locator('summary').filter({hasText:new RegExp([event.uk,event.en].map(v=>v.replace(/[.*+?^${}()|[\]\\]/g,'\\$&')).join('|'))})});
        assert.equal(await row.count(),1,'Exact local historical commemoration');
        await row.locator('summary').click();
        assert.equal(await row.locator('button[data-j]').getAttribute('data-j'),String(gJdn(...event.date.split('-').map(Number))));
        assert.equal(await row.locator('a').count(),0,'Technical sources stay outside devotional/history reader');
      }
    }
    if(action==='alerts'){
      assert.equal(await page.locator('#alertExport input[name="personal"]').isChecked(),false);
      assert.equal(await page.locator('#alertExport input[name="parish"]').isChecked(),false);
      assert.equal(await page.inputValue('#alertExport [name=parishMonth]'),'4');
      assert.equal(await page.inputValue('#alertExport [name=parishDay]'),'19');
    }
    await page.keyboard.press('Escape');
    await page.locator('.preferences').waitFor();
  }
  // The actual historical witnesses remain reachable centrally, with exact
  // links and labels for both 1995 events, not in the reading pane.
  await revealSetting(page,'[data-action=about]');
  await page.locator('#dialog [data-action=about]').click();
  await page.locator('#dialog [data-action=sourceRegister]').click();
  const historySources=page.locator('#dialog [data-action=sourceHistory]');
  await historySources.waitFor({state:'attached'});
  await historySources.evaluate(el=>el.closest('details').open=true);
  await historySources.click();
  await page.locator('#sourceRegisterBody article').waitFor();
  await page.locator('.life-sources summary').click();
  await page.locator('.life-sources input').fill('oca.org');
  assert((await page.locator('.life-sources a').count())>0);
  await page.locator('.life-sources summary').click();
  for(const event of history1995){
    const summary=page.getByText(event.uk,{exact:true}).or(page.getByText(event.en,{exact:true}));
    const sourceRow=page.locator('#sourceRegisterBody > article > details').filter({has:summary});
    assert.equal(await sourceRow.count(),1,'Exact historical event in the central register');
    assert.ok((await sourceRow.textContent()).includes(event.date));
    const source=sourceRow.locator('a[href="'+event.source.url+'"]');
    assert.equal(await source.count(),1,'Exact historical source centralized for this event');
    assert.equal(await source.textContent(),event.source.title);
    assert.equal(new URL(await source.getAttribute('href')).hostname,'risu.ua');
    assert.equal(await source.getAttribute('target'),'_blank');
  }
  await page.keyboard.press('Escape');
  await page.locator('#dialog [data-action=sourceHistory]').waitFor({state:'attached'});
  await page.keyboard.press('Escape');
  await page.locator('#dialog [data-action=sourceRegister]').waitFor();
  await page.keyboard.press('Escape');
  await page.locator('.preferences').waitFor();
  await revealSetting(page,'[data-action=gallery]');
  await page.locator('#dialog [data-action=gallery]').click();
  await page.locator('.gallery-icon').first().click();
  await page.locator('.full-art').waitFor();
  await page.keyboard.press('Escape');
  await page.locator('#iconGallery').waitFor();
  await page.keyboard.press('Escape');
  await revealSetting(page,'[data-action=backup]');
  await page.locator('#dialog [data-action=backup]').click();
  await page.locator('#localBackup').waitFor();
  await page.keyboard.press('Escape');
  await revealSetting(page,'[data-action=postcard]');
  await page.locator('#dialog [data-action=postcard]').click();
  await page.locator('.share-card button:enabled').waitFor();
  assert.ok(await page.locator('.share-card canvas').evaluate(c=>c.width>0&&c.height>0));
  await page.keyboard.press('Escape');
  await revealSetting(page,'[data-action=overview]');
  await page.locator('#dialog [data-action=overview]').click();
  await page.locator('.ov-selected [data-compare]').click();
  assert.equal(await page.locator('.ov-styles .ov-card').count(),3);
  await page.locator('#dialog [data-action=close]').click();
  await page.goto(base+'#date=2027-01-07');
  await page.locator('.cover-date').filter({hasText:'25'}).waitFor();
  const nav=async()=>await page.locator('#mobileNav').isVisible()?'#mobileNav':'#desktopNav';
  const activeNav=await nav();
  await page.locator(activeNav+' [data-view=search]').click();
  await page.locator('[data-action=advanced]').click();
  const form=page.locator('#advancedCalendar');
  await form.locator('[name=lookupYear]').fill('2027');
  await form.locator('[name=month]').selectOption('1');
  await form.locator('[name=rank]').selectOption('1');
  await form.locator('button[type=submit]').click();
  await form.locator('.lookup-results [data-j]').first().waitFor();
  await form.locator('[name=month]').selectOption('5');
  await form.locator('[name=rank]').selectOption('0');
  await form.locator('[name=bible]').fill('Jn 1:1');
  await form.locator('button[type=submit]').click();
  await form.locator('.lookup-results [data-j]').first().waitFor();
  await page.keyboard.press('Escape');
  await page.locator(activeNav+' [data-view=day]').click();
  console.log('PASS new tools, dates by service rank and verse, bilingual aliases');
  // Check computed opacity after cascade and breakpoint changes, including dialog overlays.
  async function checkGlass(selector){
    const result=await page.locator(selector).evaluate(el=>{
      const style=getComputedStyle(el);
      const ctx=document.createElement('canvas').getContext('2d');
      ctx.fillStyle=style.backgroundColor;
      ctx.fillRect(0,0,1,1);
      return {alpha:ctx.getImageData(0,0,1,1).data[3]/255,opacity:style.opacity,background:style.backgroundImage};
    });
    assert.ok(result.alpha>0&&result.alpha<.6,selector+' alpha '+result.alpha);
    assert.equal(result.opacity,'1');
    assert.equal(result.background,'none');
  }
  for(const [width,height] of [[320,640],[390,844],[844,390],[768,1024],[1024,768],[1440,900],[1920,1080]]){
    await page.setViewportSize({width,height});
    assert.equal(await page.evaluate(()=>document.documentElement.scrollWidth>innerWidth+1),false,'Day overflow '+width);
    const selector=await nav();
    await checkGlass('header');
    if(selector==='#mobileNav')await checkGlass(selector);
    await page.locator(selector+' [data-view=month]').click();
    assert.equal(await page.evaluate(()=>document.documentElement.scrollWidth>innerWidth+1),false,'Month overflow '+width);
    await page.locator('.month-head [data-action=pickMonth]').click();
    await page.locator('#dateYear').fill('1900');
    await page.locator('#dateMonth').fill('2');
    await page.locator('#dateDay').fill('29');
    await page.locator('#dateStyle').selectOption('gregorian');
    assert.equal(await page.locator('#applyDate').isDisabled(),true);
    await page.locator('#dateStyle').selectOption('julian');
    assert.equal(await page.locator('#applyDate').isEnabled(),true);
    await page.locator('#applyDate').click();
    assert.ok((await page.locator('.month-jump').textContent()).includes('1900'));
    await page.locator(selector+' [data-view=day]').click();
    await page.locator('[data-action=today]').click();
    await page.locator(selector+' [data-view=search]').click();
    await page.locator('#q').fill('Миколай');
    await checkGlass('header');
    await page.locator(selector+' [data-view=saved]').click();
    if(selector==='#mobileNav')await checkGlass(selector);
    assert.deepEqual(await page.locator(selector+' .nav-button').evaluateAll(items=>items.map(el=>el.dataset.view)),['day','month','search','saved','prayerbook']);
    await page.locator(selector+' [data-view=prayerbook]').click();
    await page.locator('#prayerbook .prayer-group').first().waitFor();
    assert.equal(await page.locator(selector+' [data-view=prayerbook]').getAttribute('aria-current'),'page');
    assert(await page.locator('#prayerbookPrint').isVisible());assert(await page.locator('#prayerbookPrint').isEnabled());
    assert(await page.locator('#prayerbookPrint').evaluate(el=>{const r=el.getBoundingClientRect();return r.width>=44&&r.height>=44&&r.right<=innerWidth&&r.left>=0}));
    assert.equal(await page.evaluate(()=>document.documentElement.scrollWidth>innerWidth+1),false,'Prayer book overflow '+width);
    await page.locator(selector+' [data-view=day]').click();
    assert(await page.locator('#prayerbookPrint').isHidden());
    assert.equal(await page.evaluate(()=>document.documentElement.scrollWidth>innerWidth+1),false,'Navigation overflow '+width);
  }
  for(const [width,height] of [[320,568],[980,2020],[1200,850]]){
    await page.setViewportSize({width,height});
    const buttons=page.locator('.day-main .actions button');
    assert.deepEqual(await buttons.evaluateAll(items=>items.map(el=>el.dataset.action)),['article','pick','quotes','dayCard','calculator','print','personal','share']);
    assert.equal(await page.locator('.day-main [data-action=print]').count(),1);
    assert.ok(await buttons.evaluateAll(items=>items.every(el=>{
      const r=el.getBoundingClientRect();
      return r.width>=44&&r.height>=44&&el.querySelector('svg')&&el.getAttribute('aria-label');
    })));
    assert.equal(await page.locator('.day-grid aside').isVisible(),width===1200);
    assert.ok(await page.evaluate(()=>Math.abs(document.querySelector('.day-grid').getBoundingClientRect().top-document.querySelector('.cover').getBoundingClientRect().top)<2));
    await page.locator('#settings').click();
    await revealSetting(page,'[data-action=print]');
    await page.locator('#dialog [data-action=print]').click();
    await page.locator('#pdfForm').waitFor();
    await page.locator('#dialog [data-action=back]').click();
    await revealSetting(page,'[data-action=article]');
    await page.locator('#dialog [data-action=article]').click();
    await page.locator('#dialog [data-action="article:0"]').click();
    await page.keyboard.press('Escape');
    await page.locator('#dialog [data-action="article:0"]').waitFor();
    await page.keyboard.press('Escape');
    await page.locator('.preferences').waitFor();
    await page.keyboard.press('Escape');
  }
  await page.locator('[data-action=calculator]').click();
  await page.locator('#calcYear').fill('2027');
  await page.locator('#calcStyle').selectOption('julian');
  assert.equal(await page.locator('.calc-event').count(),22);
  await page.locator('#calcStyle').selectOption('gregorian');
  assert.equal(await page.locator('.calc-event').count(),22);
  await page.locator('#dialog [data-action=close]').first().click();
  await page.goto(base+'#date=2027-04-18');
  await page.locator('.related').first().waitFor();
  assert.ok((await page.locator('.band').first().textContent()).includes('5-та'));
  await page.locator('.related').first().click();
  assert.ok((await page.locator('.cover-date').textContent()).includes('1 квітня'));
  await page.locator('[data-action=rubrics]').click();
  await page.locator('.reading-screen .reading-card h3').first().waitFor();
  assert.deepEqual(await page.locator('.reading-screen .reading-card h3').allTextContents(),['Вечірня','Часи']);
  assert.equal(await page.locator('.reading-screen .reading-reference').count(),3);
  await page.locator('#dialog [data-action=close]').first().click();
  await page.locator('[data-action=article]').first().click();
  await page.locator('#dialog article.rubrics').waitFor();
  assert.match(await page.locator('#dialogTitle').textContent(),/Церковні календарі/);
  await page.locator('#dialog [data-action=close]').first().click();
  assert.equal(await page.locator('link[rel=manifest]').getAttribute('href'),'./site.webmanifest');
  assert.match(await page.title(),/Церковний календар/);
  await page.locator('#language').click();
  assert.equal(await page.locator('html').getAttribute('lang'),'en');
  assert.match(await page.title(),/Orthodox Church Calendar/);
  assert.equal(await page.locator('link[rel=manifest]').getAttribute('href'),'./site-en.webmanifest');
  assert.equal(await page.evaluate(async()=> (await (await fetch(document.querySelector('link[rel=manifest]').href)).json()).lang),'en');
  await page.locator('#settings').click();
  await revealSetting(page,'[data-setting=theme]');
  await page.locator('[data-setting=theme]').selectOption('dark');
  assert.equal(await page.locator('html').getAttribute('data-theme'),'dark');
  await page.locator('#dialog [data-action=close]').first().click();
  const oldDate=page.url();
  await page.goto(base+'#date=2027-05-02&style=julian');
  await page.locator('.day-main [data-action=art]').first().click();
  await page.locator('#dialogTitle').filter({hasText:'Resurrection of Christ'}).waitFor();
  assert.doesNotMatch(await page.locator('#dialog .credit').innerText(),/[А-Яа-яІіЇїЄєҐґ]/);
  await page.keyboard.press('Escape');
  await page.goto(oldDate);
  await page.locator('.cover-date').waitFor();
  // Check all dialog families, reading zoom and the layout at narrow and wide sizes.
  const checkDialog=async(label)=>{
    const d=page.locator('#dialog');
    await d.locator('.dialog-body').waitFor();
    await checkGlass('#dialog .dialog-head');
    assert.equal(await d.getAttribute('aria-labelledby'),'dialogTitle');
    const metrics=await d.evaluate(el=>{
      const r=el.getBoundingClientRect(),h=el.querySelector('.dialog-head').getBoundingClientRect(),b=el.querySelector('.dialog-body');
      b.scrollTop=b.scrollHeight;
      const h2=el.querySelector('.dialog-head').getBoundingClientRect();
      return {fits:r.left>=-1&&r.top>=-1&&r.right<=innerWidth+1&&r.bottom<=innerHeight+1,head:Math.abs(h.top-h2.top)<1,overflow:b.scrollWidth>b.clientWidth+2};
    });
    assert.ok(metrics.fits,label+' outside viewport');
    assert.ok(metrics.head,label+' header scrolls away');
    assert.equal(metrics.overflow,false,label+' horizontal overflow');
    await d.locator('[data-action=close]').first().click();
  };
  for(const [width,height] of [[320,568],[390,844],[667,375],[768,1024],[1024,768],[1440,900],[2560,1440]]){
    await page.setViewportSize({width,height});
    await page.locator('#settings').click();
    await revealSetting(page,'[data-setting=scale]');
    await page.locator('[data-setting=scale]').fill('150');
    await checkDialog('Settings '+width);
    assert.equal(await page.evaluate(()=>document.documentElement.scrollWidth>innerWidth+1),false,'Large-text day '+width);
    await page.locator('[data-action=pick]').first().click();
    await checkDialog('Date '+width);
    await page.locator('[data-action=calculator]').click();
    await checkDialog('Calculator '+width);
    await page.locator('[data-action=rubrics]').click();
    await checkDialog('Rubrics '+width);
    await page.locator('[data-action=article]').first().click();
    await checkDialog('Article '+width);
    if(await page.locator('[data-action=art]').count()){
      await page.locator('[data-action=art]').click();
      const viewport=page.locator('.artViewport');
      assert.ok(await viewport.evaluate(el=>el===document.activeElement));
      await page.keyboard.press('=');
      await page.keyboard.press('+');
      assert.match(await page.locator('#artStatus').textContent(),/200%/);
      await page.keyboard.press('-');
      assert.equal(await page.locator('#artReset').textContent(),'150%');
      await page.keyboard.press('0');
      assert.deepEqual(await viewport.evaluate(el=>[el.scrollLeft,el.scrollTop]),[0,0]);
      assert.ok(await page.locator('#artMinus').isDisabled());
      await page.locator('#artPlus').click();assert.equal(await page.locator('#artReset').textContent(),'150%');await page.locator('#artReset').click();await checkDialog('Icon '+width);
    }
    const selector=await nav();
    await checkGlass('header');
    if(selector==='#mobileNav')await checkGlass(selector);
    await page.locator(selector+' [data-view=month]').click();
    assert.equal(await page.evaluate(()=>document.documentElement.scrollWidth>innerWidth+1),false,'Large-text month '+width);
    await page.locator(selector+' [data-view=day]').click();
  }
  await page.locator('#settings').click();
  await revealSetting(page,'[data-setting=scale]');
  await page.locator('[data-setting=scale]').fill('100');
  await page.keyboard.press('Escape');
  assert.equal(await page.locator('#dialog').isVisible(),false);
  await page.setViewportSize({width:390,height:844});
  await page.waitForFunction(()=>navigator.serviceWorker.controller!==null);
  await page.evaluate(async()=>{const files=await (await fetch('./data/print-files.json')).json();for(const file of files)await (await fetch('./data/'+file)).arrayBuffer()});
  // Replace one cached book with valid JSON of the wrong edition. The protected
  // inventory must find and repair precisely that file before going offline.
  await page.evaluate(async()=>{
    const name=(await caches.keys()).find(n=>n.startsWith('upckp-site-'));
    const cache=await caches.open(name);
    await cache.put('./data/readings-en.json',new Response('[]',{headers:{'Content-Type':'application/json'}}));
  });
  await page.locator('#settings').click();
  await revealSetting(page,'[data-action=offline]');
  await page.locator('#dialog [data-action=offline]').click();
  const repair=page.locator('[data-pack="en"]');
  await repair.click();
  await page.waitForFunction(()=>document.querySelector('#packRefresh')?.disabled===false);
  assert.equal(await repair.count(),0);
  assert(await page.locator('#packAll').isVisible());
  assert.equal(await page.locator('[data-collection="octoechos"]').count(),0);
  assert.match(await page.locator('[data-collection="en"]').innerText(),/2 \/ 2/);
  await page.locator('#dialog [data-action=close]').click();
  await context.setOffline(true);
  await page.reload();
  await page.locator('.cover-date').waitFor();
  assert.equal(await page.locator('html').getAttribute('lang'),'en');
  assert.match(await page.title(),/Orthodox Church Calendar/);
  assert.equal(await page.locator('link[rel=manifest]').getAttribute('href'),'./site-en.webmanifest');
  assert.equal(await page.evaluate(async()=> (await (await fetch(document.querySelector('link[rel=manifest]').href)).json()).lang),'en');
  await page.locator('#settings').click();
  await revealSetting(page,'[data-action=offline]');
  await page.locator('#dialog [data-action=offline]').click();
  await page.locator('#packRows > *').first().waitFor();
  await page.locator('#dialog [data-action=close]').click();
  await page.locator('.day-main [data-action=rubrics]').waitFor();
  assert.equal(await page.locator('[data-action^="octoechos:"],[data-action^="office:"]').count(),0);
  await page.locator('.day-main [data-action=rubrics]').click();
    await page.locator('#dialog [data-action^="psalter:"]').click();
  await page.locator('#kathismas .result').first().waitFor();
  if(await page.locator('.psalm-catalogue').count())await page.locator('.psalm-catalogue summary').click();
  await page.locator('[data-psalm-set="4"]').click();
  assert.deepEqual(await page.locator('#dialog .rubrics h3').allTextContents(),['Psalm 83','Psalm 84','Psalm 85']);
  await page.keyboard.press('Escape');
  await page.locator('[data-kathisma="19"]').click();
  assert.equal(await page.locator('#dialog .rubrics h3').last().textContent(),'Psalm 150');
  assert.equal(await page.locator('#dialog [data-psalter-online="chapter"]').last().getAttribute('href'),
    'https://famous37.github.io/bibliia-upckp-android/#read/27/150?lang=en');
  await page.locator('#dialog [data-action=close]').click();
  await page.locator('[data-action=rubrics]').click();
  await page.locator('.reading-screen .reading-card h3').first().waitFor();
  assert.deepEqual(await page.locator('.reading-screen .reading-card h3').allTextContents(),['Vespers','Hours']);
  assert.equal(await page.locator('.reading-screen .reading-reference').count(),3);
  await page.keyboard.press('Escape');
  await page.locator('.day-main [data-action=print]').click();
  await page.locator('#py').fill('2027');
  await page.locator('#pm').selectOption('1');
  await page.locator('#pc').selectOption('0');
  for(const l of ['0','1']){
    await page.locator('#pl').selectOption(l);
    await page.locator('#pdfForm button[type=submit]').click();
    await page.locator('#pdfResult a[download]').waitFor({timeout:60000});
    assert.ok(await page.evaluate(async()=> (await (await fetch(document.querySelector('#pdfResult a').href)).blob()).size>9000));
    if(l==='1'){
      // Greek Alpha ornament measurement previously cached its Latin A
      // component without Unicode. The page looked right but search/copy
      // silently omitted this A from the embedded text layer.
      const text=await page.evaluate(async()=>{
        const lib=await import('./pdf-viewer.mjs');lib.GlobalWorkerOptions.workerSrc=new URL('./pdf.worker.mjs',location.href).href;
        const data=new Uint8Array(await (await fetch(document.querySelector('#pdfResult a').href)).arrayBuffer());
        const task=lib.getDocument({data,isEvalSupported:false});const pdf=await task.promise;
        try{
          const destination=await pdf.getDestination('day-1-1');
          if(!destination)throw Error('day destination missing');
          const number=(await pdf.getPageIndex(destination[0]))+1;
          const contents=await pdf.getOutline();
          if(!contents?.some(x=>x.title==='Contents'))throw Error('book outline missing');
          return {text:(await (await pdf.getPage(number)).getTextContent()).items.map(x=>x.str).join(' '),number};
        }finally{await task.destroy()}
      });
      assert.match(text.text,/Martyrs Elijah, Probus and Ares of Egypt/);
      await page.locator('#pdfResult button').click();await page.locator('#pdfPage').filter({hasText:/1 \/ [1-9]/}).waitFor({timeout:30000});await page.locator('#pdfNext').click();await page.locator('#pdfPage').filter({hasText:/2 \/ [1-9]/}).waitFor();
      const dayLink=page.locator('.pdfInternalLink[data-page="'+text.number+'"]').first();
      await dayLink.waitFor();await dayLink.click();await page.locator('#pdfPage').filter({hasText:new RegExp('^'+text.number+' / ')}).waitFor();
      await page.locator('.pdfInternalLink[data-page="2"]').first().click();await page.locator('#pdfPage').filter({hasText:/^2 \/ [1-9]/}).waitFor();
      const last=Number(await page.locator('#pdfJump').getAttribute('max'));
      assert.ok(last>2);
      await page.locator('#pdfJump').fill(String(last));await page.locator('#pdfGo').click();
      await page.locator('#pdfPage').filter({hasText:new RegExp('^'+last+' / '+last+'$')}).waitFor();
      assert.equal(await page.locator('#pdfNext').isDisabled(),true);
      await page.locator('#pdfJump').fill('1');await page.locator('#pdfJump').press('Enter');
      await page.locator('#pdfPage').filter({hasText:/^1 \/ [1-9]/}).waitFor();
      assert.equal(await page.locator('#pdfPrev').isDisabled(),true);}
  }
  await mkdir('proof',{recursive:true});
  for(const [edition,size,month] of [['0','A5','1'],['1','A5','1'],['1','A4 · 2 × A5','0'],['2','A3','0'],['2','A4','4'],['3','A2','0'],['3','A2','4']]){
    await page.locator('#pe').selectOption(edition);
    await page.locator('#pm').selectOption(month);
    await page.locator('#ps').selectOption(size);
    await page.locator('#pl').selectOption('0');
    await page.locator('#pdfForm button[type=submit]').click();
    const dl=page.waitForEvent('download',{timeout:90000});
    await page.locator('#pdfResult a[download]').click({timeout:90000});
    await (await dl).saveAs('proof/'+edition+'-'+size.slice(0,2)+'-'+month+'.pdf');
    const meta=await page.evaluate(async()=>{const lib=await import('./pdf-viewer.mjs');lib.GlobalWorkerOptions.workerSrc=new URL('./pdf.worker.mjs',location.href).href;const data=new Uint8Array(await (await fetch(document.querySelector('#pdfResult a').href)).arrayBuffer());const task=lib.getDocument({data,isEvalSupported:false});const pdf=await task.promise;const view=(await pdf.getPage(1)).view;const meta={pages:pdf.numPages,width:view[2],height:view[3]};await task.destroy();return meta});
    console.log('PDF',edition,size,month,meta);
    if(+edition===1&&month!=='0')assert.equal(meta.pages,2,'Month and publication panel');
    if(+edition>=2)assert.equal(meta.pages,1,'Single-sheet edition '+edition+' '+month);
    if(+edition===1&&month==='0')assert.equal(meta.pages,7,'Two-up annual');
    assert.equal(meta.width>meta.height,+edition!==0&&!size.includes('×'),'Paper orientation');
  }
  await page.locator('#pa').selectOption('1');
  await page.locator('#pb').selectOption('1');
  await page.locator('#pdfForm button[type=submit]').click();
  await page.locator('#pdfResult a[download]').waitFor({timeout:60000});
  assert.match(await page.locator('a[download]').getAttribute('download'),/-mono.pdf$/);
  assert.equal(await page.locator('#pdfResult .credit').count(),0);
  assert.deepEqual(errors,[]);
  for (const engine of [webkit,firefox]) {
    const other=await engine.launch({headless:true});
    try{
      const pg=await other.newPage({locale:'uk-UA'});
      pg.on('pageerror',e=>console.log(engine.name(),e.message));
      await pg.goto(base+'#date=2027-01-14');
      await pg.locator('.cover-date').waitFor();
      await pg.locator('#language').click();
      for(const [width,height] of [[320,568],[844,390],[768,1024],[1440,900]]){
        await pg.setViewportSize({width,height});
        await pg.locator('#settings').click();
        await revealSetting(pg,'[data-action=print]');
        await pg.locator('#dialog [data-action=print]').click();
        assert.ok(await pg.locator('#pdfForm').isVisible());
        assert.ok(await pg.evaluate(()=>document.documentElement.scrollWidth<=innerWidth+1 && document.querySelector('.dialog-body').scrollWidth<=document.querySelector('.dialog-body').clientWidth+1),engine.name()+' '+width);
        await pg.keyboard.press('Escape');
        await pg.locator('.preferences').waitFor();
        await pg.locator('#dialog [data-action=close]').click();
        await pg.locator('#dialog').waitFor({state:'hidden'});
      }
      await pg.locator('.day-main [data-action=print]').click();
      await pg.locator('#pm').selectOption('1');
      await pg.locator('#pdfForm button[type=submit]').click();
      await pg.locator('#pdfResult a[download]').waitFor({timeout:60000});
      console.log('PASS',engine.name(),'responsive print and PDF');
    }finally{await other.close()}
  }
  console.log('PASS: vector calendar icon, seven viewport sizes, date input validation, calendar navigation, language, theme, offline reload');
} finally {await browser?.close();server.kill();}
