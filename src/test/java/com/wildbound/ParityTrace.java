package com.wildbound;

import com.google.gson.Gson;
import com.wildbound.game.Card;
import com.wildbound.game.Defs;
import com.wildbound.game.Enemy;
import com.wildbound.game.Engine;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;

/**
 * Plays seeded bot runs and prints a full step-by-step trace of the game state. The web version
 * (web/test/parity.mjs) runs the same bot on its JavaScript port of the rules; the two traces must
 * be identical, which proves the port plays exactly like the desktop game.
 *
 * Usage: ParityTrace seed runs
 */
public class ParityTrace
{
	static class Mem implements Engine.Store
	{
		final Map<String, String> m = new LinkedHashMap<>();
		public String get(String k) { return m.get(k); }
		public void set(String k, String v) { m.put(k, v); }
		public void del(String k) { m.remove(k); }
	}

	static PrintStream out;

	public static void main(String[] a) throws Exception
	{
		out = new PrintStream(System.out, false, StandardCharsets.UTF_8.name());
		long seed = a.length > 0 ? Long.parseLong(a[0]) : 1;
		int runs = a.length > 1 ? Integer.parseInt(a[1]) : 6;
		Random rng = new Random(seed);
		Mem store = new Mem();
		String[] cls = {"W", "R", "M"};
		for (int i = 0; i < runs; i++)
		{
			Engine g = new Engine(store, new Gson(), rng);
			g.ui = new Engine.Listener()
			{
				public void toast(String t) { out.println("  toast " + t); }
				public void fx(String target, String text, String kind) { out.println("  fx " + target + " " + text + " " + kind); }
			};
			String c = cls[i % 3];
			int wild = i % 6;
			boolean tough = i % 2 == 1;
			out.println("RUN " + i + " " + c + " wild " + wild + (tough ? " tough" : ""));
			String res = play(g, c, wild, tough, rng);
			out.println("END " + res + " act " + g.run.act + " floor " + g.run.floor);
			out.println("META " + Engine.summary(g.meta()));
		}
		out.flush();
	}

	static String state(Engine g)
	{
		StringBuilder sb = new StringBuilder();
		sb.append(g.screen);
		if (g.run != null)
		{
			sb.append(" a").append(g.run.act).append(" f").append(g.run.floor).append(" hp").append(g.run.hp).append('/').append(g.run.maxHp)
				.append(" g").append(g.run.gold).append(" pp").append(g.run.pp);
			sb.append(" deck[");
			for (Card c : g.run.deck) sb.append(c.id).append(c.up ? "+" : "").append(' ');
			sb.append("] rel").append(g.run.relics).append(" pot[").append(g.run.potions[0]).append(',').append(g.run.potions[1]).append(',').append(g.run.potions[2]).append(']');
		}
		if (g.cb != null)
		{
			sb.append(" | t").append(g.cb.turn).append(" e").append(g.cb.p.energy).append(" sp").append(g.cb.p.spec).append(" rn").append(g.cb.p.runes).append(" pr").append(g.cb.p.protect).append(" blk").append(g.cb.p.block).append(" pst").append(new TreeMap<>(g.cb.p.st));
			sb.append(" hand[");
			for (Card c : g.cb.hand) sb.append(c.id).append(c.up ? "+" : "").append(' ');
			sb.append("] dr").append(g.cb.draw.size()).append(" di").append(g.cb.disc.size()).append(" ex").append(g.cb.exh.size());
			for (Enemy e : g.cb.enemies)
				sb.append(" {").append(e.id).append(' ').append(e.hp).append('/').append(e.max).append(" b").append(e.block).append(" i").append(e.intent)
					.append(e.dead ? " dead" : "").append(' ').append(new TreeMap<>(e.st)).append('}');
		}
		return sb.toString();
	}

