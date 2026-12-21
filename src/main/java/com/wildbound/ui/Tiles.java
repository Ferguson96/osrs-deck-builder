package com.wildbound.ui;

import com.wildbound.audio.Audio;
import com.wildbound.game.Card;
import com.wildbound.game.Combat;
import com.wildbound.game.Defs;
import com.wildbound.game.Enemy;
import com.wildbound.game.Engine;
import com.wildbound.game.Run;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.plaf.basic.BasicButtonUI;

/** Custom-painted pieces: buttons, cards, enemies, hero, map. */
public final class Tiles
{
	private Tiles() { }

	static void aa(Graphics2D g)
	{
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
	}

	private static final Map<Image, Map<Integer, java.awt.image.BufferedImage>> SCALED = new java.util.WeakHashMap<>();

	/** Device pixels per UI pixel (2 on high-DPI screens). */
	static double dpi(Graphics2D g) { return Math.max(1, Math.abs(g.getTransform().getScaleX())); }

	/** Draw an image scaled to fit a box. Big downscales use a cached, step-filtered copy so edges stay clean. */
	static void img(Graphics2D g, Image im, int x, int y, int w, int h)
	{
		if (im == null) return;
		int iw = im.getWidth(null), ih = im.getHeight(null);
		if (iw <= 0 || ih <= 0) return;
		double s = Math.min(w / (double) iw, h / (double) ih);
		int dw = (int) (iw * s), dh = (int) (ih * s);
		int px = (int) Math.ceil(dw * dpi(g));
		if (s * dpi(g) < .6 && im instanceof java.awt.image.BufferedImage && px > 0)
		{
			final java.awt.image.BufferedImage src = (java.awt.image.BufferedImage) im;
			im = SCALED.computeIfAbsent(src, k -> new java.util.HashMap<>()).computeIfAbsent(px, k -> CreatureArt.scaleDown(src, k));
		}
		Object old = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
		if (s >= 1.5 && iw <= 40) g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
		g.drawImage(im, x + (w - dw) / 2, y + (h - dh) / 2, dw, dh, null);
		if (old != null) g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, old);
	}

	// ======================= animation =======================
	private static final java.util.Set<JComponent> LIVE = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());
	private static final Map<Object, Long> BORN = new java.util.WeakHashMap<>();

	/** Mark a component as animated: it is repainted every frame while it is on screen. */
	static void live(JComponent c) { LIVE.add(c); }

	/** Repaint every animated component that is showing; returns true if any were. */
	public static boolean repaintLive()
	{
		boolean any = false;
		for (JComponent c : new ArrayList<>(LIVE)) if (c.isShowing()) { c.repaint(); any = true; }
		return any;
	}

	private static long age(List<GameView.Float> fl, String kind, long now)
	{
		long best = Long.MAX_VALUE;
		if (fl != null) for (GameView.Float f : fl) if (f.kind.equals(kind) && now >= f.t0) best = Math.min(best, now - f.t0);
		return best;
	}

	private static double easeOutBack(double t) { double c = 1.9; t -= 1; return 1 + (c + 1) * t * t * t + c * t * t; }

	/**
	 * Draw a creature with its idle and reaction animation, standing on the bottom of the box.
	 * key identifies the creature across repaints (its spawn time); facing is +1 for creatures
	 * that attack downward (enemies) and -1 for the partner, who lunges up at them.
	 */
	static void creature(Graphics2D g, String id, boolean baby, int x, int y, int size, Object key, List<GameView.Float> fl, int facing, String act)
	{
		long now = System.currentTimeMillis();
		int seed = key == null ? id.hashCode() : System.identityHashCode(key);
		double ph = Math.floorMod(seed, 997) / 997.0 * Math.PI * 2;
		double t = now / 1000.0;
		boolean hover = CreatureArt.hovers(id);
		double sx = 1, sy = 1, dx = 0, dy = 0, rot = 0;
		double br = Math.sin(t * (hover ? 2.6 : 2.2) + ph);
		if (hover) { dy = br * size * .045; rot = Math.sin(t * 1.3 + ph) * .03; }
		else { sy = 1 + br * .03; sx = 1 - br * .015; }
		// spawn pop-in
		if (key != null)
		{
			long born = BORN.computeIfAbsent(key, k -> now);
			double p = (now - born) / 380.0;
			if (p < 1) { double e = Math.max(0, easeOutBack(p)); sx *= e; sy *= e; }
		}
		// attack: a crouch, then a hop toward the target
		long atk = age(fl, act, now);
		if (atk < 460)
		{
			double p = atk / 460.0;
			if (p < .22) { double q = p / .22; sy *= 1 - .12 * q; sx *= 1 + .1 * q; }
			else
			{
				double q = (p - .22) / .78, hop = Math.sin(q * Math.PI);
				dy += facing * hop * size * .16 - hop * size * .08;
				sy *= 1 + .1 * hop; sx *= 1 - .07 * hop;
				rot += facing * hop * .06;
			}
		}
		// hurt: knocked back with a shake and a squash
		long hit = age(fl, "hit", now);
		if (hit < 400)
		{
			double k = 1 - hit / 400.0;
			dx += Math.sin(hit / 15.0) * size * .07 * k;
			dy += -facing * size * .05 * k;
			sx *= 1 + .08 * k; sy *= 1 - .08 * k;
		}
		int period = 2600 + Math.floorMod(seed * 31, 2600);
		boolean blink = hit > 400 && Math.floorMod(now + seed * 131L, period) < 150;
		double d = dpi(g);
		int px = (int) Math.ceil(size * d);
		java.awt.image.BufferedImage im = CreatureArt.frame(id, baby, blink, px);
		double w = size * sx, h = size * sy;
		java.awt.geom.AffineTransform tr = new java.awt.geom.AffineTransform();
		tr.translate(x + size / 2.0 + dx, y + size * .95 + dy);
		tr.rotate(rot);
		tr.translate(-w / 2, -h * .95);
		tr.scale(w / im.getWidth(), h / im.getHeight());
		Object oldI = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
		g.drawImage(im, tr, null);
		java.awt.Composite oc = g.getComposite();
		if (hit < 240)
		{
			g.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, (float) (.85 * (1 - hit / 240.0))));
			g.drawImage(CreatureArt.tinted(id, baby, px, 0xffffff), tr, null);
		}
		long heal = age(fl, "heal", now);
		if (heal < 700)
		{
			g.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, (float) (.5 * Math.sin(heal / 700.0 * Math.PI))));
			g.drawImage(CreatureArt.tinted(id, baby, px, 0x7dffa0), tr, null);
			g.setComposite(oc);
			sparkles(g, x + size / 2, y + size, size, heal / 700.0, new Color(0x9dffb0));
		}
		long blk = age(fl, "blk", now);
		if (blk < 600) { g.setComposite(oc); shieldRing(g, x + size / 2, (int) (y + size * .55), size, blk / 600.0); }
		g.setComposite(oc);
		if (oldI != null) g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, oldI);
	}

	/** Little four-point stars drifting up (heals). */
	private static void sparkles(Graphics2D g, int cx, int by, int size, double p, Color c)
	{
		for (int i = 0; i < 5; i++)
		{
			double q = (p + i * .17) % 1;
			double sx = cx + Math.sin(i * 2.3) * size * .32, sy = by - q * size * .9;
			int a = (int) (230 * Math.sin(q * Math.PI));
			double r = 2 + (i % 2) * 1.5;
			g.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), a));
			java.awt.geom.Path2D s = new java.awt.geom.Path2D.Double();
			s.moveTo(sx, sy - r * 2); s.lineTo(sx + r * .5, sy - r * .5); s.lineTo(sx + r * 2, sy); s.lineTo(sx + r * .5, sy + r * .5);
			s.lineTo(sx, sy + r * 2); s.lineTo(sx - r * .5, sy + r * .5); s.lineTo(sx - r * 2, sy); s.lineTo(sx - r * .5, sy - r * .5); s.closePath();
			g.fill(s);
		}
	}

	/** An expanding hexagon that fades out (gaining block). */
	private static void shieldRing(Graphics2D g, int cx, int cy, int size, double p)
	{
		double r = size * (.38 + .14 * p);
		java.awt.geom.Path2D h = new java.awt.geom.Path2D.Double();
		for (int i = 0; i < 6; i++)
		{
			double a = Math.PI / 6 + i * Math.PI / 3;
			if (i == 0) h.moveTo(cx + Math.cos(a) * r, cy + Math.sin(a) * r); else h.lineTo(cx + Math.cos(a) * r, cy + Math.sin(a) * r);
		}
		h.closePath();
		int al = (int) (200 * (1 - p));
		g.setColor(new Color(90, 184, 255, al / 4));
		g.fill(h);
		g.setColor(new Color(150, 215, 255, al));
		g.setStroke(new BasicStroke(2f));
		g.draw(h);
	}

	/** Title-screen row of partners that idle, blink and take turns hopping. */
	public static final class CreatureStrip extends JComponent
	{
		final String[] ids;
		final int size;
		final Object[] keys;

		public CreatureStrip(String[] ids, int size)
		{
			this.ids = ids; this.size = size;
			keys = new Object[ids.length];
			for (int i = 0; i < ids.length; i++) keys[i] = new Object();
			setPreferredSize(new Dimension(ids.length * (size + 8), size + 10));
			setMaximumSize(new Dimension(Integer.MAX_VALUE, size + 10));
			setOpaque(false);
			live(this);
		}

		@Override
		protected void paintComponent(Graphics g0)
		{
			Graphics2D g2 = (Graphics2D) g0.create();
			aa(g2);
			int total = ids.length * (size + 8) - 8, x0 = (getWidth() - total) / 2;
			long now = System.currentTimeMillis();
			for (int i = 0; i < ids.length; i++)
			{
				// every 4 seconds one of them does a happy hop
				long cyc = Math.floorMod(now - i * 1333L, 4000L);
				List<GameView.Float> fl = new ArrayList<>();
				if (cyc < 460) fl.add(new GameView.Float("", "atk", now - cyc));
				creature(g2, ids[i], false, x0 + i * (size + 8), 4, size, keys[i], fl, -1, "atk");
			}
			g2.dispose();
		}
	}

	/** One piece of coloured text, for wrapped descriptions. */
	static final class Seg
	{
		final String t;
		final Color c;
		final boolean b;
		Seg(String t, Color c, boolean b) { this.t = t; this.c = c; this.b = b; }
	}

	/** Word-wrap coloured segments into a box, centred. Returns the height used. */
	static int wrap(Graphics2D g, List<Seg> segs, Font f, int x, int y, int w, int maxH, boolean center, boolean draw)
	{
		Font fb = f.deriveFont(Font.BOLD);
		FontMetrics fm = g.getFontMetrics(f), fmb = g.getFontMetrics(fb);
		List<List<Object[]>> lines = new ArrayList<>();
		List<Object[]> cur = new ArrayList<>();
		int cw = 0;
		for (Seg s : segs)
		{
			String[] words = s.t.split("(?<= )");
			for (String word : words)
			{
				FontMetrics m = s.b ? fmb : fm;
				int ww = m.stringWidth(word);
				if (cw + m.stringWidth(word.trim()) > w && cw > 0)
				{
					lines.add(cur);
					cur = new ArrayList<>();
					cw = 0;
					word = word.replaceAll("^ +", "");
					ww = m.stringWidth(word);
				}
				cur.add(new Object[]{word, s.c, s.b});
				cw += ww;
			}
		}
		if (!cur.isEmpty()) lines.add(cur);
		int lh = fm.getHeight() - 1;
		int total = lines.size() * lh;
		if (!draw) return total;
		int yy = y + fm.getAscent();
		for (List<Object[]> line : lines)
		{
			if (yy - fm.getAscent() + lh > y + maxH + 2) break;
			int lw = 0;
			for (Object[] o : line) lw += ((Boolean) o[2] ? fmb : fm).stringWidth((String) o[0]);
			int xx = center ? x + (w - lw) / 2 : x;
			for (Object[] o : line)
			{
				boolean b = (Boolean) o[2];
				g.setFont(b ? fb : f);
				g.setColor((Color) o[1]);
				g.drawString((String) o[0], xx, yy);
				xx += (b ? fmb : fm).stringWidth((String) o[0]);
			}
			yy += lh;
		}
		return total;
	}

	static int longestWord(Graphics2D g, String s, Font f)
	{
		FontMetrics fm = g.getFontMetrics(f);
		int m = 0;
		for (String w : s.split(" ")) m = Math.max(m, fm.stringWidth(w));
		return m;
	}

	static void shadowText(Graphics2D g, String s, int x, int y, Color c)
	{
		g.setColor(Color.BLACK);
		g.drawString(s, x + 1, y + 1);
		g.setColor(c);
		g.drawString(s, x, y);
	}

	// ======================= button =======================
	public static JButton btn(String text, Runnable onClick)
	{
		JButton b = new JButton(Theme.clean(text));
		style(b);
		b.addActionListener(e -> { Audio.play("tap"); onClick.run(); });
		return b;
	}

	static void style(JButton b)
	{
		b.setUI(new BasicButtonUI());
		b.setFont(Theme.font);
		b.setForeground(Theme.TEXT);
		b.setBackground(Theme.PANEL);
		b.setFocusPainted(false);
		b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		b.setBorder(javax.swing.BorderFactory.createCompoundBorder(
			javax.swing.BorderFactory.createLineBorder(Theme.EDGE, 1),
			javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(Theme.HI, 1), javax.swing.BorderFactory.createEmptyBorder(5, 8, 5, 8))));
		b.addMouseListener(new MouseAdapter()
		{
			@Override public void mouseEntered(MouseEvent e) { if (b.isEnabled()) b.setBackground(Theme.PANEL2); }
			@Override public void mouseExited(MouseEvent e) { b.setBackground(Theme.PANEL); }
		});
	}

	/** Base for clickable painted components. */
	abstract static class Clicky extends JComponent
	{
		Runnable onClick;
		Clicky(Runnable r)
		{
			onClick = r;
			if (r != null)
			{
				setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				addMouseListener(new MouseAdapter() { @Override public void mouseReleased(MouseEvent e) { if (contains(e.getPoint()) && onClick != null) onClick.run(); } });
			}
		}
	}

	// ======================= card =======================
	static final String[] TYPE_N = {"atk", "Attack", "skl", "Skill", "pow", "Power", "sts", "Status", "crs", "Curse"};

	static String typeName(String t) { for (int i = 0; i < TYPE_N.length; i += 2) if (TYPE_N[i].equals(t)) return TYPE_N[i + 1]; return t; }

	/** Card text with live numbers (green when boosted, red when reduced). */
	static List<Seg> cardSegs(Engine g, Card c, Color base)
	{
		Defs.CardDef d = c.def();
		String x = Theme.clean(Engine.ctext(c));
		Map<String, Integer> v = Engine.cval(c);
		boolean live = g.cb != null && !g.cb.over && g.run != null;
		Enemy t = live && "enemy".equals(Engine.ctg(c)) ? g.curTarget() : null;
		List<Seg> out = new ArrayList<>();
		java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\{(\\w+)\\}").matcher(x);
		int last = 0;
		while (m.find())
		{
			if (m.start() > last) out.add(new Seg(x.substring(last, m.start()), base, false));
			String k = m.group(1);
			Integer val = v.get(k);
			if (val == null) { out.add(new Seg(m.group(), base, false)); last = m.end(); continue; }
			int nv = val;
			if (live && k.startsWith("d") && "atk".equals(d.t) && !d.nomod) nv = g.calcDmg(val, c, "all".equals(Engine.ctg(c)) ? null : t, null);
			else if (live && k.startsWith("b")) nv = g.blockVal(val);
			Color col = nv > val ? new Color(0x5dff5d) : nv < val ? new Color(0xff6a6a) : Color.WHITE;
			out.add(new Seg(String.valueOf(nv), col, true));
			last = m.end();
		}
		if (last < x.length()) out.add(new Seg(x.substring(last), base, false));
		return out;
	}

	public static final class CardTile extends Clicky
	{
		final Engine g;
		final Assets a;
		final Card c;
		final boolean sel, dim, big;
		String price;
		boolean sale, sold;

		public CardTile(Engine g, Assets a, Card c, boolean sel, boolean dim, boolean big, Runnable click)
		{
			super(click);
			this.g = g; this.a = a; this.c = c; this.sel = sel; this.dim = dim; this.big = big;
			Dimension d = big ? new Dimension(150, 214) : new Dimension(100, 152);
			setPreferredSize(d);
			setToolTipText(Theme.clean(Engine.cname(c)));
		}

		@Override
		protected void paintComponent(Graphics g0)
		{
			Graphics2D g2 = (Graphics2D) g0.create();
			aa(g2);
			Defs.CardDef d = c.def();
			int w = getWidth(), h = getHeight() - (price != null ? 16 : 0);
			int pad = 3;
			Color rc = c.perm ? Theme.GOLD : Theme.rarity(d.r);
			Color cc = c.perm ? new Color(0x3a1d5c) : Theme.clsColor(d.cls);
			g2.setPaint(new GradientPaint(0, 0, cc, 0, h, new Color(0x15122a)));
			g2.fillRoundRect(pad, pad, w - pad * 2, h - pad * 2, 10, 10);
			g2.setStroke(new BasicStroke(sel ? 3f : 2f));
			g2.setColor(sel ? Theme.YELLOW : rc);
			g2.drawRoundRect(pad, pad, w - pad * 2 - 1, h - pad * 2 - 1, 10, 10);
			if (c.perm)
			{
				g2.setStroke(new BasicStroke(1f));
				g2.setColor(Theme.PURPLE);
				g2.drawRoundRect(pad + 2, pad + 2, w - pad * 2 - 5, h - pad * 2 - 5, 8, 8);
			}
			float scale = big ? 1.4f : 1f;
			int cost = Engine.ccost(c);
			// name
			String nmText = Theme.clean(Engine.cname(c));
			List<Seg> name = new ArrayList<>();
			name.add(new Seg(nmText, c.perm ? new Color(0xffe08a) : c.up ? new Color(0x7dff7d) : Theme.TEXT, true));
			int ny = pad + 3, nx = (int) (22 * scale), nw = w - nx - pad - 4;
			float nfs = 11f * scale;
			Font nf = Theme.bold.deriveFont(nfs);
			while (nfs > 8f && (longestWord(g2, nmText, nf) > nw || wrap(g2, name, nf, nx, ny, nw, 30, true, false) > 2 * g2.getFontMetrics(nf).getHeight()))
			{
				nfs -= .5f;
				nf = Theme.bold.deriveFont(nfs);
			}
			int nh = wrap(g2, name, nf, nx, ny, nw, (int) (30 * scale), true, true);
			// art
			int artTop = ny + Math.max(nh, g2.getFontMetrics(nf).getHeight()) + 1;
			int artH = (int) (38 * scale);
			Image im = a.card(c.id, c.up);
			if (im != null) img(g2, im, w / 2 - artH / 2 - 4, artTop, artH + 8, artH);
			else
			{
				java.awt.image.BufferedImage e = a.emoji(d.em);
				img(g2, e, w / 2 - artH / 2, artTop, artH, artH);
			}
			if ("atk".equals(d.t) && !"none".equals(d.st))
			{
				java.awt.image.BufferedImage si = a.emoji(GameView.styleEmoji(d.st));
				img(g2, si, w - pad - 18, artTop + artH - 14, 14, 14);
			}
			// type + badges
			int ty = artTop + artH + 2;
			g2.setFont(Theme.tiny.deriveFont(9.5f * scale));
			FontMetrics tf = g2.getFontMetrics();
			StringBuilder tl = new StringBuilder(typeName(d.t));
			if (Engine.cex(c)) tl.append(" · Exhaust");
			if (Engine.cret(c)) tl.append(" · Retain");
			g2.setColor(Theme.DIM);
			g2.drawString(tl.toString(), (w - tf.stringWidth(tl.toString())) / 2, ty + tf.getAscent());
			int by = ty + tf.getHeight();
			List<String[]> badges = new ArrayList<>();
			if (Engine.cspec(c) > 0) badges.add(new String[]{"SURGE " + Engine.cspec(c) + "%", "spec"});
			int rn = g.cb != null ? g.crn(c) : Engine.crnBase(c);
			if (rn > 0) badges.add(new String[]{rn + " mote" + (rn > 1 ? "s" : ""), "rune"});
			if (d.pp > 0) badges.add(new String[]{d.pp + " bond", "pp"});
			if (!badges.isEmpty())
			{
				int bw = 0;
				for (String[] b : badges) bw += tf.stringWidth(b[0]) + 8;
				int bx = (w - bw) / 2;
				for (String[] b : badges)
				{
					int sw = tf.stringWidth(b[0]) + 6;
					g2.setColor("spec".equals(b[1]) ? new Color(0x1a6a8a) : "rune".equals(b[1]) ? new Color(0x5a3a8a) : new Color(0x8a2a5a));
					g2.fillRoundRect(bx, by, sw, tf.getHeight(), 6, 6);
					g2.setColor(Color.WHITE);
					g2.drawString(b[0], bx + 3, by + tf.getAscent());
					bx += sw + 2;
				}
				by += tf.getHeight() + 1;
			}
			// description, shrinking to fit
			int dx = pad + 5, dw = w - pad * 2 - 10, dh = h - pad - 4 - by;
			List<Seg> segs = cardSegs(g, c, Theme.TEXT);
			float fs = 11.5f * scale;
			Font df = Theme.small.deriveFont(fs);
			while (fs > 8.5f && wrap(g2, segs, df, dx, by, dw, dh, true, false) > dh) { fs -= .5f; df = Theme.small.deriveFont(fs); }
			wrap(g2, segs, df, dx, by, dw, dh, true, true);
			// cost bubble
			if (cost >= 0)
			{
				int cs = (int) (20 * scale);
				g2.setPaint(new GradientPaint(0, 0, new Color(0xffe28a), 0, cs, new Color(0xb06208)));
				g2.fillOval(1, 1, cs, cs);
				g2.setColor(Color.BLACK);
				g2.drawOval(1, 1, cs, cs);
				g2.setFont(Theme.bold.deriveFont(13f * scale));
				FontMetrics cf = g2.getFontMetrics();
				String s = String.valueOf(cost);
				shadowText(g2, s, 1 + (cs - cf.stringWidth(s)) / 2 + 1, 1 + (cs + cf.getAscent()) / 2 - 2, c.up && d.uc != null ? new Color(0x7dff7d) : Color.WHITE);
			}
			if (c.perm)
			{
				g2.setColor(Theme.GOLD);
				g2.fillOval(w - 17, h - 17, 14, 14);
				g2.setColor(new Color(0x3a1d5c));
				g2.setFont(Theme.bold.deriveFont(10f));
				g2.drawString("*", w - 13, h - 5);
			}
			if (dim)
			{
				g2.setColor(new Color(0, 0, 0, 120));
				g2.fillRoundRect(pad, pad, w - pad * 2, h - pad * 2, 10, 10);
			}
			if (price != null)
			{
				g2.setFont(Theme.bold.deriveFont(11f));
				FontMetrics pf = g2.getFontMetrics();
				String s = sold ? "Sold" : price + " gp" + (sale ? " (sale)" : "");
				shadowText(g2, s, (w - pf.stringWidth(s)) / 2, getHeight() - 3, sold ? Theme.DIM : sale ? Theme.GREEN : Theme.YELLOW);
			}
			g2.dispose();
		}
	}


	/** Compact one-row card for the narrow sidebar hand. */
	public static final class CardRow extends Clicky
	{
		final Engine g;
		final Assets a;
		final Card c;
		final boolean sel, dim;

		public CardRow(Engine g, Assets a, Card c, boolean sel, boolean dim, int width, Runnable click)
		{
			super(click);
			this.g = g; this.a = a; this.c = c; this.sel = sel; this.dim = dim;
			setPreferredSize(new Dimension(width, sel ? 68 : 48));
			setToolTipText(Theme.clean(Engine.cname(c)));
		}

		@Override
		protected void paintComponent(Graphics g0)
		{
			Graphics2D g2 = (Graphics2D) g0.create();
			aa(g2);
			Defs.CardDef d = c.def();
			int w = getWidth(), h = getHeight() - 2;
			g2.setPaint(new GradientPaint(0, 0, c.perm ? new Color(0x3a1d5c) : Theme.clsColor(d.cls), w, 0, new Color(0x15122a)));
			g2.fillRoundRect(0, 0, w - 1, h, 8, 8);
			g2.setStroke(new BasicStroke(sel ? 2.5f : 1.5f));
			g2.setColor(sel ? Theme.YELLOW : c.perm ? Theme.GOLD : Theme.rarity(d.r));
			g2.drawRoundRect(1, 1, w - 3, h - 2, 8, 8);
			int cost = Engine.ccost(c);
			if (cost >= 0)
			{
				g2.setPaint(new GradientPaint(0, 0, new Color(0xffe28a), 0, 18, new Color(0xb06208)));
				g2.fillOval(4, 4, 18, 18);
				g2.setColor(Color.BLACK);
				g2.drawOval(4, 4, 18, 18);
				g2.setFont(Theme.bold.deriveFont(12f));
				FontMetrics cf = g2.getFontMetrics();
				String s = String.valueOf(cost);
				shadowText(g2, s, 4 + (18 - cf.stringWidth(s)) / 2 + 1, 18, c.up && d.uc != null ? new Color(0x7dff7d) : Color.WHITE);
			}
			Image im = a.card(c.id, c.up);
			if (im == null) im = a.emoji(d.em);
			img(g2, im, 4, 23, 18, 18);
			int tx = 27, tw = w - tx - 5;
			g2.setFont(Theme.bold.deriveFont(11.5f));
			FontMetrics fm = g2.getFontMetrics();
			String nm = Theme.clean(Engine.cname(c));
			StringBuilder tag = new StringBuilder();
			if (Engine.cspec(c) > 0) tag.append(" ").append(Engine.cspec(c)).append("% surge");
			int rn = g.cb != null ? g.crn(c) : Engine.crnBase(c);
			if (rn > 0) tag.append(" ").append(rn).append(" mote").append(rn > 1 ? "s" : "");
			if (d.pp > 0) tag.append(" ").append(d.pp).append(" pray");
			shadowText(g2, nm, tx, 14, c.perm ? new Color(0xffe08a) : c.up ? new Color(0x7dff7d) : Theme.TEXT);
			if (tag.length() > 0)
			{
				g2.setFont(Theme.tiny.deriveFont(Font.BOLD, 9.5f));
				g2.setColor(Theme.CYAN);
				g2.drawString(tag.toString().trim(), tx + fm.stringWidth(nm) + 5, 14);
			}
			List<Seg> segs = cardSegs(g, c, new Color(0xddd6f4));
			float fs = 11f;
			Font df = Theme.small.deriveFont(fs);
			int dh = h - 19;
			while (fs > 9f && wrap(g2, segs, df, tx, 17, tw, dh, false, false) > dh) { fs -= .5f; df = Theme.small.deriveFont(fs); }
			wrap(g2, segs, df, tx, 17, tw, dh, false, true);
			if (dim)
			{
				g2.setColor(new Color(0, 0, 0, 120));
				g2.fillRoundRect(0, 0, w - 1, h, 8, 8);
			}
			g2.dispose();
		}
	}

	// ======================= HP bar & statuses =======================
	static void hpBar(Graphics2D g, int x, int y, int w, int h, int hp, int max, int block)
	{
		g.setColor(Theme.HP_BG);
		g.fillRect(x, y, w, h);
		g.setColor(Theme.HP);
		g.fillRect(x, y, (int) (w * Math.max(0, Math.min(1, hp / (double) Math.max(1, max)))), h);
		g.setColor(Color.BLACK);
		g.drawRect(x, y, w - 1, h - 1);
		g.setFont(Theme.tiny.deriveFont(Font.BOLD, 10f));
		FontMetrics fm = g.getFontMetrics();
		String s = Math.max(0, hp) + "/" + max;
		shadowText(g, s, x + (w - fm.stringWidth(s)) / 2, y + h - 2, Color.WHITE);
		if (block > 0)
		{
			String b = String.valueOf(block);
			int bw = fm.stringWidth(b) + 8;
			g.setColor(Theme.BLOCK.darker());
			g.fillRoundRect(x - 4, y - 2, bw, h + 4, 6, 6);
			g.setColor(Color.WHITE);
			g.drawString(b, x, y + h - 2);
		}
	}

	static int statusRow(Graphics2D g, Assets a, Map<String, Integer> st, int x, int y, int maxW)
	{
		int xx = x, yy = y;
		g.setFont(Theme.tiny.deriveFont(Font.BOLD, 10f));
		FontMetrics fm = g.getFontMetrics();
		for (Map.Entry<String, Integer> e : st.entrySet())
		{
			Defs.StatusDef sd = Defs.STATUS.get(e.getKey());
			if (sd == null || e.getValue() == 0) continue;
			boolean showV = !java.util.Arrays.asList("flying", "rootguard", "evade", "barrier", "fireproof", "antidote", "secondwind", "pureblood", "ward", "prism").contains(e.getKey());
			String v = showV ? String.valueOf(e.getValue()) : "";
			int cw = 16 + (v.isEmpty() ? 0 : fm.stringWidth(v) + 2);
			if (xx + cw > x + maxW) { xx = x; yy += 17; }
			g.setColor(sd.bad || e.getValue() < 0 ? new Color(0x5a1a1a) : new Color(0x2a3a2a));
			g.fillRoundRect(xx, yy, cw, 16, 6, 6);
			img(g, a.emoji(sd.em), xx + 1, yy + 1, 14, 14);
			if (!v.isEmpty()) shadowText(g, v, xx + 16, yy + 12, Color.WHITE);
			xx += cw + 2;
		}
		return yy + 17 - y;
	}

	/** Floating numbers above a target. */
	static void floats(Graphics2D g, Assets a, List<GameView.Float> fl, int cx, int cy)
	{
		long now = System.currentTimeMillis();
		int i = 0;
		for (GameView.Float f : fl)
		{
			if ("atk".equals(f.kind)) continue;
			double t = (now - f.t0) / 1100.0;
			if (t < 0 || t > 1) continue;
			int alpha = (int) (255 * (1 - t * t));
			int yy = cy - (int) (t * 26) - (i % 3) * 13;
			Color c;
			switch (f.kind)
			{
				case "hit": c = new Color(255, 70, 70, alpha); break;
				case "heal": c = new Color(90, 255, 90, alpha); break;
				case "blk": c = new Color(120, 180, 255, alpha); break;
				case "pp": c = new Color(120, 220, 255, alpha); break;
				case "mv": c = new Color(255, 230, 120, alpha); break;
				default: c = new Color(220, 220, 220, alpha);
			}
			String s = Theme.clean(f.text);
			java.awt.image.BufferedImage em = s.isEmpty() ? a.emoji(f.text) : null;
			if (em != null)
			{
				java.awt.Composite old = g.getComposite();
				g.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, alpha / 255f));
				img(g, em, cx - 9, yy - 14, 18, 18);
				g.setComposite(old);
			}
			else if (!s.isEmpty())
			{
				g.setFont("mv".equals(f.kind) ? Theme.bold.deriveFont(11f) : Theme.bold.deriveFont(16f));
				FontMetrics fm = g.getFontMetrics();
				int x = cx - fm.stringWidth(s) / 2;
				g.setColor(new Color(0, 0, 0, alpha));
				g.drawString(s, x + 1, yy + 1);
				g.setColor(c);
				g.drawString(s, x, yy);
			}
			i++;
		}
	}

	// ======================= enemy =======================
	public static final class EnemyTile extends Clicky
	{
		final Engine g;
		final Assets a;
		final Enemy e;
		final boolean target;
		final List<GameView.Float> fl;

		final boolean compact;

		EnemyTile(Engine g, Assets a, Enemy e, boolean target, List<GameView.Float> fl, int width, boolean compact, Runnable click)
		{
			super(click);
			this.g = g; this.a = a; this.e = e; this.target = target; this.fl = fl; this.compact = compact;
			setPreferredSize(new Dimension(width, e.dead ? 30 : compact ? 96 : 120));
			setToolTipText(Theme.clean(e.n));
			if (!e.dead) live(this);
		}

		@Override
		protected void paintComponent(Graphics g0)
		{
			Graphics2D g2 = (Graphics2D) g0.create();
			aa(g2);
			int w = getWidth(), h = getHeight();
			g2.setColor(e.dead ? new Color(0x1a1630) : Theme.PANEL);
			g2.fillRoundRect(0, 0, w - 1, h - 1, 8, 8);
			g2.setColor(target && !e.dead ? Theme.ORANGE : Theme.EDGE);
			g2.setStroke(new BasicStroke(target && !e.dead ? 2f : 1f));
			g2.drawRoundRect(0, 0, w - 2, h - 2, 8, 8);
			int sp = e.dead ? 22 : compact ? 70 : 92;
			if (e.dead)
			{
				java.awt.Composite old = g2.getComposite();
				g2.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, .3f));
				img(g2, a.mob(e.id, e.phase), 4, 4, sp, sp);
				g2.setComposite(old);
			}
			else creature(g2, Assets.mobKey(e.id, e.phase), false, 2, h - 26 - sp, sp, e, fl, 1, "mv");
			int tx = sp + 8, tw = w - tx - 6;
			g2.setFont(Theme.bold.deriveFont(12f));
			FontMetrics fm = g2.getFontMetrics();
			String nm = Theme.clean(e.n);
			while (fm.stringWidth(nm) > tw && nm.length() > 4) nm = nm.substring(0, nm.length() - 2) + ".";
			shadowText(g2, nm, tx, 15, e.dead ? Theme.DIM : (e.boss ? Theme.ORANGE : e.elite ? new Color(0xffb0ff) : Theme.TEXT));
			if (e.dead)
			{
				g2.setColor(Theme.DIM);
				g2.setFont(Theme.small);
				g2.drawString("Defeated", tx + g2.getFontMetrics().stringWidth(nm) + 40, 15);
				g2.dispose();
				return;
			}
			hpBar(g2, tx + 4, 20, tw - 4, 13, e.hp, e.max, e.block);
			int yy = 37;
			if (e.eprot != null)
			{
				g2.setFont(Theme.tiny.deriveFont(Font.BOLD, 10f));
				g2.setColor(Theme.CYAN);
				g2.drawString("Protecting " + e.eprot, tx, yy + 9);
				yy += 12;
			}
			yy += statusRow(g2, a, e.st, tx, yy, tw);
			// intent
			int iy = h - 22;
			int ix = 6;
			g2.setColor(new Color(0x1a1630));
			g2.fillRoundRect(4, iy - 2, w - 8, 20, 6, 6);
			if (e.has("stun"))
			{
				g2.setFont(Theme.bold.deriveFont(11f));
				shadowText(g2, "Stunned", ix + 4, iy + 12, Theme.YELLOW);
			}
			else
			{
				Defs.Move mv = e.def.moves.get(e.intent);
				if (mv != null)
				{
					java.util.Set<String> seen = new java.util.HashSet<>();
					for (Defs.Fx f : mv.fx)
					{
						if ("atk".equals(f.a))
						{
							Engine.Hit r = g.enemyHit(e, f);
							img(g2, a.emoji(GameView.styleEmoji(f.st)), ix, iy, 15, 15);
							ix += 16;
							String s = r.d + (f.h > 1 ? "x" + f.h : "");
							g2.setFont(Theme.bold.deriveFont(12f));
							shadowText(g2, s, ix, iy + 12, "prot".equals(r.note) || "frozen".equals(r.note) ? Theme.CYAN : new Color(0xff7070));
							ix += g2.getFontMetrics().stringWidth(s) + 5;
						}
						else
						{
							String em = GameView.fxEmoji(f.a);
							if (em != null && seen.add(em)) { img(g2, a.emoji(em), ix, iy, 15, 15); ix += 17; }
						}
					}
					g2.setFont(Theme.tiny.deriveFont(10f));
					String mn = Theme.clean(mv.n);
					FontMetrics mf = g2.getFontMetrics();
					int room = w - ix - 10;
					while (mf.stringWidth(mn) > room && mn.length() > 3) mn = mn.substring(0, mn.length() - 2) + ".";
					if (room > 20) { g2.setColor(Theme.DIM); g2.drawString(mn, ix + 2, iy + 12); }
				}
			}
			floats(g2, a, fl, sp / 2 + 4, 48);
			g2.dispose();
		}
	}

	// ======================= hero =======================
	public static final class HeroTile extends JComponent
	{
		final Engine g;
		final Assets a;
		final List<GameView.Float> fl;

		HeroTile(Engine g, Assets a, List<GameView.Float> fl, int width)
		{
			this.g = g; this.a = a; this.fl = fl;
			setPreferredSize(new Dimension(width, 84));
			live(this);
		}

		@Override
		protected void paintComponent(Graphics g0)
		{
			Graphics2D g2 = (Graphics2D) g0.create();
			aa(g2);
			int w = getWidth(), h = getHeight();
			Run r = g.run;
			Combat.PlayerState p = g.cb.p;
			g2.setPaint(new GradientPaint(0, 0, new Color(0x2f5a6a), 0, h, new Color(0x263a5a)));
			g2.fillRoundRect(0, 0, w - 1, h - 1, 8, 8);
			g2.setPaint(null);
			g2.setColor(Theme.EDGE);
			g2.drawRoundRect(0, 0, w - 2, h - 2, 8, 8);
			creature(g2, "hero_" + r.cls, false, 4, 4, 54, g.cb, fl, -1, "atk");
			String pet = null;
			for (String rl : r.relics) if (rl.startsWith("pet_")) pet = Defs.RELICS.get(rl).boss;
			if (pet != null) creature(g2, pet, true, 40, 36, 26, r, fl, -1, "atk");
			int tx = 68, tw = w - tx - 6;
			g2.setFont(Theme.bold.deriveFont(12f));
			shadowText(g2, Defs.CLASSES.get(r.cls).partner + " & you", tx, 14, Theme.TEXT);
			hpBar(g2, tx + 4, 19, tw - 4, 13, r.hp, r.maxHp, p.block);
			int yy = 36;
			yy += statusRow(g2, a, p.st, tx, yy, tw);
			// resources
			g2.setFont(Theme.bold.deriveFont(11f));
			int rx = 6, ry = h - 8;
			shadowText(g2, "Energy " + p.energy + "/" + g.maxEnergy(), rx, ry, Theme.YELLOW);
			rx += g2.getFontMetrics().stringWidth("Energy " + p.energy + "/" + g.maxEnergy()) + 8;
			shadowText(g2, "Surge " + p.spec + "%", rx, ry, new Color(0x7ae8ff));
			rx += g2.getFontMetrics().stringWidth("Surge " + p.spec + "%") + 8;
			if ("M".equals(r.cls) || p.runes > 0)
			{
				shadowText(g2, "Motes " + p.runes, rx, ry, new Color(0xd0a8ff));
				rx += g2.getFontMetrics().stringWidth("Motes " + p.runes) + 8;
			}
			int inc = g.incoming();
			if (inc > 0 && rx < w - 40)
			{
				String s = "In " + inc;
				shadowText(g2, s, w - g2.getFontMetrics().stringWidth(s) - 6, ry, inc > p.block ? new Color(0xff7070) : Theme.BLOCK);
			}
			floats(g2, a, fl, 32, 34);
			g2.dispose();
		}
	}

	// ======================= map =======================
	public static final class MapCanvas extends JComponent
	{
		static final int ROW_H = 40;
		final Engine g;
		final Assets a;
		final Consumer<String> onNode;
		final java.util.Map<String, int[]> pos = new java.util.HashMap<>();

		MapCanvas(Engine g, Assets a, int width, Consumer<String> onNode)
		{
			this.g = g; this.a = a; this.onNode = onNode;
			int rows = g.run.map.rows;
			setPreferredSize(new Dimension(width, (rows + 1) * ROW_H + 40));
			addMouseListener(new MouseAdapter()
			{
				@Override
				public void mouseReleased(MouseEvent e)
				{
					List<String> av = g.availNodes();
					for (String k : av)
					{
						int[] p = pos.get(k);
						if (p != null && Math.hypot(e.getX() - p[0], e.getY() - p[1]) < ("boss".equals(k) ? 22 : 15)) { onNode.accept(k); return; }
					}
				}
			});
			setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		}

		int[] p(Run.MapNode n, String k)
		{
			int w = getWidth(), h = getHeight();
			int mx = 18;
			int x = "boss".equals(k) ? w / 2 : mx + (int) ((w - mx * 2) * n.c / 6.0);
			int y = h - 24 - n.r * ROW_H;
			if ("boss".equals(k)) y = 26;
			return new int[]{x, y};
		}

		@Override
		protected void paintComponent(Graphics g0)
		{
			Graphics2D g2 = (Graphics2D) g0.create();
			aa(g2);
			Run r = g.run;
			int[][] tint = {{0x3a7a5a, 0x22483a}, {0x3a7a5a, 0x22483a}, {0x2a5a44, 0x1a3328}, {0x4a6a9a, 0x263a5a}, {0x7a3a3a, 0x3a1a24}, {0x3a3a7a, 0x1a1640}};
			int[] tc = tint[Math.max(0, Math.min(5, r.act))];
			g2.setPaint(new GradientPaint(0, 0, new Color(tc[0]), 0, getHeight(), new Color(tc[1])));
			g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
			g2.setPaint(null);
			pos.clear();
			for (Map.Entry<String, Run.MapNode> en : r.map.nodes.entrySet()) pos.put(en.getKey(), p(en.getValue(), en.getKey()));
			List<String> av = g.availNodes();
			for (Map.Entry<String, Run.MapNode> en : r.map.nodes.entrySet())
			{
				int[] a0 = pos.get(en.getKey());
				for (String nx : en.getValue().next)
				{
					int[] b = pos.get(nx);
					if (b == null) continue;
					boolean walked = r.visited.contains(en.getKey()) && (r.visited.contains(nx) || nx.equals(r.pos));
					g2.setStroke(walked ? new BasicStroke(3f) : new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[]{4f, 4f}, 0f));
					g2.setColor(walked ? Theme.ORANGE : new Color(255, 255, 255, 110));
					g2.drawLine(a0[0], a0[1], b[0], b[1]);
				}
			}
			long t = System.currentTimeMillis();
			for (Map.Entry<String, Run.MapNode> en : r.map.nodes.entrySet())
			{
				String k = en.getKey();
				int[] pp = pos.get(k);
				boolean boss = "boss".equals(k);
				int rad = boss ? 20 : 12;
				boolean avail = av.contains(k), visited = r.visited.contains(k), here = k.equals(r.pos);
				g2.setColor(visited ? new Color(0x5a5288) : new Color(0xf4f0ff));
				g2.fillOval(pp[0] - rad, pp[1] - rad, rad * 2, rad * 2);
				if (avail)
				{
					float pulse = (float) (0.5 + 0.5 * Math.sin(t / 250.0));
					g2.setStroke(new BasicStroke(2.5f));
					g2.setColor(new Color(1f, 0.85f, 0.3f, 0.5f + pulse * 0.5f));
					g2.drawOval(pp[0] - rad - 2, pp[1] - rad - 2, rad * 2 + 4, rad * 2 + 4);
				}
				else
				{
					g2.setStroke(new BasicStroke(1f));
					g2.setColor(here ? Theme.ORANGE : Theme.EDGE);
					g2.drawOval(pp[0] - rad, pp[1] - rad, rad * 2, rad * 2);
				}
				Image ic = boss ? a.mob(r.boss.get(0), null) : a.emoji(GameView.nodeEmoji(en.getValue().type));
				int bob = boss ? (int) Math.round(Math.sin(t / 420.0) * 2) : avail ? (int) Math.round(-Math.abs(Math.sin(t / 300.0 + pp[0] * .05)) * 2) : 0;
				if (!visited || here || boss) img(g2, ic, pp[0] - rad + 3, pp[1] - rad + 3 + bob, rad * 2 - 6, rad * 2 - 6);
				else { g2.setColor(Theme.DIM); g2.setFont(Theme.bold.deriveFont(12f)); g2.drawString("x", pp[0] - 3, pp[1] + 4); }
			}
			g2.dispose();
		}
	}

	/** Called with a slider's value; adjusting is true while it is still being dragged. */
	public interface SlideListener { void changed(int value, boolean adjusting); }

	/**
	 * A themed 0-100 slider: drag or click the track, or use the arrow keys (Shift for steps of 1,
	 * Home/End for the ends) when focused.
	 */
	public static final class Slider extends JComponent
	{
		private int value;
		private boolean dragging;
		private final SlideListener listener;
		private static final int PAD = 11;

		public Slider(int initial, int width, SlideListener listener)
		{
			this.value = Math.max(0, Math.min(100, initial));
			this.listener = listener;
			setPreferredSize(new Dimension(width, 34));
			setMaximumSize(new Dimension(width, 34));
			setFocusable(true);
			setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
			MouseAdapter m = new MouseAdapter()
			{
				@Override public void mousePressed(MouseEvent e) { requestFocusInWindow(); dragging = true; set(at(e.getX()), true); }
				@Override public void mouseDragged(MouseEvent e) { if (dragging) set(at(e.getX()), true); }
				@Override public void mouseReleased(MouseEvent e) { if (dragging) { dragging = false; set(at(e.getX()), false); } }
			};
			addMouseListener(m);
			addMouseMotionListener(m);
			addKeyListener(new KeyAdapter()
			{
				@Override
				public void keyPressed(KeyEvent e)
				{
					int step = e.isShiftDown() ? 1 : 5;
					switch (e.getKeyCode())
					{
						case KeyEvent.VK_LEFT: case KeyEvent.VK_DOWN: set(value - step, false); break;
						case KeyEvent.VK_RIGHT: case KeyEvent.VK_UP: set(value + step, false); break;
						case KeyEvent.VK_HOME: set(0, false); break;
						case KeyEvent.VK_END: set(100, false); break;
						default: return;
					}
					e.consume();
				}
			});
			addFocusListener(new FocusAdapter()
			{
				@Override public void focusGained(FocusEvent e) { repaint(); }
				@Override public void focusLost(FocusEvent e) { repaint(); }
			});
		}

		public int value() { return value; }

		private int at(int x)
		{
			int w = Math.max(1, getWidth() - PAD * 2);
			return (int) Math.round((x - PAD) * 100.0 / w);
		}

		private void set(int v, boolean adjusting)
		{
			v = Math.max(0, Math.min(100, v));
			boolean changed = v != value;
			value = v;
			if (changed || !adjusting) listener.changed(v, adjusting);
			repaint();
		}

		@Override
		protected void paintComponent(Graphics gr)
		{
			Graphics2D g = (Graphics2D) gr.create();
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			int w = getWidth() - PAD * 2, cy = getHeight() / 2, th = 8;
			int kx = PAD + (int) Math.round(w * value / 100.0);
			// track
			g.setColor(Theme.EDGE);
			g.fillRoundRect(PAD - 1, cy - th / 2 - 1, w + 2, th + 2, th + 2, th + 2);
			g.setColor(Theme.PANEL2);
			g.fillRoundRect(PAD, cy - th / 2, w, th, th, th);
			// filled part
			if (value > 0)
			{
				g.setPaint(new GradientPaint(PAD, 0, Theme.PURPLE, PAD + w, 0, Theme.CYAN));
				g.fillRoundRect(PAD, cy - th / 2, Math.max(th, kx - PAD), th, th, th);
				g.setColor(new Color(255, 255, 255, 60));
				g.fillRoundRect(PAD + 2, cy - th / 2 + 1, Math.max(0, kx - PAD - 4), 2, 2, 2);
			}
			// ticks at quarters
			g.setColor(new Color(255, 255, 255, 40));
			for (int q = 1; q < 4; q++) { int tx = PAD + w * q / 4; if (tx > kx + 8) g.fillRect(tx, cy - 1, 1, 3); }
			// knob
			int r = dragging ? 10 : 9;
			if (hasFocus())
			{
				g.setColor(new Color(Theme.CYAN.getRed(), Theme.CYAN.getGreen(), Theme.CYAN.getBlue(), 90));
				g.fillOval(kx - r - 3, cy - r - 3, (r + 3) * 2, (r + 3) * 2);
			}
			g.setColor(new Color(0, 0, 0, 70));
			g.fillOval(kx - r, cy - r + 2, r * 2, r * 2);
			g.setColor(Theme.EDGE);
			g.fillOval(kx - r - 1, cy - r - 1, r * 2 + 2, r * 2 + 2);
			g.setPaint(new GradientPaint(0, cy - r, Color.WHITE, 0, cy + r, new Color(0xd9d0ff)));
			g.fillOval(kx - r, cy - r, r * 2, r * 2);
			g.setColor(Theme.PURPLE);
			g.fillOval(kx - 3, cy - 3, 6, 6);
			g.dispose();
		}
	}
}
