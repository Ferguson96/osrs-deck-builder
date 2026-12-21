package com.wildbound.game;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Tamer Trials (achievements) and Field Journal groupings. */
public final class Progress
{
	private Progress() { }

	/** Data handed to a task check. Fight checks use the fight fields; run checks use cls/wild/cooks/deck. */
	public static final class CaX
	{
		public String kind, key, cls;
		public int turns, act, maxHp, taken, pots, prayed, prot, specs, maxHit, hitProt, healed, minHp, wild, cooks, deck;
	}

	public interface Check { boolean test(CaX x, Meta m); }

	public static final class Tier
	{
		public final String id, name;
		public final int pts;
		public final int color;
		Tier(String id, String name, int pts, int color) { this.id = id; this.name = name; this.pts = pts; this.color = color; }
	}

	public static final class Task
	{
		public final String id, tier, area, type, n, x, ev;
		final Check f;
		Task(String id, String tier, String area, String type, String n, String x, String ev, Check f) { this.id = id; this.tier = tier; this.area = area; this.type = type; this.n = n; this.x = x; this.ev = ev; this.f = f; }
	}

	public static final List<Tier> TIERS = Arrays.asList(
		new Tier("easy", "Novice", 1, 0x7fd18b), new Tier("medium", "Adept", 2, 0x6fc3ff), new Tier("hard", "Expert", 3, 0xb48cff),
		new Tier("elite", "Veteran", 4, 0xff8fd0), new Tier("master", "Master", 5, 0xff7a59), new Tier("gm", "Legend", 6, 0xffd24a));

	public static Tier tier(String id) { for (Tier t : TIERS) if (t.id.equals(id)) return t; return TIERS.get(0); }

	public static final List<Task> TASKS = new ArrayList<>();

	private static void T(String id, String tier, String area, String type, String n, String x, String ev, Check f) { TASKS.add(new Task(id, tier, area, type, n, x, ev, f)); }
	private static Check fk(String key) { return (x, m) -> key.equals(x.key); }
	private static Check fk(String key, Check f) { return (x, m) -> key.equals(x.key) && f.test(x, m); }
	private static boolean allKc(Meta m, String... k) { for (String s : k) if (m.kc(s) <= 0) return false; return true; }

