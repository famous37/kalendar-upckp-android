// Printable prayerbook is a source-bound presentation of the same offline
// immutable corpus, not a second translation or an independently assembled book.
import {validatePrayerbook,validatePrayerbookTransliteration,validatePrayerPresentation,validatePrayerSections,presentedPrayer,prayerSectionView} from './prayerbook.mjs';

const modes=['uk','en','cu','cu-uk'];
const content=v=>typeof v==='string'&&v.trim().length>0;
const unique=rows=>[...new Set(rows.filter(content))];
const validId=v=>typeof v==='string'&&/^[a-z0-9][a-z0-9_-]{0,79}$/.test(v);
async function sha(bytes){return [...new Uint8Array(await crypto.subtle.digest('SHA-256',bytes))].map(x=>x.toString(16).padStart(2,'0')).join('')}
async function read(name){
 const response=await fetch('./data/'+name);
 if(!response.ok)throw Error('Prayer book asset unavailable');
 const bytes=await response.arrayBuffer();
 return {data:JSON.parse(new TextDecoder('utf-8',{fatal:true}).decode(bytes)),sha:await sha(bytes)};
}
export function verifyPrayerPrintAssets(raw,derivative,presentation,sections){
 const book=validatePrayerbook(raw.data),d=validatePrayerbookTransliteration(derivative.data,book,raw.sha),
  lettering={data:d,sha:derivative.sha,byId:new Map(d.prayers.map(p=>[p.id,p]))};
 const view=validatePrayerPresentation(presentation.data,book,raw.sha);
 const index=validatePrayerSections(sections.data,book,raw.sha,lettering,view,presentation.sha);
 return {book,lettering,presentation:view,index};
}
// Compact, edition-level credits for the embedded PDF attribution file.
// Full locators, editorial notes and provenance remain in About > Sources.
export const CC_CREDIT='Wikisource contributors · revision 5667455',CC_PRINT='CC BY-SA 4.0';
export function compactPrayerSource(source,en){
 const title=source.title||'',edition=source.edition||'',tr=(uk,english)=>en?english:uk;
 if(edition.includes('1917'))return tr('А. Геращенко. Молитовник церковнослов’янською та українською мовами. Полтава, 1917.','A. Herashchenko. Church Slavonic and Ukrainian Prayer Book. Poltava, 1917.');
 if(edition.includes('1893'))return tr('Молитвослов. Синодальна друкарня, Санкт-Петербург, 1893.','Prayer Book. Synodal Press, St Petersburg, 1893.');
 if(edition.includes('1978'))return tr('Псалтир з послідуванням. Москва, 1978. Цифрове видання Ponomar.','Augmented Psalter. Moscow, 1978. Ponomar digital edition.');
 if(edition.includes('1991'))return tr('Часослов. Москва, 1991. Ponomar.','Horologion. Moscow, 1991. Ponomar.');
 if(edition.includes('1992'))return tr('Квітна Тріодь. Москва, 1992. Ponomar.','Pentecostarion. Moscow, 1992. Ponomar.');
 if(edition.includes('1891'))return 'G. V. Shann. Euchology: A Manual of Prayers of the Holy Orthodox Church. Kidderminster, 1891.';
 if(edition.includes('1906'))return 'I. F. Hapgood. Service Book of the Holy Orthodox-Catholic Apostolic (Greco-Russian) Church. Boston / New York, 1906.';
 if(title.includes('Bibliia-UPCKP'))return 'L. C. L. Brenton. Septuagint translation, 1851; Bibliia-UPCKP, updated Psalter, v3.2.0.';
 return title+' · '+edition;
}
export function buildPrayerPrintEdition({book,lettering,presentation,index},{language,scope='all',entryId=null,sectionId=null}){
 if(!modes.includes(language)||!['all','rule','section'].includes(scope)||scope!=='all'&&!validId(entryId)||
    scope==='section'&&!validId(sectionId))throw Error('Invalid prayer print selection');
 const lang=language==='cu-uk'?'cu':language,en=language==='en',ui=en?'en':'uk',bibliography=new Set(),licenses=new Set(),groups=[];
 let blocks=0,pages=0,entries=0,cc=false;
 for(const c of book.categories){
  const entriesForGroup=[];
  for(const p of book.prayers.filter(p=>p.category===c.id&&(scope==='all'||p.id===entryId))){
   const original=p.languages[lang];
   if(!original||original.source.shareable!==true)throw Error('Printable prayer edition unavailable');
   const source=original.source,variant=language==='cu-uk'?lettering.byId.get(p.id):null;
   if(language==='cu-uk'&&!variant)throw Error('Printable prayer lettering unavailable');
   const raw=variant?{...original,title:variant.title,blocks:variant.blocks}:original;
   const edition=presentedPrayer(p.id,language,raw,presentation,lettering.sha);
   const ranges=index.prayers[p.id]?.[language];
   if(!ranges?.length)throw Error('Incomplete printable prayer sections');
   const selected=scope==='section'?ranges.filter(r=>r.id===sectionId):ranges;
   if(!selected.length)throw Error('Selected prayer is not present in this language');
   const sections=selected.map(range=>{
    const view=prayerSectionView(edition,range),rows=view.blocks.map(({type,text})=>({type,text}));
    if(!rows.length)throw Error('Empty printable prayer section');
    blocks+=rows.length;pages++;return {id:range.id,title:range.title,blocks:rows};
   });
   if(scope!=='section'&&sections.reduce((n,s)=>n+s.blocks.length,0)!==edition.blocks.length)
    throw Error('Prayer block coverage mismatch');
   entriesForGroup.push({id:p.id,title:edition.title,sections});entries++;
   bibliography.add(compactPrayerSource(source,en));
   if(content(source.license)){if(source.license.includes('CC BY-SA 4.0')&&source.license.includes('5667455')&&source.license.includes('Wikisource contributors'))cc=true;else licenses.add(source.license)}
  }
  if(entriesForGroup.length)groups.push({id:c.id,title:c[ui],entries:entriesForGroup});
 }
 if(!groups.length||!entries||!blocks||!pages||scope==='all'&&entries!==book.prayers.length||scope!=='all'&&entries!==1||scope==='section'&&pages!==1)
  throw Error('Incomplete printable prayer selection');
 const credits=[...bibliography];
 if(language==='cu-uk')credits.push('Церковнослов’янський текст українськими літерами: транслітерація, не переклад.'+(cc?' Похідне від CC BY-SA 4.0 джерело зберігає цю ліцензію.':''));
 if(cc)credits.push(CC_CREDIT,CC_PRINT);
 credits.push(...licenses);
 return {language,en,groups,credits};
}
export async function loadPrayerPrintEdition(selection){
 const resources=await Promise.all(['prayerbook.json','prayerbook-translit-uk.json','prayerbook-reading-overrides.json','prayerbook-sections.json'].map(read));
 return buildPrayerPrintEdition(verifyPrayerPrintAssets(...resources),selection);
}
