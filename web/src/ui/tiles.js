// Canvas-painted pieces of the UI: creatures with their animations, cards, enemy and partner
// panels, the map. A port of the desktop game's Tiles class (Java2D) to the canvas 2D API.
import { Engine } from "../game/engine.js";
import { CARDS, CLASSES, RELICS, STATUS, EN } from "../game/defs.js";
import { C, font, rarity, clsColor, clean, emoji, ready, drawSprite, tinted, hovers, mobKey } from "./assets.js";

// ------------------------------------------------------------------ live canvases

const live = new Set();

/**
 * A canvas of w x h CSS pixels painted by paint(ctx, w, h). Live canvases repaint every animation
 * frame while they are in the document; others repaint when images finish loading.
 */
export function canvasEl(w, h, paint, opts = {})
{
	const c = document.createElement("canvas");
	c.className = "cv" + (opts.cls ? " " + opts.cls : "");
	c.style.width = w + "px";
	c.style.height = h + "px";
	const d = Math.min(3, window.devicePixelRatio || 1);
	c.width = Math.round(w * d);
	c.height = Math.round(h * d);
	c._paint = () =>
	{
		const g = c.getContext("2d");
		g.setTransform(d, 0, 0, d, 0, 0);
		g.clearRect(0, 0, w, h);
		g.imageSmoothingEnabled = true;
		g.imageSmoothingQuality = "high";
		paint(g, w, h);
	};
	if (opts.onTap)
	{
		c.classList.add("tap");
		c.addEventListener("click", (e) =>
		{
			const r = c.getBoundingClientRect();
			opts.onTap(e.clientX - r.left, e.clientY - r.top, e);
		});
	}
	if (opts.title) c.title = opts.title;
	if (opts.label) { c.setAttribute("role", "button"); c.setAttribute("aria-label", opts.label); }
	c._live = !!opts.live;
	live.add(c);
	c._paint();
	return c;
}

/** Repaint canvases: live ones always, the rest only when asked (images loaded). */
export function repaintCanvases(all)
{
	for (const c of live)
	{
		if (!c.isConnected) { if (c._mounted) live.delete(c); continue; }
		c._mounted = true;
		if (all || c._live) c._paint();
	}
}

/** Forget canvases that left the document (after a rebuild). */
export function sweepCanvases()
{
	for (const c of live) if (!c.isConnected) live.delete(c);
}

// ------------------------------------------------------------------ drawing helpers

export function rr(g, x, y, w, h, arc)
{
	const r = Math.max(0, Math.min(arc / 2, w / 2, h / 2));
	g.beginPath();
	g.moveTo(x + r, y);
	g.arcTo(x + w, y, x + w, y + h, r);
	g.arcTo(x + w, y + h, x, y + h, r);
	g.arcTo(x, y + h, x, y, r);
	g.arcTo(x, y, x + w, y, r);
	g.closePath();
}

function fillRR(g, x, y, w, h, arc, style) { rr(g, x, y, w, h, arc); g.fillStyle = style; g.fill(); }
function strokeRR(g, x, y, w, h, arc, style, lw = 1) { rr(g, x + .5, y + .5, w, h, arc); g.strokeStyle = style; g.lineWidth = lw; g.stroke(); }

function asc(size) { return Math.round(size * .93); }
function lineH(size) { return Math.round(size * 1.24); }

/** Draw an image contain-fitted and centred in a box. */
export function img(g, im, x, y, w, h)
{
	if (!im) return;
	let iw, ih;
	if (im instanceof HTMLCanvasElement) { iw = im.width; ih = im.height; }
	else { if (!ready(im)) return; iw = im.naturalWidth; ih = im.naturalHeight; }
	const s = Math.min(w / iw, h / ih);
	const dw = iw * s, dh = ih * s;
	g.drawImage(im, x + (w - dw) / 2, y + (h - dh) / 2, dw, dh);
}

export function shadowText(g, s, x, y, color)
{
	g.fillStyle = "#000";
	g.fillText(s, x + 1, y + 1);
	g.fillStyle = color;
	g.fillText(s, x, y);
}

