const CACHE='upckp-site-4.1.0-__DEPLOY_REVISION__';
const local=p=>new URL(p,self.registration.scope);
self.addEventListener('install',event=>event.waitUntil((async()=>{
    const cache=await caches.open(CACHE);
    const manifest=await fetch(local('offline.json'),{cache:'no-store'});
    if(!manifest.ok)throw Error('offline.json');
    const paths=await manifest.json();
    await cache.addAll(paths.map(p=>new Request(local(p),{cache:'reload'})));
    await self.skipWaiting();
})()));
self.addEventListener('activate',event=>event.waitUntil((async()=>{
    for(const k of await caches.keys())if(k!==CACHE&&(k.startsWith('upckp-site-')||k.startsWith('upckp-html-')))await caches.delete(k);
    await self.clients.claim();
})()));
self.addEventListener('fetch',event=>{
    const r=event.request,url=new URL(r.url);
    if(r.method!=='GET'||url.origin!==self.location.origin||!url.href.startsWith(self.registration.scope))return;
    event.respondWith((async()=>{const c=await caches.open(CACHE);
        const key=r.mode==='navigate'?local('index.html'):r;
        const hit=await c.match(key,{ignoreSearch:true});return hit||fetch(r);
    })());
});
