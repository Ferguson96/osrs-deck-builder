package com.wildbound.game;

import static com.wildbound.game.Defs.A;
import static com.wildbound.game.Defs.E;
import static com.wildbound.game.Defs.L;
import static com.wildbound.game.Defs.P;
import static com.wildbound.game.Defs.blk;
import static com.wildbound.game.Defs.blkall;
import static com.wildbound.game.Defs.buff;
import static com.wildbound.game.Defs.buffall;
import static com.wildbound.game.Defs.card;
import static com.wildbound.game.Defs.cardDraw;
import static com.wildbound.game.Defs.cyc;
import static com.wildbound.game.Defs.deb;
import static com.wildbound.game.Defs.drainpp;
import static com.wildbound.game.Defs.heal;
import static com.wildbound.game.Defs.healall;
import static com.wildbound.game.Defs.healboss;
import static com.wildbound.game.Defs.simple;
import static com.wildbound.game.Defs.steal;
import static com.wildbound.game.Defs.summon;
import static com.wildbound.game.Defs.wr;

import com.wildbound.game.Defs.Ai;
import com.wildbound.game.Defs.EnemyDef;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Every wild creature, rival and boss. Styles: "melee" = Strike, "ranged" = Shot, "magic" = Aether,
 * "fire" = flame breath, "none" = can't be warded, "adaptive" = whichever style you aren't warding.
 * Tags: spirit, fiend, drake.
 */
final class EnemyData
{
	private EnemyData() { }

	private static long count(Engine g, String id)
	{
		return g.alive().stream().filter(x -> x.id.equals(id)).count();
	}

	/** A retainer that fights beside one of the four Alphas of Frostpeak. */
	private static EnemyDef guard(String id, String n, String em, String st, boolean heals)
	{
		String weak = "melee".equals(st) ? "magic" : "ranged".equals(st) ? "melee" : "ranged";
		EnemyDef d = E(id).n(n).em(em).hp(34, 38).weak(weak).mv("hit", "Attack", A(7, st));
		if (heals)
		{
			d.mv("x", "Tend the Alpha", healboss(10)).ai(cyc("hit", "x"));
		}
		else
		{
			d.ai((e, g) -> "hit");
		}
		return d;
	}

