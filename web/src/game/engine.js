// Generated from com/wildbound/game/Engine.java by web/tools/port_game.py.
import { ArrayList, Arrays, Collections, Collectors, HashSet, LinkedHashMap, System, idiv, javaHashOrder } from "../java.js";
import * as Defs from "./defs.js";
import { Fx } from "./defs.js";
import * as Progress from "./progress.js";
import { AtkOpt, Card, Combat, Enemy, MapNode, MapState, Meta, Run } from "./model.js";
import { loadContent } from "./index.js";


/**
 * The whole game, with no UI dependencies. Every action resolves instantly;
 * the UI reads state after each call and plays the queued {@link Listener} effects.
 */
export class Engine
{
	static ENERGY_RELICS = ["gilded_saddle", "magma_heart", "cursed_band", "thorn_crown"];
	static ENERGY_CAP = 2;
	static ALL = Engine.acts(1, 2, 3, 4, 5);
	constructor(store, rng)
	{
		this.rng = null;
		this.store = null;
		this.ui = null;
		this.run = null;
		this.cb = null;
		this._meta = null;
		this.screen = "title";
		this.rewards = null;
		this.rwKind = null;
		this.shop = null;
		this.restDone = null;
		this.ev = null;
		this.treasureTxt = null;
		this.treasureOpen = false;
		this.picker = null;
		this.unlocked = null;
		this.pendingToasts = new ArrayList();
		loadContent();
		this.store = store;
		this.rng = rng;

	}
	energyRelics()
	{
		let n = 0; for (const r of Engine.ENERGY_RELICS) if (this.has(r)) n++; return n;
	}
	static isEnergyRelic(id)
	{
		return Arrays.asList(Engine.ENERGY_RELICS).contains(id);
	}
	// ======================== helpers ========================
	rint(a, b)
	{
		return a + this.rng.nextInt(b - a + 1);
	}
	pick(a)
	{
		return a.get(this.rng.nextInt(a.size()));
	}
	shuffle(a)
	{
		Collections.shuffle(a, this.rng); return a;
	}
	has(id)
	{
		return this.run != null && this.run.relics.contains(id);
	}
	P()
	{
		return this.cb.p;
	}
	toast(t)
	{
		if (this.ui != null) this.ui.toast(t);
	}
	toastLater(t)
	{
		this.pendingToasts.add(t);
	}
	fx(target, text, kind)
	{
		if (this.ui != null) this.ui.fx(target, text, kind);
	}
	/** Toasts queued during an action (drops, achievements), flushed after the main result. */
	drainLaterToasts()
	{
		let l = new ArrayList(this.pendingToasts); this.pendingToasts.clear(); return l;
	}
	mkCard(id, up)
	{
		return new Card(this.run != null ? this.run.uidc++ : 0, id, up);
	}
	// ======================== card helpers ========================
	static cval(c)
	{
		let d = c.def();
		let m = new LinkedHashMap(d.v);
		if (c.up) m.putAll(d.u);
		return m;

	}
	static ccost(c)
	{
		let d = c.def(); return c.up && d.uc != null ? d.uc : d.c;
	}
	static cname(c)
	{
		let d = c.def(); return c.up ? (d.un != null ? d.un : d.n + "+") : d.n;
	}
	static cspec(c)
	{
		let d = c.def(); return c.up && d.uspec != null ? d.uspec : d.spec;
	}
	static crnBase(c)
	{
		let d = c.def(); return c.up && d.urn != null ? d.urn : d.rn;
	}
	crn(c)
	{
		let r = Engine.crnBase(c); return r > 0 && this.cb != null && this.cb.p.has("conduit") ? Math.max(0, r - this.cb.p.s("conduit")) : r;
	}
	static cex(c)
	{
		let d = c.def(); return c.up && d.uex != null ? d.uex : d.ex;
	}
	static cret(c)
	{
		let d = c.def(); return d.ret || (c.up && d.uret);
	}
	static cinn(c)
	{
		let d = c.def(); return d.inn || (c.up && d.uinn);
	}
	static ctg(c)
	{
		let d = c.def(); return c.up && d.utg != null ? d.utg : d.tg;
	}
	static ctext(c)
	{
		let d = c.def(); return c.up && d.ux != null ? d.ux : d.x;
	}
	static canUpgrade(c)
	{
		let d = c.def();
		return !c.up && Arrays.asList("W", "R", "M", "N", "T").contains(d.cls)
			&& (!d.u.isEmpty() || d.uc != null || d.ux != null || d.un != null || d.uspec != null || d.urn != null || d.uret || d.uinn || d.uex != null);

	}
	// ======================== meta ========================
	meta()
	{
		if (this._meta == null)
		{
			let s = this.store.get("meta");
			try { this._meta = s == null ? null : Meta.fromJSON(JSON.parse(s)); } catch (e) { this._meta = null; }
			if (this._meta == null || this._meta.v != 2) this._meta = new Meta();
			this._meta.fix();
		}
		return this._meta;

	}
	saveMeta()
	{
		this.store.set("meta", JSON.stringify(this.meta()));
	}
	// ======================== player helpers ========================
	heal(n)
	{
		let x = n;
		if (this.has("thorn_crown")) x *= .75;
		let v = Math.max(0, (Math.floor(x)));
		let b = this.run.hp;
		this.run.hp = Math.min(this.run.maxHp, this.run.hp + v);
		if (this.cb != null && this.run.hp > b) this.fx("hero", "+" + (this.run.hp - b), "heal");

	}
	ppGain(n)
	{
		if (this.has("friendship_bell")) n = (Math.floor(n * 1.5));
		this.run.pp = Math.min(this.run.maxPP, this.run.pp + n);
		if (this.cb != null) this.fx("hero", "💞+" + n, "pp");

	}
	gold(n)
	{
		this.run.gold += n; this.run.addStat("gold", n);
	}
	loseHp(n)
	{
		if (n <= 0 || this.run == null) return;
		this.run.hp -= n;
		this.run.addStat("taken", n);
		if (this.cb != null) { this.cb.ca.taken += n; this.cb.ca.minHp = Math.min(this.cb.ca.minHp, this.run.hp); this.fx("hero", "-" + n, "hit"); }
		if (this.run.hp > 0 && this.run.hp < this.run.maxHp * .25 && this.cb != null)
		{
			if (this.cb.p.has("secondwind")) { this.cb.p.st.remove("secondwind"); this.heal((Math.floor(this.run.maxHp * .25))); this.toast("🌬️ Second Wind!"); }
			else if (this.has("phoenix_feather") && !this.cb.phoenix) { this.cb.phoenix = true; this.heal(15); this.toast("🪶 The Phoenix Feather flares!"); }
		}
		if (this.run.hp <= 0 && this.has("revival_seed") && !this.run.lifeUsed)
		{
			this.run.lifeUsed = true;
			this.run.hp = (Math.ceil(this.run.maxHp * .3));
			this.run.relics.remove("revival_seed");
			this.toast("🌰 The Revival Seed blooms and pulls you back to your feet!");
		}

	}
	gainPotion(id)
	{
		for (let i = 0; i < this.run.potions.length; i++) if (this.run.potions[i] == null) { this.run.potions[i] = id; return true; }
		return false;

	}
	gainRelic(id)
	{
		if (id == null || this.has(id)) return;
		this.run.relics.add(id);
		let r = Defs.RELICS.get(id);
		if (r.pick != null) r.pick(this.run);

	}
	randRelic(rar)
	{
		let owned = new HashSet(this.run.relics);
		let pool = Defs.RELICS.values().stream().filter(r => r.r.equals(rar) && !owned.contains(r.id)).collect(Collectors.toList());
		if (pool.isEmpty()) pool = Defs.RELICS.values().stream().filter(r => Arrays.asList("C", "U", "R").contains(r.r) && !owned.contains(r.id)).collect(Collectors.toList());
		return pool.isEmpty() ? null : this.pick(pool).id;

	}
	rollRelicRarity()
	{
		let r = this.rng.nextDouble(); return r < .15 ? "R" : r < .55 ? "U" : "C";
	}
	// ======================== combat core ========================
	alive()
	{
		let l = new ArrayList();
		if (this.cb != null) for (const e of this.cb.enemies) if (!e.dead) l.add(e);
		return l;

	}
	randAlive()
	{
		let a = this.alive(); return a.isEmpty() ? null : this.pick(a);
	}
	maxEnergy()
	{
		let n = 3; for (const r of Engine.ENERGY_RELICS) if (this.has(r)) n++; return n;
	}
	protCost()
	{
		return this.has("ward_stone") ? 3 : 5;
	}
	mkEnemy(id, minion)
	{
		let d = Defs.EN.get(id);
		let hp = this.rint(d.lo, d.hi);
		if (this.run.wild >= 1 && d.elite) hp = (Math.round(hp * 1.1));
		if (this.run.wild >= 2 && d.boss) hp = (Math.round(hp * 1.1));
		let e = new Enemy();
		e.uid = this.run.uidc++;
		e.id = id; e.def = d; e.n = d.n; e.em = d.em; e.hp = hp; e.max = hp;
		e.st.putAll(d.passive);
		e.tags = d.tags; e.weak = d.weak; e.elite = d.elite; e.boss = d.boss; e.minion = minion;
		if (this.run.wild >= 5) e.st.put("str", e.s("str") + 1);
		if ("ophira".equals(id)) { e.phase = "green"; e.n = "Ophira (Verdant)"; }
		return e;

	}
	chooseIntent(e)
	{
		e.intent = e.def.ai(e, this);
	}
	startCombat(ids, kind)
	{
		let deck = new ArrayList();
		for (const c of this.run.deck) { let n = this.mkCard(c.id, c.up); n.perm = c.perm; deck.add(n); }
		this.shuffle(deck);
		let inn = new ArrayList(), rest = new ArrayList();
		for (const c of deck) (Engine.cinn(c) ? inn : rest).add(c);
		this.cb = new Combat();
		this.cb.kind = kind;
		for (const id of ids) this.cb.enemies.add(this.mkEnemy(id, false));
		this.cb.draw = new ArrayList(rest);
		this.cb.draw.addAll(inn);
		this.cb.p.spec = this.has("sun_pendant") ? 100 : 50;
		this.cb.ca.minHp = this.run.hp;
		let p = this.cb.p;
		if (this.has("power_bracer")) Engine.addSt(p.st, "str", 1);
		if (this.has("sturdy_boots")) Engine.addSt(p.st, "def", 1);
		if (this.has("master_sash")) { Engine.addSt(p.st, "str", 1); Engine.addSt(p.st, "def", 1); }
		if (this.has("windrunner_vest")) Engine.addSt(p.st, "def", 2);
		if (this.has("ember_collar")) Engine.addSt(p.st, "str", 1);
		if (this.has("hero_scarf")) Engine.addSt(p.st, "str", 1);
		if (this.has("rage_fang")) Engine.addSt(p.st, "str", 1);
		if (this.has("spicy_jerky")) { Engine.addSt(p.st, "str", 1); this.run.hp = Math.max(1, this.run.hp - 3); }
		if (this.has("magma_heart")) this.run.hp = Math.max(1, this.run.hp - 4);
		if (this.has("thorn_charm")) Engine.addSt(p.st, "recoil", 3);
		if (this.has("bramble_mail")) { Engine.addSt(p.st, "recoil", 5); Engine.addSt(p.st, "def", 2); }
		if (this.has("mote_lantern")) p.runes += 4;
		for (const e of this.cb.enemies) this.chooseIntent(e);
		this.screen = "combat";
		this.startPlayerTurn(true);
		if (this.has("tower_shield")) p.block += 10;
		if (this.has("hero_scarf")) p.block += 4;

	}
	static addSt(st, s, n)
	{
		let cur = st.get(s);
		let v = (cur == null ? 0 : cur) + n;
		if (v == 0 || (v < 0 && !"str".equals(s) && !"def".equals(s))) st.remove(s);
		else st.put(s, v);

	}
	startPlayerTurn(first)
	{
		let p = this.cb.p;
		this.cb.turn++; this.cb.played = 0; this.cb.atks = 0; this.cb.gotBlock = false;
		for (const e of this.cb.enemies) e.hitsBy.clear();
		p.block = 0;
		p.st.remove("mirror"); p.st.remove("evade"); p.st.remove("barrier");
		if (p.has("poison")) { this.loseHp(p.s("poison")); Engine.addSt(p.st, "poison", -1); }
		if (p.has("venom")) { this.loseHp(p.s("venom")); p.st.put("venom", Math.min(20, p.s("venom") + 1)); }
		if (this.run.hp <= 0) { this.gameOver(); return; }
		p.energy = this.maxEnergy() + (first && this.has("morning_tea") ? 1 : 0) + (this.has("feather_boots") && this.cb.turn % 3 == 0 ? 1 : 0);
		if (!first) p.spec = Math.min(100, p.spec + (this.has("sun_pendant") ? 30 : 20));
		if (p.has("nextBlk")) { p.block += p.s("nextBlk"); p.st.remove("nextBlk"); }
		if (this.has("pet_pebble")) p.block += 2;
		if (p.has("frenzy")) Engine.addSt(p.st, "str", p.s("frenzy"));
		if (p.has("miasma")) for (const e of this.alive()) this.apply(e, "poison", p.s("miasma"));
		if (p.has("attune")) p.runes += p.s("attune");
		let extra = p.s("focus") + p.s("nextDraw");
		p.st.remove("nextDraw");
		this.draw(5 + extra + (this.has("star_compass") ? 1 : 0) + (first && this.has("swift_bandana") ? 2 : 0));
		for (let i = 0; i < p.s("quills"); i++) this.addCard("t_strayquill", "hand", false);

	}
	draw(n)
	{
		for (let i = 0; i < n; i++)
		{
			if (this.cb.hand.size() >= 10) break;
			if (this.cb.draw.isEmpty())
			{
				if (this.cb.disc.isEmpty()) break;
				this.cb.draw = this.shuffle(new ArrayList(this.cb.disc));
				this.cb.disc = new ArrayList();
			}
			let c = this.cb.draw.remove(this.cb.draw.size() - 1);
			this.cb.hand.add(c);
			if ("k_haunt".equals(c.id)) this.loseHp(1);
			if ("s_snare".equals(c.id)) { this.loseHp(4); this.toast("🪤 Snare trap! −4 HP"); }
		}

	}
	addCard(id, where, up)
	{
		let c = this.mkCard(id, up);
		if ("hand".equals(where) && this.cb.hand.size() < 10) this.cb.hand.add(c);
		else if ("draw".equals(where)) this.cb.draw.add(this.rint(0, this.cb.draw.size()), c);
		else this.cb.disc.add(c);

	}
	blockVal(b)
	{
		let x = b + this.cb.p.s("def"); if (this.cb.p.has("drain")) x *= .75; return Math.max(0, (Math.floor(x)));
	}
	block(b)
	{
		let v = this.blockVal(b); this.cb.p.block += v; if (v > 0) { this.cb.gotBlock = true; this.fx("hero", "🛡" + v, "blk"); }
	}
	gainE(n)
	{
		this.cb.p.energy += n;
	}
	runes(n)
	{
		this.cb.p.runes += n;
	}
	specGain(n)
	{
		this.cb.p.spec = Math.min(100, this.cb.p.spec + n);
	}
	missingHp()
	{
		return this.run.maxHp - this.run.hp;
	}
	applyP(s, n)
	{
		if (this.cb == null) return;
		if (this.cb.p.has("antidote") && ("poison".equals(s) || "venom".equals(s))) return;
		if (this.cb.fresh != null) this.cb.fresh.add(s);
		Engine.addSt(this.cb.p.st, s, n);

	}
	apply(t, s, n)
	{
		if (this.cb == null) return;
		if (t == null || t.dead) t = this.curTarget();
		if (t == null) return;
		if (t.has("pureblood") && ("poison".equals(s) || "venom".equals(s))) { this.fx("en" + t.uid, "Immune", "mv"); return; }
		if ("low".equals(s) && this.has("hex_ring")) n += 1;
		if ("venom".equals(s)) t.st.put("venom", Math.min(20, t.s("venom") + n));
		else Engine.addSt(t.st, s, n);
		let sd = Defs.STATUS.get(s);
		if (sd != null && sd.bad) this.fx("en" + t.uid, sd.em, "stx");

	}
	calcDmg(base, c, e, o)
	{
		if (o == null) o = new AtkOpt();
		let p = this.cb.p;
		let style = c != null ? c.def().st : "none";
		let x = base;
		if (!o.nostr)
		{
			x += p.s("str") + p.s("tstr");
			if (p.has("charge")) x += 5;
			if ("melee".equals(style) && this.has("savage_gauntlets")) x += 3;
			if ("ranged".equals(style) && this.has("windrunner_vest")) x += 2;
			if (("melee".equals(style) || "ranged".equals(style)) && this.has("cursed_band")) x -= 1;
			if (o.mh && p.has("keen")) x += p.s("keen");
			if (c != null && p.has("empower") && Engine.crnBase(c) > 0) x += p.s("empower");
			if ("magic".equals(style) && this.has("aether_crystal")) x += 2;
			if ("ranged".equals(style) && this.has("hawk_goggles")) x += 2;
			if ("melee".equals(style) && this.has("iron_knuckles")) x += 2;
		}
		if (p.has("weak")) x *= .75;
		if (false) x *= 1.5;
		if (e != null)
		{
			if (e.weak != null && e.weak.equals(style)) x *= 1.3;
			if (o.vsTag != null && e.tags.contains(o.vsTag)) x *= o.vsTagMul;
			if (this.has("spirit_charm") && e.tags.contains("spirit")) x *= 1.3;
			if (this.has("sunstone") && e.tags.contains("fiend")) x *= 1.3;
			if (this.has("drakebane") && e.tags.contains("drake")) x *= 1.3;
			if (this.has("hunter_cap") && (e.elite || e.boss)) x *= 1.25;
			if (e.has("flying") && "melee".equals(style)) x *= .5;
			if (e.has("rootguard") && this.cb.enemies.stream().anyMatch(z => !z.dead && "sproutling".equals(z.id))) x *= .5;
			if (e.has("ward") && this.cb.enemies.stream().anyMatch(z => !z.dead && z.minion)) x *= .5;
			if (e.eprot != null && e.eprot.equals(style)) x *= e.has("adapt") ? .5 : .7;
			if (e.has("low")) x *= 1.5;
			if (o.vsMinion > 0 && e.minion) x *= o.vsMinion;
		}
		if (this.has("rage_fang") && this.run.hp < this.run.maxHp / 2.0) x *= 1.25;
		x *= o.mult;
		return Math.max(0, (Math.floor(x + 1e-9)));

	}
	curTarget()
	{
		if (this.cb == null) return null;
		let a = this.cb.target >= 0 && this.cb.target < this.cb.enemies.size() ? this.cb.enemies.get(this.cb.target) : null;
		if (a != null && !a.dead) return a;
		let al = this.alive();
		if (!al.isEmpty()) { this.cb.target = this.cb.enemies.indexOf(al.get(0)); return al.get(0); }
		return null;

	}
	atk(t, base, c, o = null)
	{
		if (t == null || t.dead) t = this.randAlive();
		if (t == null) return 0;
		let dmg = this.calcDmg(base, c, t, o);
		let style = c != null ? c.def().st : "none";
		this.cb.ca.maxHit = Math.max(this.cb.ca.maxHit, dmg);
		if (t.eprot != null && t.eprot.equals(style)) this.cb.ca.hitProt++;
		let r = this.dealToEnemy(t, dmg, o != null && o.pierce, style, true);
		if (t.has("adapt") && !t.dead && Arrays.asList("melee", "ranged", "magic").contains(style))
		{
			t.hitsBy.merge(style, 1, ((a, b) => a + b));
			if (t.hitsBy.get(style) >= 3 && !style.equals(t.eprot)) { t.eprot = style; t.hitsBy.clear(); this.fx("en" + t.uid, "💠 Wards " + Defs.styleName(style), "mv"); }
		}
		return r;

	}
	atkAll(base, c, o)
	{
		let s = 0; for (const e of this.alive()) s += this.atk(e, base, c, o); return s;
	}
	hitN(t, d, c, n, o)
	{
		let oo = o == null ? new AtkOpt() : o.copy();
		if (n > 1) oo.mh = true;
		for (let i = 0; i < n; i++) this.atk(t, d, c, oo);

	}
	dealToEnemy(e, dmg, pierce, style, isAttack)
	{
		if (e.dead) return 0;
		let blocked = 0;
		if (!pierce) { blocked = Math.min(e.block, dmg); e.block -= blocked; }
		let un = dmg - blocked;
		e.hp -= un;
		this.run.addStat("dmg", Math.max(0, un));
		this.fx("en" + e.uid, un > 0 ? "-" + un : (blocked > 0 ? "🛡" + blocked : "0"), un > 0 ? "hit" : "miss");
		if (isAttack && "melee".equals(style) && e.has("magmahide")) this.hurtPlayer(e.s("magmahide"));
		if (isAttack && e.has("thorns")) this.hurtPlayer(e.s("thorns"));
		if (e.hp <= 0) this.killEnemy(e);
		return Math.max(0, un);

	}
	killEnemy(e)
	{
		if (e.def.reborn > 0 && !e.reborn)
		{
			e.reborn = true; e.hp = e.max = e.def.reborn; e.n = e.def.n + " Reborn"; e.st.clear(); e.st.put("str", 2); e.block = 0;
			this.toast("💀 " + e.def.n + " pulls its bones back together... it rises again!");
			return;
		}
		e.dead = true; e.hp = 0;
		this.run.addStat("kills", 1);
		if (this.cb != null) this.cb.p.spec = Math.min(100, this.cb.p.spec + 15);
		if (e.stolen > 0) { this.gold(e.stolen); this.toast("💰 Recovered " + e.stolen + " stolen coins"); }
		if (this.has("spirit_jar")) this.ppGain(3);
		if (this.has("victory_ribbon")) this.cb.p.energy += 1;
		if (e.def.split != null) for (let i = 0; i < 2; i++) this.spawn(e.def.split, false);
		if (e.def.split3) for (const id of ["blobk", "blobr", "blobg"]) this.spawn(id, false);
		if ((e.boss || e.elite) && !e.minion)
		{
			let anyBoss = this.alive().stream().anyMatch(x => (x.boss || x.elite) && !x.minion);
			if (!anyBoss) for (const m of this.alive()) if (m.minion) { m.dead = true; m.hp = 0; }
		}

	}
	spawn(id, minion)
	{
		if (this.alive().size() >= 5) return;
		let e = this.mkEnemy(id, minion);
		this.chooseIntent(e);
		this.cb.enemies.add(e);

	}
	enemyHit(e, fx)
	{
		let p = this.cb.p;
		let dd = fx.d + e.s("str");
		if (e.has("weak")) dd *= .75;
		if (p.has("low")) dd *= 1.5;
		let d = (Math.floor(dd));
		let note = "";
		if ("adaptive".equals(fx.st)) { /* chooses a style you are not praying */ }
		else if ("melee".equals(fx.st) && e.has("frozen")) { d = 0; note = "frozen"; }
		else if (fx.st.equals(p.protect) && !fx.pierce) { d = 0; note = "prot"; }
		else if ("fire".equals(fx.st)) { if (p.has("fireproof") || p.has("flameward")) { d = 0; note = "prot"; } else if (this.has("fireproof_cloak")) d = (Math.floor(d * .25)); }
		if ("melee".equals(fx.st) && d > 0) { if (p.has("evade")) { d = 0; note = "prot"; } else if (p.has("barrier")) d = idiv(d, 2); }
		if (d > 0 && this.has("guardian_shell")) d = Math.max(0, d - 2);
		return new Hit(d, note);

	}
	hurtPlayer(d)
	{
		let p = this.cb.p;
		if (d <= 0) { this.fx("hero", "0", "miss"); return 0; }
		let b = Math.min(p.block, d);
		p.block -= b;
		let un = d - b;
		if (un > 0) this.loseHp(un); else this.fx("hero", "🛡" + b, "miss");
		return un;

	}
	incoming()
	{
		let s = 0;
		for (const e of this.alive())
		{
			if (e.has("stun")) continue;
			let mv = e.def.moves.get(e.intent);
			if (mv == null) continue;
			for (const f of mv.fx) if ("atk".equals(f.a)) s += this.enemyHit(e, f).d * f.h;
		}
		return s;

	}
	doMove(e)
	{
		let mv = e.def.moves.get(e.intent);
		if (mv == null) return;
		this.fx("en" + e.uid, mv.n, "mv");
		for (const f of mv.fx)
		{
			if (e.dead || this.run.hp <= 0) return;
			switch (f.a)
			{
				case "atk":
				{
					let f2 = f;
					if ("adaptive".equals(f.st))
					{
						let opts = new ArrayList(Arrays.asList("melee", "ranged", "magic"));
						opts.remove(this.cb.p.protect);
						f2 = new Fx(); f2.a = "atk"; f2.d = f.d; f2.h = f.h; f2.st = this.pick(opts); f2.pierce = f.pierce; f2.leech = f.leech;
						this.fx("en" + e.uid, Defs.styleName(f2.st) + "!", "mv");
					}
					if ("melee".equals(f2.st) && e.has("frozen")) { this.fx("en" + e.uid, "❄️ Frozen!", "mv"); break; }
					for (let i = 0; i < f.h; i++)
					{
						if (e.dead || this.run.hp <= 0) break;
						let r = this.enemyHit(e, f2);
						if ("prot".equals(r.note)) { this.fx("hero", "💠 Warded", "mv"); if (f2.st.equals(this.cb.p.protect)) this.cb.ca.prot++; }
						let raw = (Math.floor((f.d + e.s("str")) * (e.has("weak") ? .75 : 1)));
						if (this.cb.p.has("mirror") && !"prot".equals(r.note)) this.dealToEnemy(e, idiv(raw * this.cb.p.s("mirror"), 100), true, "none", false);
						let lost = this.hurtPlayer(r.d);
						if (f.leech && lost > 0 && !e.dead) { e.hp = Math.min(e.max, e.hp + lost); this.fx("en" + e.uid, "+" + lost, "heal"); }
						if (this.cb.p.has("thorn_charm") && r.d > 0 && !e.dead) this.dealToEnemy(e, this.cb.p.s("recoil"), false, "none", false);
					}
					break;
				}
				case "blk": this.eBlock(e, f.v); break;
				case "disprot": if (this.cb.p.protect != null) { this.cb.p.protect = null; this.run.protect = null; this.fx("hero", "💠 Ward shattered!", "mv"); } break;
				case "revive":
				{
					let dd = null;
					for (const x of this.cb.enemies) if (x.dead && !x.boss && !x.elite && !"rekindler".equals(x.id) && x != e) dd = x;
					if (dd != null && this.alive().size() < 5)
					{
						dd.dead = false; dd.hp = (Math.ceil(dd.max / 2.0)); dd.st.clear(); dd.st.putAll(dd.def.passive); dd.block = 0; dd.hist.clear(); dd.turn = 0;
						this.chooseIntent(dd);
						this.fx("en" + e.uid, "✨ " + dd.n + " rises!", "mv");
					}
					else this.eBlock(e, 12);
					break;
				}
				case "blkall": for (const x of this.alive()) this.eBlock(x, f.v); break;
				case "buff": Engine.addSt(e.st, f.s, f.v); break;
				case "buffall": for (const x of this.alive()) Engine.addSt(x.st, f.s, f.v); break;
				case "deb": this.applyP(f.s, f.v); break;
				case "heal": e.hp = Math.min(e.max, e.hp + f.v); this.fx("en" + e.uid, "+" + f.v, "heal"); break;
				case "healall": for (const x of this.alive()) { x.hp = Math.min(x.max, x.hp + f.v); this.fx("en" + x.uid, "+" + f.v, "heal"); } break;
				case "healboss":
				{
					let b = null;
					for (const x of this.alive()) if ((x.boss || x.elite) && x != e) { b = x; break; }
					if (b != null) { if (b.hp < b.max) this.cb.ca.healed++; b.hp = Math.min(b.max, b.hp + f.v); this.fx("en" + b.uid, "+" + f.v, "heal"); }
					break;
				}
				case "summon": for (let i = 0; i < f.n; i++) this.spawn(f.id, true); break;
				case "card": for (let i = 0; i < f.n; i++) this.addCard(f.id, f.to == null ? "disc" : f.to, false); this.fx("hero", "🃏+" + f.n, "mv"); break;
				case "steal": { let s = Math.min(this.run.gold, f.v); this.run.gold -= s; e.stolen += s; if (s > 0) this.fx("hero", "-" + s + " coins", "mv"); break; }
				case "drainpp": this.run.pp = Math.max(0, this.run.pp - f.v); this.fx("hero", "💞-" + f.v, "pp"); break;
				case "zphase":
				{
					let order = Arrays.asList("green", "red", "blue");
					e.phase = order.get((order.indexOf(e.phase) + 1) % 3);
					e.weak = "blue".equals(e.phase) ? "ranged" : "magic";
					e.n = "Ophira (" + ("green".equals(e.phase) ? "Verdant" : "red".equals(e.phase) ? "Magma" : "Azure") + ")";
					break;
				}
				default: break;
			}
		}

	}
	eBlock(e, v)
	{
		if (e.has("nobl")) { this.fx("en" + e.uid, "✂️ No Block", "mv"); return; }
		e.block += (Math.floor(v * (e.has("drain") ? .75 : 1)));

	}
	// ======================== card play ========================
	playableReason(c)
	{
		let d = c.def();
		if (d.unplay) return "Unplayable";
		if (Engine.ccost(c) > this.cb.p.energy) return "Not enough energy";
		if (Engine.cspec(c) > 0 && this.cb.p.spec < Engine.cspec(c)) return "Not enough Surge";
		if (this.crn(c) > 0 && this.cb.p.runes < this.crn(c)) return "Not enough Motes";
		if (d.pp > 0 && this.run.pp < d.pp) return "Not enough Bond";
		return null;

	}
	/** Play the card at hand index; tIdx is an enemy index or -1. Returns an error message or null. */
	playCard(idx, tIdx)
	{
		if (this.cb == null || this.cb.over || idx < 0 || idx >= this.cb.hand.size()) return null;
		let c = this.cb.hand.get(idx);
		let why = this.playableReason(c);
		if (why != null) return why;
		let d = c.def();
		let p = this.cb.p;
		if (tIdx >= 0 && tIdx < this.cb.enemies.size() && !this.cb.enemies.get(tIdx).dead) this.cb.target = tIdx;
		let t = "enemy".equals(Engine.ctg(c)) ? this.curTarget() : null;
		let rn = this.crn(c);
		p.energy -= Engine.ccost(c);
		if (Engine.cspec(c) > 0) this.cb.ca.specs++;
		p.spec -= Engine.cspec(c);
		if (d.pp > 0) this.run.pp -= d.pp;
		this.cb.hand.remove(idx);
		this.cb.sel = null; this.cb.played++;
		this.run.addStat("played", 1);
		if (rn > 0)
		{
			p.runes -= rn;
			if (p.has("echo")) { let r = this.randAlive(); if (r != null) this.dealToEnemy(r, p.s("echo"), false, "none", false); }
			if (p.has("echoall")) for (const e of this.alive()) this.dealToEnemy(e, p.s("echoall"), false, "none", false);
		}
		if ("skl".equals(d.t)) for (const e of this.alive()) if (e.has("enrage")) Engine.addSt(e.st, "str", e.s("enrage"));
		let isAtk = "atk".equals(d.t);
		let v = new Defs.V(Engine.cval(c));
		if (d.f != null) d.f(this, v, t, c);
		if (isAtk && p.has("twinshot") && !this.alive().isEmpty() && this.rng.nextDouble() * 100 < p.s("twinshot"))
		{
			this.toast("🔁 Echo Quiver: double shot!");
			d.f(this, v, t != null && !t.dead ? t : ("enemy".equals(Engine.ctg(c)) ? this.curTarget() : null), c);
		}
		if (isAtk) this.cb.atks++;
		if (isAtk && p.has("charge")) Engine.addSt(p.st, "charge", -1);
		if (!"pow".equals(d.t)) { if (Engine.cex(c)) this.cb.exh.add(c); else this.cb.disc.add(c); }
		if (this.run.hp <= 0) { this.gameOver(); return null; }
		this.checkWin();
		return null;

	}
	checkWin()
	{
		if (this.cb == null || this.cb.over) return this.cb != null && this.cb.over;
		if (!this.alive().isEmpty()) return false;
		this.cb.over = true;
		this.winCombat();
		return true;

	}
	endTurn()
	{
		if (this.cb == null || this.cb.over) return;
		this.cb.sel = null;
		let p = this.cb.p;
		for (const c of new ArrayList(this.cb.hand))
		{
			if ("s_burn".equals(c.id)) this.hurtPlayer(2);
			if ("s_fumes".equals(c.id)) this.applyP("poison", 2);
		}
		for (let i = 0; i < p.s("wisps"); i++) { let r = this.randAlive(); if (r != null) this.dealToEnemy(r, 5, false, "none", false); }
		if (this.run.hp <= 0) { this.gameOver(); return; }
		if (this.checkWin()) return;
		let keep = new ArrayList();
		for (const c of this.cb.hand) { if (c.def().eth) this.cb.exh.add(c); else if (Engine.cret(c)) keep.add(c); else this.cb.disc.add(c); }
		this.cb.hand = keep;
		p.st.remove("tstr");
		this.cb.fresh = new HashSet();
		if (p.protect != null)
		{
			let cost = this.protCost();
			if (this.run.pp >= cost) { this.run.pp -= cost; this.cb.ca.prayed++; }
			else { p.protect = null; this.toast("💞 Out of Bond! Your ward fades."); }
		}
		for (const e of new ArrayList(this.cb.enemies))
		{
			if (e.dead || this.cb.over) continue;
			e.block = 0;
			if (e.has("poison")) { this.dealToEnemy(e, e.s("poison"), true, "none", false); Engine.addSt(e.st, "poison", -1); }
			if (!e.dead && e.has("venom")) { this.dealToEnemy(e, e.s("venom"), true, "none", false); e.st.put("venom", Math.min(20, e.s("venom") + 1)); }
			if (e.dead) { if (this.alive().isEmpty()) break; continue; }
			if (e.has("stun")) { e.st.remove("stun"); this.fx("en" + e.uid, "💫 Stunned", "mv"); }
			else this.doMove(e);
			if (this.run.hp <= 0) break;
			for (const s of ["weak", "low", "frozen", "drain", "nobl"]) if (e.has(s)) Engine.addSt(e.st, s, -1);
			if (e.has("growth")) Engine.addSt(e.st, "str", e.s("growth"));
			e.hist.add(e.intent);
			e.turn++;
		}
		for (const s of ["weak", "low", "drain", "flameward"]) if (p.has(s) && !this.cb.fresh.contains(s)) Engine.addSt(p.st, s, -1);
		this.cb.fresh = null;
		if (this.run.hp <= 0) { this.gameOver(); return; }
		if (this.checkWin()) return;
		for (const e of this.alive()) if (e.turn == e.hist.size()) this.chooseIntent(e);
		for (const e of this.cb.enemies) if (!e.dead && e.intent == null) this.chooseIntent(e);
		this.run.protect = p.protect;
		this.startPlayerTurn(false);

	}
	setWard(style)
	{
		if (this.cb == null) return;
		this.cb.p.protect = style != null && style.equals(this.cb.p.protect) ? null : style;
		this.run.protect = this.cb.p.protect;

	}
	escape()
	{
		if (this.cb == null || "boss".equals(this.cb.kind)) { this.toast("There is no escaping a boss fight!"); return false; }
		this.cb.over = true; this.run.protect = this.cb.p.protect; this.cb = null;
		this.toast("🎆 You fire the flare and slip away!");
		this.goMap();
		return true;

	}
	usePotion(i)
	{
		let id = this.run.potions[i];
		if (id == null) return null;
		let pd = Defs.POTS.get(id);
		let inFight = "combat".equals(this.screen) && this.cb != null;
		if (!inFight && !pd.anytime) return "Can only be used in combat.";
		this.run.potions[i] = null;
		if (inFight) this.cb.ca.pots++;
		if ("escape_flare".equals(id)) { if (!this.escape()) this.run.potions[i] = id; return null; }
		pd.f(this);
		if (this.run.hp <= 0 && this.cb != null) this.gameOver();
		return null;

	}
	dropPotion(i)
	{
		this.run.potions[i] = null;
	}
	rollRarity(kind)
	{
		if ("boss".equals(kind)) return "R";
		let r = this.rng.nextDouble();
		let rr = ("elite".equals(kind) ? .12 : .05) + (this.has("lucky_coin") ? .05 : 0), ur = "elite".equals(kind) ? .42 : .33;
		return r < rr ? "R" : r < rr + ur ? "U" : "C";

	}
	rewardCards(kind)
	{
		let out = new ArrayList();
		let guard = 0;
		while (out.size() < 3 && guard++ < 80)
		{
			let rar = this.rollRarity(kind);
			let cls = this.run.cls;
			let roll = this.rng.nextDouble();
			if (roll < .08) { let o = new ArrayList(Arrays.asList("W", "R", "M")); o.remove(this.run.cls); cls = this.pick(o); }
			else if (roll < .2) cls = "N";
			let fc = cls;
			let pool = Defs.CARDS.values().stream().filter(d => d.cls.equals(fc) && d.r.equals(rar)).collect(Collectors.toList());
			if (pool.isEmpty()) pool = Defs.CARDS.values().stream().filter(d => d.cls.equals(this.run.cls) && d.r.equals(rar)).collect(Collectors.toList());
			let d = this.pick(pool);
			if (out.stream().anyMatch(c => c.id.equals(d.id))) continue;
			out.add(this.mkCard(d.id, this.rng.nextDouble() < Math.min(.35, (this.run.act - 1) * .09)));
		}
		return out;

	}
	eliteKey()
	{
		for (const e of this.cb.enemies) if (!e.minion && e.def.elite) return e.id;
		return this.cb.enemies.get(0).id;

	}
	winCombat()
	{
		let kind = this.cb.kind;
		this.run.protect = this.cb.p.protect;
		if (this.has("ember_collar")) this.heal(4);
		this.run.addStat("boss".equals(kind) ? "bosses" : "elite".equals(kind) ? "elites" : "fights", 1);
		let g = "boss".equals(kind) ? this.rint(85, 105) : "elite".equals(kind) ? this.rint(28, 38) : this.rint(12, 20);
		g += (this.run.act - 1) * 5;
		if (this.has("lucky_coin")) g = (Math.floor(g * 1.3));
		let items = new ArrayList();
		let gi = new RewardItem(); gi.k = "gold"; gi.v = g; items.add(gi);
		let key = "boss".equals(kind) ? (this.run.boss.isEmpty() ? null : this.run.boss.get(0)) : "elite".equals(kind) ? this.eliteKey() : null;
		if (key != null) this.clogKC(key);
		let x = new Progress.CaX();
		x.kind = kind; x.key = key; x.turns = this.cb.turn; x.act = this.run.act; x.maxHp = this.run.maxHp;
		x.taken = this.cb.ca.taken; x.pots = this.cb.ca.pots; x.prayed = this.cb.ca.prayed; x.prot = this.cb.ca.prot; x.specs = this.cb.ca.specs;
		x.maxHit = this.cb.ca.maxHit; x.hitProt = this.cb.ca.hitProt; x.healed = this.cb.ca.healed; x.minHp = this.cb.ca.minHp;
		this.caCheck("fight", x);
		if ("elite".equals(kind)) { let r = new RewardItem(); r.k = "relic"; r.id = this.randRelic(this.rollRelicRarity()); items.add(r); }
		if (this.rng.nextDouble() < ("monster".equals(kind) ? .4 : .55) || "boss".equals(kind))
		{
			let r = new RewardItem(); r.k = "potion"; r.id = this.pick(new ArrayList(Defs.POTS.keySet())); items.add(r);
		}
		let ci = new RewardItem(); ci.k = "card"; ci.cards = this.rewardCards(kind); items.add(ci);
		if ("elite".equals(kind) && this.rng.nextDouble() < .25) { let r = new RewardItem(); r.k = "card"; r.cards = this.rewardCards("elite"); r.rare = true; items.add(r); }
		if ("boss".equals(kind))
		{
			let bossId = key;
			let rate = Defs.PET_RATE[Math.min(5, this.run.wild)];
			if (bossId != null && Defs.PETS.containsKey(bossId) && this.rng.nextDouble() < 1.0 / rate)
			{
				this.run.relics.removeIf(r => r.startsWith("pet_"));
				this.gainRelic("pet_" + bossId);
				let m = this.meta();
				if (m.pet(bossId) == 0) this.clogNew(Defs.PETS.get(bossId));
				m.pets.put(bossId, m.pet(bossId) + 1);
				m.petSel = bossId;
				this.saveMeta();
				let r = new RewardItem(); r.k = "pet"; r.id = "pet_" + bossId; r.boss = bossId; items.add(0, r);
				this.toastLater("🥚 A tiny hatchling peeks out and decides to follow you!");
			}
			if (this.run.act == Defs.ACT_N && this.rng.nextDouble() < 1.0 / rate)
			{
				let m = this.meta();
				let own = m.vrare.get(this.run.cls);
				let tot = 0;
				for (const k of Defs.VRARE.keySet()) tot += k.equals(this.run.cls) ? 40 : 30;
				let roll = this.rng.nextDouble() * tot;
				let hit = null;
				for (const k of Defs.VRARE.keySet()) { roll -= k.equals(this.run.cls) ? 40 : 30; if (roll < 0) { hit = Defs.VRARE.get(k); break; } }
				if (hit == null) hit = Defs.VRARE.get("M");
				if (!own.contains(hit)) this.clogNew(Defs.CARDS.get(hit).n + " (legendary)");
				own.add(hit);
				this.saveMeta();
				let r = new RewardItem(); r.k = "vrare"; r.id = hit; items.add(0, r);
				this.toastLater("🌟 Legendary move learned: " + Defs.CARDS.get(hit).n + "!");
			}
			let pool = Defs.RELICS.values().stream().filter(r => "B".equals(r.r) && !this.has(r.id) && !(Engine.isEnergyRelic(r.id) && this.energyRelics() >= Engine.ENERGY_CAP)).map(r => r.id).collect(Collectors.toList());
			this.shuffle(pool);
			if (this.run.act < Defs.ACT_N && !pool.isEmpty()) { let r = new RewardItem(); r.k = "boss"; r.ids = new ArrayList(pool.subList(0, Math.min(3, pool.size()))); items.add(r); }
		}
		this.rewards = items;
		this.rwKind = kind;
		this.screen = "reward";
		this.cb = null;

	}
	/** Claim a simple reward (gold/relic/potion). Cards and boss relics go through {@link #picker}. */
	takeReward(i)
	{
		let it = this.rewards.get(i);
		if (it.done) return;
		switch (it.k)
		{
			case "gold": this.gold(it.v); it.done = true; break;
			case "relic": this.gainRelic(it.id); it.done = true; break;
			case "potion": if (this.gainPotion(it.id)) it.done = true; else this.toast("Your satchel is full (discard a supply first)."); break;
			case "card": this.openPicker("Choose a card", it.cards, "take", c => { this.run.deck.add(c); it.done = true; }, false); break;
			default: break;
		}

	}
	takeBossRelic(it, id)
	{
		this.gainRelic(id); it.done = true;
	}
	rewardsDone()
	{
		if ("boss".equals(this.rwKind))
		{
			if (this.run.act == Defs.ACT_N)
			{
				let m = this.meta();
				let k = this.run.cls;
				m.wins.put(k, m.winsOf(k) + 1);
				this.unlocked = null;
				if (this.run.wild >= m.wildOf(k) && m.wildOf(k) < 5) { m.wild.put(k, Math.min(5, this.run.wild + 1)); this.unlocked = m.wildOf(k); }
				this.saveMeta();
				this.store.del("run");
				let x = new Progress.CaX();
				x.cls = k; x.wild = this.run.wild; x.cooks = this.run.cooks; x.deck = this.run.deck.size();
				this.caCheck("run", x);
				this.screen = "win";
				return;
			}
			this.run.hp = this.run.maxHp; this.run.pp = this.run.maxPP;
			this.newAct(this.run.act + 1);
		}
		this.rewards = null;
		this.goMap();

	}
	gameOver()
	{
		if ("over".equals(this.screen)) return;
		if (this.cb != null) this.cb.over = true;
		this.store.del("run");
		this.cb = null;
		this.screen = "over";

	}
	openPicker(title, cards, mode, cbk, noCancel)
	{
		if (cards.isEmpty())
		{
			if ("event".equals(this.screen) && this.ev != null) this.ev.res = "There was nothing to choose.";
			else this.toast("No cards to choose from.");
			return;
		}
		let p = new Picker();
		p.title = title; p.cards = cards; p.mode = mode; p.cb = cbk; p.noCancel = noCancel;
		this.picker = p;

	}
	pickCard(c)
	{
		let p = this.picker; this.picker = null; if (p != null && c != null) p.cb(c);
	}
	cancelPicker()
	{
		if (this.picker != null && !this.picker.noCancel) this.picker = null;
	}
	// ======================== map ========================
	genMap()
	{
		let rows = 10 + this.run.wild, cols = 7;
		let nodes = new LinkedHashMap();
		let edges = new HashSet();
		for (let p = 0; p < 6; p++)
		{
			let c = p == 0 ? this.rint(0, 2) : p == 1 ? this.rint(4, 6) : this.rint(0, 6);
			for (let r = 0; r < rows; r++)
			{
				let k = r + "," + c;
				if (!nodes.containsKey(k)) nodes.put(k, new MapNode(r, c));
				if (r == rows - 1) break;
				let nc = Math.max(0, Math.min(cols - 1, c + this.rint(-1, 1)));
				if (nc == c + 1 && edges.contains(r + "," + (c + 1) + ">" + (r + 1) + "," + c)) nc = c;
				if (nc == c - 1 && edges.contains(r + "," + (c - 1) + ">" + (r + 1) + "," + c)) nc = c;
				edges.add(k + ">" + (r + 1) + "," + nc);
				c = nc;
			}
		}
		let parents = new LinkedHashMap();
		for (const e of javaHashOrder([...edges]))
		{
			let ab = e.split(">");
			if (!nodes.get(ab[0]).next.contains(ab[1])) nodes.get(ab[0]).next.add(ab[1]);
			parents.computeIfAbsent(ab[1], z => new ArrayList()).add(ab[0]);
		}
		let keys = new ArrayList(nodes.keySet());
		keys.sort((a, b) => nodes.get(a).r - nodes.get(b).r);
		let types = ["monster", "event", "elite", "rest", "shop"];
		let weights = [50, 22, 11, 12, 6];
		for (const k of keys)
		{
			let n = nodes.get(k);
			if (n.r == 0) n.type = "monster";
			else if (n.r == rows - 1) n.type = "rest";
			else if (n.r == idiv(rows, 2)) n.type = "treasure";
			else
			{
				for (let t = 0; t < 12; t++)
				{
					let tot = 0;
					let okT = new ArrayList();
					let okW = new ArrayList();
					for (let i = 0; i < types.length; i++)
					{
						let ty = types[i];
						if (("elite".equals(ty) || "rest".equals(ty)) && n.r < 3) continue;
						if ("rest".equals(ty) && n.r == rows - 2) continue;
						if ("shop".equals(ty) && n.r < 2) continue;
						okT.add(ty); okW.add(weights[i]); tot += weights[i];
					}
					let r = this.rng.nextDouble() * tot;
					let ch = "monster";
					for (let i = 0; i < okT.size(); i++) { r -= okW.get(i); if (r <= 0) { ch = okT.get(i); break; } }
					let ps = new ArrayList();
					for (const x of parents.getOrDefault(k, Collections.emptyList())) ps.add(nodes.get(x).type);
					if (Arrays.asList("elite", "rest", "shop").contains(ch) && ps.contains(ch) && t < 11) continue;
					n.type = ch;
					break;
				}
			}
			if (n.r == rows - 1) n.next = new ArrayList(Collections.singletonList("boss"));
		}
		let boss = new MapNode(rows, 3);
		boss.type = "boss";
		nodes.put("boss", boss);
		let m = new MapState();
		m.nodes = nodes;
		m.rows = rows;
		return m;

	}
	newAct(act)
	{
		this.run.act = act;
		this.run.map = this.genMap();
		this.run.pos = null;
		this.run.visited = new ArrayList();
		this.run.actFights = 0;
		this.run.boss = new ArrayList(this.pick(Defs.ENC.get(act).boss));
		this.run.lastEnc = null;
		this.run.lastElite = null;
		this.toast("Act " + act + ": " + Defs.ACTS[act][0]);

	}
	availNodes()
	{
		if (this.run.pos == null)
		{
			let l = new ArrayList();
			for (const en of this.run.map.nodes.entrySet()) if (en.getValue().r == 0) l.add(en.getKey());
			return l;
		}
		return this.run.map.nodes.get(this.run.pos).next;

	}
	goMap()
	{
		this.screen = "map"; this.picker = null; this.saveRun();
	}
	saveRun()
	{
		if (this.run != null) this.store.set("run", JSON.stringify(this.run));
	}
	enterNode(k)
	{
		if (!this.availNodes().contains(k)) return;
		this.run.pos = k;
		this.run.visited.add(k);
		this.run.floor++;
		this.run.addStat("floors", 1);
		let type = this.run.map.nodes.get(k).type;
		if ("event".equals(type))
		{
			let r = this.rng.nextDouble();
			type = r < .14 ? "monster" : r < .2 ? "treasure" : "event";
			if (!"event".equals(type)) this.toast("monster".equals(type) ? "Ambush!" : "You found a supply cache!");
		}
		let enc = Defs.ENC.get(this.run.act);
		switch (type)
		{
			case "monster":
			{
				let pool = this.run.actFights < 3 ? enc.easy : enc.norm;
				let e;
				do { e = this.pick(pool); } while (pool.size() > 1 && String.join(",", e).equals(this.run.lastEnc));
				this.run.lastEnc = String.join(",", e);
				this.run.actFights++;
				this.startCombat(e, "monster");
				break;
			}
			case "elite":
			{
				let e;
				do { e = this.pick(enc.elite); } while (String.join(",", e).equals(this.run.lastElite));
				this.run.lastElite = String.join(",", e);
				this.startCombat(e, "elite");
				break;
			}
			case "boss": this.startCombat(this.run.boss, "boss"); break;
			case "rest": this.restDone = null; this.screen = "rest"; break;
			case "shop": this.shop = this.genShop(); this.screen = "shop"; break;
			case "treasure": this.treasureOpen = false; this.treasureTxt = null; this.screen = "treasure"; break;
			default: this.startEvent(); break;
		}

	}
	// ======================== run start / continue ========================
	newRun(cls, wild, petSel)
	{
		let c = Defs.CLASSES.get(cls);
		this.run = new Run();
		this.run.uidc = 1;
		this.run.cls = cls; this.run.wild = wild; this.run.hp = c.hp; this.run.maxHp = c.hp; this.run.gold = 99; this.run.pp = 40; this.run.maxPP = 40;
		for (const id of Defs.STARTER.get(cls)) this.run.deck.add(this.mkCard(id, false));
		for (const id of this.meta().vrare.get(cls)) { let pc = this.mkCard(id, false); pc.perm = true; this.run.deck.add(pc); }
		this.run.act = 1;
		if (wild >= 3) { this.run.maxHp = (Math.floor(this.run.maxHp * .9)); this.run.hp = this.run.maxHp; }
		this.gainRelic(c.relic);
		if (petSel != null && this.meta().pet(petSel) > 0 && Defs.RELICS.containsKey("pet_" + petSel)) this.gainRelic("pet_" + petSel);
		this.gainPotion("bond_tonic");
		this.run.seenU = null;
		this.clogSync();
		this.newAct(1);
		this.goMap();

	}
	hasSave()
	{
		return this.store.get("run") != null;
	}
	peekSave()
	{
		try { return Run.fromJSON(JSON.parse(this.store.get("run"))); } catch (e) { return null; }

	}
	continueRun()
	{
		let r = this.peekSave();
		if (r == null || r.map == null) return false;
		let n0 = r.deck.size();
		r.deck.removeIf(c => !Defs.CARDS.containsKey(c.id));
		r.relics.removeIf(id => !Defs.RELICS.containsKey(id));
		for (let i = 0; i < r.potions.length; i++) if (r.potions[i] != null && !Defs.POTS.containsKey(r.potions[i])) r.potions[i] = null;
		if (r.stats == null) r.stats = new LinkedHashMap();
		this.run = r;
		if (r.deck.size() < n0) this.toast((n0 - r.deck.size()) + " retired cards were removed from your deck");
		this.goMap();
		return true;

	}
	abandon()
	{
		this.store.del("run"); this.cb = null; this.screen = "over";
	}
	quitToTitle()
	{
		if (this.cb == null && "map".equals(this.screen)) this.saveRun(); this.cb = null; this.screen = "title";
	}
	genShop()
	{
		let pm = this.has("gilded_saddle") ? 1.25 : 1;
		let s = new Shop();
		for (const r of ["C", "C", "U", "U", "R"])
		{
			let d;
			let gg = 0;
			let pool = Defs.CARDS.values().stream().filter(x => x.cls.equals(this.run.cls) && x.r.equals(r)).collect(Collectors.toList());
			do { d = this.pick(pool); let did = d.id; if (s.cards.stream().noneMatch(z => z.c.id.equals(did))) break; } while (gg++ < 20);
			let it = new ShopItem(); it.c = this.mkCard(d.id, false); it.p = this.price(r, pm); s.cards.add(it);
		}
		for (const r of ["C", "U"])
		{
			let pool = Defs.CARDS.values().stream().filter(x => "N".equals(x.cls) && x.r.equals(r)).collect(Collectors.toList());
			let it = new ShopItem(); it.c = this.mkCard(this.pick(pool).id, false); it.p = this.price(r, pm); s.cards.add(it);
		}
		let sale = s.cards.get(this.rint(0, 4));
		sale.p = idiv(sale.p, 2); sale.sale = true;
		for (const r of ["C", "U", "R"])
		{
			let id = this.randRelic(r);
			if (id != null && s.relics.stream().noneMatch(x => x.id.equals(id)))
			{
				let rr = Defs.RELICS.get(id).r;
				let base = "C".equals(rr) ? 150 : "U".equals(rr) ? 230 : 300;
				let it = new ShopItem(); it.id = id; it.p = (Math.round((base + this.rint(-15, 15)) * pm)); s.relics.add(it);
			}
		}
		let pk = this.shuffle(new ArrayList(Defs.POTS.keySet()));
		for (let i = 0; i < 3; i++) { let it = new ShopItem(); it.id = pk.get(i); it.p = (Math.round(this.rint(48, 75) * pm)); s.pots.add(it); }
		s.removeCost = (Math.round((75 + this.run.removes * 25) * pm));
		return s;

	}
	price(r, pm)
	{
		let base = "C".equals(r) ? 50 : "U".equals(r) ? 78 : 150;
		return (Math.round(base * (0.9 + this.rng.nextDouble() * .2) * pm));

	}
	buy(kind, i)
	{
		let it = ("c".equals(kind) ? this.shop.cards : "r".equals(kind) ? this.shop.relics : this.shop.pots).get(i);
		if (it.sold) return null;
		if (this.run.gold < it.p) return "Not enough coins";
		if ("p".equals(kind) && !this.gainPotion(it.id)) return "Satchel full";
		this.run.gold -= it.p;
		if ("c".equals(kind)) this.run.deck.add(it.c);
		if ("r".equals(kind)) this.gainRelic(it.id);
		it.sold = true;
		return null;

	}
	buyRemove()
	{
		if (this.shop.removed) return null;
		if (this.run.gold < this.shop.removeCost) return "Not enough coins";
		this.openPicker("Remove a card", new ArrayList(this.run.deck), "remove", c => { this.run.gold -= this.shop.removeCost; this.run.deck.remove(c); this.run.removes++; this.shop.removed = true; }, false);
		return null;

	}
	// ======================== rest / treasure ========================
	cookHeal()
	{
		return (Math.floor(this.run.maxHp * (this.run.wild >= 4 ? .2 : .3)));
	}
	cook()
	{
		this.run.cooks++; let h = this.cookHeal(); this.heal(h); this.restDone = "You cook a warm meal and rest by the fire. +" + h + " HP.";
	}
	smith()
	{
		let l = this.run.deck.stream().filter(Engine.canUpgrade).collect(Collectors.toList());
		this.openPicker("Train: upgrade a card", l, "upgrade", c => { c.up = true; this.restDone = "You and your partner train until sundown. Upgraded " + Engine.cname(c) + "."; }, false);

	}
	altar()
	{
		this.run.maxPP += 3; this.run.pp = this.run.maxPP; this.restDone = "You spend a quiet evening with your partner. Bond " + this.run.pp + "/" + this.run.maxPP + ".";
	}
	openCasket()
	{
		let g = this.rint(40, 70) + this.run.act * 10;
		this.gold(g);
		let id = this.randRelic(this.rollRelicRarity());
		this.gainRelic(id);
		this.treasureOpen = true;
		this.treasureTxt = "🪙 " + g + " coins" + (id != null ? " and " + Defs.RELICS.get(id).em + " " + Defs.RELICS.get(id).n + ": " + Defs.RELICS.get(id).x : "");

	}
	static acts(...a)
	{
		return Arrays.asList(a);
	}
	opt(t, dis, f)
	{
		return f === undefined ? new EvOpt(t, null, dis) : new EvOpt(t, dis, f);
	}
	floorHp()
	{
		if (this.run.hp <= 0) this.run.hp = 1;
	}
	events()
	{
		let E = new ArrayList();
		E.add(new EventDef("wishwell", "The Wishing Well", "⛲", Engine.ALL, "A mossy well hums with old magic. A voice bubbles up: \"Toss in a thought, traveler, and I'll grant one wish.\"", () => Arrays.asList(
			this.opt("Wish for strength: upgrade 2 random cards", () =>
			{
				let up = this.shuffle(this.run.deck.stream().filter(Engine.canUpgrade).collect(Collectors.toList()));
				up = up.subList(0, Math.min(2, up.size()));
				for (const c of up) c.up = true;
				return up.isEmpty() ? "Nothing to upgrade." : "Upgraded: " + up.stream().map(Engine.cname).collect(Collectors.joining(", "));
			}),
			this.opt("Wish for wealth: gain 60 coins", () => { this.gold(60); return "Coins bubble up out of the water. +60 coins."; }))));
		E.add(new EventDef("picnic", "The Picnic Granny", "🧺", Engine.ALL, "\"Oh, you look famished, dear! And your little friend too! Sit, sit, have a sandwich!\"", () => Arrays.asList(
			this.opt("Share her sandwiches: heal 15 HP", () => { this.heal(15); return "Your partner steals the crusts. +15 HP."; }),
			this.opt("Ask for something to go: add a Grilled Fish card", () => { this.run.deck.add(this.mkCard("n_grilledfish", false)); return "She wraps a grilled fish in a napkin. Added Grilled Fish to your deck."; }),
			this.opt("Swipe her purse: lose 6 HP, gain 40 coins", () => { this.loseHp(6); this.gold(40); this.floorHp(); return "She whacks you with a rolling pin (−6 HP), but you get away with the purse. +40 coins. Shameful."; }))));
		E.add(new EventDef("armwrestle", "The Arm-Wrestling Champ", "💪", Engine.acts(1, 2), "A huge tamer slams a fist on a stump. \"Nobody's beaten me in forty bouts! Try it, or share my mystery stew!\"", () => Arrays.asList(
			this.opt("Arm wrestle: 50% for +75 coins, else lose 8 HP", () => { if (this.rng.nextDouble() < .5) { this.gold(75); return "You slam his arm down! The crowd cheers and he pays up: +75 coins."; } this.loseHp(8); this.floorHp(); return "He nearly throws you into a tree. −8 HP."; }),
			this.opt("Share the stew: heal 12 HP, add a Dizzy card", () => { this.heal(12); this.run.deck.add(this.mkCard("s_dizzy", false)); return "It's... a stew. +12 HP, but the room is spinning. (Dizzy added)"; }),
			this.opt("Walk away", () => "He shouts that you're chicken. Your partner growls back."))));
		E.add(new EventDef("nest", "A Nest of Eggs", "🥚", Engine.ALL, "A worried mother bird flutters down. \"My chick hatched and wandered off! Bring back the right egg and I'll reward you!\"", () =>
		{
			let ok = this.rint(0, 2);
			let l = new ArrayList();
			let ns = ["speckled", "striped", "spotted"];
			for (let i = 0; i < 3; i++)
			{
				let fi = i;
				l.add(this.opt("Fetch the " + ns[i] + " egg", () =>
				{
					if (fi == ok) { let id = this.randRelic("C"); this.gainRelic(id); return "That's the one! She gives you: " + (id != null ? Defs.RELICS.get(id).n : "a grateful chirp"); }
					this.loseHp(5); this.floorHp();
					return "Wrong egg! Its real mother pecks you all the way out of the grove. −5 HP.";
				}));
			}
			return l;
		}));
		E.add(new EventDef("catking", "The Cat King's Island", "🐈", Engine.ALL, "You wash up on a tiny island. A very large cat in a paper crown demands tribute. \"Fish, human. Bring me fish. Or else.\"", () => Arrays.asList(
			this.opt("Fish for the King: lose 8 HP, remove a card", () => this.run.deck.size() < 2, () => { this.loseHp(8); this.floorHp(); this.openPicker("Remove a card", new ArrayList(this.run.deck), "remove", c => { this.run.deck.remove(c); this.eventResult("The King is satisfied. Removed " + Engine.cname(c) + "."); }, true); return null; }),
			this.opt("Raid his treasury: gain 50 coins, become Wanted (curse)", () => { this.gold(50); this.run.deck.add(this.mkCard("k_wanted", false)); return "You pocket his coins while he naps. +50 coins. But now there are posters with your face on them."; }),
			this.opt("Paddle away quietly", () => "You slip off while he's distracted by a moth."))));
		E.add(new EventDef("oldtamer", "The Retired Tamer", "🧓", Engine.ALL, "\"Back in my day we caught creatures with nothing but a net and good manners. What do you want, whippersnapper?\"", () => Arrays.asList(
			this.opt("Pay 60 coins: remove a card", () => this.run.gold < 60, () => { this.openPicker("Remove a card", new ArrayList(this.run.deck), "remove", c => { this.run.gold -= 60; this.run.deck.remove(c); this.eventResult("He takes your coins and some bad habits. Removed " + Engine.cname(c) + "."); }, false); return null; }),
			this.opt("Run his errands: lose 10 HP, upgrade a card", () => { this.loseHp(10); this.floorHp(); this.openPicker("Upgrade a card", this.run.deck.stream().filter(Engine.canUpgrade).collect(Collectors.toList()), "upgrade", c => { c.up = true; this.eventResult("Exhausting, but educational. Upgraded " + Engine.cname(c) + "."); }, true); return null; }),
			this.opt("Leave", () => "\"Kids these days...\""))));
		E.add(new EventDef("shrine", "The Overgrown Shrine", "⛩️", Engine.acts(2), "A shrine swallowed by thorns. Offerings left here strengthen the bond between tamer and partner... if the shamans don't notice.", () => Arrays.asList(
			this.opt("Leave an offering: full Bond, +5 Max Bond (risky)", () => { this.run.maxPP += 5; this.run.pp = this.run.maxPP; if (this.rng.nextDouble() < .5) { this.toast("The Thorn Shamans attack!"); this.startCombat(Arrays.asList("thornshaman", "thornshaman"), "monster"); return null; } return "A warm glow passes between you and your partner. Max Bond +5, fully restored."; }),
			this.opt("Rest quietly: restore 15 Bond", () => { this.ppGain(15); return "You and your partner sit together a while. +15 Bond."; }))));
		E.add(new EventDef("arena", "The Back-Alley Arena", "🏟️", Engine.acts(1, 2), "A crowd roars around a dusty ring. A smirking rival offers a wager: \"Winner takes the pot.\"", () => Arrays.asList(
			this.opt("Bet half your coins: 50/50 to double them", () => this.run.gold < 20, () => { let s = idiv(this.run.gold, 2); if (this.rng.nextDouble() < .5) { this.gold(s); return "Your partner wins it in one pounce! +" + s + " coins."; } this.run.gold -= s; return "Knocked out of the ring in three moves. −" + s + " coins."; }),
			this.opt("Watch and learn: upgrade a random attack", () => { let a = this.shuffle(this.run.deck.stream().filter(c => "atk".equals(c.def().t) && Engine.canUpgrade(c)).collect(Collectors.toList())); if (!a.isEmpty()) { a.get(0).up = true; return "You pick up a new trick. Upgraded " + Engine.cname(a.get(0)) + "."; } return "Nothing new to learn."; }),
			this.opt("Leave", () => "Smart."))));
		E.add(new EventDef("courier", "The Mysterious Courier", "🎁", Engine.ALL, "A courier on a giant snail hands you a parcel, says \"Sign here,\" and is gone before you can find a pen.", () => Arrays.asList(
			this.opt("Open the parcel", () =>
			{
				let r = this.rng.nextDouble();
				if (r < .4) { let id = this.randRelic(this.rollRelicRarity()); this.gainRelic(id); return "Inside: " + (id != null ? Defs.RELICS.get(id).n : "packing peanuts") + "!"; }
				if (r < .8) { let p = this.pick(new ArrayList(Defs.POTS.keySet())); return this.gainPotion(p) ? "Inside: " + Defs.POTS.get(p).n + "." : "Some supplies, but your satchel is full."; }
				this.run.deck.add(this.mkCard("k_haunt", false));
				return "A ghostly wail escapes the box. You are Haunted (curse).";
			}),
			this.opt("Leave it", () => "Probably addressed to someone else anyway."))));
		E.add(new EventDef("berries", "A Berry Grove", "🫐", Engine.ALL, "Bushes heavy with ripe berries. No predators in sight, just bees.", () => Arrays.asList(
			this.opt("Pick berries: add 2 Trail Berry cards", () => { this.run.deck.add(this.mkCard("n_trailberry", false)); this.run.deck.add(this.mkCard("n_trailberry", false)); return "Two handfuls for the road. Your partner already ate a third."; }),
			this.opt("Nap in the shade: heal 12 HP", () => { this.heal(12); return "The buzzing of bees is weirdly soothing. +12 HP."; }))));
		E.add(new EventDef("camp", "An Abandoned Camp", "⛺", Engine.ALL, "A poacher camp, empty and cold. Gear still lies scattered, but the air feels wrong.", () => Arrays.asList(
			this.opt("Loot the camp: gain a random Rare card, become Haunted", () => { let d = this.pick(Defs.CARDS.values().stream().filter(x => x.cls.equals(this.run.cls) && "R".equals(x.r)).collect(Collectors.toList())); this.run.deck.add(this.mkCard(d.id, false)); this.run.deck.add(this.mkCard("k_haunt", false)); return "You learn " + d.n + " from a battered notebook. Something follows you out... (Haunted)"; }),
			this.opt("Free the caged creatures: restore 15 Bond", () => { this.ppGain(15); return "They scamper off happily. Your partner beams at you. +15 Bond."; }))));
		E.add(new EventDef("dojo", "The Mountain Dojo", "🥋", Engine.acts(2, 3, 4, 5), "Four old masters meditate under a waterfall. \"Survive a lesson, and take a technique with you.\"", () => Arrays.asList(
			this.opt("Take the lesson: lose 12 HP, learn a master technique", () => { this.loseHp(12); this.floorHp(); let id = this.pick(Arrays.asList("w_laststand", "w_hungrybite", "w_piercefang", "w_stomp")); this.run.deck.add(this.mkCard(id, false)); return "The lesson is painful (−12 HP), but you learn " + Defs.CARDS.get(id).n + "!"; }),
			this.opt("Bow and leave", () => "The masters nod without opening their eyes."))));
		E.add(new EventDef("skytrial", "The Sky Trial", "🌩️", Engine.acts(2, 3, 4, 5), "A storm spirit coils around a stone pillar. \"Stand in the lightning, little tamer, and the sky will teach you.\"", () => Arrays.asList(
			this.opt("Accept: lose 15 HP, choose a Rare card", () => { this.loseHp(15); this.floorHp(); let cs = this.rewardCards("boss"); this.openPicker("The sky's lesson", cs, "take", c => { this.run.deck.add(c); this.eventResult("Your hair will never lie flat again. Added " + Engine.cname(c) + "."); }, true); return null; }),
			this.opt("Decline", () => "\"Hmph. Wise, or cowardly?\""))));
		E.add(new EventDef("fruit", "The Glowing Fruit", "🍑", Engine.ALL, "A single fruit glows on a lonely tree. It seems to be... humming at you.", () => Arrays.asList(
			this.opt("Eat the fruit: +6 Max HP", () => { this.run.maxHp += 6; this.run.hp += 6; return "Tastes like sunshine. Max HP +6."; }),
			this.opt("Sell the fruit: gain 35 coins", () => { this.gold(35); return "+35 coins."; }))));
		return E;

	}
	startEvent()
	{
		let all = this.events();
		let pool = all.stream().filter(e => e.acts.contains(this.run.act) && !this.run.seenEv.contains(e.id)).collect(Collectors.toList());
		if (pool.isEmpty()) pool = all.stream().filter(e => e.acts.contains(this.run.act)).collect(Collectors.toList());
		let e = this.pick(pool);
		this.run.seenEv.add(e.id);
		this.ev = new EventState();
		this.ev.ev = e;
		this.ev.opts = e.o();
		this.screen = "event";

	}
	chooseEvent(i)
	{
		let o = this.ev.opts.get(i);
		if (o.disabled()) return;
		let r = o.f();
		if (r != null) this.ev.res = r;

	}
	eventResult(t)
	{
		this.ev.res = t; if (!"combat".equals(this.screen)) this.screen = "event";
	}
	// ======================== save codes ========================
	/** A backup code of account progress (WB1:base64 JSON). Runs in progress stay on this device. */
	exportCode()
	{
		const o = { game: "wildbound", v: 1, t: Date.now(), meta: this.meta() };
		const bytes = new TextEncoder().encode(JSON.stringify(o));
		let bin = "";
		for (const b of bytes) bin += String.fromCharCode(b);
		return "WB1:" + btoa(bin);
	}
	/** Parse a backup code. Throws an Error with a readable message. */
	parseCode(code)
	{
		const c = code == null ? "" : String(code).replace(/\s+/g, "");
		if (!c.startsWith("WB1:")) throw new Error("That is not a Wildbound save code (it should start with WB1:).");
		let o;
		try
		{
			const bin = atob(c.substring(4));
			const bytes = Uint8Array.from(bin, ch => ch.charCodeAt(0));
			o = JSON.parse(new TextDecoder("utf-8", { fatal: true }).decode(bytes));
		}
		catch (e)
		{
			throw new Error("The code looks damaged or incomplete. Copy the whole thing and try again.");
		}
		if (o == null || typeof o !== "object" || o.game !== "wildbound" || o.meta == null)
			throw new Error("That save code is from an unsupported version.");
		let m;
		try { m = Meta.fromJSON(o.meta); }
		catch (e) { throw new Error("That save code is from an unsupported version."); }
		if (m == null || m.v != 2) throw new Error("That save code is from an unsupported version.");
		m.fix();
		return m;
	}
	/** Replace account progress with an imported save. */
	importMeta(m)
	{
		this._meta = m;
		m.fix();
		this.saveMeta();

	}
	static summary(m)
	{
		let kc = 0;
		for (const v of m.clog.kc.values()) kc += v;
		let pets = m.pets.values().stream().filter(x => x != null && x > 0).count();
		let wins = m.winsOf("W") + m.winsOf("R") + m.winsOf("M");
		return wins + " win" + (wins == 1 ? "" : "s") + " · " + kc + " boss/elite wins · " + pets + " hatchling" + (pets == 1 ? "" : "s") + " · " + m.ca.size() + " trials";

	}
	// ======================== field journal ========================
	clogNew(name)
	{
		this.toastLater("📖 New Field Journal entry: " + name);
	}
	clogKC(key)
	{
		let m = this.meta(); m.clog.kc.put(key, m.kc(key) + 1); this.saveMeta();
	}
	/** Log cards and relics newly added to the run (call after any action). */
	clogSync()
	{
		if (this.run == null) return;
		if (this.run.seenU == null)
		{
			this.run.seenU = new HashSet();
			for (const c of this.run.deck) this.run.seenU.add(c.uid);
			this.run.seenR = new ArrayList(this.run.relics);
			return;
		}
		let dirty = false;
		let fresh = new ArrayList();
		let m = this.meta();
		for (const c of this.run.deck)
		{
			if (!this.run.seenU.add(c.uid)) continue;
			let d = c.def();
			if (d == null || c.perm || !Arrays.asList("W", "R", "M", "N").contains(d.cls) || !Arrays.asList("C", "U", "R").contains(d.r)) continue;
			let n = m.clog.cards.get(c.id);
			if (n == null) fresh.add(d.n);
			m.clog.cards.put(c.id, (n == null ? 0 : n) + 1);
			dirty = true;
		}
		for (const id of this.run.relics)
		{
			if (this.run.seenR.contains(id)) continue;
			this.run.seenR.add(id);
			let d = Defs.RELICS.get(id);
			if (d == null || "S".equals(d.r) || "P".equals(d.r)) continue;
			let n = m.clog.relics.get(id);
			if (n == null) fresh.add(d.n);
			m.clog.relics.put(id, (n == null ? 0 : n) + 1);
			dirty = true;
		}
		if (dirty) this.saveMeta();
		if (!fresh.isEmpty()) this.clogNew(fresh.size() > 1 ? fresh.size() + " items" : fresh.get(0));

	}
	// ======================== tamer trials ========================
	caCheck(ev, x)
	{
		let m = this.meta();
		let fresh = new ArrayList();
		for (const t of Progress.TASKS)
		{
			if (m.ca.containsKey(t.id) || !t.ev.equals(ev)) continue;
			let ok;
			try { ok = t.f(x, m); } catch (e) { ok = false; }
			if (ok) { m.ca.put(t.id, System.currentTimeMillis()); fresh.add(t); }
		}
		if (fresh.isEmpty()) return;
		this.saveMeta();
		for (const t of fresh)
		{
			let tn = Progress.tier(t.tier).name;
			this.toastLater("🏆 " + tn + " trial complete: " + t.n + "!");
		}

	}
}

