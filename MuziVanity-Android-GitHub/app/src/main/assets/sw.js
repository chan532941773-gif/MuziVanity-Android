const cacheName='muzi-a3d7b219a37f';
const paths=['./','./index.html','./manifest.webmanifest','./icon-192.png','./icon-512.png']
const urls=paths.map(path=>new URL(path,self.registration.scope).href)
self.addEventListener('install',e=>e.waitUntil(caches.open(cacheName).then(c=>c.addAll(urls))))
self.addEventListener('activate',e=>e.waitUntil(caches.keys().then(keys=>Promise.all(keys.filter(k=>k.startsWith('muzi-')&&k!==cacheName).map(k=>caches.delete(k)))).then(()=>self.clients.claim())))
self.addEventListener('fetch',e=>{
 const r=e.request
 if(r.method!=='GET'||!urls.includes(r.url))return
 e.respondWith(fetch(r).then(res=>{
 if(!res.ok)throw Error()
 return res
 }).catch(()=>caches.open(cacheName).then(c=>c.match(r))))
})
