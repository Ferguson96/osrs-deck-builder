package com.wildbound.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.GeneralPath;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Draws every creature, rival and partner in the game as a chibi, anime-style sprite. Nothing is
 * loaded from disk: each creature is a {@link Look} (a body plan, a palette and a handful of
 * features) rendered with Java2D on a 128x128 canvas.
 */
public final class CreatureArt
{
	private CreatureArt() { }

	/** How a creature looks. */
	public static final class Look
	{
		final String body;
		final Color main, belly, accent, eye;
		final Set<String> f = new HashSet<>();
		final Map<String, String> kv = new HashMap<>();

		Look(String body, int main, int belly, int accent, int eye, String flags)
		{
			this.body = body;
			this.main = new Color(main);
			this.belly = new Color(belly);
			this.accent = new Color(accent);
			this.eye = new Color(eye);
			for (String t : flags.trim().split("\\s+"))
			{
				if (t.isEmpty()) continue;
				int i = t.indexOf(':');
				if (i > 0) kv.put(t.substring(0, i), t.substring(i + 1));
				else f.add(t);
			}
		}

		boolean has(String k) { return f.contains(k); }
		String get(String k, String def) { return kv.getOrDefault(k, def); }
	}

	private static final Map<String, Look> LOOKS = new HashMap<>();
	private static final Map<String, BufferedImage> CACHE = new HashMap<>();

	private static void L(String id, String body, int main, int belly, int accent, int eye, String flags)
	{
		LOOKS.put(id, new Look(body, main, belly, accent, eye, flags));
	}