/** Word-wrap coloured segments [{t, c, b}] into a box. Returns the height used. */
export function wrap(g, segs, size, x, y, w, maxH, center, draw)
{
	const fn = font(size), fb = font(size, true);
	const lines = [];
	let cur = [], cw = 0;
	for (const s of segs)
	{
		const words = s.t.split(/(?<= )/);
		g.font = s.b ? fb : fn;
		for (let word of words)
		{
			if (word === "") continue;
			let ww = g.measureText(word).width;
			if (cw + g.measureText(word.trim()).width > w && cw > 0)
			{
				lines.push(cur);
				cur = [];
				cw = 0;
				word = word.replace(/^ +/, "");
				ww = g.measureText(word).width;
			}
			cur.push({ t: word, c: s.c, b: s.b, w: ww });
			cw += ww;
		}
	}
	if (cur.length) lines.push(cur);
	const lh = lineH(size) - 1;
	const total = lines.length * lh;
	if (!draw) return total;
	g.textBaseline = "alphabetic";
	let yy = y + asc(size);
	for (const line of lines)
	{
		if (yy - asc(size) + lh > y + maxH + 2) break;
		let lw = 0;
		for (const o of line) lw += o.w;
		let xx = center ? x + (w - lw) / 2 : x;
		for (const o of line)
		{
			g.font = o.b ? fb : fn;
			g.fillStyle = o.c;
			g.fillText(o.t, xx, yy);
			xx += o.w;
		}
		yy += lh;
	}
	return total;
}

function longestWord(g, s, size, bold)
{
	g.font = font(size, bold);
	let m = 0;
	for (const w of s.split(" ")) m = Math.max(m, g.measureText(w).width);
	return m;
}

function ellipsize(g, s, max)
{
	while (g.measureText(s).width > max && s.length > 4) s = s.substring(0, s.length - 2) + ".";
	return s;
}

// ------------------------------------------------------------------ creature animation

const seeds = new WeakMap();
const born = new WeakMap();
let seedN = 1;

function seedOf(key, id)
{
	if (key == null) { let h = 0; for (const ch of id) h = (h * 31 + ch.charCodeAt(0)) | 0; return h; }
	let s = seeds.get(key);
	if (s == null) { s = (seedN++ * 2654435761) | 0; seeds.set(key, s); }
	return s;
}

const mod = (a, b) => ((a % b) + b) % b;

function age(fl, kind, now)
{
	let best = Infinity;
	if (fl) for (const f of fl) if (f.kind === kind && now >= f.t0) best = Math.min(best, now - f.t0);
	return best;
}

function easeOutBack(t) { const c = 1.9; t -= 1; return 1 + (c + 1) * t * t * t + c * t * t; }

/**
 * Draw a creature with its idle and reaction animation, standing on the bottom of the box.
 * facing is +1 for creatures that attack downward (enemies) and -1 for the partner.
 */
export function creature(g, id, baby, x, y, size, key, fl, facing, act)
{
	const now = Date.now();
	const seed = seedOf(key, id);
	const ph = mod(seed, 997) / 997 * Math.PI * 2;
	const t = now / 1000;
	const hover = hovers(id);
	let sx = 1, sy = 1, dx = 0, dy = 0, rot = 0;
	const br = Math.sin(t * (hover ? 2.6 : 2.2) + ph);
	if (hover) { dy = br * size * .045; rot = Math.sin(t * 1.3 + ph) * .03; }
	else { sy = 1 + br * .03; sx = 1 - br * .015; }
	if (key != null && typeof key === "object")
	{
		let b = born.get(key);
		if (b == null) { b = now; born.set(key, b); }
		const p = (now - b) / 380;
		if (p < 1) { const e = Math.max(0, easeOutBack(p)); sx *= e; sy *= e; }
	}
	const atk = age(fl, act, now);
	if (atk < 460)
	{
		const p = atk / 460;
		if (p < .22) { const q = p / .22; sy *= 1 - .12 * q; sx *= 1 + .1 * q; }
		else
		{
			const q = (p - .22) / .78, hop = Math.sin(q * Math.PI);
			dy += facing * hop * size * .16 - hop * size * .08;
			sy *= 1 + .1 * hop; sx *= 1 - .07 * hop;
			rot += facing * hop * .06;
		}
	}
	const hit = age(fl, "hit", now);
	if (hit < 400)
	{
		const k = 1 - hit / 400;
		dx += Math.sin(hit / 15) * size * .07 * k;
		dy += -facing * size * .05 * k;
		sx *= 1 + .08 * k; sy *= 1 - .08 * k;
	}
	const period = 2600 + mod(seed * 31, 2600);
	const blink = hit > 400 && mod(now + seed * 131, period) < 150;
	const w = size * sx, h = size * sy;
	g.save();
	g.translate(x + size / 2 + dx, y + size * .95 + dy);
	g.rotate(rot);
	g.translate(-w / 2, -h * .95);
	drawSprite(g, id, baby, blink, 0, 0, w, h);
	if (hit < 240)
	{
		const tc = tinted(id, baby, "#ffffff");
		if (tc) { g.globalAlpha = .85 * (1 - hit / 240); g.drawImage(tc, 0, 0, w, h); g.globalAlpha = 1; }
	}
	const heal = age(fl, "heal", now);
	if (heal < 700)
	{
		const tc = tinted(id, baby, "#7dffa0");
		if (tc) { g.globalAlpha = Math.max(0, .5 * Math.sin(heal / 700 * Math.PI)); g.drawImage(tc, 0, 0, w, h); g.globalAlpha = 1; }
	}
	g.restore();
	if (heal < 700) sparkles(g, x + size / 2, y + size, size, heal / 700, [157, 255, 176]);
	const blk = age(fl, "blk", now);
	if (blk < 600) shieldRing(g, x + size / 2, y + size * .55, size, blk / 600);
}