	static void load()
	{
		// ACT 1: Sunmeadow Isle
		E("puffkit").n("Puffkit").em("🐱").hp(12, 15).weak("magic").mv("swipe", "Swipe", A(5)).mv("puff", "Puff Up", buff("str", 1), blk(3)).ai(wr("swipe", 3, "puff", 1));
		E("nibbit").n("Nibbit").em("🐭").hp(9, 12).weak("melee").mv("bite", "Toxic Nibble", A(3), deb("poison", 2)).mv("scurry", "Scurry", blk(4), A(2)).ai(wr("bite", 3, "scurry", 1));
		E("chirplet").n("Chirplet").em("🐤").hp(6, 8).weak("ranged").mv("peck", "Peck", A(3)).mv("flap", "Flap", blk(3), buff("str", 1)).ai(wr("peck", 3, "flap", 1));
		E("moomba").n("Moomba").em("🐮").hp(32, 36).weak("melee").mv("moo", "Mighty Moo", buff("str", 2), blk(6)).mv("head", "Horn Rush", A(9)).mv("trample", "Trample", A(4, "melee", 2)).ai(cyc("moo", "head", "trample", "head"));
		E("thug").n("Poacher Thug").em("🧔").hp(14, 18).weak("melee").mv("punch", "Cudgel", A(5)).mv("kick", "Dirty Kick", A(3), deb("weak", 1)).ai(wr("punch", 2, "kick", 1));
		E("lookout").n("Poacher Lookout").em("👩").hp(13, 16).weak("melee").mv("slap", "Slingshot", A(4)).mv("scold", "Smoke Pellet", deb("weak", 1), blk(4)).ai(wr("slap", 2, "scold", 1));
		E("sparkimp").n("Sparkimp").em("😈").hp(10, 13).tags("fiend").weak("ranged").mv("mis", "Pickpocket Zap", A(3), steal(6)).mv("tele", "Blink Away", blk(6)).ai(wr("mis", 2, "tele", 1));
		E("bladebeetle").n("Bladebeetle").em("🪲").hp(28, 32).weak("ranged").mv("slash", "Horn Slash", A(9)).mv("parry", "Shell Parry", blk(8), A(4)).ai(wr("slash", 2, "parry", 1));
		E("drizzle").n("Drizzle Sprite").em("💧").hp(20, 24).weak("melee").mv("ws", "Water Pulse", A(7, "magic")).mv("conf", "Mist Haze", A(3, "magic"), deb("weak", 2)).ai(wr("ws", 2, "conf", 1));
		E("boulderkin").n("Boulderkin").em("🪨").hp(40, 46).weak("ranged").mv("club", "Rock Fist", A(11)).mv("stomp", "Stomp", A(6), deb("low", 1)).ai(wr("club", 2, "stomp", 1));
		E("mossback").n("Mossback").em("🐢").hp(44, 50).weak("magic").mv("pound", "Shell Slam", A(10)).mv("regrow", "Moss Regrowth", heal(8), blk(6)).ai(wr("pound", 3, "regrow", 1));
		E("rattlebones").n("Rattlebones").em("💀").hp(20, 24).tags("spirit").weak("melee").mv("rattle", "Rattle Strike", A(7)).mv("bone", "Bone Shield", blk(7), buff("str", 1)).ai(wr("rattle", 2, "bone", 1));
		E("gloomshroom").n("Gloomshroom").em("🍄").hp(24, 28).tags("spirit").weak("ranged").mv("claw", "Spore Slap", A(6)).mv("groan", "Gloom Cloud", A(4), deb("weak", 1)).ai(wr("claw", 2, "groan", 1));
		E("ragehog").n("Ragehog").em("🐗").hp(26, 30).weak("magic").mv("rage", "Snort", buff("str", 2)).mv("swing", "Tusk Charge", A(8)).mv("hack", "Gore", A(4, "melee", 2)).ai((e, g) -> e.turn == 0 ? "rage" : (g.rng.nextDouble() < .5 ? "swing" : "hack"));
		E("bandit").n("Masked Bandit").em("🦹").hp(22, 26).weak("magic").mv("stand", "Hand Over the Coins!", steal(10), A(3)).mv("cosh", "Cosh", A(7), deb("weak", 1)).ai(wr("stand", 1, "cosh", 2));
		E("ironhide").n("Ironhide Golem").em("🤖").hp(82, 88).elite().weak("magic").passive("enrage", 2).mv("crush", "Crush", A(14)).mv("skull", "Iron Bash", A(7), deb("low", 2)).ai(wr("crush", 2, "skull", 1));
		final Ai moleW = wr("claw", 2, "burrow", 1, "smash", 2);
		E("digmaw").n("Digmaw").em("🦫").hp(92, 98).elite().weak("melee").mv("claw", "Digging Claws", A(6, "melee", 2)).mv("burrow", "Burrow", blk(14), heal(6)).mv("smash", "Pop Up", A(13)).mv("dig", "Tunnel Away", blk(25), buff("str", 2))
			.ai((e, g) -> { if (!e.flags.contains("dug") && e.hp < e.max / 2.0) { e.flags.add("dug"); return "dig"; } return moleW.pick(e, g); });
		final Ai mossW = wr("lash", 2, "spore", 1);
		E("mossmother").n("Mossmother").em("🌳").hp(88, 94).elite().weak("magic").passive("rootguard", 1).mv("lash", "Vine Lash", A(12)).mv("spore", "Spore Blast", A(8, "magic"), deb("weak", 1)).mv("grow", "Sprout", summon("sproutling", 1), blk(8))
			.ai((e, g) -> { long kids = count(g, "sproutling"); if (e.turn == 0 || (kids < 2 && e.turn % 3 == 0)) return "grow"; return mossW.pick(e, g); });
		E("sproutling").n("Sproutling").em("🌱").hp(10, 12).weak("magic").mv("thorn", "Thorns", A(4)).ai((e, g) -> "thorn");
		E("rumblehorn").n("Rumblehorn").em("🦏").hp(118, 124).elite().weak("ranged").mv("quake", "Ground Quake", A(5, "melee", 3)).mv("smash", "Horn Smash", A(18)).mv("knock", "Knockback", A(10), deb("low", 2)).mv("rage", "Bellow", buff("str", 2), blk(12)).ai(cyc("quake", "smash", "knock", "rage"));
		E("pyrewyrm").n("Pyrewyrm").em("🐉").hp(220, 220).boss().tags("drake").weak("ranged").mv("roar", "Terrifying Roar", deb("weak", 2), blk(12)).mv("fire", "Flame Breath", A(18, "fire"), card("s_burn", 1)).mv("claw", "Claws", A(8, "melee", 2)).mv("bite", "Bite", A(15)).ai(cyc("roar", "fire", "claw", "bite", "fire", "claw"));
		final Ai prismW = wr("claw", 2, "fire", 2, "bomb", 1);
		E("prismhorn").n("Prismhorn").em("🦌").hp(215, 215).boss().tags("fiend").weak("ranged").passive("prism", 1).mv("claw", "Crystal Gore", A(13)).mv("fire", "Prism Beam", A(12, "magic"), card("s_burn", 1)).mv("bomb", "Shard Volley", A(10, "ranged"), deb("weak", 1)).mv("roar", "Refract", buff("str", 2), blk(12))
			.ai((e, g) ->
			{
				if (e.turn % 3 == 0)
				{
					List<String> o = new ArrayList<>(Arrays.asList("melee", "ranged", "magic", null));
					o.removeIf(s -> e.turn > 0 && (s == null ? e.eprot == null : s.equals(e.eprot)));
					e.eprot = o.get(g.rng.nextInt(o.size()));
				}
				return e.turn % 4 == 3 ? "roar" : prismW.pick(e, g);
			});

		// ACT 2: Thornwood Wilds
		E("hollowwisp").n("Hollow Wisp").em("👻").hp(28, 32).tags("spirit").weak("melee").mv("blast", "Wisp Blast", A(8, "magic")).mv("haunt", "Haunt", A(4, "magic"), deb("low", 1)).ai(wr("blast", 2, "haunt", 1));
		E("shadearcher").n("Shade Archer").em("🏹").hp(34, 38).tags("spirit").weak("magic").mv("arrow", "Spectral Arrow", A(10, "ranged")).mv("dodge", "Fade", blk(8), A(4, "ranged")).ai(wr("arrow", 2, "dodge", 1));
		E("cinderfiend").n("Cinderfiend").em("👿").hp(70, 76).tags("fiend").weak("magic").mv("claw", "Cinder Claw", A(13)).mv("fball", "Fireball", A(11, "magic"), card("s_burn", 1)).ai(wr("claw", 1, "fball", 1));
		E("duskfiend").n("Duskfiend").em("😈").hp(82, 88).tags("fiend").weak("magic").mv("rend", "Rend", A(16)).mv("fury", "Dusk Fury", buff("str", 2), blk(8)).ai(wr("rend", 2, "fury", 1));
		E("thornshaman").n("Thorn Shaman").em("🧝").hp(24, 28).weak("melee").mv("snare", "Bramble Snare", A(4, "magic"), deb("drain", 2)).mv("wind", "Thorn Bolt", A(7, "magic")).mv("heal", "Sap Mend", healall(6)).ai(wr("snare", 1, "wind", 2, "heal", 1));
		E("verdrake").n("Verdant Drake").em("🐲").hp(58, 64).tags("drake").weak("ranged").mv("fire", "Flame Breath", A(10, "fire"), card("s_burn", 1)).mv("bite", "Bite", A(10)).ai(wr("fire", 1, "bite", 1));
		E("grimwing").n("Grimwing").em("🦇").hp(46, 50).tags("spirit").weak("ranged").mv("scythe", "Reaping Wing", A(10)).mv("wither", "Wither", A(5), deb("low", 2)).ai(wr("scythe", 2, "wither", 1));
		E("frostyeti").n("Frost Yeti").em("🥶").hp(66, 72).weak("magic").mv("club", "Frost Fist", A(12), deb("drain", 1)).mv("chill", "Glacial Guard", blk(12), buff("str", 1)).ai(wr("club", 2, "chill", 1));
		E("barkguard").n("Barkguard").em("🌲").hp(30, 34).weak("magic").mv("mace", "Branch Swing", A(7)).mv("form", "Grove Formation", blkall(6)).ai(wr("mace", 2, "form", 1));
		E("ambusher").n("Poacher Ambusher").em("🥷").hp(36, 40).weak("melee").mv("amb", "Ambush", A(9, "ranged")).mv("rob", "Rob", A(5), steal(12)).ai(wr("amb", 2, "rob", 1));
		E("stingclaw").n("Stingclaw").em("🦂").hp(30, 34).weak("melee").mv("sting", "Sting", A(5), deb("poison", 3)).mv("pincer", "Pincer", A(4, "melee", 2)).ai(wr("sting", 1, "pincer", 1));
		E("glitchwisp").n("Glitch Wisp").em("🌀").hp(158, 164).elite().weak("ranged").mv("discord", "Discord", A(15, "magic")).mv("conf", "Scramble", A(6, "magic"), cardDraw("s_dizzy", 2)).mv("mad", "Madness", A(4, "magic"), deb("weak", 2), deb("low", 1)).ai(wr("discord", 2, "conf", 1, "mad", 1));
		final Ai broodW = wr("sting", 1, "pincer", 1);
		E("broodempress").n("Brood Empress").em("🦂").hp(148, 154).elite().weak("melee").mv("sting", "Venom Sting", A(8), deb("poison", 4)).mv("pincer", "Pincers", A(7, "melee", 2)).mv("guard", "Call the Brood", summon("broodguard", 2))
			.ai((e, g) -> { if (!e.flags.contains("called") && e.hp < e.max / 2.0) { e.flags.add("called"); return "guard"; } return broodW.pick(e, g); });
		E("broodguard").n("Brood Guard").em("🐜").hp(22, 26).weak("melee").mv("mend", "Tend the Empress", healboss(10)).mv("nip", "Nip", A(4)).ai(cyc("mend", "nip"));
		E("ringleader").n("Ringleader Vex").em("🎩").hp(140, 146).elite().weak("melee").mv("books", "Gadget Barrage", A(5, "ranged", 3)).mv("rock", "Blast Charge", A(18, "none")).mv("guest", "\"Ah, fresh catch!\"", blk(15), buff("str", 1)).ai(cyc("books", "guest", "rock", "books", "rock"));
		E("sentinel").n("Spectral Sentinel").em("👻").hp(150, 156).elite().tags("spirit").weak("magic").mv("m", "Spectral Slash", A(17)).mv("r", "Spectral Arrow", A(17, "ranged")).mv("g", "Spectral Blast", A(17, "magic")).mv("b", "Rally", buff("str", 2), blk(10))
			.ai((e, g) ->
			{
				if (e.turn % 4 == 3) return "b";
				List<String> o = new ArrayList<>(Arrays.asList("m", "r", "g"));
				if (!e.hist.isEmpty()) o.remove(e.hist.get(e.hist.size() - 1));
				return o.get(g.rng.nextInt(o.size()));
			});
		E("hydra").n("Tri-Head Hydra").em("🐲").hp(165, 172).elite().tags("drake").weak("ranged").mv("fire", "Flame Breath", A(22, "fire"), card("s_burn", 1)).mv("toxic", "Toxic Breath", A(10, "fire"), deb("poison", 6)).mv("ice", "Icy Breath", A(10, "fire"), deb("drain", 2)).mv("shock", "Shocking Breath", A(10, "fire"), deb("weak", 2)).mv("bite", "Triple Bite", A(7, "melee", 3)).ai(wr("fire", 2, "toxic", 1, "ice", 1, "shock", 1, "bite", 2));
		E("gravemaw").n("Gravemaw").em("💀").hp(225, 225).boss().tags("spirit").weak("melee").reborn(120).mv("light", "Grave Lightning", A(7, "magic", 3)).mv("bash", "Bone Crush", A(20)).mv("hounds", "Howl for the Pack", summon("bonepup", 2), blk(10))
			.ai((e, g) -> { long h = count(g, "bonepup"); if (e.turn == 0 || (h == 0 && e.turn % 3 == 0)) return "hounds"; return e.turn % 2 == 1 ? "light" : "bash"; });
		E("bonepup").n("Bonepup").em("🐕").hp(28, 32).tags("spirit").weak("melee").mv("bite", "Bite", A(8)).ai((e, g) -> "bite");
		E("ursalith").n("Ursalith").em("🐻").hp(245, 245).boss().weak("magic").mv("maul", "Stone Maul", A(20)).mv("shock", "Shockwave", A(13, "magic"), deb("low", 1)).mv("roar", "Furious Roar", buff("str", 2), blk(15)).mv("traps", "Scatter Snares", A(8), cardDraw("s_snare", 2)).ai(cyc("maul", "shock", "traps", "maul", "roar"));
		final Ai silkW = wr("bite", 2, "spit", 2, "web", 1);
		E("silkqueen").n("Silk Queen").em("🕷️").hp(240, 240).boss().weak("melee").mv("web", "Sticky Silk", deb("drain", 2), cardDraw("s_silk", 2), blk(10)).mv("bite", "Blight Bite", A(11), deb("venom", 2)).mv("spit", "Aether Spit", A(15, "magic"), drainpp(6)).mv("spawn", "Hatch Silklings", summon("silkling", 2))
			.ai((e, g) -> { if (e.turn == 0) return "web"; long s = count(g, "silkling"); if (s == 0 && e.turn % 4 == 2) return "spawn"; return silkW.pick(e, g); });
		E("silkling").n("Silkling").em("🕸️").hp(16, 18).weak("melee").mv("bite", "Bite", A(5), deb("poison", 2)).ai((e, g) -> "bite");

		// ACT 3: Frostpeak Range
		E("tuskling").n("Tuskling").em("🐗").hp(38, 42).weak("magic").mv("spear", "Tusk Jab", A(9)).mv("shield", "Hunker", blk(8), A(4)).ai(wr("spear", 2, "shield", 1));
		E("tuskbrute").n("Tusk Brute").em("🐗").hp(58, 64).weak("magic").mv("cleave", "Cleave", A(12)).mv("cry", "For the Herd!", buff("str", 1), blk(6)).ai(wr("cleave", 2, "cry", 1));
		E("glarebeast").n("Glarebeast").em("👁️").hp(84, 90).weak("magic").mv("club", "Crushing Glare", A(16)).mv("stomp", "Stomp", A(8), deb("low", 1)).ai(wr("club", 2, "stomp", 1));
		E("snowkong").n("Snowkong").em("🦍").hp(70, 76).weak("ranged").mv("smash", "Avalanche Smash", A(13)).mv("roar", "Chest Pound", A(5), deb("weak", 2)).ai(wr("smash", 2, "roar", 1));
		E("dawnstag").n("Dawnstag").em("🦌").hp(68, 74).weak("ranged").mv("strike", "Radiant Charge", A(13)).mv("defend", "Dawn Shield", blk(12), heal(6)).ai(wr("strike", 2, "defend", 1));
		E("acolyte").n("Dawn Acolyte").em("🧑‍🦳").hp(56, 60).weak("melee").mv("smite", "Smite", A(10, "magic")).mv("pray", "Blessing", healall(10)).ai(wr("smite", 2, "pray", 1));
		E("frostlupe").n("Frost Lupine").em("🐺").hp(72, 78).weak("ranged").mv("rend", "Rend", A(7, "melee", 2)).mv("howl", "Howl", buff("str", 2)).ai(wr("rend", 3, "howl", 1));
		E("gnasher").n("Rift Gnasher").em("👾").hp(76, 82).weak("magic").mv("claw", "Rift Claw (pierces wards)", P(12, "melee")).ai((e, g) -> "claw");
		E("icicleimp").n("Icicle Imp").em("❄️").hp(38, 42).weak("magic").mv("blast", "Ice Blast", A(9, "magic"), deb("drain", 1)).ai((e, g) -> "blast");
		E("nightfang").n("Nightfang").em("🦇").hp(52, 58).weak("melee").mv("bite", "Draining Bite", L(10, "melee", 1)).ai((e, g) -> "bite");
		E("pyrehound").n("Pyre Hound").em("🐕").hp(58, 64).tags("fiend").weak("melee").mv("bite", "Searing Bite", A(12)).ai((e, g) -> "bite");
		E("bloodleech").n("Bloodleech").em("🩸").hp(90, 96).weak("ranged").mv("blood", "Blood Siphon", L(14, "magic", 1)).mv("sip", "Bond Leech", A(6, "magic"), drainpp(4)).ai(wr("blood", 2, "sip", 1));
		E("skywing").n("Skywing").em("🦅").hp(38, 42).weak("ranged").passive("flying", 1).mv("dive", "Dive", A(9, "ranged")).mv("gust", "Gust", A(5, "ranged"), blk(5)).ai(wr("dive", 2, "gust", 1));
		E("pactmystic").n("Pact Mystic").em("🧙").hp(44, 48).weak("ranged").mv("atk", "Frost Hex", A(11, "magic")).mv("grd", "Guard", blkall(5)).ai(wr("atk", 3, "grd", 1));
		E("pactarcher").n("Pact Archer").em("🧝").hp(44, 48).weak("melee").mv("atk", "Arrow", A(11, "ranged")).mv("grd", "Guard", blkall(5)).ai(wr("atk", 3, "grd", 1));
		E("pactwarrior").n("Pact Warrior").em("🗡️").hp(44, 48).weak("magic").mv("atk", "Greatblade Swing", A(11)).mv("grd", "Guard", blkall(5)).ai(wr("atk", 3, "grd", 1));
		E("brutusk").n("Brutusk, Alpha of the Herd").em("🐗").hp(215, 220).elite().weak("magic").mv("smash", "Tusk Smash", A(22)).mv("rocks", "Boulder Toss", A(9, "ranged", 2)).mv("cry", "Crush them, my herd!", buffall("str", 2)).ai(cyc("smash", "rocks", "cry", "smash", "rocks"));
		E("tuskguard").n("Tuskguard").em("🛡️").hp(38, 42).weak("magic").mv("hit", "Club", A(7)).ai((e, g) -> "hit");
		E("tuskshaman").n("Tusk Shaman").em("🧙").hp(38, 42).weak("melee").mv("hit", "Aether Blast", A(7, "magic")).mv("heal", "Mend the Alpha", healboss(12)).ai(cyc("hit", "heal"));
		guard("tuskarcher", "Tusk Archer", "🏹", "ranged", false);
		E("kharvex").n("Kharvex, Alpha of the Pyre").em("🐈‍⬛").hp(205, 210).elite().tags("fiend").weak("melee").mv("slash", "Venom Slash", A(16), deb("poison", 3)).mv("fball", "Pyre Orb", A(14, "magic")).mv("wrath", "Inferno Pounce", P(28, "melee"), drainpp(10))
			.ai((e, g) -> e.turn % 4 == 3 ? "wrath" : (g.rng.nextDouble() < .5 ? "slash" : "fball"));
		guard("pyrebrute", "Pyre Brute", "😈", "melee", false);
		guard("pyrestalker", "Pyre Stalker", "😈", "ranged", false);
		guard("pyreseer", "Pyre Seer", "😈", "magic", false);
		E("seraphyn").n("Seraphyn, Alpha of the Dawn").em("🦄").hp(200, 205).elite().weak("magic").mv("slash", "Dawn Slashes", A(7, "melee", 3)).mv("magic", "Holy Light", A(18, "magic")).mv("bless", "Dawn Blessing", heal(15), blk(10)).ai(wr("slash", 2, "magic", 2, "bless", 1));
		guard("starfoal", "Starfoal", "🐴", "melee", false);
		guard("grumblebear", "Grumblebear", "🐻", "magic", true);
		guard("glimmersprite", "Glimmer Sprite", "🧚", "ranged", false);
		E("skyrend").n("Skyrend, Alpha of the Storm").em("🦅").hp(200, 205).elite().weak("ranged").passive("flying", 1).mv("whirl", "Whirlwind", A(6, "ranged", 3)).mv("tornado", "Tornado", A(16, "magic")).mv("gale", "Gale", blk(15), buff("str", 1)).ai(wr("whirl", 2, "tornado", 2, "gale", 1));
		guard("galewing", "Galewing", "🐦", "magic", false).passive("flying", 1);
		guard("squallwing", "Squallwing", "🐦", "ranged", false).passive("flying", 1);
		guard("talonwing", "Talonwing", "🐦", "melee", false).passive("flying", 1);
		final String[] auroraNames = {"Gale", "Shade", "Crimson", "Frost", "Tempest"};
		final String[][] auroraMoves = {{"smoke", "choke"}, {"shadow", "dark"}, {"bbar", "bsac"}, {"ibar", "prison"}, {"wrath", "split", "virus"}};
		E("aurorax").n("Aurorax").em("🌌").hp(440, 440).boss().weak("ranged").passive("ward", 1)
			.mv("call0", "Galewisp, to my side!", summon("galewisp", 1), blk(8))
			.mv("call1", "Shadewisp, to my side!", summon("shadewisp", 1), blk(8))
			.mv("call2", "Bloodwisp, to my side!", summon("bloodwisp", 1), blk(8))
			.mv("call3", "Frostwisp, to my side!", summon("frostwisp", 1), blk(8))
			.mv("call4", "BEHOLD THE TEMPEST!", buff("str", 2), blk(15))
			.mv("smoke", "Choking Gale", A(14, "magic"), deb("poison", 4)).mv("choke", "Suffocate", A(8, "none"), deb("weak", 2))
			.mv("shadow", "Shadow Shards", A(9, "ranged", 2), drainpp(5)).mv("dark", "Embrace Darkness", deb("low", 2), blk(10))
			.mv("bbar", "Crimson Torrent", L(13, "magic", 1)).mv("bsac", "Blood Pact", A(14, "none"), heal(10))
			.mv("ibar", "Frozen Torrent", A(15, "magic"), deb("drain", 2)).mv("prison", "Ice Prison", blk(25), cardDraw("s_dizzy", 1))
			.mv("wrath", "Wrath of the Storm", A(16, "magic")).mv("split", "Soul Siphon", L(12, "magic", 1)).mv("virus", "Static Plague", A(9, "none"), deb("poison", 5))
			.ai((e, g) ->
			{
				double f = (double) e.hp / e.max;
				int ph = f > .8 ? 0 : f > .6 ? 1 : f > .4 ? 2 : f > .2 ? 3 : 4;
				e.n = "Aurorax (" + auroraNames[ph] + ")";
				if (e.ph < 0 || ph > e.ph) { e.ph = ph; return "call" + ph; }
				String[] p = auroraMoves[ph];
				return p[e.turn % p.length];
			});
		E("galewisp").n("Galewisp").em("💨").hp(40, 44).weak("melee").mv("hit", "Choking Bolt", A(6, "magic"), deb("poison", 2)).ai((e, g) -> "hit");
		E("shadewisp").n("Shadewisp").em("🌘").hp(40, 44).weak("melee").mv("hit", "Shadow Bolt", A(6, "ranged"), drainpp(3)).ai((e, g) -> "hit");
		E("bloodwisp").n("Bloodwisp").em("🩸").hp(40, 44).weak("melee").mv("hit", "Blood Offering", healboss(12)).ai((e, g) -> "hit");
		E("frostwisp").n("Frostwisp").em("🧊").hp(40, 44).weak("melee").mv("hit", "Frost Bolt", A(6, "magic"), deb("drain", 1)).ai((e, g) -> "hit");

		// ACT 4: Cinder Caldera
		E("emberfly").n("Emberfly").em("🦟").hp(26, 30).weak("ranged").mv("bite", "Bond Drain", A(6), drainpp(4)).ai((e, g) -> "bite");
		E("magmablob").n("Magma Blob").em("🔥").hp(62, 66).weak("ranged").passive("magmahide", 2).split("magmalet").mv("splash", "Lava Splash", A(10)).mv("harden", "Harden", blk(10), A(4)).ai(wr("splash", 2, "harden", 1));
		E("magmalet").n("Magmalet").em("🔸").hp(18, 20).weak("ranged").mv("splash", "Splash", A(6)).ai((e, g) -> "splash");
		E("spinelizard").n("Obsidian Spinelizard").em("🦎").hp(82, 86).weak("magic").mv("volley", "Spine Volley", A(7, "ranged", 2)).mv("harden", "Obsidian Hide", blk(14), A(5)).ai(wr("volley", 2, "harden", 1));
		E("forgerhino").n("Forge Rhino").em("🦏").hp(100, 105).weak("magic").mv("smash", "Anvil Charge", A(14)).mv("mend", "Forge Mend", healall(12), blk(6)).ai(wr("smash", 2, "mend", 1));
		E("pyroclast").n("Pyroclast").em("🌋").hp(115, 120).weak("ranged").mv("lava", "Lava Blast", A(20, "magic")).mv("slam", "Slam", A(12)).ai(wr("lava", 1, "slam", 1));
		E("voidstalker").n("Void Stalker").em("👿").hp(106, 112).tags("fiend").weak("melee").mv("whip", "Void Lash", A(12)).mv("tele", "Phase Shift", blk(15), A(6)).ai(wr("whip", 2, "tele", 1));
		E("tonguelasher").n("Tonguelasher").em("👅").hp(92, 98).tags("fiend").weak("melee").mv("lash", "Tongue Lash", A(13, "magic"), heal(6)).mv("lick", "Lick", A(6), deb("weak", 2)).ai(wr("lash", 2, "lick", 1));
		E("basalt").n("Basalt Sentry").em("🗿").hp(100, 108).weak("melee").mv("rock", "Rockfall", A(16)).mv("skin", "Stone Skin", blk(20)).ai(wr("rock", 2, "skin", 1));
		E("cindermaw").n("Cindermaw").em("🌋").hp(340, 340).elite().weak("ranged").mv("rocks", "Volcanic Rocks", A(36, "ranged")).mv("fire", "Magma Breath", A(36, "magic")).mv("stomp", "Stomp", A(24)).mv("heal", "Call Menders", summon("embermender", 2), blk(20))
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
		E("embermender").n("Ember Mender").em("🩹").hp(34, 38).weak("melee").mv("heal", "Mend Cindermaw", healboss(15)).mv("hit", "Bonk", A(5)).ai(cyc("heal", "heal", "hit"));
		E("ophira").n("Ophira").em("🐍").hp(320, 320).elite().weak("magic").mv("dive", "Submerge", simple("zphase"), blk(20), cardDraw("s_fumes", 2)).mv("spit", "Blight Spit", A(14, "ranged"), deb("venom", 2)).mv("blast", "Azure Blast", A(16, "magic"), deb("weak", 1)).mv("whip", "Magma Tail", A(30))
			.ai((e, g) ->
			{
				int s = e.turn % 3;
				if (s == 0 && e.turn > 0) return "dive";
				String ph = e.phase == null ? "green" : e.phase;
				return "green".equals(ph) ? "spit" : "blue".equals(ph) ? "blast" : "whip";
			});
		E("cinderant").n("Cinder Ant").em("🐜").hp(9, 11).weak("melee").mv("nib", "Nibble", A(4)).ai((e, g) -> "nib");
		E("ashbat").n("Ash Bat").em("🦇").hp(26, 30).weak("ranged").mv("hit", "Energy Drain", A(8, "ranged"), deb("drain", 2)).ai((e, g) -> "hit");
		E("triblob").n("Tri-Blob").em("🟠").hp(95, 100).weak("magic").split3().mv("shot", "Seeking Glob (hits what you don't ward)", A(17, "adaptive")).ai((e, g) -> "shot");
		E("blobk").n("Strike Bloblet").em("🔸").hp(15, 17).weak("magic").mv("hit", "Bite", A(6)).ai((e, g) -> "hit");
		E("blobr").n("Shot Bloblet").em("🔸").hp(15, 17).weak("melee").mv("hit", "Spit", A(6, "ranged")).ai((e, g) -> "hit");
		E("blobg").n("Aether Bloblet").em("🔸").hp(15, 17).weak("ranged").mv("hit", "Zap", A(6, "magic")).ai((e, g) -> "hit");
		E("burrowclaw").n("Burrowclaw").em("🦡").hp(115, 120).weak("ranged").mv("slash", "Slash", A(18)).mv("dig", "Dig", blk(20), buff("str", 1)).ai(wr("slash", 2, "dig", 1));
		E("spinebeast").n("Spinebeast").em("🦖").hp(105, 110).weak("melee").mv("spines", "Spine Barrage", A(9, "ranged", 2)).ai((e, g) -> "spines");
		E("rekindler").n("Rekindler").em("🧿").hp(115, 120).weak("melee").mv("blast", "Lava Bolt", A(19, "magic")).mv("rez", "Rekindle", simple("revive"))
			.ai((e, g) -> (e.turn % 3 == 2 && g.cb != null && g.cb.enemies.stream().anyMatch(x -> x.dead && !x.boss && !x.elite && !"rekindler".equals(x.id))) ? "rez" : "blast");
		E("voidtyrant").n("Void Tyrant").em("😈").hp(220, 226).elite().tags("fiend").weak("melee").mv("flurry", "Lash Flurry", A(7, "melee", 4)).mv("tele", "Void Step", blk(20), A(9)).ai(wr("flurry", 2, "tele", 1));
		E("magmaroth").n("Magmaroth").em("🗿").hp(600, 600).boss().weak("ranged")
			.mv("strike", "Caldera Flare", A(20, "magic")).mv("wrath", "Eruption (no ward works)", A(26, "none"))
			.mv("set1", "Summon Spinebeast", summon("spinebeast", 1), blk(15))
			.mv("set2", "Summon Lesser Cindermaw", summon("cindermawjr", 1), blk(20))
			.mv("set3", "Summon Lava Menders", summon("lavamender", 2))
			.ai((e, g) ->
			{
				double f = (double) e.hp / e.max;
				if (f < .8 && e.flags.add("s1")) return "set1";
				if (f < .5 && e.flags.add("s2")) return "set2";
				if (f < .25 && e.flags.add("s3")) return "set3";
				return e.turn % 2 == 1 ? "wrath" : "strike";
			});
		E("cindermawjr").n("Lesser Cindermaw").em("🌋").hp(120, 125).weak("ranged").mv("rocks", "Volcanic Rocks", A(20, "ranged")).mv("fire", "Magma Breath", A(20, "magic")).ai((e, g) -> g.rng.nextDouble() < .5 ? "rocks" : "fire");
		E("lavamender").n("Lava Mender").em("🩹").hp(28, 32).weak("melee").mv("heal", "Mend Magmaroth", healboss(15)).ai((e, g) -> "heal");

		// ACT 5: Starfall Spire
		E("sunblade").n("Sunguard Blade").em("🗡️").hp(54, 58).weak("magic").mv("hit", "Sunlit Thrust", A(15)).ai((e, g) -> "hit");
		E("sunbow").n("Sunguard Bow").em("🎯").hp(54, 58).weak("melee").mv("hit", "Arrow", A(10, "ranged")).ai((e, g) -> "hit");
		E("sunseer").n("Sunguard Seer").em("🧙‍♀️").hp(54, 58).weak("ranged").mv("hit", "Star Bolt", A(9, "magic")).mv("heal", "Seer's Mend", healall(6)).ai(cyc("hit", "heal", "hit"));
		E("serpentsage").n("Serpent Sage").em("🐍").hp(105, 110).weak("melee").mv("hit", "Serpent Bolt", A(16, "magic"), deb("venom", 2)).ai((e, g) -> "hit");
		E("starprowler").n("Starprowler").em("🐆").hp(115, 120).weak("ranged").mv("hit", "Triple Slash", A(7, "melee", 3)).ai((e, g) -> "hit");
		E("spearcolossus").n("Spear Colossus").em("🏛️").hp(170, 180).weak("melee").mv("throw", "Throw", A(15, "ranged")).mv("jav", "Skewer (pierces wards)", P(24, "ranged")).ai(cyc("throw", "throw", "jav"));
		E("thundercolossus").n("Thunder Colossus").em("⚡").hp(100, 105).weak("ranged").mv("hit", "Thunderclap", A(26, "magic")).ai((e, g) -> "hit");
		final String[][] perms = {{"magic", "ranged", "melee"}, {"ranged", "magic", "melee"}, {"magic", "ranged", "melee"}, {"ranged", "magic", "melee"}, {"melee", "magic", "ranged"}, {"ranged", "melee", "magic"}};
		EnemyDef chim = E("chimera").n("Orbmane Chimera").em("🦁").hp(240, 250).elite().weak("ranged");
		for (String[] p : perms)
		{
			String k = key(p);
			StringBuilder nm = new StringBuilder("Charging: ");
			for (int i = 0; i < p.length; i++) nm.append(i > 0 ? " → " : "").append(Defs.styleName(p[i]));
			chim.mv("c_" + k, nm.toString(), blk(12));
			chim.mv("v_" + k, "Orb Barrage", A(14, p[0]), A(14, p[1]), A(14, p[2]));
		}
		chim.ai((e, g) ->
		{
			if (e.turn % 2 == 0)
			{
				e.vk = key(perms[g.rng.nextInt(perms.length)]);
				return "c_" + e.vk;
			}
			return "v_" + e.vk;
		});
		E("bullwark").n("Bullwark").em("🐂").hp(215, 225).elite().weak("magic").mv("crush", "Crush", A(24)).mv("flare", "Red Flare", buff("str", 2), blk(12)).mv("heal", "Rally Allies", healall(25)).ai(cyc("crush", "flare", "crush", "heal"));
		final Ai quetzW = wr("breath", 2, "bite", 2, "rain", 1);
		E("quetzal").n("Stormquetzal").em("🦕").hp(380, 380).elite().weak("melee").passive("ward", 1).mv("tail", "Raise Tail", summon("quetzaltail", 2), blk(15)).mv("breath", "Thunder Breath", A(20, "magic")).mv("bite", "Bite", A(22)).mv("rain", "Lightning Rain", A(6, "none", 3))
			.ai((e, g) -> { long t = count(g, "quetzaltail"); if (e.turn == 0 || (t == 0 && e.turn % 4 == 0)) return "tail"; return quetzW.pick(e, g); });
		E("quetzaltail").n("Quetzal Tail").em("🦎").hp(38, 42).weak("melee").mv("slam", "Tail Slam", A(7, "ranged")).ai((e, g) -> "slam");
		final Ai crimW = wr("rain", 1, "slash", 2);
		E("lunarisr").n("Crimson Lunaris").em("🔴").hp(360, 360).elite().weak("magic").mv("rain", "Blood Rain", L(7, "none", 2)).mv("slash", "Moonfire Slash", A(20)).mv("call", "Call Crimson Prowler", summon("crimsonprowler", 1), blk(12)).ai((e, g) -> e.turn == 1 ? "call" : crimW.pick(e, g));
		E("crimsonprowler").n("Crimson Prowler").em("🐆").hp(30, 34).weak("ranged").mv("hit", "Pounce", A(8)).ai((e, g) -> "hit");
		E("lunarisb").n("Azure Lunaris").em("🔵").hp(360, 360).elite().weak("melee").mv("throw", "Glaive Throw", A(22), deb("low", 1)).mv("storm", "Frost Storm", A(12, "magic"), deb("drain", 2)).mv("bulwark", "Ice Bulwark", blk(30)).mv("blizz", "Blizzard", A(8, "magic"), cardDraw("s_dizzy", 2)).ai(cyc("storm", "throw", "bulwark", "blizz", "throw"));
		E("lunarise").n("Eclipse Lunaris").em("🌒").hp(340, 340).elite().weak("ranged").mv("shield", "Eclipse Shield", blk(20), buff("thorns", 3)).mv("clone", "Shadow Clones", summon("eclipseshade", 2)).mv("cresc", "Crescent Strike", A(18)).mv("dark", "Total Eclipse", A(6, "none"), deb("weak", 2), deb("low", 1)).ai(cyc("cresc", "shield", "clone", "cresc", "dark"));
		E("eclipseshade").n("Eclipse Shade").em("👤").hp(22, 24).weak("magic").mv("hit", "Shadow Strike", A(8)).ai((e, g) -> "hit");
		Defs.Fx disprot = simple("disprot");
		E("solaris").n("Solaris").em("☀️").hp(840, 840).boss().weak("melee").passive("pureblood", 1)
			.mv("spear", "Sun Lance", A(26)).mv("shield", "Corona Bash", A(16), deb("low", 2)).mv("sweep", "Solar Sweep (no ward works)", A(14, "none"))
			.mv("triple", "Triple Strike (shatters your ward)", disprot, pierce3())
			.mv("grapple", "Grapple", A(20, "none"), deb("weak", 2), deb("drain", 2))
			.mv("flare", "Solar Flare", buff("str", 3), blk(25)).mv("beams", "Light Beams", A(18, "none"), card("s_burn", 1))
			.ai((e, g) ->
			{
				double f = (double) e.hp / e.max;
				if (f < .2 && e.flags.add("enr")) { e.n = "Solaris (Supernova)"; return "flare"; }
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
