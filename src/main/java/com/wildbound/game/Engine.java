package com.wildbound.game;

import com.google.gson.Gson;
import com.wildbound.game.Defs.CardDef;
import com.wildbound.game.Defs.EnemyDef;
import com.wildbound.game.Defs.Fx;
import com.wildbound.game.Defs.Move;
import com.wildbound.game.Defs.RelicDef;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * The whole game, with no UI dependencies. Every action resolves instantly;
 * the UI reads state after each call and plays the queued {@link Listener} effects.
 */
public final class Engine
{
	public interface Store
	{
		String get(String key);
		void set(String key, String value);
		void del(String key);
	}

	public interface Listener
	{
		void toast(String text);
		void fx(String target, String text, String kind);
	}

	public static final String[] ENERGY_RELICS = {"gilded_saddle", "magma_heart", "cursed_band", "thorn_crown"};
	/** Most energy boss relics a run can own (they stop being offered after this). */
	public static int ENERGY_CAP = 2;

	public int energyRelics() { int n = 0; for (String r : ENERGY_RELICS) if (has(r)) n++; return n; }
	static boolean isEnergyRelic(String id) { return Arrays.asList(ENERGY_RELICS).contains(id); }

	public final Random rng;
	private final Store store;
	private final Gson gson;
	public Listener ui;

	public Run run;
	public Combat cb;
	private Meta meta;
	public String screen = "title";

	// screen state
	public List<RewardItem> rewards;
	public String rwKind;
	public Shop shop;
	public String restDone;
	public EventState ev;
	public String treasureTxt;
	public boolean treasureOpen;
	public Picker picker;
	public Integer unlocked;
	private final List<String> pendingToasts = new ArrayList<>();

	public Engine(Store store, Gson gson, Random rng)
	{
		Defs.load();
		this.store = store;
		this.gson = gson;
		this.rng = rng;
	}

	// ======================== helpers ========================
	public int rint(int a, int b) { return a + rng.nextInt(b - a + 1); }
	public <T> T pick(List<T> a) { return a.get(rng.nextInt(a.size())); }
	public <T> List<T> shuffle(List<T> a) { Collections.shuffle(a, rng); return a; }
	public boolean has(String id) { return run != null && run.relics.contains(id); }
	public Combat.PlayerState P() { return cb.p; }

	void toast(String t) { if (ui != null) ui.toast(t); }
	void toastLater(String t) { pendingToasts.add(t); }
	void fx(String target, String text, String kind) { if (ui != null) ui.fx(target, text, kind); }

	/** Toasts queued during an action (drops, achievements), flushed after the main result. */
	public List<String> drainLaterToasts() { List<String> l = new ArrayList<>(pendingToasts); pendingToasts.clear(); return l; }

	public Card mkCard(String id, boolean up) { return new Card(run != null ? run.uidc++ : 0, id, up); }

	// ======================== card helpers ========================
	public static Map<String, Integer> cval(Card c)
	{
		CardDef d = c.def();
		Map<String, Integer> m = new LinkedHashMap<>(d.v);
		if (c.up) m.putAll(d.u);
		return m;
	}
	public static int ccost(Card c) { CardDef d = c.def(); return c.up && d.uc != null ? d.uc : d.c; }
	public static String cname(Card c) { CardDef d = c.def(); return c.up ? (d.un != null ? d.un : d.n + "+") : d.n; }
	public static int cspec(Card c) { CardDef d = c.def(); return c.up && d.uspec != null ? d.uspec : d.spec; }
	public static int crnBase(Card c) { CardDef d = c.def(); return c.up && d.urn != null ? d.urn : d.rn; }
	public int crn(Card c) { int r = crnBase(c); return r > 0 && cb != null && cb.p.has("conduit") ? Math.max(0, r - cb.p.s("conduit")) : r; }
	public static boolean cex(Card c) { CardDef d = c.def(); return c.up && d.uex != null ? d.uex : d.ex; }
	public static boolean cret(Card c) { CardDef d = c.def(); return d.ret || (c.up && d.uret); }
	public static boolean cinn(Card c) { CardDef d = c.def(); return d.inn || (c.up && d.uinn); }
	public static String ctg(Card c) { CardDef d = c.def(); return c.up && d.utg != null ? d.utg : d.tg; }
	public static String ctext(Card c) { CardDef d = c.def(); return c.up && d.ux != null ? d.ux : d.x; }
	public static boolean canUpgrade(Card c)
	{
		CardDef d = c.def();
		return !c.up && Arrays.asList("W", "R", "M", "N", "T").contains(d.cls)
			&& (!d.u.isEmpty() || d.uc != null || d.ux != null || d.un != null || d.uspec != null || d.urn != null || d.uret || d.uinn || d.uex != null);
	}

	// ======================== meta ========================
	public Meta meta()
	{
		if (meta == null)
		{
			String s = store.get("meta");
			try { meta = s == null ? null : gson.fromJson(s, Meta.class); } catch (Exception e) { meta = null; }
			if (meta == null || meta.v != 2) meta = new Meta();
			meta.fix();
		}
		return meta;
	}
	public void saveMeta() { store.set("meta", gson.toJson(meta())); }

	// ======================== player helpers ========================
	public void heal(int n)
	{
		double x = n;
		if (has("thorn_crown")) x *= .75;
		int v = Math.max(0, (int) Math.floor(x));
		int b = run.hp;
		run.hp = Math.min(run.maxHp, run.hp + v);
		if (cb != null && run.hp > b) fx("hero", "+" + (run.hp - b), "heal");
	}
	public void ppGain(int n)
	{
		if (has("friendship_bell")) n = (int) Math.floor(n * 1.5);
		run.pp = Math.min(run.maxPP, run.pp + n);
		if (cb != null) fx("hero", "💞+" + n, "pp");
	}
	public void gold(int n) { run.gold += n; run.addStat("gold", n); }
	public void loseHp(int n)
	{
		if (n <= 0 || run == null) return;
		run.hp -= n;
		run.addStat("taken", n);
		if (cb != null) { cb.ca.taken += n; cb.ca.minHp = Math.min(cb.ca.minHp, run.hp); fx("hero", "-" + n, "hit"); }
		if (run.hp > 0 && run.hp < run.maxHp * .25 && cb != null)
		{
			if (cb.p.has("secondwind")) { cb.p.st.remove("secondwind"); heal((int) Math.floor(run.maxHp * .25)); toast("🌬️ Second Wind!"); }
			else if (has("phoenix_feather") && !cb.phoenix) { cb.phoenix = true; heal(15); toast("🪶 The Phoenix Feather flares!"); }
		}
		if (run.hp <= 0 && has("revival_seed") && !run.lifeUsed)
		{
			run.lifeUsed = true;
			run.hp = (int) Math.ceil(run.maxHp * .3);
			run.relics.remove("revival_seed");
			toast("🌰 The Revival Seed blooms and pulls you back to your feet!");
		}
	}
	public boolean gainPotion(String id)
	{
		for (int i = 0; i < run.potions.length; i++) if (run.potions[i] == null) { run.potions[i] = id; return true; }
		return false;
	}
	public void gainRelic(String id)
	{
		if (id == null || has(id)) return;
		run.relics.add(id);
		RelicDef r = Defs.RELICS.get(id);
		if (r.pick != null) r.pick.accept(run);
	}
	public String randRelic(String rar)
	{
		Set<String> owned = new HashSet<>(run.relics);
		List<RelicDef> pool = Defs.RELICS.values().stream().filter(r -> r.r.equals(rar) && !owned.contains(r.id)).collect(Collectors.toList());
		if (pool.isEmpty()) pool = Defs.RELICS.values().stream().filter(r -> Arrays.asList("C", "U", "R").contains(r.r) && !owned.contains(r.id)).collect(Collectors.toList());
		return pool.isEmpty() ? null : pick(pool).id;
	}
	public String rollRelicRarity() { double r = rng.nextDouble(); return r < .15 ? "R" : r < .55 ? "U" : "C"; }

	// ======================== combat core ========================
	public List<Enemy> alive()
	{
		List<Enemy> l = new ArrayList<>();
		if (cb != null) for (Enemy e : cb.enemies) if (!e.dead) l.add(e);
		return l;
	}
	public Enemy randAlive() { List<Enemy> a = alive(); return a.isEmpty() ? null : pick(a); }
	public int maxEnergy() { int n = 3; for (String r : ENERGY_RELICS) if (has(r)) n++; return n; }
	public int protCost() { return has("ward_stone") ? 3 : 5; }

	Enemy mkEnemy(String id, boolean minion)
	{
		EnemyDef d = Defs.EN.get(id);
		int hp = rint(d.lo, d.hi);
		if (run.wild >= 1 && d.elite) hp = (int) Math.round(hp * 1.1);
		if (run.wild >= 2 && d.boss) hp = (int) Math.round(hp * 1.1);
		Enemy e = new Enemy();
		e.uid = run.uidc++;
		e.id = id; e.def = d; e.n = d.n; e.em = d.em; e.hp = hp; e.max = hp;
		e.st.putAll(d.passive);
		e.tags = d.tags; e.weak = d.weak; e.elite = d.elite; e.boss = d.boss; e.minion = minion;
		if (run.wild >= 5) e.st.put("str", e.s("str") + 1);
		if ("ophira".equals(id)) { e.phase = "green"; e.n = "Ophira (Verdant)"; }
		return e;
	}
	void chooseIntent(Enemy e) { e.intent = e.def.ai.pick(e, this); }

