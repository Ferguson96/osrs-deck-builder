// Game state classes, ported from the desktop game's Card, Enemy, Combat, Run, Meta and AtkOpt.
import { JMap, JSet } from "../java.js";
import { CARDS } from "./defs.js";

/** Options for a single attack. Builder methods end in _ because JS can't share a name with a field. */
export class AtkOpt
{
	constructor()
	{
		this.nostr = false;
		this.pierce = false;
		this.mh = false;
		this.mult = 1;
		this.vsMinion = 0;
		this.vsTag = null;
		this.vsTagMul = 1;
	}
	nostr_() { this.nostr = true; return this; }
	pierce_() { this.pierce = true; return this; }
	mh_() { this.mh = true; return this; }
	mult_(m) { this.mult = m; return this; }
	vsMinion_(m) { this.vsMinion = m; return this; }
	vsTag_(t, m) { this.vsTag = t; this.vsTagMul = m; return this; }
	copy()
	{
		const o = new AtkOpt();
		Object.assign(o, this);
		return o;
	}
}

/** A card instance in a deck or pile. */
export class Card
{
	constructor(uid = 0, id = null, up = false)
	{
		this.uid = uid;
		this.id = id;
		this.up = up;
		this.perm = false;
	}
	def() { return CARDS.get(this.id); }
}

/** A live enemy in combat. */
export class Enemy
{
	constructor()
	{
		this.uid = 0;
		this.id = this.n = this.em = this.weak = this.intent = this.eprot = this.phase = this.vk = null;
		this.def = null;
		this.hp = this.max = this.block = this.turn = this.stolen = 0;
		this.ph = -1;
		this.elite = this.boss = this.minion = this.dead = this.reborn = false;
		this.tags = null;
		this.st = new JMap();
		this.hist = [];
		this.flags = new JSet();
		this.hitsBy = new JMap();
	}
	s(k) { const v = this.st.get(k); return v == null ? 0 : v; }
	has(k) { return this.s(k) !== 0; }
}

export class PlayerState
{
	constructor()
	{
		this.block = this.energy = this.spec = this.runes = 0;
		this.protect = null;
		this.st = new JMap();
	}
	s(k) { const v = this.st.get(k); return v == null ? 0 : v; }
	has(k) { return this.s(k) !== 0; }
}

/** Trial tracking for one fight. */
export class Ca
{
	constructor() { this.taken = this.pots = this.prayed = this.prot = this.specs = this.maxHit = this.hitProt = this.healed = this.minHp = 0; }
}

/** State of the current fight (not saved; fights restart from the map). */
export class Combat
{
	constructor()
	{
		this.kind = null;
		this.enemies = [];
		this.hand = []; this.draw = []; this.disc = []; this.exh = [];
		this.atks = this.turn = this.played = this.target = 0;
		this.sel = null;
		this.gotBlock = this.over = this.phoenix = false;
		this.p = new PlayerState();
		this.fresh = new JSet();
		this.ca = new Ca();
	}
}

export class MapNode
{
	constructor(r = 0, c = 0)
	{
		this.r = r;
		this.c = c;
		this.type = null;
		this.next = [];
	}
}

export class MapState
{
	constructor() { this.nodes = new JMap(); this.rows = 0; }
}

/** A run in progress. Saved as JSON whenever the player is on the map. */
export class Run
{
	constructor()
	{
		this.cls = null;
		this.wild = this.hp = this.maxHp = this.gold = this.pp = this.maxPP = this.act = this.floor = this.removes = this.actFights = this.cooks = 0;
		this.deck = [];
		this.relics = [];
		this.potions = [null, null, null];
		this.protect = this.pos = this.lastEnc = this.lastElite = null;
		this.boss = [];
		this.visited = [];
		this.seenEv = [];
		this.lifeUsed = false;
		this.map = null;
		this.stats = new JMap();
		this.seenU = null;
		this.seenR = null;
		this.uidc = 0;
	}
	stat(k) { const v = this.stats.get(k); return v == null ? 0 : v; }
	addStat(k, n) { this.stats.put(k, this.stat(k) + n); }

