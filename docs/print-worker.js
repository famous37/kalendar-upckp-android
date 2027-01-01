// A worker per export keeps the compositor cancellable, including long books.
importScripts('./pdfkit.js','./vfs_fonts.js');
const fonts=['Roboto-Regular','Roboto-Medium','NotoSerif-Regular','NotoSerif-Bold'];
const rgb=n=>[(n>>>16)&255,(n>>>8)&255,n&255];
self.images=new Map();
self.shape=(kind,a,b,c,d,path,color,width,cap,join,stroke)=>{
 const p=self.pdf;
 if(kind===0)p.moveTo(a,b).lineTo(c,d);
 else if(kind===1)p.rect(a,b,c-a,d-b);
 else if(kind===2)p.circle(a,b,c);
 else p.path(path);
 if(stroke)p.lineWidth(width).lineCap(cap).lineJoin(join).stroke(rgb(color));
 else p.fill(rgb(color));
};
self.drawText=(s,x,y,f,z,color)=>{
 self.pdf.font(fonts[f]).fontSize(z).fillColor(rgb(color)).text(s,x,y,{lineBreak:false,baseline:'alphabetic'});
};
// Use the same embedded font for shaping, measuring and painting.
let lastKey,box;
self.metric=(s,f,z,metric)=>{
 const p=self.pdf.font(fonts[f]).fontSize(z);
 if(!metric)return p.widthOfString(s);
 if(metric===5)return p._font.ascender*z/1000;
 if(metric===6)return -p._font.descender*z/1000;
 const key=f+' '+s;
 if(lastKey!==key){
   const font=p._font.font;
   const b=font.layout(s).bbox;
   box=[0,b.minX,-b.maxY,b.maxX,-b.minY].map(v=>v/font.unitsPerEm);
   lastKey=key;
 }
 return box[metric]*z;
};
async function load(name,method){
 const response=await fetch('./data/'+name);
 if(!response.ok)throw Error(name);
 return response[method]();
}
let engine,args,lifePayload;
// Read the locally imported pair and the already cached public calendar/link
// index. No private article is obtained from the network or sent off device.
async function prepareLives(){
 const [year,month,, ,styleIndex,english]=args;
 const style=['julian','revised','gregorian'][styleIndex],lang=english?'en':'uk';
 const [{targets,readPairedCopy,printLivesData},{dayLifeTarget},{gJdn,mdays},links,editions,uk,en,periods,errata]=await Promise.all([
  import('./life-copy.mjs'),import('./saint-library.mjs'),import('./calendar-core.mjs'),
  load('saint-links.json','json'),load('saint-editions.json','json'),
  load('saint-lives-uk.json','json'),load('saint-lives-en.json','json'),load('saint-periods.json','json'),load('saint-life-errata.json','json')
 ]);
 const copy=await readPairedCopy(targets(links,editions)),records=[];
 const sizes=mdays(year,'gregorian');
 for(let m=month||1;m<=(month||12);m++)for(let d=1;d<=sizes[m-1];d++)
  records.push(JSON.parse(engine.day(gJdn(year,m,d),styleIndex,lang)));
 return JSON.stringify(printLivesData({links,editions,copy,builtins:{uk,en},records,style,lang,target:dayLifeTarget,periods,errata,requireMetadata:true}));
}
async function setupPdf(bufferPages){
 const p=self.pdf=new PDFDocument({autoFirstPage:false,margin:0,bufferPages});
  for(const name of fonts){
   const file=name+'.ttf';
   const bytes=vfs[file]?Uint8Array.from(atob(vfs[file]),c=>c.charCodeAt(0)).buffer:await load('fonts/'+file,'arrayBuffer');
   p.registerFont(name,bytes);
   // Fontkit can cache a composite component while measuring an ornament
   // before that component is drawn as a character. Such a cached glyph has
   // no Unicode values, so PDFKit emits an empty ToUnicode mapping (e.g.
   // Greek Alpha's Latin A component). Restore the shaping-provided code
   // points when that glyph is later used as text. Geometry is unchanged.
   const font=p.font(name)._font.font,getGlyph=font.getGlyph.bind(font);
   font.getGlyph=(id,points)=>{
    const glyph=getGlyph(id,points);
    if(glyph&&points?.length&&!glyph.codePoints.length)glyph.codePoints=points.slice();
    return glyph;
   };
  }
  const chunks=[];
  p.on('data',chunk=>chunks.push(chunk));
  p.on('end',()=>postMessage({blob:new Blob(chunks,{type:'application/pdf'})}));
  p.on('error',e=>postMessage({error:String(e)}));
 return p;
}
self.onmessage=async({data})=>{
 try{
  if(data.prayer){
   const {selection,paper}=data.prayer;
   if(![0,1].includes(paper))throw Error('Invalid prayerbook paper');
   engine=await import('./android-engine.mjs');
   const {loadPrayerPrintEdition}=await import('./prayer-print-data.mjs');
   const model=await loadPrayerPrintEdition(selection);
   postMessage({phase:'layout'});
   const p=await setupPdf(true);
   engine.printPrayers(paper,JSON.stringify(model));
   p.end();return;
  }
  if(data.args){
   args=data.args;
   engine=await import('./android-engine.mjs');
   const resources=await Promise.all(['calendar.json','calendar_en_2027.json','lectionary_cycle.json'].map(n=>load(n,'text')));
   engine.initialize(...resources);
   self.files=new Set((await load('print-files.json','json')).map(n=>n.split('/').pop().split('.')[0]));
   if(args[2]===4){
    try{lifePayload=await prepareLives()}catch{postMessage({error:'Complete paired lives unavailable',code:'livesUnavailable'});return}
   }
   const ids=engine.printEdition(...args,true).split(',').filter(Boolean);
   postMessage({ids});
   return;
  }
  self.images=data.images;
  // The manifest was only a discovery hint. The compositor may now use
  // exactly the successfully decoded artwork, falling back to its cross.
  self.files=new Set(self.images.keys());
  const p=await setupPdf(args[2]===0||args[2]===4);
  if(args[2]===4){
   if(!lifePayload)throw Error('Complete paired lives unavailable');
   engine.printLives(...args,lifePayload);lifePayload=null;
  }else engine.printEdition(...args,false);
  p.end();
 }catch(e){postMessage({error:String(e)+' '+e.stack})}
};
