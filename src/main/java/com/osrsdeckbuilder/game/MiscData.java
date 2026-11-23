package com.osrsdeckbuilder.game;

import static com.osrsdeckbuilder.game.Defs.ENC;
import static com.osrsdeckbuilder.game.Defs.POT;
import static com.osrsdeckbuilder.game.Defs.RL;
import static com.osrsdeckbuilder.game.Defs.ST;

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
		// classes
		Defs.CLASSES.put("W", new Defs.ClassDef("W", "Warrior", "⚔️", 80, "fighter_torso", "Melee. Builds Strength, lands huge single hits, drains enemy defence and fires godsword specs."));
		Defs.CLASSES.put("R", new Defs.ClassDef("R", "Ranger", "🏹", 72, "ava", "Ranged. Stacks Poison and Venom, fires fast multi-hit attacks and enchanted bolts, draws lots of cards."));
		Defs.CLASSES.put("M", new Defs.ClassDef("M", "Mage", "🔮", 76, "rune_pouch", "Magic. Crafts Runes for huge spells, freezes melee foes, and climbs from Rush to Barrage."));
		Defs.STARTER.put("W", L("w_strike", "w_strike", "w_strike", "w_strike", "w_strike", "w_defend", "w_defend", "w_defend", "w_defend", "w_bash", "w_dds"));
		Defs.STARTER.put("R", L("r_strike", "r_strike", "r_strike", "r_strike", "r_strike", "r_defend", "r_defend", "r_defend", "r_defend", "r_dart", "r_msb"));
		Defs.STARTER.put("M", L("m_strike", "m_strike", "m_strike", "m_strike", "m_strike", "m_defend", "m_defend", "m_defend", "m_defend", "m_craft", "m_blast", "m_sol"));

		// statuses
		ST("str", "Strength", "💪", false, "Attacks deal +X damage per hit.");
		ST("def", "Defence", "🧱", false, "Gain +X Block from cards.");
		ST("weak", "Weakened", "🥀", true, "Deals 25% less attack damage. Lasts X turns.");
		ST("low", "Lowered", "💔", true, "Defence lowered: takes 50% more attack damage. Lasts X turns.");
		ST("drain", "Drained", "🩻", true, "Gains 25% less Block from cards. Lasts X turns.");
		ST("poison", "Poison", "🟢", true, "Takes X damage at the start of its turn, then Poison drops by 1.");
		ST("venom", "Venom", "🐍", true, "Takes X damage at the start of its turn, then Venom RISES by 1 (max 20).");
		ST("frozen", "Frozen", "❄️", true, "Frozen in place: its Melee attacks fail. Ranged and Magic still work. Lasts X turns.");
		ST("stun", "Stunned", "💫", true, "Skips its next action.");
		ST("recoil", "Recoil", "↩️", false, "Whenever hit by an attack, deal X damage back.");
		ST("enrage", "Enrage", "😡", false, "Whenever you play a Skill, gains X Strength.");
		ST("lavaskin", "Lava Skin", "🌋", false, "Whenever hit by a Melee attack, deals X damage to the attacker.");
		ST("flying", "Flying", "🪽", false, "Out of melee reach: takes 50% less Melee damage.");
		ST("rooted", "Rooted Guard", "🌱", false, "Takes 50% less damage while its Growthlings live.");
		ST("nextBlk", "Platelegs", "👖", false, "Gain X Block at the start of next turn.");
		ST("turmoil", "Turmoil", "🌀", false, "Gain X Strength at the start of each turn.");
		ST("serp", "Serpentine", "🐍", false, "At turn start, apply X Poison to ALL enemies.");
		ST("tome", "Tome of Fire", "📕", false, "Whenever you spend Runes, deal X damage to a random enemy.");
		ST("thrall", "Thrall", "👻", false, "At end of turn, deal 5 damage to a random enemy X times.");
		ST("charge", "Charge", "⚡", false, "Next X attacks deal +5 damage.");
		ST("veng", "Vengeance", "😤", false, "Reflects X% of attack damage aimed at you until your next turn.");
		ST("safe", "Safespotted", "🪨", false, "Melee attacks deal no damage this turn.");
		ST("sotd", "Power of Death", "☠️", false, "Melee attacks deal half damage this turn.");
		ST("redemp", "Redemption", "🙏", false, "When HP drops below 25%, heal 25% of Max HP (once).");
		ST("antifire", "Antifire", "🧯", false, "Immune to dragonfire this combat.");
		ST("antivenom", "Anti-venom", "💉", false, "Immune to Poison and Venom this combat.");
		ST("growth", "Growing Rage", "📈", false, "Gains X Strength at the end of each of its turns.");
		ST("tdpray", "Shifting Prayer", "🙏", false, "Every 3 turns it switches its protection prayer to a random style (or none). It takes 30% less damage from the style shown under its name.");
		ST("adapt", "Adaptive Prayer", "🙏", false, "After taking 3 hits of one combat style, it prays against that style (takes 50% less from it) until it roars.");
		ST("ward", "Warded", "🔰", false, "Takes 50% less damage while any of its summoned minions are alive.");
		ST("thorns", "Thorns", "🌵", false, "Whenever hit by an attack, deals X damage back.");
		ST("pimmune", "Poison Immune", "🧪", false, "Immune to Poison and Venom.");
		ST("tstr", "Temporary Strength", "💢", false, "+X Strength until the end of this turn.");
		ST("nobl", "Severed", "✂️", true, "Can't gain Block. Lasts X turns.");
		ST("nextDraw", "Quick Draw", "🃏", false, "Draw X extra cards next turn.");
		ST("eagle", "Eagle Eye", "🦅", false, "Multi-hit attacks deal +1 damage per hit.");
		ST("dizana", "Dizana's Quiver", "🏹", false, "Each attack has an X% chance to trigger twice.");
		ST("rigour", "Rigour", "🎯", false, "Draw X extra cards each turn.");
		ST("augury", "Augury", "👁️", false, "Gain X Runes at the start of each turn.");
		ST("kodai", "Kodai Wand", "🪄", false, "Spells cost X fewer Runes.");
		ST("mmight", "Mystic Might", "🔮", false, "Spells that cost Runes deal +X damage.");
		ST("tomeall", "Tome of Fire (charged)", "📕", false, "Whenever you spend Runes, deal X damage to ALL enemies.");
		ST("rapid", "Rapid Fire", "💨", false, "At the start of your turn, add X Bronze Knives to your hand.");
		ST("dfs", "Dragonfire Ward", "🛡️", false, "Immune to dragonfire. Lasts X turns.");

		// encounters
		Defs.ActEnc a1 = new Defs.ActEnc();
		add(a1.easy, L("goblin", "goblin"), L("rat", "rat", "rat"), L("chicken", "chicken", "chicken"), L("man", "woman"), L("cow"));
		add(a1.norm, L("alkharid"), L("dwiz", "dwiz"), L("hillgiant"), L("mossgiant"), L("skeleton", "zombie"), L("barbarian", "barbarian"), L("imp", "imp", "imp"), L("highway", "goblin"), L("alkharid", "goblin"));
		add(a1.elite, L("bkt"), L("mole"), L("bryophyta"), L("obor"));
		add(a1.boss, L("elvarg"), L("tdemon"));
		ENC.put(1, a1);
		Defs.ActEnc a2 = new Defs.ActEnc();
		add(a2.easy, L("scorpion", "scorpion"), L("revimp", "revimp"), L("bandit"));
		add(a2.norm, L("revimp", "revgob"), L("gdemon"), L("bdemon"), L("druid", "druid", "druid"), L("gdragon"), L("ankou", "ankou"), L("icegiant"), L("dwarrior", "dwarrior", "dwarrior"), L("bandit", "bandit"), L("scorpion", "gdemon"));
		add(a2.elite, L("chaosele"), L("scorpia"), L("crazyarch"), L("revknight"), L("kbd"));
		add(a2.boss, L("vetion"), L("callisto"), L("venenatis"));
		ENC.put(2, a2);
		Defs.ActEnc a3 = new Defs.ActEnc();
		add(a3.easy, L("hobgoblin", "hobgoblin"), L("icefiend", "icefiend"), L("aviansie", "aviansie"));
		add(a3.norm, L("ork", "ork", "hobgoblin"), L("cyclops"), L("jogre", "ork"), L("saraknight", "saraprist"), L("werewolf", "werewolf"), L("gorak"), L("bloodveld", "zhound"), L("aviansie", "aviansie", "aviansie"), L("spwarrior", "spranger", "spmage"), L("reaver", "icefiend"), L("vampyre", "werewolf"));
		add(a3.elite, L("strongstack", "graardor", "steelwill", "grimspike"), L("tstanon", "kril", "zakln", "balfrug"), L("starlight", "zilyana", "growler", "bree"), L("skree", "kree", "geerin", "kilisa"));
		add(a3.boss, L("nex"));
		ENC.put(3, a3);
		Defs.ActEnc a4 = new Defs.ActEnc();
		add(a4.easy, L("tzkih", "tzkih", "tzkih"), L("jalnib", "jalnib", "jalnib", "jalnib"), L("tzkek"));
		add(a4.norm, L("tokxil", "tzkih"), L("mejkot", "tzkih"), L("ketzek"), L("jalmejrah", "jalmejrah", "jalnib"), L("jalak"), L("jalimkot"), L("jalxil", "jalmejrah"), L("jalzek", "jalnib", "jalnib"), L("tzkek", "tokxil"));
		add(a4.elite, L("jad"), L("zulrah"), L("abyssal", "gabyssal"));
		add(a4.boss, L("zuk"));
		ENC.put(4, a4);
		Defs.ActEnc a5 = new Defs.ActEnc();
		add(a5.easy, L("berserker", "warcher", "seer"), L("jaguar"), L("shaman"));
		add(a5.norm, L("berserker", "warcher", "seer", "shaman"), L("javelin"), L("shockwave", "shaman"), L("jaguar", "jaguar"), L("javelin", "warcher"), L("shockwave", "jaguar"), L("shaman", "shaman", "seer"));
		add(a5.elite, L("hueycoatl"), L("bloodmoon"), L("bluemoon"), L("eclipse"), L("manticore", "minotaur"));
		add(a5.boss, L("sol"));
		ENC.put(5, a5);

		// relics
		RL("fighter_torso", "Fighter Torso", "🦺", "S", "Start each fight with 1 Strength. Heal 4 HP at the end of each fight.");
		RL("ava", "Ranger Boots", "👢", "S", "Start each fight with 2 extra cards in hand.");
		RL("rune_pouch", "Rune Pouch", "👝", "S", "Start each fight with 4 Runes.");
		RL("amulet_str", "Amulet of Strength", "📿", "C", "Start each combat with 1 Strength.");
		RL("recoil", "Ring of Recoil", "💍", "C", "Start each combat with 3 Recoil.");
		RL("explorer", "Explorer's Ring", "💍", "C", "Gain 1 extra energy on your first turn of each fight.");
		RL("wealth", "Ring of Wealth", "💰", "C", "Gain 30% more coins from fights. Card rewards are slightly more likely to be Rare.");
		RL("holy_wrench", "Holy Wrench", "🔧", "C", "+10 Max Prayer. Prayer restores are 50% stronger.").pick = r -> { r.maxPP += 10; r.pp += 10; };
		RL("glory", "Amulet of Glory", "📿", "C", "Start each fight with 1 Strength and 4 Block.");
		RL("combat_brace", "Combat Bracelet", "📿", "C", "Start each combat with 1 Defence.");
		RL("rock_cake", "Dwarven Rock Cake", "🪨", "C", "At the start of each fight, take a bite: lose 3 HP and gain 1 Strength.");
		RL("bonecrusher", "Bonecrusher", "🦴", "C", "Whenever an enemy dies, restore 3 Prayer.");
		RL("dragon_def", "Dragon Defender", "🛡️", "U", "Start each combat with 10 Block.");
		RL("berserker", "Berserker Ring", "💍", "U", "Start each fight with 1 Strength. While below half HP, your attacks deal 25% more.");
		RL("slayer_helm", "Slayer Helmet", "⛑️", "U", "Deal 25% more damage to Elites and Bosses.");
		RL("salve", "Salve Amulet (ei)", "📿", "U", "Deal 30% more damage to Undead.");
		RL("arclight", "Arclight", "✨", "U", "Deal 30% more damage to Demons.");
		RL("dhcb", "Dragon Hunter Crossbow", "🐉", "U", "Deal 30% more damage to Dragons.");
		RL("antifire_shield", "Anti-dragon Shield", "🛡️", "U", "Dragonfire deals 75% less damage to you.");
		RL("phoenix", "Phoenix Necklace", "🔥", "U", "Once per combat, when your HP falls below 25%, heal 15 HP.");
		RL("slaughter", "Ring of Endurance", "💍", "U", "Whenever an enemy dies, gain 1 energy.");
		RL("occult", "Occult Necklace", "🔮", "U", "Magic attacks deal +2 damage per hit.");
		RL("anguish", "Necklace of Anguish", "🏹", "U", "Ranged attacks deal +2 damage per hit.");
		RL("torture", "Amulet of Torture", "⚔️", "U", "Melee attacks deal +2 damage per hit.");
		RL("lightbearer", "Lightbearer", "💡", "U", "Start each fight with 100% special attack energy. It regenerates 30% per turn instead of 20%.");
		RL("spectral", "Spectral Spirit Shield", "🛡️", "U", "Protection prayers cost 3 Prayer instead of 5.");
		RL("graceful", "Graceful Outfit", "👟", "U", "At the start of every 3rd turn, gain 1 energy.");
		RL("ring_life", "Ring of Life", "💍", "R", "Once per run, when you would die, heal to 30% of your Max HP instead.");
		RL("elysian", "Elysian Spirit Shield", "🛡️", "R", "Take 2 less damage from each enemy attack hit.");
		RL("max_cape", "Max Cape", "🧥", "R", "+20 Max Prayer. Start each combat with 1 Strength and 1 Defence.").pick = r -> { r.maxPP += 20; r.pp += 20; };
		RL("suffering", "Ring of Suffering (i)", "💍", "R", "Start each fight with 5 Recoil and 2 Defence.");
		RL("brimstone", "Brimstone Ring", "💍", "R", "Whenever you apply Lowered, apply 1 more.");
		RL("fero", "Ferocious Gloves", "🧤", "R", "Melee attacks deal +3 damage per hit.");
		RL("barrows_gloves", "Barrows Gloves", "🧤", "B", "+1 Energy each turn. Grand Exchange prices are 25% higher.");
		RL("infernal", "Infernal Cape", "🧣", "B", "+1 Energy each turn. It burns: lose 4 HP at the start of each fight.");
		RL("tormented", "Tormented Bracelet", "📿", "B", "+1 Energy each turn. Your Melee and Ranged hits deal 1 less damage.");
		RL("avernic", "Avernic Defender", "🛡️", "B", "+1 Energy each turn. You heal 25% less from everything.");
		RL("rada", "Rada's Blessing 4", "🪬", "B", "Draw 1 extra card each turn. +5 Max Prayer.").pick = r -> { r.maxPP += 5; r.pp += 5; };
		RL("masori", "Masori Body (f)", "🦺", "B", "Ranged attacks deal +2 damage per hit. Start each fight with 2 Defence.");
		RL("pet_rock", "Pet Rock", "🪨", "X", "Gain 2 Block at the start of each turn. It loves you.");

		// pets
		Defs.PETS.put("elvarg", "Elvarg Hatchling");
		Defs.PETS.put("tdemon", "Tormented Imp");
		Defs.PETS.put("vetion", "Vet'ion Jr.");
		Defs.PETS.put("callisto", "Callisto Cub");
		Defs.PETS.put("venenatis", "Venenatis Spiderling");
		Defs.PETS.put("nex", "Nexling");
		Defs.PETS.put("zuk", "TzRek-Zuk");
		Defs.PETS.put("sol", "Smol Heredit");
		for (String b : Defs.PETS.keySet())
		{
			Defs.RL("pet_" + b, Defs.PETS.get(b), "🐾", "P", "Your pet " + Defs.PETS.get(b) + " follows you. Purely cosmetic: a flex of luck and grind.").boss = b;
		}
		Defs.VRARE.put("W", "w_scythe");
		Defs.VRARE.put("R", "r_tbow");
		Defs.VRARE.put("M", "m_tumeken");

		// potions
		POT("prayer", "Prayer Potion", "🧪", true, "Restore 15 Prayer.", g -> g.ppGain(15));
		POT("restore", "Super Restore", "🧪", true, "Restore 25 Prayer and remove your debuffs.", g -> { g.ppGain(25); if (g.cb != null) for (String s : new String[]{"weak", "low", "drain", "poison", "venom"}) g.P().st.remove(s); });
		POT("combat", "Super Combat Potion", "⚗️", false, "Gain 2 Strength and 2 Defence.", g -> { g.applyP("str", 2); g.applyP("def", 2); });
		POT("brew", "Saradomin Brew", "🍶", true, "Heal 20% of your Max HP.", g -> g.heal((int) Math.ceil(g.run.maxHp * .2)));
		POT("angler", "Anglerfish", "🐡", true, "Heal 18 HP.", g -> g.heal(18));
		POT("overload", "Overload", "🧪", false, "Gain 3 Strength and 3 Defence. Lose 10 HP.", g -> { g.loseHp(10); g.applyP("str", 3); g.applyP("def", 3); });
		POT("stamina", "Stamina Potion", "🥤", false, "Gain 2 energy.", g -> g.gainE(2));
		POT("antifire", "Super Antifire", "🧯", false, "Immune to dragonfire this combat.", g -> g.applyP("antifire", 1));
		POT("antivenom", "Anti-venom+", "💉", false, "Cure Poison and Venom; immune to both this combat.", g -> { g.P().st.remove("poison"); g.P().st.remove("venom"); g.applyP("antivenom", 1); });
		POT("agility", "Agility Potion", "🧃", false, "Draw 3 cards.", g -> g.draw(3));
		POT("surge", "Surge Potion", "🔋", false, "Gain 50% special attack energy.", g -> g.specGain(50));
		POT("teletab", "Teleport to House", "🏠", false, "Escape a non-boss fight (no rewards).", g -> g.escape());
	}
}
