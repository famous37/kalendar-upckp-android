// Daily passages and short rubrics, also used for the evening preview.
export function inlineOffice(j,{esc,servicePlan,styleIndex,state,fd,rec,exactTitles,hasReading}){
  const date=rec(j);
  const {sections}=JSON.parse(servicePlan(j,styleIndex(),state.lang,0,0));
  const title=j===state.j?'':exactTitles(date).map(t=>'<p>'+esc(t)+'</p>').join('');
  const section=p=>'<section><h4>'+esc(p.title)+'</h4>'+p.rows.map(t=>p.type<=1&&hasReading(t)?
    '<button class="scripture-ref" data-action="passage">'+esc(t)+'</button>':'<p>'+esc(t)+'</p>').join('')+'</section>';
  return '<article class="rubrics inline-office"><h3>'+esc(fd(date.civil))+'</h3>'+title+
    sections.filter(p=>p.type<=1).map(section).join('')+'</article>';
}