function sparkles(g, cx, by, size, p, c)
{
	for (let i = 0; i < 5; i++)
	{
		const q = (p + i * .17) % 1;
		const sx = cx + Math.sin(i * 2.3) * size * .32, sy = by - q * size * .9;
		const a = Math.sin(q * Math.PI) * .9;
		const r = 2 + (i % 2) * 1.5;
		g.fillStyle = `rgba(${c[0]},${c[1]},${c[2]},${a})`;
		g.beginPath();
		g.moveTo(sx, sy - r * 2); g.lineTo(sx + r * .5, sy - r * .5); g.lineTo(sx + r * 2, sy); g.lineTo(sx + r * .5, sy + r * .5);
		g.lineTo(sx, sy + r * 2); g.lineTo(sx - r * .5, sy + r * .5); g.lineTo(sx - r * 2, sy); g.lineTo(sx - r * .5, sy - r * .5);
		g.closePath();
		g.fill();
	}
}

function shieldRing(g, cx, cy, size, p)
{
	const r = size * (.38 + .14 * p);
	g.beginPath();
	for (let i = 0; i < 6; i++)
	{
		const a = Math.PI / 6 + i * Math.PI / 3;
		if (i === 0) g.moveTo(cx + Math.cos(a) * r, cy + Math.sin(a) * r); else g.lineTo(cx + Math.cos(a) * r, cy + Math.sin(a) * r);
	}
	g.closePath();
	const al = .78 * (1 - p);
	g.fillStyle = `rgba(90,184,255,${al / 4})`;
	g.fill();
	g.strokeStyle = `rgba(150,215,255,${al})`;
	g.lineWidth = 2;
	g.stroke();
}

/** Title-screen row of partners that idle, blink and take turns hopping. */
export function creatureStrip(ids, size, width)
{
	const keys = ids.map(() => ({}));
	return canvasEl(width, size + 10, (g, w) =>
	{
		const total = ids.length * (size + 8) - 8, x0 = (w - total) / 2;
		const now = Date.now();
		for (let i = 0; i < ids.length; i++)
		{
			const cyc = mod(now - i * 1333, 4000);
			const fl = cyc < 460 ? [{ text: "", kind: "atk", t0: now - cyc }] : [];
			creature(g, ids[i], false, x0 + i * (size + 8), 4, size, keys[i], fl, -1, "atk");
		}
	}, { live: true });
}

// ------------------------------------------------------------------ cards

const TYPE_N = { atk: "Attack", skl: "Skill", pow: "Power", sts: "Status", crs: "Curse" };
export function typeName(t) { return TYPE_N[t] || t; }

/** Card text with live numbers (green when boosted, red when reduced). */
export function cardSegs(eng, c, base)
{
	const d = c.def();
	const x = clean(Engine.ctext(c));
	const v = Engine.cval(c);
	const isLive = eng.cb != null && !eng.cb.over && eng.run != null;
	const t = isLive && Engine.ctg(c) === "enemy" ? eng.curTarget() : null;
	const out = [];
	const re = /\{(\w+)\}/g;
	let last = 0, m;
	while ((m = re.exec(x)) !== null)
	{
		if (m.index > last) out.push({ t: x.substring(last, m.index), c: base, b: false });
		const k = m[1];
		const val = v.get(k);
		if (val == null) { out.push({ t: m[0], c: base, b: false }); last = re.lastIndex; continue; }
		let nv = val;
		if (isLive && k.startsWith("d") && d.t === "atk" && !d.nomod) nv = eng.calcDmg(val, c, Engine.ctg(c) === "all" ? null : t, null);
		else if (isLive && k.startsWith("b")) nv = eng.blockVal(val);
		out.push({ t: String(nv), c: nv > val ? "#5dff5d" : nv < val ? "#ff6a6a" : "#ffffff", b: true });
		last = re.lastIndex;
	}
	if (last < x.length) out.push({ t: x.substring(last), c: base, b: false });
	return out;
}

/** Plain card text with its numbers filled in. */
export function plainText(c)
{
	const v = Engine.cval(c);
	return Engine.ctext(c).replace(/\{(\w+)\}/g, (_, k) => String(v.getOrDefault(k, 0)));
}

export function styleEmoji(st)
{
	switch (st)
	{
		case "melee": return "🐾";
		case "ranged": return "🍃";
		case "magic": return "🌙";
		case "fire": return "🔥";
		case "adaptive": return "🎯";
		default: return "💥";
	}
}

