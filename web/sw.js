const CACHE='garbie-v7-scan-stash';
const SHELL=['.','index.html','styles.css','app.js?v=7','hero.js?v=7','assets.js?v=7','firebase-config.js?v=7','zones.geojson','manifest.webmanifest','icons/icon.svg'];
self.addEventListener('install',e=>e.waitUntil(caches.open(CACHE).then(c=>c.addAll(SHELL)).then(()=>self.skipWaiting())));
self.addEventListener('activate',e=>e.waitUntil(caches.keys().then(k=>Promise.all(k.filter(x=>x!==CACHE).map(x=>caches.delete(x)))).then(()=>self.clients.claim())));
self.addEventListener('fetch',e=>{
  if(e.request.method!=='GET')return;
  // Never cache Firestore/Auth data; shell only, network-first for navigation.
  if(e.request.url.includes('firestore')||e.request.url.includes('googleapis'))return;
  e.respondWith(fetch(e.request).then(r=>{const c=r.clone();caches.open(CACHE).then(x=>x.put(e.request,c));return r;}).catch(()=>caches.match(e.request)));
});
