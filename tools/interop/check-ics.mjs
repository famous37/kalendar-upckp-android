import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import {resolve} from 'node:path';
import {alertIcs} from '../../docs/alerts.mjs';
import {overviewIcs} from '../../docs/overview.mjs';
import {gJdn} from '../../docs/calendar-core.mjs';

const j=gJdn(2028,2,29);
const dir=process.argv[2];
const ICAL=dir?(await import('ical.js')).default:null;
let count=0;
for(const style of ['julian','revised','gregorian'])for(const lang of ['uk','en']){
  const en=lang==='en',title=(en?'Feast, vigil; ':'Свято, навечір’я; ').repeat(7)+'☦ 🕯\nBEGIN:VEVENT';
  const fast=en?'Fast':'Піст',name=en?'Name day':'Іменини';
  for(const value of ['year',0,1,3,7]){
    const annual=value==='year',label=style+'-'+lang+'-'+value+'.ics';
    const web=annual?overviewIcs([{type:'feast',start:j,end:j+1,title},{type:'fast',start:j,end:j+2,title:fast}],style,lang,new Date(0)):
      alertIcs([{j,title},{j:j+1,title:name,privateDay:true}],style,485,value,new Date(0));
    assert(web.split('\r\n').every(line=>Buffer.byteLength(line)<=75));
    if(!dir)continue;
    const android=readFileSync(resolve(dir,label),'utf8');
    assert.equal(android,web,label);
    for(const wire of [android,web]){
      const events=new ICAL.Component(ICAL.parse(wire)).getAllSubcomponents('vevent');
      assert.equal(events.length,2);
      const [a,b]=events.map(c=>new ICAL.Event(c));
      assert.equal(a.summary,title);
      assert.notEqual(a.uid,b.uid);
      assert.equal(a.startDate.isDate,annual);
      assert.equal(a.startDate.toString(),annual?'2028-02-29':'2028-02-29T08:05:00');
      assert.equal(b.summary,annual?fast:name);
      if(annual){
        assert.equal(a.endDate.toString(),'2028-03-01');
        assert.equal(b.endDate.toString(),'2028-03-02');
      }else{
        assert.equal(b.startDate.toString(),'2028-03-01T08:05:00');
        assert.equal(events[1].getFirstPropertyValue('class'),'PRIVATE');
        assert(!events[1].hasProperty('url'));
        for(const event of events){
          const alarms=event.getAllSubcomponents('valarm');
          assert.equal(alarms.length,1);
          assert.equal(alarms[0].getFirstPropertyValue('trigger').toSeconds()+0,0-value*86400);
          assert.equal(alarms[0].getFirstPropertyValue('description'),event.getFirstPropertyValue('summary'));
        }
      }
      count++;
    }
  }
}
console.log(dir?'ICS imports verified: '+count:'Web fixture byte lengths verified');
