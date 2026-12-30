/* Постійна адреса календаря; кеш змінюється під час кожного розгортання. */
const CACHE = 'upckp-site-__DEPLOY_REVISION__';
const PRECACHE = ["./data/church-history.json","./octoechos.mjs","./data/octoechos-uk.json","./data/octoechos-en.json","./service-reader.mjs","./offline-packs.mjs","./psalter.mjs","./data/psalter-uk.json","./data/psalter-en.json","./week-widgets.mjs","./data/widget-thoughts.json","./saint-library.mjs","./patristic-reader.mjs","./data/saints-starter.json","./data/patristic-uk.json","./data/patristic-en.json","./bulletin.mjs","./alerts.mjs","./advanced-search.mjs","./fasting.mjs","./day-layout.mjs","./share-card.mjs","./share-card.css","./backup.mjs","./gallery.mjs","./gallery.css","./overview.mjs","./overview.css","./scripture-reader.mjs","./data/readings-uk.json","./data/readings-en.json","./personal.mjs","./personal.css","./calendar-search.mjs","./day-links.mjs","./print.mjs","./pdfkit.js","./vfs_fonts.js","./print-worker.js","./pdf-viewer.mjs","./pdf.worker.mjs","./data/print-files.json","./data/print-art/pascha.webp","./index.html","./calendar.css","./calendar.mjs","./calendar-core.mjs","./android-engine.mjs","./data/lectionary_cycle.json","./data/articles/calendar-uk.json","./data/articles/calendar-en.json","./site.webmanifest","./site-en.webmanifest","./icon.png","./icon-192.png","./icon-512.png","./icon-maskable-512.png","./privacy-calendar.html","./data/calendar.json","./data/calendar_en_2027.json","./data/fonts/NotoSerif-Regular.ttf","./data/fonts/NotoSerif-Bold.ttf","./data/art/credits.json"];

self.addEventListener('message',event=>{
  if(event.data==='calendar-offline-v1')event.ports[0]?.postMessage({name:CACHE,files:PRECACHE,packRefresh:true});
});

self.addEventListener('install', event => {
  event.waitUntil(caches.open(CACHE).then(cache => cache.addAll(PRECACHE)).then(() => self.skipWaiting()));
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
  if (request.method !== 'GET' || new URL(request.url).origin !== self.location.origin) return;

  // Optional pack refreshes are validated in the page before replacing a
  // cached file. Do not answer them with the previous copy or cache an error.
  if(request.headers.get('X-UPCKP-Pack')==='refresh'&&
     request.url.startsWith(new URL('./data/',self.registration.scope).href))return;

  // Online users always get the latest version; saved files work offline.
  event.respondWith((async () => {
    const cache = await caches.open(CACHE);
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
