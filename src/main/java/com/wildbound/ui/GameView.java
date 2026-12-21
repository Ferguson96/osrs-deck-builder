package com.wildbound.ui;

import com.wildbound.audio.Audio;
import com.wildbound.game.Card;
import com.wildbound.game.Defs;
import com.wildbound.game.Enemy;
import com.wildbound.game.Engine;
import com.wildbound.game.Meta;
import com.wildbound.game.Progress;
import com.wildbound.game.Run;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.Timer;

/** The whole game UI. Rebuilds its children from engine state after every action. */
public class GameView extends JPanel implements Engine.Listener
{
	public static final class Float
	{
		final String text, kind;
		final long t0;
		Float(String text, String kind, long t0) { this.text = text; this.kind = kind; this.t0 = t0; }
	}

	final Engine g;
	final Assets a;
	private final Map<String, List<Float>> floats = new HashMap<>();
	private final LinkedList<String> log = new LinkedList<>();
	private final Deque<String> toastQ = new ArrayDeque<>();
	String toastText;
	long toastUntil;
	private final Timer timer;
	private long fxStagger;

	// ui-only state
	private String uiScreen;
	private String modal;
	private String modalTitle, modalBody;
	private Image modalImg;
	private Meta importMeta;
	private String importErr, importText = "";
	private int modalIdx = -1;
	private Engine.RewardItem bossItem;
	private Integer selIdx;
	private String err;
	private String clsSel;
	private int wildSel;
	private String petSel;
	private int clogTab, clogEntry;
	private Integer clogSlot;
	private String caTab = "over", caTier = "all", caStatus = "all";
	private int lastW;
	/** True while one of the player's cards is resolving (so the partner can animate an attack). */
	private boolean playerActing;

	/** Show the hand as compact rows when the view is narrow (sidebar). */
	public boolean compactHand = true;

	public GameView(Engine g, Assets a)
	{
		this.g = g;
		this.a = a;
		g.ui = this;
		a.repaint = this::repaint;
		setBackground(Theme.BG);
		setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
		setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
		timer = new Timer(40, e -> tick());
		timer.start();
		addComponentListener(new ComponentAdapter()
		{
			@Override public void componentResized(ComponentEvent e) { if (Math.abs(getWidth() - lastW) > 30) rebuild(); }
		});
		rebuild();
	}

	public void dispose() { timer.stop(); }

	// ===================== engine listener =====================
	@Override
	public void toast(String text)
	{
		toastQ.add(text);
		addLog(Theme.clean(text), null);
	}

	@Override
	public void fx(String target, String text, String kind)
	{
		long now = System.currentTimeMillis();
		if (fxStagger < now) fxStagger = now;
		floats.computeIfAbsent(target, k -> new ArrayList<>()).add(new Float(text, kind, fxStagger));
		Audio.play(fxSound(target, text, kind), (int) (fxStagger - now));
		// the partner hops forward when one of your attacks lands
		if (target.startsWith("en") && ("hit".equals(kind) || "miss".equals(kind)) && g.cb != null && playerActing)
		{
			List<Float> h = floats.computeIfAbsent("hero", k -> new ArrayList<>());
			boolean recent = h.stream().anyMatch(f -> "atk".equals(f.kind) && fxStagger - f.t0 < 300);
			if (!recent) h.add(new Float("", "atk", Math.max(now, fxStagger - 160)));
		}
		fxStagger += 90;
		if ("mv".equals(kind) && target.startsWith("en") && g.cb != null)
		{
			for (Enemy e : g.cb.enemies) if (("en" + e.uid).equals(target)) { addLog(Theme.clean(e.n) + ": " + Theme.clean(text), null); break; }
		}
	}

	/** The sound for an on-screen combat effect, or null. */
	private static String fxSound(String target, String text, String kind)
	{
		boolean hero = "hero".equals(target);
		switch (kind)
		{
			case "hit": return hero ? "hurt" : "hit";
			case "miss": return text.contains("\uD83D\uDEE1") || (hero && "0".equals(text)) ? "block" : "whiff";
			case "blk": return "shield";
			case "heal": return "heal";
			case "pp": return text.contains("-") ? "drain" : "bond";
			case "stx": return "debuff";
			case "mv": return hero ? null : "whoosh";
			default: return null;
		}
	}

	private void addLog(String s, String unused)
	{
		if (s.isEmpty()) return;
		log.add(s);
		while (log.size() > 8) log.removeFirst();
	}

	private void tick()
	{
		if (!isShowing()) return;
		long now = System.currentTimeMillis();
		boolean any = false;
		for (List<Float> l : floats.values()) { l.removeIf(f -> now - f.t0 > 1200); if (!l.isEmpty()) any = true; }
		if (toastText != null && now > toastUntil) { toastText = null; any = true; }
		if (toastText == null && !toastQ.isEmpty()) { toastText = toastQ.poll(); toastUntil = now + 2600; any = true; }
		if (any || toastText != null || "map".equals(screen())) repaint();
		else Tiles.repaintLive();
	}

	// ===================== actions =====================
	void act(Runnable r)
	{
		err = null;
		int gold0 = g.run != null ? g.run.gold : -1, hp0 = g.run != null ? g.run.hp : -1;
		String pick0 = g.picker != null ? g.picker.mode : null, scr0 = g.screen;
		try { r.run(); }
		catch (RuntimeException ex) { err = "Something went wrong: " + ex.getMessage(); }
		actSounds(gold0, hp0, pick0, scr0);
		g.clogSync();
		for (String t : g.drainLaterToasts()) toast(t);
		rebuild();
	}

	/** Sounds for what an action changed: coins, healing at camp, upgrades, travelling. */
	private void actSounds(int gold0, int hp0, String pick0, String scr0)
	{
		if (g.run != null && gold0 >= 0 && g.run.gold != gold0) Audio.play("coin");
		if (g.run != null && hp0 >= 0 && g.run.hp > hp0 && g.cb == null && g.screen.equals(scr0)) Audio.play("heal");
		if ("upgrade".equals(pick0) && g.picker == null) Audio.play("upgrade");
		if ("map".equals(scr0) && !"map".equals(g.screen) && g.run != null) Audio.play("step");
	}

	private String lastScreen;
	private String lastCombatKind;
	private final java.util.Set<Integer> deadSeen = new java.util.HashSet<>();

	/** Pick the music for the screen and play the stings for arriving at it. */
	private void screenAudio(String s)
	{
		if (g.cb != null) lastCombatKind = g.cb.kind;
		if (!s.equals(lastScreen))
		{
			if ("reward".equals(s) && "combat".equals(lastScreen))
			{
				int after = (int) Math.max(0, fxStagger - System.currentTimeMillis());
				Audio.play("defeat", after);
				Audio.play("boss".equals(lastCombatKind) ? "fanfare" : "victory", after + 380);
				if (g.rewards != null && g.rewards.stream().anyMatch(it -> "pet".equals(it.k))) Audio.play("hatch", after + 2600);
			}
			else if ("over".equals(s)) Audio.play("lose");
			else if ("win".equals(s)) Audio.play("win");
			if ("combat".equals(s)) deadSeen.clear();
			lastScreen = s;
		}
		if ("combat".equals(s) && g.cb != null)
		{
			for (Enemy e : g.cb.enemies)
				if (e.dead && deadSeen.add(e.uid)) Audio.play("defeat", (int) Math.max(0, fxStagger - System.currentTimeMillis()));
		}
		int act = g.run != null ? Math.max(1, Math.min(5, g.run.act)) : 1;
		String track;
		switch (s)
		{
			case "map": case "reward": case "event": case "treasure": track = "map" + act; break;
			case "combat": track = g.cb != null && "boss".equals(g.cb.kind) ? "boss" + act : "battle" + act; break;
			case "shop": case "rest": track = "camp"; break;
			case "over": track = null; break;
			case "how": case "clog": case "ca": case "settings": track = g.run == null ? "title" : "keep"; break;
			default: track = "title";
		}
		if (!"keep".equals(track)) Audio.music(track);
		// get the next likely tracks ready so switching is instant
		if ("map".equals(s)) { Audio.prepare("battle" + act); Audio.prepare("camp"); }
		else if ("title".equals(s) || "class".equals(s)) Audio.prepare("map1");
		else if ("combat".equals(s)) Audio.prepare("map" + act);
	}

	private String screen() { return uiScreen != null ? uiScreen : g.screen; }

	private int W()
	{
		int w = getWidth() > 0 ? getWidth() : 225;
		return Math.max(190, w - 12);
	}

	private boolean narrow() { return W() < 420; }

	public final void rebuild()
	{
		lastW = getWidth();
		removeAll();
		add(new ToastBar());
		String s = screen();
		screenAudio(s);
		if (g.picker != null) pickerModal();
		else if (bossItem != null) bossModal();
		else if (modal != null) modal();
		else
		{
			switch (s)
			{
				case "title": title(); break;
				case "class": classScreen(); break;
				case "how": how(); break;
				case "settings": settings(); break;
				case "clog": clog(); break;
				case "ca": ca(); break;
				case "map": topBar(); map(); break;
				case "combat": if (g.cb != null) { topBar(); combat(); } else { g.screen = "map"; topBar(); map(); } break;
				case "reward": topBar(); reward(); break;
				case "shop": topBar(); shop(); break;
				case "rest": topBar(); rest(); break;
				case "event": topBar(); event(); break;
				case "treasure": topBar(); treasure(); break;
				case "over": over(false); break;
				case "win": over(true); break;
				default: title();
			}
		}
		if (err != null) add(para(err, Theme.RED, Theme.small));
		add(Box.createVerticalGlue());
		revalidate();
		repaint();
	}

