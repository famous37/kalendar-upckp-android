import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';

// Reopen a fresh installation offline before traversing every selection.
export async function auditOctoechos(browser,base,lang,width){
 const pack=JSON.parse(readFileSync(new URL('../../docs/data/octoechos-'+lang+'.json',import.meta.url),'utf8'));
 const context=await browser.newContext({locale:lang==='uk'?'uk-UA':'en-GB',viewport:{width,height:800},reducedMotion:'reduce'});
 const page=await context.newPage(),errors=[],external=[];
 page.on('pageerror',e=>errors.push(e.message));
 page.on('request',r=>{if(/^https?:/.test(r.url())&&!r.url().startsWith(base))external.push(r.url())});
 page.setDefaultTimeout(15000);
 await page.goto(base+'#date=2027-05-02&style=julian');
 await page.waitForFunction(()=>navigator.serviceWorker.controller!==null);
 await context.setOffline(true);
 await page.reload();
 await page.locator('[data-action^="service:"]').first().click();
 await page.locator('[data-action^="octoechos:"]').click();
 await page.locator('#octoechosTone').waitFor();
 assert.equal(await page.locator('html').getAttribute('lang'),lang);
 const result=await page.evaluate(async books=>{
   const q=s=>document.querySelector(s),all=s=>Array.from(document.querySelectorAll(s));
   const set=(s,v)=>{q(s).value=String(v);q(s).dispatchEvent(new Event('change',{bubbles:true}));};
   const check=(ok,msg)=>{if(!ok)throw Error(msg)};
   const strip=text=>text.replaceAll('\u00ad','');
   let count=0,sections=0,positions=0,comparisons=0;
   for(let t=1;t<=8;t++){
     set('#octoechosTone',t);
     const references=q('[data-editions]');
     references.open=true;
     const links=all('[data-edition-links] a');
     check(links.length===16&&links.every(a=>a.getBoundingClientRect().height>=47), 'edition links '+t);
     check(links.filter(a=>a.href.includes('/hlas-'+t+'-')).length===8,'Ukrainian index '+t);
     check(links.filter(a=>a.href.endsWith('.pdf')).length===8,'English index '+t);
     check(links[0].href.includes('st-sergius.org')===(document.documentElement.lang==='en'),'language order');
     references.open=false;
     const group=books.filter(b=>b.tone===t),days=[...new Set(group.map(b=>b.day))].sort();
     check(!!q('#octoechosDay').getClientRects().length===(days.length>1),'day visibility '+t);
     if(days.length>1){
       check(all('#octoechosDay option').map(x=>x.value).join()===[0,...days].join(),'day choices '+t);
       for(const d of days){
         set('#octoechosDay',d);
         const choices=group.filter(b=>b.day===d);
         check(all('[data-canon]').length===choices.length,'days '+d);
         check(!!q('[data-paired]')===!!choices[0].paired,'pair button '+d);
         if(choices[0].paired){
           const pair=q('[data-paired]');
           check(pair.scrollWidth<=pair.clientWidth+1,'paired width '+d);
           check(!!pair.querySelector('small')===(d===7),'Saturday condition '+d);
           if(d===7)check(pair.querySelector('small').textContent===choices[1].condition,'condition '+t);
           pair.click();
           const parts=all('#octoechosText details');
           check(parts.length===8,'paired odes');
           const pdfLinks=all('#octoechosText a[href$=".pdf"]');
           check(pdfLinks.length===1&&pdfLinks[0].href.endsWith('/'+t+'-'+d+'.pdf'),'paired PDF');
           for(const [i,part] of parts.entries()){
             part.open=true;
             const actual=Array.from(part.querySelectorAll('h4'),h=>h.nextElementSibling.textContent);
             const expected=choices.slice(0,2).flatMap(b=>b.groups[i][1].map(v=>v[1]));
             check(JSON.stringify(actual)===JSON.stringify(expected),'paired stanzas '+d+'/'+i);
             const expectedCue=i>=6?choices[0].paired[i-5]:'';
             if(expectedCue)check(part.lastElementChild.textContent===expectedCue,'paired cue');
             else check(part.lastElementChild.textContent===expected.at(-1),'unexpected paired cue');
           }
           q('#dialog').dispatchEvent(new KeyboardEvent('keydown',{key:'Escape',bubbles:true,cancelable:true}));
           check(q('#octoechosDay').value===String(d),'paired return '+d);
         }
       }
     }
     set('#octoechosDay',0);
     for(const [i,b] of group.entries()){
       const key=t+'/'+b.key,button=all('[data-canon]')[i];
       check(strip(button.textContent).includes(b.title),key+' title');
       check(button.scrollWidth<=button.clientWidth+1,key+' width');
       button.click();
       const body=q('#octoechosText');
       check(body&&body.querySelector('h3').textContent.includes(b.evening),key+' context');
       const links=Array.from(body.querySelectorAll('a'),a=>a.getAttribute('href'));
       const pdf='https://st-sergius.org/services/oktiochos/'+t+'-'+b.day+'.pdf';
       const uk=[...(b.ukVespers?[b.ukVespers]:[]),b.ukEdition];
       const expectedLinks=document.documentElement.lang==='en'?[b.source,pdf,...uk]:[b.source,...uk,pdf];
       check(JSON.stringify(links)===JSON.stringify(expectedLinks),key+' sources');
       comparisons+=links.length-1;
       const nodes=all('#octoechosText details');
       if(b.evening){
         check(nodes[5].querySelector('summary + p')?.textContent===b.beforeSessional,key+' before sessional');
         check(nodes.at(-1).lastElementChild.textContent===b.closing,key+' closing');
       }
       check(nodes.length===b.groups.length,key+' groups');
       for(const [j,node] of nodes.entries()){
         const [title,rows]=b.groups[j];
         node.open=true;
         check(node.querySelector('summary').textContent===title,key+' heading');
         const actual=Array.from(node.querySelectorAll('h4'));
         check(actual.length===rows.length,key+' length');
         rows.forEach(([label,text,flag],k)=>{
           const heading=actual[k],p=heading.nextElementSibling;
           check(strip(heading.textContent)===label,key+' label '+j+' '+k);
           check((flag?p.nextElementSibling:p).textContent===text,key+' text '+j+' '+k);
         });
         sections++;positions+=rows.length;
       }
       check(body.scrollWidth<=body.clientWidth+1,key+' overflow');
       count++;
       q('#dialog').dispatchEvent(new KeyboardEvent('keydown',{key:'Escape',bubbles:true,cancelable:true}));
       check(q('#octoechosTone')?.value===String(t),key+' return');
     }
   }
   return {count,sections,positions,comparisons};
 },pack);
 assert.equal(result.count,pack.length);
 assert.deepEqual(errors,[]);assert.deepEqual(external,[]);
 console.log(lang,width,result);
 await context.close();
}
