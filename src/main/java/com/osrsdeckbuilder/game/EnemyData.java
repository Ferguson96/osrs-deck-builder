package com.osrsdeckbuilder.game;

import static com.osrsdeckbuilder.game.Defs.A;
import static com.osrsdeckbuilder.game.Defs.E;
import static com.osrsdeckbuilder.game.Defs.L;
import static com.osrsdeckbuilder.game.Defs.P;
import static com.osrsdeckbuilder.game.Defs.blk;
import static com.osrsdeckbuilder.game.Defs.blkall;
import static com.osrsdeckbuilder.game.Defs.buff;
import static com.osrsdeckbuilder.game.Defs.buffall;
import static com.osrsdeckbuilder.game.Defs.card;
import static com.osrsdeckbuilder.game.Defs.cardDraw;
import static com.osrsdeckbuilder.game.Defs.cyc;
import static com.osrsdeckbuilder.game.Defs.deb;
import static com.osrsdeckbuilder.game.Defs.drainpp;
import static com.osrsdeckbuilder.game.Defs.heal;
import static com.osrsdeckbuilder.game.Defs.healall;
import static com.osrsdeckbuilder.game.Defs.healboss;
import static com.osrsdeckbuilder.game.Defs.simple;
import static com.osrsdeckbuilder.game.Defs.steal;
import static com.osrsdeckbuilder.game.Defs.summon;
import static com.osrsdeckbuilder.game.Defs.wr;

import com.osrsdeckbuilder.game.Defs.Ai;
import com.osrsdeckbuilder.game.Defs.EnemyDef;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

final class EnemyData
{
	private EnemyData() { }

	private static long count(Engine g, String id)
	{
		return g.alive().stream().filter(x -> x.id.equals(id)).count();
	}

	private static EnemyDef guard(String id, String n, String em, String st, boolean heals)
	{
		String weak = "melee".equals(st) ? "magic" : "ranged".equals(st) ? "melee" : "ranged";
		EnemyDef d = E(id).n(n).em(em).hp(34, 38).weak(weak).mv("hit", "Attack", A(7, st));
		if (heals)
		{
			d.mv("x", "Heal Commander", healboss(10)).ai(cyc("hit", "x"));
		}
		else
		{
			d.ai((e, g) -> "hit");
		}
		return d;
	}

