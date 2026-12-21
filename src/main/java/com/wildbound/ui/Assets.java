package com.wildbound.ui;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.wildbound.game.Defs;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import javax.imageio.ImageIO;

/** Art for the UI: drawn creatures ({@link CreatureArt}) and bundled emoji icons for everything else. */
public final class Assets
{
	private final Map<String, BufferedImage> cache = new HashMap<>();
	private final Map<String, String> emoji = new HashMap<>();
	public Runnable repaint = () -> { };

	public Assets(Gson gson)
	{
		try (InputStream in = getClass().getResourceAsStream("/com/wildbound/emoji_index.json"))
		{
			if (in != null)
			{
				Map<String, String> m = gson.fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), new TypeToken<Map<String, String>>() { }.getType());
				emoji.putAll(m);
			}
		}
		catch (Exception ignored) { }
	}

	public BufferedImage res(String path)
	{
		if (cache.containsKey(path)) return cache.get(path);
		BufferedImage img = null;
		try (InputStream in = getClass().getResourceAsStream("/com/wildbound/" + path + ".png"))
		{
			if (in != null) img = ImageIO.read(in);
		}
		catch (Exception ignored) { }
		cache.put(path, img);
		return img;
	}

	public BufferedImage emoji(String e)
	{
		if (e == null) return null;
		String fn = emoji.get(e);
		if (fn == null) fn = emoji.get(e + "\uFE0F");
		if (fn == null) fn = emoji.get(e.replace("\uFE0F", ""));
		return fn == null ? null : res("emoji/" + fn);
	}

	/** A card's picture: its emoji. */
	public Image card(String id, boolean up)
	{
		Defs.CardDef d = Defs.CARDS.get(id);
		return d == null ? null : emoji(d.em);
	}

	/** A wild creature or rival; phase picks a variant for shifting bosses. */
	public BufferedImage mob(String id, String phase) { return CreatureArt.get(mobKey(id, phase)); }

	/** The art id for a creature in a given phase. */
	public static String mobKey(String id, String phase)
	{
		return phase != null && !"green".equals(phase) && CreatureArt.has(id + "_" + phase) ? id + "_" + phase : id;
	}

	/** A boss's hatchling. */
	public BufferedImage pet(String boss) { return CreatureArt.get(boss, true); }

	/** The partner creature of a class. */
	public BufferedImage hero(String cls) { return CreatureArt.get("hero_" + cls); }

	public BufferedImage relic(String id)
	{
		Defs.RelicDef r = Defs.RELICS.get(id);
		if (r == null) return null;
		if ("P".equals(r.r)) return pet(r.boss);
		return emoji(r.em);
	}

	public BufferedImage potion(String id)
	{
		Defs.PotDef p = Defs.POTS.get(id);
		return p == null ? null : emoji(p.em);
	}
}
