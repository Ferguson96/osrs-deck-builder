// Boots the web version: loads content and image indexes, restores saves from this device, and
// runs the animation loop.
import { JRandom } from "./java.js";
import { Engine } from "./game/engine.js";
import { loadContent } from "./game/index.js";
import * as Audio from "./audio.js";
import { loadIndexes, setImageListener } from "./ui/assets.js";
import { repaintCanvases } from "./ui/tiles.js";
import { View } from "./ui/view.js";

/** Saves live in this browser's local storage, under the same keys the desktop game uses on disk. */
const store = {
	get: (k) => { try { return localStorage.getItem("wildbound." + k); } catch (e) { return null; } },
	set: (k, v) => { try { localStorage.setItem("wildbound." + k, v); } catch (e) { /* storage full or blocked */ } },
	del: (k) => { try { localStorage.removeItem("wildbound." + k); } catch (e) { /* ignored */ } },
};

async function boot()
{
	loadContent();
	await loadIndexes();
	const seed = BigInt(Date.now()) ^ BigInt(Math.floor(Math.random() * 2 ** 31));
	const eng = new Engine(store, new JRandom(seed));
	const root = document.getElementById("app");
	root.textContent = "";
	const view = new View(eng, root);
	window.wildbound = { eng, view };
	let pendingImages = false;
	setImageListener(() => { pendingImages = true; });
	const frame = () =>
	{
		view.tick();
		repaintCanvases(pendingImages);
		pendingImages = false;
		requestAnimationFrame(frame);
	};
	requestAnimationFrame(frame);
	// iPhones only allow sound after a tap
	const unlock = () => { Audio.unlock(); };
	window.addEventListener("pointerdown", unlock, { capture: true });
	window.addEventListener("keydown", unlock, { capture: true });
	if (navigator.storage && navigator.storage.persist) navigator.storage.persist().catch(() => { });
	if ("serviceWorker" in navigator && location.protocol === "https:") navigator.serviceWorker.register("sw.js").catch(() => { });
}

boot().catch((e) =>
{
	console.error(e);
	document.getElementById("app").textContent = "Wildbound could not start: " + e.message;
});
