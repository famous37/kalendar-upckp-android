import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import {validBookList,bookLabel} from '../docs/octoechos.mjs';
for(const lang of ['uk','en']){
 const pack=JSON.parse(readFileSync((process.argv[2]||'docs/data')+'/octoechos-'+lang+'.json','utf8'));
 assert(validBookList(pack));
 for(const book of pack){
   const display=bookLabel(book.title);
   assert.equal(display.replaceAll('\u00ad',''),book.title);
   if(lang==='en')assert.equal(display,book.title);
   if(book.key==='cross_resurrection'&&lang==='uk')assert(display.startsWith('Хресто\u00adвоскресний'));
   for(const [,group] of book.groups)for(const [label] of group)
     assert.equal(bookLabel(label).replaceAll('\u00ad',''),label);
 }
 assert(!validBookList(pack.slice(1)));
 const edited=structuredClone(pack);
 edited[0].groups[0][1][0][1]='';
 assert(!validBookList(edited));
 assert(!validBookList([...pack.slice(1),pack[1]]));
 assert(!validBookList([{...pack[0],source:'file:///bad'},...pack.slice(1)]));
}
console.log('Verified both offline Octoechos readers');
