import assert from 'node:assert/strict';
import {inlineOffice} from '../docs/service-reader.mjs';
for(const lang of ['uk','en']){
  const title=lang==='uk'?'Неділя':'Sunday';
  const esc=s=>String(s).replaceAll('<','&lt;');
  for(const kind of [0,1,2,3,4]){
    const out=inlineOffice(200,{esc,styleIndex:()=>1,state:{lang,j:199},fd:String,
      rec:n=>({civil:n}),exactTitles:()=>[title],hasReading:()=>true,
      servicePlan:(j,style,locale)=>{
        assert.deepEqual([j,style,locale],[200,1,lang]);
        return JSON.stringify({sections:[{title:'<title>',type:kind,rows:['<passage>']}]});
      }});
    assert(out.includes(title));
    assert.equal(out.includes('data-action="passage"'),kind<=1);
    assert.equal(out.includes('&lt;passage>'),kind<=1);
    assert(!out.includes('<title>')&&!out.includes('<passage>'));
  }
}
