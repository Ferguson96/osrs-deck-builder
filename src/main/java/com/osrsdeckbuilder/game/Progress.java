package com.osrsdeckbuilder.game;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Combat achievement tasks and collection-log groupings. */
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
		new Tier("easy", "Easy", 1, 0xcd7f32), new Tier("medium", "Medium", 2, 0xc0c7cf), new Tier("hard", "Hard", 3, 0x4aa3ff),
		new Tier("elite", "Elite", 4, 0xb26bff), new Tier("master", "Master", 5, 0xff4d4d), new Tier("gm", "Grandmaster", 6, 0xffd24a));

	public static Tier tier(String id) { for (Tier t : TIERS) if (t.id.equals(id)) return t; return TIERS.get(0); }

	public static final List<Task> TASKS = new ArrayList<>();

	private static void T(String id, String tier, String area, String type, String n, String x, String ev, Check f) { TASKS.add(new Task(id, tier, area, type, n, x, ev, f)); }
	private static Check fk(String key) { return (x, m) -> key.equals(x.key); }
	private static Check fk(String key, Check f) { return (x, m) -> key.equals(x.key) && f.test(x, m); }
	private static boolean allKc(Meta m, String... k) { for (String s : k) if (m.kc(s) <= 0) return false; return true; }

	static
	{
		// Easy
		T("noob", "easy", "General", "Kill Count", "Noob", "Win your first fight.", "fight", (x, m) -> true);
		T("elvarg1", "easy", "Elvarg", "Kill Count", "Dragon Slayer", "Defeat Elvarg.", "fight", fk("elvarg"));
		T("td1", "easy", "Tormented Demon", "Kill Count", "Demon Despatcher", "Defeat the Tormented Demon.", "fight", fk("tdemon"));
		T("obor1", "easy", "Obor", "Kill Count", "Obor Champion", "Defeat Obor.", "fight", fk("obor"));
		T("bryo1", "easy", "Bryophyta", "Kill Count", "Moss Boss", "Defeat Bryophyta.", "fight", fk("bryophyta"));
		T("mole1", "easy", "Giant Mole", "Kill Count", "Whack-a-Mole", "Defeat the Giant Mole.", "fight", fk("mole"));
		T("bkt1", "easy", "Black Knight Titan", "Kill Count", "Titan Toppler", "Defeat the Black Knight Titan.", "fight", fk("bkt"));
		T("flick", "easy", "General", "Mechanical", "Pray Flick", "Block an attack with a protection prayer and win the fight.", "fight", (x, m) -> x.prot >= 1);
		T("spec3", "easy", "General", "Mechanical", "Special Delivery", "Use 3 special attacks in a single fight.", "fight", (x, m) -> x.specs >= 3);
		T("quick", "easy", "General", "Speed", "Quick Kill", "Win a fight in 2 turns or fewer.", "fight", (x, m) -> x.turns <= 2);
		// Medium
		T("vet1", "medium", "Vet'ion", "Kill Count", "Skeleton Crew", "Defeat Vet'ion.", "fight", fk("vetion"));
		T("cal1", "medium", "Callisto", "Kill Count", "Bear Necessities", "Defeat Callisto.", "fight", fk("callisto"));
		T("ven1", "medium", "Venenatis", "Kill Count", "Arachnophobia", "Defeat Venenatis.", "fight", fk("venenatis"));
		T("kbd1", "medium", "King Black Dragon", "Kill Count", "Three Heads Are Better", "Defeat the King Black Dragon.", "fight", fk("kbd"));
		T("wildy5", "medium", "Wilderness", "Kill Count", "Wilderness Warlord", "Defeat all five Wilderness elites.", "fight", (x, m) -> allKc(m, "chaosele", "scorpia", "crazyarch", "revknight", "kbd"));
		T("oborp", "medium", "Obor", "Perfection", "Obor Perfection", "Defeat Obor without taking damage.", "fight", fk("obor", (x, m) -> x.taken == 0));
		T("elvs", "medium", "Elvarg", "Speed", "Elvarg Speed-Trialist", "Defeat Elvarg in 6 turns or fewer.", "fight", fk("elvarg", (x, m) -> x.turns <= 6));
		T("hit40", "medium", "General", "Mechanical", "Big Hitter", "Deal 40 or more damage with a single hit.", "fight", (x, m) -> x.maxHit >= 40);
		T("elv5", "medium", "Elvarg", "Kill Count", "Elvarg Veteran", "Defeat Elvarg 5 times.", "fight", (x, m) -> m.kc("elvarg") >= 5);
		T("wnopot", "medium", "Wilderness", "Restriction", "Supply Saver", "Defeat a Wilderness boss without using a potion.", "fight", (x, m) -> Arrays.asList("vetion", "callisto", "venenatis").contains(x.key) && x.pots == 0);
		// Hard
		T("gra1", "hard", "General Graardor", "Kill Count", "Big High War God", "Defeat General Graardor.", "fight", fk("graardor"));
		T("kri1", "hard", "K'ril Tsutsaroth", "Kill Count", "Demonic Defeat", "Defeat K'ril Tsutsaroth.", "fight", fk("kril"));
		T("zil1", "hard", "Commander Zilyana", "Kill Count", "Saradomin Strikes Back", "Defeat Commander Zilyana.", "fight", fk("zilyana"));
		T("kre1", "hard", "Kree'arra", "Kill Count", "Bird Is the Word", "Defeat Kree'arra.", "fight", fk("kree"));
		T("nex1", "hard", "Nex", "Kill Count", "Nex Survivor", "Defeat Nex.", "fight", fk("nex"));
		T("jad1", "hard", "TzTok-Jad", "Kill Count", "Fire Cape", "Defeat TzTok-Jad.", "fight", fk("jad"));
		T("zul1", "hard", "Zulrah", "Kill Count", "Snake Charmer", "Defeat Zulrah.", "fight", fk("zulrah"));
		T("tdmech", "hard", "Tormented Demon", "Mechanical", "Read the Prayer", "Defeat the Tormented Demon without ever attacking into its protection prayer.", "fight", fk("tdemon", (x, m) -> x.hitProt == 0));
		T("vets", "hard", "Vet'ion", "Speed", "Vet'ion Speed-Trialist", "Defeat Vet'ion in 8 turns or fewer.", "fight", fk("vetion", (x, m) -> x.turns <= 8));
		T("calnp", "hard", "Callisto", "Restriction", "Bare Knuckles", "Defeat Callisto without using a protection prayer.", "fight", fk("callisto", (x, m) -> x.prayed == 0));
		// Elite
		T("zuk1", "elite", "TzKal-Zuk", "Kill Count", "Infernal Cape", "Defeat TzKal-Zuk.", "fight", fk("zuk"));
		T("huey1", "elite", "The Hueycoatl", "Kill Count", "Serpent Slayer", "Defeat the Hueycoatl.", "fight", fk("hueycoatl"));
		T("moons", "elite", "Perilous Moons", "Kill Count", "Over the Moons", "Defeat the Blood, Blue and Eclipse Moons.", "fight", (x, m) -> allKc(m, "bloodmoon", "bluemoon", "eclipse"));
		T("mm1", "elite", "Fortis Colosseum", "Kill Count", "Double Trouble", "Defeat the Manticore and Minotaur.", "fight", fk("manticore"));
		T("gwd4", "elite", "God Wars Dungeon", "Kill Count", "Godslayer", "Defeat all four God Wars generals.", "fight", (x, m) -> allKc(m, "graardor", "kril", "zilyana", "kree"));
		T("win1", "elite", "General", "Stamina", "Champion of Gielinor", "Win a run.", "run", (x, m) -> true);
		T("nexnp", "elite", "Nex", "Restriction", "Nex Without Supplies", "Defeat Nex without using a potion.", "fight", fk("nex", (x, m) -> x.pots == 0));
		T("jadp", "elite", "TzTok-Jad", "Perfection", "Jad Perfection", "Defeat TzTok-Jad without taking damage.", "fight", fk("jad", (x, m) -> x.taken == 0));
		T("zuls", "elite", "Zulrah", "Speed", "Zulrah Speed-Trialist", "Defeat Zulrah in 8 turns or fewer.", "fight", fk("zulrah", (x, m) -> x.turns <= 8));
		T("hit75", "elite", "General", "Mechanical", "Heavy Hitter", "Deal 75 or more damage with a single hit.", "fight", (x, m) -> x.maxHit >= 75);
		// Master
		T("sol1", "master", "Sol Heredit", "Kill Count", "Glory of the Colosseum", "Defeat Sol Heredit.", "fight", fk("sol"));
		T("all3", "master", "General", "Stamina", "Jack of All Trades", "Win a run with every class.", "run", (x, m) -> m.wins("W") > 0 && m.wins("R") > 0 && m.wins("M") > 0);
		T("wild3", "master", "Wilderness", "Stamina", "Deep Wilderness", "Win a run on Wilderness 3 or higher.", "run", (x, m) -> x.wild >= 3);
		T("jadnp", "master", "TzTok-Jad", "Restriction", "Jad: No Prayer", "Defeat TzTok-Jad without using a protection prayer.", "fight", fk("jad", (x, m) -> x.prayed == 0));
		T("zukheal", "master", "TzKal-Zuk", "Mechanical", "Healer Hater", "Defeat TzKal-Zuk without his healers ever healing him.", "fight", fk("zuk", (x, m) -> x.healed == 0));
		T("nexs", "master", "Nex", "Speed", "Nex Speed-Trialist", "Defeat Nex in 10 turns or fewer.", "fight", fk("nex", (x, m) -> x.turns <= 10));
		T("hit100", "master", "General", "Mechanical", "One-Hit Wonder", "Deal 100 or more damage with a single hit.", "fight", (x, m) -> x.maxHit >= 100);
		T("solnp", "master", "Sol Heredit", "Restriction", "No Supplies, No Problem", "Defeat Sol Heredit without using a potion.", "fight", fk("sol", (x, m) -> x.pots == 0));
		// Grandmaster
		T("wild5", "gm", "Wilderness", "Stamina", "Wilderness Legend", "Win a run on Wilderness 5.", "run", (x, m) -> x.wild >= 5);
		T("solhp", "gm", "Sol Heredit", "Perfection", "Unbroken", "Defeat Sol Heredit without dropping below half your max HP.", "fight", fk("sol", (x, m) -> x.minHp >= x.maxHp / 2.0));
		T("zuks", "gm", "TzKal-Zuk", "Speed", "Inferno Speed-Runner", "Defeat TzKal-Zuk in 12 turns or fewer.", "fight", fk("zuk", (x, m) -> x.turns <= 12));
		T("norest", "gm", "General", "Stamina", "No Rest for the Wicked", "Win a run without cooking at a campfire.", "run", (x, m) -> x.cooks == 0);
		T("lean", "gm", "General", "Stamina", "Lean Deck", "Win a run with 15 or fewer cards in your deck.", "run", (x, m) -> x.deck <= 15);
		T("nexp", "gm", "Nex", "Perfection", "Nex Perfection", "Defeat Nex without taking damage.", "fight", fk("nex", (x, m) -> x.taken == 0));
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

	// ---------------- collection log groupings ----------------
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
