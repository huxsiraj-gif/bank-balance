const CACHE = "story-shelf-v2";
const SHELL = ["./", "./index.html", "./manifest.webmanifest", "./icon.svg", "../lib/pdf.min.mjs", "../lib/pdf.worker.min.mjs"];
self.addEventListener("install", e => e.waitUntil(caches.open(CACHE).then(c => c.addAll(SHELL)).then(() => self.skipWaiting())));
self.addEventListener("activate", e => e.waitUntil(caches.keys().then(ks => Promise.all(ks.filter(k => k.startsWith("story-shelf") && k !== CACHE).map(k => caches.delete(k)))).then(() => self.clients.claim())));
// Network first so updates show up; the saved copy is used when offline.
self.addEventListener("fetch", e => {
  const req = e.request;
  if (req.method !== "GET" || new URL(req.url).origin !== location.origin) return;
  e.respondWith(fetch(req).then(res => { const c = res.clone(); caches.open(CACHE).then(k => k.put(req, c)); return res; })
    .catch(() => caches.match(req).then(r => r || caches.match("./index.html"))));
});