	static
	{
		// partners (the player)
		L("hero_W", "quad", 0xe2553a, 0xffd9a8, 0xffb22e, 0x6b2a12, "ears:wolf tail:flame flame mouth:fang blush eyes:bright scarf:2f6fd6");
		L("hero_R", "quad", 0x7fd6a6, 0xf4fff6, 0x2fa77c, 0x1f5c8c, "ears:fox tail:fluff mouth:smile blush leaf eyes:bright scarf:ffcf3a");
		L("hero_M", "bird", 0xb69cf2, 0xf3eaff, 0xffe27a, 0x4b2a9a, "wings:moth antennae mouth:smile blush glowdots eyes:bright");

		// act 1: Sunmeadow Isle
		L("puffkit", "round", 0xffc2d8, 0xfff3f7, 0xff86b0, 0x6b3a8c, "ears:cat tail:fluff mouth:cat blush whiskers");
		L("nibbit", "round", 0xa98a6e, 0xf2e2cc, 0x7ec850, 0x3b2a1a, "ears:round tail:thin mouth:buck blush");
		L("chirplet", "bird", 0xffe066, 0xfff7c9, 0xff9a2e, 0x3a2a10, "wings:feather beak tuft mouth:none blush");
		L("moomba", "quad", 0xf5f1e8, 0xffc7c7, 0x5a3d2b, 0x3a2a1a, "horns:two ears:round spots:5a3d2b mouth:smile blush");
		L("thug", "human", 0x5b4a3a, 0xf2c9a0, 0x7a2e2e, 0x2a1a10, "hair:spiky mask:bandana eyes:fierce mouth:grin");
		L("lookout", "human", 0xc06b2b, 0xf6d2ae, 0x3f6b3a, 0x2a1a10, "hair:pony eyes:fierce mouth:smirk hat:cap");
		L("sparkimp", "round", 0xff6b4a, 0xffd0a8, 0xffe14a, 0x2a1010, "horns:small tail:devil wings:bat mouth:fang eyes:fierce sparks");
		L("bladebeetle", "bug", 0x3f8ccf, 0xbfe6ff, 0xd8e6f2, 0x10202a, "horns:uni legs:6 shell eyes:fierce");
		L("drizzle", "wisp", 0x6fc7ff, 0xe2f6ff, 0xffffff, 0x1d4f8c, "drop mouth:smile blush glow");
		L("boulderkin", "golem", 0x9a8f80, 0xc9c0b2, 0x6aa84f, 0x2a2a2a, "moss eyes:fierce cracks");
		L("mossback", "quad", 0x6aa84f, 0xe8d9a8, 0x3f7a35, 0x1a2a10, "shell leaf mouth:smile eyes:sleepy");
		L("rattlebones", "tall", 0xf0ebdc, 0xd8d0bc, 0x5a5a6a, 0x48f0ff, "skull eyes:glow mouth:teeth ribs");
		L("gloomshroom", "tall", 0x8a6fb8, 0xf0e6d6, 0x5a3f8c, 0x2a1a3a, "cap:mushroom spots:f0e6d6 eyes:sleepy mouth:frown");
		L("ragehog", "quad", 0xb0603a, 0xe8b58a, 0xf5ecd8, 0x2a1010, "tusks ears:pig mane eyes:fierce mouth:snout angry");
		L("bandit", "human", 0x2c2c3a, 0xf2c9a0, 0x6a1f2a, 0x2a1a10, "hair:messy mask:eyes eyes:fierce mouth:grin hat:hood");
		L("ironhide", "golem", 0x6f7f8f, 0xaab8c4, 0xff7a2e, 0xff8a2e, "armor bolts eyes:glow");
		L("digmaw", "round", 0x6b4a3a, 0xd6a98a, 0xffb0b0, 0x1a1010, "claws snout:pink mouth:fang eyes:small dirt");
		L("mossmother", "tall", 0x4f8a3f, 0xc8e0a0, 0xff8ab0, 0x1a2a10, "leafhair flower vines eyes:sleepy mouth:smile");
		L("sproutling", "round", 0x8ad65a, 0xe8ffd0, 0x4f9a35, 0x1a2a10, "sprout mouth:smile blush");
		L("rumblehorn", "quad", 0x8a8f9a, 0xd0d4da, 0xf2e2b8, 0x1a1a1a, "horns:rhino ears:round armor eyes:fierce mouth:frown");
		L("pyrewyrm", "drake", 0xd8452b, 0xffd27a, 0xffb02e, 0xffd23a, "horns:back wings:dragon tail:flame flame mouth:fang eyes:fierce");
		L("prismhorn", "quad", 0xc8e6ff, 0xffffff, 0xb48cff, 0x7a4adf, "horns:antlers crystal eyes:glow sparkle aura");

		// act 2: Thornwood Wilds
		L("hollowwisp", "wisp", 0x9ad8c8, 0xe8fff8, 0x4aa38c, 0x0a3a30, "glow eyes:hollow mouth:o");
		L("shadearcher", "wisp", 0x6a6aa8, 0xc8c8f0, 0x3a3a6a, 0x9ad0ff, "hood eyes:glow bow");
		L("cinderfiend", "tall", 0xc23a2a, 0xff9a5a, 0x2a1a1a, 0xffe14a, "horns:curl tail:devil flame eyes:fierce mouth:fang claws");
		L("duskfiend", "tall", 0x3a2a5a, 0x8a6ab8, 0xff4a8a, 0xff4a8a, "horns:curl wings:bat tail:devil eyes:glow mouth:fang");
		L("thornshaman", "human", 0x4f7a3a, 0xd8b890, 0xa8402a, 0x2a1a10, "hair:leaf mask:tribal staff eyes:fierce mouth:none");
		L("verdrake", "drake", 0x4fa85a, 0xe8f0a8, 0x2f6a3a, 0xffd23a, "horns:back wings:dragon tail:spade mouth:fang eyes:fierce");
		L("grimwing", "bird", 0x3a3a4a, 0x8a8a9a, 0xc8c8d8, 0xd0ff4a, "wings:bat ears:bat eyes:glow mouth:fang hood");
		L("frostyeti", "tall", 0xf0f6ff, 0xb8d8f0, 0x6ab0e0, 0x1a3a6a, "fluffy horns:small mouth:fang eyes:fierce icicles");
		L("barkguard", "golem", 0x7a5a3a, 0xb8946a, 0x5a9a3a, 0xffe14a, "bark leaf eyes:glow");
		L("ambusher", "human", 0x3a4a2a, 0xf2c9a0, 0x6a5a2a, 0x2a1a10, "hair:spiky mask:bandana hat:hood eyes:fierce mouth:none");
		L("stingclaw", "bug", 0xd86a3a, 0xffc89a, 0x8a3a1a, 0x1a0a0a, "pincers stinger legs:6 eyes:fierce");
		L("glitchwisp", "wisp", 0xff4ae0, 0x4af0ff, 0xffff4a, 0xffffff, "glitch eyes:spiral mouth:zig glow aura");
		L("broodempress", "bug", 0x9a3a8a, 0xf0a8d8, 0xffd23a, 0x1a0a1a, "pincers stinger legs:6 crown eyes:fierce");
		L("broodguard", "bug", 0x7a4a6a, 0xd8a8c8, 0x5a2a4a, 0x1a0a1a, "legs:6 antennae eyes:small mouth:none");
		L("ringleader", "human", 0x6a2a8a, 0xf2c9a0, 0xffd23a, 0x2a1a10, "hair:slick hat:top monocle eyes:fierce mouth:grin cape");
		L("sentinel", "wisp", 0x8ab0d8, 0xe0f0ff, 0xc0c8d8, 0x4af0ff, "helmet armor eyes:glow glow");
		L("hydra", "serpent", 0x3a8a6a, 0xd0e8a8, 0xffb02e, 0xffd23a, "heads:3 horns:back mouth:fang eyes:fierce");
		L("gravemaw", "quad", 0xe8e2d0, 0x6a6a7a, 0x2a2a3a, 0x7af0ff, "skull ribs tail:bone eyes:glow mouth:teeth aura");
		L("bonepup", "quad", 0xf0ebdc, 0xc8c0aa, 0x5a5a6a, 0x7af0ff, "skull ears:wolf eyes:glow mouth:teeth");
		L("ursalith", "tall", 0x8a7a6a, 0xd8c8a8, 0x7ab0c8, 0x2a1a10, "ears:bear crystal armor mouth:fang eyes:fierce");
		L("silkqueen", "spider", 0x5a2a7a, 0xd8a8f0, 0xffd23a, 0xff4a8a, "crown eyes:many mouth:fang");
		L("silkling", "spider", 0xb88ad8, 0xf0e0ff, 0x5a2a7a, 0x2a0a3a, "eyes:many mouth:smile blush");

		// act 3: Frostpeak Range
		L("tuskling", "quad", 0xc8a88a, 0xf0e0c8, 0xf5ecd8, 0x2a1a10, "tusks ears:pig fluffy mouth:snout blush");
		L("tuskbrute", "tall", 0x9a7a5a, 0xe0c8a8, 0xf5ecd8, 0x2a1010, "tusks ears:pig fluffy armor eyes:fierce mouth:snout");
		L("glarebeast", "round", 0x6a8ab0, 0xc8d8e8, 0xffffff, 0xff3a3a, "eyes:one horns:small mouth:fang fluffy");
		L("snowkong", "tall", 0xe8f0f8, 0xa8b8c8, 0x7a8a9a, 0x1a2a3a, "fluffy ape mouth:fang eyes:fierce angry");
		L("dawnstag", "quad", 0xf0d8a8, 0xfff6e0, 0xffd23a, 0x4a2a10, "horns:antlers halo eyes:bright mouth:smile");
		L("acolyte", "human", 0xf6f0e0, 0xf6d2ae, 0xffd23a, 0x3a2a10, "hat:hood halo eyes:sleepy mouth:smile");
		L("frostlupe", "quad", 0xb8d8f0, 0xf0f8ff, 0x6ab0e0, 0x1a4a8a, "ears:wolf tail:fluff mane icicles eyes:fierce mouth:fang");
		L("gnasher", "round", 0x4a2a6a, 0xa86ad8, 0xff4ae0, 0xff4ae0, "mouth:big eyes:glow rift");
		L("icicleimp", "round", 0x9ad8ff, 0xe8f8ff, 0xffffff, 0x1a4a8a, "horns:ice icicles tail:devil eyes:fierce mouth:fang");
		L("nightfang", "bird", 0x4a2a5a, 0xa87ab8, 0xff4a6a, 0xff4a6a, "wings:bat ears:bat mouth:fang eyes:glow");
		L("pyrehound", "quad", 0x3a1a1a, 0xc23a2a, 0xffb02e, 0xffd23a, "ears:wolf tail:flame flame horns:small eyes:glow mouth:fang");
		L("bloodleech", "serpent", 0xa82a3a, 0xf0a0a8, 0x5a1a2a, 0x1a0a0a, "mouth:big eyes:small slime");
		L("skywing", "bird", 0x6ab0e8, 0xf0f8ff, 0xffd23a, 0x1a2a4a, "wings:feather beak tuft eyes:fierce");
		L("pactmystic", "human", 0x3a4a8a, 0xf2c9a0, 0x9ad8ff, 0x2a1a10, "hat:wizard eyes:glow mouth:none staff");
		L("pactarcher", "human", 0x3a6a4a, 0xf2c9a0, 0x9ad8ff, 0x2a1a10, "hat:hood eyes:fierce mouth:none bow");
		L("pactwarrior", "human", 0x6a3a3a, 0xf2c9a0, 0x9ad8ff, 0x2a1a10, "helmet eyes:fierce mouth:frown armor");
		L("brutusk", "tall", 0x7a5a3a, 0xd8b890, 0xf5ecd8, 0x2a1010, "tusks ears:pig fluffy armor crown eyes:fierce mouth:snout angry aura");
		L("tuskguard", "tall", 0x8a6a4a, 0xd8c0a0, 0xf5ecd8, 0x2a1010, "tusks ears:pig helmet eyes:fierce mouth:snout");
		L("tuskshaman", "tall", 0xa88a6a, 0xe8d8c0, 0x6ac8a8, 0x2a1010, "tusks ears:pig mask:tribal staff eyes:sleepy mouth:snout");
		L("tuskarcher", "tall", 0x9a7a5a, 0xe0c8a8, 0x5a8a3a, 0x2a1010, "tusks ears:pig bow eyes:fierce mouth:snout");
		L("kharvex", "quad", 0x2a1a2a, 0xc23a2a, 0xffb02e, 0xffd23a, "ears:cat tail:flame flame horns:curl crown eyes:fierce mouth:fang aura");
		L("pyrebrute", "tall", 0x8a2a2a, 0xff9a5a, 0x2a1a1a, 0xffe14a, "horns:curl eyes:fierce mouth:fang armor");
		L("pyrestalker", "quad", 0xa83a2a, 0xffb08a, 0x2a1a1a, 0xffe14a, "horns:small ears:cat tail:devil eyes:fierce mouth:fang");
		L("pyreseer", "wisp", 0xff7a3a, 0xffd0a8, 0x8a2a2a, 0xffffff, "horns:curl flame eyes:glow glow");
		L("seraphyn", "quad", 0xfff8f0, 0xfff0c8, 0xffd23a, 0x4a8ad8, "horns:uni wings:angel mane halo eyes:bright mouth:smile aura");
		L("starfoal", "quad", 0xf8e8ff, 0xffffff, 0xb48cff, 0x4a2a8a, "horns:uni mane eyes:bright mouth:smile blush sparkle");
		L("grumblebear", "tall", 0xa87a5a, 0xf0d8b8, 0xffd23a, 0x2a1a10, "ears:bear halo eyes:sleepy mouth:frown fluffy");
		L("glimmersprite", "bird", 0xffe8a8, 0xfffbe8, 0x9ad8ff, 0x4a6ad8, "wings:fairy antennae eyes:bright mouth:smile blush glowdots");
		L("skyrend", "bird", 0x3a6ab0, 0xe8f0ff, 0xffd23a, 0xffd23a, "wings:feather beak tuft crown eyes:fierce aura lightning");
		L("galewing", "bird", 0x8ac8e8, 0xf0f8ff, 0x4a8ab0, 0x1a2a4a, "wings:feather beak tuft eyes:fierce");
		L("squallwing", "bird", 0x6a8ab0, 0xe0e8f0, 0x3a5a8a, 0x1a2a4a, "wings:feather beak tuft eyes:fierce");
		L("talonwing", "bird", 0x8a6a4a, 0xf0e0c8, 0x5a3a2a, 0x2a1a10, "wings:feather beak tuft claws eyes:fierce");
		L("aurorax", "drake", 0x3a5ad8, 0xc8f0ff, 0x7affd8, 0xe8ffff, "horns:back wings:aurora tail:spade crown eyes:glow mouth:fang aura lightning");
		L("galewisp", "wisp", 0xc8e8d8, 0xf0fff8, 0x8ac8a8, 0x1a4a3a, "glow eyes:sleepy swirl");
		L("shadewisp", "wisp", 0x4a3a6a, 0x8a7ab0, 0x2a1a3a, 0xff4ae0, "glow eyes:glow");
		L("bloodwisp", "wisp", 0xc83a4a, 0xffa0a8, 0x6a1a2a, 0xffffff, "glow eyes:glow drop");
		L("frostwisp", "wisp", 0x9ad8ff, 0xf0fbff, 0x4a8ad8, 0x1a3a8a, "glow eyes:sleepy icicles");

		// act 4: Cinder Caldera
		L("emberfly", "bird", 0xff8a2e, 0xffe0a8, 0xffe14a, 0x2a1010, "wings:fairy antennae flame eyes:bright mouth:none");
		L("magmablob", "blob", 0xff6a2a, 0xffc84a, 0x5a2a1a, 0x2a0a0a, "magma eyes:fierce mouth:o");
		L("magmalet", "blob", 0xff8a3a, 0xffd86a, 0x5a2a1a, 0x2a0a0a, "magma eyes:bright mouth:smile blush");
		L("spinelizard", "quad", 0x2a2a3a, 0x6a6a7a, 0xff6a2a, 0xff8a2e, "spikes tail:spade eyes:glow mouth:fang magma");
		L("forgerhino", "quad", 0x6a5a5a, 0xb8a8a0, 0xff8a2e, 0x2a1010, "horns:rhino armor magma eyes:fierce mouth:frown");
		L("pyroclast", "golem", 0x3a2a2a, 0x6a4a3a, 0xff6a2a, 0xffb02e, "magma cracks eyes:glow");
		L("voidstalker", "quad", 0x2a1a3a, 0x6a3a8a, 0xff4ae0, 0xff4ae0, "horns:curl tail:whip eyes:glow mouth:fang rift");
		L("tonguelasher", "round", 0xc84a6a, 0xffa8b8, 0xff4a8a, 0x2a0a1a, "mouth:tongue eyes:fierce horns:small");
		L("basalt", "golem", 0x4a4a5a, 0x7a7a8a, 0xff6a2a, 0xff8a2e, "wings:bat horns:curl eyes:glow cracks");
		L("cindermaw", "tall", 0x5a2a1a, 0xc8642a, 0xffb02e, 0xffe14a, "magma horns:curl crown mouth:big eyes:glow aura cracks");
		L("embermender", "round", 0xffa86a, 0xfff0d8, 0xff4a6a, 0x2a1010, "cross mouth:smile blush eyes:bright");
		L("ophira", "serpent", 0x3ab07a, 0xc8f0a8, 0xffd23a, 0xffd23a, "hood crown mouth:fang eyes:fierce aura");
		L("ophira_red", "serpent", 0xd8452b, 0xffd0a0, 0xffd23a, 0xffd23a, "hood crown mouth:fang eyes:fierce aura flame");
		L("ophira_blue", "serpent", 0x3a7ad8, 0xc8e8ff, 0xb8f0ff, 0xe8ffff, "hood crown mouth:fang eyes:glow aura icicles");
		L("cinderant", "bug", 0xd84a2a, 0xffa86a, 0x5a1a0a, 0x1a0a0a, "antennae legs:6 mouth:none eyes:small");
		L("ashbat", "bird", 0x5a4a4a, 0xa8988a, 0xff8a2e, 0xff8a2e, "wings:bat ears:bat mouth:fang eyes:glow");
		L("triblob", "blob", 0xff9a3a, 0xffe08a, 0x5a2a1a, 0x2a0a0a, "eyes:three mouth:o magma");
		L("blobk", "blob", 0xe85a3a, 0xffc0a8, 0x5a2a1a, 0x2a0a0a, "eyes:bright mouth:fang");
		L("blobr", "blob", 0x5ab84a, 0xd8ffb8, 0x2a5a1a, 0x0a2a0a, "eyes:bright mouth:o");
		L("blobg", "blob", 0x5a7ae8, 0xc8d8ff, 0x1a2a6a, 0x0a0a2a, "eyes:bright mouth:smile");
		L("burrowclaw", "round", 0x8a6a4a, 0xe0c8a8, 0x3a2a1a, 0x1a1010, "claws stripe mouth:fang eyes:fierce");
		L("spinebeast", "quad", 0x6a8a3a, 0xd0e0a0, 0xff8a2e, 0x2a1010, "spikes tail:spade horns:back eyes:fierce mouth:fang");
		L("rekindler", "wisp", 0xffb02e, 0xfff0a8, 0xff4a2a, 0x8a2a0a, "flame mask:tribal eyes:glow glow");
		L("voidtyrant", "tall", 0x2a1a3a, 0x6a3a8a, 0xff4ae0, 0xff4ae0, "horns:curl wings:bat tail:whip crown rift eyes:glow mouth:fang aura");
		L("magmaroth", "golem", 0x3a1a1a, 0x8a3a1a, 0xffb02e, 0xffe14a, "magma crown horns:curl cracks eyes:glow aura");
		L("cindermawjr", "tall", 0x6a3a2a, 0xd88a4a, 0xffb02e, 0xffe14a, "magma horns:small mouth:big eyes:glow");
		L("lavamender", "round", 0xff6a3a, 0xffd0a8, 0xffffff, 0x2a1010, "cross magma mouth:smile eyes:bright");

		// act 5: Starfall Spire
		L("sunblade", "human", 0xffd23a, 0xf6d2ae, 0xf0f0f0, 0x3a2a10, "helmet armor eyes:fierce mouth:frown");
		L("sunbow", "human", 0xffd23a, 0xf6d2ae, 0x3a6ab0, 0x3a2a10, "hat:hood eyes:fierce mouth:none bow");
		L("sunseer", "human", 0xf8f0d8, 0xf6d2ae, 0xffd23a, 0x3a2a10, "hat:wizard halo eyes:sleepy mouth:smile staff");
		L("serpentsage", "serpent", 0x5ab0a8, 0xe0f8e8, 0xffd23a, 0xffd23a, "hood mask:tribal eyes:glow mouth:fang");
		L("starprowler", "quad", 0x2a2a5a, 0x6a6ab0, 0xffe14a, 0xffe14a, "ears:cat tail:thin stars eyes:glow mouth:fang");
		L("spearcolossus", "golem", 0xe8d8b0, 0xfff0d0, 0xffd23a, 0x4af0ff, "helmet armor eyes:glow");
		L("thundercolossus", "golem", 0x8a9ab0, 0xd0d8e8, 0xffe14a, 0xffe14a, "lightning eyes:glow cracks");
		L("chimera", "quad", 0xd8a84a, 0xfff0c8, 0xb48cff, 0x7a2a8a, "mane horns:curl tail:spade wings:bat orbs eyes:fierce mouth:fang aura");
		L("bullwark", "tall", 0x8a3a2a, 0xd8a88a, 0xf5ecd8, 0x2a1010, "horns:bull armor ring eyes:fierce mouth:snout angry");
		L("quetzal", "serpent", 0x3ab0c8, 0xf0ffd0, 0xffd23a, 0xffe14a, "wings:feather tuft crown lightning eyes:fierce mouth:fang aura");
		L("quetzaltail", "serpent", 0x3ab0c8, 0xf0ffd0, 0xffd23a, 0x1a2a3a, "tailonly lightning");
		L("lunarisr", "quad", 0xc82a3a, 0xffb0b8, 0xffe8e8, 0xffe8e8, "ears:wolf tail:fluff moon horns:back eyes:glow mouth:fang aura");
		L("crimsonprowler", "quad", 0xa82a3a, 0xffa0a8, 0x2a0a1a, 0xffe14a, "ears:cat tail:thin eyes:fierce mouth:fang");
		L("lunarisb", "quad", 0x3a6ad8, 0xc8e0ff, 0xf0f8ff, 0xf0f8ff, "ears:wolf tail:fluff moon icicles eyes:glow mouth:fang aura");
		L("lunarise", "quad", 0x2a2a3a, 0x6a6a8a, 0xffd23a, 0xffd23a, "ears:wolf tail:fluff moon eyes:glow mouth:fang aura");
		L("eclipseshade", "wisp", 0x2a2a3a, 0x5a5a7a, 0xffd23a, 0xffd23a, "eyes:glow glow ears:wolf");
		L("solaris", "quad", 0xffb02e, 0xfff0a8, 0xff6a2a, 0xfff8e0, "mane:sun crown halo tail:flame eyes:glow mouth:fang aura sparkle");
	}

	/** The look for an id, with a gentle fallback so unknown ids still get a creature. */
	public static Look look(String id)
	{
		Look l = LOOKS.get(id);
		if (l != null) return l;
		int h = id == null ? 0 : id.hashCode();
		float hue = ((h >>> 8) & 0xff) / 255f;
		Color c = Color.getHSBColor(hue, .45f, .95f);
		String[] bodies = {"round", "tall", "quad", "bird", "blob"};
		return new Look(bodies[Math.abs(h) % bodies.length], c.getRGB() & 0xffffff, 0xfff8f0, Color.getHSBColor(hue + .5f, .6f, .9f).getRGB() & 0xffffff, 0x2a1a3a, "mouth:smile blush");
	}

	public static boolean has(String id) { return LOOKS.containsKey(id); }

	/** Every creature id with hand-made art (used to export sprites for the web version). */
	public static java.util.Set<String> ids() { return new java.util.TreeSet<>(LOOKS.keySet()); }

	public static synchronized BufferedImage get(String id) { return get(id, false); }

	/** Base resolution of the cached master sprites (the drawing space is 128 units). */
	static final int MASTER = 256;
	private static final Map<String, BufferedImage> SIZED = new HashMap<>();
	private static boolean blinkNow;
	private static double faceX;

