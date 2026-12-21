package com.wildbound.game;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** Static definitions: cards, enemies, relics, potions, classes. */
public final class Defs
{
	private Defs() { }

	// ---------------- values ----------------
	public static final class V
	{
		private final Map<String, Integer> m;
		V(Map<String, Integer> m) { this.m = m; }
		public int g(String k) { Integer x = m.get(k); return x == null ? 0 : x; }
		public Integer raw(String k) { return m.get(k); }
	}

	public interface CardFx { void run(Engine g, V v, Enemy t, Card c); }

	// ---------------- cards ----------------
	public static final class CardDef
	{
		public String id, n, un, cls, t, r, x, ux, em = "", tg, utg, st;
		public int c;
		public Integer uc, uspec, urn;
		public int spec, rn, pp;
		public boolean ex, ret, uret, inn, uinn, nomod, unplay, eth;
		public Boolean uex;
		public final Map<String, Integer> v = new LinkedHashMap<>();
		public final Map<String, Integer> u = new LinkedHashMap<>();
		public CardFx f;

		public CardDef n(String s) { n = s; return this; }
		public CardDef un(String s) { un = s; return this; }
		public CardDef cls(String s) { cls = s; return this; }
		public CardDef t(String s) { t = s; return this; }
		public CardDef r(String s) { r = s; return this; }
		public CardDef c(int i) { c = i; return this; }
		public CardDef uc(int i) { uc = i; return this; }
		public CardDef spec(int i) { spec = i; return this; }
		public CardDef uspec(int i) { uspec = i; return this; }
		public CardDef rn(int i) { rn = i; return this; }
		public CardDef urn(int i) { urn = i; return this; }
		public CardDef pp(int i) { pp = i; return this; }
		public CardDef ex() { ex = true; return this; }
		public CardDef uex(boolean b) { uex = b; return this; }
		public CardDef uret() { uret = true; return this; }
		public CardDef uinn() { uinn = true; return this; }
		public CardDef tg(String s) { tg = s; return this; }
		public CardDef utg(String s) { utg = s; return this; }
		public CardDef st(String s) { st = s; return this; }
		public CardDef nomod() { nomod = true; return this; }
		public CardDef unplay() { unplay = true; return this; }
		public CardDef eth() { eth = true; return this; }
		public CardDef em(String s) { em = s; return this; }
		public CardDef x(String s) { x = s; return this; }
		public CardDef ux(String s) { ux = s; return this; }
		public CardDef v(Object... kv) { for (int i = 0; i < kv.length; i += 2) v.put((String) kv[i], (Integer) kv[i + 1]); return this; }
		public CardDef u(Object... kv) { for (int i = 0; i < kv.length; i += 2) u.put((String) kv[i], (Integer) kv[i + 1]); return this; }
		public CardDef f(CardFx fx) { f = fx; return this; }
	}

	public static final Map<String, CardDef> CARDS = new LinkedHashMap<>();
	static final Map<String, String> CLS_STYLE = new HashMap<>();
	static
	{
		CLS_STYLE.put("W", "melee"); CLS_STYLE.put("R", "ranged"); CLS_STYLE.put("M", "magic");
		CLS_STYLE.put("N", "none"); CLS_STYLE.put("T", "ranged"); CLS_STYLE.put("S", "none"); CLS_STYLE.put("K", "none");
	}

	static CardDef C(String id)
	{
		CardDef d = new CardDef();
		d.id = id;
		CARDS.put(id, d);
		return d;
	}

	static void finishCards()
	{
		for (CardDef d : CARDS.values())
		{
			if (d.st == null) d.st = "atk".equals(d.t) ? CLS_STYLE.get(d.cls) : "none";
			if (d.tg == null) d.tg = "atk".equals(d.t) ? "enemy" : "self";
		}
	}

	// ---------------- enemies ----------------
	public static final class Fx
	{
		public String a, st, s, id, to;
		public int d, h = 1, v, n;
		public boolean pierce, leech;
	}