	public void startCombat(List<String> ids, String kind)
	{
		List<Card> deck = new ArrayList<>();
		for (Card c : run.deck) { Card n = mkCard(c.id, c.up); n.perm = c.perm; deck.add(n); }
		shuffle(deck);
		List<Card> inn = new ArrayList<>(), rest = new ArrayList<>();
		for (Card c : deck) (cinn(c) ? inn : rest).add(c);
		cb = new Combat();
		cb.kind = kind;
		for (String id : ids) cb.enemies.add(mkEnemy(id, false));
		cb.draw = new ArrayList<>(rest);
		cb.draw.addAll(inn);
		cb.p.spec = has("sun_pendant") ? 100 : 50;
		cb.ca.minHp = run.hp;
		Combat.PlayerState p = cb.p;
		if (has("power_bracer")) addSt(p.st, "str", 1);
		if (has("sturdy_boots")) addSt(p.st, "def", 1);
		if (has("master_sash")) { addSt(p.st, "str", 1); addSt(p.st, "def", 1); }
		if (has("windrunner_vest")) addSt(p.st, "def", 2);
		if (has("ember_collar")) addSt(p.st, "str", 1);
		if (has("hero_scarf")) addSt(p.st, "str", 1);
		if (has("rage_fang")) addSt(p.st, "str", 1);
		if (has("spicy_jerky")) { addSt(p.st, "str", 1); run.hp = Math.max(1, run.hp - 3); }
		if (has("magma_heart")) run.hp = Math.max(1, run.hp - 4);
		if (has("thorn_charm")) addSt(p.st, "recoil", 3);
		if (has("bramble_mail")) { addSt(p.st, "recoil", 5); addSt(p.st, "def", 2); }
		if (has("mote_lantern")) p.runes += 4;
		for (Enemy e : cb.enemies) chooseIntent(e);
		screen = "combat";
		startPlayerTurn(true);
		if (has("tower_shield")) p.block += 10;
		if (has("hero_scarf")) p.block += 4;
	}

	static void addSt(Map<String, Integer> st, String s, int n)
	{
		Integer cur = st.get(s);
		int v = (cur == null ? 0 : cur) + n;
		if (v == 0 || (v < 0 && !"str".equals(s) && !"def".equals(s))) st.remove(s);
		else st.put(s, v);
	}

	void startPlayerTurn(boolean first)
	{
		Combat.PlayerState p = cb.p;
		cb.turn++; cb.played = 0; cb.atks = 0; cb.gotBlock = false;
		for (Enemy e : cb.enemies) e.hitsBy.clear();
		p.block = 0;
		p.st.remove("mirror"); p.st.remove("evade"); p.st.remove("barrier");
		if (p.has("poison")) { loseHp(p.s("poison")); addSt(p.st, "poison", -1); }
		if (p.has("venom")) { loseHp(p.s("venom")); p.st.put("venom", Math.min(20, p.s("venom") + 1)); }
		if (run.hp <= 0) { gameOver(); return; }
		p.energy = maxEnergy() + (first && has("morning_tea") ? 1 : 0) + (has("feather_boots") && cb.turn % 3 == 0 ? 1 : 0);
		if (!first) p.spec = Math.min(100, p.spec + (has("sun_pendant") ? 30 : 20));
		if (p.has("nextBlk")) { p.block += p.s("nextBlk"); p.st.remove("nextBlk"); }
		if (has("pet_pebble")) p.block += 2;
		if (p.has("frenzy")) addSt(p.st, "str", p.s("frenzy"));
		if (p.has("miasma")) for (Enemy e : alive()) apply(e, "poison", p.s("miasma"));
		if (p.has("attune")) p.runes += p.s("attune");
		int extra = p.s("focus") + p.s("nextDraw");
		p.st.remove("nextDraw");
		draw(5 + extra + (has("star_compass") ? 1 : 0) + (first && has("swift_bandana") ? 2 : 0));
		for (int i = 0; i < p.s("quills"); i++) addCard("t_strayquill", "hand", false);
	}

	public void draw(int n)
	{
		for (int i = 0; i < n; i++)
		{
			if (cb.hand.size() >= 10) break;
			if (cb.draw.isEmpty())
			{
				if (cb.disc.isEmpty()) break;
				cb.draw = shuffle(new ArrayList<>(cb.disc));
				cb.disc = new ArrayList<>();
			}
			Card c = cb.draw.remove(cb.draw.size() - 1);
			cb.hand.add(c);
			if ("k_haunt".equals(c.id)) loseHp(1);
			if ("s_snare".equals(c.id)) { loseHp(4); toast("🪤 Snare trap! −4 HP"); }
		}
	}
	public void addCard(String id, String where, boolean up)
	{
		Card c = mkCard(id, up);
		if ("hand".equals(where) && cb.hand.size() < 10) cb.hand.add(c);
		else if ("draw".equals(where)) cb.draw.add(rint(0, cb.draw.size()), c);
		else cb.disc.add(c);
	}
	public int blockVal(int b) { double x = b + cb.p.s("def"); if (cb.p.has("drain")) x *= .75; return Math.max(0, (int) Math.floor(x)); }
	public void block(int b) { int v = blockVal(b); cb.p.block += v; if (v > 0) { cb.gotBlock = true; fx("hero", "🛡" + v, "blk"); } }
	public void gainE(int n) { cb.p.energy += n; }
	public void runes(int n) { cb.p.runes += n; }
	public void specGain(int n) { cb.p.spec = Math.min(100, cb.p.spec + n); }
	public int missingHp() { return run.maxHp - run.hp; }

	public void applyP(String s, int n)
	{
		if (cb == null) return;
		if (cb.p.has("antidote") && ("poison".equals(s) || "venom".equals(s))) return;
		if (cb.fresh != null) cb.fresh.add(s);
		addSt(cb.p.st, s, n);
	}
	public void apply(Enemy t, String s, int n)
	{
		if (cb == null) return;
		if (t == null || t.dead) t = curTarget();
		if (t == null) return;
		if (t.has("pureblood") && ("poison".equals(s) || "venom".equals(s))) { fx("en" + t.uid, "Immune", "mv"); return; }
		if ("low".equals(s) && has("hex_ring")) n += 1;
		if ("venom".equals(s)) t.st.put("venom", Math.min(20, t.s("venom") + n));
		else addSt(t.st, s, n);
		Defs.StatusDef sd = Defs.STATUS.get(s);
		if (sd != null && sd.bad) fx("en" + t.uid, sd.em, "stx");
	}

	public int calcDmg(int base, Card c, Enemy e, AtkOpt o)
	{
		if (o == null) o = new AtkOpt();
		Combat.PlayerState p = cb.p;
		String style = c != null ? c.def().st : "none";
		double x = base;
		if (!o.nostr)
		{
			x += p.s("str") + p.s("tstr");
			if (p.has("charge")) x += 5;
			if ("melee".equals(style) && has("savage_gauntlets")) x += 3;
			if ("ranged".equals(style) && has("windrunner_vest")) x += 2;
			if (("melee".equals(style) || "ranged".equals(style)) && has("cursed_band")) x -= 1;
			if (o.mh && p.has("keen")) x += p.s("keen");
			if (c != null && p.has("empower") && crnBase(c) > 0) x += p.s("empower");
			if ("magic".equals(style) && has("aether_crystal")) x += 2;
			if ("ranged".equals(style) && has("hawk_goggles")) x += 2;
			if ("melee".equals(style) && has("iron_knuckles")) x += 2;
		}
		if (p.has("weak")) x *= .75;
		if (false) x *= 1.5;
		if (e != null)
		{
			if (e.weak != null && e.weak.equals(style)) x *= 1.3;
			if (o.vsTag != null && e.tags.contains(o.vsTag)) x *= o.vsTagMul;
			if (has("spirit_charm") && e.tags.contains("spirit")) x *= 1.3;
			if (has("sunstone") && e.tags.contains("fiend")) x *= 1.3;
			if (has("drakebane") && e.tags.contains("drake")) x *= 1.3;
			if (has("hunter_cap") && (e.elite || e.boss)) x *= 1.25;
			if (e.has("flying") && "melee".equals(style)) x *= .5;
			if (e.has("rootguard") && cb.enemies.stream().anyMatch(z -> !z.dead && "sproutling".equals(z.id))) x *= .5;
			if (e.has("ward") && cb.enemies.stream().anyMatch(z -> !z.dead && z.minion)) x *= .5;
			if (e.eprot != null && e.eprot.equals(style)) x *= e.has("adapt") ? .5 : .7;
			if (e.has("low")) x *= 1.5;
			if (o.vsMinion > 0 && e.minion) x *= o.vsMinion;
		}
		if (has("rage_fang") && run.hp < run.maxHp / 2.0) x *= 1.25;
		x *= o.mult;
		return Math.max(0, (int) Math.floor(x + 1e-9));
	}

	public Enemy curTarget()
	{
		if (cb == null) return null;
		Enemy a = cb.target >= 0 && cb.target < cb.enemies.size() ? cb.enemies.get(cb.target) : null;
		if (a != null && !a.dead) return a;
		List<Enemy> al = alive();
		if (!al.isEmpty()) { cb.target = cb.enemies.indexOf(al.get(0)); return al.get(0); }
		return null;
	}

