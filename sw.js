const CACHE = "bank-balance-v394";
const SHELL = ["./", "./index.html", "./manifest.webmanifest", "./icon-192.png", "./icon-512.png", "./logo.png", "./bg.jpg", "./cards/amex.jpg", "./cards/visa.jpg", "./cards/travel.jpg", "./fonts/dmsans-var.woff", "./fonts/poppins-400.woff", "./fonts/poppins-500.woff", "./fonts/poppins-700.woff", "./fonts/inter-400.woff", "./fonts/inter-600.woff", "./fonts/inter-700.woff"];
self.addEventListener("install", e => {
  e.waitUntil(caches.open(CACHE).then(c => c.addAll(SHELL)).then(() => self.skipWaiting()));
});
self.addEventListener("activate", e => {
  e.waitUntil(caches.keys().then(ks => Promise.all(ks.filter(k => k !== CACHE).map(k => caches.delete(k)))).then(() => self.clients.claim()));
});
// Pictures and fonts: cache first (instant). The page itself: network first, but if the network takes more than 1.2 seconds
// the saved copy is used straight away and the fresh copy is stored for next time. Other sites are never cached.
const STATIC = /\.(woff2?|png|jpe?g|webp|ico)$/i;
self.addEventListener("fetch", e => {
  const req = e.request, u = new URL(req.url);
  if (req.method !== "GET" || u.origin !== location.origin) return;
  if (STATIC.test(u.pathname)) {
    e.respondWith(caches.match(req).then(r => r || fetch(req).then(res => { const c = res.clone(); caches.open(CACHE).then(k => k.put(req, c)); return res; })));
    return;
  }
  const net = fetch(req, { cache: "no-cache" }).then(res => { const c = res.clone(); caches.open(CACHE).then(k => k.put(req, c)); return res; });
  e.waitUntil(net.catch(() => {}));
  e.respondWith((async () => {
    let t;
    const slow = new Promise(r => { t = setTimeout(async () => r(await caches.match(req)), 1200); });
    const first = await Promise.race([net.catch(() => null), slow]);
    clearTimeout(t);
    if (first) return first;
    const n = await net.catch(() => null);
    return n || (await caches.match(req)) || (await caches.match("./index.html"));
  })());
});
