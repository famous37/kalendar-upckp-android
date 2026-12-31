import assert from 'node:assert/strict';
import {lifeHeading,lifeShareText} from '../docs/life-copy.mjs';
assert.equal(lifeHeading('Святитель Василій Великий','бл. 329–379'),'Святитель Василій Великий · бл. 329–379');
assert.equal(lifeHeading('St Basil the Great','c. 329–379'),'St Basil the Great · c. 329–379');
assert.equal(lifeHeading('Saint',''),'Saint');
assert.equal(lifeHeading('Saint','Lifetime unknown'),'Saint · Lifetime unknown');
assert.equal(lifeHeading('Saint · 4th century','4th century'),'Saint · 4th century');
for(const [lang,title,period,paragraphs] of [
 ['uk','Святитель Василій Великий','бл. 329–379',['Перший виклад.','Останній абзац.']],
 ['en','St Basil the Great','c. 329–379',['First paragraph.','Last paragraph.']]
]){
 const lines=[title,...paragraphs];
 assert.equal(lifeShareText(lines,period),[title+' · '+period,...paragraphs].join('\n\n'));
 assert.equal(lines.length,3); // don't mutate offline article
}
const long='а'.repeat(62732);
assert.equal(lifeShareText(['Saint',long,'Last word'],'4th century'),
 'Saint · 4th century\n\n'+long+'\n\nLast word');
console.log('Life share: bilingual exact title/chronology, every paragraph and long payload passed');