	public int atk(Enemy t, int base, Card c) { return atk(t, base, c, null); }
	public int atk(Enemy t, int base, Card c, AtkOpt o)
	{
		if (t == null || t.dead) t = randAlive();
		if (t == null) return 0;
		int dmg = calcDmg(base, c, t, o);
		String style = c != null ? c.def().st : "none";
		cb.ca.maxHit = Math.max(cb.ca.maxHit, dmg);
		if (t.eprot != null && t.eprot.equals(style)) cb.ca.hitProt++;
		int r = dealToEnemy(t, dmg, o != null && o.pierce, style, true);
		if (t.has("adapt") && !t.dead && Arrays.asList("melee", "ranged", "magic").contains(style))
		{
			t.hitsBy.merge(style, 1, Integer::sum);
			if (t.hitsBy.get(style) >= 3 && !style.equals(t.eprot)) { t.eprot = style; t.hitsBy.clear(); fx("en" + t.uid, "💠 Wards " + Defs.styleName(style), "mv"); }
		}
		return r;
	}
	public int atkAll(int base, Card c, AtkOpt o) { int s = 0; for (Enemy e : alive()) s += atk(e, base, c, o); return s; }
	public void hitN(Enemy t, int d, Card c, int n, AtkOpt o)
	{
		AtkOpt oo = o == null ? new AtkOpt() : o.copy();
		if (n > 1) oo.mh = true;
		for (int i = 0; i < n; i++) atk(t, d, c, oo);
	}

	int dealToEnemy(Enemy e, int dmg, boolean pierce, String style, boolean isAttack)
	{
		if (e.dead) return 0;
		int blocked = 0;
		if (!pierce) { blocked = Math.min(e.block, dmg); e.block -= blocked; }
		int un = dmg - blocked;
		e.hp -= un;
		run.addStat("dmg", Math.max(0, un));
		fx("en" + e.uid, un > 0 ? "-" + un : (blocked > 0 ? "🛡" + blocked : "0"), un > 0 ? "hit" : "miss");
		if (isAttack && "melee".equals(style) && e.has("magmahide")) hurtPlayer(e.s("magmahide"));
		if (isAttack && e.has("thorns")) hurtPlayer(e.s("thorns"));
		if (e.hp <= 0) killEnemy(e);
		return Math.max(0, un);
	}
	void killEnemy(Enemy e)
	{
		if (e.def.reborn > 0 && !e.reborn)
		{
			e.reborn = true; e.hp = e.max = e.def.reborn; e.n = e.def.n + " Reborn"; e.st.clear(); e.st.put("str", 2); e.block = 0;
			toast("💀 " + e.def.n + " pulls its bones back together... it rises again!");
			return;
		}
		e.dead = true; e.hp = 0;
		run.addStat("kills", 1);
		if (cb != null) cb.p.spec = Math.min(100, cb.p.spec + 15);
		if (e.stolen > 0) { gold(e.stolen); toast("💰 Recovered " + e.stolen + " stolen coins"); }
		if (has("spirit_jar")) ppGain(3);
		if (has("victory_ribbon")) cb.p.energy += 1;
		if (e.def.split != null) for (int i = 0; i < 2; i++) spawn(e.def.split, false);
		if (e.def.split3) for (String id : new String[]{"blobk", "blobr", "blobg"}) spawn(id, false);
		if ((e.boss || e.elite) && !e.minion)
		{
			boolean anyBoss = alive().stream().anyMatch(x -> (x.boss || x.elite) && !x.minion);
			if (!anyBoss) for (Enemy m : alive()) if (m.minion) { m.dead = true; m.hp = 0; }
		}
	}
	void spawn(String id, boolean minion)
	{
		if (alive().size() >= 5) return;
		Enemy e = mkEnemy(id, minion);
		chooseIntent(e);
		cb.enemies.add(e);
	}

	public static final class Hit { public final int d; public final String note; Hit(int d, String n) { this.d = d; note = n; } }

	public Hit enemyHit(Enemy e, Fx fx)
	{
		Combat.PlayerState p = cb.p;
		double dd = fx.d + e.s("str");
		if (e.has("weak")) dd *= .75;
		if (p.has("low")) dd *= 1.5;
		int d = (int) Math.floor(dd);
		String note = "";
		if ("adaptive".equals(fx.st)) { /* chooses a style you are not praying */ }
		else if ("melee".equals(fx.st) && e.has("frozen")) { d = 0; note = "frozen"; }
		else if (fx.st.equals(p.protect) && !fx.pierce) { d = 0; note = "prot"; }
		else if ("fire".equals(fx.st)) { if (p.has("fireproof") || p.has("flameward")) { d = 0; note = "prot"; } else if (has("fireproof_cloak")) d = (int) Math.floor(d * .25); }
		if ("melee".equals(fx.st) && d > 0) { if (p.has("evade")) { d = 0; note = "prot"; } else if (p.has("barrier")) d = d / 2; }
		if (d > 0 && has("guardian_shell")) d = Math.max(0, d - 2);
		return new Hit(d, note);
	}
	int hurtPlayer(int d)
	{
		Combat.PlayerState p = cb.p;
		if (d <= 0) { fx("hero", "0", "miss"); return 0; }
		int b = Math.min(p.block, d);
		p.block -= b;
		int un = d - b;
		if (un > 0) loseHp(un); else fx("hero", "🛡" + b, "miss");
		return un;
	}
	public int incoming()
	{
		int s = 0;
		for (Enemy e : alive())
		{
			if (e.has("stun")) continue;
			Move mv = e.def.moves.get(e.intent);
			if (mv == null) continue;
			for (Fx f : mv.fx) if ("atk".equals(f.a)) s += enemyHit(e, f).d * f.h;
		}
		return s;
	}

	void doMove(Enemy e)
	{
		Move mv = e.def.moves.get(e.intent);
		if (mv == null) return;
		fx("en" + e.uid, mv.n, "mv");
		for (Fx f : mv.fx)
		{
			if (e.dead || run.hp <= 0) return;
			switch (f.a)
			{
				case "atk":
				{
					Fx f2 = f;
					if ("adaptive".equals(f.st))
					{
						List<String> opts = new ArrayList<>(Arrays.asList("melee", "ranged", "magic"));
						opts.remove(cb.p.protect);
						f2 = new Fx(); f2.a = "atk"; f2.d = f.d; f2.h = f.h; f2.st = pick(opts); f2.pierce = f.pierce; f2.leech = f.leech;
						fx("en" + e.uid, Defs.styleName(f2.st) + "!", "mv");
					}
					if ("melee".equals(f2.st) && e.has("frozen")) { fx("en" + e.uid, "❄️ Frozen!", "mv"); break; }
					for (int i = 0; i < f.h; i++)
					{
						if (e.dead || run.hp <= 0) break;
						Hit r = enemyHit(e, f2);
						if ("prot".equals(r.note)) { fx("hero", "💠 Warded", "mv"); if (f2.st.equals(cb.p.protect)) cb.ca.prot++; }
						int raw = (int) Math.floor((f.d + e.s("str")) * (e.has("weak") ? .75 : 1));
						if (cb.p.has("mirror") && !"prot".equals(r.note)) dealToEnemy(e, raw * cb.p.s("mirror") / 100, true, "none", false);
						int lost = hurtPlayer(r.d);
						if (f.leech && lost > 0 && !e.dead) { e.hp = Math.min(e.max, e.hp + lost); fx("en" + e.uid, "+" + lost, "heal"); }
						if (cb.p.has("thorn_charm") && r.d > 0 && !e.dead) dealToEnemy(e, cb.p.s("recoil"), false, "none", false);
					}
					break;
				}
				case "blk": eBlock(e, f.v); break;
				case "disprot": if (cb.p.protect != null) { cb.p.protect = null; run.protect = null; fx("hero", "💠 Ward shattered!", "mv"); } break;
				case "revive":
				{
					Enemy dd = null;
					for (Enemy x : cb.enemies) if (x.dead && !x.boss && !x.elite && !"rekindler".equals(x.id) && x != e) dd = x;
					if (dd != null && alive().size() < 5)
					{
						dd.dead = false; dd.hp = (int) Math.ceil(dd.max / 2.0); dd.st.clear(); dd.st.putAll(dd.def.passive); dd.block = 0; dd.hist.clear(); dd.turn = 0;
						chooseIntent(dd);
						fx("en" + e.uid, "✨ " + dd.n + " rises!", "mv");
					}
					else eBlock(e, 12);
					break;
				}
				case "blkall": for (Enemy x : alive()) eBlock(x, f.v); break;
				case "buff": addSt(e.st, f.s, f.v); break;
				case "buffall": for (Enemy x : alive()) addSt(x.st, f.s, f.v); break;
				case "deb": applyP(f.s, f.v); break;
				case "heal": e.hp = Math.min(e.max, e.hp + f.v); fx("en" + e.uid, "+" + f.v, "heal"); break;
				case "healall": for (Enemy x : alive()) { x.hp = Math.min(x.max, x.hp + f.v); fx("en" + x.uid, "+" + f.v, "heal"); } break;
				case "healboss":
				{
					Enemy b = null;
					for (Enemy x : alive()) if ((x.boss || x.elite) && x != e) { b = x; break; }
					if (b != null) { if (b.hp < b.max) cb.ca.healed++; b.hp = Math.min(b.max, b.hp + f.v); fx("en" + b.uid, "+" + f.v, "heal"); }
					break;
				}
				case "summon": for (int i = 0; i < f.n; i++) spawn(f.id, true); break;
				case "card": for (int i = 0; i < f.n; i++) addCard(f.id, f.to == null ? "disc" : f.to, false); fx("hero", "🃏+" + f.n, "mv"); break;
				case "steal": { int s = Math.min(run.gold, f.v); run.gold -= s; e.stolen += s; if (s > 0) fx("hero", "-" + s + " coins", "mv"); break; }
				case "drainpp": run.pp = Math.max(0, run.pp - f.v); fx("hero", "💞-" + f.v, "pp"); break;
				case "zphase":
				{
					List<String> order = Arrays.asList("green", "red", "blue");
					e.phase = order.get((order.indexOf(e.phase) + 1) % 3);
					e.weak = "blue".equals(e.phase) ? "ranged" : "magic";
					e.n = "Ophira (" + ("green".equals(e.phase) ? "Verdant" : "red".equals(e.phase) ? "Magma" : "Azure") + ")";
					break;
				}
				default: break;
			}
		}
	}
	void eBlock(Enemy e, int v)
	{
		if (e.has("nobl")) { fx("en" + e.uid, "✂️ No Block", "mv"); return; }
		e.block += (int) Math.floor(v * (e.has("drain") ? .75 : 1));
	}

