import assert from 'node:assert/strict';
import {createRequire} from 'node:module';
import {readFileSync} from 'node:fs';
import {resolveCommentaries} from '../docs/patristic-reader.mjs';

function fixture(lang){
  const en=lang==='en';
  const one=en?'Jn3:16':'Ін3:16',two=en?'Jn3:17':'Ін3:17';
  const url='https://famous37.github.io/bibliia-upckp-android/#read/60/3/15?lang='+lang;
  const asset='patristic-'+lang+'/'+'c'.repeat(24)+'.json';
  return {version:1,works:[
    {author:en?'St John Chrysostom':'Святитель Іоан Золотоустий',title:'Homily <img src=x>',edition:'Test edition',
      source:'Verified source',url:'https://parafia.org.ua/text',license:'Test license',asset},
    {author:'Other',title:'Test',edition:'Test',asset:'../../other.json',url:'javascript:alert(1)'},
    {author:'',title:'Unknown',edition:'Test'}
  ],readings:{
    [one]:[[0,'3:16',url],[0,'3:16',url],[2,'3:16',url],[999,'3:16',url]],
    [two]:[[0,'3:17',url],[1,'3:17','https://unknown.invalid']]
  }};
}
for(const lang of ['uk','en']){
  const data=fixture(lang);
  const queries=Object.keys(data.readings).map(k=>[k,'John']);
  const result=resolveCommentaries(data,queries,lang);
  assert.equal(result.length,2);
  assert.equal(result[0].citations.length,2);
  assert.equal(result[0].citations[0].title,'John 3:16');
  assert.equal(result[0].asset,data.works[0].asset);
  assert.equal(result[1].url,'');
  assert.equal(result[1].asset,'');
  assert.equal(result[1].citations[0].url,'');
  assert.deepEqual(resolveCommentaries(data,[['Lk2:1','Luke']],lang),[]);
  assert.deepEqual(resolveCommentaries(null,queries,lang),[]);
  assert.deepEqual(resolveCommentaries({...data,version:2},queries,lang),[]);
  assert.equal(resolveCommentaries(data,queries,lang==='uk'?'en':'uk')[0].asset,'');
  assert.equal(result[0].excerpt,undefined);
  const duplicate={...data.works[0],asset:data.works[0].asset.replace('c'.repeat(24),'b'.repeat(24))};
  data.works.push(duplicate,{...duplicate,author:'Other author'});
  data.readings[queries[0][0]].push([3,'3:16',''],[4,'3:16','']);
  const grouped=resolveCommentaries(data,queries,lang);
  assert.equal(grouped.length,4);
  assert.equal(grouped[0].excerpt,lang==='en'?'Excerpt 1 of 2':'Уривок 1 із 2');
  assert.equal(grouped[1].excerpt,lang==='en'?'Excerpt 2 of 2':'Уривок 2 із 2');
  assert.equal(grouped[1].asset,duplicate.asset);
  assert.equal(grouped[2].excerpt,undefined);
  assert.equal(grouped[0].title,grouped[1].title);
  assert.equal(data.works[0].excerpt,undefined);
}
console.log('Patristic reader attribution, grouping and validation passed');

if(process.argv.includes('--browser')){
  const {chromium}=createRequire(import.meta.url)('playwright');
  const browser=await chromium.launch({executablePath:process.env.CHROMIUM_PATH});
  try{
    for(const lang of ['uk','en']){
      const page=await browser.newPage({viewport:{width:320,height:710}});
      page.setDefaultTimeout(9000);
      const data=fixture(lang), requests=[];
      data.works.push({...data.works[0],asset:data.works[0].asset.replace('c'.repeat(24),'b'.repeat(24))});
      Object.values(data.readings)[0].push([3,'3:16','']);
      const errors=[];
      page.on('pageerror',e=>errors.push(e.message));
      await page.context().route('**/*',route=>{
        const file=new URL(route.request().url()).pathname.slice(1);
        requests.push(file);
        if(!file)return route.fulfill({contentType:'text/html',body:'<!doctype html><meta charset="utf-8"><link rel="stylesheet" href="/calendar.css"><dialog data-kind="reader"><div class="dialog-head"></div><div class="dialog-body"><article class="rubrics"><section id="verses">Scripture</section></article></div></dialog>'});
        if(file==='data/patristic-'+lang+'.json')return route.fulfill({json:data});
        if(file==='data/'+data.works[0].asset)return route.fulfill({json:['<script>bad()</script>', 'A '.repeat(4200),'Final paragraph']});
        if(!['calendar.css','scripture-reader.mjs','patristic-reader.mjs'].includes(file))return route.abort();
        return route.fulfill({contentType:file.endsWith('css')?'text/css':'text/javascript',body:readFileSync(new URL('../docs/'+file,import.meta.url))});
      });
      await page.goto('http://calendar.test/');
      await page.evaluate(async lang=>{
        if(lang==='en')window.Worker=undefined;
        const {appendPatristic}=await import('/patristic-reader.mjs');
        const node=document.querySelector('#verses');
        document.querySelector('dialog').showModal();
        const query=lang==='en'?'Jn 3:16 · Jn 3:17':'Ін. 3:16 · Ін. 3:17';
        await appendPatristic(node,query,lang,[{heading:'John'},{heading:'John'}]);
        await appendPatristic(node,query,lang,[{heading:'John'},{heading:'John'}]);
      },lang);
      const panels=page.locator('[data-patristic] > details');
      assert.equal(await panels.count(),3);
      const first=await panels.first().locator('summary').first().innerText();
      assert(first.includes(lang==='en'?'Excerpt 1 of 2':'Уривок 1 із 2'));
      assert(first.includes('John 3:16 · John 3:17'));
      assert((await panels.nth(1).locator('summary').first().innerText()).includes(lang==='en'?'Excerpt 2 of 2':'Уривок 2 із 2'));
      assert.equal(await page.locator('img').count(),0);
      assert.equal(requests.filter(f=>f==='data/patristic-'+lang+'.json').length,1);
      assert(!requests.includes('data/'+data.works[0].asset));
      if(lang==='uk')assert.equal(page.workers().length,1);
      await panels.first().locator('summary').first().click();
      const contents=panels.first().locator('section');
      await contents.locator('button').click();
      assert.equal(await page.locator('script').count(),0);
      await contents.locator('button').click();
      assert((await contents.innerText()).includes('Final paragraph'));
      await panels.first().locator('details summary').click();
      assert((await panels.first().innerText()).includes('Test license'));
      assert.equal(await panels.first().locator('a').count(),3);
      assert(await page.evaluate(()=>{const b=document.querySelector('.dialog-body');return b.scrollWidth<=b.clientWidth+1}));
      await contents.locator('button').click();
      assert.equal(await panels.first().getAttribute('open'),null);
      await panels.last().locator('summary').first().click();
      await panels.last().locator('section p').waitFor();
      assert.equal(await panels.last().locator('a').count(),0);
      assert.equal(requests.filter(f=>f==='data/'+data.works[0].asset).length,1);
      assert.deepEqual(errors,[]);
      await page.close();
    }
    console.log('Patristic reader passed Chromium smoke checks with a module worker and async fallback (UK, EN)');
  }finally{await browser.close()}
}