	static void load()
	{
		// ACT 1
		E("goblin").n("Goblin").em("👺").hp(12, 15).weak("magic").mv("stab", "Stab", A(5)).mv("cry", "Battle Cry", buff("str", 1), blk(3)).ai(wr("stab", 3, "cry", 1));
		E("rat").n("Giant Rat").em("🐀").hp(9, 12).weak("melee").mv("bite", "Bite", A(3), deb("poison", 2)).mv("scurry", "Scurry", blk(4), A(2)).ai(wr("bite", 3, "scurry", 1));
		E("chicken").n("Chicken").em("🐔").hp(6, 8).weak("ranged").mv("peck", "Peck", A(3)).mv("flap", "Flap", blk(3), buff("str", 1)).ai(wr("peck", 3, "flap", 1));
		E("cow").n("Cow").em("🐄").hp(32, 36).weak("melee").mv("moo", "Moo", buff("str", 2), blk(6)).mv("head", "Headbutt", A(9)).mv("trample", "Trample", A(4, "melee", 2)).ai(cyc("moo", "head", "trample", "head"));
		E("man").n("Man").em("🧔").hp(14, 18).weak("melee").mv("punch", "Punch", A(5)).mv("kick", "Kick", A(3), deb("weak", 1)).ai(wr("punch", 2, "kick", 1));
		E("woman").n("Woman").em("👩").hp(13, 16).weak("melee").mv("slap", "Slap", A(4)).mv("scold", "Scold", deb("weak", 1), blk(4)).ai(wr("slap", 2, "scold", 1));
		E("imp").n("Imp").em("😈").hp(10, 13).tags("demon").weak("ranged").mv("mis", "Mischief", A(3), steal(6)).mv("tele", "Teleport", blk(6)).ai(wr("mis", 2, "tele", 1));
		E("alkharid").n("Al-Kharid Warrior").em("🤺").hp(28, 32).weak("ranged").mv("slash", "Scimitar Slash", A(9)).mv("parry", "Parry", blk(8), A(4)).ai(wr("slash", 2, "parry", 1));
		E("dwiz").n("Dark Wizard").em("🧙").hp(20, 24).weak("melee").mv("ws", "Water Strike", A(7, "magic")).mv("conf", "Confuse", A(3, "magic"), deb("weak", 2)).ai(wr("ws", 2, "conf", 1));
		E("hillgiant").n("Hill Giant").em("👹").hp(40, 46).weak("ranged").mv("club", "Club", A(11)).mv("stomp", "Stomp", A(6), deb("low", 1)).ai(wr("club", 2, "stomp", 1));
		E("mossgiant").n("Moss Giant").em("🌳").hp(44, 50).weak("magic").mv("pound", "Pound", A(10)).mv("regrow", "Moss Regrowth", heal(8), blk(6)).ai(wr("pound", 3, "regrow", 1));
		E("skeleton").n("Skeleton").em("💀").hp(20, 24).tags("undead").weak("melee").mv("rattle", "Rattle Strike", A(7)).mv("bone", "Bone Shield", blk(7), buff("str", 1)).ai(wr("rattle", 2, "bone", 1));
		E("zombie").n("Zombie").em("🧟").hp(24, 28).tags("undead").weak("ranged").mv("claw", "Claw", A(6)).mv("groan", "Groan", A(4), deb("weak", 1)).ai(wr("claw", 2, "groan", 1));
		E("barbarian").n("Barbarian").em("🪓").hp(26, 30).weak("magic").mv("rage", "Barbarian Rage", buff("str", 2)).mv("swing", "Axe Swing", A(8)).mv("hack", "Hack", A(4, "melee", 2)).ai((e, g) -> e.turn == 0 ? "rage" : (g.rng.nextDouble() < .5 ? "swing" : "hack"));
		E("highway").n("Highwayman").em("🦹").hp(22, 26).weak("magic").mv("stand", "Stand and Deliver!", steal(10), A(3)).mv("cosh", "Cosh", A(7), deb("weak", 1)).ai(wr("stand", 1, "cosh", 2));
		E("bkt").n("Black Knight Titan").em("🥷").hp(82, 88).elite().weak("magic").passive("enrage", 2).mv("crush", "Crush", A(14)).mv("skull", "Skull Bash", A(7), deb("low", 2)).ai(wr("crush", 2, "skull", 1));
		final Ai moleW = wr("claw", 2, "burrow", 1, "smash", 2);
		E("mole").n("Giant Mole").em("🦫").hp(92, 98).elite().weak("melee").mv("claw", "Claws", A(6, "melee", 2)).mv("burrow", "Burrow", blk(14), heal(6)).mv("smash", "Smash", A(13)).mv("dig", "Dig Away", blk(25), buff("str", 2))
			.ai((e, g) -> { if (!e.flags.contains("dug") && e.hp < e.max / 2.0) { e.flags.add("dug"); return "dig"; } return moleW.pick(e, g); });
		final Ai bryoW = wr("lash", 2, "spore", 1);
		E("bryophyta").n("Bryophyta").em("🌲").hp(88, 94).elite().weak("magic").passive("rooted", 1).mv("lash", "Moss Lash", A(12)).mv("spore", "Spore Blast", A(8, "magic"), deb("weak", 1)).mv("grow", "Growth", summon("growthling", 1), blk(8))
			.ai((e, g) -> { long kids = count(g, "growthling"); if (e.turn == 0 || (kids < 2 && e.turn % 3 == 0)) return "grow"; return bryoW.pick(e, g); });
		E("growthling").n("Growthling").em("🌱").hp(10, 12).weak("magic").mv("thorn", "Thorns", A(4)).ai((e, g) -> "thorn");
		E("obor").n("Obor").em("👹").hp(118, 124).elite().weak("ranged").mv("quake", "Earthquake", A(5, "melee", 3)).mv("smash", "Club Smash", A(18)).mv("knock", "Knockback", A(10), deb("low", 2)).mv("rage", "Hill Giant Rage", buff("str", 2), blk(12)).ai(cyc("quake", "smash", "knock", "rage"));
		E("elvarg").n("Elvarg").em("🐉").hp(220, 220).boss().tags("dragon").weak("ranged").mv("roar", "Terrifying Roar", deb("weak", 2), blk(12)).mv("fire", "Dragonfire", A(18, "fire"), card("s_burn", 1)).mv("claw", "Claws", A(8, "melee", 2)).mv("bite", "Bite", A(15)).ai(cyc("roar", "fire", "claw", "bite", "fire", "claw"));
		final Ai tdW = wr("claw", 2, "fire", 2, "bomb", 1);
		E("tdemon").n("Tormented Demon").em("👿").hp(215, 215).boss().tags("demon").weak("ranged").passive("tdpray", 1).mv("claw", "Demonic Claws", A(13)).mv("fire", "Fireball", A(12, "magic"), card("s_burn", 1)).mv("bomb", "Fire Bomb", A(10, "ranged"), deb("weak", 1)).mv("roar", "Demonic Roar", buff("str", 2), blk(12))
			.ai((e, g) ->
			{
				if (e.turn % 3 == 0)
				{
					List<String> o = new ArrayList<>(Arrays.asList("melee", "ranged", "magic", null));
					o.removeIf(s -> e.turn > 0 && (s == null ? e.eprot == null : s.equals(e.eprot)));
					e.eprot = o.get(g.rng.nextInt(o.size()));
				}
				return e.turn % 4 == 3 ? "roar" : tdW.pick(e, g);
			});

		// ACT 2
		E("revimp").n("Revenant Imp").em("👻").hp(28, 32).tags("undead").weak("melee").mv("blast", "Revenant Blast", A(8, "magic")).mv("haunt", "Haunt", A(4, "magic"), deb("low", 1)).ai(wr("blast", 2, "haunt", 1));
		E("revgob").n("Revenant Goblin").em("👺").hp(34, 38).tags("undead").weak("magic").mv("arrow", "Spectral Arrow", A(10, "ranged")).mv("dodge", "Dodge", blk(8), A(4, "ranged")).ai(wr("arrow", 2, "dodge", 1));
		E("gdemon").n("Greater Demon").em("👿").hp(70, 76).tags("demon").weak("magic").mv("claw", "Claw", A(13)).mv("fball", "Fireball", A(11, "magic"), card("s_burn", 1)).ai(wr("claw", 1, "fball", 1));
		E("bdemon").n("Black Demon").em("😈").hp(82, 88).tags("demon").weak("magic").mv("rend", "Rend", A(16)).mv("fury", "Demonic Fury", buff("str", 2), blk(8)).ai(wr("rend", 2, "fury", 1));
		E("druid").n("Chaos Druid").em("🧝").hp(24, 28).weak("melee").mv("snare", "Snare", A(4, "magic"), deb("drain", 2)).mv("wind", "Wind Bolt", A(7, "magic")).mv("heal", "Druidic Heal", healall(6)).ai(wr("snare", 1, "wind", 2, "heal", 1));
		E("gdragon").n("Green Dragon").em("🐲").hp(58, 64).tags("dragon").weak("ranged").mv("fire", "Dragonfire", A(10, "fire"), card("s_burn", 1)).mv("bite", "Bite", A(10)).ai(wr("fire", 1, "bite", 1));
		E("ankou").n("Ankou").em("☠️").hp(46, 50).tags("undead").weak("ranged").mv("scythe", "Scythe", A(10)).mv("wither", "Wither", A(5), deb("low", 2)).ai(wr("scythe", 2, "wither", 1));
		E("icegiant").n("Ice Giant").em("🥶").hp(66, 72).weak("magic").mv("club", "Frost Club", A(12), deb("drain", 1)).mv("chill", "Glacial Guard", blk(12), buff("str", 1)).ai(wr("club", 2, "chill", 1));
		E("dwarrior").n("Dark Warrior").em("🛡️").hp(30, 34).weak("magic").mv("mace", "Mace", A(7)).mv("form", "Formation", blkall(6)).ai(wr("mace", 2, "form", 1));
		E("bandit").n("Bandit").em("🥷").hp(36, 40).weak("melee").mv("amb", "Ambush", A(9, "ranged")).mv("rob", "Rob", A(5), steal(12)).ai(wr("amb", 2, "rob", 1));
		E("scorpion").n("Scorpion").em("🦂").hp(30, 34).weak("melee").mv("sting", "Sting", A(5), deb("poison", 3)).mv("pincer", "Pincer", A(4, "melee", 2)).ai(wr("sting", 1, "pincer", 1));
		E("chaosele").n("Chaos Elemental").em("🌀").hp(158, 164).elite().weak("ranged").mv("discord", "Discord", A(15, "magic")).mv("conf", "Confusion", A(6, "magic"), cardDraw("s_daze", 2)).mv("mad", "Madness", A(4, "magic"), deb("weak", 2), deb("low", 1)).ai(wr("discord", 2, "conf", 1, "mad", 1));
		final Ai scW = wr("sting", 1, "pincer", 1);
		E("scorpia").n("Scorpia").em("🦂").hp(148, 154).elite().weak("melee").mv("sting", "Venom Sting", A(8), deb("poison", 4)).mv("pincer", "Pincers", A(7, "melee", 2)).mv("guard", "Call Guardians", summon("scguard", 2))
			.ai((e, g) -> { if (!e.flags.contains("called") && e.hp < e.max / 2.0) { e.flags.add("called"); return "guard"; } return scW.pick(e, g); });
		E("scguard").n("Scorpia's Guardian").em("🦂").hp(22, 26).weak("melee").mv("mend", "Mend Scorpia", healboss(10)).mv("nip", "Nip", A(4)).ai(cyc("mend", "nip"));
		E("crazyarch").n("Crazy Archaeologist").em("📚").hp(140, 146).elite().weak("melee").mv("books", "Rain of Books", A(5, "ranged", 3)).mv("rock", "Rock Explosion", A(18, "none")).mv("guest", "\"Ah, a guest!\"", blk(15), buff("str", 1)).ai(cyc("books", "guest", "rock", "books", "rock"));
		E("revknight").n("Revenant Knight").em("👻").hp(150, 156).elite().tags("undead").weak("magic").mv("m", "Spectral Slash", A(17)).mv("r", "Spectral Arrow", A(17, "ranged")).mv("g", "Spectral Blast", A(17, "magic")).mv("b", "Rally", buff("str", 2), blk(10))
			.ai((e, g) ->
			{
				if (e.turn % 4 == 3) return "b";
				List<String> o = new ArrayList<>(Arrays.asList("m", "r", "g"));
				if (!e.hist.isEmpty()) o.remove(e.hist.get(e.hist.size() - 1));
				return o.get(g.rng.nextInt(o.size()));
			});
		E("kbd").n("King Black Dragon").em("🐲").hp(165, 172).elite().tags("dragon").weak("ranged").mv("fire", "Dragonfire", A(22, "fire"), card("s_burn", 1)).mv("toxic", "Toxic Breath", A(10, "fire"), deb("poison", 6)).mv("ice", "Icy Breath", A(10, "fire"), deb("drain", 2)).mv("shock", "Shocking Breath", A(10, "fire"), deb("weak", 2)).mv("bite", "Triple Bite", A(7, "melee", 3)).ai(wr("fire", 2, "toxic", 1, "ice", 1, "shock", 1, "bite", 2));
		E("vetion").n("Vet'ion").em("💀").hp(225, 225).boss().tags("undead").weak("melee").reborn(120).mv("light", "Lightning", A(7, "magic", 3)).mv("bash", "Shield Slam", A(20)).mv("hounds", "Summon Hellhounds", summon("hellhound", 2), blk(10))
			.ai((e, g) -> { long h = count(g, "hellhound"); if (e.turn == 0 || (h == 0 && e.turn % 3 == 0)) return "hounds"; return e.turn % 2 == 1 ? "light" : "bash"; });
		E("hellhound").n("Skeleton Hellhound").em("🐕").hp(28, 32).tags("undead").weak("melee").mv("bite", "Bite", A(8)).ai((e, g) -> "bite");
		E("callisto").n("Callisto").em("🐻").hp(245, 245).boss().weak("magic").mv("maul", "Maul", A(20)).mv("shock", "Shockwave", A(13, "magic"), deb("low", 1)).mv("roar", "Furious Roar", buff("str", 2), blk(15)).mv("traps", "Bear Traps", A(8), cardDraw("s_trap", 2)).ai(cyc("maul", "shock", "traps", "maul", "roar"));
		final Ai venW = wr("bite", 2, "spit", 2, "web", 1);
		E("venenatis").n("Venenatis").em("🕷️").hp(240, 240).boss().weak("melee").mv("web", "Sticky Webs", deb("drain", 2), cardDraw("s_web", 2), blk(10)).mv("bite", "Venom Bite", A(11), deb("venom", 2)).mv("spit", "Magic Spit", A(15, "magic"), drainpp(6)).mv("spawn", "Hatch Spiderlings", summon("spiderling", 2))
			.ai((e, g) -> { if (e.turn == 0) return "web"; long s = count(g, "spiderling"); if (s == 0 && e.turn % 4 == 2) return "spawn"; return venW.pick(e, g); });
		E("spiderling").n("Spiderling").em("🕸️").hp(16, 18).weak("melee").mv("bite", "Bite", A(5), deb("poison", 2)).ai((e, g) -> "bite");

		// ACT 3 (God Wars)
		E("hobgoblin").n("Hobgoblin").em("👺").hp(38, 42).weak("magic").mv("spear", "Spear Jab", A(9)).mv("shield", "Shield Up", blk(8), A(4)).ai(wr("spear", 2, "shield", 1));
		E("ork").n("Ork").em("👹").hp(58, 64).weak("magic").mv("cleave", "Cleave", A(12)).mv("cry", "For Bandos!", buff("str", 1), blk(6)).ai(wr("cleave", 2, "cry", 1));
		E("cyclops").n("Cyclops").em("👁️").hp(84, 90).weak("magic").mv("club", "Club", A(16)).mv("stomp", "Stomp", A(8), deb("low", 1)).ai(wr("club", 2, "stomp", 1));
		E("jogre").n("Jogre").em("🦍").hp(70, 76).weak("ranged").mv("smash", "Smash", A(13)).mv("roar", "Roar", A(5), deb("weak", 2)).ai(wr("smash", 2, "roar", 1));
		E("saraknight").n("Knight of Saradomin").em("🤺").hp(68, 74).weak("ranged").mv("strike", "Holy Strike", A(13)).mv("defend", "Shield of Faith", blk(12), heal(6)).ai(wr("strike", 2, "defend", 1));
		E("saraprist").n("Saradomin Priest").em("🧑‍🦳").hp(56, 60).weak("melee").mv("smite", "Smite", A(10, "magic")).mv("pray", "Blessing", healall(10)).ai(wr("smite", 2, "pray", 1));
		E("werewolf").n("Werewolf").em("🐺").hp(72, 78).weak("ranged").mv("rend", "Rend", A(7, "melee", 2)).mv("howl", "Howl", buff("str", 2)).ai(wr("rend", 3, "howl", 1));
		E("gorak").n("Gorak").em("👾").hp(76, 82).weak("magic").mv("claw", "Gorak Claw (ignores prayer)", P(12, "melee")).ai((e, g) -> "claw");
		E("icefiend").n("Icefiend").em("❄️").hp(38, 42).weak("magic").mv("blast", "Ice Blast", A(9, "magic"), deb("drain", 1)).ai((e, g) -> "blast");
		E("vampyre").n("Feral Vampyre").em("🧛").hp(52, 58).weak("melee").mv("bite", "Draining Bite", L(10, "melee", 1)).ai((e, g) -> "bite");
		E("zhound").n("Hellhound").em("🐕").hp(58, 64).tags("demon").weak("melee").mv("bite", "Hellfire Bite", A(12)).ai((e, g) -> "bite");
		E("reaver").n("Blood Reaver").em("🩸").hp(90, 96).weak("ranged").mv("blood", "Blood Blitz", L(14, "magic", 1)).mv("sip", "Siphon", A(6, "magic"), drainpp(4)).ai(wr("blood", 2, "sip", 1));
		E("aviansie").n("Aviansie").em("🦅").hp(38, 42).weak("ranged").passive("flying", 1).mv("dive", "Dive", A(9, "ranged")).mv("gust", "Gust", A(5, "ranged"), blk(5)).ai(wr("dive", 2, "gust", 1));
		E("spmage").n("Spiritual Mage").em("🧙").hp(44, 48).weak("ranged").mv("atk", "Zamorak Flames", A(11, "magic")).mv("grd", "Guard", blkall(5)).ai(wr("atk", 3, "grd", 1));
		E("spranger").n("Spiritual Ranger").em("🧝").hp(44, 48).weak("melee").mv("atk", "Arrow", A(11, "ranged")).mv("grd", "Guard", blkall(5)).ai(wr("atk", 3, "grd", 1));
		E("spwarrior").n("Spiritual Warrior").em("🗡️").hp(44, 48).weak("magic").mv("atk", "Godsword Swing", A(11)).mv("grd", "Guard", blkall(5)).ai(wr("atk", 3, "grd", 1));
		E("graardor").n("General Graardor").em("👹").hp(215, 220).elite().weak("magic").mv("smash", "Smash", A(22)).mv("rocks", "Rock Throw", A(9, "ranged", 2)).mv("cry", "Death to our enemies!", buffall("str", 2)).ai(cyc("smash", "rocks", "cry", "smash", "rocks"));
		E("strongstack").n("Sgt. Strongstack").em("🪖").hp(38, 42).weak("magic").mv("hit", "Club", A(7)).ai((e, g) -> "hit");
		E("steelwill").n("Sgt. Steelwill").em("🧙").hp(38, 42).weak("melee").mv("hit", "Magic Blast", A(7, "magic")).mv("heal", "Heal General", healboss(12)).ai(cyc("hit", "heal"));
		guard("grimspike", "Sgt. Grimspike", "🏹", "ranged", false);
		E("kril").n("K'ril Tsutsaroth").em("😈").hp(205, 210).elite().tags("demon").weak("melee").mv("slash", "Poison Slash", A(16), deb("poison", 3)).mv("fball", "Fireball", A(14, "magic")).mv("wrath", "Zamorak's Wrath", P(28, "melee"), drainpp(10))
			.ai((e, g) -> e.turn % 4 == 3 ? "wrath" : (g.rng.nextDouble() < .5 ? "slash" : "fball"));
		guard("tstanon", "Tstanon Karlak", "😈", "melee", false);
		guard("zakln", "Zakl'n Gritch", "😈", "ranged", false);
		guard("balfrug", "Balfrug Kreeyath", "😈", "magic", false);
		E("zilyana").n("Commander Zilyana").em("👼").hp(200, 205).elite().weak("magic").mv("slash", "Holy Slashes", A(7, "melee", 3)).mv("magic", "Holy Magic", A(18, "magic")).mv("bless", "Saradomin Blessing", heal(15), blk(10)).ai(wr("slash", 2, "magic", 2, "bless", 1));
		guard("starlight", "Starlight", "🦄", "melee", false);
		guard("growler", "Growler", "🐻", "magic", true);
		guard("bree", "Bree", "🧝", "ranged", false);
		E("kree").n("Kree'arra").em("🦅").hp(200, 205).elite().weak("ranged").passive("flying", 1).mv("whirl", "Whirlwind", A(6, "ranged", 3)).mv("tornado", "Tornado", A(16, "magic")).mv("gale", "Gale", blk(15), buff("str", 1)).ai(wr("whirl", 2, "tornado", 2, "gale", 1));
		guard("skree", "Wingman Skree", "🦅", "magic", false).passive("flying", 1);
		guard("geerin", "Flockleader Geerin", "🦅", "ranged", false).passive("flying", 1);
		guard("kilisa", "Flight Kilisa", "🦅", "melee", false).passive("flying", 1);
		final String[] nexNames = {"Smoke", "Shadow", "Blood", "Ice", "Zaros"};
		final String[][] nexMoves = {{"smoke", "choke"}, {"shadow", "dark"}, {"bbar", "bsac"}, {"ibar", "prison"}, {"wrath", "split", "virus"}};
		E("nex").n("Nex").em("🌌").hp(440, 440).boss().weak("ranged").passive("ward", 1)
			.mv("call0", "Fumus, don't fail me!", summon("fumus", 1), blk(8))
			.mv("call1", "Umbra, don't fail me!", summon("umbra", 1), blk(8))
			.mv("call2", "Cruor, don't fail me!", summon("cruor", 1), blk(8))
			.mv("call3", "Glacies, don't fail me!", summon("glacies", 1), blk(8))
			.mv("call4", "NOW, THE POWER OF ZAROS!", buff("str", 2), blk(15))
			.mv("smoke", "Smoke Rush", A(14, "magic"), deb("poison", 4)).mv("choke", "Choke", A(8, "none"), deb("weak", 2))
			.mv("shadow", "Shadow Shots", A(9, "ranged", 2), drainpp(5)).mv("dark", "Embrace Darkness", deb("low", 2), blk(10))
			.mv("bbar", "Blood Barrage", L(13, "magic", 1)).mv("bsac", "Blood Sacrifice", A(14, "none"), heal(10))
			.mv("ibar", "Ice Barrage", A(15, "magic"), deb("drain", 2)).mv("prison", "Ice Prison", blk(25), cardDraw("s_daze", 1))
			.mv("wrath", "Wrath of Zaros", A(16, "magic")).mv("split", "Soul Split", L(12, "magic", 1)).mv("virus", "Zarosian Virus", A(9, "none"), deb("poison", 5))
			.ai((e, g) ->
			{
				double f = (double) e.hp / e.max;
				int ph = f > .8 ? 0 : f > .6 ? 1 : f > .4 ? 2 : f > .2 ? 3 : 4;
				e.n = "Nex (" + nexNames[ph] + ")";
				if (e.ph < 0 || ph > e.ph) { e.ph = ph; return "call" + ph; }
				String[] p = nexMoves[ph];
				return p[e.turn % p.length];
			});
		E("fumus").n("Fumus").em("💨").hp(40, 44).weak("melee").mv("hit", "Smoke Bolt", A(6, "magic"), deb("poison", 2)).ai((e, g) -> "hit");
		E("umbra").n("Umbra").em("🌘").hp(40, 44).weak("melee").mv("hit", "Shadow Bolt", A(6, "ranged"), drainpp(3)).ai((e, g) -> "hit");
		E("cruor").n("Cruor").em("🩸").hp(40, 44).weak("melee").mv("hit", "Blood Offering", healboss(12)).ai((e, g) -> "hit");
		E("glacies").n("Glacies").em("🧊").hp(40, 44).weak("melee").mv("hit", "Frost Bolt", A(6, "magic"), deb("drain", 1)).ai((e, g) -> "hit");

		// ACT 4 (TzHaar & Inferno)
		E("tzkih").n("Tz-Kih").em("🦟").hp(26, 30).weak("ranged").mv("bite", "Prayer Drain", A(6), drainpp(4)).ai((e, g) -> "bite");
		E("tzkek").n("Tz-Kek").em("🔥").hp(62, 66).weak("ranged").passive("lavaskin", 2).split("tzkeks").mv("splash", "Lava Splash", A(10)).mv("harden", "Harden", blk(10), A(4)).ai(wr("splash", 2, "harden", 1));
		E("tzkeks").n("Small Tz-Kek").em("🔸").hp(18, 20).weak("ranged").mv("splash", "Splash", A(6)).ai((e, g) -> "splash");
		E("tokxil").n("Tok-Xil").em("🦎").hp(82, 86).weak("magic").mv("volley", "Spine Volley", A(7, "ranged", 2)).mv("harden", "Obsidian Hide", blk(14), A(5)).ai(wr("volley", 2, "harden", 1));
		E("mejkot").n("Yt-MejKot").em("🦏").hp(100, 105).weak("magic").mv("smash", "Smash", A(14)).mv("mend", "Mend", healall(12), blk(6)).ai(wr("smash", 2, "mend", 1));
		E("ketzek").n("Ket-Zek").em("🐲").hp(115, 120).weak("ranged").mv("lava", "Lava Blast", A(20, "magic")).mv("slam", "Slam", A(12)).ai(wr("lava", 1, "slam", 1));
		E("abyssal").n("Abyssal Demon").em("👿").hp(106, 112).tags("demon").weak("melee").mv("whip", "Whip", A(12)).mv("tele", "Teleport", blk(15), A(6)).ai(wr("whip", 2, "tele", 1));
		E("bloodveld").n("Bloodveld").em("👅").hp(92, 98).tags("demon").weak("melee").mv("lash", "Tongue Lash", A(13, "magic"), heal(6)).mv("lick", "Lick", A(6), deb("weak", 2)).ai(wr("lash", 2, "lick", 1));
		E("gargoyle").n("Gargoyle").em("🗿").hp(100, 108).weak("melee").mv("rock", "Rockfall", A(16)).mv("skin", "Stone Skin", blk(20)).ai(wr("rock", 2, "skin", 1));
		E("jad").n("TzTok-Jad").em("🌋").hp(340, 340).elite().weak("ranged").mv("rocks", "Volcanic Rocks", A(36, "ranged")).mv("fire", "Fire Breath", A(36, "magic")).mv("stomp", "Stomp", A(24)).mv("heal", "Call Healers", summon("hurkot", 2), blk(20))
			.ai((e, g) ->
			{
				if ((!e.flags.contains("h1") && e.hp < e.max * .5) || (!e.flags.contains("h2") && e.hp < e.max * .25))
				{
					if (!e.flags.contains("h1")) e.flags.add("h1"); else e.flags.add("h2");
					return "heal";
				}
				double r = g.rng.nextDouble();
				return r < .45 ? "rocks" : r < .9 ? "fire" : "stomp";
			});
		E("hurkot").n("Yt-HurKot").em("🩹").hp(34, 38).weak("melee").mv("heal", "Heal Jad", healboss(15)).mv("hit", "Club", A(5)).ai(cyc("heal", "heal", "hit"));
		E("zulrah").n("Zulrah").em("🐍").hp(320, 320).elite().weak("magic").mv("dive", "Submerge", simple("zphase"), blk(20), cardDraw("s_cloud", 2)).mv("spit", "Venom Spit", A(14, "ranged"), deb("venom", 2)).mv("blast", "Magic Blast", A(16, "magic"), deb("weak", 1)).mv("whip", "Tail Whip", A(30))
			.ai((e, g) ->
			{
				int s = e.turn % 3;
				if (s == 0 && e.turn > 0) return "dive";
				String ph = e.phase == null ? "green" : e.phase;
				return "green".equals(ph) ? "spit" : "blue".equals(ph) ? "blast" : "whip";
			});
		E("jalnib").n("Jal-Nib").em("🐜").hp(9, 11).weak("melee").mv("nib", "Nibble", A(4)).ai((e, g) -> "nib");
		E("jalmejrah").n("Jal-MejRah").em("🦇").hp(26, 30).weak("ranged").mv("hit", "Energy Drain", A(8, "ranged"), deb("drain", 2)).ai((e, g) -> "hit");
		E("jalak").n("Jal-Ak").em("🟠").hp(95, 100).weak("magic").split3().mv("shot", "Prayer Scan (hits what you don't pray)", A(17, "adaptive")).ai((e, g) -> "shot");
		E("jalakm").n("Jal-AkRek-Ket").em("🔸").hp(15, 17).weak("magic").mv("hit", "Bite", A(6)).ai((e, g) -> "hit");
		E("jalakr").n("Jal-AkRek-Xil").em("🔸").hp(15, 17).weak("melee").mv("hit", "Spit", A(6, "ranged")).ai((e, g) -> "hit");
		E("jalakg").n("Jal-AkRek-Mej").em("🔸").hp(15, 17).weak("ranged").mv("hit", "Zap", A(6, "magic")).ai((e, g) -> "hit");
		E("jalimkot").n("Jal-ImKot").em("🦡").hp(115, 120).weak("ranged").mv("slash", "Slash", A(18)).mv("dig", "Dig", blk(20), buff("str", 1)).ai(wr("slash", 2, "dig", 1));
		E("jalxil").n("Jal-Xil").em("🦖").hp(105, 110).weak("melee").mv("spines", "Spine Barrage", A(9, "ranged", 2)).ai((e, g) -> "spines");
		E("jalzek").n("Jal-Zek").em("🧿").hp(115, 120).weak("melee").mv("blast", "Lava Bolt", A(19, "magic")).mv("rez", "Resurrect", simple("revive"))
			.ai((e, g) -> (e.turn % 3 == 2 && g.cb != null && g.cb.enemies.stream().anyMatch(x -> x.dead && !x.boss && !x.elite && !"jalzek".equals(x.id))) ? "rez" : "blast");
		E("gabyssal").n("Greater Abyssal Demon").em("😈").hp(220, 226).elite().tags("demon").weak("melee").mv("flurry", "Whip Flurry", A(7, "melee", 4)).mv("tele", "Abyssal Teleport", blk(20), A(9)).ai(wr("flurry", 2, "tele", 1));
		E("zuk").n("TzKal-Zuk").em("🗿").hp(600, 600).boss().weak("ranged")
			.mv("strike", "Fire Strike", A(20, "magic")).mv("wrath", "Wrath of Zuk (no prayer works)", A(26, "none"))
			.mv("set1", "Summon Jal-Xil", summon("jalxil", 1), blk(15))
			.mv("set2", "Summon JalTok-Jad", summon("jadm", 1), blk(20))
			.mv("set3", "Summon Healers", summon("mejjak", 2))
			.ai((e, g) ->
			{
				double f = (double) e.hp / e.max;
				if (f < .8 && e.flags.add("s1")) return "set1";
				if (f < .5 && e.flags.add("s2")) return "set2";
				if (f < .25 && e.flags.add("s3")) return "set3";
				return e.turn % 2 == 1 ? "wrath" : "strike";
			});
		E("jadm").n("JalTok-Jad").em("🌋").hp(120, 125).weak("ranged").mv("rocks", "Volcanic Rocks", A(20, "ranged")).mv("fire", "Fire Breath", A(20, "magic")).ai((e, g) -> g.rng.nextDouble() < .5 ? "rocks" : "fire");
		E("mejjak").n("Jal-MejJak").em("🩹").hp(28, 32).weak("melee").mv("heal", "Heal Zuk", healboss(15)).ai((e, g) -> "heal");

		// ACT 5 (Varlamore & the Colosseum)
		E("berserker").n("Warband Berserker").em("🪓").hp(54, 58).weak("magic").mv("hit", "Berserk Stab", A(15)).ai((e, g) -> "hit");
		E("warcher").n("Warband Archer").em("🎯").hp(54, 58).weak("melee").mv("hit", "Arrow", A(10, "ranged")).ai((e, g) -> "hit");
		E("seer").n("Warband Seer").em("🧙‍♀️").hp(54, 58).weak("ranged").mv("hit", "Rune Bolt", A(9, "magic")).mv("heal", "Seer's Mend", healall(6)).ai(cyc("hit", "heal", "hit"));
		E("shaman").n("Serpent Shaman").em("🐍").hp(105, 110).weak("melee").mv("hit", "Serpent Bolt", A(16, "magic"), deb("venom", 2)).ai((e, g) -> "hit");
		E("jaguar").n("Jaguar Warrior").em("🐆").hp(115, 120).weak("ranged").mv("hit", "Triple Slash", A(7, "melee", 3)).ai((e, g) -> "hit");
		E("javelin").n("Javelin Colossus").em("🏛️").hp(170, 180).weak("melee").mv("throw", "Throw", A(15, "ranged")).mv("jav", "Javelin Toss (ignores prayer)", P(24, "ranged")).ai(cyc("throw", "throw", "jav"));
		E("shockwave").n("Shockwave Colossus").em("⚡").hp(100, 105).weak("ranged").mv("hit", "Shockwave", A(26, "magic")).ai((e, g) -> "hit");
		final String[][] perms = {{"magic", "ranged", "melee"}, {"ranged", "magic", "melee"}, {"magic", "ranged", "melee"}, {"ranged", "magic", "melee"}, {"melee", "magic", "ranged"}, {"ranged", "melee", "magic"}};
		EnemyDef mant = E("manticore").n("Manticore").em("🦁").hp(240, 250).elite().weak("ranged");
		for (String[] p : perms)
		{
			String k = key(p);
			StringBuilder nm = new StringBuilder("Charging: ");
			for (int i = 0; i < p.length; i++) nm.append(i > 0 ? " → " : "").append(Character.toUpperCase(p[i].charAt(0))).append(p[i].substring(1));
			mant.mv("c_" + k, nm.toString(), blk(12));
			mant.mv("v_" + k, "Orb Barrage", A(14, p[0]), A(14, p[1]), A(14, p[2]));
		}
		mant.ai((e, g) ->
		{
			if (e.turn % 2 == 0)
			{
				e.vk = key(perms[g.rng.nextInt(perms.length)]);
				return "c_" + e.vk;
			}
			return "v_" + e.vk;
		});
		E("minotaur").n("Minotaur").em("🐂").hp(215, 225).elite().weak("magic").mv("crush", "Crush", A(24)).mv("flare", "Red Flare", buff("str", 2), blk(12)).mv("heal", "Rejuvenate Allies", healall(25)).ai(cyc("crush", "flare", "crush", "heal"));
		final Ai hueyW = wr("breath", 2, "bite", 2, "rain", 1);
		E("hueycoatl").n("The Hueycoatl").em("🦕").hp(380, 380).elite().weak("melee").passive("ward", 1).mv("tail", "Raise Tail", summon("hueytail", 2), blk(15)).mv("breath", "Thunder Breath", A(20, "magic")).mv("bite", "Bite", A(22)).mv("rain", "Lightning Rain", A(6, "none", 3))
			.ai((e, g) -> { long t = count(g, "hueytail"); if (e.turn == 0 || (t == 0 && e.turn % 4 == 0)) return "tail"; return hueyW.pick(e, g); });
		E("hueytail").n("Hueycoatl Tail").em("🦎").hp(38, 42).weak("melee").mv("slam", "Tail Slam", A(7, "ranged")).ai((e, g) -> "slam");
		final Ai bmW = wr("rain", 1, "slash", 2);
		E("bloodmoon").n("Blood Moon").em("🔴").hp(360, 360).elite().weak("magic").mv("rain", "Blood Rain", L(7, "none", 2)).mv("slash", "Moonfire Slash", A(20)).mv("call", "Call Blood Jaguar", summon("bjaguar", 1), blk(12)).ai((e, g) -> e.turn == 1 ? "call" : bmW.pick(e, g));
		E("bjaguar").n("Blood Jaguar").em("🐆").hp(30, 34).weak("ranged").mv("hit", "Pounce", A(8)).ai((e, g) -> "hit");
		E("bluemoon").n("Blue Moon").em("🔵").hp(360, 360).elite().weak("melee").mv("throw", "Weapon Throw", A(22), deb("low", 1)).mv("storm", "Frost Storm", A(12, "magic"), deb("drain", 2)).mv("bulwark", "Ice Bulwark", blk(30)).mv("blizz", "Blizzard", A(8, "magic"), cardDraw("s_daze", 2)).ai(cyc("storm", "throw", "bulwark", "blizz", "throw"));
		E("eclipse").n("Eclipse Moon").em("🌒").hp(340, 340).elite().weak("ranged").mv("shield", "Eclipse Shield", blk(20), buff("thorns", 3)).mv("clone", "Shadow Clones", summon("eclone", 2)).mv("cresc", "Crescent Strike", A(18)).mv("dark", "Total Eclipse", A(6, "none"), deb("weak", 2), deb("low", 1)).ai(cyc("cresc", "shield", "clone", "cresc", "dark"));
		E("eclone").n("Eclipse Clone").em("👤").hp(22, 24).weak("magic").mv("hit", "Shadow Strike", A(8)).ai((e, g) -> "hit");
		Defs.Fx disprot = simple("disprot");
		E("sol").n("Sol Heredit").em("☀️").hp(840, 840).boss().weak("melee").passive("pimmune", 1)
			.mv("spear", "Spear Thrust", A(26)).mv("shield", "Shield Slam", A(16), deb("low", 2)).mv("sweep", "Spear Sweep (AoE, no prayer works)", A(14, "none"))
			.mv("triple", "Triple Attack (breaks your prayer)", disprot, pierce3())
			.mv("grapple", "Grapple", A(20, "none"), deb("weak", 2), deb("drain", 2))
			.mv("flare", "Solar Flare", buff("str", 3), blk(25)).mv("beams", "Light Beams", A(18, "none"), card("s_burn", 1))
			.ai((e, g) ->
			{
				double f = (double) e.hp / e.max;
				if (f < .2 && e.flags.add("enr")) { e.n = "Sol Heredit (Enraged)"; return "flare"; }
				if (f < .2) return new String[]{"beams", "triple", "spear", "grapple"}[e.turn % 4];
				if (f < .9) return new String[]{"spear", "triple", "sweep", "grapple", "shield"}[e.turn % 5];
				return new String[]{"spear", "shield", "sweep"}[e.turn % 3];
			});
	}

	private static Defs.Fx pierce3()
	{
		Defs.Fx f = A(11, "melee", 3);
		f.pierce = true;
		return f;
	}

	private static String key(String[] p)
	{
		StringBuilder sb = new StringBuilder();
		for (String s : p) sb.append("melee".equals(s) ? 'k' : "ranged".equals(s) ? 'r' : 'g');
		return sb.toString();
	}
}
