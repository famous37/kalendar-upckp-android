import {convertDate,encodeDate,jdnToGreg} from './calendar-core.mjs';

const styles=['julian','revised','gregorian'];
export function dayHash(j,style){
  return '#date='+encodeDate(jdnToGreg(j))+'&style='+style;
}
export function parseDay(hash){
  const q=new URLSearchParams(hash.replace(/^#/,''));
  const date=q.get('date')||'';
  if(!/^\d{4}-\d\d-\d\d$/.test(date)||q.getAll('date').length!==1)return null;
  const j=convertDate(...date.split('-').map(Number),'gregorian');
  if(j===null)return null;
  const style=q.get('style');
  return {j,style:q.getAll('style').length===1&&styles.includes(style)?style:null};
}
export function nextFeasts(start,end,rec,titles){
  const rows=[];
  for(let j=start+1;j<=Math.min(end,start+366)&&rows.length<5;j++){
    const e=rec(j),label=titles(e).filter(n=>!['Світлий тиждень','Bright Week'].includes(n)).join(' · ');
    if(label)rows.push({e,label});
  }
  return rows;
}
