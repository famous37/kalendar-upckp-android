import assert from 'node:assert/strict';
import {createRequire} from 'node:module';
import fs from 'node:fs';
import {drawCard,cardSizes,cardCredit,cardMessage,cardTroparia} from '../docs/share-card.mjs';

const sample={artist:'А',artist_en:'B',license:'CC BY-SA 4.0',licenseUrl:'https://creativecommons.org/licenses/by-sa/4.0/',
  source:'https://example.org/art',changes:'Джерело',changes_en:'Source'};
for(const en of [true,false]){
 const credit=cardCredit(sample,en);
 for(const s of [sample.source,sample.licenseUrl,sample.license,en?'Source':'Джерело'])assert(credit.includes(s));
}
for(const en of [true,false]){
 const marker=en?'Troparion · tone 4':'Тропар · глас 4';
 const hymn=(en?'Complete hymn ':'Повний тропар ').repeat(36).trim();
 const hymns=cardTroparia([{rows:['Kontakion · tone 3','other',marker,hymn,marker,hymn,marker]}],en);
 assert.deepEqual(hymns,[{title:hymn,caption:marker}]);
 assert.deepEqual(cardTroparia([],en),[]);
 assert.deepEqual(cardTroparia([{rows:['Troparion · tone 9','invalid','Тропар · глас 11','invalid']}],en),[]);
 const input={quote:'Q'.repeat(240),source:'S'.repeat(90),name:'N'.repeat(40)};
 assert.deepEqual(cardMessage(0,en,input,hymns),{});
 assert(cardMessage(1,en,input).title.includes(input.quote));
 assert(cardMessage(1,en,input).caption.includes(input.source));
 assert(cardMessage(1,en,{...input,source:'   '}).error);
 assert(cardMessage(1,en,{...input,quote:'  '}).error);
 assert(cardMessage(1,en,{...input,quote:input.quote+'!'}).error);
 assert(cardMessage(1,en,{...input,source:input.source+'!'}).error);
 assert(cardMessage(2,en,input).title.includes(input.name));
 assert(cardMessage(2,en,{name:''}).error);
 assert(cardMessage(2,en,{name:input.name+'!'}).error);
 assert(cardMessage(3,en,input).error);
 assert.deepEqual(cardMessage(3,en,input,hymns),hymns[0]);
}
for(const [i,[w,h]] of cardSizes.entries()){
 for(const preview of [true,false])for(const ratio of [.33,1,2.5]){
  const W=w*1080/Math.min(w,h),H=h*1080/Math.min(w,h);
  let drawn=false;
  const context=new Proxy({
   createLinearGradient:()=>({addColorStop(){}}),
   measureText:s=>({width:parseInt(context.font)*.6*s.length}),
   fillText:(s,x,y)=>{
     assert(y>=0&&y<=H);
     assert(x>=context.measureText(s).width/2&&x+context.measureText(s).width/2<=W);
   },
   drawImage:(img,x,y,a,b,...extra)=>{
     assert.equal(extra.length,0);
     assert(x>=0&&y>=0&&x+a<=W&&y+b<=H);
     assert(Math.abs(a/b-ratio)<.0001);
     drawn=true;
   }
  },{get:(obj,k)=>obj[k]??(()=>{})});
  const canvas={getContext:()=>context};
  drawCard(canvas,{brand:'ЦЕРКОВНИЙ КАЛЕНДАР',date:'Tuesday · 31 December 2026',church:'Julian · 18 December 2026',
   title:'Різдво Господа Бога і Спаса нашого Ісуса Христа',credit:cardCredit(sample,true)},
   {naturalWidth:ratio*1000,naturalHeight:1000},i,preview);
  assert(drawn);
  if(!preview)assert.deepEqual([canvas.width,canvas.height],[w,h]);
 }
}
console.log('Card dimensions, image fitting and attribution checks passed');
if(process.argv.includes('--browser')){
 const {chromium}=createRequire(import.meta.url)('playwright');
 const browser=await chromium.launch({executablePath:process.env.CHROMIUM_PATH}); 
 try{
 for(const lang of ['uk','en']){
 const page=await browser.newPage({viewport:{width:lang==='uk'?320:1280,height:800}});
 page.on('pageerror',e=>{throw e});
 page.setDefaultTimeout(6000);
 await page.route('**/*',route=>{
 let file=new URL(route.request().url()).pathname.slice(1);
 if(!file)return route.fulfill({contentType:'text/html',body:'<!doctype html><meta charset="utf-8"><link rel="stylesheet" href="/calendar.css"><link rel="stylesheet" href="/share-card.css"><dialog id="dialog"></dialog>'});
 if(file==='data/fonts/NotoSerif-Regular.ttf'&&fs.existsSync(new URL('../docs/'+file,import.meta.url)))
   return route.fulfill({contentType:'font/ttf',body:fs.readFileSync(new URL('../docs/'+file,import.meta.url))});
 if(file==='data/art/example.webp')return route.fulfill({contentType:'image/svg+xml',body:'<svg xmlns="http://www.w3.org/2000/svg" width="200" height="400"><rect width="200" height="400" fill="#a59478"/></svg>'});
 if(!['calendar.css','share-card.css','calendar-core.mjs','share-card.mjs','gallery.mjs'].includes(file))return route.abort();
 return route.fulfill({contentType:file.endsWith('css')?'text/css':'text/javascript',body:fs.readFileSync(new URL('../docs/'+file,import.meta.url))});
 });
 await page.goto('http://example.test');
 await page.evaluate(async lang=>{
 const {showCard}=await import('/share-card.mjs');
 const d=document.querySelector('dialog');
 const tr=(uk,en)=>lang==='uk'?uk:en;
 const state=window.state={j:2461763,lang,icons:true,style:'julian',personal:[{name:'PrivateUserName'}]};
 const fill=CanvasRenderingContext2D.prototype.fillText;
 const log=window.cardLog=[];
 CanvasRenderingContext2D.prototype.fillText=function(text,x,y){
    const measured=this.measureText(text),transform=this.getTransform();
    const left=(x-measured.actualBoundingBoxLeft)*transform.a;
    const right=(x+measured.actualBoundingBoxRight)*transform.a;
    const top=(y-measured.actualBoundingBoxAscent)*transform.d;
    const bottom=(y+measured.actualBoundingBoxDescent)*transform.d;
    if(left<0||right>this.canvas.width||top<0||bottom>this.canvas.height)
      throw new Error('Clipped line '+text);
    if(log.length&&this.canvas!==document.querySelector('.share-card canvas')&&top<(this.previousBottom||0)-1)
      throw new Error('Overlapping text '+text);
    this.previousBottom=bottom;
    log.push(text);
    fill.apply(this,arguments);
 };
 const serviceTexts=()=>JSON.stringify([{rows:[tr('Тропар · глас 1','Troparion · tone 1'),tr('Повний тропар ','Complete hymn ').repeat(36).trim()]}]);
 const credits=[{id:'example',artist:'Автор невідомий',license:'Public domain'}];
 showCard({state,tr,open:(title,html,panel)=>{d.dataset.panel=panel;d.innerHTML='<div class="dialog-head"><h2>'+title+'</h2></div><div class="dialog-body">'+html+'</div>';d.showModal()},
 esc:s=>s,credits,serviceTexts,styleIndex:()=>0,rec:j=>({j,art:'example',civil:[2027,1,7],old:[2026,12,25]}),exactTitles:()=>[tr('Різдво Господа Бога і Спаса нашого Ісуса Христа','Nativity of our Lord and Saviour Jesus Christ')],styleLabel:()=>tr('Юліянський','Julian'),fd:d=>d[1]===1?tr('7 січня 2027','7 January 2027'):tr('25 грудня 2026','25 December 2026'),weekday:j=>tr('Четвер','Thursday')});
 },lang);
 const mode=page.locator('select[data-mode]');
 const save=page.locator('.share-card button');
 await page.locator('.share-card button:enabled').waitFor();
 assert.equal(await page.locator('[data-name]').inputValue(),'');
 for(const selected of ['0','1','2','3']){
 await mode.selectOption(selected);
 if(selected==='1'){
   await page.locator('[data-quote]').fill('Q'.repeat(240));
   assert(await save.isDisabled());
   await page.locator('[data-source]').fill('S'.repeat(90));
 }
 if(selected==='2'){
   assert(await save.isDisabled());
   await page.locator('[data-name]').fill('N'.repeat(40));
 }
 for(let i=0;i<4;i++){
 await page.locator('select[data-size]').selectOption(String(i));
 await page.locator('.share-card button:enabled').waitFor();
 assert(await page.evaluate(()=>{const b=document.querySelector('.dialog-body');return b.scrollWidth<=b.clientWidth+1}));
 await page.evaluate(()=>{window.cardLog.length=0});
 const download=page.waitForEvent('download');
 await page.locator('.share-card button').click();
 const file=await download;
 const png=fs.readFileSync(await file.path());
 assert.deepStrictEqual([png.readUInt32BE(16),png.readUInt32BE(20)],[[1080,1080],[1080,1350],[1080,1920],[3840,2160]][i]);
 const text=await page.evaluate(()=>window.cardLog.join(''));
 assert(!text.includes('PrivateUserName'));
 assert(!file.suggestedFilename().includes('NNN'));
 assert.equal(text.includes('Q'.repeat(240)),selected==='1');
 assert.equal(text.includes('S'.repeat(90)),selected==='1');
 assert.equal(text.includes('N'.repeat(40)),selected==='2');
 if(selected==='3'){
   const marker=lang==='uk'?'Повний':'Complete';
   assert.equal(text.split(marker).length-1,36);
 }
 }
 console.log(lang,'mode',selected,'all four PNG sizes passed');
 }
 await page.locator('input[type=checkbox]').uncheck();
 await page.locator('.share-card button:enabled').waitFor();
 await page.close();
 }
 }finally{await browser.close()}

}