	static String play(Engine g, String cls, int wild, boolean tough, Random rng)
	{
		g.newRun(cls, wild, null);
		if (tough) { g.run.maxHp = 900; g.run.hp = 900; }
		for (int steps = 0; steps < 4000; steps++)
		{
			String s = g.screen;
			out.println(state(g));
			if ("over".equals(s) || "win".equals(s)) return s;
			if (g.picker != null) { g.pickCard(g.picker.cards.isEmpty() ? null : g.picker.cards.get(rng.nextInt(g.picker.cards.size()))); continue; }
			switch (s)
			{
				case "map":
				{
					if (steps % 7 == 3) { g.run = null; out.println("RELOAD " + g.continueRun()); }
					List<String> av = g.availNodes();
					g.enterNode(av.get(rng.nextInt(av.size())));
					break;
				}
				case "combat":
				{
					Map<String, Integer> by = new LinkedHashMap<>();
					for (Enemy e : g.alive())
					{
						Defs.Move mv = e.def.moves.get(e.intent);
						if (mv == null || e.has("stun")) continue;
						for (Defs.Fx f : mv.fx) if ("atk".equals(f.a) && ("melee".equals(f.st) || "ranged".equals(f.st) || "magic".equals(f.st))) by.merge(f.st, (f.d + e.s("str")) * f.h, Integer::sum);
					}
					String best = null; int bv = 11;
					for (Map.Entry<String, Integer> en : by.entrySet()) if (en.getValue() > bv) { bv = en.getValue(); best = en.getKey(); }
					g.cb.p.protect = g.run.pp >= 5 ? best : null;
					for (int i = 0; i < 3; i++) if (g.run.potions[i] != null && !"escape_flare".equals(g.run.potions[i]) && rng.nextDouble() < .3 && g.cb != null) g.usePotion(i);
					if (g.cb == null || g.cb.over) break;
					for (int guard = 0; guard < 30 && g.cb != null && !g.cb.over; guard++)
					{
						List<Card> h = g.cb.hand;
						List<Integer> ok = new ArrayList<>();
						for (int i = 0; i < h.size(); i++) if (g.playableReason(h.get(i)) == null) ok.add(i);
						if (ok.isEmpty() || rng.nextDouble() < .05) break;
						int idx = ok.get(rng.nextInt(ok.size()));
						List<Enemy> al = g.alive();
						Enemy w = al.isEmpty() ? null : al.get(rng.nextInt(al.size()));
						g.playCard(idx, w == null ? -1 : g.cb.enemies.indexOf(w));
						out.println(state(g));
					}
					if (g.cb != null && !g.cb.over && "combat".equals(g.screen)) g.endTurn();
					break;
				}
				case "reward":
				{
					for (int i = 0; i < g.rewards.size(); i++) { Engine.RewardItem it = g.rewards.get(i); if (!it.done && !"card".equals(it.k) && !"boss".equals(it.k)) g.takeReward(i); }
					boolean any = false;
					for (int i = 0; i < g.rewards.size(); i++)
					{
						Engine.RewardItem it = g.rewards.get(i);
						if (it.done) continue;
						if ("card".equals(it.k) && rng.nextDouble() < .8) { g.takeReward(i); any = true; break; }
						if ("boss".equals(it.k)) { g.takeBossRelic(it, it.ids.get(rng.nextInt(it.ids.size()))); any = true; break; }
					}
					if (!any) g.rewardsDone();
					break;
				}
				case "shop":
					for (int i = 0; i < g.shop.cards.size(); i++) if (rng.nextDouble() < .3) g.buy("c", i);
					for (int i = 0; i < g.shop.relics.size(); i++) if (rng.nextDouble() < .3) g.buy("r", i);
					for (int i = 0; i < g.shop.pots.size(); i++) if (rng.nextDouble() < .3) g.buy("p", i);
					g.buyRemove();
					if (g.picker != null) g.pickCard(g.picker.cards.get(0));
					g.goMap();
					break;
				case "rest":
					if (g.restDone != null) { g.goMap(); break; }
					if (g.run.hp < g.run.maxHp * .5) g.cook(); else if (g.run.pp < 20) g.altar(); else g.smith();
					if (g.picker != null) g.pickCard(g.picker.cards.get(0));
					if (g.restDone == null) g.cook();
					break;
				case "event":
				{
					if (g.ev.res != null) { g.goMap(); break; }
					int k = rng.nextInt(g.ev.opts.size());
					if (g.ev.opts.get(k).disabled()) k = (k + 1) % g.ev.opts.size();
					g.chooseEvent(k);
					if (g.picker == null && g.ev.res == null && "event".equals(g.screen)) g.ev.res = "(stuck guard)";
					break;
				}
				case "treasure":
					if (!g.treasureOpen) g.openCasket(); else g.goMap();
					break;
				default:
					throw new IllegalStateException("stuck on " + s);
			}
			g.clogSync();
			for (String t : g.drainLaterToasts()) out.println("  later " + t);
		}
		return "timeout";
	}
}
