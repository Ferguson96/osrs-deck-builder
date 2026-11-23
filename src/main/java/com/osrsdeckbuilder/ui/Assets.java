package com.osrsdeckbuilder.ui;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;

/** Loads bundled PNG art and (inside RuneLite) real OSRS item icons. */
public final class Assets
{
	/** Supplies in-game item icons; the image may finish loading later (call onLoaded). */
	public interface ItemIcons
	{
		BufferedImage get(int itemId, Runnable onLoaded);
	}

	private final Map<String, BufferedImage> cache = new HashMap<>();
	private final Map<Integer, BufferedImage> itemCache = new HashMap<>();
	private final Map<String, String> emoji = new HashMap<>();
	private final Map<String, int[]> itemIds = new HashMap<>();
	public ItemIcons itemIcons;
	public boolean useItemIcons = true;
	public Runnable repaint = () -> { };

	public Assets(Gson gson)
	{
		try (InputStream in = getClass().getResourceAsStream("/com/osrsdeckbuilder/emoji_index.json"))
		{
			if (in != null)
			{
				Map<String, String> m = gson.fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), new TypeToken<Map<String, String>>() { }.getType());
				emoji.putAll(m);
			}
		}
		catch (Exception ignored) { }
		try (InputStream in = getClass().getResourceAsStream("/com/osrsdeckbuilder/osrs_ids.json"))
		{
			if (in != null)
			{
				IdFile f = gson.fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), IdFile.class);
				for (IdCard c : f.cards)
				{
					int a = num(c.osrs), b = num(c.osrsUpgraded);
					if (a > 0) itemIds.put(c.card, new int[]{a, b > 0 ? b : a});
				}
			}
		}
		catch (Exception ignored) { }
	}

	private static int num(Object o)
	{
		if (o instanceof Number) return ((Number) o).intValue();
		return -1;
	}

	static final class IdFile { List<IdCard> cards; }
	static final class IdCard { String card; Object osrs; Object osrsUpgraded; }

	public BufferedImage res(String path)
	{
		if (cache.containsKey(path)) return cache.get(path);
		BufferedImage img = null;
		try (InputStream in = getClass().getResourceAsStream("/com/osrsdeckbuilder/" + path + ".png"))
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
		if (fn == null) fn = emoji.get(e + "️");
		if (fn == null) fn = emoji.get(e.replace("️", ""));
		return fn == null ? null : res("emoji/" + fn);
	}

	public Image card(String id, boolean up)
	{
		int[] ids = itemIds.get(id);
		if (useItemIcons && itemIcons != null && ids != null)
		{
			int iid = up ? ids[1] : ids[0];
			BufferedImage im = itemCache.computeIfAbsent(iid, k -> itemIcons.get(k, () -> repaint.run()));
			if (im != null) return im;
		}
		BufferedImage b = up ? res("cards/" + id + "_u") : null;
		return b != null ? b : res("cards/" + id);
	}

	/** True when the card is shown with a real (small, pixel) OSRS item icon. */
	public boolean isItemIcon(String id) { return useItemIcons && itemIcons != null && itemIds.containsKey(id); }

	public BufferedImage mob(String id, String phase)
	{
		if ("zulrah".equals(id)) return res("mobs/zulrah_" + (phase == null ? "green" : phase));
		return res("mobs/" + id);
	}

	public BufferedImage hero(String cls) { return res("mobs/hero_" + cls); }

	public BufferedImage relic(String id)
	{
		com.osrsdeckbuilder.game.Defs.RelicDef r = com.osrsdeckbuilder.game.Defs.RELICS.get(id);
		if (r == null) return null;
		if ("P".equals(r.r)) return mob(r.boss, "green");
		BufferedImage b = res("relics/" + id);
		return b != null ? b : emoji(r.em);
	}

	public BufferedImage potion(String id)
	{
		BufferedImage b = res("pots/" + id);
		com.osrsdeckbuilder.game.Defs.PotDef p = com.osrsdeckbuilder.game.Defs.POTS.get(id);
		return b != null ? b : p == null ? null : emoji(p.em);
	}
}
