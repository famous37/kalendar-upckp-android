// Use the author's source numbering, including joined verses and disjoint readings.
// Parse only reference labels. No generated or externally fetched prose.
const reference = /(?:[1-4]\s*)?[A-Za-zА-Яа-яІіЄєЇїҐґ]{1,6}\.?\s+(?:\d+:\d+(?:[-–](?:\d+:)?\d+)?(?:[,;]\s*(?:\d+:)?\d+(?:[-–](?:\d+:)?\d+)?(?!\d|\s*[A-Za-zА-Яа-яІіЄєЇїҐґ]))*|1[-–]4(?!\d))/g;
export function readingKeys(text) {
  return (text.match(reference) || []).map(s => s.replace(/[.\s]/g, '').replace(/–/g, '-'));
}
export function hasReading(text) {
  return readingKeys(text).length > 0;
}
const cache = new Map();
export function resolveReading(text, pack) {
  const keys = readingKeys(text);
  const sections = [];
  for (const key of keys) {
    if (!Object.hasOwn(pack, key)) return [];
    const [heading, verses] = pack[key];
    if (!heading || !Array.isArray(verses) || !verses.length) return [];
    sections.push({heading, verses});
  }
  return sections;
}
// Construct links from verified book and chapter numbers, never asset URLs.
export function chapterContext(text,pack,lang) {
  const links=new Map(),issues=new Set(),parallels=[],comparisons=[];
  const index=pack?.$chapters;
  if(index)for(const key of readingKeys(text)){
    const entry=index[key];
    if(!Array.isArray(entry))continue;
    const [book,title,numbers,gaps,doxology]=entry;
    if(!Number.isInteger(book)||book<0||book>999||typeof title!=='string'||!title.trim()||
        !Array.isArray(numbers)||!Array.isArray(gaps))continue;
    const alt=entry[7];
    if(lang==='en'&&!Object.hasOwn(pack,key)&&!entry[6]&&alt?.[0]==='YLT'&&
        Array.isArray(alt[1])&&alt[1].length&&alt[1].every(r=>Array.isArray(r)&&/^\d+:\d+$/.test(r[0])&&typeof r[1]==='string'&&r[1].trim())){
      comparisons.push({heading:title+' '+key.replace(/^[A-Za-z]+/,'').replaceAll('-','–'),verses:alt[1]});
    }
    const other=entry[6];
    if(!Object.hasOwn(pack,key)&&Array.isArray(other)&&
        ((book===73&&doxology===true&&other[0]==='14:19–26')||
         (lang==='en'&&book===46&&other[0]==='4:12–21'))&&Array.isArray(other[1])&&
        other[1].length===(book===73?8:10)&&other[1].every((row,i)=>Array.isArray(row)&&row[0]===(book===73?'14:'+(19+i):'4:'+(12+i))&&typeof row[1]==='string'&&row[1].trim())){
      parallels.push({heading:title+' '+other[0],verses:other[1]});
    }
    for(const [i,n] of numbers.entries()){
      if(!Number.isInteger(n)||n<1||n>999)continue;
      const href='https://famous37.github.io/bibliia-upckp-android/#read/'+book+'/'+n+'?lang='+(lang==='en'?'en':'uk');
      const link=links.get(href)||{href,label:title+' '+n};
      const rows=entry[5]?.[i];
      if(!Object.hasOwn(pack,key)&&Array.isArray(rows)&&rows.length&&rows.every(r=>Array.isArray(r)&&typeof r[1]==='string'))
        link.rows=rows;
      links.set(href,link);
    }
    if(!Object.hasOwn(pack,key)&&gaps.length&&gaps.every(x=>typeof x==='string'&&/^\d+:\d+(?:–\d+)?$/.test(x))){
      issues.add((lang==='en'?'Verse numbers absent from this edition · ':'У цьому виданні немає віршів із номерами · ')+title+' '+gaps.join(', '));
      if(doxology===true&&book===73)issues.add(lang==='en'?'In this edition the doxology is at Romans 14:24–26.':'У цьому виданні славослов’я вміщено в Рим. 14:24–26.');
    }
  }
  return {links:[...links.values()],issues:[...issues],parallels,comparisons};
}

export function appendChapterLinks(node,context,lang) {
  for(const text of context.issues){
    const reason=document.createElement('p');
    reason.className='rubric-meta';reason.textContent=text;
    node.append(reason);
  }
  for(const {heading,verses} of context.parallels||[]){
    const title=document.createElement('h4');
    title.textContent=(lang==='en'?'Numbering in this edition · ':'За нумерацією цього видання · ')+heading;
    node.append(title);
    for(const [v,t] of verses){
      const p=document.createElement('p'),number=document.createElement('span');
      number.className='verse-label';number.textContent=v;
      p.append(number,' '+t);node.append(p);
    }
  }
  for(const {heading,verses} of context.comparisons||[]){
    const group=document.createElement('details'),title=document.createElement('summary');
    group.className='rubric-guidance';
    title.textContent='Compare · '+heading+' · Young’s Literal Translation (1898)';
    group.append(title);
    const note=document.createElement('p');
    note.textContent='This separate translation follows its own text and verse numbering.';
    group.append(note);
    for(const [v,t] of verses){
      const p=document.createElement('p'),number=document.createElement('span');
      number.className='verse-label';number.textContent=v;
      p.append(number,' '+t);group.append(p);
    }
    node.append(group);
  }
  for(const {href,label,rows} of context.links){
    if(rows){
      const chapter=document.createElement('details'),heading=document.createElement('summary');
      chapter.className='rubric-guidance';
      heading.textContent=(lang==='en'?'Full chapter for context · ':'Повна глава для довідки · ')+label;
      chapter.append(heading);
      for(const [v,t] of rows){
        const p=document.createElement('p'),number=String(v);
        if(number==='-1')p.className='rubric-meta';
        const prefix=number==='-1'?(lang==='en'?'Note · ':'Примітка · '):number==='0'?'':number+'  ';
        p.textContent=prefix+t;chapter.append(p);
      }
      node.append(chapter);
    }
    const line=document.createElement('p');
    const link=document.createElement('a');
    link.textContent=(lang==='en'?'Open chapter in the Bible online · ':'Відкрити главу в Біблії онлайн · ')+label;
    link.href=href;link.target='_blank';link.rel='noopener noreferrer';
    line.append(link);node.append(line);
  }
}

export async function readPassageDetails(text, lang) {
  const id = lang === 'en' ? 'en' : 'uk';
  if (!cache.has(id)) {
    const url = new URL('./data/readings-' + id + '.json', import.meta.url);
    cache.set(id, fetch(url).then(r => {
      if (!r.ok) throw new Error('No local readings pack');
      return r.json();
    }).catch(() => { cache.delete(id); return {}; }));
  }
  const pack=await cache.get(id);
  return {sections:resolveReading(text,pack),...chapterContext(text,pack,id)};
}
export async function readPassage(text, lang) {
  return (await readPassageDetails(text,lang)).sections;
}