	// ======================== card play ========================
	public String playableReason(Card c)
	{
		CardDef d = c.def();
		if (d.unplay) return "Unplayable";
		if (ccost(c) > cb.p.energy) return "Not enough energy";
		if (cspec(c) > 0 && cb.p.spec < cspec(c)) return "Not enough Surge";
		if (crn(c) > 0 && cb.p.runes < crn(c)) return "Not enough Motes";
		if (d.pp > 0 && run.pp < d.pp) return "Not enough Bond";
		return null;
	}

	/** Play the card at hand index; tIdx is an enemy index or -1. Returns an error message or null. */
	public String playCard(int idx, int tIdx)
	{
		if (cb == null || cb.over || idx < 0 || idx >= cb.hand.size()) return null;
		Card c = cb.hand.get(idx);
		String why = playableReason(c);
		if (why != null) return why;
		CardDef d = c.def();
		Combat.PlayerState p = cb.p;
		if (tIdx >= 0 && tIdx < cb.enemies.size() && !cb.enemies.get(tIdx).dead) cb.target = tIdx;
		Enemy t = "enemy".equals(ctg(c)) ? curTarget() : null;
		int rn = crn(c);
		p.energy -= ccost(c);
		if (cspec(c) > 0) cb.ca.specs++;
		p.spec -= cspec(c);
		if (d.pp > 0) run.pp -= d.pp;
		cb.hand.remove(idx);
		cb.sel = null; cb.played++;
		run.addStat("played", 1);
		if (rn > 0)
		{
			p.runes -= rn;
			if (p.has("echo")) { Enemy r = randAlive(); if (r != null) dealToEnemy(r, p.s("echo"), false, "none", false); }
			if (p.has("echoall")) for (Enemy e : alive()) dealToEnemy(e, p.s("echoall"), false, "none", false);
		}
		if ("skl".equals(d.t)) for (Enemy e : alive()) if (e.has("enrage")) addSt(e.st, "str", e.s("enrage"));
		boolean isAtk = "atk".equals(d.t);
		Defs.V v = new Defs.V(cval(c));
		if (d.f != null) d.f.run(this, v, t, c);
		if (isAtk && p.has("twinshot") && !alive().isEmpty() && rng.nextDouble() * 100 < p.s("twinshot"))
		{
			toast("🔁 Echo Quiver: double shot!");
			d.f.run(this, v, t != null && !t.dead ? t : ("enemy".equals(ctg(c)) ? curTarget() : null), c);
		}
		if (isAtk) cb.atks++;
		if (isAtk && p.has("charge")) addSt(p.st, "charge", -1);
		if (!"pow".equals(d.t)) { if (cex(c)) cb.exh.add(c); else cb.disc.add(c); }
		if (run.hp <= 0) { gameOver(); return null; }
		checkWin();
		return null;
	}

	boolean checkWin()
	{
		if (cb == null || cb.over) return cb != null && cb.over;
		if (!alive().isEmpty()) return false;
		cb.over = true;
		winCombat();
		return true;
	}

	public void endTurn()
	{
		if (cb == null || cb.over) return;
		cb.sel = null;
		Combat.PlayerState p = cb.p;
		for (Card c : new ArrayList<>(cb.hand))
		{
			if ("s_burn".equals(c.id)) hurtPlayer(2);
			if ("s_fumes".equals(c.id)) applyP("poison", 2);
		}
		for (int i = 0; i < p.s("wisps"); i++) { Enemy r = randAlive(); if (r != null) dealToEnemy(r, 5, false, "none", false); }
		if (run.hp <= 0) { gameOver(); return; }
		if (checkWin()) return;
		List<Card> keep = new ArrayList<>();
		for (Card c : cb.hand) { if (c.def().eth) cb.exh.add(c); else if (cret(c)) keep.add(c); else cb.disc.add(c); }
		cb.hand = keep;
		p.st.remove("tstr");
		cb.fresh = new HashSet<>();
		if (p.protect != null)
		{
			int cost = protCost();
			if (run.pp >= cost) { run.pp -= cost; cb.ca.prayed++; }
			else { p.protect = null; toast("💞 Out of Bond! Your ward fades."); }
		}
		for (Enemy e : new ArrayList<>(cb.enemies))
		{
			if (e.dead || cb.over) continue;
			e.block = 0;
			if (e.has("poison")) { dealToEnemy(e, e.s("poison"), true, "none", false); addSt(e.st, "poison", -1); }
			if (!e.dead && e.has("venom")) { dealToEnemy(e, e.s("venom"), true, "none", false); e.st.put("venom", Math.min(20, e.s("venom") + 1)); }
			if (e.dead) { if (alive().isEmpty()) break; continue; }
			if (e.has("stun")) { e.st.remove("stun"); fx("en" + e.uid, "💫 Stunned", "mv"); }
			else doMove(e);
			if (run.hp <= 0) break;
			for (String s : new String[]{"weak", "low", "frozen", "drain", "nobl"}) if (e.has(s)) addSt(e.st, s, -1);
			if (e.has("growth")) addSt(e.st, "str", e.s("growth"));
			e.hist.add(e.intent);
			e.turn++;
		}
		for (String s : new String[]{"weak", "low", "drain", "flameward"}) if (p.has(s) && !cb.fresh.contains(s)) addSt(p.st, s, -1);
		cb.fresh = null;
		if (run.hp <= 0) { gameOver(); return; }
		if (checkWin()) return;
		for (Enemy e : alive()) if (e.turn == e.hist.size()) chooseIntent(e);
		for (Enemy e : cb.enemies) if (!e.dead && e.intent == null) chooseIntent(e);
		run.protect = p.protect;
		startPlayerTurn(false);
	}

	public void setWard(String style)
	{
		if (cb == null) return;
		cb.p.protect = style != null && style.equals(cb.p.protect) ? null : style;
		run.protect = cb.p.protect;
	}

	public boolean escape()
	{
		if (cb == null || "boss".equals(cb.kind)) { toast("There is no escaping a boss fight!"); return false; }
		cb.over = true; run.protect = cb.p.protect; cb = null;
		toast("🎆 You fire the flare and slip away!");
		goMap();
		return true;
	}

	public String usePotion(int i)
	{
		String id = run.potions[i];
		if (id == null) return null;
		Defs.PotDef pd = Defs.POTS.get(id);
		boolean inFight = "combat".equals(screen) && cb != null;
		if (!inFight && !pd.anytime) return "Can only be used in combat.";
		run.potions[i] = null;
		if (inFight) cb.ca.pots++;
		if ("escape_flare".equals(id)) { if (!escape()) run.potions[i] = id; return null; }
		pd.f.accept(this);
		if (run.hp <= 0 && cb != null) gameOver();
		return null;
	}
	public void dropPotion(int i) { run.potions[i] = null; }

	// ======================== rewards ========================
	public static final class RewardItem
	{
		public String k, id, boss;
		public int v;
		public List<Card> cards;
		public List<String> ids;
		public boolean rare, done;
	}

	String rollRarity(String kind)
	{
		if ("boss".equals(kind)) return "R";
		double r = rng.nextDouble();
		double rr = ("elite".equals(kind) ? .12 : .05) + (has("lucky_coin") ? .05 : 0), ur = "elite".equals(kind) ? .42 : .33;
		return r < rr ? "R" : r < rr + ur ? "U" : "C";
	}
	public List<Card> rewardCards(String kind)
	{
		List<Card> out = new ArrayList<>();
		int guard = 0;
		while (out.size() < 3 && guard++ < 80)
		{
			String rar = rollRarity(kind);
			String cls = run.cls;
			double roll = rng.nextDouble();
			if (roll < .08) { List<String> o = new ArrayList<>(Arrays.asList("W", "R", "M")); o.remove(run.cls); cls = pick(o); }
			else if (roll < .2) cls = "N";
			final String fc = cls;
			List<CardDef> pool = Defs.CARDS.values().stream().filter(d -> d.cls.equals(fc) && d.r.equals(rar)).collect(Collectors.toList());
			if (pool.isEmpty()) pool = Defs.CARDS.values().stream().filter(d -> d.cls.equals(run.cls) && d.r.equals(rar)).collect(Collectors.toList());
			CardDef d = pick(pool);
			if (out.stream().anyMatch(c -> c.id.equals(d.id))) continue;
			out.add(mkCard(d.id, rng.nextDouble() < Math.min(.35, (run.act - 1) * .09)));
		}
		return out;
	}

	String eliteKey()
	{
		for (Enemy e : cb.enemies) if (!e.minion && e.def.elite) return e.id;
		return cb.enemies.get(0).id;
	}