	static
	{
		// Novice
		T("noob", "easy", "General", "Wins", "First Steps", "Win your first fight.", "fight", (x, m) -> true);
		T("pyre1", "easy", "Pyrewyrm", "Wins", "Wyrm Tamer", "Defeat the Pyrewyrm.", "fight", fk("pyrewyrm"));
		T("prism1", "easy", "Prismhorn", "Wins", "Shattered Crystal", "Defeat Prismhorn.", "fight", fk("prismhorn"));
		T("rumble1", "easy", "Rumblehorn", "Wins", "Hold Your Ground", "Defeat Rumblehorn.", "fight", fk("rumblehorn"));
		T("moss1", "easy", "Mossmother", "Wins", "Weed Whacker", "Defeat the Mossmother.", "fight", fk("mossmother"));
		T("dig1", "easy", "Digmaw", "Wins", "Whack-a-Digmaw", "Defeat Digmaw.", "fight", fk("digmaw"));
		T("iron1", "easy", "Ironhide Golem", "Wins", "Scrap Metal", "Defeat the Ironhide Golem.", "fight", fk("ironhide"));
		T("ward1", "easy", "General", "Mechanical", "Perfect Ward", "Block an attack with a ward and win the fight.", "fight", (x, m) -> x.prot >= 1);
		T("surge3", "easy", "General", "Mechanical", "Surge Protector", "Use 3 Surge cards in a single fight.", "fight", (x, m) -> x.specs >= 3);
		T("quick", "easy", "General", "Speed", "Quick Work", "Win a fight in 2 turns or fewer.", "fight", (x, m) -> x.turns <= 2);
		// Adept
		T("grave1", "medium", "Gravemaw", "Wins", "Lay It to Rest", "Defeat Gravemaw.", "fight", fk("gravemaw"));
		T("ursa1", "medium", "Ursalith", "Wins", "Bear Necessities", "Defeat Ursalith.", "fight", fk("ursalith"));
		T("silk1", "medium", "Silk Queen", "Wins", "Web Breaker", "Defeat the Silk Queen.", "fight", fk("silkqueen"));
		T("hydra1", "medium", "Tri-Head Hydra", "Wins", "Three Heads Are Better", "Defeat the Tri-Head Hydra.", "fight", fk("hydra"));
		T("wilds5", "medium", "Thornwood Wilds", "Wins", "Lord of the Thornwood", "Defeat all five Thornwood elites.", "fight", (x, m) -> allKc(m, "glitchwisp", "broodempress", "ringleader", "sentinel", "hydra"));
		T("rumblep", "medium", "Rumblehorn", "Perfection", "Untouchable", "Defeat Rumblehorn without taking damage.", "fight", fk("rumblehorn", (x, m) -> x.taken == 0));
		T("pyres", "medium", "Pyrewyrm", "Speed", "Wyrm Speed-Runner", "Defeat the Pyrewyrm in 6 turns or fewer.", "fight", fk("pyrewyrm", (x, m) -> x.turns <= 6));
		T("hit40", "medium", "General", "Mechanical", "Big Hitter", "Deal 40 or more damage with a single hit.", "fight", (x, m) -> x.maxHit >= 40);
		T("pyre5", "medium", "Pyrewyrm", "Wins", "Wyrm Veteran", "Defeat the Pyrewyrm 5 times.", "fight", (x, m) -> m.kc("pyrewyrm") >= 5);
		T("wnopot", "medium", "Thornwood Wilds", "Restriction", "Travel Light", "Defeat a Thornwood boss without using a supply.", "fight", (x, m) -> Arrays.asList("gravemaw", "ursalith", "silkqueen").contains(x.key) && x.pots == 0);
		// Expert
		T("brut1", "hard", "Brutusk", "Wins", "Herd Breaker", "Defeat Brutusk, Alpha of the Herd.", "fight", fk("brutusk"));
		T("khar1", "hard", "Kharvex", "Wins", "Pyre Quencher", "Defeat Kharvex, Alpha of the Pyre.", "fight", fk("kharvex"));
		T("sera1", "hard", "Seraphyn", "Wins", "Dawnbreaker", "Defeat Seraphyn, Alpha of the Dawn.", "fight", fk("seraphyn"));
		T("sky1", "hard", "Skyrend", "Wins", "Grounded", "Defeat Skyrend, Alpha of the Storm.", "fight", fk("skyrend"));
		T("aur1", "hard", "Aurorax", "Wins", "Eye of the Storm", "Defeat Aurorax.", "fight", fk("aurorax"));
		T("cind1", "hard", "Cindermaw", "Wins", "Fireproof", "Defeat Cindermaw.", "fight", fk("cindermaw"));
		T("oph1", "hard", "Ophira", "Wins", "Snake Charmer", "Defeat Ophira.", "fight", fk("ophira"));
		T("prismmech", "hard", "Prismhorn", "Mechanical", "Read the Ward", "Defeat Prismhorn without ever attacking into its ward.", "fight", fk("prismhorn", (x, m) -> x.hitProt == 0));
		T("graves", "hard", "Gravemaw", "Speed", "Gravemaw Speed-Runner", "Defeat Gravemaw in 8 turns or fewer.", "fight", fk("gravemaw", (x, m) -> x.turns <= 8));
		T("ursanw", "hard", "Ursalith", "Restriction", "Bare Paws", "Defeat Ursalith without using a ward.", "fight", fk("ursalith", (x, m) -> x.prayed == 0));
		// Veteran
		T("magma1", "elite", "Magmaroth", "Wins", "King of the Caldera", "Defeat Magmaroth.", "fight", fk("magmaroth"));
		T("quetz1", "elite", "Stormquetzal", "Wins", "Storm Chaser", "Defeat the Stormquetzal.", "fight", fk("quetzal"));
		T("moons", "elite", "Lunaris", "Wins", "Over the Moons", "Defeat the Crimson, Azure and Eclipse Lunaris.", "fight", (x, m) -> allKc(m, "lunarisr", "lunarisb", "lunarise"));
		T("chim1", "elite", "Starfall Spire", "Wins", "Double Trouble", "Defeat the Orbmane Chimera and Bullwark.", "fight", fk("chimera"));
		T("alphas", "elite", "Frostpeak Range", "Wins", "Alpha Slayer", "Defeat all four Alphas of Frostpeak.", "fight", (x, m) -> allKc(m, "brutusk", "kharvex", "seraphyn", "skyrend"));
		T("win1", "elite", "General", "Endurance", "Champion of the Isles", "Win a run.", "run", (x, m) -> true);
		T("aurnp", "elite", "Aurorax", "Restriction", "Storm Without Supplies", "Defeat Aurorax without using a supply.", "fight", fk("aurorax", (x, m) -> x.pots == 0));
		T("cindp", "elite", "Cindermaw", "Perfection", "Not a Scratch", "Defeat Cindermaw without taking damage.", "fight", fk("cindermaw", (x, m) -> x.taken == 0));
		T("ophs", "elite", "Ophira", "Speed", "Ophira Speed-Runner", "Defeat Ophira in 8 turns or fewer.", "fight", fk("ophira", (x, m) -> x.turns <= 8));
		T("hit75", "elite", "General", "Mechanical", "Heavy Hitter", "Deal 75 or more damage with a single hit.", "fight", (x, m) -> x.maxHit >= 75);
		// Master
		T("sol1", "master", "Solaris", "Wins", "Eclipse the Sun", "Defeat Solaris.", "fight", fk("solaris"));
		T("all3", "master", "General", "Endurance", "Jack of All Trades", "Win a run with every tamer.", "run", (x, m) -> m.wins("W") > 0 && m.wins("R") > 0 && m.wins("M") > 0);
		T("feral3", "master", "Feral Rank", "Endurance", "Into the Wild", "Win a run on Feral Rank 3 or higher.", "run", (x, m) -> x.wild >= 3);
		T("cindnw", "master", "Cindermaw", "Restriction", "No Ward Needed", "Defeat Cindermaw without using a ward.", "fight", fk("cindermaw", (x, m) -> x.prayed == 0));
		T("magheal", "master", "Magmaroth", "Mechanical", "Mender Hater", "Defeat Magmaroth without his menders ever healing him.", "fight", fk("magmaroth", (x, m) -> x.healed == 0));
		T("aurs", "master", "Aurorax", "Speed", "Aurorax Speed-Runner", "Defeat Aurorax in 10 turns or fewer.", "fight", fk("aurorax", (x, m) -> x.turns <= 10));
		T("hit100", "master", "General", "Mechanical", "One-Hit Wonder", "Deal 100 or more damage with a single hit.", "fight", (x, m) -> x.maxHit >= 100);
		T("solnp", "master", "Solaris", "Restriction", "No Supplies, No Problem", "Defeat Solaris without using a supply.", "fight", fk("solaris", (x, m) -> x.pots == 0));
		// Legend
		T("feral5", "gm", "Feral Rank", "Endurance", "Wildbound Legend", "Win a run on Feral Rank 5.", "run", (x, m) -> x.wild >= 5);
		T("solhp", "gm", "Solaris", "Perfection", "Unbroken", "Defeat Solaris without dropping below half your max HP.", "fight", fk("solaris", (x, m) -> x.minHp >= x.maxHp / 2.0));
		T("magmas", "gm", "Magmaroth", "Speed", "Caldera Speed-Runner", "Defeat Magmaroth in 12 turns or fewer.", "fight", fk("magmaroth", (x, m) -> x.turns <= 12));
		T("norest", "gm", "General", "Endurance", "No Rest for the Wild", "Win a run without resting at a campfire.", "run", (x, m) -> x.cooks == 0);
		T("lean", "gm", "General", "Endurance", "Lean Deck", "Win a run with 15 or fewer cards in your deck.", "run", (x, m) -> x.deck <= 15);
		T("aurp", "gm", "Aurorax", "Perfection", "Calm Before the Storm", "Defeat Aurorax without taking damage.", "fight", fk("aurorax", (x, m) -> x.taken == 0));
	}