export function fxEmoji(a)
{
	switch (a)
	{
		case "blk": case "blkall": return "🛡️";
		case "buff": case "buffall": return "⬆️";
		case "deb": return "⬇️";
		case "heal": case "healall": case "healboss": return "💚";
		case "summon": case "revive": return "✨";
		case "card": return "🃏";
		case "steal": return "💰";
		case "drainpp": case "disprot": return "💞";
		case "zphase": return "🌀";
		default: return null;
	}
}

function costBubble(g, x, y, cs, cost, green, size)
{
	const gr = g.createLinearGradient(0, y, 0, y + cs);
	gr.addColorStop(0, "#ffe28a"); gr.addColorStop(1, "#b06208");
	g.beginPath(); g.arc(x + cs / 2, y + cs / 2, cs / 2, 0, Math.PI * 2);
	g.fillStyle = gr; g.fill();
	g.strokeStyle = "#000"; g.lineWidth = 1; g.stroke();
	g.font = font(size, true);
	const s = String(cost);
	const tw = g.measureText(s).width;
	shadowText(g, s, x + (cs - tw) / 2, y + cs / 2 + asc(size) / 2 - 1, green ? "#7dff7d" : "#ffffff");
}

/**
 * A full card. opts: sel, dim, big, price, sale, sold. Width and height are the tile size.
 */
export function paintCard(g, w, h0, eng, c, o = {})
{
	const d = c.def();
	const h = h0 - (o.price != null ? 16 : 0);
	const pad = 3;
	const rc = c.perm ? C.GOLD : rarity(d.r);
	const cc = c.perm ? "#3a1d5c" : clsColor(d.cls);
	const gr = g.createLinearGradient(0, 0, 0, h);
	gr.addColorStop(0, cc); gr.addColorStop(1, "#15122a");
	fillRR(g, pad, pad, w - pad * 2, h - pad * 2, 10, gr);
	rr(g, pad, pad, w - pad * 2 - 1, h - pad * 2 - 1, 10);
	g.lineWidth = o.sel ? 3 : 2;
	g.strokeStyle = o.sel ? C.YELLOW : rc;
	g.stroke();
	if (c.perm) strokeRR(g, pad + 2, pad + 2, w - pad * 2 - 5, h - pad * 2 - 5, 8, C.PURPLE, 1);
	const scale = w / 100;
	const cost = Engine.ccost(c);
	// name
	const nmText = clean(Engine.cname(c));
	const name = [{ t: nmText, c: c.perm ? "#ffe08a" : c.up ? "#7dff7d" : C.TEXT, b: true }];
	const ny = pad + 3, nx = 22 * scale, nw = w - nx - pad - 4;
	let nfs = 11 * scale;
	while (nfs > 8 && (longestWord(g, nmText, nfs, true) > nw || wrap(g, name, nfs, nx, ny, nw, 30, true, false) > 2 * lineH(nfs))) nfs -= .5;
	const nh = wrap(g, name, nfs, nx, ny, nw, 30 * scale, true, true);
	// art
	const artTop = ny + Math.max(nh, lineH(nfs)) + 1;
	const artH = 38 * scale;
	img(g, emoji(d.em), w / 2 - artH / 2, artTop, artH, artH);
	if (d.t === "atk" && d.st !== "none") img(g, emoji(styleEmoji(d.st)), w - pad - 18 * scale, artTop + artH - 14 * scale, 14 * scale, 14 * scale);
	// type + badges
	const ty = artTop + artH + 2;
	const tfs = 9.5 * scale;
	g.font = font(tfs);
	let tl = typeName(d.t);
	if (Engine.cex(c)) tl += " · Exhaust";
	if (Engine.cret(c)) tl += " · Retain";
	g.fillStyle = C.DIM;
	g.fillText(tl, (w - g.measureText(tl).width) / 2, ty + asc(tfs));
	let by = ty + lineH(tfs);
	const badges = [];
	if (Engine.cspec(c) > 0) badges.push(["SURGE " + Engine.cspec(c) + "%", "#1a6a8a"]);
	const rn = eng.cb != null ? eng.crn(c) : Engine.crnBase(c);
	if (rn > 0) badges.push([rn + " mote" + (rn > 1 ? "s" : ""), "#5a3a8a"]);
	if (d.pp > 0) badges.push([d.pp + " bond", "#8a2a5a"]);
	if (badges.length)
	{
		let bw = 0;
		for (const b of badges) bw += g.measureText(b[0]).width + 8;
		let bx = (w - bw) / 2;
		for (const b of badges)
		{
			const sw = g.measureText(b[0]).width + 6;
			fillRR(g, bx, by, sw, lineH(tfs), 6, b[1]);
			g.fillStyle = "#fff";
			g.fillText(b[0], bx + 3, by + asc(tfs));
			bx += sw + 2;
		}
		by += lineH(tfs) + 1;
	}
	// description, shrinking to fit
	const dx = pad + 5, dw = w - pad * 2 - 10, dh = h - pad - 4 - by;
	const segs = cardSegs(eng, c, C.TEXT);
	let fs = 11.5 * scale;
	while (fs > 8.5 && wrap(g, segs, fs, dx, by, dw, dh, true, false) > dh) fs -= .5;
	wrap(g, segs, fs, dx, by, dw, dh, true, true);
	if (cost >= 0) costBubble(g, 1, 1, 20 * scale, cost, c.up && d.uc != null, 13 * scale);
	if (c.perm)
	{
		g.beginPath(); g.arc(w - 10, h - 10, 7, 0, Math.PI * 2); g.fillStyle = C.GOLD; g.fill();
		g.fillStyle = "#3a1d5c"; g.font = font(10, true); g.fillText("*", w - 13, h - 5);
	}
	if (o.dim) fillRR(g, pad, pad, w - pad * 2, h - pad * 2, 10, "rgba(0,0,0,.47)");
	if (o.price != null)
	{
		g.font = font(11, true);
		const s = o.sold ? "Sold" : o.price + " coins" + (o.sale ? " (sale)" : "");
		shadowText(g, s, (w - g.measureText(s).width) / 2, h0 - 3, o.sold ? C.DIM : o.sale ? C.GREEN : C.YELLOW);
	}
}

