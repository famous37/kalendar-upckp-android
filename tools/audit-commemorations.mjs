// Run against the extracted calendar-web-preview from the same revision.
import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import {resolve} from 'node:path';
import {pathToFileURL} from 'node:url';
const dir=resolve(process.argv[2]||'docs');
const load=name=>import(pathToFileURL(resolve(dir,name+'.mjs')));
const data=name=>readFileSync(resolve(dir,'data',name+'.json'),'utf8');
const {initialize,day,serviceTexts}=await load('android-engine');
const {fixedTarget,saintIndex,eventTarget,dayLifeTarget}=await load('saint-library');
const {personalDates,validPersonalList}=await load('personal');
const {styleDate,gJdn,easter}=await load('calendar-core');
initialize(data('calendar'),data('calendar_en_2027'),data('lectionary_cycle'));
const records=JSON.parse(data('saints-starter')),milestones=JSON.parse(data('church-history'));
const livesByDate=JSON.parse(data('saint-links'));
const events=milestones.concat(records.flatMap(s=>s.history||[]));
const tones={'01-04':[3,2],'01-16':[4,2],'01-17':[4,2],'01-20':[4,8],'01-25':[1,3],
             '02-24':[4,2],'05-09':[4,3],'05-25':[4,6],'06-11':[3,3,4],'07-11':[1,4],
             '07-22':[1,3],'08-09':[3,4],'08-25':[3,2,4],'10-23':[4,4],'11-08':[4,2],
             '12-06':[4,3],'12-12':[1,2],'04-25':[3,2],'04-30':[3,2],'06-19':[1,2],'06-30':[4,2],'10-06':[2,4],
             '10-09':[3,2],'10-18':[5,2],'11-14':[3,8],'11-16':[3,4]};
const years=[2027,2099,2100,2799,2800];
// Independent transfer fixtures, offsets from the fixed commemoration in this sample.
const transfers={'2099/julian/05-25':[-2],'2799/julian/05-25':[-3],'2099/revised/02-24':[-2,4]};
const results={transferDates:0,lives:records.length,dates:records.reduce((n,s)=>n+s.dates.length,0),
  sources:records.reduce((n,s)=>n+s.sources.length,0),portraits:records.filter(s=>s.artId).length,
  events:events.length,years,nameDayCases:0,historyCases:0,hymnCases:0,restrictedCases:0,paschalFixedCases:0};
