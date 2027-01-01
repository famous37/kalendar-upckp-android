/* Постійна адреса календаря; кеш змінюється під час кожного розгортання. */
const CACHE = 'upckp-site-__DEPLOY_REVISION__';
const PRECACHE = ["./data/life-bibliography.json","./data/lives-index.json","./data/lives-uk.json","./data/lives-en.json","./data/church-history.json","./service-reader.mjs","./offline-packs.mjs","./psalter.mjs","./data/psalter-uk.json","./data/psalter-en.json","./week-widgets.mjs","./data/widget-thoughts.json","./daily-thought.mjs","./data/daily-thoughts.json","./data/daily-thoughts-rights.md","./daily-bible.mjs","./prayerbook.mjs","./prayer-print-data.mjs","./data/prayerbook.json","./data/prayerbook-translit-uk.json","./data/prayerbook-reading-overrides.json","./data/prayerbook-sections.json","./data/prayerbook-rights.md","./saint-library.mjs","./patristic-reader.mjs","./data/saints-starter.json","./data/saint-links.json","./data/saint-lives-uk.json","./data/saint-lives-en.json","./life-copy.mjs","./data/saint-editions.json","./data/saint-periods.json","./data/saint-life-errata.json","./data/patristic-uk.json","./data/patristic-en.json","./bulletin.mjs","./alerts.mjs","./advanced-search.mjs","./fasting.mjs","./readings-layout.mjs","./day-layout.mjs","./share-card.mjs","./share-card.css","./backup.mjs","./gallery.mjs","./gallery.css","./overview.mjs","./overview.css","./scripture-reader.mjs","./data/readings-uk.json","./data/readings-en.json","./personal.mjs","./personal.css","./calendar-search.mjs","./day-links.mjs","./print.mjs","./pdfkit.js","./vfs_fonts.js","./print-worker.js","./pdf-viewer.mjs","./pdf.worker.mjs","./data/print-files.json","./data/print-art/pascha.webp","./index.html","./calendar.css","./calendar.mjs","./source-register.mjs","./data/source-register.json","./data/print-art-attribution.md","./data/fonts/LICENSE.txt","./qr-license.txt","./pdfmake-LICENSE.txt","./pdfkit-LICENSE.txt","./pdfjs-LICENSE.txt","./calendar-core.mjs","./android-engine.mjs","./data/lectionary_cycle.json","./data/articles/calendar-uk.json","./data/articles/calendar-en.json","./site.webmanifest","./site-en.webmanifest","./icon.png","./icon-192.png","./icon-512.png","./icon-maskable-512.png","./privacy-calendar.html","./data/calendar.json","./data/calendar_en_2027.json","./data/fonts/NotoSerif-Regular.ttf","./data/fonts/NotoSerif-Bold.ttf","./data/art/credits.json"];

// Populated only after all generated assets are complete.
const INTEGRITY = {};
const scope=new URL('./',self.registration.scope);
const pinned=new Map(PRECACHE.map(file=>[new URL(file,scope).href,INTEGRITY[file]]));

self.addEventListener('message',event=>{
  if(event.data==='calendar-offline-v1')event.ports[0]?.postMessage({name:CACHE,files:PRECACHE,integrity:INTEGRITY,packRefresh:true});
});

self.addEventListener('install', event => {
  // One atomic write. A mixed rollout must leave the previous worker in charge.
  const files=PRECACHE.map(file=>new Request(new URL(file,scope),{
    integrity:INTEGRITY[file]||'',redirect:'error',cache:'no-store'
  }));
  event.waitUntil(caches.open(CACHE).then(cache => cache.addAll(files)).then(() => self.skipWaiting()));
});

self.addEventListener('activate', event => {
  event.waitUntil(
    caches.keys().then(keys => Promise.all(
      keys.filter(key => (key.startsWith('upckp-site-') || key.startsWith('upckp-html-')) && key !== CACHE)
        .map(key => caches.delete(key))
    )).then(() => self.clients.claim())
  );
});

self.addEventListener('fetch', event => {
  const request = event.request;
  if (request.method !== 'GET'||!request.url.startsWith(scope.href)) return;
  const checksum=pinned.get(request.url);

  // Optional pack refreshes are validated in the page before replacing a
  // cached file. Do not answer them with the previous copy or cache an error.
  if(request.headers.get('X-UPCKP-Pack')==='refresh'&&
     (checksum||request.url.startsWith(new URL('./data/',scope).href)))return;

  // The modules and their data must come from a single build.
  event.respondWith((async () => {
    let cache;
    try{cache=await caches.open(CACHE)}catch{return fetch(request)}
    if(checksum||request.mode==='navigate'&&new URL(request.url).pathname===scope.pathname){
      const target=checksum?request.url:new URL('index.html',scope).href;
      const hit=await cache.match(target);
      if(hit)return hit;
      const response=await fetch(target,{integrity:pinned.get(target)||'',cache:'no-store',redirect:'error'});
      if(response.ok)try{await cache.put(target,response.clone())}catch{}
      return response;
    }
    if (/\/(?:data\/|pdfkit.js|vfs_fonts.js|print-worker.js|pdf-viewer.mjs|pdf.worker.mjs)/.test(new URL(request.url).pathname)) {
      const hit=await cache.match(request);if(hit)return hit;
    }
    try {
      const response = await fetch(request, {cache: 'no-store'});
      if (response.ok) {
        try { await cache.put(request, response.clone()); } catch { /* An exhausted quota must not break online navigation. */ }
      }
      return response;
    } catch (error) {
      const cached = await cache.match(request, {ignoreSearch: false});
      if (cached) return cached;
      if (request.mode === 'navigate') {
        const home = await cache.match(new URL('index.html', self.registration.scope));
        if (home) return home;
      }
      return Response.error();
    }
  })());
});
