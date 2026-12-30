import assert from 'node:assert/strict';
import {galleryEntries,filterGallery,collection,artistEn,titleEn,century} from '../docs/gallery.mjs';
const works=[
  {id:'a',title:'Миколай',title_en:'Nicholas',artist:'Іван'},
  {id:'b',title:'Ікона святого Миколая',title_en:'Icon of St Nicholas',artist:'Невідомий'},
  {id:'c',title:'Миколай Чудотворець',title_en:'Nicholas the Wonderworker',artist:'Автор невідомий'},
  {id:'d',title:'Пророк Ілля',title_en:'Prophet Elijah',artist:'Миколай',artist_en:'Nicholas'},
  {id:'pascha',title:'Воскресіння Христове',artist:'Автор невідомий'},
  {id:'g',title:'Ікона Божої Матері',title_en:'Icon of the Theotokos',artist_en:'Menologion of Basil II · Vatican Library'},
  {id:'h',title:'Преподобний Даміян',title_en:'Venerable Damian',artist_en:'Kyiv Caves Patericon'},
  {id:'i',title:'Пам’ять мучеників',title_en:'Martyrs',source:'https://commons.wikimedia.org/wiki/File:Menaion_icon_(17_c.%2C_TsAK)_-_April.jpg'},
  {id:'../missing',title:'Bogus'}
];
const en=galleryEntries([...works,works[0]],true);
assert.equal(en.length,8);
assert.deepEqual(filterGallery(en,'Nicholas').map(r=>r.w.id),['a','c','b','d']);
assert.equal(filterGallery(en,"пам'ять")[0].w.id,'i');
assert.equal(filterGallery(en,'Миколай Іван')[0].w.id,'a');
assert.match(filterGallery(en,'Воскресіння')[0].title,/Resurrection of Christ/);
assert.deepEqual([1,2,3].map(n=>filterGallery(en,'',n)[0].w.id),['i','g','h']);
assert.equal(collection({title:'Kyiv Caves'}),4);
assert.deepEqual(filterGallery(en,'Missing title'),[]);
assert.equal(filterGallery(galleryEntries(works,false),'Vatican')[0].title,'Ікона Божої Матері');
console.log('Bilingual icon titles, sources, grouping, relevance and ID validation passed');

assert.equal(titleEn(works[4]),'Resurrection of Christ · Descent into Hades');
assert.equal(artistEn(works[4]),'Unknown artist');
assert.equal(artistEn({artist:'Монастир Хора · фото'}),'Chora Monastery · photo');

for(const [artist_en,expected] of [
 ['First quarter of the 17th century · Museum',17],['14th-century icon',14],
 ['Menologion of Basil II, c. 985, Vatican Library',10],['Menologion of Basil II, 11th century',11],
 ['Before the 20th century',-1],['Late 15th–early 16th century',-1],['12th–13th century',-1],
 ['Central panel 18th century, borders 19th century',-1],['1554 · 19th-century overpainting',-1],
 ['Photograph · 2016',-1],['Icon painter (d. 1903)',-1],['Unknown artist',-1]
])assert.equal(century({id:'a',artist_en}),expected,artist_en);
assert.equal(century({id:'nino',artist_en:'Mikhail Sabinin · 1882'}),19);
assert.equal(century({id:'nino',artist_en:'Unknown artist'}),-1);
const rows=galleryEntries([{...works[0],artist_en:'Icon · 14th century'},...works.slice(1)],true);
assert.deepEqual(filterGallery(rows,'Nicholas',4,14).map(r=>r.w.id),['a']);
assert.deepEqual(filterGallery(rows,'Nicholas',3,14),[]);
assert.equal(filterGallery(rows,'',0,-1).length,7);
console.log('Century evidence, uncertain dates and combined filters passed');

if(process.argv.includes('--browser')){
 const {createRequire}=await import('node:module');
 const {readFileSync}=await import('node:fs');
 const {chromium}=createRequire(import.meta.url)('playwright');
 const art=process.env.ART_DIR||new URL('../docs/data/art/',import.meta.url).pathname;
 const credits=JSON.parse(readFileSync(art+'/credits.json'));
 const browser=await chromium.launch({executablePath:process.env.CHROMIUM_PATH});
 try{
  for(const [lang,width] of [['uk',320],['en',390],['uk',1250]]){
   const page=await browser.newPage({viewport:{width,height:720}});
   page.setDefaultTimeout(4500);
   const errors=[];
   page.on('pageerror',e=>errors.push(e.message));
   await page.route('**/*',route=>{
     const file=new URL(route.request().url()).pathname.slice(1);
     if(!file)return route.fulfill({contentType:'text/html',body:'<!doctype html><meta charset="utf-8"><link rel="stylesheet" href="/calendar.css"><link rel="stylesheet" href="/gallery.css"><dialog id="dialog" data-kind="gallery"></dialog>'});
     if(/^data\/art\/[a-z0-9_]+\.webp$/.test(file))return route.fulfill({contentType:'image/webp',body:readFileSync(art+'/'+file.slice(9))});
     if(!['gallery.css','gallery.mjs','calendar.css'].includes(file))return route.abort();
     return route.fulfill({contentType:file.endsWith('.mjs')?'text/javascript':'text/css',body:readFileSync(new URL('../docs/'+file,import.meta.url))});
   });
   await page.goto('http://local.test/');
   await page.evaluate(async ([lang,credits])=>{
     const {showGallery}=await import('/gallery.mjs');
     const d=document.querySelector('dialog');
     showGallery({credits,state:{lang,j:1},tr:(uk,en)=>lang==='en'?en:uk,esc:s=>s.replaceAll('&','&amp;').replaceAll('<','&lt;').replaceAll('"','&quot;'),
       open:(title,body)=>{d.innerHTML='<div class="dialog-head"><h2>'+title+'</h2></div><div class="dialog-body">'+body+'</div>';d.showModal()},
       openArtwork:w=>window.zoomed=w.id,rec:()=>({})});
   },[lang,credits]);
   const period=page.locator('[data-period]');
   await period.selectOption('17');
   await page.locator('[data-collection]').selectOption('1');
   const picks=page.locator('[data-pick]');
   await picks.first().check();
   assert(await page.locator('[data-compare]').isDisabled());
   await page.locator('[data-step="1"]').click();
   await picks.first().check();
   assert(await picks.nth(1).isDisabled());
   await page.locator('[data-compare]').click();
   assert.equal(await page.locator('.gallery-provenance article').count(),2);
   assert.equal(await page.locator('.gallery-provenance a[href^="https://commons.wikimedia.org/"]').count(),2);
   await page.waitForFunction(()=>[...document.querySelectorAll('.gallery-pair img')].every(img=>img.naturalWidth>0));
   await page.locator('[data-zoom="0"]').click();
   assert(await page.evaluate(()=>window.zoomed?.length>0));
   assert(await page.evaluate(()=>{const b=document.querySelector('.dialog-body');return b.scrollWidth<=b.clientWidth+1}));
   await page.locator('.gallery-comparison > .text-button').click();
   await page.locator('[data-compare]').click();
   await page.locator('[data-remove-icon="0"]').click();
   assert(await page.locator('[data-compare]').isDisabled());
   assert.equal(await page.locator('[data-pick]:checked').count(),1);
   await page.locator('[data-reset]').click();
   assert.equal(await page.locator('[data-pick]:checked').count(),0);
   assert.deepEqual(errors,[]);
   await page.close();
   console.log('Gallery comparison passed',lang,width);
  }
 }finally{await browser.close()}
}