	// ===================== building blocks =====================
	/** A wrapping row whose maximum height follows its wrapped preferred height. */
	private static final class FlowPanel extends JPanel
	{
		FlowPanel(java.awt.LayoutManager l) { super(l); }

		@Override
		public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
	}

	private JPanel flow(int gap)
	{
		JPanel p = new FlowPanel(new WrapLayout(FlowLayout.LEFT, gap, gap));
		p.setOpaque(false);
		p.setAlignmentX(Component.LEFT_ALIGNMENT);
		return p;
	}

	private JPanel center(int gap)
	{
		JPanel p = new FlowPanel(new WrapLayout(FlowLayout.CENTER, gap, gap));
		p.setOpaque(false);
		p.setAlignmentX(Component.LEFT_ALIGNMENT);
		return p;
	}

	/** Swing's HTML renderer treats px as points (x1.33), so scale widths down. */
	private static int hw(int px) { return (int) (px * 0.74); }

	private static String esc(String s) { return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;"); }

	JLabel para(String text, Color c, Font f)
	{
		JLabel l = new JLabel("<html><div style='width:" + hw(W() - 14) + "px'>" + esc(Theme.clean(text)).replace("\n", "<br>") + "</div></html>");
		l.setForeground(c);
		l.setFont(f);
		l.setAlignmentX(Component.LEFT_ALIGNMENT);
		l.setBorder(BorderFactory.createEmptyBorder(2, 3, 2, 3));
		return l;
	}

	private JLabel h(String text)
	{
		JLabel l = new JLabel(Theme.clean(text));
		l.setForeground(Theme.ORANGE);
		l.setFont(Theme.bold.deriveFont(16f));
		l.setAlignmentX(Component.LEFT_ALIGNMENT);
		l.setBorder(BorderFactory.createEmptyBorder(6, 3, 3, 3));
		return l;
	}

	private ImageIcon icon(Image im, int size)
	{
		if (im == null) return null;
		BufferedImage b = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g2 = b.createGraphics();
		Tiles.aa(g2);
		Tiles.img(g2, im, 0, 0, size, size);
		g2.dispose();
		return new ImageIcon(b);
	}

	private JButton btn(String text, Runnable r) { return Tiles.btn(text, () -> act(r)); }

	private JButton ibtn(String emoji, String text, Runnable r)
	{
		JButton b = btn(text, r);
		ImageIcon ic = icon(a.emoji(emoji), 18);
		if (ic != null) b.setIcon(ic);
		b.setHorizontalAlignment(SwingConstants.LEFT);
		return b;
	}

	/** A full-width option button with a title and a smaller description line. */
	private int iconSize = 24;

	private JButton option(Image im, String title, String desc, boolean enabled, Runnable r)
	{
		String html = "<html><div style='width:" + hw(W() - 60) + "px'><b>" + esc(Theme.clean(title)) + "</b>" + (desc != null && !desc.isEmpty() ? "<br><font color='#b8b0d8'>" + esc(Theme.clean(desc)).replace("\n", "<br>") + "</font>" : "") + "</div></html>";
		JButton b = btn(html, r);
		b.setText(html);
		if (im != null) b.setIcon(icon(im, iconSize));
		b.setHorizontalAlignment(SwingConstants.LEFT);
		b.setEnabled(enabled);
		b.setAlignmentX(Component.LEFT_ALIGNMENT);
		b.setMaximumSize(new Dimension(W(), 400));
		return b;
	}

	private void full(JComponent c)
	{
		c.setAlignmentX(Component.LEFT_ALIGNMENT);
		if (!(c instanceof FlowPanel)) c.setMaximumSize(new Dimension(Integer.MAX_VALUE, c.getPreferredSize().height));
		add(c);
	}

	private void gap(int h) { add(Box.createVerticalStrut(h)); }

	static String styleEmoji(String st)
	{
		if (st == null) return "💥";
		switch (st)
		{
			case "melee": return "🐾";
			case "ranged": return "🍃";
			case "magic": return "🌙";
			case "fire": return "🔥";
			case "adaptive": return "🎯";
			default: return "💥";
		}
	}

	static String fxEmoji(String a)
	{
		switch (a)
		{
			case "blk": case "blkall": return "🛡️";
			case "buff": case "buffall": return "⬆️";
			case "deb": return "⬇️";
			case "heal": case "healall": case "healboss": return "💚";
			case "summon": case "revive": return "✨";
			case "card": return "🃏";
			case "steal": return "💰";
			case "drainpp": case "disprot": return "💞";
			case "zphase": return "🌀";
			default: return null;
		}
	}

	static String nodeEmoji(String t)
	{
		if (t == null) return "❓";
		switch (t)
		{
			case "monster": return "🐾";
			case "elite": return "💢";
			case "rest": return "🏕️";
			case "shop": return "🏪";
			case "treasure": return "🎁";
			case "boss": return "👑";
			default: return "❓";
		}
	}

	private static String nodeName(String t)
	{
		switch (t == null ? "" : t)
		{
			case "monster": return "Wild creature";
			case "elite": return "Alpha";
			case "rest": return "Campfire";
			case "shop": return "Trading Post";
			case "treasure": return "Supply cache";
			case "boss": return "Boss";
			default: return "Random event";
		}
	}

	/** Small banner for toasts, painted over time without rebuilding. */
	private final class ToastBar extends JComponent
	{
		ToastBar()
		{
			setAlignmentX(Component.LEFT_ALIGNMENT);
			setPreferredSize(new Dimension(10, 0));
		}

		@Override
		public Dimension getPreferredSize() { return new Dimension(W(), toastText != null ? 34 : 0); }

		@Override
		public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }

		@Override
		protected void paintComponent(Graphics g0)
		{
			if (toastText == null) return;
			Graphics2D g2 = (Graphics2D) g0.create();
			Tiles.aa(g2);
			g2.setColor(new Color(0, 0, 0, 200));
			g2.fillRoundRect(0, 1, getWidth() - 1, getHeight() - 3, 8, 8);
			g2.setColor(Theme.ORANGE);
			g2.drawRoundRect(0, 1, getWidth() - 2, getHeight() - 4, 8, 8);
			List<Tiles.Seg> s = new ArrayList<>();
			s.add(new Tiles.Seg(Theme.clean(toastText), Theme.YELLOW, false));
			Tiles.wrap(g2, s, Theme.small.deriveFont(11f), 6, 4, getWidth() - 12, 28, true, true);
			g2.dispose();
			revalidate();
		}
	}

