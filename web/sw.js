// Offline support: the app shell is cached on install; creature sprites and music are cached the
// first time they are used. VERSION and PRECACHE are filled in by web/tools/build_site.py.
const VERSION = "__VERSION__";
const PRECACHE = __PRECACHE__;
const CACHE = "wildbound-" + VERSION;

self.addEventListener("install", (e) =>
{
	e.waitUntil(caches.open(CACHE).then(c => c.addAll(PRECACHE)).then(() => self.skipWaiting()));
});

self.addEventListener("activate", (e) =>
{
	e.waitUntil(caches.keys()
		.then(keys => Promise.all(keys.filter(k => k.startsWith("wildbound-") && k !== CACHE).map(k => caches.delete(k))))
		.then(() => self.clients.claim()));
});

self.addEventListener("fetch", (e) =>
{
	const req = e.request;
	if (req.method !== "GET" || new URL(req.url).origin !== location.origin) return;
	e.respondWith(caches.open(CACHE).then(async (c) =>
	{
		const hit = await c.match(req, { ignoreSearch: true });
		if (hit) return hit;
		const res = await fetch(req);
		if (res.ok && res.type === "basic") c.put(req, res.clone());
		return res;
	}).catch(() => caches.match("./index.html")));
});