export class Hit
{
	constructor(d, n)
	{
		this.d = 0;
		this.note = null;
		this.d = d; this.note = n;
	}
}

// ======================== rewards ========================
export class RewardItem
{
	constructor()
	{
		this.k = null;
		this.id = null;
		this.boss = null;
		this.v = 0;
		this.cards = null;
		this.ids = null;
		this.rare = false;
		this.done = false;
	}
}

// ======================== picker ========================
export class Picker
{
	constructor()
	{
		this.title = null;
		this.mode = null;
		this.cards = null;
		this.cb = null;
		this.noCancel = false;
	}
}

// ======================== shop ========================
export class Shop
{
	constructor()
	{
		this.cards = new ArrayList();
		this.relics = new ArrayList();
		this.pots = new ArrayList();
		this.removeCost = 0;
		this.removed = false;
	}
}

export class ShopItem
{
	constructor()
	{
		this.c = null;
		this.id = null;
		this.p = 0;
		this.sale = false;
		this.sold = false;
	}
}

// ======================== events ========================
export class EvOpt
{
	constructor(t, dis, f)
	{
		this.t = null;
		this.dis = null;
		this.f = null;
		this.t = t; this.dis = dis; this.f = f;
	}
	disabled()
	{
		return this.dis != null && this.dis();
	}
}

export class EventDef
{
	constructor(id, n, em, acts, t, o)
	{
		this.id = null;
		this.n = null;
		this.em = null;
		this.t = null;
		this.acts = null;
		this.o = null;
		this.id = id; this.n = n; this.em = em; this.acts = acts; this.t = t; this.o = o;
	}
}

export class EventState
{
	constructor()
	{
		this.ev = null;
		this.opts = null;
		this.res = null;
	}
}