	void winCombat()
	{
		String kind = cb.kind;
		run.protect = cb.p.protect;
		if (has("ember_collar")) heal(4);
		run.addStat("boss".equals(kind) ? "bosses" : "elite".equals(kind) ? "elites" : "fights", 1);
		int g = "boss".equals(kind) ? rint(85, 105) : "elite".equals(kind) ? rint(28, 38) : rint(12, 20);
		g += (run.act - 1) * 5;
		if (has("lucky_coin")) g = (int) Math.floor(g * 1.3);
		List<RewardItem> items = new ArrayList<>();
		RewardItem gi = new RewardItem(); gi.k = "gold"; gi.v = g; items.add(gi);
		String key = "boss".equals(kind) ? (run.boss.isEmpty() ? null : run.boss.get(0)) : "elite".equals(kind) ? eliteKey() : null;
		if (key != null) clogKC(key);
		Progress.CaX x = new Progress.CaX();
		x.kind = kind; x.key = key; x.turns = cb.turn; x.act = run.act; x.maxHp = run.maxHp;
		x.taken = cb.ca.taken; x.pots = cb.ca.pots; x.prayed = cb.ca.prayed; x.prot = cb.ca.prot; x.specs = cb.ca.specs;
		x.maxHit = cb.ca.maxHit; x.hitProt = cb.ca.hitProt; x.healed = cb.ca.healed; x.minHp = cb.ca.minHp;
		caCheck("fight", x);
		if ("elite".equals(kind)) { RewardItem r = new RewardItem(); r.k = "relic"; r.id = randRelic(rollRelicRarity()); items.add(r); }
		if (rng.nextDouble() < ("monster".equals(kind) ? .4 : .55) || "boss".equals(kind))
		{
			RewardItem r = new RewardItem(); r.k = "potion"; r.id = pick(new ArrayList<>(Defs.POTS.keySet())); items.add(r);
		}
		RewardItem ci = new RewardItem(); ci.k = "card"; ci.cards = rewardCards(kind); items.add(ci);
		if ("elite".equals(kind) && rng.nextDouble() < .25) { RewardItem r = new RewardItem(); r.k = "card"; r.cards = rewardCards("elite"); r.rare = true; items.add(r); }
		if ("boss".equals(kind))
		{
			String bossId = key;
			int rate = Defs.PET_RATE[Math.min(5, run.wild)];
			if (bossId != null && Defs.PETS.containsKey(bossId) && rng.nextDouble() < 1.0 / rate)
			{
				run.relics.removeIf(r -> r.startsWith("pet_"));
				gainRelic("pet_" + bossId);
				Meta m = meta();
				if (m.pet(bossId) == 0) clogNew(Defs.PETS.get(bossId));
				m.pets.put(bossId, m.pet(bossId) + 1);
				m.petSel = bossId;
				saveMeta();
				RewardItem r = new RewardItem(); r.k = "pet"; r.id = "pet_" + bossId; r.boss = bossId; items.add(0, r);
				toastLater("🥚 A tiny hatchling peeks out and decides to follow you!");
			}
			if (run.act == Defs.ACT_N && rng.nextDouble() < 1.0 / rate)
			{
				Meta m = meta();
				List<String> own = m.vrare.get(run.cls);
				double tot = 0;
				for (String k : Defs.VRARE.keySet()) tot += k.equals(run.cls) ? 40 : 30;
				double roll = rng.nextDouble() * tot;
				String hit = null;
				for (String k : Defs.VRARE.keySet()) { roll -= k.equals(run.cls) ? 40 : 30; if (roll < 0) { hit = Defs.VRARE.get(k); break; } }
				if (hit == null) hit = Defs.VRARE.get("M");
				if (!own.contains(hit)) clogNew(Defs.CARDS.get(hit).n + " (legendary)");
				own.add(hit);
				saveMeta();
				RewardItem r = new RewardItem(); r.k = "vrare"; r.id = hit; items.add(0, r);
				toastLater("🌟 Legendary move learned: " + Defs.CARDS.get(hit).n + "!");
			}
			List<String> pool = Defs.RELICS.values().stream().filter(r -> "B".equals(r.r) && !has(r.id) && !(isEnergyRelic(r.id) && energyRelics() >= ENERGY_CAP)).map(r -> r.id).collect(Collectors.toList());
			shuffle(pool);
			if (run.act < Defs.ACT_N && !pool.isEmpty()) { RewardItem r = new RewardItem(); r.k = "boss"; r.ids = new ArrayList<>(pool.subList(0, Math.min(3, pool.size()))); items.add(r); }
		}
		rewards = items;
		rwKind = kind;
		screen = "reward";
		cb = null;
	}

	/** Claim a simple reward (gold/relic/potion). Cards and boss relics go through {@link #picker}. */
	public void takeReward(int i)
	{
		RewardItem it = rewards.get(i);
		if (it.done) return;
		switch (it.k)
		{
			case "gold": gold(it.v); it.done = true; break;
			case "relic": gainRelic(it.id); it.done = true; break;
			case "potion": if (gainPotion(it.id)) it.done = true; else toast("Your satchel is full (discard a supply first)."); break;
			case "card": openPicker("Choose a card", it.cards, "take", c -> { run.deck.add(c); it.done = true; }, false); break;
			default: break;
		}
	}
	public void takeBossRelic(RewardItem it, String id) { gainRelic(id); it.done = true; }

	public void rewardsDone()
	{
		if ("boss".equals(rwKind))
		{
			if (run.act == Defs.ACT_N)
			{
				Meta m = meta();
				String k = run.cls;
				m.wins.put(k, m.wins(k) + 1);
				unlocked = null;
				if (run.wild >= m.wild(k) && m.wild(k) < 5) { m.wild.put(k, Math.min(5, run.wild + 1)); unlocked = m.wild(k); }
				saveMeta();
				store.del("run");
				Progress.CaX x = new Progress.CaX();
				x.cls = k; x.wild = run.wild; x.cooks = run.cooks; x.deck = run.deck.size();
				caCheck("run", x);
				screen = "win";
				return;
			}
			run.hp = run.maxHp; run.pp = run.maxPP;
			newAct(run.act + 1);
		}
		rewards = null;
		goMap();
	}

	public void gameOver()
	{
		if ("over".equals(screen)) return;
		if (cb != null) cb.over = true;
		store.del("run");
		cb = null;
		screen = "over";
	}

	// ======================== picker ========================
	public static final class Picker
	{
		public String title, mode;
		public List<Card> cards;
		public Consumer<Card> cb;
		public boolean noCancel;
	}
	public void openPicker(String title, List<Card> cards, String mode, Consumer<Card> cbk, boolean noCancel)
	{
		if (cards.isEmpty())
		{
			if ("event".equals(screen) && ev != null) ev.res = "There was nothing to choose.";
			else toast("No cards to choose from.");
			return;
		}
		Picker p = new Picker();
		p.title = title; p.cards = cards; p.mode = mode; p.cb = cbk; p.noCancel = noCancel;
		picker = p;
	}
	public void pickCard(Card c) { Picker p = picker; picker = null; if (p != null && c != null) p.cb.accept(c); }
	public void cancelPicker() { if (picker != null && !picker.noCancel) picker = null; }

	// ======================== map ========================
	Run.MapState genMap()
	{
		int rows = 10 + run.wild, cols = 7;
		Map<String, Run.MapNode> nodes = new LinkedHashMap<>();
		Set<String> edges = new HashSet<>();
		for (int p = 0; p < 6; p++)
		{
			int c = p == 0 ? rint(0, 2) : p == 1 ? rint(4, 6) : rint(0, 6);
			for (int r = 0; r < rows; r++)
			{
				String k = r + "," + c;
				if (!nodes.containsKey(k)) nodes.put(k, new Run.MapNode(r, c));
				if (r == rows - 1) break;
				int nc = Math.max(0, Math.min(cols - 1, c + rint(-1, 1)));
				if (nc == c + 1 && edges.contains(r + "," + (c + 1) + ">" + (r + 1) + "," + c)) nc = c;
				if (nc == c - 1 && edges.contains(r + "," + (c - 1) + ">" + (r + 1) + "," + c)) nc = c;
				edges.add(k + ">" + (r + 1) + "," + nc);
				c = nc;
			}
		}
		Map<String, List<String>> parents = new LinkedHashMap<>();
		for (String e : edges)
		{
			String[] ab = e.split(">");
			if (!nodes.get(ab[0]).next.contains(ab[1])) nodes.get(ab[0]).next.add(ab[1]);
			parents.computeIfAbsent(ab[1], z -> new ArrayList<>()).add(ab[0]);
		}
		List<String> keys = new ArrayList<>(nodes.keySet());
		keys.sort((a, b) -> nodes.get(a).r - nodes.get(b).r);
		String[] types = {"monster", "event", "elite", "rest", "shop"};
		int[] weights = {50, 22, 11, 12, 6};
		for (String k : keys)
		{
			Run.MapNode n = nodes.get(k);
			if (n.r == 0) n.type = "monster";
			else if (n.r == rows - 1) n.type = "rest";
			else if (n.r == rows / 2) n.type = "treasure";
			else
			{
				for (int t = 0; t < 12; t++)
				{
					int tot = 0;
					List<String> okT = new ArrayList<>();
					List<Integer> okW = new ArrayList<>();
					for (int i = 0; i < types.length; i++)
					{
						String ty = types[i];
						if (("elite".equals(ty) || "rest".equals(ty)) && n.r < 3) continue;
						if ("rest".equals(ty) && n.r == rows - 2) continue;
						if ("shop".equals(ty) && n.r < 2) continue;
						okT.add(ty); okW.add(weights[i]); tot += weights[i];
					}
					double r = rng.nextDouble() * tot;
					String ch = "monster";
					for (int i = 0; i < okT.size(); i++) { r -= okW.get(i); if (r <= 0) { ch = okT.get(i); break; } }
					List<String> ps = new ArrayList<>();
					for (String x : parents.getOrDefault(k, Collections.emptyList())) ps.add(nodes.get(x).type);
					if (Arrays.asList("elite", "rest", "shop").contains(ch) && ps.contains(ch) && t < 11) continue;
					n.type = ch;
					break;
				}
			}
			if (n.r == rows - 1) n.next = new ArrayList<>(Collections.singletonList("boss"));
		}
		Run.MapNode boss = new Run.MapNode(rows, 3);
		boss.type = "boss";
		nodes.put("boss", boss);
		Run.MapState m = new Run.MapState();
		m.nodes = nodes;
		m.rows = rows;
		return m;
	}
	void newAct(int act)
	{
		run.act = act;
		run.map = genMap();
		run.pos = null;
		run.visited = new ArrayList<>();
		run.actFights = 0;
		run.boss = new ArrayList<>(pick(Defs.ENC.get(act).boss));
		run.lastEnc = null;
		run.lastElite = null;
		toast("Act " + act + ": " + Defs.ACTS[act][0]);
	}
	public List<String> availNodes()
	{
		if (run.pos == null)
		{
			List<String> l = new ArrayList<>();
			for (Map.Entry<String, Run.MapNode> en : run.map.nodes.entrySet()) if (en.getValue().r == 0) l.add(en.getKey());
			return l;
		}
		return run.map.nodes.get(run.pos).next;
	}
	public void goMap() { screen = "map"; picker = null; saveRun(); }
	public void saveRun() { if (run != null) store.set("run", gson.toJson(run)); }

