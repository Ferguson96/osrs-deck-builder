// Colours, fonts, text cleaning and images (emoji, creature sprites, UI icons) for the web UI.
// Mirrors the desktop game's Theme and Assets classes so both versions look the same.
import { CARDS, RELICS, POTS } from "../game/defs.js";

export const C = {
	BG: "#221d38", PANEL: "#2f2850", PANEL2: "#3a3262", EDGE: "#15122a", HI: "#52478e",
	TEXT: "#f2eeff", DIM: "#a9a0d0", ORANGE: "#ffb347", YELLOW: "#ffe066", GREEN: "#5fe08a",
	RED: "#ff5a72", HP: "#4cd07a", HP_BG: "#5a1a3a", BLOCK: "#5ab8ff", PURPLE: "#c77dff",
	GOLD: "#ffd23a", CYAN: "#ff8ac8",
};

export const FAMILY = "-apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, sans-serif";

/** A canvas font string. */
export function font(size, bold = false) { return `${bold ? "bold " : ""}${size}px ${FAMILY}`; }

export function hex(n) { return "#" + (n & 0xffffff).toString(16).padStart(6, "0"); }

export function rgba(hexStr, a)
{
	const n = parseInt(hexStr.slice(1), 16);
	return `rgba(${(n >> 16) & 255},${(n >> 8) & 255},${n & 255},${a})`;
}

export function rarity(r)
{
	switch (r)
	{
		case "C": return "#9a9a9a";
		case "U": return "#5ab8ff";
		case "R": return "#f5c542";
		case "S": return "#d08a50";
		default: return "#7a5a8a";
	}
}

export function clsColor(cls)
{
	switch (cls)
	{
		case "W": return "#7a2e3a";
		case "R": return "#22604e";
		case "M": return "#3c357e";
		case "N": return "#4a4668";
		case "T": return "#22604e";
		default: return "#4a2a4a";
	}
}

const EMOJI_RE = /[\u{1F000}-\u{1FAFF}\u{2600}-\u{27BF}\u{2B00}-\u{2BFF}\u{FE0F}\u{200D}\u{2300}-\u{23FF}\u{1F1E6}-\u{1F1FF}\u{2B50}\u{2B55}]/gu;

/** Strip emoji (they are drawn as images instead) and tidy punctuation, like the desktop UI. */
export function clean(s)
{
	if (s == null) return "";
	let t = String(s).replace(EMOJI_RE, "");
	t = t.replace(/−/g, "-").replace(/[—–]/g, "-").replace(/→/g, ">").replace(/…/g, "...")
		.replace(/[“”]/g, "\"").replace(/’/g, "'");
	return t.trim().replace(/\s{2,}/g, " ");
}

// ------------------------------------------------------------------ images

let emojiIndex = {};
let spriteIndex = { px: 192, ids: {} };
const imgCache = new Map();
/** Called when a lazily loaded image arrives, so the view can repaint. */
export let onImageLoad = () => { };
export function setImageListener(f) { onImageLoad = f; }

export async function loadIndexes()
{
	const [e, s] = await Promise.all([
		fetch("assets/emoji_index.json").then(r => r.json()),
		fetch("assets/sprites/index.json").then(r => r.json()),
	]);
	emojiIndex = e;
	spriteIndex = s;
}

/** An image by URL; returns the HTMLImageElement (it may still be loading: check .complete). */
export function image(url)
{
	let im = imgCache.get(url);
	if (!im)
	{
		im = new Image();
		im.decoding = "async";
		im.onload = () => onImageLoad();
		im.src = url;
		imgCache.set(url, im);
	}
	return im;
}

export function ready(im) { return im && im.complete && im.naturalWidth > 0; }

export function emojiUrl(e)
{
	if (!e) return null;
	let fn = emojiIndex[e];
	if (!fn) fn = emojiIndex[e + "\uFE0F"];
	if (!fn) fn = emojiIndex[e.replace(/\uFE0F/g, "")];
	return fn ? "assets/emoji/" + fn + ".png" : null;
}

