// Static definitions (cards, enemies, relics, supplies, classes), ported from Defs.java.
// The Java builders share names with the fields they set, so here C() and E() return a
// separate builder object and store the plain definition in CARDS / EN.
import { JMap } from "../java.js";

// ---------------- values ----------------
export class V
{
	constructor(m) { this.m = m; }
	g(k) { const x = this.m.get(k); return x == null ? 0 : x; }
	raw(k) { return this.m.get(k); }
}

// ---------------- cards ----------------
export class CardDef
{
	constructor(id)
	{
		this.id = id;
		this.n = this.un = this.cls = this.t = this.r = this.x = this.ux = this.tg = this.utg = this.st = null;
		this.em = "";
		this.c = 0;
		this.uc = this.uspec = this.urn = null;
		this.spec = this.rn = this.pp = 0;
		this.ex = this.ret = this.uret = this.inn = this.uinn = this.nomod = this.unplay = this.eth = false;
		this.uex = null;
		this.v = new JMap();
		this.u = new JMap();
		this.f = null;
	}
}

class CardBuilder
{
	constructor(d) { this.d = d; }
	n(s) { this.d.n = s; return this; }
	un(s) { this.d.un = s; return this; }
	cls(s) { this.d.cls = s; return this; }
	t(s) { this.d.t = s; return this; }
	r(s) { this.d.r = s; return this; }
	c(i) { this.d.c = i; return this; }
	uc(i) { this.d.uc = i; return this; }
	spec(i) { this.d.spec = i; return this; }
	uspec(i) { this.d.uspec = i; return this; }
	rn(i) { this.d.rn = i; return this; }
	urn(i) { this.d.urn = i; return this; }
	pp(i) { this.d.pp = i; return this; }
	ex() { this.d.ex = true; return this; }
	uex(b) { this.d.uex = b; return this; }
	uret() { this.d.uret = true; return this; }
	uinn() { this.d.uinn = true; return this; }
	tg(s) { this.d.tg = s; return this; }
	utg(s) { this.d.utg = s; return this; }
	st(s) { this.d.st = s; return this; }
	nomod() { this.d.nomod = true; return this; }
	unplay() { this.d.unplay = true; return this; }
	eth() { this.d.eth = true; return this; }
	em(s) { this.d.em = s; return this; }
	x(s) { this.d.x = s; return this; }
	ux(s) { this.d.ux = s; return this; }
	v(...kv) { for (let i = 0; i < kv.length; i += 2) this.d.v.put(kv[i], kv[i + 1]); return this; }
	u(...kv) { for (let i = 0; i < kv.length; i += 2) this.d.u.put(kv[i], kv[i + 1]); return this; }
	f(fx) { this.d.f = fx; return this; }
}

export const CARDS = new JMap();
export const CLS_STYLE = new JMap({ W: "melee", R: "ranged", M: "magic", N: "none", T: "ranged", S: "none", K: "none" });

export function C(id)
{
	const d = new CardDef(id);
	CARDS.put(id, d);
	return new CardBuilder(d);
}

export function finishCards()
{
	for (const d of CARDS.values())
	{
		if (d.st == null) d.st = d.t === "atk" ? CLS_STYLE.get(d.cls) : "none";
		if (d.tg == null) d.tg = d.t === "atk" ? "enemy" : "self";
	}
}

// ---------------- enemies ----------------
export class Fx
{
	constructor()
	{
		this.a = this.st = this.s = this.id = this.to = null;
		this.d = 0; this.h = 1; this.v = 0; this.n = 0;
		this.pierce = false; this.leech = false;
	}
}

export function A(d, st = "melee", h = 1) { const f = new Fx(); f.a = "atk"; f.d = d; f.st = st; f.h = h; return f; }
export function P(d, st) { const f = A(d, st, 1); f.pierce = true; return f; }
export function L(d, st, h) { const f = A(d, st, h); f.leech = true; return f; }
function fx(a, v) { const f = new Fx(); f.a = a; f.v = v; return f; }
export const blk = (v) => fx("blk", v);
export const blkall = (v) => fx("blkall", v);
export const heal = (v) => fx("heal", v);
export const healall = (v) => fx("healall", v);
export const healboss = (v) => fx("healboss", v);
export const steal = (v) => fx("steal", v);
export const drainpp = (v) => fx("drainpp", v);
export function buff(s, v) { const f = fx("buff", v); f.s = s; return f; }
export function buffall(s, v) { const f = fx("buffall", v); f.s = s; return f; }
export function deb(s, v) { const f = fx("deb", v); f.s = s; return f; }
export function summon(id, n) { const f = fx("summon", 0); f.id = id; f.n = n; return f; }
export function card(id, n) { const f = fx("card", 0); f.id = id; f.n = n; return f; }
export function cardDraw(id, n) { const f = card(id, n); f.to = "draw"; return f; }
export const simple = (a) => fx(a, 0);

export class Move
{
	constructor(n, fxs) { this.n = n; this.fx = fxs; }
}

