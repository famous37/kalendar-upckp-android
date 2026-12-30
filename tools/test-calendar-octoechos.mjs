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
 for(const field of ['beforeSessional','closing']){
   const invalid=structuredClone(pack);
   delete invalid.find(b=>b.evening)[field];
   assert(!validBookList(invalid));
   assert(!validBookList([{...pack[0],[field]:'wrong service'},...pack.slice(1)]));
 }
 assert(!validBookList(pack.slice(1)));
 for(const corrupt of [
   b=>b.groups[0][1][0][1]='',b=>b.groups[0][1][0][1]=null,
   b=>b.groups[0][1][0][2]='false',b=>b.groups[0][1].pop(),b=>b.groups.pop(),
   b=>b.ukEdition=null,b=>b.ukEdition='file:///bad',b=>b.ukEdition='https://a@b.org/',
   b=>b.key='unknown',b=>b.tone=2,b=>b.day=5,b=>b.evening='Sunday evening',b=>b.source='https://example.org:123/test',
   b=>b.source='https://test@example.org',b=>b.source='https://'
 ]){
   const book=structuredClone(pack[0]);
   corrupt(book);
   assert(!validBookList([book,...pack.slice(1)]),String(corrupt));
 }
 assert(!validBookList([pack[1],pack[0],...pack.slice(2)]));
 assert(!validBookList([...pack.slice(1),pack[1]]));
 assert(!validBookList([{...pack[0],source:'file:///bad'},...pack.slice(1)]));
}
console.log('Verified both offline Octoechos readers');