	/** Rebuild a Run from saved JSON (the same shape the desktop game writes). */
	static fromJSON(o)
	{
		const r = Object.assign(new Run(), o);
		r.deck = (o.deck || []).map(c => Object.assign(new Card(), c));
		r.relics = o.relics || [];
		r.potions = [0, 1, 2].map(i => (o.potions && o.potions[i]) || null);
		r.boss = o.boss || [];
		r.visited = o.visited || [];
		r.seenEv = o.seenEv || [];
		r.stats = new JMap(o.stats || {});
		r.seenU = o.seenU ? new JSet(o.seenU) : null;
		r.seenR = o.seenR || null;
		if (o.map)
		{
			const m = new MapState();
			m.rows = o.map.rows;
			for (const k of Object.keys(o.map.nodes)) m.nodes.put(k, Object.assign(new MapNode(), o.map.nodes[k]));
			r.map = m;
		}
		for (const k of ["protect", "pos", "lastEnc", "lastElite", "cls"]) if (r[k] === undefined) r[k] = null;
		return r;
	}
}

export class Clog
{
	constructor() { this.kc = new JMap(); this.cards = new JMap(); this.relics = new JMap(); }
}

/** Account-wide progress: unlocks, hatchlings, legendary moves, Field Journal, Tamer Trials. */
export class Meta
{
	constructor()
	{
		this.v = 2;
		this.wild = new JMap();
		this.wins = new JMap();
		this.pets = new JMap();
		this.petSel = null;
		this.vrare = new JMap();
		this.clog = new Clog();
		this.ca = new JMap();
		this.fast = false;
	}

	fix()
	{
		if (this.wild == null) this.wild = new JMap();
		if (this.wins == null) this.wins = new JMap();
		if (this.pets == null) this.pets = new JMap();
		if (this.vrare == null) this.vrare = new JMap();
		if (this.clog == null) this.clog = new Clog();
		if (this.clog.kc == null) this.clog.kc = new JMap();
		if (this.clog.cards == null) this.clog.cards = new JMap();
		if (this.clog.relics == null) this.clog.relics = new JMap();
		if (this.ca == null) this.ca = new JMap();
		for (const k of ["W", "R", "M"])
		{
			this.wild.putIfAbsent(k, 0);
			this.wins.putIfAbsent(k, 0);
			let l = this.vrare.get(k);
			if (l == null) l = [];
			l.removeIf(id => !CARDS.containsKey(id));
			this.vrare.put(k, l);
		}
	}

	wildOf(k) { const x = this.wild.get(k); return x == null ? 0 : x; }
	winsOf(k) { const x = this.wins.get(k); return x == null ? 0 : x; }
	pet(k) { const x = this.pets.get(k); return x == null ? 0 : x; }
	kc(k) { const x = this.clog.kc.get(k); return x == null ? 0 : x; }

	/** Rebuild from the JSON the desktop game (Gson) or this port writes. */
	static fromJSON(o)
	{
		if (!o || typeof o !== "object") return null;
		const m = new Meta();
		m.v = o.v;
		m.wild = new JMap(o.wild || {});
		m.wins = new JMap(o.wins || {});
		m.pets = new JMap(o.pets || {});
		m.petSel = o.petSel ?? null;
		m.vrare = new JMap(o.vrare || {});
		for (const k of m.vrare.keySet()) m.vrare.put(k, [...(m.vrare.get(k) || [])]);
		m.clog = new Clog();
		if (o.clog) { m.clog.kc = new JMap(o.clog.kc || {}); m.clog.cards = new JMap(o.clog.cards || {}); m.clog.relics = new JMap(o.clog.relics || {}); }
		m.ca = new JMap(o.ca || {});
		m.fast = !!o.fast;
		return m;
	}
}