	/** A cached master sprite. Baby sprites are the cute hatchling versions of legendaries. */
	public static synchronized BufferedImage get(String id, boolean baby) { return master(id, baby, false); }

	private static BufferedImage master(String id, boolean baby, boolean blink)
	{
		String key = id + (baby ? "#baby" : "") + (blink ? "#blink" : "");
		BufferedImage b = CACHE.get(key);
		if (b == null)
		{
			b = render(look(id), MASTER, baby, blink);
			CACHE.put(key, b);
		}
		return b;
	}

	/** A sprite pre-scaled to px pixels with good filtering; blink gives the eyes-closed frame. */
	public static synchronized BufferedImage frame(String id, boolean baby, boolean blink, int px)
	{
		px = Math.max(8, Math.min(MASTER, px));
		String key = id + "|" + baby + "|" + blink + "|" + px;
		BufferedImage b = SIZED.get(key);
		if (b == null)
		{
			b = scaleDown(master(id, baby, blink), px);
			SIZED.put(key, b);
		}
		return b;
	}

	/** The sprite's silhouette filled with one colour (for hit flashes and heal glows). */
	public static synchronized BufferedImage tinted(String id, boolean baby, int px, int rgb)
	{
		px = Math.max(8, Math.min(MASTER, px));
		String key = id + "|" + baby + "|tint" + Integer.toHexString(rgb) + "|" + px;
		BufferedImage b = SIZED.get(key);
		if (b == null)
		{
			BufferedImage src = frame(id, baby, false, px);
			b = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
			for (int y = 0; y < src.getHeight(); y++)
				for (int x = 0; x < src.getWidth(); x++)
					b.setRGB(x, y, (src.getRGB(x, y) & 0xff000000) | (rgb & 0xffffff));
			SIZED.put(key, b);
		}
		return b;
	}

	/** True for creatures that hover instead of standing (they bob instead of breathing). */
	public static boolean hovers(String id)
	{
		Look l = look(id);
		return "wisp".equals(l.body) || "bird".equals(l.body) || l.has("glow") && !"golem".equals(l.body);
	}

	/** Downscale in halving steps so thin lines stay smooth instead of shimmering. */
	public static BufferedImage scaleDown(BufferedImage src, int px)
	{
		BufferedImage cur = src;
		int w = src.getWidth(), h = src.getHeight();
		int tw = px, th = Math.max(1, (int) Math.round(px * h / (double) w));
		while (w / 2 >= tw && h / 2 >= th)
		{
			w /= 2; h /= 2;
			cur = resize(cur, w, h);
		}
		if (w != tw || h != th) cur = resize(cur, tw, th);
		return cur;
	}