export function cardTile(eng, c, o = {}, onTap = null)
{
	const w = o.big ? 150 : o.w || 100, h = (o.big ? 214 : Math.round((o.w || 100) * 1.52)) + (o.price != null ? 16 : 0);
	return canvasEl(w, h, (g) => paintCard(g, w, h, eng, c, o), { onTap: onTap ? () => onTap() : null, label: clean(Engine.cname(c)), cls: "card" + (o.sel ? " sel" : "") });
}

/** Compact one-row card (phone hand and lists). */
export function paintCardRow(g, w, h0, eng, c, o = {})
{
	const d = c.def();
	const h = h0 - 2;
	const gr = g.createLinearGradient(0, 0, w, 0);
	gr.addColorStop(0, c.perm ? "#3a1d5c" : clsColor(d.cls)); gr.addColorStop(1, "#15122a");
	fillRR(g, 0, 0, w - 1, h, 8, gr);
	rr(g, 1, 1, w - 3, h - 2, 8);
	g.lineWidth = o.sel ? 2.5 : 1.5;
	g.strokeStyle = o.sel ? C.YELLOW : c.perm ? C.GOLD : rarity(d.r);
	g.stroke();
	const cost = Engine.ccost(c);
	if (cost >= 0) costBubble(g, 5, 5, 22, cost, c.up && d.uc != null, 14);
	img(g, emoji(d.em), 6, 29, 20, 20);
	const tx = 33, tw = w - tx - 6;
	g.font = font(13.5, true);
	const nm = clean(Engine.cname(c));
	shadowText(g, nm, tx, 17, c.perm ? "#ffe08a" : c.up ? "#7dff7d" : C.TEXT);
	let tag = "";
	if (Engine.cspec(c) > 0) tag += " " + Engine.cspec(c) + "% surge";
	const rn = eng.cb != null ? eng.crn(c) : Engine.crnBase(c);
	if (rn > 0) tag += " " + rn + " mote" + (rn > 1 ? "s" : "");
	if (d.pp > 0) tag += " " + d.pp + " bond";
	const nmW = g.measureText(nm).width;
	if (tag)
	{
		g.font = font(10.5, true);
		g.fillStyle = C.CYAN;
		g.fillText(tag.trim(), tx + nmW + 6, 17);
	}
	if (d.t === "atk" && d.st !== "none") img(g, emoji(styleEmoji(d.st)), w - 22, 4, 16, 16);
	const segs = cardSegs(eng, c, "#ddd6f4");
	const dh = h - 24;
	let fs = 13;
	while (fs > 10 && wrap(g, segs, fs, tx, 22, tw, dh, false, false) > dh) fs -= .5;
	wrap(g, segs, fs, tx, 22, tw, dh, false, true);
	if (o.dim) fillRR(g, 0, 0, w - 1, h, 8, "rgba(0,0,0,.47)");
}

/** Height a card row needs to show all of its text at a width. */
export function cardRowHeight(eng, c, w, sel)
{
	const m = document.createElement("canvas").getContext("2d");
	const segs = cardSegs(eng, c, "#ddd6f4");
	const need = wrap(m, segs, 13, 33, 22, w - 39, 999, false, false);
	return Math.max(sel ? 66 : 52, 28 + need);
}

