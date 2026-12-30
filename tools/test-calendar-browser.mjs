import {auditOctoechos} from './audit-octoechos-offline.mjs';
import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import {spawn} from 'node:child_process';
import {chromium,webkit,firefox} from 'playwright';
const lives=JSON.parse(readFileSync(new URL('../app/src/main/assets/saints-starter.json',import.meta.url),'utf8'));
const server=spawn('python3',['-m','http.server','8765','--bind','127.0.0.1','--directory','docs'],{stdio:'ignore'});
const base='http://127.0.0.1:8765/';
let browser;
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
  for(const language of ['uk','en'])await auditOctoechos(browser,base,language,320);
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
  // An optional, reversible aid for the Ukrainian reading edition.
  for(const locale of ['uk-UA','en-GB']){
    const pg=await browser.newPage({locale,viewport:{width:320,height:710},serviceWorkers:'block'});
    await pg.goto(base+'#date=2027-08-01&style=julian');
    await pg.locator('[data-action^="service:"]').first().click();
    const choir=pg.locator('[data-action^="office:"]').nth(2);
    await choir.click();
    await pg.locator('#officeParts section').first().waitFor();
    for(const selector of ['#officeSelect','#officeScale','#officeJump'])await readableValue(pg,selector);
    const box=pg.locator('#officeAccents'),rows=pg.locator('#officeParts [data-variant]');
    if(locale==='uk-UA'){
      const raw=await rows.allTextContents();
      assert(raw.length>0);
      assert(!await box.isChecked());
      await box.check();
      const marked=await rows.allTextContents();
      assert(marked.every(t=>t.includes('́')));
      assert.deepEqual(marked.map(t=>t.replaceAll('́','')),raw);
      await pg.keyboard.press('Escape');
      await choir.click();
      assert(await box.isChecked());
      await box.uncheck();
      assert.deepEqual(await rows.allTextContents(),raw);
    }else assert.equal(await box.count(),0);
    assert(await pg.locator('#officeParts').evaluate(el=>el.scrollWidth<=el.clientWidth+2));
    await pg.close();
  }
  for(const locale of ['uk-UA','en-GB']){
    const pg=await browser.newPage({locale,viewport:{width:320,height:710},serviceWorkers:'block'});
    await pg.goto(base+'#date=2027-07-11&style=julian');
    await pg.locator('[data-action^="service:"]').first().click();
    await pg.locator('[data-action^="psalter:"]').click();
    await pg.locator('#openPsalm').waitFor();
    const buttons=pg.locator('[data-daily-kathisma]');
    assert.deepEqual(await buttons.evaluateAll(nodes=>nodes.map(n=>n.dataset.dailyKathisma)),['2','3']);
    await buttons.first().click();
    assert.equal(await pg.locator('#dialogTitle').textContent(),locale==='uk-UA'?'Кафизма 2':'Kathisma 2');
    const text=await pg.locator('#dialog .rubrics').innerText();
    await pg.keyboard.press('Escape');
    await pg.locator('[data-kathisma="1"]').click();
    assert.equal(await pg.locator('#dialog .rubrics').innerText(),text);
    await pg.close();
  }
  // A running page must cross midnight including year boundaries. A shared date is fixed.
  for(const pinned of [false,true]){
    const pg=await browser.newPage({locale:'uk-UA',timezoneId:'UTC',serviceWorkers:'block'});
    await pg.clock.install({time:new Date('2026-12-31T23:59:20Z')});
    await pg.goto(base+(pinned?'#date=2026-12-31&style=julian':''));
    await pg.locator('.cover-date').filter({hasText:'18 грудня'}).waitFor();
    if(!pinned){
      await pg.locator('#settings').click();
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
  const errors=[];page.on('console',m=>{if(m.type()==='error')console.log(m.text())});page.on('pageerror',e=>console.log(e.message));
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
  await page.locator('[data-action^="service:"]').first().click();
  await page.locator('.service details summary').first().waitFor();
  const parishButton=page.locator('.service [data-action^="parishDate:"]');
  await parishButton.locator('..').locator('summary').click();
  await parishButton.click();
  assert.equal(await page.evaluate(()=>localStorage.getItem('upckp_parish_date')),'419');
  const explanation=page.locator('.service details').first();
  await explanation.locator('summary').click();
  assert((await explanation.innerText()).includes('Храмове свято'));
  for(let r=0;r<3;r++){
    await page.locator('[data-action^="office:"]').nth(r).click();
    const list=page.locator('#officeParts section[data-office] h3');
    assert((await list.count())>1);
    assert.equal(await page.locator('#officeJump option').count(),1+await list.count());
    await page.selectOption('#officeJump',String(await list.count()-1));
    assert(await list.last().evaluate(e=>e===document.activeElement));
    assert.equal(await page.inputValue('#officeJump'),'');
    await page.locator('[data-contents]').click();
    assert(await page.locator('#officeJump').evaluate(e=>e===document.activeElement));
    await page.selectOption('#officeSelect','4');
    assert.equal(await page.locator('#officeJump option').count(),1+await list.count());
    await page.selectOption('#officeScale','2');
    await page.locator('#officeParts .scripture-ref').filter({hasText:'1:1–17'}).first().click();
    await page.locator('#verses .verse-label').first().waitFor();
    await page.keyboard.press('Escape');
    assert.equal(await page.inputValue('#officeSelect'),'4');
    await page.keyboard.press('Escape');
    await page.locator('[data-action^="office:"]').nth(r).click();
    assert.equal(await page.inputValue('#officeSelect'),'4');
    assert.equal(await page.inputValue('#officeScale'),'2');
    await page.keyboard.press('Escape');
  }

  await page.locator('[data-action^="psalter:"]').click();
  await page.locator('[data-psalm-set="0"]').click();
  assert.deepEqual(await page.locator('#dialog .rubrics h3').allTextContents(),[3,37,62,87,102,142].map(n=>'Псалом '+n));
  await page.keyboard.press('Escape');
  await page.fill('#openPsalm input','151');
  await page.click('#openPsalm button');
  assert.equal(await page.getAttribute('#openPsalm input','aria-invalid'),'true');
  await page.fill('#openPsalm input','50');
  await page.press('#openPsalm input','Enter');
  assert.equal(await page.locator('#dialog .rubrics h3').textContent(),'Псалом 50');
  await page.keyboard.press('Escape');
  await page.locator('[data-kathisma="16"]').click();
  assert.equal(await page.locator('#dialogTitle').textContent(),'Кафизма 17');
  assert.equal(await page.locator('#dialog .rubrics h3').textContent(),'Псалом 118');
  await page.keyboard.press('Escape');
  assert.equal(await page.locator('[data-kathisma]').count(),20);
  await page.keyboard.press('Escape');
  await page.locator('[data-action^="serviceRead:"]').click();
  await page.locator('.scripture-ref').filter({hasText:'1:1–17'}).last().click();
  await page.locator('#verses .verse-label').first().waitFor();
  assert.equal(await page.locator('#verses .verse-label').count(),17);
  await page.keyboard.press('Escape');
  await page.locator('.rubrics .scripture-ref').first().waitFor();
  await page.keyboard.press('Escape');
  await page.locator('.service').waitFor();
  await page.keyboard.press('Escape');
  await page.locator('#settings').click();
  for(const [action,form] of [['dayLayout','#dayLayout'],['bulletin','#parishBulletin'],['alerts','#alertExport'],['synaxarion','#saintLibrary > select']]){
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
      await life.locator('[data-action^="service:"]').first().click();
      await page.locator('.service').waitFor();
      await page.keyboard.press('Escape');
      assert(await life.evaluate(x=>x.open));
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
      await page.locator('[data-saint-list] summary').first().click();
      assert((await page.locator('[data-saint-list] details[open] a').getAttribute('href')).startsWith('https://risu.ua/'));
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
  await page.locator('#dialog [data-action=gallery]').click();
  await page.locator('.gallery-icon').first().click();
  await page.locator('.full-art').waitFor();
  await page.keyboard.press('Escape');
  await page.locator('#iconGallery').waitFor();
  await page.keyboard.press('Escape');
  await page.locator('#dialog [data-action=backup]').click();
  await page.locator('#localBackup').waitFor();
  await page.keyboard.press('Escape');
  await page.locator('#dialog [data-action=postcard]').click();
  await page.locator('.share-card button:enabled').waitFor();
  assert.ok(await page.locator('.share-card canvas').evaluate(c=>c.width>0&&c.height>0));
  await page.keyboard.press('Escape');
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
    await page.locator(selector+' [data-view=day]').click();
    assert.equal(await page.evaluate(()=>document.documentElement.scrollWidth>innerWidth+1),false,'Navigation overflow '+width);
  }
  for(const [width,height] of [[320,568],[980,2020],[1200,850]]){
    await page.setViewportSize({width,height});
    const buttons=page.locator('.day-main .actions button');
    assert.deepEqual(await buttons.evaluateAll(items=>items.map(el=>el.dataset.action)),['article','pick','calculator','print','share']);
    assert.equal(await page.locator('.day-main [data-action=print]').count(),1);
    assert.ok(await buttons.evaluateAll(items=>items.every(el=>{
      const r=el.getBoundingClientRect();
      return r.width>=44&&r.height>=44&&r.top===items[0].getBoundingClientRect().top&&el.querySelector('svg')&&el.getAttribute('aria-label');
    })));
    assert.equal(await page.locator('.day-grid aside').isVisible(),width===1200);
    assert.ok(await page.evaluate(()=>Math.abs(document.querySelector('.day-grid').getBoundingClientRect().top-document.querySelector('.cover').getBoundingClientRect().top)<2));
    await page.locator('#settings').click();
    await page.locator('#dialog [data-action=print]').click();
    await page.locator('#pdfForm').waitFor();
    await page.locator('#dialog [data-action=back]').click();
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
  await page.locator('.rubrics .rubric-heading').first().waitFor();
  await page.locator('#dialog [data-action=close]').first().click();
  await page.locator('[data-action=article]').first().click();
  await page.locator('.rubrics').waitFor();
  await page.locator('#dialog [data-action=close]').first().click();
  assert.equal(await page.locator('link[rel=manifest]').getAttribute('href'),'./site.webmanifest');
  assert.match(await page.title(),/Церковний календар/);
  await page.locator('#language').click();
  assert.equal(await page.locator('html').getAttribute('lang'),'en');
  assert.match(await page.title(),/Orthodox Church Calendar/);
  assert.equal(await page.locator('link[rel=manifest]').getAttribute('href'),'./site-en.webmanifest');
  assert.equal(await page.evaluate(async()=> (await (await fetch(document.querySelector('link[rel=manifest]').href)).json()).lang),'en');
  await page.locator('#settings').click();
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
    await cache.put('./data/octoechos-en.json',new Response('[]',{headers:{'Content-Type':'application/json'}}));
  });
  await page.locator('#settings').click();
  await page.locator('#dialog [data-action=offline]').click();
  const repair=page.locator('[data-pack="octoechos"]');
  await repair.click();
  await page.waitForFunction(()=>document.querySelector('#packRefresh')?.disabled===false);
  assert.equal(await repair.count(),0);
  assert.match(await page.locator('[data-collection="octoechos"]').innerText(),/2 \/ 2/);
  await page.locator('#dialog [data-action=close]').click();
  await context.setOffline(true);
  await page.reload();
  await page.locator('.cover-date').waitFor();
  assert.equal(await page.locator('html').getAttribute('lang'),'en');
  assert.match(await page.title(),/Orthodox Church Calendar/);
  assert.equal(await page.locator('link[rel=manifest]').getAttribute('href'),'./site-en.webmanifest');
  assert.equal(await page.evaluate(async()=> (await (await fetch(document.querySelector('link[rel=manifest]').href)).json()).lang),'en');
  await page.locator('#settings').click();
  await page.locator('#dialog [data-action=offline]').click();
  await page.locator('#packRows > *').first().waitFor();
  await page.locator('#dialog [data-action=close]').click();
  await page.locator('[data-action^="service:"]').first().click();
  await page.locator('[data-action^="psalter:"]').click();
  await page.keyboard.press('Escape');
  await page.locator('[data-action^="octoechos:"]').click();
  await page.selectOption('#octoechosTone','8');
  assert.equal(await page.locator('[data-canon]').count(),3);
  await page.locator('[data-canon="1"]').click();
  assert.equal(await page.locator('#octoechosText summary').count(),8);
  const fourth=page.locator('#octoechosText details').filter({hasText:'Ode 4'});
  await fourth.locator('summary').click();
  assert.match(await fourth.innerText(),/mystery of your dispensation/);
  assert.doesNotMatch(await fourth.innerText(),/awaits verification/);
  await page.keyboard.press('Escape');
  await page.locator('[data-canon="2"]').click();
  await fourth.locator('summary').click();
  assert.match(await fourth.innerText(),/mystery of your dispensation/);
  assert.doesNotMatch(await fourth.innerText(),/awaits verification/);
  await page.keyboard.press('Escape');
  assert.equal(await page.inputValue('#octoechosTone'),'8');
  await page.selectOption('#octoechosTone','1');
  const dayFilter=page.locator('#octoechosDay');
  for(const [index,expected] of [27,3,4,4,4,4,4,4].entries()){
    await dayFilter.selectOption(String(index));
    assert.equal(await page.locator('[data-canon]').count(),expected);
  }
  await page.locator('[data-canon]').filter({hasText:'Friday evening'}).click();
  assert.match(await page.locator('#octoechosText h3').innerText(),/Friday evening/);
  assert.equal(await page.locator('#octoechosText summary').count(),9);
  await page.keyboard.press('Escape');
  assert.equal(await dayFilter.inputValue(),'7');
  await page.selectOption('#octoechosTone','8');
  assert(!(await dayFilter.isVisible()));
  assert.equal(await page.locator('[data-canon]').count(),3);
  await page.selectOption('#octoechosTone','1');
  assert.equal(await dayFilter.inputValue(),'7');
  await page.selectOption('#octoechosTone','2');
  assert.equal(await dayFilter.inputValue(),'0');
  await dayFilter.selectOption('2');
  await page.locator('[data-canon]').filter({hasText:'Monday · hymns'}).click();
  await page.locator('#octoechosText summary').first().click();
  assert.equal(await page.locator('#octoechosText details[open] h4').filter({hasText:'if there is no Menaion'}).count(),3);
  await page.keyboard.press('Escape');
  await page.selectOption('#octoechosTone','1');
  assert.equal(await dayFilter.inputValue(),'7');
  await page.selectOption('#octoechosTone','2');
  assert.equal(await dayFilter.inputValue(),'2');
  await page.selectOption('#octoechosTone','1');
  await dayFilter.selectOption('0');
  await page.locator('[data-canon]').filter({hasText:'Tuesday · canon to St John'}).click();
  assert.equal(await page.locator('#octoechosText summary').count(),8);
  assert.match(await page.locator('#octoechosText a').last().getAttribute('href'),/hlas-1-vivtorok/);
  await page.locator('#octoechosText summary').nth(6).click();
  assert.equal(await page.locator('#octoechosText details[open] h4').count(),5);
  await page.keyboard.press('Escape');
  for(const weekday of ['Monday','Tuesday','Wednesday','Thursday','Friday','Saturday']){
    await page.locator('[data-canon]').filter({hasText:weekday+' · hymns'}).click();
    const headings=page.locator('#octoechosText summary');
    assert.equal(await headings.count(),7);
    assert.equal(await headings.nth(4).textContent(),weekday==='Saturday'?'Matins · At the Praises':'Matins · After kathisma 3');
    await headings.nth(4).click();
    assert.equal(await page.locator('#octoechosText details[open] h4').count(),weekday==='Saturday'?6:weekday==='Monday'?2:3);
    await page.keyboard.press('Escape');
    assert.equal(await page.inputValue('#octoechosTone'),'1');
  }
  await page.keyboard.press('Escape');
  await page.locator('[data-action^="psalter:"]').click();
  await page.locator('[data-psalm-set="4"]').click();
  assert.deepEqual(await page.locator('#dialog .rubrics h3').allTextContents(),['Psalm 83','Psalm 84','Psalm 85']);
  await page.keyboard.press('Escape');
  await page.locator('[data-kathisma="19"]').click();
  assert.equal(await page.locator('#dialog .rubrics h3').last().textContent(),'Psalm 150');
  await page.locator('#dialog [data-action=close]').click();
  await page.locator('[data-action=rubrics]').click();
  await page.locator('.rubrics .rubric-heading').first().waitFor();
  await page.keyboard.press('Escape');
  await page.locator('.day-main [data-action=print]').click();
  await page.locator('#py').fill('2027');
  await page.locator('#pm').selectOption('1');
  for(const l of ['0','1']){
    await page.locator('#pl').selectOption(l);
    await page.locator('#pdfForm button[type=submit]').click();
    await page.locator('#pdfResult a[download]').waitFor({timeout:60000});
    assert.ok(await page.evaluate(async()=> (await (await fetch(document.querySelector('#pdfResult a').href)).blob()).size>9000));
    if(l==='1'){await page.locator('#pdfResult button').click();await page.locator('#pdfPage').filter({hasText:/1 \/ [1-9]/}).waitFor({timeout:30000});await page.locator('#pdfNext').click();await page.locator('#pdfPage').filter({hasText:/2 \/ [1-9]/}).waitFor();}
  }
  const fs=await import('node:fs/promises');
  await fs.mkdir('proof',{recursive:true});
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