	public void enterNode(String k)
	{
		if (!availNodes().contains(k)) return;
		run.pos = k;
		run.visited.add(k);
		run.floor++;
		run.addStat("floors", 1);
		String type = run.map.nodes.get(k).type;
		if ("event".equals(type))
		{
			double r = rng.nextDouble();
			type = r < .14 ? "monster" : r < .2 ? "treasure" : "event";
			if (!"event".equals(type)) toast("monster".equals(type) ? "Ambush!" : "You found a supply cache!");
		}
		Defs.ActEnc enc = Defs.ENC.get(run.act);
		switch (type)
		{
			case "monster":
			{
				List<List<String>> pool = run.actFights < 3 ? enc.easy : enc.norm;
				List<String> e;
				do { e = pick(pool); } while (pool.size() > 1 && String.join(",", e).equals(run.lastEnc));
				run.lastEnc = String.join(",", e);
				run.actFights++;
				startCombat(e, "monster");
				break;
			}
			case "elite":
			{
				List<String> e;
				do { e = pick(enc.elite); } while (String.join(",", e).equals(run.lastElite));
				run.lastElite = String.join(",", e);
				startCombat(e, "elite");
				break;
			}
			case "boss": startCombat(run.boss, "boss"); break;
			case "rest": restDone = null; screen = "rest"; break;
			case "shop": shop = genShop(); screen = "shop"; break;
			case "treasure": treasureOpen = false; treasureTxt = null; screen = "treasure"; break;
			default: startEvent(); break;
		}
	}

	// ======================== run start / continue ========================
	public void newRun(String cls, int wild, String petSel)
	{
		Defs.ClassDef c = Defs.CLASSES.get(cls);
		run = new Run();
		run.uidc = 1;
		run.cls = cls; run.wild = wild; run.hp = c.hp; run.maxHp = c.hp; run.gold = 99; run.pp = 40; run.maxPP = 40;
		for (String id : Defs.STARTER.get(cls)) run.deck.add(mkCard(id, false));
		for (String id : meta().vrare.get(cls)) { Card pc = mkCard(id, false); pc.perm = true; run.deck.add(pc); }
		run.act = 1;
		if (wild >= 3) { run.maxHp = (int) Math.floor(run.maxHp * .9); run.hp = run.maxHp; }
		gainRelic(c.relic);
		if (petSel != null && meta().pet(petSel) > 0 && Defs.RELICS.containsKey("pet_" + petSel)) gainRelic("pet_" + petSel);
		gainPotion("bond_tonic");
		run.seenU = null;
		clogSync();
		newAct(1);
		goMap();
	}

	public boolean hasSave() { return store.get("run") != null; }
	public Run peekSave()
	{
		try { return gson.fromJson(store.get("run"), Run.class); } catch (Exception e) { return null; }
	}
	public boolean continueRun()
	{
		Run r = peekSave();
		if (r == null || r.map == null) return false;
		int n0 = r.deck.size();
		r.deck.removeIf(c -> !Defs.CARDS.containsKey(c.id));
		r.relics.removeIf(id -> !Defs.RELICS.containsKey(id));
		for (int i = 0; i < r.potions.length; i++) if (r.potions[i] != null && !Defs.POTS.containsKey(r.potions[i])) r.potions[i] = null;
		if (r.stats == null) r.stats = new LinkedHashMap<>();
		run = r;
		if (r.deck.size() < n0) toast((n0 - r.deck.size()) + " retired cards were removed from your deck");
		goMap();
		return true;
	}
	public void abandon() { store.del("run"); cb = null; screen = "over"; }
	public void quitToTitle() { if (cb == null && "map".equals(screen)) saveRun(); cb = null; screen = "title"; }

	// ======================== shop ========================
	public static final class Shop
	{
		public final List<ShopItem> cards = new ArrayList<>(), relics = new ArrayList<>(), pots = new ArrayList<>();
		public int removeCost;
		public boolean removed;
	}
	public static final class ShopItem { public Card c; public String id; public int p; public boolean sale, sold; }

	Shop genShop()
	{
		double pm = has("gilded_saddle") ? 1.25 : 1;
		Shop s = new Shop();
		for (String r : new String[]{"C", "C", "U", "U", "R"})
		{
			CardDef d;
			int gg = 0;
			List<CardDef> pool = Defs.CARDS.values().stream().filter(x -> x.cls.equals(run.cls) && x.r.equals(r)).collect(Collectors.toList());
			do { d = pick(pool); final String did = d.id; if (s.cards.stream().noneMatch(z -> z.c.id.equals(did))) break; } while (gg++ < 20);
			ShopItem it = new ShopItem(); it.c = mkCard(d.id, false); it.p = price(r, pm); s.cards.add(it);
		}
		for (String r : new String[]{"C", "U"})
		{
			List<CardDef> pool = Defs.CARDS.values().stream().filter(x -> "N".equals(x.cls) && x.r.equals(r)).collect(Collectors.toList());
			ShopItem it = new ShopItem(); it.c = mkCard(pick(pool).id, false); it.p = price(r, pm); s.cards.add(it);
		}
		ShopItem sale = s.cards.get(rint(0, 4));
		sale.p = sale.p / 2; sale.sale = true;
		for (String r : new String[]{"C", "U", "R"})
		{
			String id = randRelic(r);
			if (id != null && s.relics.stream().noneMatch(x -> x.id.equals(id)))
			{
				String rr = Defs.RELICS.get(id).r;
				int base = "C".equals(rr) ? 150 : "U".equals(rr) ? 230 : 300;
				ShopItem it = new ShopItem(); it.id = id; it.p = (int) Math.round((base + rint(-15, 15)) * pm); s.relics.add(it);
			}
		}
		List<String> pk = shuffle(new ArrayList<>(Defs.POTS.keySet()));
		for (int i = 0; i < 3; i++) { ShopItem it = new ShopItem(); it.id = pk.get(i); it.p = (int) Math.round(rint(48, 75) * pm); s.pots.add(it); }
		s.removeCost = (int) Math.round((75 + run.removes * 25) * pm);
		return s;
	}
	private int price(String r, double pm)
	{
		int base = "C".equals(r) ? 50 : "U".equals(r) ? 78 : 150;
		return (int) Math.round(base * (0.9 + rng.nextDouble() * .2) * pm);
	}
	public String buy(String kind, int i)
	{
		ShopItem it = ("c".equals(kind) ? shop.cards : "r".equals(kind) ? shop.relics : shop.pots).get(i);
		if (it.sold) return null;
		if (run.gold < it.p) return "Not enough coins";
		if ("p".equals(kind) && !gainPotion(it.id)) return "Satchel full";
		run.gold -= it.p;
		if ("c".equals(kind)) run.deck.add(it.c);
		if ("r".equals(kind)) gainRelic(it.id);
		it.sold = true;
		return null;
	}
	public String buyRemove()
	{
		if (shop.removed) return null;
		if (run.gold < shop.removeCost) return "Not enough coins";
		openPicker("Remove a card", new ArrayList<>(run.deck), "remove", c -> { run.gold -= shop.removeCost; run.deck.remove(c); run.removes++; shop.removed = true; }, false);
		return null;
	}