export function cardRow(eng, c, w, o = {}, onTap = null)
{
	const h = cardRowHeight(eng, c, w, o.sel);
	return canvasEl(w, h, (g) => paintCardRow(g, w, h, eng, c, o), { onTap: onTap ? () => onTap() : null, label: clean(Engine.cname(c)), cls: "cardrow" + (o.sel ? " sel" : "") });
}

// ------------------------------------------------------------------ hp bar & statuses

export function hpBar(g, x, y, w, h, hp, max, block)
{
	g.fillStyle = C.HP_BG; g.fillRect(x, y, w, h);
	g.fillStyle = C.HP; g.fillRect(x, y, w * Math.max(0, Math.min(1, hp / Math.max(1, max))), h);
	g.strokeStyle = "#000"; g.lineWidth = 1; g.strokeRect(x + .5, y + .5, w - 1, h - 1);
	const fs = h >= 15 ? 12 : 10.5;
	g.font = font(fs, true);
	const s = Math.max(0, hp) + "/" + max;
	shadowText(g, s, x + (w - g.measureText(s).width) / 2, y + h / 2 + asc(fs) / 2 - 1, "#fff");
	if (block > 0)
	{
		const b = String(block);
		const bw = g.measureText(b).width + 10;
		fillRR(g, x - 5, y - 2, bw, h + 4, 6, "#3f81b2");
		g.fillStyle = "#fff";
		g.fillText(b, x, y + h / 2 + asc(fs) / 2 - 1);
	}
}

const NO_VALUE = ["flying", "rootguard", "evade", "barrier", "fireproof", "antidote", "secondwind", "pureblood", "ward", "prism"];

export function statusRow(g, st, x, y, maxW)
{
	let xx = x, yy = y;
	g.font = font(11, true);
	for (const [k, val] of st)
	{
		const sd = STATUS.get(k);
		if (sd == null || val === 0) continue;
		const v = NO_VALUE.includes(k) ? "" : String(val);
		const cw = 18 + (v === "" ? 0 : g.measureText(v).width + 3);
		if (xx + cw > x + maxW) { xx = x; yy += 19; }
		fillRR(g, xx, yy, cw, 18, 6, sd.bad || val < 0 ? "#5a1a1a" : "#2a3a2a");
		img(g, emoji(sd.em), xx + 1, yy + 1, 16, 16);
		if (v) shadowText(g, v, xx + 18, yy + 13, "#fff");
		xx += cw + 2;
	}
	return yy + 19 - y;
}

/** Floating numbers and words above a target. */
export function floats(g, fl, cx, cy)
{
	const now = Date.now();
	let i = 0;
	for (const f of fl)
	{
		if (f.kind === "atk") continue;
		const t = (now - f.t0) / 1100;
		if (t < 0 || t > 1) continue;
		const alpha = 1 - t * t;
		const yy = cy - t * 26 - (i % 3) * 14;
		const col = { hit: [255, 70, 70], heal: [90, 255, 90], blk: [120, 180, 255], pp: [120, 220, 255], mv: [255, 230, 120] }[f.kind] || [220, 220, 220];
		const s = clean(f.text);
		const em = s === "" ? emoji(f.text) : null;
		if (em)
		{
			g.globalAlpha = alpha;
			img(g, em, cx - 10, yy - 16, 20, 20);
			g.globalAlpha = 1;
		}
		else if (s !== "")
		{
			g.font = f.kind === "mv" ? font(12, true) : font(18, true);
			const x = cx - g.measureText(s).width / 2;
			g.fillStyle = `rgba(0,0,0,${alpha})`;
			g.fillText(s, x + 1, yy + 1);
			g.fillStyle = `rgba(${col[0]},${col[1]},${col[2]},${alpha})`;
			g.fillText(s, x, yy);
		}
		i++;
	}
}

// ------------------------------------------------------------------ enemy panel

