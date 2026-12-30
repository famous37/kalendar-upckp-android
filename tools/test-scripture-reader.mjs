import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import {readingKeys, resolveReading, hasReading} from '../docs/scripture-reader.mjs';
assert.deepEqual(readingKeys('Апостол: 1 Кор. 5:6–8, Гал. 3:13–14'),['1Кор5:6-8','Гал3:13-14']);
assert.deepEqual(readingKeys('1 Cor 5:6–8, Gal 3:13–14'),['1Cor5:6-8','Gal3:13-14']);
assert.deepEqual(readingKeys('Євангеліє свята: Лк. 1:39–49, 56'),['Лк1:39-49,56']);
assert.deepEqual(readingKeys('Єр. 11:18–23; 12:1–11,14–15'),['Єр11:18-23;12:1-11,14-15']);
assert.deepEqual(readingKeys('2. Jonah 1–4'),['Jonah1-4']);
assert.deepEqual(readingKeys('Gospel: Mt 26:1–20, Jn 13:3–17, Mt 26:21–39, Lk 22:43–45, Mt 26:40–27:2'),
  ['Mt26:1-20','Jn13:3-17','Mt26:21-39','Lk22:43-45','Mt26:40-27:2']);
assert.equal(hasReading('Tone 3 · 7th Sunday'),false);
assert.deepEqual(resolveReading('Mt 1:1; Jn 1:1',{'Mt1:1':['Matthew',[['1:1','x']]]}),[]);
assert.deepEqual(resolveReading('Jn 1:1',{'Jn1:1':['John',[['1:1','x']]]}),[{heading:'John',verses:[['1:1','x']]}]);
if(process.argv[2]){
  for(const lang of ['uk','en']){
    const pack=JSON.parse(readFileSync(process.argv[2]+'/readings-'+lang+'.json'));
    assert.ok(Object.keys(pack).length>750);
    const john=resolveReading(lang==='en'?'Jn 1:1–17':'Ін. 1:1–17',pack);
    assert.ok(john[0].verses[0][1].length>10);
    assert.equal(john[0].verses.at(-1)[0],'1:17');
    const acts=resolveReading(lang==='en'?'Acts 1:12–17, 21–26':'Діян. 1:12–17, 21–26',pack);
    assert.deepEqual(acts[0].verses.map(v=>v[0]),[12,13,14,15,16,17,21,22,23,24,25,26].map(v=>'1:'+v));
  }
}
console.log('Scripture reference parsing and all-or-nothing composite readings passed');