	// ======================== rest / treasure ========================
	public int cookHeal() { return (int) Math.floor(run.maxHp * (run.wild >= 4 ? .2 : .3)); }
	public void cook() { run.cooks++; int h = cookHeal(); heal(h); restDone = "You cook a warm meal and rest by the fire. +" + h + " HP."; }
	public void smith()
	{
		List<Card> l = run.deck.stream().filter(Engine::canUpgrade).collect(Collectors.toList());
		openPicker("Train: upgrade a card", l, "upgrade", c -> { c.up = true; restDone = "You and your partner train until sundown. Upgraded " + cname(c) + "."; }, false);
	}
	public void altar() { run.maxPP += 3; run.pp = run.maxPP; restDone = "You spend a quiet evening with your partner. Bond " + run.pp + "/" + run.maxPP + "."; }
	public void openCasket()
	{
		int g = rint(40, 70) + run.act * 10;
		gold(g);
		String id = randRelic(rollRelicRarity());
		gainRelic(id);
		treasureOpen = true;
		treasureTxt = "🪙 " + g + " coins" + (id != null ? " and " + Defs.RELICS.get(id).em + " " + Defs.RELICS.get(id).n + ": " + Defs.RELICS.get(id).x : "");
	}

	// ======================== events ========================
	public static final class EvOpt
	{
		public final String t;
		final BooleanSupplier dis;
		final Supplier<String> f;
		EvOpt(String t, BooleanSupplier dis, Supplier<String> f) { this.t = t; this.dis = dis; this.f = f; }
		public boolean disabled() { return dis != null && dis.getAsBoolean(); }
	}
	public static final class EventDef
	{
		public final String id, n, em, t;
		final List<Integer> acts;
		final Supplier<List<EvOpt>> o;
		EventDef(String id, String n, String em, List<Integer> acts, String t, Supplier<List<EvOpt>> o) { this.id = id; this.n = n; this.em = em; this.acts = acts; this.t = t; this.o = o; }
	}
	public static final class EventState { public EventDef ev; public List<EvOpt> opts; public String res; }

	private static List<Integer> acts(Integer... a) { return Arrays.asList(a); }
	private static final List<Integer> ALL = acts(1, 2, 3, 4, 5);
	private EvOpt opt(String t, Supplier<String> f) { return new EvOpt(t, null, f); }
	private EvOpt opt(String t, BooleanSupplier dis, Supplier<String> f) { return new EvOpt(t, dis, f); }
	private void floorHp() { if (run.hp <= 0) run.hp = 1; }

	List<EventDef> events()
	{
		List<EventDef> E = new ArrayList<>();
		E.add(new EventDef("wishwell", "The Wishing Well", "⛲", ALL, "A mossy well hums with old magic. A voice bubbles up: \"Toss in a thought, traveler, and I'll grant one wish.\"", () -> Arrays.asList(
			opt("Wish for strength: upgrade 2 random cards", () ->
			{
				List<Card> up = shuffle(run.deck.stream().filter(Engine::canUpgrade).collect(Collectors.toList()));
				up = up.subList(0, Math.min(2, up.size()));
				for (Card c : up) c.up = true;
				return up.isEmpty() ? "Nothing to upgrade." : "Upgraded: " + up.stream().map(Engine::cname).collect(Collectors.joining(", "));
			}),
			opt("Wish for wealth: gain 60 coins", () -> { gold(60); return "Coins bubble up out of the water. +60 coins."; }))));
		E.add(new EventDef("picnic", "The Picnic Granny", "🧺", ALL, "\"Oh, you look famished, dear! And your little friend too! Sit, sit, have a sandwich!\"", () -> Arrays.asList(
			opt("Share her sandwiches: heal 15 HP", () -> { heal(15); return "Your partner steals the crusts. +15 HP."; }),
			opt("Ask for something to go: add a Grilled Fish card", () -> { run.deck.add(mkCard("n_grilledfish", false)); return "She wraps a grilled fish in a napkin. Added Grilled Fish to your deck."; }),
			opt("Swipe her purse: lose 6 HP, gain 40 coins", () -> { loseHp(6); gold(40); floorHp(); return "She whacks you with a rolling pin (−6 HP), but you get away with the purse. +40 coins. Shameful."; }))));
		E.add(new EventDef("armwrestle", "The Arm-Wrestling Champ", "💪", acts(1, 2), "A huge tamer slams a fist on a stump. \"Nobody's beaten me in forty bouts! Try it, or share my mystery stew!\"", () -> Arrays.asList(
			opt("Arm wrestle: 50% for +75 coins, else lose 8 HP", () -> { if (rng.nextDouble() < .5) { gold(75); return "You slam his arm down! The crowd cheers and he pays up: +75 coins."; } loseHp(8); floorHp(); return "He nearly throws you into a tree. −8 HP."; }),
			opt("Share the stew: heal 12 HP, add a Dizzy card", () -> { heal(12); run.deck.add(mkCard("s_dizzy", false)); return "It's... a stew. +12 HP, but the room is spinning. (Dizzy added)"; }),
			opt("Walk away", () -> "He shouts that you're chicken. Your partner growls back."))));
		E.add(new EventDef("nest", "A Nest of Eggs", "🥚", ALL, "A worried mother bird flutters down. \"My chick hatched and wandered off! Bring back the right egg and I'll reward you!\"", () ->
		{
			int ok = rint(0, 2);
			List<EvOpt> l = new ArrayList<>();
			String[] ns = {"speckled", "striped", "spotted"};
			for (int i = 0; i < 3; i++)
			{
				final int fi = i;
				l.add(opt("Fetch the " + ns[i] + " egg", () ->
				{
					if (fi == ok) { String id = randRelic("C"); gainRelic(id); return "That's the one! She gives you: " + (id != null ? Defs.RELICS.get(id).n : "a grateful chirp"); }
					loseHp(5); floorHp();
					return "Wrong egg! Its real mother pecks you all the way out of the grove. −5 HP.";
				}));
			}
			return l;
		}));
		E.add(new EventDef("catking", "The Cat King's Island", "🐈", ALL, "You wash up on a tiny island. A very large cat in a paper crown demands tribute. \"Fish, human. Bring me fish. Or else.\"", () -> Arrays.asList(
			opt("Fish for the King: lose 8 HP, remove a card", () -> run.deck.size() < 2, () -> { loseHp(8); floorHp(); openPicker("Remove a card", new ArrayList<>(run.deck), "remove", c -> { run.deck.remove(c); eventResult("The King is satisfied. Removed " + cname(c) + "."); }, true); return null; }),
			opt("Raid his treasury: gain 50 coins, become Wanted (curse)", () -> { gold(50); run.deck.add(mkCard("k_wanted", false)); return "You pocket his coins while he naps. +50 coins. But now there are posters with your face on them."; }),
			opt("Paddle away quietly", () -> "You slip off while he's distracted by a moth."))));
		E.add(new EventDef("oldtamer", "The Retired Tamer", "🧓", ALL, "\"Back in my day we caught creatures with nothing but a net and good manners. What do you want, whippersnapper?\"", () -> Arrays.asList(
			opt("Pay 60 coins: remove a card", () -> run.gold < 60, () -> { openPicker("Remove a card", new ArrayList<>(run.deck), "remove", c -> { run.gold -= 60; run.deck.remove(c); eventResult("He takes your coins and some bad habits. Removed " + cname(c) + "."); }, false); return null; }),
			opt("Run his errands: lose 10 HP, upgrade a card", () -> { loseHp(10); floorHp(); openPicker("Upgrade a card", run.deck.stream().filter(Engine::canUpgrade).collect(Collectors.toList()), "upgrade", c -> { c.up = true; eventResult("Exhausting, but educational. Upgraded " + cname(c) + "."); }, true); return null; }),
			opt("Leave", () -> "\"Kids these days...\""))));
		E.add(new EventDef("shrine", "The Overgrown Shrine", "⛩️", acts(2), "A shrine swallowed by thorns. Offerings left here strengthen the bond between tamer and partner... if the shamans don't notice.", () -> Arrays.asList(
			opt("Leave an offering: full Bond, +5 Max Bond (risky)", () -> { run.maxPP += 5; run.pp = run.maxPP; if (rng.nextDouble() < .5) { toast("The Thorn Shamans attack!"); startCombat(Arrays.asList("thornshaman", "thornshaman"), "monster"); return null; } return "A warm glow passes between you and your partner. Max Bond +5, fully restored."; }),
			opt("Rest quietly: restore 15 Bond", () -> { ppGain(15); return "You and your partner sit together a while. +15 Bond."; }))));
		E.add(new EventDef("arena", "The Back-Alley Arena", "🏟️", acts(1, 2), "A crowd roars around a dusty ring. A smirking rival offers a wager: \"Winner takes the pot.\"", () -> Arrays.asList(
			opt("Bet half your coins: 50/50 to double them", () -> run.gold < 20, () -> { int s = run.gold / 2; if (rng.nextDouble() < .5) { gold(s); return "Your partner wins it in one pounce! +" + s + " coins."; } run.gold -= s; return "Knocked out of the ring in three moves. −" + s + " coins."; }),
			opt("Watch and learn: upgrade a random attack", () -> { List<Card> a = shuffle(run.deck.stream().filter(c -> "atk".equals(c.def().t) && canUpgrade(c)).collect(Collectors.toList())); if (!a.isEmpty()) { a.get(0).up = true; return "You pick up a new trick. Upgraded " + cname(a.get(0)) + "."; } return "Nothing new to learn."; }),
			opt("Leave", () -> "Smart."))));
		E.add(new EventDef("courier", "The Mysterious Courier", "🎁", ALL, "A courier on a giant snail hands you a parcel, says \"Sign here,\" and is gone before you can find a pen.", () -> Arrays.asList(
			opt("Open the parcel", () ->
			{
				double r = rng.nextDouble();
				if (r < .4) { String id = randRelic(rollRelicRarity()); gainRelic(id); return "Inside: " + (id != null ? Defs.RELICS.get(id).n : "packing peanuts") + "!"; }
				if (r < .8) { String p = pick(new ArrayList<>(Defs.POTS.keySet())); return gainPotion(p) ? "Inside: " + Defs.POTS.get(p).n + "." : "Some supplies, but your satchel is full."; }
				run.deck.add(mkCard("k_haunt", false));
				return "A ghostly wail escapes the box. You are Haunted (curse).";
			}),
			opt("Leave it", () -> "Probably addressed to someone else anyway."))));
		E.add(new EventDef("berries", "A Berry Grove", "🫐", ALL, "Bushes heavy with ripe berries. No predators in sight, just bees.", () -> Arrays.asList(
			opt("Pick berries: add 2 Trail Berry cards", () -> { run.deck.add(mkCard("n_trailberry", false)); run.deck.add(mkCard("n_trailberry", false)); return "Two handfuls for the road. Your partner already ate a third."; }),
			opt("Nap in the shade: heal 12 HP", () -> { heal(12); return "The buzzing of bees is weirdly soothing. +12 HP."; }))));
		E.add(new EventDef("camp", "An Abandoned Camp", "⛺", ALL, "A poacher camp, empty and cold. Gear still lies scattered, but the air feels wrong.", () -> Arrays.asList(
			opt("Loot the camp: gain a random Rare card, become Haunted", () -> { CardDef d = pick(Defs.CARDS.values().stream().filter(x -> x.cls.equals(run.cls) && "R".equals(x.r)).collect(Collectors.toList())); run.deck.add(mkCard(d.id, false)); run.deck.add(mkCard("k_haunt", false)); return "You learn " + d.n + " from a battered notebook. Something follows you out... (Haunted)"; }),
			opt("Free the caged creatures: restore 15 Bond", () -> { ppGain(15); return "They scamper off happily. Your partner beams at you. +15 Bond."; }))));
		E.add(new EventDef("dojo", "The Mountain Dojo", "🥋", acts(2, 3, 4, 5), "Four old masters meditate under a waterfall. \"Survive a lesson, and take a technique with you.\"", () -> Arrays.asList(
			opt("Take the lesson: lose 12 HP, learn a master technique", () -> { loseHp(12); floorHp(); String id = pick(Arrays.asList("w_laststand", "w_hungrybite", "w_piercefang", "w_stomp")); run.deck.add(mkCard(id, false)); return "The lesson is painful (−12 HP), but you learn " + Defs.CARDS.get(id).n + "!"; }),
			opt("Bow and leave", () -> "The masters nod without opening their eyes."))));
		E.add(new EventDef("skytrial", "The Sky Trial", "🌩️", acts(2, 3, 4, 5), "A storm spirit coils around a stone pillar. \"Stand in the lightning, little tamer, and the sky will teach you.\"", () -> Arrays.asList(
			opt("Accept: lose 15 HP, choose a Rare card", () -> { loseHp(15); floorHp(); List<Card> cs = rewardCards("boss"); openPicker("The sky's lesson", cs, "take", c -> { run.deck.add(c); eventResult("Your hair will never lie flat again. Added " + cname(c) + "."); }, true); return null; }),
			opt("Decline", () -> "\"Hmph. Wise, or cowardly?\""))));
		E.add(new EventDef("fruit", "The Glowing Fruit", "🍑", ALL, "A single fruit glows on a lonely tree. It seems to be... humming at you.", () -> Arrays.asList(
			opt("Eat the fruit: +6 Max HP", () -> { run.maxHp += 6; run.hp += 6; return "Tastes like sunshine. Max HP +6."; }),
			opt("Sell the fruit: gain 35 coins", () -> { gold(35); return "+35 coins."; }))));
		return E;
	}