export function enemyTile(eng, e, target, fl, width, compact, onTap)
{
	const mini = width < 230;
	const h = e.dead ? 32 : mini ? 108 : compact ? 112 : 128;
	const sp = e.dead ? 24 : mini ? 58 : compact ? 76 : 92;
	return canvasEl(width, h, (g, w) =>
	{
		fillRR(g, 0, 0, w - 1, h - 1, 8, e.dead ? "#1a1630" : C.PANEL);
		rr(g, .5, .5, w - 2, h - 2, 8);
		g.strokeStyle = target && !e.dead ? C.ORANGE : C.EDGE;
		g.lineWidth = target && !e.dead ? 2 : 1;
		g.stroke();
		if (e.dead)
		{
			g.globalAlpha = .3;
			drawSprite(g, mobKey(e.id, e.phase), false, false, 4, 4, sp, sp);
			g.globalAlpha = 1;
		}
		else creature(g, mobKey(e.id, e.phase), false, 2, mini ? 22 : h - 28 - sp, sp, e, fl, 1, "mv");
		const tx = sp + (mini ? 4 : 8), tw = w - tx - 6;
		g.font = font(mini ? 12.5 : 13.5, true);
		const nm = ellipsize(g, clean(e.n), tw);
		shadowText(g, nm, tx, 17, e.dead ? C.DIM : e.boss ? C.ORANGE : e.elite ? "#ffb0ff" : C.TEXT);
		if (e.dead)
		{
			g.fillStyle = C.DIM;
			g.font = font(12);
			g.fillText("Defeated", Math.min(w - 60, tx + g.measureText(nm).width + 12), 17);
			return;
		}
		hpBar(g, tx + 4, 23, tw - 4, 15, e.hp, e.max, e.block);
		if (mini) g.font = font(11, true);
		let yy = 42;
		if (e.eprot != null)
		{
			g.font = font(11, true);
			g.fillStyle = C.CYAN;
			g.fillText("Protecting " + e.eprot, tx, yy + 10);
			yy += 14;
		}
		statusRow(g, e.st, tx, yy, tw);
		// intent
		const iy = h - 24;
		let ix = 7;
		fillRR(g, 4, iy - 2, w - 8, 22, 6, "#1a1630");
		if (e.has("stun"))
		{
			g.font = font(12, true);
			shadowText(g, "Stunned", ix + 4, iy + 13, C.YELLOW);
		}
		else
		{
			const mv = e.def.moves.get(e.intent);
			if (mv != null)
			{
				const seen = new Set();
				for (const f of mv.fx)
				{
					if (f.a === "atk")
					{
						const r = eng.enemyHit(e, f);
						img(g, emoji(styleEmoji(f.st)), ix, iy, 17, 17);
						ix += 18;
						const s = r.d + (f.h > 1 ? "x" + f.h : "");
						g.font = font(13, true);
						shadowText(g, s, ix, iy + 13, r.note === "prot" || r.note === "frozen" ? C.CYAN : "#ff7070");
						ix += g.measureText(s).width + 5;
					}
					else
					{
						const em = fxEmoji(f.a);
						if (em != null && !seen.has(em)) { seen.add(em); img(g, emoji(em), ix, iy, 17, 17); ix += 19; }
					}
				}
				g.font = font(11);
				const room = w - ix - 10;
				const mn = ellipsize(g, clean(mv.n), room);
				if (room > 20) { g.fillStyle = C.DIM; g.fillText(mn, ix + 2, iy + 13); }
			}
		}
		floats(g, fl, sp / 2 + 4, 52);
	}, { live: !e.dead, onTap: () => onTap(), label: clean(e.n) });
}

// ------------------------------------------------------------------ partner panel

export function heroTile(eng, fl, width)
{
	const h = 92;
	return canvasEl(width, h, (g, w) =>
	{
		const r = eng.run, cb = eng.cb;
		if (!r || !cb) return;
		const p = cb.p;
		const gr = g.createLinearGradient(0, 0, 0, h);
		gr.addColorStop(0, "#2f5a6a"); gr.addColorStop(1, "#263a5a");
		fillRR(g, 0, 0, w - 1, h - 1, 8, gr);
		strokeRR(g, 0, 0, w - 2, h - 2, 8, C.EDGE);
		creature(g, "hero_" + r.cls, false, 4, 4, 60, cb, fl, -1, "atk");
		let pet = null;
		for (const rl of r.relics) if (rl.startsWith("pet_")) pet = RELICS.get(rl).boss;
		if (pet != null) creature(g, pet, true, 44, 40, 28, r, fl, -1, "atk");
		const tx = 74, tw = w - tx - 6;
		g.font = font(13.5, true);
		shadowText(g, CLASSES.get(r.cls).partner + " & you", tx, 16, C.TEXT);
		hpBar(g, tx + 4, 22, tw - 4, 15, r.hp, r.maxHp, p.block);
		statusRow(g, p.st, tx, 41, tw);
		g.font = font(12, true);
		let rx = 7;
		const ry = h - 9;
		const parts = [["Energy " + p.energy + "/" + eng.maxEnergy(), C.YELLOW], ["Surge " + p.spec + "%", "#7ae8ff"]];
		if (r.cls === "M" || p.runes > 0) parts.push(["Motes " + p.runes, "#d0a8ff"]);
		for (const [s, col] of parts) { shadowText(g, s, rx, ry, col); rx += g.measureText(s).width + 9; }
		const inc = eng.incoming();
		if (inc > 0 && rx < w - 44)
		{
			const s = "In " + inc;
			shadowText(g, s, w - g.measureText(s).width - 7, ry, inc > p.block ? "#ff7070" : C.BLOCK);
		}
		floats(g, fl, 34, 36);
	}, { live: true });
}

// ------------------------------------------------------------------ map