	public static Fx A(int d) { return A(d, "melee", 1); }
	public static Fx A(int d, String st) { return A(d, st, 1); }
	public static Fx A(int d, String st, int h) { Fx f = new Fx(); f.a = "atk"; f.d = d; f.st = st; f.h = h; return f; }
	public static Fx P(int d, String st) { Fx f = A(d, st, 1); f.pierce = true; return f; }
	public static Fx L(int d, String st, int h) { Fx f = A(d, st, h); f.leech = true; return f; }
	public static Fx blk(int v) { return fx("blk", v); }
	public static Fx blkall(int v) { return fx("blkall", v); }
	public static Fx heal(int v) { return fx("heal", v); }
	public static Fx healall(int v) { return fx("healall", v); }
	public static Fx healboss(int v) { return fx("healboss", v); }
	public static Fx steal(int v) { return fx("steal", v); }
	public static Fx drainpp(int v) { return fx("drainpp", v); }
	public static Fx buff(String s, int v) { Fx f = fx("buff", v); f.s = s; return f; }
	public static Fx buffall(String s, int v) { Fx f = fx("buffall", v); f.s = s; return f; }
	public static Fx deb(String s, int v) { Fx f = fx("deb", v); f.s = s; return f; }
	public static Fx summon(String id, int n) { Fx f = fx("summon", 0); f.id = id; f.n = n; return f; }
	public static Fx card(String id, int n) { Fx f = fx("card", 0); f.id = id; f.n = n; return f; }
	public static Fx cardDraw(String id, int n) { Fx f = card(id, n); f.to = "draw"; return f; }
	public static Fx simple(String a) { return fx(a, 0); }
	static Fx fx(String a, int v) { Fx f = new Fx(); f.a = a; f.v = v; return f; }

	public static final class Move
	{
		public final String n;
		public final List<Fx> fx;
		Move(String n, Fx... fx) { this.n = n; this.fx = Arrays.asList(fx); }
	}

	public interface Ai { String pick(Enemy e, Engine g); }

	public static final class EnemyDef
	{
		public String id, n, em = "", weak;
		public int lo, hi, reborn;
		public boolean elite, boss, split3;
		public String split;
		public List<String> tags = Collections.emptyList();
		public final Map<String, Integer> passive = new LinkedHashMap<>();
		public final Map<String, Move> moves = new LinkedHashMap<>();
		public Ai ai;

		public EnemyDef n(String s) { n = s; return this; }
		public EnemyDef em(String s) { em = s; return this; }
		public EnemyDef hp(int a, int b) { lo = a; hi = b; return this; }
		public EnemyDef elite() { elite = true; return this; }
		public EnemyDef boss() { boss = true; return this; }
		public EnemyDef weak(String s) { weak = s; return this; }
		public EnemyDef tags(String... t) { tags = Arrays.asList(t); return this; }
		public EnemyDef passive(String k, int v) { passive.put(k, v); return this; }
		public EnemyDef reborn(int hp) { reborn = hp; return this; }
		public EnemyDef split(String id) { split = id; return this; }
		public EnemyDef split3() { split3 = true; return this; }
		public EnemyDef mv(String k, String name, Fx... fx) { moves.put(k, new Move(name, fx)); return this; }
		public EnemyDef ai(Ai a) { ai = a; return this; }
	}

	public static final Map<String, EnemyDef> EN = new LinkedHashMap<>();

	static EnemyDef E(String id)
	{
		EnemyDef d = new EnemyDef();
		d.id = id;
		EN.put(id, d);
		return d;
	}

	/** Cycle through moves by turn. */
	public static Ai cyc(String... k) { return (e, g) -> k[e.turn % k.length]; }

	/** Weighted random; never the same move three times in a row. */
	public static Ai wr(Object... kv)
	{
		final List<String> keys = new ArrayList<>();
		final List<Integer> ws = new ArrayList<>();
		for (int i = 0; i < kv.length; i += 2) { keys.add((String) kv[i]); ws.add((Integer) kv[i + 1]); }
		return (e, g) ->
		{
			int tot = 0;
			for (int w : ws) tot += w;
			for (int tries = 0; tries < 20; tries++)
			{
				double r = g.rng.nextDouble() * tot;
				String pick = keys.get(0);
				for (int i = 0; i < keys.size(); i++) { r -= ws.get(i); if (r <= 0) { pick = keys.get(i); break; } }
				List<String> h = e.hist;
				if (h.size() >= 2 && h.get(h.size() - 1).equals(pick) && h.get(h.size() - 2).equals(pick)) continue;
				return pick;
			}
			return keys.get(0);
		};
	}

