package com.wildbound.game;

import static com.wildbound.game.Defs.ENC;
import static com.wildbound.game.Defs.POT;
import static com.wildbound.game.Defs.RL;
import static com.wildbound.game.Defs.ST;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

final class MiscData
{
	private MiscData() { }

	private static List<String> L(String... a) { return new ArrayList<>(Arrays.asList(a)); }

	@SafeVarargs
	private static void add(List<List<String>> to, List<String>... encs) { to.addAll(Arrays.asList(encs)); }

	static void load()
	{
		// tamers and their partners
		Defs.CLASSES.put("W", new Defs.ClassDef("W", "Brawler", "🔥", 80, "ember_collar", "Emberfang", "fire wolf",
			"Strike. Fights fang-to-fang beside Emberfang: builds Strength, lands huge single hits and tears through enemy armor."));
		Defs.CLASSES.put("R", new Defs.ClassDef("R", "Skirmisher", "🍃", 72, "swift_bandana", "Zephyx", "wind fox",
			"Shot. Strikes from range with Zephyx: stacks Poison and Blight, fires quick multi-hits and draws lots of cards."));
		Defs.CLASSES.put("M", new Defs.ClassDef("M", "Mystic", "🌙", 76, "mote_lantern", "Lumoth", "spirit moth",
			"Aether. Channels Lumoth's glowing Motes into huge spells, freezes close-range foes and sweeps whole packs."));
		Defs.STARTER.put("W", L("w_scratch", "w_scratch", "w_scratch", "w_scratch", "w_scratch", "w_brace", "w_brace", "w_brace", "w_brace", "w_headbutt", "w_twinfang"));
		Defs.STARTER.put("R", L("r_winddart", "r_winddart", "r_winddart", "r_winddart", "r_winddart", "r_sidestep", "r_sidestep", "r_sidestep", "r_sidestep", "r_toxicquill", "r_snapshot"));
		Defs.STARTER.put("M", L("m_glimmer", "m_glimmer", "m_glimmer", "m_glimmer", "m_glimmer", "m_veil", "m_veil", "m_veil", "m_veil", "m_gather", "m_moonfire", "m_lumishell"));

		// statuses
		ST("str", "Strength", "💪", false, "Attacks deal +X damage per hit.");
		ST("def", "Toughness", "🧱", false, "Gain +X Block from cards.");
		ST("weak", "Weakened", "🥀", true, "Deals 25% less attack damage. Lasts X turns.");
		ST("low", "Exposed", "💔", true, "Guard broken: takes 50% more attack damage. Lasts X turns.");
		ST("drain", "Frail", "🩻", true, "Gains 25% less Block from cards. Lasts X turns.");
		ST("poison", "Poison", "🟢", true, "Takes X damage at the start of its turn, then Poison drops by 1.");
		ST("venom", "Blight", "🦠", true, "Takes X damage at the start of its turn, then Blight RISES by 1 (max 20).");
		ST("frozen", "Frozen", "❄️", true, "Frozen in place: its Strike attacks fail. Shot and Aether attacks still work. Lasts X turns.");
		ST("stun", "Stunned", "💫", true, "Skips its next action.");
		ST("recoil", "Retaliate", "↩️", false, "Whenever hit by an attack, deal X damage back.");
		ST("enrage", "Enrage", "😡", false, "Whenever you play a Skill, gains X Strength.");
		ST("magmahide", "Magma Hide", "🌋", false, "Whenever hit by a Strike attack, deals X damage to the attacker.");
		ST("flying", "Flying", "🪽", false, "Out of reach: takes 50% less Strike damage.");
		ST("rootguard", "Root Guard", "🌱", false, "Takes 50% less damage while its Sproutlings live.");
		ST("nextBlk", "Dug In", "🦶", false, "Gain X Block at the start of next turn.");
		ST("frenzy", "Wildfire", "🔥", false, "Gain X Strength at the start of each turn.");
		ST("miasma", "Miasma", "🌫️", false, "At turn start, apply X Poison to ALL enemies.");
		ST("echo", "Resonance", "🔔", false, "Whenever you spend Motes, deal X damage to a random enemy.");
		ST("wisps", "Wisps", "👻", false, "At end of turn, deal 5 damage to a random enemy X times.");
		ST("charge", "Static Charge", "⚡", false, "Next X attacks deal +5 damage.");
		ST("mirror", "Mirror Wings", "🦋", false, "Reflects X% of attack damage aimed at you until your next turn.");
		ST("evade", "Perched", "🌳", false, "Strike attacks deal no damage this turn.");
		ST("barrier", "Spirit Barrier", "🔰", false, "Strike attacks deal half damage this turn.");
		ST("secondwind", "Second Wind", "🌬️", false, "When HP drops below 25%, heal 25% of Max HP (once).");
		ST("fireproof", "Fireproof", "🧯", false, "Immune to flame breath this combat.");
		ST("antidote", "Antidote", "💊", false, "Immune to Poison and Blight this combat.");
		ST("growth", "Growing Rage", "📈", false, "Gains X Strength at the end of each of its turns.");
		ST("prism", "Prism Ward", "💠", false, "Every 3 turns it shifts its ward to a random style (or none). It takes 30% less damage from the style shown under its name.");
		ST("adapt", "Adaptive Ward", "💠", false, "After taking 3 hits of one style, it wards against that style (takes 50% less from it).");
		ST("ward", "Shielded", "🔰", false, "Takes 50% less damage while any of its summoned minions are alive.");
		ST("thorns", "Thorns", "🌵", false, "Whenever hit by an attack, deals X damage back.");
		ST("pureblood", "Pure", "✨", false, "Immune to Poison and Blight.");
		ST("tstr", "Pumped", "💢", false, "+X Strength until the end of this turn.");
		ST("nobl", "Rent", "✂️", true, "Can't gain Block. Lasts X turns.");
		ST("nextDraw", "Quick Draw", "🃏", false, "Draw X extra cards next turn.");
		ST("keen", "Keen Eye", "🔭", false, "Multi-hit attacks deal +1 damage per hit.");
		ST("twinshot", "Echo Quiver", "🔁", false, "Each attack has an X% chance to trigger twice.");
		ST("focus", "Hunter's Focus", "🧿", false, "Draw X extra cards each turn.");
		ST("attune", "Third Eye", "👁️", false, "Gain X Motes at the start of each turn.");
		ST("conduit", "Mote Conduit", "🪄", false, "Spells cost X fewer Motes.");
		ST("empower", "Empower", "💜", false, "Spells that cost Motes deal +X damage.");
		ST("echoall", "Resonance (amplified)", "🔔", false, "Whenever you spend Motes, deal X damage to ALL enemies.");
		ST("quills", "Quill Storm", "🌬️", false, "At the start of your turn, add X Stray Quills to your hand.");
		ST("flameward", "Flameguard", "🛡️", false, "Immune to flame breath. Lasts X turns.");

		// encounters
		Defs.ActEnc a1 = new Defs.ActEnc();
		add(a1.easy, L("puffkit", "puffkit"), L("nibbit", "nibbit", "nibbit"), L("chirplet", "chirplet", "chirplet"), L("thug", "lookout"), L("moomba"));
		add(a1.norm, L("bladebeetle"), L("drizzle", "drizzle"), L("boulderkin"), L("mossback"), L("rattlebones", "gloomshroom"), L("ragehog", "ragehog"), L("sparkimp", "sparkimp", "sparkimp"), L("bandit", "puffkit"), L("bladebeetle", "puffkit"));
		add(a1.elite, L("ironhide"), L("digmaw"), L("mossmother"), L("rumblehorn"));
		add(a1.boss, L("pyrewyrm"), L("prismhorn"));
		ENC.put(1, a1);
		Defs.ActEnc a2 = new Defs.ActEnc();
		add(a2.easy, L("stingclaw", "stingclaw"), L("hollowwisp", "hollowwisp"), L("ambusher"));
		add(a2.norm, L("hollowwisp", "shadearcher"), L("cinderfiend"), L("duskfiend"), L("thornshaman", "thornshaman", "thornshaman"), L("verdrake"), L("grimwing", "grimwing"), L("frostyeti"), L("barkguard", "barkguard", "barkguard"), L("ambusher", "ambusher"), L("stingclaw", "cinderfiend"));
		add(a2.elite, L("glitchwisp"), L("broodempress"), L("ringleader"), L("sentinel"), L("hydra"));
		add(a2.boss, L("gravemaw"), L("ursalith"), L("silkqueen"));
		ENC.put(2, a2);
		Defs.ActEnc a3 = new Defs.ActEnc();
		add(a3.easy, L("tuskling", "tuskling"), L("icicleimp", "icicleimp"), L("skywing", "skywing"));
		add(a3.norm, L("tuskbrute", "tuskbrute", "tuskling"), L("glarebeast"), L("snowkong", "tuskbrute"), L("dawnstag", "acolyte"), L("frostlupe", "frostlupe"), L("gnasher"), L("tonguelasher", "pyrehound"), L("skywing", "skywing", "skywing"), L("pactwarrior", "pactarcher", "pactmystic"), L("bloodleech", "icicleimp"), L("nightfang", "frostlupe"));
		add(a3.elite, L("tuskguard", "brutusk", "tuskshaman", "tuskarcher"), L("pyrebrute", "kharvex", "pyrestalker", "pyreseer"), L("starfoal", "seraphyn", "grumblebear", "glimmersprite"), L("galewing", "skyrend", "squallwing", "talonwing"));
		add(a3.boss, L("aurorax"));
		ENC.put(3, a3);
		Defs.ActEnc a4 = new Defs.ActEnc();
		add(a4.easy, L("emberfly", "emberfly", "emberfly"), L("cinderant", "cinderant", "cinderant", "cinderant"), L("magmablob"));
		add(a4.norm, L("spinelizard", "emberfly"), L("forgerhino", "emberfly"), L("pyroclast"), L("ashbat", "ashbat", "cinderant"), L("triblob"), L("burrowclaw"), L("spinebeast", "ashbat"), L("rekindler", "cinderant", "cinderant"), L("magmablob", "spinelizard"));
		add(a4.elite, L("cindermaw"), L("ophira"), L("voidstalker", "voidtyrant"));
		add(a4.boss, L("magmaroth"));
		ENC.put(4, a4);
		Defs.ActEnc a5 = new Defs.ActEnc();
		add(a5.easy, L("sunblade", "sunbow", "sunseer"), L("starprowler"), L("serpentsage"));
		add(a5.norm, L("sunblade", "sunbow", "sunseer", "serpentsage"), L("spearcolossus"), L("thundercolossus", "serpentsage"), L("starprowler", "starprowler"), L("spearcolossus", "sunbow"), L("thundercolossus", "starprowler"), L("serpentsage", "serpentsage", "sunseer"));
		add(a5.elite, L("quetzal"), L("lunarisr"), L("lunarisb"), L("lunarise"), L("chimera", "bullwark"));
		add(a5.boss, L("solaris"));
		ENC.put(5, a5);

		// relics (tamer gear and trinkets)
		RL("ember_collar", "Ember Collar", "🔥", "S", "Start each fight with 1 Strength. Heal 4 HP at the end of each fight.");
		RL("swift_bandana", "Swift Bandana", "🎽", "S", "Start each fight with 2 extra cards in hand.");
		RL("mote_lantern", "Mote Lantern", "🏮", "S", "Start each fight with 4 Motes.");
		RL("power_bracer", "Power Bracer", "💪", "C", "Start each combat with 1 Strength.");
		RL("thorn_charm", "Thorn Charm", "🌵", "C", "Start each combat with 3 Retaliate.");
		RL("morning_tea", "Morning Tea", "☕", "C", "Gain 1 extra energy on your first turn of each fight.");
		RL("lucky_coin", "Lucky Coin", "🪙", "C", "Gain 30% more coins from fights. Card rewards are slightly more likely to be Rare.");
		RL("friendship_bell", "Friendship Bell", "🔔", "C", "+10 Max Bond. Bond restores are 50% stronger.").pick = r -> { r.maxPP += 10; r.pp += 10; };
		RL("hero_scarf", "Hero's Scarf", "🧣", "C", "Start each fight with 1 Strength and 4 Block.");
		RL("sturdy_boots", "Sturdy Boots", "🥾", "C", "Start each combat with 1 Toughness.");
		RL("spicy_jerky", "Spicy Jerky", "🌶️", "C", "At the start of each fight, take a bite: lose 3 HP and gain 1 Strength.");
		RL("spirit_jar", "Spirit Jar", "🫙", "C", "Whenever an enemy is defeated, restore 3 Bond.");
		RL("tower_shield", "Tower Shield", "🛡️", "U", "Start each combat with 10 Block.");
		RL("rage_fang", "Rage Fang", "🦷", "U", "Start each fight with 1 Strength. While below half HP, your attacks deal 25% more.");
		RL("hunter_cap", "Hunter's Cap", "🧢", "U", "Deal 25% more damage to Elites and Bosses.");
		RL("spirit_charm", "Spirit Charm", "🪬", "U", "Deal 30% more damage to Spirits.");
		RL("sunstone", "Sunstone", "☀️", "U", "Deal 30% more damage to Fiends.");
		RL("drakebane", "Drakebane Arrowhead", "🐉", "U", "Deal 30% more damage to Drakes.");
		RL("fireproof_cloak", "Fireproof Cloak", "🧯", "U", "Flame breath deals 75% less damage to you.");
		RL("phoenix_feather", "Phoenix Feather", "🪶", "U", "Once per combat, when your HP falls below 25%, heal 15 HP.");
		RL("victory_ribbon", "Victory Ribbon", "🎀", "U", "Whenever an enemy is defeated, gain 1 energy.");
		RL("aether_crystal", "Aether Crystal", "🔮", "U", "Aether attacks deal +2 damage per hit.");
		RL("hawk_goggles", "Hawk Goggles", "🥽", "U", "Shot attacks deal +2 damage per hit.");
		RL("iron_knuckles", "Iron Knuckles", "🥊", "U", "Strike attacks deal +2 damage per hit.");
		RL("sun_pendant", "Sun Pendant", "📿", "U", "Start each fight with 100% Surge. It recharges 30% per turn instead of 20%.");
		RL("ward_stone", "Ward Stone", "💠", "U", "Wards cost 3 Bond instead of 5.");
		RL("feather_boots", "Feather Boots", "👟", "U", "At the start of every 3rd turn, gain 1 energy.");
		RL("revival_seed", "Revival Seed", "🌰", "R", "Once per run, when you would fall, recover to 30% of your Max HP instead.");
		RL("guardian_shell", "Guardian Shell", "🐚", "R", "Take 2 less damage from each enemy attack hit.");
		RL("master_sash", "Master's Sash", "🎗️", "R", "+20 Max Bond. Start each combat with 1 Strength and 1 Toughness.").pick = r -> { r.maxPP += 20; r.pp += 20; };
		RL("bramble_mail", "Bramble Mail", "🌹", "R", "Start each fight with 5 Retaliate and 2 Toughness.");
		RL("hex_ring", "Hex Ring", "💍", "R", "Whenever you apply Exposed, apply 1 more.");
		RL("savage_gauntlets", "Savage Gauntlets", "🧤", "R", "Strike attacks deal +3 damage per hit.");
		RL("gilded_saddle", "Gilded Saddle", "🏇", "B", "+1 Energy each turn. Trading Post prices are 25% higher.");
		RL("magma_heart", "Magma Heart", "❤️‍🔥", "B", "+1 Energy each turn. It burns: lose 4 HP at the start of each fight.");
		RL("cursed_band", "Cursed Band", "⛓️", "B", "+1 Energy each turn. Your Strike and Shot hits deal 1 less damage.");
		RL("thorn_crown", "Thorn Crown", "👑", "B", "+1 Energy each turn. You heal 25% less from everything.");
		RL("star_compass", "Star Compass", "🧭", "B", "Draw 1 extra card each turn. +5 Max Bond.").pick = r -> { r.maxPP += 5; r.pp += 5; };
		RL("windrunner_vest", "Windrunner Vest", "🦺", "B", "Shot attacks deal +2 damage per hit. Start each fight with 2 Toughness.");
		RL("pet_pebble", "Pet Pebble", "🪨", "X", "Gain 2 Block at the start of each turn. It loves you.");

		// hatchlings: very rare cosmetic followers from bosses
		Defs.PETS.put("pyrewyrm", "Pyrewyrm Hatchling");
		Defs.PETS.put("prismhorn", "Prismfawn");
		Defs.PETS.put("gravemaw", "Gravepup");
		Defs.PETS.put("ursalith", "Ursalith Cub");
		Defs.PETS.put("silkqueen", "Silk Princess");
		Defs.PETS.put("aurorax", "Aurorette");
		Defs.PETS.put("magmaroth", "Magmaroth Jr.");
		Defs.PETS.put("solaris", "Sunny");
		for (String b : Defs.PETS.keySet())
		{
			Defs.RL("pet_" + b, Defs.PETS.get(b), "🐾", "P", "Your hatchling " + Defs.PETS.get(b) + " tags along. Purely cosmetic: proof of luck and dedication.").boss = b;
		}
		Defs.VRARE.put("W", "w_cataclysm");
		Defs.VRARE.put("R", "r_skypiercer");
		Defs.VRARE.put("M", "m_eclipse");

		// supplies
		POT("bond_tonic", "Bond Tonic", "🧃", true, "Restore 15 Bond.", g -> g.ppGain(15));
		POT("herbal_tea", "Herbal Tea", "🍵", true, "Restore 25 Bond and remove your debuffs.", g -> { g.ppGain(25); if (g.cb != null) for (String s : new String[]{"weak", "low", "drain", "poison", "venom"}) g.P().st.remove(s); });
		POT("battle_brew", "Battle Brew", "⚗️", false, "Gain 2 Strength and 2 Toughness.", g -> { g.applyP("str", 2); g.applyP("def", 2); });
		POT("hearty_stew", "Hearty Stew", "🍲", true, "Heal 20% of your Max HP.", g -> g.heal((int) Math.ceil(g.run.maxHp * .2)));
		POT("sun_melon", "Sun Melon", "🍉", true, "Heal 18 HP.", g -> g.heal(18));
		POT("overdrive", "Overdrive Serum", "🧪", false, "Gain 3 Strength and 3 Toughness. Lose 10 HP.", g -> { g.loseHp(10); g.applyP("str", 3); g.applyP("def", 3); });
		POT("fizzy_soda", "Fizzy Soda", "🥤", false, "Gain 2 energy.", g -> g.gainE(2));
		POT("fire_salve", "Fireproof Salve", "🧯", false, "Immune to flame breath this combat.", g -> g.applyP("fireproof", 1));
		POT("antidote", "Antidote", "💊", false, "Cure Poison and Blight; immune to both this combat.", g -> { g.P().st.remove("poison"); g.P().st.remove("venom"); g.applyP("antidote", 1); });
		POT("focus_mints", "Focus Mints", "🍬", false, "Draw 3 cards.", g -> g.draw(3));
		POT("surge_cell", "Surge Cell", "🔋", false, "Gain 50% Surge.", g -> g.specGain(50));
		POT("escape_flare", "Escape Flare", "🎆", false, "Escape a non-boss fight (no rewards).", g -> g.escape());
	}
}
