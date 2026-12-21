package com.wildbound.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.GeneralPath;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

/** Small interface icons drawn in code in the same sticker style as the creatures (fill, highlight, ink outline). */
public final class Icons
{
	private Icons() { }

	private static final Map<String, BufferedImage> cache = new HashMap<>();
	private static final Color INK = new Color(0x1a1530);

	/** "gear", "master" (speaker), "music" (note) or "sfx" (sparkle). Drawn on a 64px canvas. */
	public static synchronized BufferedImage get(String name)
	{
		return cache.computeIfAbsent(name, Icons::draw);
	}

	private static BufferedImage draw(String name)
	{
		BufferedImage img = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = img.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
		switch (name)
		{
			case "gear": sticker(g, gear(), new Color(0xd9d0ff), new Color(0x8f84c8)); hole(g, 32, 32, 8); break;
			case "master":
			{
				sticker(g, speaker(), new Color(0xffe066), new Color(0xe0a030));
				g.setStroke(new BasicStroke(4.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
				for (int i = 0; i < 2; i++)
				{
					int r = 10 + i * 9;
					g.setColor(INK);
					g.setStroke(new BasicStroke(7.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
					g.drawArc(34 - r, 32 - r, r * 2, r * 2, -45, 90);
					g.setColor(new Color(0x7fe0ff));
					g.setStroke(new BasicStroke(3.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
					g.drawArc(34 - r, 32 - r, r * 2, r * 2, -45, 90);
				}
				break;
			}
			case "music": sticker(g, note(), new Color(0xff8ac8), new Color(0xc0508f)); break;
			default: sticker(g, sparkle(32, 32, 26, 9), new Color(0x7fe0ff), new Color(0x3a9fd0)); sticker(g, sparkle(50, 14, 9, 3), new Color(0xffe066), new Color(0xe0a030));
		}
		g.dispose();
		return img;
	}

	/** Ink outline, a vertical gradient fill, then a thin top highlight. */
	private static void sticker(Graphics2D g, Shape s, Color light, Color dark)
	{
		g.setColor(INK);
		g.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g.draw(s);
		java.awt.Rectangle b = s.getBounds();
		g.setPaint(new GradientPaint(0, b.y, light, 0, b.y + b.height, dark));
		g.fill(s);
		Shape old = g.getClip();
		g.clip(s);
		g.setColor(new Color(255, 255, 255, 110));
		g.fill(new Ellipse2D.Double(b.x + b.width * .12, b.y - b.height * .35, b.width * .7, b.height * .55));
		g.setClip(old);
	}

	private static void hole(Graphics2D g, int cx, int cy, int r)
	{
		g.setColor(INK);
		g.fill(new Ellipse2D.Double(cx - r - 2, cy - r - 2, r * 2 + 4, r * 2 + 4));
		g.setColor(new Color(0x2f2850));
		g.fill(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
	}

	private static Shape gear()
	{
		Area a = new Area(new Ellipse2D.Double(14, 14, 36, 36));
		for (int i = 0; i < 8; i++)
		{
			Path2D.Double tooth = new Path2D.Double(new RoundRectangle2D.Double(28, 4, 8, 14, 3, 3));
			tooth.transform(java.awt.geom.AffineTransform.getRotateInstance(i * Math.PI / 4, 32, 32));
			a.add(new Area(tooth));
		}
		return a;
	}

	private static Shape speaker()
	{
		GeneralPath p = new GeneralPath();
		p.moveTo(8, 24);
		p.lineTo(18, 24);
		p.lineTo(31, 12);
		p.lineTo(31, 52);
		p.lineTo(18, 40);
		p.lineTo(8, 40);
		p.closePath();
		return p;
	}

	private static Shape note()
	{
		Area a = new Area(new Ellipse2D.Double(9, 40, 18, 14));
		a.add(new Area(new Ellipse2D.Double(35, 34, 18, 14)));
		a.add(new Area(new java.awt.Rectangle(22, 14, 5, 34)));
		a.add(new Area(new java.awt.Rectangle(48, 8, 5, 34)));
		GeneralPath beam = new GeneralPath();
		beam.moveTo(22, 12);
		beam.lineTo(53, 5);
		beam.lineTo(53, 14);
		beam.lineTo(22, 21);
		beam.closePath();
		a.add(new Area(beam));
		return a;
	}

	private static Shape sparkle(double cx, double cy, double r, double w)
	{
		GeneralPath p = new GeneralPath();
		p.moveTo(cx, cy - r);
		p.quadTo(cx + w * .3, cy - w * .3, cx + r, cy);
		p.quadTo(cx + w * .3, cy + w * .3, cx, cy + r);
		p.quadTo(cx - w * .3, cy + w * .3, cx - r, cy);
		p.quadTo(cx - w * .3, cy - w * .3, cx, cy - r);
		p.closePath();
		return p;
	}
}