	public static int points(Meta m)
	{
		int p = 0;
		for (Task t : TASKS) if (m.ca.containsKey(t.id)) p += tier(t.tier).pts;
		return p;
	}

	public static int maxPoints()
	{
		int p = 0;
		for (Task t : TASKS) p += tier(t.tier).pts;
		return p;
	}

	// ---------------- Field Journal groupings ----------------
	public static final class Entry
	{
		public final String key, name;
		public final int act;
		Entry(String key, String name, int act) { this.key = key; this.name = name; this.act = act; }
	}

	public static List<Entry> bosses()
	{
		List<Entry> l = new ArrayList<>();
		for (int a = 1; a <= Defs.ACT_N; a++) for (List<String> b : Defs.ENC.get(a).boss) l.add(new Entry(b.get(0), Defs.EN.get(b.get(0)).n, a));
		return l;
	}

	public static List<Entry> elites()
	{
		List<Entry> l = new ArrayList<>();
		for (int a = 1; a <= Defs.ACT_N; a++)
		{
			for (List<String> enc : Defs.ENC.get(a).elite)
			{
				List<String> els = new ArrayList<>();
				for (String id : enc) if (Defs.EN.get(id).elite) els.add(id);
				String key = els.isEmpty() ? enc.get(0) : els.get(0);
				StringBuilder n = new StringBuilder();
				for (String id : els) n.append(n.length() > 0 ? " & " : "").append(Defs.EN.get(id).n);
				l.add(new Entry(key, n.toString(), a));
			}
		}
		return l;
	}
}
