// Mirror of src/test/java/com/wildbound/ParityTrace.java on the JavaScript port of the rules.
// Usage: node web/test/parity.mjs seed runs   (prints the same trace as the Java harness)
import { JRandom, LinkedHashMap } from "../src/java.js";
import { Engine } from "../src/game/engine.js";

const lines = [];
const out = (s) => lines.push(s);
const jstr = (v) => (v == null ? "null" : String(v));
const jlist = (a) => "[" + a.map(jstr).join(", ") + "]";
const jtree = (m) => "{" + [...m.keys()].sort().map(k => k + "=" + jstr(m.get(k))).join(", ") + "}";

function state(g)
{
	let s = g.screen;
	const r = g.run;
	if (r != null)
	{
		s += ` a${r.act} f${r.floor} hp${r.hp}/${r.maxHp} g${r.gold} pp${r.pp}`;
		s += " deck[" + r.deck.map(c => c.id + (c.up ? "+" : "") + " ").join("") + "]";
		s += " rel" + jlist(r.relics) + " pot[" + jstr(r.potions[0]) + "," + jstr(r.potions[1]) + "," + jstr(r.potions[2]) + "]";
	}
	const cb = g.cb;
	if (cb != null)
	{
		s += ` | t${cb.turn} e${cb.p.energy} sp${cb.p.spec} rn${cb.p.runes} pr${jstr(cb.p.protect)} blk${cb.p.block} pst${jtree(cb.p.st)}`;
		s += " hand[" + cb.hand.map(c => c.id + (c.up ? "+" : "") + " ").join("") + "]";
		s += ` dr${cb.draw.length} di${cb.disc.length} ex${cb.exh.length}`;
		for (const e of cb.enemies)
			s += ` {${e.id} ${e.hp}/${e.max} b${e.block} i${jstr(e.intent)}${e.dead ? " dead" : ""} ${jtree(e.st)}}`;
	}
	return s;
}

function play(g, cls, wild, tough, rng)
{
	g.newRun(cls, wild, null);
	if (tough) { g.run.maxHp = 900; g.run.hp = 900; }
	for (let steps = 0; steps < 4000; steps++)
	{
		const s = g.screen;
		out(state(g));
		if (s === "over" || s === "win") return s;
		if (g.picker != null) { g.pickCard(g.picker.cards.length === 0 ? null : g.picker.cards[rng.nextInt(g.picker.cards.length)]); continue; }
		switch (s)
		{
			case "map":
			{
				if (steps % 7 === 3) { g.run = null; out("RELOAD " + g.continueRun()); }
				const av = g.availNodes();
				g.enterNode(av[rng.nextInt(av.length)]);
				break;
			}
			case "combat":
			{
				const by = LinkedHashMap();
				for (const e of g.alive())
				{
					const mv = e.def.moves.get(e.intent);
					if (mv == null || e.has("stun")) continue;
					for (const f of mv.fx) if (f.a === "atk" && (f.st === "melee" || f.st === "ranged" || f.st === "magic")) by.merge(f.st, (f.d + e.s("str")) * f.h, (a, b) => a + b);
				}
				let best = null, bv = 11;
				for (const [k, v] of by) if (v > bv) { bv = v; best = k; }
				g.cb.p.protect = g.run.pp >= 5 ? best : null;
				for (let i = 0; i < 3; i++) if (g.run.potions[i] != null && g.run.potions[i] !== "escape_flare" && rng.nextDouble() < .3 && g.cb != null) g.usePotion(i);
				if (g.cb == null || g.cb.over) break;
				for (let guard = 0; guard < 30 && g.cb != null && !g.cb.over; guard++)
				{
					const h = g.cb.hand;
					const ok = [];
					for (let i = 0; i < h.length; i++) if (g.playableReason(h[i]) == null) ok.push(i);
					if (ok.length === 0 || rng.nextDouble() < .05) break;
					const idx = ok[rng.nextInt(ok.length)];
					const al = g.alive();
					const w = al.length === 0 ? null : al[rng.nextInt(al.length)];
					g.playCard(idx, w == null ? -1 : g.cb.enemies.indexOf(w));
					out(state(g));
				}
				if (g.cb != null && !g.cb.over && g.screen === "combat") g.endTurn();
				break;
			}
			case "reward":
			{
				for (let i = 0; i < g.rewards.length; i++) { const it = g.rewards[i]; if (!it.done && it.k !== "card" && it.k !== "boss") g.takeReward(i); }
				let any = false;
				for (let i = 0; i < g.rewards.length; i++)
				{
					const it = g.rewards[i];
					if (it.done) continue;
					if (it.k === "card" && rng.nextDouble() < .8) { g.takeReward(i); any = true; break; }
					if (it.k === "boss") { g.takeBossRelic(it, it.ids[rng.nextInt(it.ids.length)]); any = true; break; }
				}
				if (!any) g.rewardsDone();
				break;
			}
			case "shop":
				for (let i = 0; i < g.shop.cards.length; i++) if (rng.nextDouble() < .3) g.buy("c", i);
				for (let i = 0; i < g.shop.relics.length; i++) if (rng.nextDouble() < .3) g.buy("r", i);
				for (let i = 0; i < g.shop.pots.length; i++) if (rng.nextDouble() < .3) g.buy("p", i);
				g.buyRemove();
				if (g.picker != null) g.pickCard(g.picker.cards[0]);
				g.goMap();
				break;
			case "rest":
				if (g.restDone != null) { g.goMap(); break; }
				if (g.run.hp < g.run.maxHp * .5) g.cook(); else if (g.run.pp < 20) g.altar(); else g.smith();
				if (g.picker != null) g.pickCard(g.picker.cards[0]);
				if (g.restDone == null) g.cook();
				break;
			case "event":
			{
				if (g.ev.res != null) { g.goMap(); break; }
				let k = rng.nextInt(g.ev.opts.length);
				if (g.ev.opts[k].disabled()) k = (k + 1) % g.ev.opts.length;
				g.chooseEvent(k);
				if (g.picker == null && g.ev.res == null && g.screen === "event") g.ev.res = "(stuck guard)";
				break;
			}
			case "treasure":
				if (!g.treasureOpen) g.openCasket(); else g.goMap();
				break;
			default:
				throw new Error("stuck on " + s);
		}
		g.clogSync();
		for (const t of g.drainLaterToasts()) out("  later " + t);
	}
	return "timeout";
}

export function trace(seed, runs)
{
	lines.length = 0;
	const rng = new JRandom(BigInt(seed));
	const m = new Map();
	const store = { get: k => (m.has(k) ? m.get(k) : null), set: (k, v) => m.set(k, v), del: k => m.delete(k) };
	const cls = ["W", "R", "M"];
	for (let i = 0; i < runs; i++)
	{
		const g = new Engine(store, rng);
		g.ui = { toast: t => out("  toast " + t), fx: (target, text, kind) => out(`  fx ${target} ${text} ${kind}`) };
		const c = cls[i % 3];
		const wild = i % 6, tough = i % 2 === 1;
		out(`RUN ${i} ${c} wild ${wild}${tough ? " tough" : ""}`);
		const res = play(g, c, wild, tough, rng);
		out(`END ${res} act ${g.run.act} floor ${g.run.floor}`);
		out("META " + Engine.summary(g.meta()));
	}
	return lines.join("\n") + "\n";
}

if (process.argv[1] && process.argv[1].endsWith("parity.mjs"))
	process.stdout.write(trace(process.argv[2] || "1", Number(process.argv[3] || 6)));
