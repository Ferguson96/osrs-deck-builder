package com.wildbound.packaging;

import com.wildbound.game.Defs;
import com.wildbound.ui.CreatureArt;
import com.wildbound.ui.Icons;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import javax.imageio.ImageIO;

/**
 * Renders the creature sprites, UI icons and app icons for the web version, so it shows exactly
 * the art the desktop game draws. Each creature becomes one PNG strip: normal and eyes-closed
 * frames, followed by the hatchling frames for bosses that have one.
 */
public final class WebExport
{
	private WebExport() { }

	public static void main(String[] args) throws IOException
	{
		Path dir = Paths.get(args.length > 0 ? args[0] : "build/web-assets");
		int px = args.length > 1 ? Integer.parseInt(args[1]) : 192;
		Path sprites = dir.resolve("sprites");
		Files.createDirectories(sprites);
		Defs.load();
		TreeSet<String> ids = new TreeSet<>(CreatureArt.ids());
		ids.addAll(Defs.EN.keySet());
		Map<String, String> meta = new TreeMap<>();
		for (String id : ids)
		{
			boolean baby = Defs.PETS.containsKey(id);
			BufferedImage strip = new BufferedImage(px * (baby ? 4 : 2), px, BufferedImage.TYPE_INT_ARGB);
			Graphics2D g = strip.createGraphics();
			g.drawImage(CreatureArt.frame(id, false, false, px), 0, 0, null);
			g.drawImage(CreatureArt.frame(id, false, true, px), px, 0, null);
			if (baby)
			{
				g.drawImage(CreatureArt.frame(id, true, false, px), px * 2, 0, null);
				g.drawImage(CreatureArt.frame(id, true, true, px), px * 3, 0, null);
			}
			g.dispose();
			ImageIO.write(strip, "png", sprites.resolve(id + ".png").toFile());
			meta.put(id, (CreatureArt.hovers(id) ? "h" : "") + (baby ? "b" : ""));
		}
		try (Writer w = Files.newBufferedWriter(sprites.resolve("index.json"), StandardCharsets.UTF_8))
		{
			StringBuilder sb = new StringBuilder("{\"px\":" + px + ",\"ids\":{");
			boolean first = true;
			for (Map.Entry<String, String> e : meta.entrySet())
			{
				sb.append(first ? "" : ",").append('"').append(e.getKey()).append("\":\"").append(e.getValue()).append('"');
				first = false;
			}
			w.write(sb.append("}}").toString());
		}
		Path ui = dir.resolve("ui");
		Files.createDirectories(ui);
		for (String n : new String[]{"gear", "master", "music", "sfx"}) ImageIO.write(Icons.get(n), "png", ui.resolve(n + ".png").toFile());
		Path icons = dir.resolve("icons");
		Files.createDirectories(icons);
		for (int s : new int[]{180, 192, 512}) ImageIO.write(CreatureArt.icon(s), "png", icons.resolve("icon-" + s + ".png").toFile());
		ImageIO.write(maskable(512), "png", icons.resolve("icon-maskable-512.png").toFile());
		System.out.println(ids.size() + " sprites written to " + new File(dir.toString()).getAbsolutePath());
	}

	/** A full-bleed icon for Android's masked launcher icons (art kept inside the safe zone). */
	private static BufferedImage maskable(int size)
	{
		BufferedImage b = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = b.createGraphics();
		g.setPaint(new java.awt.GradientPaint(0, 0, new java.awt.Color(0x4a3a7a), 0, size, new java.awt.Color(0x1f1840)));
		g.fillRect(0, 0, size, size);
		g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
		int s = (int) (size * .8);
		g.drawImage(CreatureArt.get("hero_W"), (size - s) / 2, (size - s) / 2, s, s, null);
		g.dispose();
		return b;
	}
}