	// ---------------- relics ----------------
	public static final class RelicDef
	{
		public final String id, n, em, r, x;
		public Consumer<Run> pick;
		public String boss;
		RelicDef(String id, String n, String em, String r, String x) { this.id = id; this.n = n; this.em = em; this.r = r; this.x = x; }
	}

	public static final Map<String, RelicDef> RELICS = new LinkedHashMap<>();

	static RelicDef RL(String id, String n, String em, String r, String x)
	{
		RelicDef d = new RelicDef(id, n, em, r, x);
		RELICS.put(id, d);
		return d;
	}

	// ---------------- potions ----------------
	public static final class PotDef
	{
		public final String id, n, em, x;
		public final boolean anytime;
		public final Consumer<Engine> f;
		PotDef(String id, String n, String em, boolean any, String x, Consumer<Engine> f) { this.id = id; this.n = n; this.em = em; this.anytime = any; this.x = x; this.f = f; }
	}

	public static final Map<String, PotDef> POTS = new LinkedHashMap<>();

	static void POT(String id, String n, String em, boolean any, String x, Consumer<Engine> f) { POTS.put(id, new PotDef(id, n, em, any, x, f)); }

	// ---------------- classes / statuses ----------------
	public static final class ClassDef
	{
		public final String id, n, em, relic, partner, kind, blurb;
		public final int hp;
		ClassDef(String id, String n, String em, int hp, String relic, String partner, String kind, String blurb) { this.id = id; this.n = n; this.em = em; this.hp = hp; this.relic = relic; this.partner = partner; this.kind = kind; this.blurb = blurb; }
	}

	public static final Map<String, ClassDef> CLASSES = new LinkedHashMap<>();
	public static final Map<String, List<String>> STARTER = new HashMap<>();

	public static final class StatusDef
	{
		public final String n, em, d;
		public final boolean bad;
		StatusDef(String n, String em, boolean bad, String d) { this.n = n; this.em = em; this.bad = bad; this.d = d; }
	}

	public static final Map<String, StatusDef> STATUS = new LinkedHashMap<>();

	static void ST(String k, String n, String em, boolean bad, String d) { STATUS.put(k, new StatusDef(n, em, bad, d)); }

	// ---------------- encounters / acts ----------------
	public static final class ActEnc
	{
		public final List<List<String>> easy = new ArrayList<>(), norm = new ArrayList<>(), elite = new ArrayList<>(), boss = new ArrayList<>();
	}

	public static final Map<Integer, ActEnc> ENC = new HashMap<>();
	public static final int ACT_N = 5;
	public static final String[][] ACTS = {
		{"", ""},
		{"Sunmeadow Isle", "Rolling grasslands where young creatures play and poachers prowl"},
		{"Thornwood Wilds", "A tangled forest ruled by feral packs and restless spirits"},
		{"Frostpeak Range", "Snowbound ridges held by the four Alphas"},
		{"Cinder Caldera", "A living volcano and the molten beasts that guard it"},
		{"Starfall Spire", "The sky temple of the Sunborne champion"},
	};
	/** Feral Rank challenges, cumulative. */
	public static final String[] WILD = {
		"Standard run.", "Elites have 10% more HP.", "Bosses have 10% more HP.", "Start with 10% less Max HP.",
		"Resting at campfires heals 20% instead of 30%.", "All enemies start combat with 1 Strength.",
	};

	// ---------------- hatchlings / legendary moves ----------------
	public static final Map<String, String> PETS = new LinkedHashMap<>();
	public static final int[] PET_RATE = {3000, 2000, 1300, 850, 550, 350};
	public static final Map<String, String> VRARE = new LinkedHashMap<>();
	public static final List<String> MEGA = Arrays.asList("w_cataclysm", "r_skypiercer", "m_eclipse");

	/** Display name of an attack style. */
	public static String styleName(String st)
	{
		if (st == null) return "Raw";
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

	private static boolean loaded;

	public static synchronized void load()
	{
		if (loaded) return;
		loaded = true;
		CardData.load();
		finishCards();
		EnemyData.load();
		MiscData.load();
	}
}
