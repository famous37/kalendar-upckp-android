import assert from 'node:assert/strict';
import {spawn} from 'node:child_process';
import {chromium} from 'playwright';
const server=spawn('python3',['-m','http.server','8765','--bind','127.0.0.1','--directory','docs'],{stdio:'ignore'});
const base='http://127.0.0.1:8765/';
let browser;
try {
  for(let attempt=0;attempt<40;attempt++){
    try{if((await fetch(base)).ok)break}catch{}
    await new Promise(r=>setTimeout(r,150));
  }
  browser=await chromium.launch({headless:true});
  const context=await browser.newContext({viewport:{width:390,height:844},reducedMotion:'reduce',locale:'uk-UA'});
  const page=await context.newPage();
  const errors=[];
  page.on('pageerror',e=>errors.push(e.message));
  await page.goto(base+'#date=2027-01-07');
  await page.locator('.cover-date').waitFor();
  await page.locator('#mark svg').waitFor();
  assert.ok((await page.locator('.cover-date').textContent()).includes('25'));
  const nav=async()=>await page.locator('#mobileNav').isVisible()?'#mobileNav':'#desktopNav';
  for(const [width,height] of [[320,640],[390,844],[844,390],[768,1024],[1024,768],[1440,900],[1920,1080]]){
    await page.setViewportSize({width,height});
    assert.equal(await page.evaluate(()=>document.documentElement.scrollWidth>innerWidth+1),false,'Day overflow '+width);
    const selector=await nav();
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
    await page.locator(selector+' [data-view=day]').click();
    assert.equal(await page.evaluate(()=>document.documentElement.scrollWidth>innerWidth+1),false,'Navigation overflow '+width);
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
  await page.locator('#language').click();
  assert.equal(await page.locator('html').getAttribute('lang'),'en');
  await page.locator('#settings').click();
  await page.locator('[data-setting=theme]').selectOption('dark');
  assert.equal(await page.locator('html').getAttribute('data-theme'),'dark');
  await page.locator('#dialog [data-action=close]').first().click();
  await page.waitForFunction(()=>navigator.serviceWorker.controller!==null);
  await context.setOffline(true);
  await page.reload();
  await page.locator('.cover-date').waitFor();
  assert.equal(await page.locator('html').getAttribute('lang'),'en');
  await page.locator('[data-action=rubrics]').click();
  await page.locator('.rubrics .rubric-heading').first().waitFor();
  assert.deepEqual(errors,[]);
  console.log('PASS: vector calendar icon, seven viewport sizes, date input validation, calendar navigation, language, theme, offline reload');
} finally {await browser?.close();server.kill();}
