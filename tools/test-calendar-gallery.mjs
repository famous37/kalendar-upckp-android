import assert from 'node:assert/strict';
import {galleryEntries,filterGallery,collection,artistEn,titleEn} from '../docs/gallery.mjs';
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