export class EnemyDef
{
	constructor(id)
	{
		this.id = id;
		this.n = null; this.em = ""; this.weak = null;
		this.lo = this.hi = this.reborn = 0;
		this.elite = this.boss = this.split3 = false;
		this.split = null;
		this.tags = [];
		this.passive = new JMap();
		this.moves = new JMap();
		this.ai = null;
	}
}

class EnemyBuilder
{
	constructor(d) { this.d = d; }
	n(s) { this.d.n = s; return this; }
	em(s) { this.d.em = s; return this; }
	hp(a, b) { this.d.lo = a; this.d.hi = b; return this; }
	elite() { this.d.elite = true; return this; }
	boss() { this.d.boss = true; return this; }
	weak(s) { this.d.weak = s; return this; }
	tags(...t) { this.d.tags = t; return this; }
	passive(k, v) { this.d.passive.put(k, v); return this; }
	reborn(hp) { this.d.reborn = hp; return this; }
	split(id) { this.d.split = id; return this; }
	split3() { this.d.split3 = true; return this; }
	mv(k, name, ...fxs) { this.d.moves.put(k, new Move(name, fxs)); return this; }
	ai(a) { this.d.ai = a; return this; }
}

export const EN = new JMap();

export function E(id)
{
	const d = new EnemyDef(id);
	EN.put(id, d);
	return new EnemyBuilder(d);
}

/** Cycle through moves by turn. */
export function cyc(...k) { return (e, g) => k[e.turn % k.length]; }

/** Weighted random; never the same move three times in a row. */
export function wr(...kv)
{
	const keys = [], ws = [];
	for (let i = 0; i < kv.length; i += 2) { keys.push(kv[i]); ws.push(kv[i + 1]); }
	return (e, g) =>
	{
		let tot = 0;
		for (const w of ws) tot += w;
		for (let tries = 0; tries < 20; tries++)
		{
			let r = g.rng.nextDouble() * tot;
			let pick = keys[0];
			for (let i = 0; i < keys.length; i++) { r -= ws[i]; if (r <= 0) { pick = keys[i]; break; } }
			const h = e.hist;
			if (h.length >= 2 && h[h.length - 1] === pick && h[h.length - 2] === pick) continue;
			return pick;
		}
		return keys[0];
	};
}

// ---------------- relics ----------------
export class RelicDef
{
	constructor(id, n, em, r, x) { this.id = id; this.n = n; this.em = em; this.r = r; this.x = x; this.pick = null; this.boss = null; }
}

export const RELICS = new JMap();

export function RL(id, n, em, r, x)
{
	const d = new RelicDef(id, n, em, r, x);
	RELICS.put(id, d);
	return d;
}

// ---------------- supplies ----------------
export class PotDef
{
	constructor(id, n, em, any, x, f) { this.id = id; this.n = n; this.em = em; this.anytime = any; this.x = x; this.f = f; }
}

export const POTS = new JMap();

export function POT(id, n, em, any, x, f) { POTS.put(id, new PotDef(id, n, em, any, x, f)); }

// ---------------- classes / statuses ----------------
export class ClassDef
{
	constructor(id, n, em, hp, relic, partner, kind, blurb) { Object.assign(this, { id, n, em, hp, relic, partner, kind, blurb }); }
}

export const CLASSES = new JMap();
export const STARTER = new JMap();

export class StatusDef
{
	constructor(n, em, bad, d) { this.n = n; this.em = em; this.bad = bad; this.d = d; }
}

export const STATUS = new JMap();

export function ST(k, n, em, bad, d) { STATUS.put(k, new StatusDef(n, em, bad, d)); }

// ---------------- encounters / acts ----------------
export class ActEnc
{
	constructor() { this.easy = []; this.norm = []; this.elite = []; this.boss = []; }
}

export const ENC = new JMap();
export const ACT_N = 5;
export const ACTS = [
	["", ""],
	["Sunmeadow Isle", "Rolling grasslands where young creatures play and poachers prowl"],
	["Thornwood Wilds", "A tangled forest ruled by feral packs and restless spirits"],
	["Frostpeak Range", "Snowbound ridges held by the four Alphas"],
	["Cinder Caldera", "A living volcano and the molten beasts that guard it"],
	["Starfall Spire", "The sky temple of the Sunborne champion"],
];
/** Feral Rank challenges, cumulative. */
export const WILD = [
	"Standard run.", "Elites have 10% more HP.", "Bosses have 10% more HP.", "Start with 10% less Max HP.",
	"Resting at campfires heals 20% instead of 30%.", "All enemies start combat with 1 Strength.",
];

// ---------------- hatchlings / legendary moves ----------------
export const PETS = new JMap();
export const PET_RATE = [3000, 2000, 1300, 850, 550, 350];
export const VRARE = new JMap();
export const MEGA = ["w_cataclysm", "r_skypiercer", "m_eclipse"];

/** Display name of an attack style. */
export function styleName(st)
{
	switch (st)
	{
		case "melee": return "Strike";
		case "ranged": return "Shot";
		case "magic": return "Aether";
		case "fire": return "Flame breath";
		case "adaptive": return "Seeking";
		default: return "Raw";
	}
}