export function nodeEmoji(t)
{
	switch (t)
	{
		case "monster": return "🐾";
		case "elite": return "💢";
		case "rest": return "🏕️";
		case "shop": return "🏪";
		case "treasure": return "🎁";
		case "boss": return "👑";
		default: return "❓";
	}
}

export function nodeName(t)
{
	switch (t)
	{
		case "monster": return "Wild creature";
		case "elite": return "Alpha";
		case "rest": return "Campfire";
		case "shop": return "Trading Post";
		case "treasure": return "Supply cache";
		case "boss": return "Boss";
		default: return "Random event";
	}
}

export function mapCanvas(eng, width, onNode)
{
	const ROW_H = 46;
	const r = eng.run;
	const h = (r.map.rows + 1) * ROW_H + 44;
	const pos = new Map();
	const place = (w) =>
	{
		pos.clear();
		const mx = 22;
		for (const [k, n] of r.map.nodes)
		{
			const boss = k === "boss";
			pos.set(k, [boss ? w / 2 : mx + (w - mx * 2) * n.c / 6, boss ? 28 : h - 26 - n.r * ROW_H]);
		}
	};
	place(width);
	let focus = h;
	for (const k of eng.availNodes()) { const p = pos.get(k); if (p) focus = Math.min(focus, p[1]); }
	const tints = [["#3a7a5a", "#22483a"], ["#3a7a5a", "#22483a"], ["#2a5a44", "#1a3328"], ["#4a6a9a", "#263a5a"], ["#7a3a3a", "#3a1a24"], ["#3a3a7a", "#1a1640"]];
	const cv = canvasEl(width, h, (g, w) =>
	{
		const tc = tints[Math.max(0, Math.min(5, r.act))];
		const gr = g.createLinearGradient(0, 0, 0, h);
		gr.addColorStop(0, tc[0]); gr.addColorStop(1, tc[1]);
		fillRR(g, 0, 0, w - 1, h - 1, 12, gr);
		const av = eng.availNodes();
		for (const [k, n] of r.map.nodes)
		{
			const a0 = pos.get(k);
			for (const nx of n.next)
			{
				const b = pos.get(nx);
				if (!b) continue;
				const walked = r.visited.contains(k) && (r.visited.contains(nx) || nx === r.pos);
				g.beginPath();
				g.moveTo(a0[0], a0[1]); g.lineTo(b[0], b[1]);
				g.lineWidth = walked ? 3 : 1.5;
				g.setLineDash(walked ? [] : [4, 4]);
				g.lineCap = "round";
				g.strokeStyle = walked ? C.ORANGE : "rgba(255,255,255,.43)";
				g.stroke();
			}
		}
		g.setLineDash([]);
		const t = Date.now();
		for (const [k, n] of r.map.nodes)
		{
			const pp = pos.get(k);
			const boss = k === "boss";
			const rad = boss ? 22 : 14;
			const avail = av.includes(k), visited = r.visited.contains(k), here = k === r.pos;
			g.beginPath(); g.arc(pp[0], pp[1], rad, 0, Math.PI * 2);
			g.fillStyle = visited ? "#5a5288" : "#f4f0ff"; g.fill();
			if (avail)
			{
				const pulse = .5 + .5 * Math.sin(t / 250);
				g.beginPath(); g.arc(pp[0], pp[1], rad + 3, 0, Math.PI * 2);
				g.lineWidth = 3; g.strokeStyle = `rgba(255,217,77,${.5 + pulse * .5})`; g.stroke();
			}
			else
			{
				g.lineWidth = 1; g.strokeStyle = here ? C.ORANGE : C.EDGE; g.stroke();
			}
			const bob = boss ? Math.round(Math.sin(t / 420) * 2) : avail ? Math.round(-Math.abs(Math.sin(t / 300 + pp[0] * .05)) * 2) : 0;
			if (!visited || here || boss)
			{
				if (boss) drawSprite(g, mobKey(r.boss.get(0), null), false, false, pp[0] - rad + 2, pp[1] - rad + 2 + bob, rad * 2 - 4, rad * 2 - 4);
				else img(g, emoji(nodeEmoji(n.type)), pp[0] - rad + 3, pp[1] - rad + 3 + bob, rad * 2 - 6, rad * 2 - 6);
			}
			else { g.fillStyle = C.DIM; g.font = font(13, true); g.fillText("x", pp[0] - 4, pp[1] + 5); }
		}
	}, {
		live: true,
		onTap: (x, y) =>
		{
			let best = null, bd = 1e9;
			for (const k of eng.availNodes())
			{
				const p = pos.get(k);
				if (!p) continue;
				const d = Math.hypot(x - p[0], y - p[1]);
				if (d < (k === "boss" ? 34 : 26) && d < bd) { bd = d; best = k; }
			}
			if (best) onNode(best);
		},
	});
	cv._focusY = focus;
	return cv;
}

export { EN, CARDS };