for(const [index,style] of ['julian','revised','gregorian'].entries())for(const lang of ['uk','en']){
  const en=lang==='en';
  for(const event of events){
    const j=eventTarget(event);
    const {anniversaries}=saintIndex(records,{j,style,lang,milestones});
    assert(anniversaries.some(x=>x.event===event),event.date);
    results.historyCases++;
  }
  for(const year of years){
    for(const saint of records)for(const date of saint.dates){
      const j=fixedTarget(year,date,style);
      const expected=[year,...date.split('-').map(Number)];
      assert.deepEqual(JSON.parse(day(j,index,lang)).old,expected);
      const list=saintIndex(records,{j,style,lang});
      assert(list.fixed.includes(saint),saint.key);
      const item={id:saint.key,type:'nameday',name:'Test',saint:saint[lang].name,style,jdn:j};
      assert(validPersonalList([item]));
      assert.equal(personalDates(item,j)[0]?.j,j);
      const next=personalDates(item,j+1)[0].j;
      assert.deepEqual(styleDate(next,style),[year+1,...expected.slice(1)]);
      results.nameDayCases++;
    }
    for(const [date,[troparion,kontakion,second]] of Object.entries(tones)){
      const j=fixedTarget(year,date,style);
      const sections=JSON.parse(serviceTexts(j,index,lang));
      const proper=sections.filter(s=>s.title===(en?'Menaion · proper hymns':'Мінея · окремі піснеспіви'));
      assert(!sections.some(s=>s.title===(en?'Common Menaion':'Загальна Мінея')));
      if(style==='gregorian'){
        assert.equal(proper.length,0);
        results.restrictedCases++;
        continue;
      }
      // Typikon ch. 50: ordinary fixed Menaion service is not appended
      // on Pascha itself. The fixed saint and exact life link must remain.
      // The only overlapping commemoration in this fixture is St Mark.
      if(j===easter(year,style)){
        assert.equal(date,'04-25',[year,style,date].join('/'));
        assert.equal(proper.length,0,[year,style,date].join('/'));
        const dayRecord=JSON.parse(day(j,index,lang));
        const label=en?'Apostle and Evangelist Mark (63).':'Апостола і євангеліста Марка (63)';
        assert(dayRecord.saints.includes(label),[year,style,lang,label].join('/'));
        assert.equal(dayLifeTarget(livesByDate,dayRecord.old,label,style),'@mark_evangelist');
        results.paschalFixedCases++;
        continue;
      }
      assert.equal(proper.length,1);
      const offsets=transfers[[year,style,date].join('/')];
      const reference=en?'Typikon, ch. 48':'Типікон, гл. 48';
      if(offsets){
        assert.equal(proper[0].rows.length,2);
        assert(proper[0].rows.some(x=>x.includes(reference)));
      }
      for(const offset of offsets||[0]){
        const rows=offset?JSON.parse(serviceTexts(j+offset,index,lang)).find(s=>s.title===proper[0].title).rows:proper[0].rows;
        if(offset){
          assert(rows.some(x=>x.includes(reference)));
          assert(rows.includes(proper[0].rows[0]));
          const start=rows.indexOf(proper[0].rows[0]);
          assert.equal(start,offsets.length===2?2:1);
          rows.splice(0,start);
          results.transferDates++;
        }
        assert.equal(rows.length,second?9:5,year+'/'+style+'/'+date);
        assert.equal(rows[1],(en?'Troparion · tone ':'Тропар · глас ')+troparion);
        assert.equal(rows[second?4:3],(en?'Kontakion · tone ':'Кондак · глас ')+kontakion);
        if(second){
          assert.equal(rows[7],(en?'Kontakion · tone ':'Кондак · глас ')+second);
          assert.equal(rows[3],date==='06-11'?(en?'Apostle Barnabas':'Апостол Варнава'):(en?'Apostle Titus':'Апостол Тит'));
          assert.equal(rows[6],en?'Apostle Bartholomew':'Апостол Варфоломій');
        }
        for(const line of second?[rows[2],rows[5],rows[8]]:[rows[2],rows[4]])assert(line.length>40 && /[А-Яа-яІіЇїЄєҐґ]/.test(line)===!en);
      }
      results.hymnCases++;
    }
  }
}
// Run against the actual Android engine, including names that move with Pascha.
// A day may consist solely of a feast. Icon and anniversary notices need no biography.
const personalName=/^(?:Апп?\.|Апостол|Мчч?\.|Мцц?\.|Прпп?\.|Вм[чц]|Сщмч|Прм[чц]|Свтт?\.|Рівноап|Блгв\.|Блж\.|Прав\.|Прор\.|Новомученик|СВЯТИТЕЛЯ |Apostles? |Martyrs? |Hieromartyrs? |(?:Great |Venerable )?Martyrs? |Venerable |Sts? |Prophet |New Martyrs )/u;
results.linkedDays=0;
for(let j=gJdn(2026,1,1);j<gJdn(2031,1,1);j++){
  for(const index of [0,1,2])for(const lang of ['uk','en']){
    const record=JSON.parse(day(j,index,lang));
    const key=record.old.slice(1).map(n=>String(n).padStart(2,'0')).join('-');
    let hasArticle=false;
    for(const name of [record.moving,record.feast||record.fixedSaint,...record.saints].filter(Boolean)){
      const target=livesByDate[key]?.[name]??livesByDate['*']?.[name];
      if(target)hasArticle=true;
      else assert(!personalName.test(name)&&!/(?:Ліствичника|Іоана Ліствичника|Григорія Палами|Феодора Тирона|Марії Єгипетської|Mary of Egypt|Climacus|Palamas|Theodore the Recruit)/i.test(name),[key,lang,index,name].join(' '));
    }
    assert(hasArticle,[j,key,lang,index].join(' '));
    results.linkedDays++;
  }
}
assert.equal(results.paschalFixedCases,4);
console.log(JSON.stringify(results));