	private static BufferedImage resize(BufferedImage src, int w, int h)
	{
		BufferedImage b = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB_PRE);
		Graphics2D g = b.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
		g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
		g.drawImage(src, 0, 0, w, h, null);
		g.dispose();
		return b;
	}

	/** The app icon: Emberfang's face. */
	public static BufferedImage icon(int size)
	{
		BufferedImage b = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = b.createGraphics();
		aa(g);
		g.setPaint(new GradientPaint(0, 0, new Color(0x4a3a7a), 0, size, new Color(0x1f1840)));
		g.fill(new RoundRectangle2D.Double(0, 0, size, size, size * .3, size * .3));
		g.drawImage(get("hero_W"), (int) (-size * .06), (int) (-size * .02), (int) (size * 1.12), (int) (size * 1.12), null);
		g.dispose();
		return b;
	}

	// ============================================================== rendering

	private static void aa(Graphics2D g)
	{
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
		g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
	}

	static Color mix(Color a, Color b, double t)
	{
		return new Color((int) (a.getRed() + (b.getRed() - a.getRed()) * t), (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
			(int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t), (int) (a.getAlpha() + (b.getAlpha() - a.getAlpha()) * t));
	}

	static Color light(Color c, double t) { return mix(c, Color.WHITE, t); }
	static Color dark(Color c, double t) { return mix(c, Color.BLACK, t); }
	static Color alpha(Color c, int a) { return new Color(c.getRed(), c.getGreen(), c.getBlue(), a); }

	/** Shift a colour's hue toward a target hue (hue-shifted shading reads as painted, not airbrushed). */
	private static Color hueShift(Color c, float target, float amt, float sat, float bri)
	{
		float[] h = Color.RGBtoHSB(c.getRed(), c.getGreen(), c.getBlue(), null);
		float d = target - h[0];
		if (d > .5f) d -= 1f;
		if (d < -.5f) d += 1f;
		float hue = h[0] + d * amt * Math.min(1f, h[1] * 2.5f);
		float s2 = Math.max(0f, Math.min(1f, h[1] * sat + (sat > 1 ? .04f : 0f)));
		float b2 = Math.max(0f, Math.min(1f, h[2] * bri));
		Color o = Color.getHSBColor((hue + 1f) % 1f, s2, b2);
		return new Color(o.getRed(), o.getGreen(), o.getBlue(), c.getAlpha());
	}

	/** Core shadow: cooler, deeper and a little more saturated. */
	static Color shade(Color c) { return hueShift(c, .72f, .16f, 1.12f, .78f); }

	/** Light side: warmer and paler. */
	static Color tint(Color c) { return mix(hueShift(c, .13f, .1f, .85f, 1.12f), Color.WHITE, .22); }

	/** Inner line art: a deep, hue-shifted version of the fill instead of black. */
	private static Color line(Color c) { Color d = hueShift(c, .75f, .25f, 1.25f, .42f); return mix(d, new Color(0x1a1028), .35); }

	private static double shadeOff(Shape s)
	{
		java.awt.geom.Rectangle2D r = s.getBounds2D();
		return Math.max(1.8, Math.min(8, Math.min(r.getWidth(), r.getHeight()) * .14));
	}

	/** The crescent of a shape that faces away from the light (light comes from the upper left). */
	private static Area shadowArea(Shape s)
	{
		double o = shadeOff(s);
		Area a = new Area(s);
		a.subtract(new Area(AffineTransform.getTranslateInstance(-o * .55, -o).createTransformedShape(s)));
		return a;
	}

	private static Area rimArea(Shape s)
	{
		double o = shadeOff(s) * .38;
		Area a = new Area(s);
		a.subtract(new Area(AffineTransform.getTranslateInstance(o * .7, o).createTransformedShape(s)));
		return a;
	}

	/** A cel-shaded, line-art shape: flat base, hard core shadow, thin warm rim light. */
	private static void part(Graphics2D g, Shape s, Color c)
	{
		g.setPaint(null);
		g.setColor(c);
		g.fill(s);
		g.setColor(alpha(shade(c), c.getAlpha()));
		g.fill(shadowArea(s));
		g.setColor(alpha(tint(c), Math.min(c.getAlpha(), 150)));
		g.fill(rimArea(s));
		g.setColor(line(c));
		g.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g.draw(s);
	}

	/** A marking (belly, mask, patch) laid onto a parent shape and shaded with it. */
	private static void patch(Graphics2D g, Shape parent, Shape s, Color c)
	{
		Area a = new Area(s);
		a.intersect(new Area(parent));
		g.setColor(c);
		g.fill(a);
		Area sh = shadowArea(parent);
		sh.intersect(a);
		g.setColor(alpha(shade(c), c.getAlpha()));
		g.fill(sh);
	}

	private static void flat(Graphics2D g, Shape s, Color c)
	{
		g.setColor(c);
		g.fill(s);
	}

	private static Ellipse2D E(double cx, double cy, double w, double h) { return new Ellipse2D.Double(cx - w / 2, cy - h / 2, w, h); }

	private static Path2D poly(double... xy)
	{
		Path2D p = new Path2D.Double();
		p.moveTo(xy[0], xy[1]);
		for (int i = 2; i < xy.length; i += 2) p.lineTo(xy[i], xy[i + 1]);
		p.closePath();
		return p;
	}

	private static Shape rot(Shape s, double deg, double cx, double cy) { return AffineTransform.getRotateInstance(Math.toRadians(deg), cx, cy).createTransformedShape(s); }

	private static Shape mirror(Shape s) { AffineTransform t = new AffineTransform(-1, 0, 0, 1, 128, 0); return t.createTransformedShape(s); }

	private static void both(Graphics2D g, Shape s, Color c) { part(g, s, c); part(g, mirror(s), c); }

	/** Where the face sits after the body is drawn. */
	private static final class Face { double x, y, s; Face(double x, double y, double s) { this.x = x; this.y = y; this.s = s; } }

	public static BufferedImage render(Look l, int size, boolean baby) { return render(l, size, baby, false); }

	public static BufferedImage render(Look l, int size, boolean baby, boolean blink)
	{
		double k = size / 128.0;
		// 1. the creature itself, line art and shading
		BufferedImage body = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = body.createGraphics();
		aa(g);
		g.scale(k, k);
		fit(g);
		if (baby) babyScale(g);
		blinkNow = blink;
		Face f;
		switch (l.body)
		{
			case "tall": f = tall(g, l); break;
			case "quad": f = quad(g, l); break;
			case "bird": f = bird(g, l); break;
			case "human": f = human(g, l); break;
			case "golem": f = golem(g, l); break;
			case "wisp": f = wisp(g, l); break;
			case "bug": f = bug(g, l, false); break;
			case "spider": f = bug(g, l, true); break;
			case "serpent": f = serpent(g, l); break;
			case "drake": f = drake(g, l); break;
			case "blob": f = blob(g, l); break;
			default: f = round(g, l);
		}
		if (f != null) face(g, l, f, baby);
		topExtras(g, l, f, baby);
		blinkNow = false;
		g.dispose();
		// 2. one clean silhouette line around everything, like an inked sticker
		Color ink = mix(line(l.main), new Color(0x140c22), .55);
		body = outline(body, (float) (2.3 * k), ink);
		// 3. compose over ground shadow and glows
		BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
		g = img.createGraphics();
		aa(g);
		g.scale(k, k);
		fit(g);
		if (baby) babyScale(g);
		if (l.has("aura") && !baby)
		{
			g.setPaint(new RadialGradientPaint(64, 66, 62, new float[]{0f, .55f, 1f}, new Color[]{alpha(l.accent, 110), alpha(l.accent, 45), alpha(l.accent, 0)}));
			g.fill(E(64, 66, 124, 124));
		}
		if (l.has("glow"))
		{
			g.setPaint(new RadialGradientPaint(64, 66, 54, new float[]{0f, 1f}, new Color[]{alpha(light(l.main, .4), 120), alpha(l.main, 0)}));
			g.fill(E(64, 66, 108, 108));
		}
		boolean hover = "wisp".equals(l.body) || "bird".equals(l.body);
		g.setPaint(new RadialGradientPaint(64, 118, 40, new float[]{0f, .7f, 1f}, new Color[]{new Color(20, 10, 40, hover ? 60 : 90), new Color(20, 10, 40, hover ? 25 : 40), new Color(20, 10, 40, 0)}));
		g.fill(new AffineTransform(1, 0, 0, .2, 0, 118 * .8).createTransformedShape(E(64, 118, 84, 84)));
		g.setPaint(null);
		g.setTransform(new AffineTransform());
		g.drawImage(body, 0, 0, null);
		g.dispose();
		return img;
	}

	/** Leave a margin so flames, ears and the ink line are never cut off at the edges. */
	private static void fit(Graphics2D g)
	{
		g.translate(64, 122);
		g.scale(.9, .9);
		g.translate(-64, -122);
	}

	private static void babyScale(Graphics2D g)
	{
		g.translate(64, 74);
		g.scale(.84, .84);
		g.translate(-64, -74);
	}

	/** Dilate the alpha mask by r pixels (antialiased) and put it behind the art in the ink colour. */
	private static BufferedImage outline(BufferedImage src, float r, Color ink)
	{
		int w = src.getWidth(), h = src.getHeight();
		int[] px = src.getRGB(0, 0, w, h, null, 0, w);
		int[] al = new int[w * h];
		for (int i = 0; i < px.length; i++) al[i] = px[i] >>> 24;
		int R = (int) Math.ceil(r + 1);
		java.util.List<int[]> offs = new java.util.ArrayList<>();
		for (int dy = -R; dy <= R; dy++)
			for (int dx = -R; dx <= R; dx++)
			{
				double wgt = Math.max(0, Math.min(1, r + .5 - Math.sqrt(dx * dx + dy * dy)));
				if (wgt > 0) offs.add(new int[]{dx, dy, (int) (wgt * 256)});
			}
		int[] out = new int[w * h];
		int ir = ink.getRGB() & 0xffffff;
		for (int y = 0; y < h; y++)
			for (int x = 0; x < w; x++)
			{
				int i = y * w + x;
				if (al[i] == 255) { out[i] = px[i]; continue; }
				int m = 0;
				for (int[] o : offs)
				{
					int xx = x + o[0], yy = y + o[1];
					if (xx < 0 || yy < 0 || xx >= w || yy >= h) continue;
					int v = al[yy * w + xx] * o[2] >> 8;
					if (v > m) { m = v; if (m >= 255) break; }
				}
				// source over ink
				int sa = al[i];
				if (m == 0) { out[i] = px[i]; continue; }
				float fa = sa / 255f, fb = m / 255f * (1 - fa), oa = fa + fb;
				int sr = px[i] >> 16 & 255, sg = px[i] >> 8 & 255, sb = px[i] & 255;
				int kr = ir >> 16 & 255, kg = ir >> 8 & 255, kb = ir & 255;
				int rr = (int) ((sr * fa + kr * fb) / oa), gg = (int) ((sg * fa + kg * fb) / oa), bb = (int) ((sb * fa + kb * fb) / oa);
				out[i] = ((int) (oa * 255) << 24) | (rr << 16) | (gg << 8) | bb;
			}
		BufferedImage b = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
		b.setRGB(0, 0, w, h, out, 0, w);
		return b;
	}

	// ---------------------------------------------------------------- small details

	private static boolean furry(Look l)
	{
		String e = l.get("ears", "");
		return e.matches("cat|fox|wolf|bear|round|bunny") || l.has("fluffy") || l.has("mane") || l.kv.containsKey("mane");
	}

	/** Fur tufts poking out from the lower sides of a head (drawn before the head). */
	private static void cheeks(Graphics2D g, Look l, double cx, double cy, double w, double h)
	{
		for (int sd = -1; sd <= 1; sd += 2)
		{
			double bx = cx + sd * w * .44, by = cy + h * .1;
			part(g, poly(bx - sd * 8, by - 7, bx + sd * 8, by - 1, bx + sd * 1, by + 3, bx + sd * 7, by + 9, bx - sd * 2, by + 10, bx + sd * 2, by + 15, bx - sd * 10, by + 13), l.main);
		}
	}

	/** Toe lines on a foot whose bottom is at y. */
	private static void toes(Graphics2D g, Look l, Color c, double x, double y, double w)
	{
		g.setColor(alpha(line(c), 200));
		g.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		for (int i = -1; i <= 1; i += 2) g.draw(new java.awt.geom.Line2D.Double(x + i * w * .17, y - 1, x + i * w * .15, y - 4.5));
	}

	/** Soft contact shadow where the head sits on the body. */
	private static void headShadow(Graphics2D g, Look l, Shape body, double cx, double cy, double w, double h)
	{
		Area a = new Area(E(cx, cy, w, h));
		a.intersect(new Area(body));
		g.setColor(alpha(shade(shade(l.main)), 120));
		g.fill(a);
	}

	/** A zig-zag fluff at the top of a chest patch. */
	private static void chestTuft(Graphics2D g, Look l, Shape parent, double cx, double y, double w)
	{
		Path2D p = poly(cx - w / 2, y + 7, cx - w * .3, y, cx - w * .16, y + 5, cx, y - 3, cx + w * .16, y + 5, cx + w * .3, y, cx + w / 2, y + 7, cx + w / 2 - 3, y + 13, cx - w / 2 + 3, y + 13);
		patch(g, parent, p, l.belly);
	}

	// ---------------------------------------------------------------- body plans

	private static void backBits(Graphics2D g, Look l, double cx, double cy, double w)
	{
		String wings = l.get("wings", null);
		if (wings != null) wings(g, l, wings, cx, cy, w);
		String tail = l.get("tail", null);
		if (tail != null) tail(g, l, tail, cx + w * .42, cy + 12);
	}

	private static Face round(Graphics2D g, Look l)
	{
		backBits(g, l, 64, 70, 80);
		earsAndHorns(g, l, 64, 40, 74);
		part(g, E(44, 108, 22, 14), l.main);
		part(g, E(84, 108, 22, 14), l.main);
		toes(g, l, l.main, 44, 115, 22);
		toes(g, l, l.main, 84, 115, 22);
		if (furry(l)) cheeks(g, l, 64, 66, 82, 60);
		Shape body = E(64, 74, 86, 76);
		part(g, body, l.main);
		patch(g, body, E(64, 90, 52, 40), l.belly);
		bodyMarks(g, l, body, 64, 74, 86, 76);
		if (l.has("claws")) { both(g, poly(30, 92, 22, 100, 34, 100), l.accent); }
		return new Face(64, 66, 1);
	}

	private static Face blob(Graphics2D g, Look l)
	{
		Path2D p = new Path2D.Double();
		p.moveTo(20, 108);
		p.curveTo(14, 60, 40, 30, 64, 30);
		p.curveTo(88, 30, 114, 60, 108, 108);
		p.curveTo(96, 116, 80, 108, 72, 114);
		p.curveTo(62, 118, 50, 108, 40, 114);
		p.curveTo(30, 118, 24, 112, 20, 108);
		p.closePath();
		part(g, p, l.main);
		patch(g, p, E(64, 98, 70, 34), alpha(light(l.main, .25), 200));
		flat(g, rot(E(44, 52, 20, 11), -30, 44, 52), alpha(Color.WHITE, 170));
		flat(g, E(36, 64, 6, 6), alpha(Color.WHITE, 150));
		bodyMarks(g, l, p, 64, 72, 88, 80);
		return new Face(64, 70, 1);
	}

	private static Face tall(Graphics2D g, Look l)
	{
		backBits(g, l, 64, 84, 60);
		part(g, E(50, 112, 20, 12), dark(l.main, .1));
		part(g, E(78, 112, 20, 12), dark(l.main, .1));
		toes(g, l, dark(l.main, .1), 50, 118, 20);
		toes(g, l, dark(l.main, .1), 78, 118, 20);
		Shape body = E(64, 90, 62, 50);
		part(g, body, l.main);
		patch(g, body, E(64, 96, 36, 32), l.belly);
		if (furry(l)) chestTuft(g, l, body, 64, 80, 30);
		headShadow(g, l, body, 64, 74, 54, 18);
		if (l.has("armor")) armorPlate(g, l, 64, 92, 44, 28);
		both(g, E(34, 88, 16, 26), l.main);
		if (l.has("claws")) both(g, poly(28, 100, 24, 108, 32, 106, 34, 110, 38, 102), l.belly);
		if (l.has("staff")) staff(g, l, 100, 60);
		if (l.has("bow")) bow(g, l, 100, 78);
		earsAndHorns(g, l, 64, 24, 68);
		if (furry(l)) cheeks(g, l, 64, 50, 70, 58);
		Shape head = E(64, 50, 70, 58);
		part(g, head, l.main);
		bodyMarks(g, l, head, 64, 50, 70, 58);
		if (l.has("skull")) flat(g, E(64, 56, 50, 34), alpha(l.belly, 200));
		if (l.has("ribs")) ribs(g, l, 64, 90);
		return new Face(64, 52, .95);
	}

	private static Face quad(Graphics2D g, Look l)
	{
		backBits(g, l, 74, 80, 70);
		Color leg = dark(l.main, .08);
		for (double x : new double[]{50, 92}) part(g, new RoundRectangle2D.Double(x - 7, 92, 14, 24, 10, 10), leg);
		for (double x : new double[]{50, 92}) toes(g, l, leg, x, 116, 14);
		Shape body = E(76, 86, 74, 44);
		part(g, body, l.main);
		patch(g, body, E(76, 98, 50, 20), l.belly);
		bodyMarks(g, l, body, 76, 86, 74, 44);
		for (double x : new double[]{60, 100}) { part(g, new RoundRectangle2D.Double(x - 7, 96, 14, 22, 10, 10), l.main); toes(g, l, l.main, x, 118, 14); }
		headShadow(g, l, body, 56, 78, 40, 34);
		if (l.has("shell")) { part(g, new Arc2D.Double(46, 58, 62, 50, 0, 180, Arc2D.CHORD), l.accent); }
		if (l.has("armor")) armorPlate(g, l, 78, 80, 40, 18);
		if (l.has("spikes")) for (int i = 0; i < 4; i++) part(g, poly(62 + i * 11, 66, 67 + i * 11, 52, 72 + i * 11, 66), l.accent);
		if (l.has("ribs")) ribs(g, l, 80, 86);
		String mane = l.get("mane", l.has("mane") ? "fluff" : null);
		if (mane != null) mane(g, l, mane, 46, 54);
		if (l.has("scarf") || l.kv.containsKey("scarf")) scarf(g, l, 46, 74);
		earsAndHorns(g, l, 44, 30, 64);
		if (furry(l) && mane == null) cheeks(g, l, 44, 54, 64, 56);
		Shape head = E(44, 54, 64, 56);
		part(g, head, l.main);
		patch(g, head, E(44, 70, 38, 22), l.belly);
		bodyMarks(g, l, head, 44, 54, 64, 56, true);
		if (l.has("skull")) flat(g, E(44, 56, 46, 32), alpha(l.belly, 200));
		return new Face(44, 54, .92);
	}

	private static Face bird(Graphics2D g, Look l)
	{
		String w = l.get("wings", "feather");
		wings(g, l, w, 64, 70, 70);
		part(g, poly(52, 104, 48, 116, 56, 112, 58, 104), l.accent);
		part(g, poly(76, 104, 80, 116, 72, 112, 70, 104), l.accent);
		earsAndHorns(g, l, 64, 38, 70);
		Shape body = E(64, 70, 76, 74);
		part(g, body, l.main);
		patch(g, body, E(64, 86, 46, 38), l.belly);
		g.setColor(alpha(shade(l.belly), 170));
		g.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		for (int row = 0; row < 3; row++)
			for (int i = -1; i <= 1; i++)
				if (row < 2 || i == 0) g.draw(new Arc2D.Double(64 + i * 10 - 5 + (row % 2) * 5, 80 + row * 7, 10, 6, 200, 140, Arc2D.OPEN));
		bodyMarks(g, l, body, 64, 70, 76, 74);
		if (l.has("claws")) both(g, poly(44, 108, 40, 116, 48, 114), Color.DARK_GRAY);
		return new Face(64, 62, .95);
	}

	private static Face human(Graphics2D g, Look l)
	{
		Color outfit = l.accent, skin = l.belly, hair = l.main;
		if (l.has("cape")) part(g, poly(36, 76, 92, 76, 104, 116, 24, 116), dark(outfit, .25));
		part(g, new RoundRectangle2D.Double(48, 104, 12, 14, 6, 6), dark(outfit, .4));
		part(g, new RoundRectangle2D.Double(68, 104, 12, 14, 6, 6), dark(outfit, .4));
		Shape torso = poly(44, 112, 84, 112, 80, 78, 48, 78);
		part(g, torso, outfit);
		if (l.has("armor")) armorPlate(g, l, 64, 94, 32, 22);
		both(g, new RoundRectangle2D.Double(36, 80, 12, 26, 10, 10), outfit);
		both(g, E(42, 106, 11, 11), skin);
		if (l.has("staff")) staff(g, l, 98, 62);
		if (l.has("bow")) bow(g, l, 98, 80);
		String hat = l.get("hat", null);
		if ("hood".equals(hat)) part(g, E(64, 46, 80, 72), dark(outfit, .1));
		Shape head = E(64, 46, 64, 58);
		part(g, head, skin);
		hair(g, l, hair);
		if (hat != null && !"hood".equals(hat)) hat(g, l, hat);
		if ("hood".equals(hat)) { Area a = new Area(E(64, 46, 80, 72)); a.subtract(new Area(E(64, 52, 56, 52))); part(g, a, dark(outfit, .1)); }
		if (l.has("helmet")) helmet(g, l);
		return new Face(64, 52, .9);
	}

	private static Face golem(Graphics2D g, Look l)
	{
		backBits(g, l, 64, 70, 80);
		both(g, new RoundRectangle2D.Double(16, 60, 22, 40, 12, 12), dark(l.main, .05));
		part(g, new RoundRectangle2D.Double(40, 98, 18, 18, 6, 6), dark(l.main, .15));
		part(g, new RoundRectangle2D.Double(70, 98, 18, 18, 6, 6), dark(l.main, .15));
		earsAndHorns(g, l, 64, 28, 70);
		Shape body = new RoundRectangle2D.Double(26, 34, 76, 72, 30, 30);
		part(g, body, l.main);
		patch(g, body, new RoundRectangle2D.Double(40, 70, 48, 28, 16, 16), alpha(l.belly, 220));
		for (double[] c : new double[][]{{38, 48, 9, 6}, {86, 60, 7, 5}, {44, 92, 6, 4}, {90, 92, 8, 5}})
			patch(g, body, E(c[0], c[1], c[2], c[3]), alpha(shade(l.main), 200));
		if (l.has("armor")) armorPlate(g, l, 64, 82, 46, 26);
		bodyMarks(g, l, body, 64, 70, 76, 72);
		if (l.has("bolts")) for (int[] p : new int[][]{{34, 44}, {94, 44}, {34, 96}, {94, 96}}) part(g, E(p[0], p[1], 6, 6), l.belly);
		if (l.has("helmet")) helmet(g, l);
		return new Face(64, 56, .9);
	}

	private static Face wisp(Graphics2D g, Look l)
	{
		earsAndHorns(g, l, 64, 32, 66);
		Path2D p = new Path2D.Double();
		p.moveTo(28, 62);
		p.curveTo(28, 30, 100, 30, 100, 62);
		p.curveTo(100, 84, 96, 96, 104, 110);
		p.curveTo(92, 108, 88, 102, 82, 112);
		p.curveTo(74, 104, 70, 104, 64, 114);
		p.curveTo(58, 104, 52, 104, 46, 112);
		p.curveTo(40, 102, 34, 108, 24, 110);
		p.curveTo(32, 96, 28, 84, 28, 62);
		p.closePath();
		part(g, p, l.main);
		patch(g, p, E(64, 96, 70, 40), alpha(light(l.main, .3), 160));
		flat(g, rot(E(46, 46, 18, 9), -35, 46, 46), alpha(Color.WHITE, 150));
		if (l.has("hood")) { Area a = new Area(E(64, 56, 84, 70)); a.subtract(new Area(E(64, 62, 56, 46))); a.intersect(new Area(p)); part(g, a, dark(l.main, .3)); }
		if (l.has("helmet")) helmet(g, l);
		if (l.has("armor")) armorPlate(g, l, 64, 90, 40, 18);
		if (l.has("bow")) bow(g, l, 100, 78);
		bodyMarks(g, l, p, 64, 70, 72, 76);
		return new Face(64, 62, .95);
	}

	private static Face bug(Graphics2D g, Look l, boolean spider)
	{
		int legs = spider ? 8 : Integer.parseInt(l.get("legs", "6"));
		g.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		for (int i = 0; i < legs / 2; i++)
		{
			double y = 70 + i * (spider ? 9 : 12);
			for (int s = -1; s <= 1; s += 2)
			{
				GeneralPath leg = new GeneralPath();
				leg.moveTo(64 + s * 24, y);
				leg.quadTo(64 + s * 50, y - 16, 64 + s * 54, y + 26);
				g.setColor(line(l.main));
				g.setStroke(new BasicStroke(6.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
				g.draw(leg);
				g.setColor(dark(l.main, .2));
				g.setStroke(new BasicStroke(3.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
				g.draw(leg);
			}
		}
		if (l.has("stinger"))
		{
			Path2D t = new Path2D.Double();
			t.moveTo(84, 96); t.curveTo(118, 96, 122, 40, 100, 30); t.lineTo(94, 40); t.curveTo(108, 52, 104, 84, 80, 86); t.closePath();
			part(g, t, l.main);
			part(g, poly(98, 26, 108, 34, 92, 40), l.accent);
		}
		if (l.has("pincers")) both(g, rot(new Arc2D.Double(4, 38, 34, 30, 40, 280, Arc2D.PIE), -20, 21, 53), l.main);
		earsAndHorns(g, l, 64, 40, 70);
		Shape body = spider ? E(64, 76, 82, 72) : E(64, 76, 84, 66);
		part(g, body, l.main);
		if (l.has("shell"))
		{
			part(g, E(64, 72, 76, 52), l.main);
			g.setColor(line(l.main));
			g.setStroke(new BasicStroke(2.4f));
			g.drawLine(64, 48, 64, 98);
		}
		flat(g, E(64, 92, 44, 22), alpha(l.belly, 200));
		if (spider) { both(g, poly(48, 92, 44, 102, 52, 98), Color.WHITE); }
		return new Face(64, 70, 1);
	}

	private static Face serpent(Graphics2D g, Look l)
	{
		if (l.has("wings")) wings(g, l, l.get("wings", "feather"), 64, 62, 70);
		part(g, E(64, 106, 96, 26), dark(l.main, .12));
		part(g, E(64, 92, 78, 26), l.main);
		flat(g, E(64, 96, 46, 10), alpha(l.belly, 200));
		if (l.has("tailonly"))
		{
			Path2D t = new Path2D.Double();
			t.moveTo(46, 90); t.curveTo(40, 50, 80, 50, 70, 20); t.curveTo(94, 40, 72, 70, 82, 90); t.closePath();
			part(g, t, l.main);
			part(g, poly(64, 16, 78, 10, 74, 26), l.accent);
			lightning(g, l, 88, 30);
			return null;
		}
		int heads = Integer.parseInt(l.get("heads", "1"));
		if (heads == 3)
		{
			for (int i : new int[]{0, 2, 1})
			{
				double hx = 30 + i * 34, hy = i == 1 ? 40 : 54;
				part(g, new RoundRectangle2D.Double(hx - 11, hy, 22, 50, 20, 20), l.main);
				earsAndHorns(g, l, hx, hy - 18, 34);
				part(g, E(hx, hy, 40, 34), l.main);
				face(g, l, new Face(hx, hy, .55), false);
			}
			return null;
		}
		part(g, new RoundRectangle2D.Double(50, 52, 28, 46, 24, 24), l.main);
		flat(g, new RoundRectangle2D.Double(57, 60, 14, 34, 12, 12), alpha(l.belly, 200));
		if (l.has("hood")) part(g, E(64, 46, 92, 64), l.accent);
		earsAndHorns(g, l, 64, 22, 60);
		part(g, E(64, 44, 62, 50), l.main);
		if (l.has("slime")) for (int i = 0; i < 3; i++) flat(g, E(44 + i * 20, 70 + (i % 2) * 6, 6, 10), alpha(l.belly, 200));
		return new Face(64, 46, .9);
	}

	private static Face drake(Graphics2D g, Look l)
	{
		String w = l.get("wings", "dragon");
		wings(g, l, w, 64, 64, 80);
		tail(g, l, l.get("tail", "spade"), 94, 96);
		part(g, E(46, 110, 22, 14), dark(l.main, .1));
		part(g, E(82, 110, 22, 14), dark(l.main, .1));
		Shape body = E(64, 88, 64, 50);
		part(g, body, l.main);
		Path2D belly = new Path2D.Double();
		belly.moveTo(52, 70); belly.curveTo(48, 100, 80, 100, 76, 70); belly.closePath();
		flat(g, E(64, 92, 36, 34), alpha(l.belly, 230));
		g.setColor(alpha(dark(l.belly, .3), 140));
		g.setStroke(new BasicStroke(1.5f));
		for (int i = 0; i < 3; i++) g.drawLine(52, 84 + i * 7, 76, 84 + i * 7);
		earsAndHorns(g, l, 64, 30, 66);
		Shape head = E(64, 48, 68, 54);
		part(g, head, l.main);
		flat(g, E(64, 62, 40, 18), alpha(l.belly, 220));
		return new Face(64, 48, .95);
	}

	// ---------------------------------------------------------------- features

	private static void wings(Graphics2D g, Look l, String kind, double cx, double cy, double w)
	{
		Color c = "angel".equals(kind) ? new Color(0xfffdf6) : "fairy".equals(kind) ? alpha(light(l.accent, .3), 200) : "aurora".equals(kind) ? alpha(l.accent, 220) : "moth".equals(kind) ? l.accent : dark(l.main, .1);
		double x = cx - w / 2;
		Shape s;
		switch (kind)
		{
			case "bat":
			case "dragon":
			{
				Path2D p = new Path2D.Double();
				p.moveTo(x + 14, cy - 4);
				p.curveTo(x - 6, cy - 40, x - 28, cy - 30, x - 26, cy - 6);
				p.curveTo(x - 18, cy - 10, x - 14, cy - 4, x - 12, cy + 4);
				p.curveTo(x - 6, cy - 2, x - 2, cy, x, cy + 12);
				p.curveTo(x + 4, cy + 6, x + 10, cy + 6, x + 14, cy + 10);
				p.closePath();
				s = p;
				break;
			}
			case "moth":
			case "fairy":
			{
				Area a = new Area(rot(E(x - 4, cy - 14, 40, 52), -35, x - 4, cy - 14));
				a.add(new Area(rot(E(x, cy + 16, 26, 32), 30, x, cy + 16)));
				s = a;
				break;
			}
			default:
			{
				Path2D p = new Path2D.Double();
				p.moveTo(x + 14, cy - 10);
				p.curveTo(x - 10, cy - 30, x - 30, cy - 20, x - 30, cy - 4);
				p.lineTo(x - 18, cy - 2);
				p.lineTo(x - 26, cy + 10);
				p.lineTo(x - 12, cy + 8);
				p.lineTo(x - 16, cy + 20);
				p.curveTo(x, cy + 20, x + 10, cy + 10, x + 14, cy + 8);
				p.closePath();
				s = p;
			}
		}
		both(g, s, c);
		g.setColor(alpha(line(c), 150));
		g.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		double[][] ribs = null;
		if ("bat".equals(kind) || "dragon".equals(kind)) ribs = new double[][]{{x + 12, cy - 4, x - 25, cy - 8}, {x + 12, cy - 2, x - 12, cy + 3}, {x + 12, cy, x, cy + 11}};
		else if (!"moth".equals(kind) && !"fairy".equals(kind)) ribs = new double[][]{{x + 6, cy - 2, x - 19, cy - 3}, {x + 6, cy + 2, x - 13, cy + 8}};
		if (ribs != null)
			for (double[] r : ribs)
			{
				Shape ln = new java.awt.geom.Line2D.Double(r[0], r[1], r[2], r[3]);
				g.draw(ln);
				g.draw(mirror(ln));
			}
		if ("fairy".equals(kind))
		{
			g.setColor(alpha(Color.WHITE, 170));
			for (int sd = 0; sd < 2; sd++)
			{
				Shape v = new Arc2D.Double(x - 22, cy - 34, 30, 40, 200, 70, Arc2D.OPEN);
				g.draw(sd == 0 ? v : mirror(v));
			}
		}
		if ("moth".equals(kind)) { both(g, E(x - 6, cy - 18, 12, 12), l.belly); both(g, E(x - 6, cy - 18, 5, 5), l.eye); }
		if ("aurora".equals(kind))
		{
			g.setColor(alpha(l.belly, 160));
			g.setStroke(new BasicStroke(2f));
			for (int i = 0; i < 3; i++) { g.drawLine((int) x - 20 + i * 8, (int) cy - 18 + i * 6, (int) x + 8, (int) cy + 4); g.drawLine(128 - ((int) x - 20 + i * 8), (int) cy - 18 + i * 6, 128 - ((int) x + 8), (int) cy + 4); }
		}
	}

	private static void tail(Graphics2D g, Look l, String kind, double x, double y)
	{
		switch (kind)
		{
			case "fluff":
			{
				Shape t = rot(E(x + 12, y - 12, 26, 44), 40, x + 12, y - 12);
				part(g, t, l.main);
				flat(g, rot(E(x + 22, y - 28, 14, 16), 40, x + 22, y - 28), l.belly);
				break;
			}
			case "flame":
			{
				part(g, rot(E(x + 8, y - 6, 16, 30), 50, x + 8, y - 6), l.main);
				flame(g, l, x + 22, y - 22, .8);
				break;
			}
			case "devil":
			case "whip":
			case "thin":
			case "bone":
			{
				Path2D p = new Path2D.Double();
				p.moveTo(x - 4, y);
				p.curveTo(x + 22, y + 4, x + 26, y - 18, x + 18, y - 30);
				g.setColor(line(l.main));
				g.setStroke(new BasicStroke(8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
				g.draw(p);
				g.setColor("bone".equals(kind) ? l.main : dark(l.main, .05));
				g.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
				g.draw(p);
				if ("devil".equals(kind)) part(g, poly(x + 18, y - 42, x + 26, y - 26, x + 10, y - 28), l.accent);
				break;
			}
			default:
			{
				Path2D p = new Path2D.Double();
				p.moveTo(x - 6, y - 4);
				p.curveTo(x + 18, y, x + 24, y - 10, x + 24, y - 24);
				p.lineTo(x + 6, y + 8);
				p.closePath();
				part(g, p, l.main);
				part(g, poly(x + 24, y - 34, x + 32, y - 20, x + 16, y - 20), l.accent);
			}
		}
	}

	private static void earsAndHorns(Graphics2D g, Look l, double cx, double top, double w)
	{
		String ears = l.get("ears", null);
		double ex = cx - w * .32;
		if (ears != null)
		{
			Shape e, inner;
			switch (ears)
			{
				case "cat": case "fox": case "wolf":
				{
					double h = "fox".equals(ears) ? 30 : "wolf".equals(ears) ? 26 : 22;
					e = poly(ex - 12, top + 18, ex - 4, top - h + 12, ex + 14, top + 12);
					inner = poly(ex - 6, top + 14, ex - 3, top - h + 22, ex + 8, top + 12);
					break;
				}
				case "bunny":
					e = rot(E(ex, top - 6, 14, 40), -12, ex, top - 6);
					inner = rot(E(ex, top - 4, 7, 28), -12, ex, top - 4);
					break;
				case "pig":
					e = poly(ex - 6, top + 10, ex - 14, top - 10, ex + 12, top + 4);
					inner = null;
					break;
				case "bat":
					e = poly(ex - 14, top + 16, ex - 14, top - 14, ex + 12, top + 10);
					inner = poly(ex - 10, top + 12, ex - 10, top - 6, ex + 6, top + 10);
					break;
				default:
					e = E(ex - 2, top + 6, 22, 20);
					inner = E(ex - 2, top + 7, 11, 10);
			}
			symmetric(g, e, l.main, cx);
			if (inner != null) { flat(g, inner, alpha(l.belly, 220)); flat(g, mirrorAround(inner, cx), alpha(l.belly, 220)); }
		}
		String horns = l.get("horns", null);
		if (horns != null) horns(g, l, horns, cx, top, w);
	}

	private static Shape mirrorAround(Shape s, double cx) { return new AffineTransform(-1, 0, 0, 1, cx * 2, 0).createTransformedShape(s); }

	private static void horns(Graphics2D g, Look l, String kind, double cx, double top, double w)
	{
		Color hc = "ice".equals(kind) ? new Color(0xd8f4ff) : "antlers".equals(kind) ? new Color(0xc8a070) : light(l.accent, .2);
		if (l.has("crystal")) hc = new Color(0xb8e8ff);
		double hx = cx - w * .22;
		switch (kind)
		{
			case "uni":
				part(g, poly(cx - 6, top + 8, cx, top - 22, cx + 6, top + 8), hc);
				break;
			case "rhino":
				break; // drawn on the muzzle by face(), after the head
			case "antlers":
			{
				Path2D p = new Path2D.Double();
				p.moveTo(hx + 4, top + 10); p.lineTo(hx - 6, top - 16); p.lineTo(hx - 16, top - 22); p.lineTo(hx - 8, top - 10);
				p.lineTo(hx - 20, top - 6); p.lineTo(hx - 4, top - 4); p.lineTo(hx + 10, top + 12); p.closePath();
				symmetric(g, p, hc, cx);
				break;
			}
			case "curl":
			{
				Path2D p = new Path2D.Double();
				p.moveTo(hx + 4, top + 10); p.curveTo(hx - 16, top + 6, hx - 18, top - 18, hx - 4, top - 18);
				p.curveTo(hx - 12, top - 10, hx - 6, top, hx + 12, top + 6); p.closePath();
				symmetric(g, p, hc, cx);
				break;
			}
			case "back":
				symmetric(g, poly(hx + 4, top + 10, hx - 14, top - 14, hx + 12, top + 4), hc, cx);
				break;
			case "bull":
			{
				Path2D p = new Path2D.Double();
				p.moveTo(hx + 6, top + 12); p.curveTo(hx - 20, top + 12, hx - 24, top - 4, hx - 14, top - 14);
				p.curveTo(hx - 14, top - 2, hx - 6, top + 2, hx + 10, top + 4); p.closePath();
				symmetric(g, p, hc, cx);
				break;
			}
			case "ice":
				symmetric(g, poly(hx, top + 10, hx - 6, top - 16, hx + 8, top + 6), hc, cx);
				break;
			default: // small / two
				symmetric(g, poly(hx - 2, top + 10, hx - 4, top - 8, hx + 8, top + 8), hc, cx);
		}
	}

	private static void symmetric(Graphics2D g, Shape s, Color c, double cx) { part(g, s, c); part(g, mirrorAround(s, cx), c); }

	private static void face(Graphics2D g, Look l, Face f, boolean baby)
	{
		double s = f.s * (baby ? 1.15 : 1);
		String eyes = l.get("eyes", "bright");
		double ex = 15 * s, ey = f.y - 2;
		faceX = f.x;
		if (baby) eyes = "glow".equals(eyes) || "hollow".equals(eyes) ? "bright" : eyes.equals("fierce") ? "bright" : eyes;
		if (blinkNow && eyes.matches("glow|hollow|small|spiral"))
		{
			for (int i = -1; i <= 1; i += 2) closedEye(g, l, f.x + i * ex, ey, 14 * s);
			eyes = "none";
		}
		switch (eyes)
		{
			case "one":
				eye(g, l, f.x, ey, 26 * s, 26 * s, false);
				break;
			case "three":
				eye(g, l, f.x - ex, ey + 2, 14 * s, 16 * s, false);
				eye(g, l, f.x + ex, ey + 2, 14 * s, 16 * s, false);
				eye(g, l, f.x, ey - 10 * s, 14 * s, 16 * s, false);
				break;
			case "many":
				for (int i = -1; i <= 1; i += 2) { eye(g, l, f.x + i * 12 * s, ey, 14 * s, 16 * s, false); eye(g, l, f.x + i * 22 * s, ey - 9 * s, 7 * s, 8 * s, false); eye(g, l, f.x + i * 5 * s, ey - 11 * s, 6 * s, 7 * s, false); }
				break;
			case "glow":
				for (int i = -1; i <= 1; i += 2)
				{
					double x = f.x + i * ex;
					g.setPaint(new RadialGradientPaint((float) x, (float) ey, (float) (14 * s), new float[]{0f, 1f}, new Color[]{alpha(l.eye, 200), alpha(l.eye, 0)}));
					g.fill(E(x, ey, 28 * s, 28 * s));
					g.setPaint(null);
					flat(g, rot(E(x, ey, 14 * s, 9 * s), i * 12, x, ey), l.eye);
					flat(g, E(x, ey, 7 * s, 4 * s), Color.WHITE);
				}
				break;
			case "hollow":
				for (int i = -1; i <= 1; i += 2) flat(g, E(f.x + i * ex, ey, 13 * s, 17 * s), dark(l.eye, .4));
				break;
			case "sleepy":
				for (int i = -1; i <= 1; i += 2) closedEye(g, l, f.x + i * ex, ey, 14 * s);
				break;
			case "small":
				for (int i = -1; i <= 1; i += 2) { flat(g, E(f.x + i * ex * .8, ey, 7 * s, 8 * s), dark(l.eye, .3)); flat(g, E(f.x + i * ex * .8 - 1, ey - 2, 2.5 * s, 2.5 * s), Color.WHITE); }
				break;
			case "spiral":
				g.setColor(l.eye);
				g.setStroke(new BasicStroke(2f));
				for (int i = -1; i <= 1; i += 2) for (int r = 3; r <= 12; r += 4) g.draw(E(f.x + i * ex, ey, r * s, r * s));
				break;
			case "none": break;
			default:
				for (int i = -1; i <= 1; i += 2) eye(g, l, f.x + i * ex, ey, 15 * s, 19 * s, "fierce".equals(eyes) ? i : 0);
		}
		boolean nose = !l.has("beak") && !l.kv.containsKey("snout") && !"snout".equals(l.get("mouth", "")) && l.body.matches("quad|round|tall|drake")
			&& (furry(l) || "drake".equals(l.body) || l.kv.containsKey("ears")) && !l.has("skull");
		if ("rhino".equals(l.get("horns", "")))
		{
			double k = baby ? .6 : 1, by = ey + 9 * s;
			Path2D h = new Path2D.Double();
			h.moveTo(f.x - 6 * s, by);
			h.quadTo(f.x - 5 * s, by - 12 * s * k, f.x + 3 * s, by - 22 * s * k);
			h.quadTo(f.x + 2 * s, by - 10 * s * k, f.x + 6 * s, by);
			h.quadTo(f.x, by + 2 * s, f.x - 6 * s, by);
			h.closePath();
			Color hc = new Color(0xeadcc0);
			part(g, h, hc);
			g.setColor(alpha(line(hc), 150));
			g.setStroke(new BasicStroke((float) (.9 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
			for (int i = 1; i <= 2; i++) g.draw(new Arc2D.Double(f.x - 5 * s + i * s, by - i * 6 * s * k - 2 * s, 9 * s - i * 2 * s, 4 * s, 200, 140, Arc2D.OPEN));
			nose = false;
			// nostrils under the horn
			for (int i = -1; i <= 1; i += 2) flat(g, E(f.x + i * 3.5 * s, by + 3 * s, 2.2 * s, 1.6 * s), line(l.main));
		}
		if (nose)
		{
			double ny = ey + 9 * s;
			Path2D n = new Path2D.Double();
			n.moveTo(f.x - 3 * s, ny - 1.2 * s);
			n.quadTo(f.x, ny - 2.4 * s, f.x + 3 * s, ny - 1.2 * s);
			n.quadTo(f.x + 1.2 * s, ny + 2 * s, f.x, ny + 2.2 * s);
			n.quadTo(f.x - 1.2 * s, ny + 2 * s, f.x - 3 * s, ny - 1.2 * s);
			n.closePath();
			flat(g, n, line(l.main));
			flat(g, E(f.x - .9 * s, ny - .9 * s, 1.6 * s, 1 * s), alpha(Color.WHITE, 170));
		}
		if (l.has("monocle")) { g.setColor(new Color(0xffd23a)); g.setStroke(new BasicStroke(2f)); g.draw(E(f.x + ex, ey, 20 * s, 20 * s)); }
		if (l.has("angry") && !baby)
		{
			g.setColor(dark(l.main, .6));
			g.setStroke(new BasicStroke((float) (3.2 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
			for (int i = -1; i <= 1; i += 2) g.drawLine((int) (f.x + i * ex * 1.5), (int) (ey - 13 * s), (int) (f.x + i * ex * .4), (int) (ey - 7 * s));
		}
		if (l.has("blush") || baby)
		{
			for (int i = -1; i <= 1; i += 2)
			{
				double bx = f.x + i * 24 * s, by = ey + 12 * s;
				g.setPaint(new RadialGradientPaint((float) bx, (float) by, (float) (7 * s), new float[]{0f, 1f}, new Color[]{new Color(255, 105, 140, 120), new Color(255, 105, 140, 0)}));
				g.fill(E(bx, by, 15 * s, 9 * s));
				g.setPaint(null);
				g.setColor(new Color(225, 70, 110, 150));
				g.setStroke(new BasicStroke((float) (.9 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
				for (int k = -1; k <= 1; k++) g.draw(new java.awt.geom.Line2D.Double(bx + k * 2.6 * s + 1.2 * s, by - 1.6 * s, bx + k * 2.6 * s - 1.2 * s, by + 1.6 * s));
			}
		}
		if (l.has("whiskers"))
		{
			g.setColor(alpha(line(l.main), 160));
			g.setStroke(new BasicStroke(1.4f));
			for (int i = -1; i <= 1; i += 2) for (int k = -1; k <= 1; k++) g.drawLine((int) (f.x + i * 28 * s), (int) (ey + 14 * s), (int) (f.x + i * 42 * s), (int) (ey + 12 * s + k * 5));
		}
		mouth(g, l, f.x, ey + 15 * s, s, baby);
		if ("snout".equals(l.get("mouth", "")))
		{
			part(g, E(f.x, ey + 15 * s, 22 * s, 14 * s), light(new Color(0xf0a0a0), baby ? .2 : 0));
			for (int i = -1; i <= 1; i += 2) flat(g, E(f.x + i * 4.5 * s, ey + 15 * s, 4 * s, 6 * s), new Color(0x6a2a2a));
		}
		if (l.has("tusks"))
		{
			double k = baby ? .6 : 1;
			for (int i = -1; i <= 1; i += 2)
			{
				double tx = f.x + i * 15 * s, ty = ey + 26 * s;
				part(g, poly(tx - 4 * s, ty, tx + 4 * s, ty, tx + i * 5 * s, ty - 16 * s * k), new Color(0xfffaf0));
			}
		}
		String mask = l.get("mask", null);
		if (mask != null) mask(g, l, mask, f.x, ey, s);
		if (l.has("beak")) part(g, poly(f.x - 6 * s, ey + 9 * s, f.x + 6 * s, ey + 9 * s, f.x, ey + 18 * s), new Color(0xffa82e));
		String snout = l.get("snout", null);
		if (snout != null) { part(g, E(f.x, ey + 14 * s, 18 * s, 12 * s), new Color(0xffb0b0)); }
	}

	private static void eye(Graphics2D g, Look l, double x, double y, double w, double h, boolean unused) { eye(g, l, x, y, w, h, 0); }

	private static final Color LASH = new Color(0x24142e);

	/** A closed, gently curved eye (blinks and sleepy creatures). */
	private static void closedEye(Graphics2D g, Look l, double x, double y, double w)
	{
		g.setColor(LASH);
		g.setStroke(new BasicStroke((float) Math.max(1.6, w * .16), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g.draw(new Arc2D.Double(x - w / 2, y - w * .32, w, w * .62, 195, 150, Arc2D.OPEN));
		int o = x < faceX ? -1 : 1;
		double px = x + o * w * .48, py = y + w * .02;
		g.setStroke(new BasicStroke((float) Math.max(1.1, w * .1), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g.draw(new java.awt.geom.Line2D.Double(px, py, px + o * w * .18, py - w * .14));
	}

	/** A big anime eye: shaded white, two-tone iris, reflections and a thick upper lash with a flick. */
	private static void eye(Graphics2D g, Look l, double x, double y, double w, double h, int side)
	{
		if (blinkNow) { closedEye(g, l, x, y + h * .12, w * 1.05); return; }
		Shape white = E(x, y, w, h);
		flat(g, white, new Color(0xfdfcff));
		Area lid = new Area(white);
		lid.subtract(new Area(E(x, y + h * .2, w * 1.2, h)));
		flat(g, lid, new Color(0xcfc8e6));
		Area iris = new Area(E(x, y + h * .07, w * .8, h * .84));
		iris.intersect(new Area(white));
		g.setPaint(new GradientPaint(0, (float) (y - h / 2), dark(l.eye, .5), 0, (float) (y + h / 2), light(l.eye, .2)));
		g.fill(iris);
		g.setPaint(null);
		Area low = new Area(E(x, y + h * .36, w * .62, h * .34));
		low.intersect(iris);
		flat(g, low, alpha(light(l.eye, .55), 190));
		flat(g, E(x, y + h * .1, w * .36, h * .42), dark(l.eye, .82));
		g.setColor(alpha(dark(l.eye, .65), 230));
		g.setStroke(new BasicStroke((float) Math.max(.8, w * .06)));
		g.draw(iris);
		flat(g, rot(E(x - w * .15, y - h * .13, w * .36, h * .27), -20, x - w * .15, y - h * .13), Color.WHITE);
		flat(g, E(x + w * .19, y + h * .23, w * .14, h * .11), alpha(Color.WHITE, 230));
		flat(g, E(x - w * .2, y + h * .2, w * .07, h * .06), alpha(Color.WHITE, 160));
		g.setColor(alpha(LASH, 110));
		g.setStroke(new BasicStroke((float) Math.max(.7, w * .05)));
		g.draw(new Arc2D.Double(x - w / 2, y - h / 2, w, h, 215, 110, Arc2D.OPEN));
		// upper lash
		g.setColor(LASH);
		g.setStroke(new BasicStroke((float) Math.max(1.4, w * .17), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g.draw(new Arc2D.Double(x - w / 2, y - h / 2, w, h, 18, 144, Arc2D.OPEN));
		int o = x < faceX ? -1 : 1;
		double ang = Math.toRadians(o > 0 ? 18 : 162);
		double px = x + Math.cos(ang) * w / 2, py = y - Math.sin(ang) * h / 2;
		flat(g, poly(px - o * w * .08, py - h * .1, px + o * w * .3, py - h * .2, px + o * w * .02, py + h * .14), LASH);
		if (side != 0)
		{
			Path2D brow = new Path2D.Double();
			double t = y - h / 2 - 2;
			brow.moveTo(x - w * .7, t - (side < 0 ? 6 : -2));
			brow.lineTo(x + w * .7, t - (side < 0 ? -2 : 6));
			brow.lineTo(x + w * .7, t - 10);
			brow.lineTo(x - w * .7, t - 10);
			brow.closePath();
			Area a = new Area(E(x, y, w + 2, h + 2));
			a.intersect(new Area(AffineTransform.getTranslateInstance(0, h * .32).createTransformedShape(brow)));
			flat(g, a, line(l.main));
		}
	}

	private static void mouth(Graphics2D g, Look l, double x, double y, double s, boolean baby)
	{
		String m = l.get("mouth", "smile");
		if (baby && ("big".equals(m) || "teeth".equals(m) || "frown".equals(m) || "zig".equals(m))) m = "smile";
		g.setColor(new Color(0x3a1a1a));
		g.setStroke(new BasicStroke((float) (2.2 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		switch (m)
		{
			case "none": break;
			case "cat":
				g.draw(new Arc2D.Double(x - 7 * s, y - 4 * s, 7 * s, 7 * s, 180, 180, Arc2D.OPEN));
				g.draw(new Arc2D.Double(x, y - 4 * s, 7 * s, 7 * s, 180, 180, Arc2D.OPEN));
				break;
			case "fang":
				g.draw(new Arc2D.Double(x - 8 * s, y - 6 * s, 16 * s, 10 * s, 200, 140, Arc2D.OPEN));
				for (int i = -1; i <= 1; i += 2)
				{
					Shape fang = poly(x + i * 2 * s, y + 1.5 * s, x + i * 5 * s, y + 1.5 * s, x + i * 3.5 * s, y + 6.5 * s);
					flat(g, fang, Color.WHITE);
					g.setColor(new Color(0x3a1a1a));
					g.setStroke(new BasicStroke((float) (.8 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
					g.draw(fang);
				}
				g.setStroke(new BasicStroke((float) (2.2 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
				break;
			case "big":
			{
				Shape o = new Arc2D.Double(x - 14 * s, y - 8 * s, 28 * s, 20 * s, 180, 180, Arc2D.CHORD);
				flat(g, o, new Color(0x5a1a1a));
				for (int i = -2; i <= 2; i++) flat(g, poly(x + i * 5 * s - 2.5 * s, y + 2 * s, x + i * 5 * s + 2.5 * s, y + 2 * s, x + i * 5 * s, y + 7 * s), Color.WHITE);
				g.setColor(new Color(0x2a0a0a));
				g.draw(o);
				break;
			}
			case "teeth":
				flat(g, new RoundRectangle2D.Double(x - 9 * s, y - 2 * s, 18 * s, 7 * s, 3, 3), new Color(0xf6f0e0));
				g.draw(new RoundRectangle2D.Double(x - 9 * s, y - 2 * s, 18 * s, 7 * s, 3, 3));
				for (int i = -1; i <= 1; i++) g.drawLine((int) (x + i * 4.5 * s), (int) (y - 2 * s), (int) (x + i * 4.5 * s), (int) (y + 5 * s));
				break;
			case "o":
				flat(g, E(x, y + 2 * s, 7 * s, 8 * s), new Color(0x5a1a1a));
				break;
			case "frown":
				g.draw(new Arc2D.Double(x - 6 * s, y, 12 * s, 8 * s, 20, 140, Arc2D.OPEN));
				break;
			case "zig":
				g.drawPolyline(new int[]{(int) (x - 9 * s), (int) (x - 4 * s), (int) x, (int) (x + 4 * s), (int) (x + 9 * s)}, new int[]{(int) y, (int) (y + 4 * s), (int) y, (int) (y + 4 * s), (int) y}, 5);
				break;
			case "tongue":
				flat(g, new Arc2D.Double(x - 12 * s, y - 6 * s, 24 * s, 16 * s, 180, 180, Arc2D.CHORD), new Color(0x5a1a1a));
				part(g, new RoundRectangle2D.Double(x - 4 * s, y, 8 * s, 18 * s, 8, 8), new Color(0xff6a8a));
				break;
			case "buck":
				g.draw(new Arc2D.Double(x - 6 * s, y - 5 * s, 12 * s, 8 * s, 200, 140, Arc2D.OPEN));
				flat(g, new RoundRectangle2D.Double(x - 3 * s, y + 1 * s, 6 * s, 6 * s, 2, 2), Color.WHITE);
				break;
			case "grin":
			case "smirk":
				g.draw(new Arc2D.Double(x - 8 * s, y - 6 * s, 16 * s, 10 * s, "smirk".equals(m) ? 220 : 200, "smirk".equals(m) ? 100 : 140, Arc2D.OPEN));
				break;
			case "snout":
				break;
			default:
				g.draw(new Arc2D.Double(x - 6 * s, y - 5 * s, 12 * s, 8 * s, 200, 140, Arc2D.OPEN));
		}
	}

	private static void mask(Graphics2D g, Look l, String kind, double x, double y, double s)
	{
		switch (kind)
		{
			case "bandana":
				part(g, new Arc2D.Double(x - 30 * s, y + 2 * s, 60 * s, 34 * s, 180, 180, Arc2D.CHORD), l.accent);
				break;
			case "eyes":
				part(g, new RoundRectangle2D.Double(x - 30 * s, y - 8 * s, 60 * s, 14 * s, 10, 10), new Color(0x1a1a2a));
				for (int i = -1; i <= 1; i += 2) flat(g, E(x + i * 14 * s, y - 1, 9 * s, 6 * s), Color.WHITE);
				break;
			default: // tribal paint
				g.setColor(alpha(l.accent, 220));
				g.setStroke(new BasicStroke((float) (3 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
				for (int i = -1; i <= 1; i += 2) { g.drawLine((int) (x + i * 22 * s), (int) (y + 8 * s), (int) (x + i * 30 * s), (int) (y + 14 * s)); g.drawLine((int) (x + i * 22 * s), (int) (y + 13 * s), (int) (x + i * 28 * s), (int) (y + 19 * s)); }
		}
	}

	private static void hair(Graphics2D g, Look l, Color c)
	{
		String h = l.get("hair", "messy");
		Path2D p = new Path2D.Double();
		switch (h)
		{
			case "spiky":
				p.moveTo(32, 46); p.lineTo(30, 26); p.lineTo(42, 30); p.lineTo(46, 14); p.lineTo(56, 24); p.lineTo(64, 10); p.lineTo(72, 24);
				p.lineTo(82, 14); p.lineTo(86, 30); p.lineTo(98, 26); p.lineTo(96, 46); p.curveTo(90, 32, 38, 32, 32, 46);
				break;
			case "pony":
				part(g, rot(E(98, 46, 16, 38), -20, 98, 46), c);
				p.moveTo(32, 48); p.curveTo(30, 14, 98, 14, 96, 48); p.curveTo(84, 30, 64, 36, 56, 30); p.curveTo(48, 38, 38, 36, 32, 48);
				break;
			case "slick":
				p.moveTo(32, 46); p.curveTo(28, 14, 100, 10, 96, 46); p.curveTo(80, 26, 50, 30, 32, 46);
				break;
			case "leaf":
				for (int i = 0; i < 5; i++) part(g, rot(E(40 + i * 12, 20, 12, 26), -30 + i * 15, 40 + i * 12, 20), new Color(0x5aa83a));
				p.moveTo(34, 44); p.curveTo(32, 20, 96, 20, 94, 44); p.curveTo(80, 32, 48, 32, 34, 44);
				break;
			default:
				p.moveTo(32, 48); p.curveTo(26, 18, 50, 12, 64, 16); p.curveTo(80, 10, 104, 20, 96, 48);
				p.lineTo(90, 36); p.lineTo(84, 42); p.lineTo(76, 32); p.lineTo(66, 40); p.lineTo(56, 32); p.lineTo(46, 42); p.lineTo(40, 34); p.closePath();
		}
		p.closePath();
		part(g, p, c);
	}

	private static void hat(Graphics2D g, Look l, String kind)
	{
		switch (kind)
		{
			case "cap":
				part(g, new Arc2D.Double(32, 14, 64, 44, 0, 180, Arc2D.CHORD), l.accent);
				part(g, new RoundRectangle2D.Double(56, 32, 46, 8, 6, 6), dark(l.accent, .15));
				break;
			case "top":
				part(g, new RoundRectangle2D.Double(30, 24, 68, 8, 6, 6), new Color(0x2a2a3a));
				part(g, new RoundRectangle2D.Double(42, -2, 44, 28, 6, 6), new Color(0x2a2a3a));
				flat(g, new java.awt.Rectangle(42, 18, 44, 5), l.accent);
				break;
			case "wizard":
				part(g, poly(30, 34, 98, 34, 72, -6, 60, 4), l.main);
				part(g, new RoundRectangle2D.Double(26, 28, 76, 10, 8, 8), dark(l.main, .1));
				flat(g, E(68, 14, 6, 6), l.accent);
				break;
			default: break;
		}
	}

	private static void helmet(Graphics2D g, Look l)
	{
		Area a = new Area(new Arc2D.Double(28, 12, 72, 64, 0, 180, Arc2D.CHORD));
		a.add(new Area(new RoundRectangle2D.Double(28, 40, 10, 22, 6, 6)));
		a.add(new Area(new RoundRectangle2D.Double(90, 40, 10, 22, 6, 6)));
		part(g, a, new Color(0xb8c0cc));
		part(g, poly(60, 14, 64, 0, 68, 14), l.accent);
	}

	private static void staff(Graphics2D g, Look l, double x, double y)
	{
		g.setColor(new Color(0x5a3a1a));
		g.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g.drawLine((int) x, (int) y, (int) x - 4, (int) y + 54);
		g.setPaint(new RadialGradientPaint((float) x, (float) y - 6, 14, new float[]{0f, 1f}, new Color[]{alpha(l.accent, 220), alpha(l.accent, 0)}));
		g.fill(E(x, y - 6, 28, 28));
		g.setPaint(null);
		part(g, E(x, y - 6, 12, 12), light(l.accent, .2));
	}

	private static void bow(Graphics2D g, Look l, double x, double y)
	{
		g.setColor(new Color(0x7a4a1a));
		g.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g.draw(new Arc2D.Double(x - 12, y - 24, 22, 48, -80, 160, Arc2D.OPEN));
		g.setColor(new Color(0xe8e0d0));
		g.setStroke(new BasicStroke(1.2f));
		g.drawLine((int) x + 2, (int) y - 23, (int) x + 2, (int) y + 23);
	}

	private static void armorPlate(Graphics2D g, Look l, double cx, double cy, double w, double h)
	{
		Path2D p = new Path2D.Double();
		double t = cy - h / 2, b = cy + h / 2;
		p.moveTo(cx - w / 2, t + 3);
		p.quadTo(cx, t - 3, cx + w / 2, t + 3);
		p.lineTo(cx + w / 2 - 2, cy + h * .1);
		p.quadTo(cx + w * .38, b, cx, b + 2);
		p.quadTo(cx - w * .38, b, cx - w / 2 + 2, cy + h * .1);
		p.closePath();
		Color metal = new Color(0x9ea8bc);
		part(g, p, metal);
		// trim along the neckline in the creature's accent colour
		Area trim = new Area(p);
		trim.subtract(new Area(AffineTransform.getTranslateInstance(0, 4).createTransformedShape(p)));
		g.setColor(l.accent);
		g.fill(trim);
		// centre ridge, sheen and rivets
		g.setColor(alpha(line(metal), 170));
		g.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g.draw(new java.awt.geom.Line2D.Double(cx, t + 4, cx, b - 1));
		Area sheen = new Area(rot(new java.awt.geom.Rectangle2D.Double(cx - w * .3, t - 4, 4, h + 8), 22, cx - w * .2, cy));
		sheen.intersect(new Area(p));
		g.setColor(alpha(Color.WHITE, 140));
		g.fill(sheen);
		for (int i = -1; i <= 1; i += 2) { flat(g, E(cx + i * w * .36, t + 6, 3.2, 3.2), line(metal)); flat(g, E(cx + i * w * .36 - .5, t + 5.5, 1.2, 1.2), Color.WHITE); }
	}

	private static void ribs(Graphics2D g, Look l, double cx, double cy)
	{
		g.setColor(alpha(dark(l.main, .45), 200));
		g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		for (int i = 0; i < 3; i++) g.draw(new Arc2D.Double(cx - 14, cy - 10 + i * 7, 28, 10, 200, 140, Arc2D.OPEN));
	}

	private static void mane(Graphics2D g, Look l, String kind, double cx, double cy)
	{
		Color c = "sun".equals(kind) ? l.accent : dark(l.main, .2);
		Area a = new Area();
		for (int i = 0; i < 12; i++)
		{
			double ang = Math.toRadians(i * 30);
			a.add(new Area(E(cx + Math.cos(ang) * 30, cy + Math.sin(ang) * 28, 26, 26)));
		}
		part(g, a, c);
		if ("sun".equals(kind))
		{
			for (int i = 0; i < 12; i++)
			{
				double ang = Math.toRadians(i * 30 + 15);
				part(g, rot(poly(cx - 5, cy - 40, cx + 5, cy - 40, cx, cy - 54), Math.toDegrees(ang) - 90 + 90, cx, cy), light(l.accent, .3));
			}
		}
	}

	private static void scarf(Graphics2D g, Look l, double cx, double cy)
	{
		Color c = new Color(Integer.parseInt(l.get("scarf", "2f6fd6"), 16));
		part(g, new RoundRectangle2D.Double(cx - 26, cy - 6, 52, 13, 10, 10), c);
		part(g, rot(new RoundRectangle2D.Double(cx + 12, cy, 12, 26, 6, 6), -25, cx + 18, cy), dark(c, .1));
	}

	private static void flame(Graphics2D g, Look l, double x, double y, double s)
	{
		Path2D p = new Path2D.Double();
		p.moveTo(x, y + 14 * s);
		p.curveTo(x - 14 * s, y + 10 * s, x - 10 * s, y - 8 * s, x - 2 * s, y - 20 * s);
		p.curveTo(x - 2 * s, y - 8 * s, x + 6 * s, y - 10 * s, x + 4 * s, y - 24 * s);
		p.curveTo(x + 18 * s, y - 8 * s, x + 14 * s, y + 10 * s, x, y + 14 * s);
		p.closePath();
		g.setPaint(new GradientPaint(0, (float) (y - 24 * s), new Color(0xfff27a), 0, (float) (y + 14 * s), new Color(0xff5a1a)));
		g.fill(p);
		g.setPaint(null);
		g.setColor(new Color(0xc8321a));
		g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g.draw(p);
	}

	private static void lightning(Graphics2D g, Look l, double x, double y)
	{
		part(g, poly(x, y, x + 10, y, x + 4, y + 10, x + 12, y + 10, x - 4, y + 28, x + 1, y + 14, x - 6, y + 14), new Color(0xffe14a));
	}

	/** Marks on the body: spots, stripes, cracks, magma, moss, stars. */
	private static void bodyMarks(Graphics2D g, Look l, Shape body, double cx, double cy, double w, double h) { bodyMarks(g, l, body, cx, cy, w, h, false); }

	/** onHead skips cracks, magma veins and rifts, which read as glasses or scars across a face. */
	private static void bodyMarks(Graphics2D g, Look l, Shape body, double cx, double cy, double w, double h, boolean onHead)
	{
		java.awt.Shape oldClip = g.getClip();
		g.clip(body);
		String spots = l.get("spots", null);
		if (spots != null)
		{
			Color c = new Color(Integer.parseInt(spots, 16));
			double[][] pts = {{-.3, -.25, .18}, {.28, -.1, .14}, {-.1, .2, .12}, {.32, .3, .16}, {-.35, .25, .1}};
			for (double[] p : pts) flat(g, E(cx + p[0] * w, cy + p[1] * h, p[2] * w, p[2] * w * .8), alpha(c, 200));
		}
		if (l.has("stripe")) { g.setColor(alpha(dark(l.main, .4), 180)); g.setStroke(new BasicStroke(5f)); for (int i = -1; i <= 1; i++) g.drawLine((int) (cx + i * w * .22), (int) (cy - h / 2), (int) (cx + i * w * .18), (int) (cy - h * .1)); }
		if ((l.has("cracks") || l.has("magma")) && !onHead)
		{
			Color c = l.has("magma") ? new Color(0xffb02e) : dark(l.main, .4);
			g.setColor(c);
			g.setStroke(new BasicStroke(l.has("magma") ? 3f : 2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
			g.drawPolyline(new int[]{(int) (cx - w * .4), (int) (cx - w * .25), (int) (cx - w * .3), (int) (cx - w * .12)}, new int[]{(int) (cy + h * .1), (int) (cy + h * .2), (int) (cy + h * .32), (int) (cy + h * .42)}, 4);
			g.drawPolyline(new int[]{(int) (cx + w * .42), (int) (cx + w * .28), (int) (cx + w * .32), (int) (cx + w * .18)}, new int[]{(int) (cy - h * .2), (int) (cy - h * .05), (int) (cy + h * .08), (int) (cy + h * .2)}, 4);
		}
		if (l.has("moss") || l.has("bark")) { for (int i = 0; i < 5; i++) flat(g, E(cx - w * .4 + i * w * .2, cy - h * .48, w * .24, h * .2), alpha(l.has("bark") ? dark(l.main, .3) : l.accent, 230)); }
		if (l.has("stars")) for (int i = 0; i < 6; i++) flat(g, E(cx - w * .4 + (i * 37 % 80) / 100.0 * w, cy - h * .3 + (i * 23 % 60) / 100.0 * h, 4, 4), new Color(0xfff8c8));
		if (l.has("glitch")) for (int i = 0; i < 5; i++) flat(g, new java.awt.Rectangle((int) (cx - w / 2 + i * 13 % 60), (int) (cy - h / 2 + i * 17), 18, 4), i % 2 == 0 ? l.belly : l.accent);
		if (l.has("dirt")) for (int i = 0; i < 4; i++) flat(g, E(cx - w * .3 + i * w * .2, cy + h * .35, 8, 5), alpha(dark(l.main, .4), 160));
		if (l.has("rift")) { g.setColor(l.accent); g.setStroke(new BasicStroke(2.5f)); g.drawPolyline(new int[]{(int) (cx - 6), (int) (cx + 4), (int) (cx - 4), (int) (cx + 6)}, new int[]{(int) (cy + h * .15), (int) (cy + h * .25), (int) (cy + h * .32), (int) (cy + h * .42)}, 4); }
		if (l.has("fluffy")) { flat(g, E(cx, cy + h * .3, w * .7, h * .3), alpha(Color.WHITE, 60)); }
		g.setClip(oldClip);
		if (l.has("drop")) part(g, poly(cx - 6, cy - h / 2 + 4, cx, cy - h / 2 - 12, cx + 6, cy - h / 2 + 4), light(l.main, .4));
	}

	/** Things that sit on top of the head or around the creature. */
	private static void topExtras(Graphics2D g, Look l, Face f, boolean baby)
	{
		double cx = f != null ? f.x : 64, top = f != null ? f.y - 32 * f.s : 30;
		if (l.has("flame")) flame(g, l, cx, top - 2, .9);
		if (l.has("leaf") || l.has("sprout"))
		{
			g.setColor(new Color(0x3a7a2a));
			g.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
			g.drawLine((int) cx, (int) top + 6, (int) cx, (int) top - 6);
			part(g, rot(E(cx - 8, top - 10, 18, 9), -25, cx - 8, top - 10), new Color(0x6ad04a));
			if (l.has("sprout")) part(g, rot(E(cx + 8, top - 12, 16, 8), 25, cx + 8, top - 12), new Color(0x6ad04a));
		}
		if (l.has("tuft")) for (int i = -1; i <= 1; i++) part(g, rot(E(cx + i * 6, top - 2, 6, 18), i * 25, cx + i * 6, top + 6), l.accent);
		if (l.has("flower")) { for (int i = 0; i < 5; i++) { double a = Math.toRadians(i * 72); flat(g, E(cx + 18 + Math.cos(a) * 6, top + 4 + Math.sin(a) * 6, 9, 9), l.accent); } flat(g, E(cx + 18, top + 4, 6, 6), new Color(0xffe14a)); }
		if (l.has("leafhair")) for (int i = 0; i < 6; i++) part(g, rot(E(cx - 30 + i * 12, top + 4, 14, 26), -40 + i * 16, cx - 30 + i * 12, top + 4), i % 2 == 0 ? l.main : light(l.main, .2));
		String cap = l.get("cap", null);
		if ("mushroom".equals(cap))
		{
			part(g, new Arc2D.Double(cx - 46, top - 18, 92, 64, 0, 180, Arc2D.CHORD), l.accent);
			for (int i = -1; i <= 1; i++) flat(g, E(cx + i * 22, top - 2 + Math.abs(i) * 6, 14, 10), l.belly);
		}
		if (l.has("halo"))
		{
			g.setColor(new Color(0xffe14a));
			g.setStroke(new BasicStroke(3.5f));
			g.draw(E(cx, top - 12, 40, 10));
		}
		if (l.has("crown") && !baby)
		{
			part(g, poly(cx - 16, top + 2, cx - 18, top - 16, cx - 8, top - 6, cx, top - 20, cx + 8, top - 6, cx + 18, top - 16, cx + 16, top + 2), new Color(0xffd23a));
			flat(g, E(cx, top - 4, 5, 5), new Color(0xff4a6a));
		}
		if (l.has("antennae"))
		{
			g.setColor(line(l.main));
			g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
			for (int i = -1; i <= 1; i += 2) { g.draw(new Arc2D.Double(cx + i * 4 - (i < 0 ? 22 : 0), top - 22, 22, 32, i < 0 ? 20 : 80, 80, Arc2D.OPEN)); flat(g, E(cx + i * 18, top - 18, 7, 7), l.accent); }
		}
		if (l.has("icicles")) for (int i = -2; i <= 2; i++) part(g, poly(cx + i * 10 - 3, top + 66, cx + i * 10 + 3, top + 66, cx + i * 10, top + 76), new Color(0xd8f4ff));
		if (l.has("moon")) { Area m = new Area(E(cx, top - 14, 20, 20)); m.subtract(new Area(E(cx + 6, top - 17, 18, 18))); part(g, m, light(l.accent, .2)); }
		if (l.has("sparkle") || l.has("glowdots") || l.has("sparks"))
		{
			Color c = l.has("sparks") ? new Color(0xffe14a) : new Color(255, 255, 230, 230);
			double[][] pts = {{18, 28}, {108, 40}, {22, 92}, {110, 96}, {100, 16}};
			for (double[] p : pts) { g.setColor(c); g.fill(poly(p[0], p[1] - 6, p[0] + 2, p[1] - 2, p[0] + 6, p[1], p[0] + 2, p[1] + 2, p[0], p[1] + 6, p[0] - 2, p[1] + 2, p[0] - 6, p[1], p[0] - 2, p[1] - 2)); }
		}
		if (l.has("lightning")) { lightning(g, l, 16, 20); lightning(g, l, 104, 30); }
		if (l.has("orbs")) { Color[] cs = {new Color(0xff6a4a), new Color(0x6ad04a), new Color(0x6a8aff)}; for (int i = 0; i < 3; i++) part(g, E(30 + i * 34, 14, 14, 14), cs[i]); }
		if (l.has("cross")) { flat(g, new java.awt.Rectangle((int) cx + 20, (int) top + 40, 12, 4), new Color(0xff4a6a)); flat(g, new java.awt.Rectangle((int) cx + 24, (int) top + 36, 4, 12), new Color(0xff4a6a)); }
		if (l.has("ring")) { g.setColor(new Color(0xffd23a)); g.setStroke(new BasicStroke(3f)); g.draw(E(cx, top + 50, 12, 10)); }
		if (l.has("swirl")) { g.setColor(alpha(Color.WHITE, 180)); g.setStroke(new BasicStroke(2f)); g.draw(new Arc2D.Double(cx - 30, top + 50, 24, 16, 0, 270, Arc2D.OPEN)); g.draw(new Arc2D.Double(cx + 8, top + 56, 22, 14, 90, 270, Arc2D.OPEN)); }
	}
}
