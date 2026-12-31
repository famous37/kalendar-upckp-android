import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import {resolve} from 'node:path';
import {showPsalter,psalmOnlineUrl} from '../docs/psalter.mjs';

// Optional second argument points at data from an unpacked test build.
const directory=process.argv[2];
const originalFetch=globalThis.fetch,originalDocument=globalThis.document;
const esc=value=>String(value).replaceAll('&','&amp;').replaceAll('<','&lt;').replaceAll('>','&gt;');
try{
  for(const lang of ['uk','en']){
    const tr=(uk,en)=>lang==='en'?en:uk;
    const url=n=>'https://famous37.github.io/bibliia-upckp-android/#read/27/'+n+'?lang='+lang;
    for(let n=1;n<=150;n++)assert.equal(psalmOnlineUrl(n,lang),url(n));
    for(const invalid of [null,undefined,'118',NaN,Infinity,1.5,-1,0,151,Number.MAX_SAFE_INTEGER])
      assert.equal(psalmOnlineUrl(invalid,lang),'');
    const groups=Array.from({length:20},(_,i)=>[[i+1,[
      [0,'Heading <b>'],[1,'First'],['13a','Extra'],[-1,'Note <script>'],['-1','Second note'],['0','Heading 2']
    ]]]);
    const root={isConnected:true};
    globalThis.document={querySelector:selector=>selector==='#kathismas'?root:null};
    let pack=groups;
    globalThis.fetch=async url=>{
      assert.equal(url,'./data/psalter-'+lang+'.json');
      return {ok:true,json:async()=>pack};
    };
    let panel,html;
    const open=(_title,body,name)=>{panel=name;html=body};
    const render=style=>showPsalter(1,{
      state:{lang},open,esc,tr,dayHeader:()=>'',styleIndex:()=>style,
      psalterNotes:()=>JSON.stringify(style===2?[]:['Schedule <test>'])
    });
    const select=i=>root.onclick({target:{closest:()=>({dataset:{kathisma:String(i)}})}});
    for(const style of [0,1,2]){
      await render(style);
      assert.equal(panel,'psalter');
      assert.equal(html.includes(tr('григоріанського','Gregorian')),style===2);
      assert.equal(html.includes('Schedule &lt;test&gt;'),style!==2);
      assert(html.includes('data-psalter-online="index" href="'+url(1)+'" target="_blank" rel="noopener noreferrer"'));
      assert(html.includes(tr('Відкрити Псалтир онлайн · Псалом 1','Open Psalter online · Psalm 1')));
      assert.equal((root.innerHTML.match(/data-kathisma=/g)||[]).length,20);
      select(0);
      assert.equal(panel,'kathisma');
      assert(html.includes('data-psalter-online="chapter" href="'+url(1)+'" target="_blank" rel="noopener noreferrer"'));
      assert(html.includes(tr('Відкрити псалом у Біблії онлайн · Псалом 1','Open psalm in the Bible online · Psalm 1')));
      assert(html.includes('<em>Heading &lt;b&gt;</em>'));
      assert(html.includes('<em>Heading 2</em>'));
      assert(html.includes('>13a</span>'));
      assert(html.includes('>1</span>'));
      assert(!html.includes('>-1</span>')&&!html.includes('>0</span>'));
      assert.equal(html.split('<strong>'+tr('Примітка','Note')+'</strong>').length-1,2);
      assert(!html.includes('<script>'));
    }
    if(directory){
      pack=JSON.parse(readFileSync(resolve(directory,'psalter-'+lang+'.json'),'utf8'));
      await render(2);
      const rendered=pack.map((group,i)=>{select(i);return html}).join('');
      assert.equal(rendered.split('<h3>').length-1,150);
      assert.deepEqual([...rendered.matchAll(/data-psalter-online="chapter" href="([^"]+)"/g)].map(m=>m[1]),
        Array.from({length:150},(_,i)=>url(i+1)));
      assert.equal(rendered.split('target="_blank" rel="noopener noreferrer"').length-1,150);
      const rows=pack.flatMap(group=>group.flatMap(([,parts])=>parts));
      assert.equal(rendered.split('<em>').length-1,rows.filter(([v])=>String(v)==='0').length);
      assert.equal(rendered.split('<strong>'+tr('Примітка','Note')+'</strong>').length-1,rows.filter(([v])=>String(v)==='-1').length);
      assert(!rendered.includes('>-1</span>')&&!rendered.includes('>0</span>'));
      if(lang==='en')assert(rendered.includes('>13a</span>'));
    }
    // Even a missing/unavailable local pack must not remove the optional
    // online entry point or the unchanged scheduled reference text.
    globalThis.fetch=async()=>{throw Error('missing pack')};
    await render(0);
    assert.equal(panel,'psalter');
    assert(html.includes('Schedule &lt;test&gt;'));
    assert(html.includes('data-psalter-online="index" href="'+url(1)+'"'));
    assert(root.textContent.includes(tr('Псалтир недоступний.','Psalter unavailable.')));
  }
}finally{
  globalThis.fetch=originalFetch;
  if(originalDocument===undefined)delete globalThis.document;
  else globalThis.document=originalDocument;
}
console.log('Psalter headings, notes, alphanumeric labels, calendar schedules and online deep links passed (UK, EN)');
