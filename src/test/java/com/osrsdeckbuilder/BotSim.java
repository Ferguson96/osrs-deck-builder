package com.osrsdeckbuilder;

import com.google.gson.Gson;
import com.osrsdeckbuilder.game.Card;
import com.osrsdeckbuilder.game.Defs;
import com.osrsdeckbuilder.game.Enemy;
import com.osrsdeckbuilder.game.Engine;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;

/** Plays full runs with a simple bot (same policy as the web version's test harness). */
public class BotSim
{
	static class Mem implements Engine.Store
	{
		final Map<String, String> m = new HashMap<>();
		public String get(String k) { return m.get(k); }
		public void set(String k, String v) { m.put(k, v); }
		public void del(String k) { m.remove(k); }
	}

	public static void main(String[] a)
	{
		int n = a.length > 0 ? Integer.parseInt(a[0]) : 30;
		if (a.length > 2) Engine.ENERGY_CAP = Integer.parseInt(a[2]);
		Random rng = new Random(a.length > 1 ? Long.parseLong(a[1]) : 7);
		Map<String, Integer> killers = new TreeMap<>();
		for (String cls : new String[]{"W", "R", "M"})
		{
			int wins = 0, actSum = 0, floorSum = 0;
			for (int i = 0; i < n; i++)
			{
				Engine g = new Engine(new Mem(), new Gson(), rng);
				String[] last = {""};
				String res = play(g, cls, rng, last);
				if ("win".equals(res)) wins++; else killers.merge(last[0], 1, Integer::sum);
				actSum += g.run.act; floorSum += g.run.floor;
			}
			System.out.printf("%s wins %d / %d avgAct %.2f avgFloor %.1f%n", cls, wins, n, actSum / (double) n, floorSum / (double) n);
		}
		killers.entrySet().stream().sorted((x, y) -> y.getValue() - x.getValue()).limit(12).forEach(e -> System.out.println("  died to " + e.getKey() + ": " + e.getValue()));
	}

	static String play(Engine g, String cls, Random rng, String[] last)
	{
		g.newRun(cls, 0, null);
		for (int steps = 0; steps < 6000; steps++)
		{
			String s = g.screen;
			if ("over".equals(s) || "win".equals(s)) return s;
			if (g.picker != null) { g.pickCard(g.picker.cards.isEmpty() ? null : g.picker.cards.get(0)); continue; }
			switch (s)
			{
				case "map":
				{
					List<String> av = g.availNodes();
					g.enterNode(av.get(rng.nextInt(av.size())));
					break;
				}
				case "combat":
				{
					StringBuilder sb = new StringBuilder();
					for (Enemy e : g.cb.enemies) if (!e.minion) sb.append(sb.length() > 0 ? "+" : "").append(e.id);
					last[0] = sb.toString();
					Map<String, Integer> by = new HashMap<>();
					for (Enemy e : g.alive())
					{
						Defs.Move mv = e.def.moves.get(e.intent);
						if (mv == null || e.has("stun")) continue;
						for (Defs.Fx f : mv.fx) if ("atk".equals(f.a) && ("melee".equals(f.st) || "ranged".equals(f.st) || "magic".equals(f.st))) by.merge(f.st, (f.d + e.s("str")) * f.h, Integer::sum);
					}
					String best = null; int bv = 11;
					for (Map.Entry<String, Integer> en : by.entrySet()) if (en.getValue() > bv) { bv = en.getValue(); best = en.getKey(); }
					g.cb.p.protect = g.run.pp >= 5 ? best : null;
					for (int i = 0; i < 3; i++) if (g.run.potions[i] != null && !"teletab".equals(g.run.potions[i]) && rng.nextDouble() < .3 && g.cb != null) g.usePotion(i);
					if (g.cb == null || g.cb.over) break;
					for (int guard = 0; guard < 30 && g.cb != null && !g.cb.over; guard++)
					{
						List<Card> h = g.cb.hand;
						int idx = -1;
						for (int i = 0; i < h.size(); i++) if (g.playableReason(h.get(i)) == null) { idx = i; if ("pow".equals(h.get(i).def().t)) break; }
						if (idx < 0) break;
						Enemy w = null;
						for (Enemy e : g.alive()) if (w == null || e.hp <= w.hp) w = e;
						g.playCard(idx, w == null ? -1 : g.cb.enemies.indexOf(w));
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
						if ("card".equals(it.k)) { g.takeReward(i); any = true; break; }
						if ("boss".equals(it.k)) { g.takeBossRelic(it, it.ids.get(0)); any = true; break; }
					}
					if (!any) g.rewardsDone();
					break;
				}
				case "shop":
					for (int i = 0; i < g.shop.cards.size(); i++) if (rng.nextDouble() < .3) g.buy("c", i);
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
		}
		return "timeout";
	}
}
