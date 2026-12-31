import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import {readingKeys, resolveReading, hasReading, chapterContext} from '../docs/scripture-reader.mjs';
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
const contextPack={$chapters:{
  'Jn1:1':[60,'John',[1],[],false],
  'Jn1:2':[60,'John',[1],[],false],
  'Acts8:26-39':[87,'Acts',[8],['8:37'],false,[[[36,'one'],[38,'two']]]],
  'Rom14:19-23,16:25-27':[73,'Romans',[14,16],['16:25–27'],true],
  'Lk1:1':['../../', 'Luke',[1],[],false]
}};
assert.equal(chapterContext('Jn 1:1, Jn 1:2',contextPack,'en').links.length,1);
assert.equal(chapterContext('Lk 1:1',contextPack,'en').links.length,0);
assert.equal(chapterContext('Jn 1:1',{},'en').links.length,0);
assert.equal(chapterContext('Rom 14:19–23, 16:25–27',contextPack,'en').issues.length,2);
const missing=chapterContext('Acts 8:26–39',contextPack,'en');
assert(missing.issues[0].includes('8:37'));
assert.deepEqual(missing.links[0].rows.map(([v])=>v),[36,38]);
assert.equal(missing.links[0].href,'https://famous37.github.io/bibliia-upckp-android/#read/87/8?lang=en');
assert.deepEqual(resolveReading('Acts 8:26–39',contextPack),[]);
if(process.argv[2]){
  for(const lang of ['uk','en']){
    const pack=JSON.parse(readFileSync(process.argv[2]+'/readings-'+lang+'.json'));
    assert.ok(Object.keys(pack).length>750);
    const contexts=pack.$chapters;
    const roman=lang==='en'?'Rom':'Рим';
    const gaps={[roman+'14:19-23,16:25-27']:['16:25–27']};
    // Published Finnish 2027 readings: exact citations from the official
    // calendar/printed guide (audit/finnish-readings-2027.json), with
    // genuine missing verse labels in the pinned English Bible edition.
    // These five have complete offline chapter context, but neither a
    // verified edition parallel nor a comparison excerpt. Never fabricate one.
    const finnishContextOnly={
      '1Kgs7:51,8:1,3-7,9-11':{book:11,chapters:[7,8],absent:['7:51'],rowCounts:[50,65]},
      'Dan3:46-88':{book:40,chapters:[3],absent:['3:67–70'],rowCounts:[95]},
      'Lk17:1-24:3':{book:59,chapters:[17,18,19,20,21,22,23,24],absent:['17:36'],rowCounts:[36,43,48,47,38,71,56,53]},
      'Lk17:26-37,18:8':{book:59,chapters:[17,18],absent:['17:36'],rowCounts:[36,43]},
      'Prov10:31-32,11:1-12':{book:28,chapters:[10,11],absent:['11:4'],rowCounts:[33,30]}
    };
    if(lang==='en')Object.assign(gaps,{
      'Joel3:12-21':['3:12–21'],'Prov1:1-20':['1:16'],'Prov3:34-4:22':['4:7'],'Prov8:32-9:11':['8:33'],
      'Prov10:31-11:12':['11:4'],'Prov12:23-13:9':['13:6'],'Prov15:20-16:9':['15:31','16:1','16:3–4','16:6'],
      'Prov21:3-21':['21:5'],'Prov23:15-24:5':['23:23'],'Ezek1:1-20':['1:14'],
      'Acts8:26-39':['8:37'],'Acts15:5-34':['15:34'],'Lk17:26-37':['17:36']
    },Object.fromEntries(Object.entries(finnishContextOnly).map(([key,value])=>[key,value.absent])));
    assert.deepEqual(Object.keys(contexts).filter(k=>!pack[k]).sort(),Object.keys(gaps).sort());
    for(const [key,[book,title,chapters,absent,note,rows]] of Object.entries(contexts)){
      const reference=key.replace(/^(\d*[^0-9]+)/u,'$1 ');
      const {links,issues,parallels,comparisons}=chapterContext(reference,pack,lang);
      assert.equal(links.length,chapters.length,key);
      assert.equal(links[0].href,'https://famous37.github.io/bibliia-upckp-android/#read/'+book+'/'+chapters[0]+'?lang='+lang);
      if(!pack[key]){
        assert.deepEqual(absent,gaps[key],key);
        assert.equal(note,book===73);
        const finnish=lang==='en'&&Object.hasOwn(finnishContextOnly,key)?finnishContextOnly[key]:null;
        if(finnish){
          assert.equal(book,finnish.book,key);
          assert.deepEqual(chapters,finnish.chapters,key);
          assert.deepEqual(rows.map(chapter=>chapter.length),finnish.rowCounts,key);
          assert.deepEqual(links.map(link=>link.rows.length),finnish.rowCounts,key);
          assert.equal(parallels.length,0,key);
          assert.equal(comparisons.length,0,key);
          assert(absent.every(gap=>issues[0].includes(gap)),key);
        }else{
          assert.equal(parallels.length,book===73||book===46?1:0,key);
          assert.equal(comparisons.length,book===73||book===46?0:1,key);
        }
        if(comparisons.length){
          const verses=comparisons[0].verses;
          assert.equal(verses[0][0],key.match(/\d+:\d+/)[0]);
          assert.equal(verses.at(-1)[0],chapters.at(-1)+':'+key.match(/\d+$/)[0]);
          assert.equal(chapterContext(reference,pack,'uk').comparisons.length,0);
        }
        if(parallels.length){
          assert.equal(parallels[0].verses.at(-1)[0],book===73?'14:26':'4:21');
          assert.equal(parallels[0].verses[0][0],book===73?'14:19':'4:12');
        }
        assert.equal(issues.length,note?2:1);
        assert.equal(links.length,rows.length);
        assert(links.every(link=>link.rows?.length));
        assert.deepEqual(resolveReading(reference,pack),[]);
      }else{
        assert.equal(issues.length,0);
        assert.equal(links[0].label,pack[key][0]+' '+chapters[0]);
      }
    }
    const john=resolveReading(lang==='en'?'Jn 1:1–17':'Ін. 1:1–17',pack);
    assert.ok(john[0].verses[0][1].length>10);
    assert.equal(john[0].verses.at(-1)[0],'1:17');
    const acts=resolveReading(lang==='en'?'Acts 1:12–17, 21–26':'Діян. 1:12–17, 21–26',pack);
    assert.deepEqual(acts[0].verses.map(v=>v[0]),[12,13,14,15,16,17,21,22,23,24,25,26].map(v=>'1:'+v));
  }
}
console.log('Scripture reference parsing and all-or-nothing composite readings passed');