export function emoji(e) { const u = emojiUrl(e); return u ? image(u) : null; }

export function cardImg(id) { const d = CARDS.get(id); return d ? emoji(d.em) : null; }
export function potionImg(id) { const p = POTS.get(id); return p ? emoji(p.em) : null; }
export function uiIcon(name) { return image("assets/ui/" + name + ".png"); }

// ------------------------------------------------------------------ creature sprites

export function hasArt(id) { return Object.prototype.hasOwnProperty.call(spriteIndex.ids, id); }
export function hovers(id) { return (spriteIndex.ids[id] || "").includes("h"); }
export function spritePx() { return spriteIndex.px; }

/** The art id for a creature in a given phase (shifting bosses). */
export function mobKey(id, phase)
{
	return phase != null && phase !== "green" && hasArt(id + "_" + phase) ? id + "_" + phase : id;
}

/** The sprite strip of a creature: [normal, blink, baby, baby blink], each px wide. */
export function strip(id) { return image("assets/sprites/" + (hasArt(id) ? id : "unknown") + ".png"); }

/** Draw frame (baby, blink) of a creature's strip into a box (contain-fit). */
export function drawSprite(ctx, id, baby, blink, x, y, w, h)
{
	const im = strip(id);
	if (!ready(im)) return false;
	const px = spriteIndex.px;
	const f = (baby && (spriteIndex.ids[id] || "").includes("b") ? 2 : 0) + (blink ? 1 : 0);
	ctx.drawImage(im, f * px, 0, px, px, x, y, w, h);
	return true;
}

const tints = new Map();

/** The sprite's silhouette in one colour (hit flashes, heal glows), as a canvas. */
export function tinted(id, baby, color)
{
	const key = id + "|" + baby + "|" + color;
	let c = tints.get(key);
	if (c) return c;
	const im = strip(id);
	if (!ready(im)) return null;
	const px = spriteIndex.px;
	c = document.createElement("canvas");
	c.width = px; c.height = px;
	const g = c.getContext("2d");
	drawSprite(g, id, baby, false, 0, 0, px, px);
	g.globalCompositeOperation = "source-in";
	g.fillStyle = color;
	g.fillRect(0, 0, px, px);
	tints.set(key, c);
	return c;
}

/** A boss's hatchling picture, as a small canvas element (for icons). */
export function petIcon(boss, size)
{
	const c = document.createElement("canvas");
	const d = window.devicePixelRatio || 1;
	c.width = Math.round(size * d); c.height = Math.round(size * d);
	c.style.width = size + "px"; c.style.height = size + "px";
	const paint = () => { const g = c.getContext("2d"); g.clearRect(0, 0, c.width, c.height); drawSprite(g, boss, true, false, 0, 0, c.width, c.height); };
	const im = strip(boss);
	if (ready(im)) paint(); else im.addEventListener("load", paint, { once: true });
	return c;
}

/** A creature's normal picture as a small canvas element. */
export function creatureIcon(id, size)
{
	const c = document.createElement("canvas");
	const d = window.devicePixelRatio || 1;
	c.width = Math.round(size * d); c.height = Math.round(size * d);
	c.style.width = size + "px"; c.style.height = size + "px";
	const paint = () => { const g = c.getContext("2d"); g.clearRect(0, 0, c.width, c.height); drawSprite(g, id, false, false, 0, 0, c.width, c.height); };
	const im = strip(id);
	if (ready(im)) paint(); else im.addEventListener("load", paint, { once: true });
	return c;
}

export function relicIcon(id, size)
{
	const r = RELICS.get(id);
	if (!r) return null;
	if (r.r === "P") return petIcon(r.boss, size);
	return imgEl(emojiUrl(r.em), size);
}

/** An <img> element for a URL, or an empty spacer. */
export function imgEl(url, size)
{
	const el = document.createElement(url ? "img" : "span");
	el.className = "ic";
	el.style.width = size + "px";
	el.style.height = size + "px";
	if (url) { el.src = url; el.alt = ""; el.draggable = false; }
	return el;
}