	// ===================== top bar =====================
	private void topBar()
	{
		Run r = g.run;
		if (r == null) return;
		JPanel bar = new JPanel();
		bar.setLayout(new BoxLayout(bar, BoxLayout.Y_AXIS));
		bar.setBackground(Theme.PANEL);
		bar.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Theme.EDGE), BorderFactory.createEmptyBorder(3, 4, 3, 4)));
		bar.setAlignmentX(Component.LEFT_ALIGNMENT);
		JPanel l1 = flow(2);
		l1.add(stat("❤️", Math.max(0, r.hp) + "/" + r.maxHp, new Color(0xff7070)));
		l1.add(stat("💞", r.pp + "/" + r.maxPP, Theme.CYAN));
		l1.add(stat("🪙", String.valueOf(r.gold), Theme.YELLOW));
		JLabel fl = new JLabel("Act " + r.act + " · floor " + r.floor);
		fl.setForeground(Theme.DIM);
		fl.setFont(Theme.small);
		l1.add(fl);
		bar.add(l1);
		JPanel l2 = flow(2);
		for (int i = 0; i < r.potions.length; i++)
		{
			final int fi = i;
			String p = r.potions[i];
			JButton b = Tiles.btn("", () -> { if (r.potions[fi] != null) { modal = "potion"; modalIdx = fi; rebuild(); } });
			b.setPreferredSize(new Dimension(28, 28));
			b.setBorder(BorderFactory.createLineBorder(Theme.EDGE));
			if (p != null) { b.setIcon(icon(a.potion(p), 22)); b.setToolTipText(Defs.POTS.get(p).n); }
			l2.add(b);
		}
		JButton deck = Tiles.btn("Deck " + r.deck.size(), () -> { modal = "deck"; rebuild(); });
		deck.setFont(Theme.small);
		l2.add(deck);
		JButton menu = Tiles.btn("Menu", () -> { modal = "menu"; rebuild(); });
		menu.setFont(Theme.small);
		l2.add(menu);
		bar.add(l2);
		JPanel l3 = flow(1);
		for (String id : r.relics)
		{
			Defs.RelicDef rd = Defs.RELICS.get(id);
			if (rd == null) continue;
			JButton b = Tiles.btn("", () -> { modal = "info"; modalTitle = rd.n; modalBody = rd.x; modalImg = a.relic(id); rebuild(); });
			b.setPreferredSize(new Dimension(24, 24));
			b.setBorder(BorderFactory.createLineBorder(Theme.EDGE));
			b.setIcon(icon(a.relic(id), 20));
			b.setToolTipText(rd.n);
			l3.add(b);
		}
		bar.add(l3);
		bar.setMaximumSize(new Dimension(Integer.MAX_VALUE, bar.getPreferredSize().height + 200));
		add(bar);
		gap(4);
	}

	private JLabel stat(String emoji, String text, Color c)
	{
		JLabel l = new JLabel(text);
		l.setIcon(icon(a.emoji(emoji), 15));
		l.setForeground(c);
		l.setFont(Theme.bold);
		l.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 6));
		return l;
	}

	// ===================== title / class / how =====================
	private void title()
	{
		Meta m = g.meta();
		JLabel t = new JLabel("Wildbound", SwingConstants.CENTER);
		Font tf = Theme.title;
		while (tf.getSize2D() > 14 && t.getFontMetrics(tf).stringWidth("Wildbound") > W() - 10) tf = tf.deriveFont(tf.getSize2D() - 1f);
		t.setFont(tf);
		t.setForeground(Theme.ORANGE);
		JPanel tp = center(0);
		tp.add(t);
		full(tp);
		JPanel sub = center(0);
		JLabel sl = new JLabel("A creature-taming deckbuilder roguelike");
		sl.setForeground(Theme.DIM);
		sl.setFont(Theme.small);
		sub.add(sl);
		full(sub);
		full(new Tiles.CreatureStrip(new String[]{"hero_R", "hero_W", "hero_M"}, narrow() ? 60 : 88));
		gap(4);
		Run save = g.hasSave() ? g.peekSave() : null;
		if (save != null && save.cls != null) full(option(a.hero(save.cls), "Continue run", Defs.CLASSES.get(save.cls).n + ", Act " + save.act + ", floor " + save.floor, true, () -> { if (!g.continueRun()) err = "That save could not be loaded."; }));
		full(option(a.emoji("⚔️"), "New journey", "Pick a partner and a Feral Rank.", true, () -> { uiScreen = "class"; clsSel = null; }));
		full(option(a.emoji("📖"), "Field Journal", null, true, () -> { uiScreen = "clog"; clogSlot = null; }));
		full(option(a.emoji("🏆"), "Tamer Trials", Progress.points(m) + "/" + Progress.maxPoints() + " points", true, () -> uiScreen = "ca"));
		full(option(a.emoji("❓"), "How to play", null, true, () -> uiScreen = "how"));
		full(option(Icons.get("gear"), "Settings", "Music and sound effect volume.", true, () -> uiScreen = "settings"));
		full(flowOf(btn("Export save", () -> modal = "export"), btn("Import save", () -> { modal = "import"; importMeta = null; importErr = null; importText = ""; })));
		gap(6);
		long got = Defs.PETS.keySet().stream().filter(b -> m.pet(b) > 0).count();
		add(para("Hatchlings: " + got + "/" + Defs.PETS.size(), Theme.TEXT, Theme.small));
		for (Defs.ClassDef c : Defs.CLASSES.values())
		{
			String perm = m.vrare.get(c.id).isEmpty() ? "" : " · Permanent: " + vrList(m.vrare.get(c.id));
			add(para(c.n + " (" + c.partner + "): Feral Rank " + m.wild(c.id) + "/5 unlocked, " + m.wins(c.id) + " win" + (m.wins(c.id) == 1 ? "" : "s") + perm, Theme.DIM, Theme.small));
		}
	}

	private static String vrList(List<String> ids)
	{
		Map<String, Integer> c = new java.util.LinkedHashMap<>();
		for (String id : ids) c.merge(id, 1, Integer::sum);
		return c.entrySet().stream().map(e -> Defs.CARDS.get(e.getKey()).n + (e.getValue() > 1 ? " x" + e.getValue() : "")).collect(Collectors.joining(", "));
	}

	private void classScreen()
	{
		Meta m = g.meta();
		add(h("Choose your partner"));
		for (Defs.ClassDef c : Defs.CLASSES.values())
		{
			String d = c.partner + ", the " + c.kind + ". " + c.blurb + "\n" + c.hp + " HP · starts with " + Defs.RELICS.get(c.relic).n + "\nFeral Rank " + m.wild(c.id) + "/5 unlocked · " + m.wins(c.id) + " wins"
				+ (m.vrare.get(c.id).isEmpty() ? "" : "\nPermanent cards: " + vrList(m.vrare.get(c.id)));
			iconSize = 40;
			JButton b = option(a.hero(c.id), c.n, d, true, () -> { clsSel = c.id; wildSel = m.wild(c.id); });
			iconSize = 24;
			if (c.id.equals(clsSel)) b.setBackground(Theme.HI);
			full(b);
		}
		int top = clsSel == null ? 0 : m.wild(clsSel);
		wildSel = Math.min(wildSel, top);
		add(h("Feral Rank"));
		JPanel wl = flow(3);
		for (int i = 0; i <= 5; i++)
		{
			final int fi = i;
			boolean lock = clsSel == null || i > top;
			JButton b = btn(lock ? "-" : String.valueOf(i), () -> wildSel = fi);
			b.setEnabled(!lock);
			b.setToolTipText(lock ? "Locked" : "Feral Rank " + i);
			if (i == wildSel && !lock) b.setBackground(Theme.HI);
			wl.add(b);
		}
		full(wl);
		StringBuilder wt = new StringBuilder();
		if (clsSel == null) wt.append("Pick a partner to see its Feral Ranks.");
		else
		{
			for (int i = 1; i <= wildSel; i++) wt.append("- ").append(Defs.WILD[i]).append("\n");
			wt.append("- ").append(10 + wildSel).append(" floors per act.\n");
			wt.append(top < 5 ? "Clear all 5 acts as the " + Defs.CLASSES.get(clsSel).n + " on Feral Rank " + top + " to unlock rank " + (top + 1) + "." : "Every Feral Rank is unlocked for this partner.");
		}
		add(para(wt.toString(), Theme.DIM, Theme.small));
		List<String> owned = Defs.PETS.keySet().stream().filter(b -> m.pet(b) > 0).collect(Collectors.toList());
		if (!owned.isEmpty())
		{
			if (petSel == null || (!petSel.isEmpty() && !owned.contains(petSel))) petSel = m.petSel != null && owned.contains(m.petSel) ? m.petSel : owned.get(0);
			add(h("Hatchling buddy"));
			JPanel pp = flow(3);
			for (String b : owned)
			{
				JButton pb = btn(narrow() ? "" : Defs.PETS.get(b), () -> { petSel = b; m.petSel = b; g.saveMeta(); });
				pb.setIcon(icon(a.pet(b), 28));
				pb.setToolTipText(Defs.PETS.get(b));
				if (b.equals(petSel)) pb.setBackground(Theme.HI);
				pp.add(pb);
			}
			JButton none = btn("None", () -> { petSel = ""; m.petSel = ""; g.saveMeta(); });
			if ("".equals(petSel)) none.setBackground(Theme.HI);
			pp.add(none);
			full(pp);
		}
		JPanel row = flow(4);
		row.add(btn("Back", () -> uiScreen = "title"));
		JButton go = btn("Begin", () -> { uiScreen = null; g.newRun(clsSel, wildSel, petSel == null || petSel.isEmpty() ? null : petSel); });
		go.setEnabled(clsSel != null);
		go.setForeground(Theme.YELLOW);
		row.add(go);
		full(row);
	}

	// ===================== settings =====================
	private void settings()
	{
		add(h("Settings"));
		if (!Audio.available()) add(para("No sound device was found, so the game is silent right now. Your settings are still saved for next time.", Theme.DIM, Theme.small));
		add(para("Sound", Theme.TEXT, Theme.bold));
		volumeRow("master", "Master volume", "Everything at once.", Audio.masterVolume());
		volumeRow("music", "Music", "Region, battle and camp themes.", Audio.musicVolume());
		volumeRow("sfx", "Sound effects", "Cards, hits, coins and jingles.", Audio.sfxVolume());
		add(para("Tip: click a slider and use the arrow keys for fine control (hold Shift for steps of 1).", Theme.DIM, Theme.tiny));
		gap(4);
		full(flowOf(btn("Reset to defaults", Audio::resetVolumes), btn("Back", () -> uiScreen = null)));
	}

	/** One labelled volume slider on a rounded card. The value label updates live while dragging. */
	private void volumeRow(String which, String title, String desc, int value)
	{
		int w = Math.min(W() - 6, 460);
		JPanel card = new JPanel(new BorderLayout(8, 0))
		{
			@Override
			protected void paintComponent(Graphics gr)
			{
				Graphics2D g2 = (Graphics2D) gr.create();
				Tiles.aa(g2);
				g2.setColor(Theme.EDGE);
				g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
				g2.setColor(Theme.PANEL);
				g2.fillRoundRect(1, 1, getWidth() - 2, getHeight() - 2, 13, 13);
				g2.dispose();
			}
		};
		card.setOpaque(false);
		card.setBorder(BorderFactory.createEmptyBorder(8, 10, 6, 12));
		JLabel ic = new JLabel(icon(Icons.get(which), 30));
		ic.setVerticalAlignment(SwingConstants.TOP);
		card.add(ic, BorderLayout.WEST);
		JPanel body = new JPanel(new BorderLayout(0, 2));
		body.setOpaque(false);
		JPanel top = new JPanel(new BorderLayout());
		top.setOpaque(false);
		JLabel name = new JLabel(title);
		name.setForeground(Theme.TEXT);
		name.setFont(Theme.bold);
		JLabel sub = new JLabel(desc);
		sub.setForeground(Theme.DIM);
		sub.setFont(Theme.small);
		top.add(sub, BorderLayout.SOUTH);
		JLabel pct = new JLabel(pctText(value));
		pct.setForeground(value == 0 ? Theme.DIM : Theme.YELLOW);
		pct.setFont(Theme.bold);
		top.add(name, BorderLayout.CENTER);
		top.add(pct, BorderLayout.EAST);
		body.add(top, BorderLayout.NORTH);
		Tiles.Slider sl = new Tiles.Slider(value, w - 70, (v, adjusting) ->
		{
			Audio.setVolume(which, v, !adjusting);
			pct.setText(pctText(v));
			pct.setForeground(v == 0 ? Theme.DIM : Theme.YELLOW);
			if (!adjusting && !"music".equals(which)) Audio.play("coin");
		});
		body.add(sl, BorderLayout.CENTER);
		card.add(body, BorderLayout.CENTER);
		Dimension d = new Dimension(w, card.getPreferredSize().height);
		card.setPreferredSize(d);
		card.setMaximumSize(d);
		card.setAlignmentX(Component.LEFT_ALIGNMENT);
		add(card);
		gap(6);
	}

	private static String pctText(int v) { return v == 0 ? "Off" : v + "%"; }

	private void how()
	{
		add(h("How to play"));
		String[] ps = {
			"Goal: journey across five regions (Sunmeadow Isle, Thornwood Wilds, Frostpeak Range, Cinder Caldera and Starfall Spire) with your partner creature and defeat the legendary at the end of each map. The final legendary is Solaris.",
			"Your turn: you get 3 energy and draw 5 cards. Click a card to select it, then click it again (or click an enemy) to play it. Press End turn when done. Block resets every turn.",
			"Intents: each wild creature shows what it will do next: the style icon and the damage it will deal.",
			"Wards: raise a Strike, Shot or Aether ward and every enemy attack of that style deals 0. It stays up and costs 5 Bond every enemy turn. Bond refills at campfires, from supplies and some cards.",
			"Surge: big moves cost Surge. You start each fight at 50%, regain 20% each turn and 15% per defeated enemy.",
			"Motes: the Mystic's strongest spells spend Motes. Gather them with cards like Gather Motes and Moonfire; they last through the fight.",
			"Style weakness: each creature is weak to one style (Strike, Shot or Aether) and takes 30% more from it.",
			"Map: pick your path. Alphas drop charms, campfires heal or train, the Trading Post sells moves, charms and supplies.",
			"Feral Ranks: beat all 5 regions with a partner to unlock the next rank for it. Each rank adds a challenge and a floor per region.",
		};
		for (String p : ps) add(para(p, Theme.TEXT, Theme.small));
		full(flowOf(btn("Back", () -> uiScreen = null)));
	}

	private JPanel flowOf(JComponent... cs)
	{
		JPanel p = flow(4);
		for (JComponent c : cs) p.add(c);
		return p;
	}

	// ===================== map =====================
	private void map()
	{
		Run r = g.run;
		add(h("Act " + r.act + ": " + Defs.ACTS[r.act][0]));
		add(para(Defs.ACTS[r.act][1] + ". Legendary: " + Defs.EN.get(r.boss.get(0)).n + ". Click a glowing node.", Theme.DIM, Theme.small));
		Tiles.MapCanvas mc = new Tiles.MapCanvas(g, a, W(), k -> act(() -> { selIdx = null; g.enterNode(k); }));
		full(mc);
		JPanel leg = flow(2);
		for (String t : new String[]{"monster", "elite", "event", "rest", "shop", "treasure"})
		{
			JLabel l = new JLabel(nodeName(t));
			l.setIcon(icon(a.emoji(nodeEmoji(t)), 14));
			l.setForeground(Theme.DIM);
			l.setFont(Theme.tiny);
			leg.add(l);
		}
		full(leg);
	}

	// ===================== combat =====================
	private void combat()
	{
		int w = W();
		boolean nar = narrow();
		JPanel en = center(3);
		for (int i = 0; i < g.cb.enemies.size(); i++)
		{
			Enemy e = g.cb.enemies.get(i);
			if (e.dead && e.minion) continue;
			final int fi = i;
			boolean tgt = g.cb.target == i;
			en.add(new Tiles.EnemyTile(g, a, e, tgt, floats.getOrDefault("en" + e.uid, new ArrayList<>()), nar ? w - 6 : 250, nar, () -> act(() -> clickEnemy(fi))));
		}
		full(en);
		JPanel hp = center(0);
		hp.add(new Tiles.HeroTile(g, a, floats.getOrDefault("hero", new ArrayList<>()), nar ? w - 6 : 360));
		full(hp);
		// wards
		JPanel pr = center(2);
		String[][] ps = {{"melee", "🐾", "Strike"}, {"ranged", "🍃", "Shot"}, {"magic", "🌙", "Aether"}};
		for (String[] p : ps)
		{
			boolean on = p[0].equals(g.cb.p.protect);
			JButton b = btn(nar ? p[2] : p[2] + " ward", () -> { g.setWard(p[0]); Audio.play("ward"); });
			b.setIcon(icon(a.emoji(p[1]), 14));
			b.setFont(Theme.small);
			if (nar) b.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Theme.EDGE), BorderFactory.createEmptyBorder(4, 4, 4, 5)));
			b.setEnabled(on || g.run.pp >= g.protCost());
			if (on) { b.setBackground(new Color(0x2f8f6a)); b.setForeground(Color.WHITE); }
			b.setToolTipText("Block all " + p[2] + " attacks (" + g.protCost() + " Bond per enemy turn)");
			pr.add(b);
		}
		full(pr);
		// selected card hint
		String hint;
		if (selIdx != null && selIdx < g.cb.hand.size())
		{
			Card c = g.cb.hand.get(selIdx);
			String why = g.playableReason(c);
			hint = why != null ? why : "enemy".equals(Engine.ctg(c)) ? "Click it again to play on the highlighted enemy, or click another enemy." : "Click it again to play.";
		}
		else hint = "Click a card to select it. Energy " + g.cb.p.energy + ".";
		add(para(hint, Theme.DIM, Theme.small));
		JPanel hand = center(2);
		for (int i = 0; i < g.cb.hand.size(); i++)
		{
			final int fi = i;
			Card c = g.cb.hand.get(i);
			boolean dim = g.playableReason(c) != null;
			boolean sel = selIdx != null && selIdx == i;
			if (nar && compactHand) hand.add(new Tiles.CardRow(g, a, c, sel, dim, w - 6, () -> act(() -> clickCard(fi))));
			else hand.add(new Tiles.CardTile(g, a, c, sel, dim, false, () -> act(() -> clickCard(fi))));
		}
		full(hand);
		JPanel br = center(3);
		JButton end = btn("End turn", () -> { selIdx = null; Audio.play("turn"); g.endTurn(); });
		end.setForeground(Theme.YELLOW);
		end.setFont(Theme.bold);
		br.add(end);
		JButton dr = btn("Draw " + g.cb.draw.size(), () -> { modal = "pile:draw"; });
		JButton di = btn("Discard " + g.cb.disc.size(), () -> { modal = "pile:disc"; });
		dr.setFont(Theme.small); di.setFont(Theme.small);
		br.add(dr); br.add(di);
		if (!g.cb.exh.isEmpty()) { JButton ex = btn("Exhausted " + g.cb.exh.size(), () -> modal = "pile:exh"); ex.setFont(Theme.small); br.add(ex); }
		full(br);
		full(new ChatBox());
	}

	private void clickCard(int i)
	{
		if (g.cb == null) return;
		if (selIdx != null && selIdx == i)
		{
			Card c = g.cb.hand.get(i);
			String why = g.playableReason(c);
			if (why != null) { Audio.play("nope"); toast(why); return; }
			selIdx = null;
			Audio.play("card");
			playerActing = true;
			String r;
			try { r = g.playCard(i, -1); } finally { playerActing = false; }
			if (r != null) toast(r);
		}
		else { selIdx = i; Audio.play("tap"); }
	}

	private void clickEnemy(int i)
	{
		if (g.cb == null || g.cb.enemies.get(i).dead) return;
		g.cb.target = i;
		if (selIdx != null && selIdx < g.cb.hand.size())
		{
			Card c = g.cb.hand.get(selIdx);
			if ("enemy".equals(Engine.ctg(c)))
			{
				String why = g.playableReason(c);
				if (why != null) { Audio.play("nope"); toast(why); return; }
				int si = selIdx;
				selIdx = null;
				Audio.play("card");
				playerActing = true;
				try { g.playCard(si, i); } finally { playerActing = false; }
			}
		}
	}

	/** Battle log with the latest combat messages. */
	private final class ChatBox extends JComponent
	{
		ChatBox() { setPreferredSize(new Dimension(W(), 8 + Math.max(1, Math.min(6, log.size())) * 14)); }

		@Override
		protected void paintComponent(Graphics g0)
		{
			Graphics2D g2 = (Graphics2D) g0.create();
			Tiles.aa(g2);
			g2.setColor(Theme.PANEL2);
			g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
			g2.setColor(Theme.EDGE);
			g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
			g2.setFont(Theme.small);
			FontMetrics fm = g2.getFontMetrics();
			int y = 4 + fm.getAscent();
			List<String> lines = log.subList(Math.max(0, log.size() - 6), log.size());
			for (String s : lines)
			{
				String t = s;
				while (fm.stringWidth(t) > getWidth() - 8 && t.length() > 4) t = t.substring(0, t.length() - 2);
				g2.setColor(Theme.TEXT);
				g2.drawString(t, 6, y);
				y += 14;
			}
			g2.dispose();
		}
	}

	// ===================== rewards =====================
	private void reward()
	{
		add(h("boss".equals(g.rwKind) ? "Legendary calmed!" : "elite".equals(g.rwKind) ? "Alpha defeated!" : "Victory!"));
		for (int i = 0; i < g.rewards.size(); i++)
		{
			final int fi = i;
			Engine.RewardItem it = g.rewards.get(i);
			if (it.done) continue;
			switch (it.k)
			{
				case "gold": full(option(a.emoji("🪙"), it.v + " coins", null, true, () -> g.takeReward(fi))); break;
				case "relic": if (it.id != null) { Defs.RelicDef r = Defs.RELICS.get(it.id); full(option(a.relic(it.id), r.n, r.x, true, () -> g.takeReward(fi))); } break;
				case "potion": { Defs.PotDef p = Defs.POTS.get(it.id); full(option(a.potion(it.id), p.n, p.x, true, () -> g.takeReward(fi))); break; }
				case "card": full(option(a.emoji("🃏"), (it.rare ? "Rare drop! " : "") + "Learn a new move", "Choose 1 of 3 cards, or skip.", true, () -> g.takeReward(fi))); break;
				case "boss": full(option(a.emoji("👑"), "Choose a legendary charm", null, true, () -> bossItem = it)); break;
				case "pet":
					full(option(a.pet(it.boss), Defs.PETS.get(it.boss), "An egg was left behind... and it just hatched! Hatchling added to your Field Journal (1/" + Defs.PET_RATE[Math.min(5, g.run.wild)] + " at Feral Rank " + g.run.wild + ").", true, () -> { }));
					break;
				case "vrare":
				{
					JPanel p = center(2);
					Card c = new Card(0, it.id, false);
					c.perm = true;
					p.add(new Tiles.CardTile(g, a, c, false, false, true, null));
					full(p);
					add(para("Legendary move! " + Defs.CARDS.get(it.id).n + " (1/" + Defs.PET_RATE[Math.min(5, g.run.wild)] + "). It is now permanent: every future " + Defs.CLASSES.get(g.run.cls).n + " run starts with it in the deck.", new Color(0xd79bff), Theme.small));
					break;
				}
				default: break;
			}
		}
		gap(4);
		JButton go = btn("Proceed", () -> g.rewardsDone());
		go.setForeground(Theme.YELLOW);
		full(flowOf(go));
	}

	private void bossModal()
	{
		add(h("Choose a legendary charm"));
		for (String id : bossItem.ids)
		{
			Defs.RelicDef r = Defs.RELICS.get(id);
			full(option(a.relic(id), r.n, r.x, true, () -> { g.takeBossRelic(bossItem, id); bossItem = null; }));
		}
		full(flowOf(btn("Cancel", () -> bossItem = null)));
	}

	private void pickerModal()
	{
		Engine.Picker p = g.picker;
		add(h(p.title));
		if ("upgrade".equals(p.mode)) add(para("Showing upgraded versions.", Theme.DIM, Theme.small));
		JPanel grid = center(2);
		List<Card> cs = "take".equals(p.mode) ? p.cards : sorted(p.cards);
		for (Card c : cs)
		{
			Card show = c;
			if ("upgrade".equals(p.mode)) { show = new Card(c.uid, c.id, true); show.perm = c.perm; }
			grid.add(new Tiles.CardTile(g, a, show, false, false, false, () -> act(() -> g.pickCard(c))));
		}
		full(grid);
		if (!p.noCancel) full(flowOf(btn("take".equals(p.mode) ? "Skip" : "Cancel", () -> g.cancelPicker())));
	}

	private static List<Card> sorted(List<Card> l)
	{
		List<Card> o = new ArrayList<>(l);
		o.sort(Comparator.comparing((Card c) -> c.def().t).thenComparing(c -> c.def().n));
		return o;
	}

	// ===================== shop / rest / event / treasure =====================
	private void shop()
	{
		Engine.Shop s = g.shop;
		add(h("Trading Post"));
		add(para("You have " + g.run.gold + " coins.", Theme.YELLOW, Theme.small));
		JPanel cards = center(2);
		for (int i = 0; i < s.cards.size(); i++)
		{
			final int fi = i;
			Engine.ShopItem it = s.cards.get(i);
			Tiles.CardTile t = new Tiles.CardTile(g, a, it.c, false, it.sold || g.run.gold < it.p, false, () -> act(() -> { String e = g.buy("c", fi); if (e != null) toast(e); }));
			t.price = String.valueOf(it.p); t.sale = it.sale; t.sold = it.sold;
			t.setPreferredSize(new Dimension(98, 162));
			cards.add(t);
		}
		full(cards);
		add(h("Charms"));
		for (int i = 0; i < s.relics.size(); i++)
		{
			final int fi = i;
			Engine.ShopItem it = s.relics.get(i);
			Defs.RelicDef r = Defs.RELICS.get(it.id);
			full(option(a.relic(it.id), r.n + (it.sold ? " (sold)" : ", " + it.p + " coins"), r.x, !it.sold, () -> { String e = g.buy("r", fi); if (e != null) toast(e); }));
		}
		add(h("Supplies"));
		for (int i = 0; i < s.pots.size(); i++)
		{
			final int fi = i;
			Engine.ShopItem it = s.pots.get(i);
			Defs.PotDef p = Defs.POTS.get(it.id);
			full(option(a.potion(it.id), p.n + (it.sold ? " (sold)" : ", " + it.p + " coins"), p.x, !it.sold, () -> { String e = g.buy("p", fi); if (e != null) toast(e); }));
		}
		full(option(a.emoji("🧹"), s.removed ? "Move forgotten" : "Forget a move, " + s.removeCost + " coins", "Remove a card to thin your deck.", !s.removed, () -> { String e = g.buyRemove(); if (e != null) toast(e); }));
		full(flowOf(btn("Leave", () -> g.goMap())));
	}

	private void rest()
	{
		add(h("Campfire"));
		if (g.restDone != null)
		{
			add(para(g.restDone, Theme.TEXT, Theme.font));
			full(flowOf(btn("Continue", () -> g.goMap())));
			return;
		}
		int heal = g.has("thorn_crown") ? (int) (g.cookHeal() * .75) : g.cookHeal();
		full(option(a.emoji("🍲"), "Cook & rest", "Heal " + heal + " HP.", true, () -> g.cook()));
		full(option(a.emoji("🥋"), "Train", "Upgrade a card with your partner.", g.run.deck.stream().anyMatch(Engine::canUpgrade), () -> g.smith()));
		full(option(a.emoji("💞"), "Bond time", "Restore all Bond (" + g.run.pp + "/" + g.run.maxPP + ") and gain 3 Max Bond.", true, () -> g.altar()));
	}

	private void event()
	{
		Engine.EventState ev = g.ev;
		JLabel t = h(ev.ev.n);
		t.setIcon(icon(a.emoji(ev.ev.em), 22));
		add(t);
		add(para(ev.ev.t, Theme.TEXT, Theme.small));
		gap(4);
		if (ev.res != null)
		{
			add(para(ev.res, Theme.YELLOW, Theme.font));
			full(flowOf(btn("Continue", () -> g.goMap())));
			return;
		}
		for (int i = 0; i < ev.opts.size(); i++)
		{
			final int fi = i;
			Engine.EvOpt o = ev.opts.get(i);
			full(option(null, o.t, null, !o.disabled(), () -> g.chooseEvent(fi)));
		}
	}

	private void treasure()
	{
		JLabel t = h("Supply cache");
		t.setIcon(icon(a.emoji("🎁"), 22));
		add(t);
		if (!g.treasureOpen) full(option(a.emoji("🎁"), "Open the cache", null, true, () -> g.openCasket()));
		else
		{
			add(para(g.treasureTxt, Theme.YELLOW, Theme.small));
			full(flowOf(btn("Continue", () -> g.goMap())));
		}
	}

	private void over(boolean win)
	{
		add(h(win ? "The wilds are at peace!" : "You and your partner retreat..."));
		Run r = g.run;
		if (r != null)
		{
			JPanel art = center(0);
			art.add(new JLabel(icon(win ? a.hero(r.cls) : a.emoji("💤"), 72)));
			full(art);
			add(para(Defs.CLASSES.get(r.cls).n + " · Feral Rank " + r.wild + " · reached Act " + r.act + ", floor " + r.floor, Theme.TEXT, Theme.small));
			add(para("Battles " + r.stat("fights") + " · Alphas " + r.stat("elites") + " · Legendaries " + r.stat("bosses") + " · Damage dealt " + r.stat("dmg") + " · Damage taken " + r.stat("taken") + " · Cards played " + r.stat("played"), Theme.DIM, Theme.small));
			if (win && g.unlocked != null) add(para("Feral Rank " + g.unlocked + " unlocked for the " + Defs.CLASSES.get(r.cls).n + "!", Theme.GREEN, Theme.bold));
		}
		full(flowOf(btn("Main menu", () -> { g.screen = "title"; g.run = null; uiScreen = null; })));
	}

	// ===================== modals =====================
	private void modal()
	{
		String m = modal;
		if ("deck".equals(m))
		{
			add(h("Your deck (" + g.run.deck.size() + ")"));
			JPanel grid = center(2);
			for (Card c : sorted(g.run.deck)) grid.add(new Tiles.CardTile(g, a, c, false, false, false, null));
			full(grid);
		}
		else if (m.startsWith("pile:") && g.cb != null)
		{
			String p = m.substring(5);
			List<Card> l = "draw".equals(p) ? sorted(g.cb.draw) : "disc".equals(p) ? g.cb.disc : g.cb.exh;
			add(h(("draw".equals(p) ? "Draw pile (random order)" : "disc".equals(p) ? "Discard pile" : "Exhausted") + " (" + l.size() + ")"));
			JPanel grid = center(2);
			for (Card c : l) grid.add(new Tiles.CardTile(g, a, c, false, false, false, null));
			full(grid);
		}
		else if ("menu".equals(m))
		{
			add(h("Menu"));
			add(para("Your run is saved automatically whenever you are on the map.", Theme.DIM, Theme.small));
			full(option(a.emoji("📖"), "Field Journal", null, true, () -> { modal = null; uiScreen = "clog"; }));
			full(option(a.emoji("🏆"), "Tamer Trials", null, true, () -> { modal = null; uiScreen = "ca"; }));
			full(option(a.emoji("❓"), "How to play", null, true, () -> { modal = null; uiScreen = "how"; }));
			full(option(Icons.get("gear"), "Settings", "Music and sound effect volume.", true, () -> { modal = null; uiScreen = "settings"; }));
			full(option(null, "Export save", "Back up your progress as a code.", true, () -> modal = "export"));
			full(option(null, "Save & quit to title", null, true, () -> { modal = null; g.quitToTitle(); }));
			full(option(null, "Abandon run", "Ends this run. Progress on the run is lost.", true, () -> modal = "abandon"));
		}
		else if ("abandon".equals(m))
		{
			add(h("Abandon this run?"));
			full(flowOf(btn("Yes, abandon", () -> { modal = null; g.abandon(); }), btn("No", () -> modal = null)));
			return;
		}
		else if ("potion".equals(m))
		{
			String id = g.run.potions[modalIdx];
			if (id == null) { modal = null; rebuild(); return; }
			Defs.PotDef p = Defs.POTS.get(id);
			JLabel t = h(p.n);
			t.setIcon(icon(a.potion(id), 26));
			add(t);
			add(para(p.x, Theme.TEXT, Theme.small));
			boolean can = "combat".equals(g.screen) ? g.cb != null : p.anytime;
			if (!can) add(para("Can only be used in combat.", Theme.DIM, Theme.small));
			JPanel row = flow(4);
			if (can) row.add(btn("Drink", () -> { modal = null; String e = g.usePotion(modalIdx); if (e != null) toast(e); }));
			row.add(btn("Discard", () -> { modal = null; g.dropPotion(modalIdx); }));
			row.add(btn("Close", () -> modal = null));
			full(row);
			return;
		}
		else if ("export".equals(m))
		{
			String code = g.exportCode();
			add(h("Export save"));
			add(para("Copy this code and keep it somewhere safe. Paste it into Import save on another computer, or here, to restore your progress. Journeys in progress stay on this device.", Theme.DIM, Theme.small));
			add(para(Engine.summary(g.meta()), Theme.TEXT, Theme.small));
			javax.swing.JTextArea ta = codeArea(code, false);
			full(ta);
			full(flowOf(btn("Copy code", () -> { copy(code); toast("Save code copied"); }), btn("Close", () -> modal = null)));
			return;
		}
		else if ("import".equals(m))
		{
			add(h("Import save"));
			if (importMeta == null)
			{
				add(para("Paste a save code (it starts with WB1:).", Theme.DIM, Theme.small));
				javax.swing.JTextArea ta = codeArea(importText, true);
				ta.getDocument().addDocumentListener(new javax.swing.event.DocumentListener()
				{
					public void insertUpdate(javax.swing.event.DocumentEvent e) { importText = ta.getText(); }
					public void removeUpdate(javax.swing.event.DocumentEvent e) { importText = ta.getText(); }
					public void changedUpdate(javax.swing.event.DocumentEvent e) { importText = ta.getText(); }
				});
				full(ta);
				if (importErr != null) add(para(importErr, Theme.RED, Theme.small));
				full(flowOf(btn("Paste", () -> { String p = paste(); if (p != null) importText = p; }),
					btn("Check code", () -> { try { importMeta = g.parseCode(importText); importErr = null; } catch (IllegalArgumentException ex) { importErr = ex.getMessage(); } }),
					btn("Cancel", () -> modal = null)));
			}
			else
			{
				add(para("This save has: " + Engine.summary(importMeta) + ".", Theme.TEXT, Theme.small));
				add(para("Importing replaces ALL of your current progress here (" + Engine.summary(g.meta()) + ").", Theme.DIM, Theme.small));
				full(flowOf(btn("Replace my progress", () -> { g.importMeta(importMeta); importMeta = null; modal = null; toast("Save imported!"); }),
					btn("Back", () -> importMeta = null), btn("Cancel", () -> { importMeta = null; modal = null; })));
			}
			return;
		}
		else if ("info".equals(m))
		{
			JLabel mt = h(modalTitle);
			if (modalImg != null) mt.setIcon(icon(modalImg, 32));
			add(mt);
			add(para(modalBody, Theme.TEXT, Theme.small));
			modalImg = null;
		}
		full(flowOf(btn("Close", () -> modal = null)));
	}

	private javax.swing.JTextArea codeArea(String text, boolean editable)
	{
		javax.swing.JTextArea ta = new javax.swing.JTextArea(text, 6, 20);
		ta.setLineWrap(true);
		ta.setWrapStyleWord(false);
		ta.setEditable(editable);
		ta.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
		ta.setBackground(Theme.EDGE);
		ta.setForeground(Theme.TEXT);
		ta.setCaretColor(Theme.TEXT);
		ta.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Theme.HI), BorderFactory.createEmptyBorder(4, 4, 4, 4)));
		ta.setPreferredSize(new Dimension(W() - 6, 110));
		ta.setMaximumSize(new Dimension(Integer.MAX_VALUE, 110));
		return ta;
	}

	private static void copy(String s)
	{
		try { java.awt.Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new java.awt.datatransfer.StringSelection(s), null); }
		catch (Exception ignored) { }
	}

	private static String paste()
	{
		try { return (String) java.awt.Toolkit.getDefaultToolkit().getSystemClipboard().getData(java.awt.datatransfer.DataFlavor.stringFlavor); }
		catch (Exception e) { return null; }
	}

	// ===================== collection log =====================
	static final class Slot
	{
		final String k, id;
		final int n;
		final boolean perm, agg;
		Slot(String k, String id, int n, boolean perm, boolean agg) { this.k = k; this.id = id; this.n = n; this.perm = perm; this.agg = agg; }
	}

	static final class LogEntry
	{
		final String n, sub, note;
		final List<Slot> items = new ArrayList<>();
		final List<String[]> kc = new ArrayList<>();
		boolean kcOnly;
		LogEntry(String n, String sub, String note) { this.n = n; this.sub = sub; this.note = note; }
	}

	private int vrCount(Meta m, String id, String cls)
	{
		int n = 0;
		for (String k : cls == null ? Defs.CLASSES.keySet() : java.util.Collections.singleton(cls)) for (String x : m.vrare.get(k)) if (x.equals(id)) n++;
		return n;
	}

	private List<Object[]> clogTabs(Meta m)
	{
		Map<String, Integer> cards = m.clog.cards, relics = m.clog.relics;
		List<LogEntry> bosses = new ArrayList<>();
		for (Progress.Entry b : Progress.bosses())
		{
			LogEntry e = new LogEntry(b.name, "Act " + b.act, null);
			e.kc.add(new String[]{b.name + " calmed", String.valueOf(m.kc(b.key))});
			e.items.add(new Slot("pet", b.key, m.pet(b.key), false, false));
			if ("solaris".equals(b.key)) for (String id : Defs.MEGA) e.items.add(new Slot("card", id, vrCount(m, id, null), true, true));
			bosses.add(e);
		}
		List<LogEntry> megas = new ArrayList<>();
		for (Defs.ClassDef c : Defs.CLASSES.values())
		{
			LogEntry e = new LogEntry("Permanent: " + c.n, "Solaris drop", "Starts in every " + c.n + " run. Duplicates stack.");
			for (String id : Defs.MEGA) e.items.add(new Slot("card", id, vrCount(m, id, c.id), true, false));
			megas.add(e);
		}
		LogEntry inrun = new LogEntry("In-run copies", "Rewards & shops", "Normal copies picked up during a journey. These do not carry over.");
		for (String id : Defs.MEGA) inrun.items.add(new Slot("card", id, cards.getOrDefault(id, 0), false, false));
		megas.add(inrun);
		List<LogEntry> cardE = new ArrayList<>();
		for (String k : new String[]{"W", "R", "M", "N"})
		{
			LogEntry e = new LogEntry("N".equals(k) ? "Neutral" : Defs.CLASSES.get(k).n, "Cards added to your deck", null);
			Defs.CARDS.values().stream().filter(d -> d.cls.equals(k) && "CUR".contains(d.r) && d.r.length() == 1).sorted(Comparator.comparingInt(d -> "CUR".indexOf(d.r)))
				.forEach(d -> e.items.add(new Slot("card", d.id, cards.getOrDefault(d.id, 0), false, false)));
			cardE.add(e);
		}
		List<LogEntry> relE = new ArrayList<>();
		String[][] rr = {{"C", "Common"}, {"U", "Uncommon"}, {"R", "Rare"}, {"B", "Legendary"}, {"X", "Special"}};
		for (String[] x : rr)
		{
			LogEntry e = new LogEntry(x[1] + " charms", "Charms found on journeys", null);
			for (Defs.RelicDef d : Defs.RELICS.values()) if (d.r.equals(x[0])) e.items.add(new Slot("relic", d.id, relics.getOrDefault(d.id, 0), false, false));
			relE.add(e);
		}
		List<LogEntry> other = new ArrayList<>();
		LogEntry pets = new LogEntry("All Hatchlings", "Cosmetic buddies", null);
		for (Progress.Entry b : Progress.bosses()) pets.items.add(new Slot("pet", b.key, m.pet(b.key), false, false));
		other.add(pets);
		LogEntry kc = new LogEntry("Battle counts", "Alphas & legendaries", null);
		kc.kcOnly = true;
		for (int act = 1; act <= Defs.ACT_N; act++)
		{
			kc.kc.add(new String[]{"#Act " + act + ": " + Defs.ACTS[act][0], ""});
			for (Progress.Entry e : Progress.elites()) if (e.act == act) kc.kc.add(new String[]{e.name, String.valueOf(m.kc(e.key))});
			for (Progress.Entry e : Progress.bosses()) if (e.act == act) kc.kc.add(new String[]{e.name + " (legendary)", String.valueOf(m.kc(e.key))});
		}
		other.add(kc);
		List<Object[]> tabs = new ArrayList<>();
		tabs.add(new Object[]{"Legendaries", bosses});
		tabs.add(new Object[]{"Legendary Moves", megas});
		tabs.add(new Object[]{"Cards", cardE});
		tabs.add(new Object[]{"Charms", relE});
		tabs.add(new Object[]{"Other", other});
		return tabs;
	}

	@SuppressWarnings("unchecked")
	private void clog()
	{
		Meta m = g.meta();
		List<Object[]> tabs = clogTabs(m);
		int got = 0, tot = 0;
		java.util.Set<String> seen = new java.util.HashSet<>();
		for (Object[] t : tabs)
			for (LogEntry e : (List<LogEntry>) t[1])
			{
				if ("All Hatchlings".equals(e.n)) continue;
				for (Slot s : e.items)
				{
					if (s.agg) continue;
					String key = s.k + s.id + (s.perm ? e.n : "");
					if (!seen.add(key)) continue;
					tot++;
					if (s.n > 0) got++;
				}
			}
		JLabel hd = h("Field Journal");
		add(hd);
		add(para("Obtained: " + got + "/" + tot, got == 0 ? Theme.RED : got >= tot ? Theme.GREEN : Theme.YELLOW, Theme.bold));
		JPanel tb = flow(2);
		for (int i = 0; i < tabs.size(); i++)
		{
			final int fi = i;
			JButton b = btn((String) tabs.get(i)[0], () -> { clogTab = fi; clogEntry = 0; clogSlot = null; });
			b.setFont(Theme.small);
			if (i == clogTab) { b.setBackground(Theme.HI); b.setForeground(Theme.ORANGE); }
			tb.add(b);
		}
		full(tb);
		List<LogEntry> ents = (List<LogEntry>) tabs.get(clogTab)[1];
		clogEntry = Math.min(clogEntry, ents.size() - 1);
		JPanel el = flow(2);
		for (int i = 0; i < ents.size(); i++)
		{
			final int fi = i;
			LogEntry e = ents.get(i);
			long gg = e.items.stream().filter(s -> s.n > 0).count();
			JButton b = btn(e.n, () -> { clogEntry = fi; clogSlot = null; });
			b.setFont(Theme.small);
			b.setForeground(!e.kcOnly && gg >= e.items.size() && !e.items.isEmpty() ? Theme.GREEN : Theme.ORANGE);
			if (i == clogEntry) b.setBackground(Theme.HI);
			el.add(b);
		}
		full(el);
		LogEntry e = ents.get(clogEntry);
		JPanel box = new JPanel();
		box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
		box.setBackground(Theme.PANEL2);
		box.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Theme.EDGE, 2), BorderFactory.createEmptyBorder(4, 4, 4, 4)));
		box.setAlignmentX(Component.LEFT_ALIGNMENT);
		JLabel en = new JLabel(e.n);
		en.setForeground(Theme.ORANGE);
		en.setFont(Theme.bold);
		box.add(en);
		JLabel sb = new JLabel(e.sub);
		sb.setForeground(Theme.DIM);
		sb.setFont(Theme.tiny);
		box.add(sb);
		if (e.kcOnly)
		{
			for (String[] r : e.kc)
			{
				JLabel l = new JLabel(r[0].startsWith("#") ? r[0].substring(1) : r[0] + ": " + r[1]);
				l.setFont(r[0].startsWith("#") ? Theme.bold.deriveFont(12f) : Theme.small);
				l.setForeground(r[0].startsWith("#") ? Theme.ORANGE : "0".equals(r[1]) ? Theme.DIM : Theme.TEXT);
				box.add(l);
			}
		}
		else
		{
			long gg = e.items.stream().filter(s -> s.n > 0).count();
			JLabel ob = new JLabel("Obtained: " + gg + "/" + e.items.size());
			ob.setForeground(gg == 0 ? Theme.RED : gg >= e.items.size() ? Theme.GREEN : Theme.YELLOW);
			ob.setFont(Theme.small);
			box.add(ob);
			for (String[] k : e.kc) { JLabel l = new JLabel(k[0] + ": " + k[1]); l.setForeground(Theme.TEXT); l.setFont(Theme.small); box.add(l); }
			if (e.note != null) { JLabel l = new JLabel("<html><div style='width:" + hw(W() - 30) + "px'>" + esc(e.note) + "</div></html>"); l.setForeground(Theme.DIM); l.setFont(Theme.tiny); box.add(l); }
			JPanel grid = flow(3);
			for (int i = 0; i < e.items.size(); i++)
			{
				final int fi = i;
				grid.add(new SlotTile(e.items.get(i), clogSlot != null && clogSlot == i, () -> act(() -> clogSlot = clogSlot != null && clogSlot == fi ? null : fi)));
			}
			box.add(grid);
			String info = "Click an item for details.";
			if (clogSlot != null && clogSlot < e.items.size())
			{
				Slot s = e.items.get(clogSlot);
				info = slotName(s) + (s.n > 0 ? " x" + s.n : " (not obtained)") + "\n" + slotDesc(s);
			}
			JLabel il = new JLabel("<html><div style='width:" + hw(W() - 30) + "px'>" + esc(Theme.clean(info)).replace("\n", "<br>") + "</div></html>");
			il.setForeground(Theme.TEXT);
			il.setFont(Theme.small);
			box.add(il);
		}
		box.setMaximumSize(new Dimension(Integer.MAX_VALUE, box.getPreferredSize().height + 400));
		add(box);
		full(flowOf(btn("Close", () -> uiScreen = null)));
	}

	private String slotName(Slot s)
	{
		return "pet".equals(s.k) ? Defs.PETS.get(s.id) : "card".equals(s.k) ? Defs.CARDS.get(s.id).n : Defs.RELICS.get(s.id).n;
	}

	private String slotDesc(Slot s)
	{
		if ("pet".equals(s.k)) return "Hatched from " + Defs.EN.get(s.id).n + "'s egg. A cosmetic buddy that follows you on journeys.";
		if ("relic".equals(s.k)) return Defs.RELICS.get(s.id).x;
		return (s.agg ? "Permanent copies across all classes. " : s.perm ? "Permanent copy. " : "") + Theme.clean(plain(new Card(0, s.id, false)));
	}

	private static String plain(Card c)
	{
		String x = Engine.ctext(c);
		Map<String, Integer> v = Engine.cval(c);
		java.util.regex.Matcher mm = java.util.regex.Pattern.compile("\\{(\\w+)\\}").matcher(x);
		StringBuffer sb = new StringBuffer();
		while (mm.find()) mm.appendReplacement(sb, String.valueOf(v.getOrDefault(mm.group(1), 0)));
		mm.appendTail(sb);
		return sb.toString();
	}

	private final class SlotTile extends Tiles.Clicky
	{
		final Slot s;
		final boolean on;

		SlotTile(Slot s, boolean on, Runnable r)
		{
			super(r);
			this.s = s;
			this.on = on;
			setPreferredSize(new Dimension(42, 42));
			setToolTipText(slotName(s));
		}

		@Override
		protected void paintComponent(Graphics g0)
		{
			Graphics2D g2 = (Graphics2D) g0.create();
			Tiles.aa(g2);
			int w = getWidth(), h = getHeight();
			g2.setColor(s.perm ? new Color(0x3a2466) : Theme.BG);
			g2.fillRoundRect(0, 0, w, h, 8, 8);
			g2.setColor(on ? Theme.ORANGE : s.perm ? (s.n > 0 ? Theme.GOLD : new Color(0x7a2cff)) : Theme.EDGE);
			g2.setStroke(new BasicStroke(on ? 2f : 1f));
			g2.drawRect(0, 0, w - 1, h - 1);
			Image im = "pet".equals(s.k) ? a.pet(s.id) : "card".equals(s.k) ? a.card(s.id, false) : a.relic(s.id);
			java.awt.Composite old = g2.getComposite();
			if (s.n == 0) g2.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, .25f));
			Tiles.img(g2, im, 4, 4, w - 8, h - 8);
			g2.setComposite(old);
			if (s.n > 1) { g2.setFont(Theme.bold.deriveFont(11f)); Tiles.shadowText(g2, String.valueOf(s.n), 2, 12, Theme.YELLOW); }
			if (s.perm && s.n > 0) { g2.setFont(Theme.bold.deriveFont(10f)); Tiles.shadowText(g2, "*", w - 8, h - 3, Theme.GOLD); }
			g2.dispose();
		}
	}

	// ===================== combat achievements =====================
	private void ca()
	{
		Meta m = g.meta();
		int pts = Progress.points(m), max = Progress.maxPoints();
		add(h("Tamer Trials"));
		add(para("Points: " + pts + "/" + max, pts == 0 ? Theme.RED : pts >= max ? Theme.GREEN : Theme.YELLOW, Theme.bold));
		JPanel tb = flow(2);
		for (String[] t : new String[][]{{"over", "Overview"}, {"tasks", "Tasks"}, {"rew", "Rewards"}})
		{
			JButton b = btn(t[1], () -> caTab = t[0]);
			b.setFont(Theme.small);
			if (t[0].equals(caTab)) { b.setBackground(Theme.HI); b.setForeground(Theme.ORANGE); }
			tb.add(b);
		}
		full(tb);
		if ("over".equals(caTab))
		{
			for (Progress.Tier t : Progress.TIERS)
			{
				List<Progress.Task> ts = Progress.TASKS.stream().filter(x -> x.tier.equals(t.id)).collect(Collectors.toList());
				long gg = ts.stream().filter(x -> m.ca.containsKey(x.id)).count();
				full(new TierBar(t, (int) gg, ts.size(), () -> act(() -> { caTab = "tasks"; caTier = t.id; })));
			}
		}
		else if ("tasks".equals(caTab))
		{
			JPanel f1 = flow(2);
			List<String[]> opts = new ArrayList<>();
			opts.add(new String[]{"all", "All"});
			for (Progress.Tier t : Progress.TIERS) opts.add(new String[]{t.id, t.name});
			for (String[] o : opts) { JButton b = btn(o[1], () -> caTier = o[0]); b.setFont(Theme.tiny); if (o[0].equals(caTier)) b.setBackground(Theme.HI); f1.add(b); }
			full(f1);
			JPanel f2 = flow(2);
			for (String[] o : new String[][]{{"all", "All"}, {"todo", "Incomplete"}, {"done", "Completed"}}) { JButton b = btn(o[1], () -> caStatus = o[0]); b.setFont(Theme.tiny); if (o[0].equals(caStatus)) b.setBackground(Theme.HI); f2.add(b); }
			full(f2);
			for (Progress.Task t : Progress.TASKS)
			{
				boolean done = m.ca.containsKey(t.id);
				if (!"all".equals(caTier) && !t.tier.equals(caTier)) continue;
				if ("done".equals(caStatus) && !done || "todo".equals(caStatus) && done) continue;
				Progress.Tier tier = Progress.tier(t.tier);
				String html = "<html><div style='width:" + hw(W() - 40) + "px'><b><font color='" + (done ? "#0dc10d" : "#ff981f") + "'>" + esc(t.n) + "</font></b> <font color='#" + Integer.toHexString(tier.color) + "'>(" + tier.name + ", " + tier.pts + " pt" + (tier.pts > 1 ? "s" : "") + ")</font>" + (done ? " <font color='#0dc10d'>done</font>" : "")
					+ "<br>" + esc(t.x) + "<br><font color='#9890b8'>" + esc(t.area) + " · " + t.type + "</font></div></html>";
				JLabel l = new JLabel(html);
				l.setForeground(Theme.TEXT);
				l.setFont(Theme.small);
				l.setOpaque(true);
				l.setBackground(done ? new Color(0x234a3a) : Theme.BG);
				l.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Theme.EDGE), BorderFactory.createEmptyBorder(3, 5, 3, 5)));
				full(l);
			}
		}
		else
		{
			add(para("Rewards unlock as you complete each tier. Coming in a future update.", Theme.DIM, Theme.small));
			for (Progress.Tier t : Progress.TIERS)
			{
				List<Progress.Task> ts = Progress.TASKS.stream().filter(x -> x.tier.equals(t.id)).collect(Collectors.toList());
				long gg = ts.stream().filter(x -> m.ca.containsKey(x.id)).count();
				full(new RewardRow(t, (int) gg, ts.size()));
			}
		}
		full(flowOf(btn("Close", () -> uiScreen = null)));
	}

	private final class TierBar extends Tiles.Clicky
	{
		final Progress.Tier t;
		final int got, tot;

		TierBar(Progress.Tier t, int got, int tot, Runnable r)
		{
			super(r);
			this.t = t; this.got = got; this.tot = tot;
			setPreferredSize(new Dimension(W(), 46));
		}

		@Override
		protected void paintComponent(Graphics g0)
		{
			Graphics2D g2 = (Graphics2D) g0.create();
			Tiles.aa(g2);
			int w = getWidth(), h = getHeight() - 3;
			g2.setColor(Theme.BG);
			g2.fillRoundRect(0, 0, w - 1, h, 6, 6);
			g2.setColor(Theme.EDGE);
			g2.drawRoundRect(0, 0, w - 2, h - 1, 6, 6);
			Color c = new Color(t.color);
			g2.setFont(Theme.bold.deriveFont(13f));
			Tiles.shadowText(g2, t.name, 8, 16, c);
			int pc = Math.round(got * 100f / tot);
			String ps = pc + "%";
			Tiles.shadowText(g2, ps, w - g2.getFontMetrics().stringWidth(ps) - 8, 16, got == 0 ? Theme.RED : got >= tot ? Theme.GREEN : Theme.YELLOW);
			g2.setFont(Theme.tiny);
			g2.setColor(Theme.DIM);
			g2.drawString(got + "/" + tot + " tasks · " + t.pts + " pt" + (t.pts > 1 ? "s" : "") + " each", 8, 29);
			g2.setColor(Theme.EDGE);
			g2.fillRect(8, h - 10, w - 16, 6);
			g2.setColor(c);
			g2.fillRect(8, h - 10, (w - 16) * got / tot, 6);
			g2.dispose();
		}
	}

	private final class RewardRow extends JComponent
	{
		final Progress.Tier t;
		final int got, tot;

		RewardRow(Progress.Tier t, int got, int tot)
		{
			this.t = t; this.got = got; this.tot = tot;
			setPreferredSize(new Dimension(W(), 48));
		}

		@Override
		protected void paintComponent(Graphics g0)
		{
			Graphics2D g2 = (Graphics2D) g0.create();
			Tiles.aa(g2);
			int w = getWidth(), h = getHeight() - 3;
			g2.setColor(Theme.BG);
			g2.fillRoundRect(0, 0, w - 1, h, 6, 6);
			g2.setFont(Theme.bold.deriveFont(12f));
			Tiles.shadowText(g2, t.name + " rewards", 8, 18, new Color(t.color));
			g2.setFont(Theme.tiny);
			g2.setColor(Theme.DIM);
			g2.drawString(got >= tot ? "Tier complete" : got + "/" + tot + " tasks", 8, 32);
			g2.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1f, new float[]{3f, 3f}, 0f));
			g2.setColor(Theme.HI);
			for (int i = 0; i < 3; i++) g2.drawRect(w - 6 - (3 - i) * 34, 7, 30, 30);
			g2.dispose();
		}
	}

	@Override
	public Dimension getPreferredSize()
	{
		Dimension d = super.getPreferredSize();
		return new Dimension(Math.max(200, d.width), d.height);
	}

	/** Wraps the view so a scroll pane sizes it to its width. */
	public static JPanel wrap(GameView v)
	{
		JPanel p = new JPanel(new BorderLayout());
		p.setBackground(Theme.BG);
		p.add(v, BorderLayout.NORTH);
		return p;
	}
}
