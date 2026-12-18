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
let engine,args;
self.onmessage=async({data})=>{
 try{
  if(data.args){
   args=data.args;
   engine=await import('./android-engine.mjs');
   const resources=await Promise.all(['calendar.json','calendar_en_2027.json','lectionary_cycle.json'].map(n=>load(n,'text')));
   engine.initialize(...resources);
   self.files=new Set((await load('print-files.json','json')).map(n=>n.split('/').pop().split('.')[0]));
   const ids=engine.printEdition(...args,true).split(',').filter(Boolean);
   postMessage({ids});
   return;
  }
  self.images=data.images;
  const p=self.pdf=new PDFDocument({autoFirstPage:false,margin:0});
  for(const name of fonts){
   const file=name+'.ttf';
   const bytes=vfs[file]?Uint8Array.from(atob(vfs[file]),c=>c.charCodeAt(0)).buffer:await load('fonts/'+file,'arrayBuffer');
   p.registerFont(name,bytes);
  }
  const chunks=[];
  p.on('data',chunk=>chunks.push(chunk));
  p.on('end',()=>postMessage({blob:new Blob(chunks,{type:'application/pdf'})}));
  p.on('error',e=>postMessage({error:String(e)}));
  engine.printEdition(...args,false);
  p.end();
 }catch(e){postMessage({error:String(e)+' '+e.stack})}
};
