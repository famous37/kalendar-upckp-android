import {convertDate,encodeDate,jdnToGreg,styleDate,gJdn,MIN_JDN,MAX_JDN} from './calendar-core.mjs';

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

// Like Android DateNavigation, changing input calendar converts a valid date
// without changing the absolute day. Invalid fields are retained for correction.
export function calendarInputDate(values,from,to) {
  const j=convertDate(...values,from);
  return j===null?values:styleDate(j,to);
}

// The shared engine resolves the first occurrence. A rare fixed church date
// occurs twice at opposite ends of a civil leap year (e.g. Revised Julian 400).
// Match Android favoritesInCivilYear rather than only the primary day key.
export function favoriteOccurrences(k,anchor,style,firstOccurrence){
  if(!styles.includes(style)||typeof k!=='string')return [];
  const y=jdnToGreg(anchor)[0],first=Math.max(MIN_JDN,gJdn(y,1,1)),last=Math.min(MAX_JDN,gJdn(y,12,31));
  const j=firstOccurrence(k,anchor);
  if(!Number.isInteger(j)||j<first||j>last)return [];
  if(/^\d{2}-\d{2}$/.test(k)&&j===first&&last-first===365){
    const [,m,d]=styleDate(first,style),[,endM,endD]=styleDate(last,style);
    if(m===endM&&d===endD)return [j,last];
  }
  return [j];
}
export function favoriteMatches(k,e,primary,style,firstOccurrence){
  return k===primary||favoriteOccurrences(k,e.j,style,firstOccurrence).includes(e.j);
}
export function favoriteDates(keys,anchor,style,firstOccurrence){
  return [...new Set(keys.flatMap(k=>favoriteOccurrences(k,anchor,style,firstOccurrence)))].sort((a,b)=>a-b);
}