	void startEvent()
	{
		List<EventDef> all = events();
		List<EventDef> pool = all.stream().filter(e -> e.acts.contains(run.act) && !run.seenEv.contains(e.id)).collect(Collectors.toList());
		if (pool.isEmpty()) pool = all.stream().filter(e -> e.acts.contains(run.act)).collect(Collectors.toList());
		EventDef e = pick(pool);
		run.seenEv.add(e.id);
		ev = new EventState();
		ev.ev = e;
		ev.opts = e.o.get();
		screen = "event";
	}
	public void chooseEvent(int i)
	{
		EvOpt o = ev.opts.get(i);
		if (o.disabled()) return;
		String r = o.f.get();
		if (r != null) ev.res = r;
	}
	void eventResult(String t) { ev.res = t; if (!"combat".equals(screen)) screen = "event"; }


	// ======================== save codes ========================
	/** A backup code of account progress (WB1:base64 JSON). Runs in progress stay on this device. */
	public String exportCode()
	{
		com.google.gson.JsonObject o = new com.google.gson.JsonObject();
		o.addProperty("game", "wildbound");
		o.addProperty("v", 1);
		o.addProperty("t", System.currentTimeMillis());
		o.add("meta", gson.toJsonTree(meta()));
		String json = gson.toJson(o);
		return "WB1:" + java.util.Base64.getEncoder().encodeToString(json.getBytes(java.nio.charset.StandardCharsets.UTF_8));
	}

	/** Parse a backup code. Throws IllegalArgumentException with a readable message. */
	public Meta parseCode(String code)
	{
		String c = code == null ? "" : code.replaceAll("\\s+", "");
		if (!c.startsWith("WB1:")) throw new IllegalArgumentException("That is not a Wildbound save code (it should start with WB1:).");
		com.google.gson.JsonObject o;
		try
		{
			String json = new String(java.util.Base64.getDecoder().decode(c.substring(4)), java.nio.charset.StandardCharsets.UTF_8);
			o = gson.fromJson(json, com.google.gson.JsonObject.class);
		}
		catch (RuntimeException e)
		{
			throw new IllegalArgumentException("The code looks damaged or incomplete. Copy the whole thing and try again.");
		}
		if (o == null || !o.has("game") || !"wildbound".equals(o.get("game").getAsString()) || !o.has("meta"))
		{
			throw new IllegalArgumentException("That save code is from an unsupported version.");
		}
		Meta m;
		try { m = gson.fromJson(o.get("meta"), Meta.class); }
		catch (RuntimeException e) { throw new IllegalArgumentException("That save code is from an unsupported version."); }
		if (m == null || m.v != 2) throw new IllegalArgumentException("That save code is from an unsupported version.");
		m.fix();
		return m;
	}

	/** Replace account progress with an imported save. */
	public void importMeta(Meta m)
	{
		meta = m;
		m.fix();
		saveMeta();
	}

	public static String summary(Meta m)
	{
		int kc = 0;
		for (int v : m.clog.kc.values()) kc += v;
		long pets = m.pets.values().stream().filter(x -> x != null && x > 0).count();
		int wins = m.wins("W") + m.wins("R") + m.wins("M");
		return wins + " win" + (wins == 1 ? "" : "s") + " · " + kc + " boss/elite wins · " + pets + " hatchling" + (pets == 1 ? "" : "s") + " · " + m.ca.size() + " trials";
	}

	// ======================== field journal ========================
	void clogNew(String name) { toastLater("📖 New Field Journal entry: " + name); }
	void clogKC(String key) { Meta m = meta(); m.clog.kc.put(key, m.kc(key) + 1); saveMeta(); }

	/** Log cards and relics newly added to the run (call after any action). */
	public void clogSync()
	{
		if (run == null) return;
		if (run.seenU == null)
		{
			run.seenU = new HashSet<>();
			for (Card c : run.deck) run.seenU.add(c.uid);
			run.seenR = new ArrayList<>(run.relics);
			return;
		}
		boolean dirty = false;
		List<String> fresh = new ArrayList<>();
		Meta m = meta();
		for (Card c : run.deck)
		{
			if (!run.seenU.add(c.uid)) continue;
			CardDef d = c.def();
			if (d == null || c.perm || !Arrays.asList("W", "R", "M", "N").contains(d.cls) || !Arrays.asList("C", "U", "R").contains(d.r)) continue;
			Integer n = m.clog.cards.get(c.id);
			if (n == null) fresh.add(d.n);
			m.clog.cards.put(c.id, (n == null ? 0 : n) + 1);
			dirty = true;
		}
		for (String id : run.relics)
		{
			if (run.seenR.contains(id)) continue;
			run.seenR.add(id);
			RelicDef d = Defs.RELICS.get(id);
			if (d == null || "S".equals(d.r) || "P".equals(d.r)) continue;
			Integer n = m.clog.relics.get(id);
			if (n == null) fresh.add(d.n);
			m.clog.relics.put(id, (n == null ? 0 : n) + 1);
			dirty = true;
		}
		if (dirty) saveMeta();
		if (!fresh.isEmpty()) clogNew(fresh.size() > 1 ? fresh.size() + " items" : fresh.get(0));
	}

	// ======================== tamer trials ========================
	void caCheck(String ev, Progress.CaX x)
	{
		Meta m = meta();
		List<Progress.Task> fresh = new ArrayList<>();
		for (Progress.Task t : Progress.TASKS)
		{
			if (m.ca.containsKey(t.id) || !t.ev.equals(ev)) continue;
			boolean ok;
			try { ok = t.f.test(x, m); } catch (RuntimeException e) { ok = false; }
			if (ok) { m.ca.put(t.id, System.currentTimeMillis()); fresh.add(t); }
		}
		if (fresh.isEmpty()) return;
		saveMeta();
		for (Progress.Task t : fresh)
		{
			String tn = Progress.tier(t.tier).name;
			toastLater("🏆 " + tn + " trial complete: " + t.n + "!");
		}
	}
}
