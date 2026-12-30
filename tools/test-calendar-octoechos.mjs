import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import {validBookList,bookLabel,editionLinks} from '../docs/octoechos.mjs';
const destinations=new Set();
for(let tone=1;tone<=8;tone++){
 const uk=editionLinks(tone,false),en=editionLinks(tone,true);
 assert(uk[0].endsWith('/hlas-'+tone+'-subota/'));
 assert(uk[7].endsWith('/hlas-'+tone+'-subota-2/'));
 assert(en[0].endsWith('/Tone'+tone+'.pdf'));
 for(let i=1;i<=7;i++)assert(en[i].endsWith('/'+tone+'-'+i+'.pdf'));
 for(const url of [...uk,...en])destinations.add(url);
}
assert.equal(destinations.size,128);
for(const bad of [NaN,0,1.5,9,'2'])assert.throws(()=>editionLinks(bad,false),RangeError);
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
 for(const book of pack){
   const path=editionLinks(book.tone,false);
   assert.equal(book.ukEdition,path[book.evening?book.day-1:book.day]);
   assert.equal(book.ukVespers,/^(mon|tues|wednes|thurs|fri|satur)day$/.test(book.key)?path[book.day-1]:undefined);
 }
 // Even a valid HTTPS link to another service is a source error.
 for(const [tone,day,otherTone,otherDay] of [[1,1,2,1],[3,2,3,3],[3,2,1,2]]){
   const changed=structuredClone(pack);
   const book=changed.find(b=>b.tone===tone&&b.day===day&&(day===1||b.ukVespers));
   book.source=pack.find(b=>b.tone===otherTone&&b.day===otherDay).source;
   assert(!validBookList(changed));
 }
 const shifted=structuredClone(pack);
 const weekday=shifted.find(b=>b.ukVespers);
 weekday.ukVespers=weekday.ukEdition;
 assert(!validBookList(shifted));
 delete weekday.ukVespers;
 assert(!validBookList(shifted));
 const mislabelled=structuredClone(pack);
 const memorials=mislabelled.filter(b=>b.key==='departed_saturday');
 assert.notEqual(memorials[0].condition,memorials[1].condition);
 memorials[1].condition=memorials[0].condition;
 assert(!validBookList(mislabelled));
 delete memorials[1].condition;
 assert(!validBookList(mislabelled));
 const absent=structuredClone(pack);
 const pair4=absent.find(b=>b.tone===4&&b.key==='apostles_thursday');
 assert(pair4&&pair4.paired[2]==='');
 pair4.paired[2]=pack.find(b=>b.key==='apostles_thursday'&&b.tone===3).paired[2];
 assert(!validBookList(absent));
 pair4.paired[2]=' ';
 assert(!validBookList(absent));
 pair4.paired[2]='';
 const song=absent.find(b=>b.tone===4&&b.key==='penitential').paired;
 const afterEight=song[1];
 assert(afterEight&&pair4.paired[1]==='');
 for(const invalid of ['', ' ', true, null]){
   song[1]=invalid;
   assert(!validBookList(absent));
 }
 song[1]=afterEight;
 pair4.paired[1]=afterEight;
 assert(!validBookList(absent));
 pair4.paired[1]='';
 absent[0].evening=' ';
 assert(!validBookList(absent));
 absent[0].evening='';
 assert(validBookList(absent));
 const missing=structuredClone(pack);
 delete missing.find(b=>b.paired).paired;
 assert(!validBookList(missing));
 for(const fault of [null,[],['unknown','','bad'],['angels',1,'bad'],['angels','','']]){
   const broken=structuredClone(pack);
   broken.find(b=>b.paired).paired=fault;
   assert(!validBookList(broken));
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
