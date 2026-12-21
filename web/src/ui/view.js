// The whole game UI for the web, rebuilt from engine state after every action. A port of the
// desktop game's GameView: same screens, same texts, laid out for touch screens.
import * as Audio from "../audio.js";
import { Engine } from "../game/engine.js";
import { Card } from "../game/model.js";
import * as Progress from "../game/progress.js";
import { ACTS, ACT_N, CARDS, CLASSES, EN, MEGA, PETS, PET_RATE, POTS, RELICS, WILD } from "../game/defs.js";
import { C, clean, emojiUrl, imgEl, relicIcon, petIcon, creatureIcon, hex } from "./assets.js";
import * as T from "./tiles.js";

function el(tag, cls, text)
{
	const e = document.createElement(tag);
	if (cls) e.className = cls;
	if (text != null) e.textContent = text;
	return e;
}

function icon(emojiChar, size) { return imgEl(emojiUrl(emojiChar), size); }

const DECK_ORDER = (a, b) => (a.def().t < b.def().t ? -1 : a.def().t > b.def().t ? 1 : a.def().n < b.def().n ? -1 : a.def().n > b.def().n ? 1 : 0);
function sorted(l) { return [...l].sort(DECK_ORDER); }

export class View
{
	constructor(eng, root)
	{
		this.g = eng;
		this.root = root;
		eng.ui = this;
		this.floats = new Map();
		this.log = [];
		this.toastQ = [];
		this.toastEl = document.getElementById("toast");
		this.toastUntil = 0;
		this.fxStagger = 0;
		this.uiScreen = null;
		this.modal = null;
		this.selIdx = null;
		this.err = null;
		this.clsSel = null;
		this.wildSel = 0;
		this.petSel = null;
		this.clogTab = 0; this.clogEntry = 0; this.clogSlot = null;
		this.caTab = "over"; this.caTier = "all"; this.caStatus = "all";
		this.importMeta = null; this.importErr = null; this.importText = "";
		this.bossItem = null;
		this.playerActing = false;
		this.lastScreen = null;
		this.lastCombatKind = null;
		this.deadSeen = new Set();
		this.lastRendered = null;
		this.lastW = 0;
		window.addEventListener("resize", () => { if (Math.abs(this.root.clientWidth - this.lastW) > 30) this.rebuild(); });
		this.rebuild();
	}

	// ===================== engine listener =====================
	toast(text)
	{
		this.toastQ.push(text);
		this.addLog(clean(text));
	}

	fx(target, text, kind)
	{
		const now = Date.now();
		if (this.fxStagger < now) this.fxStagger = now;
		if (!this.floats.has(target)) this.floats.set(target, []);
		this.floats.get(target).push({ text, kind, t0: this.fxStagger });
		Audio.play(View.fxSound(target, text, kind), this.fxStagger - now);
		if (target.startsWith("en") && (kind === "hit" || kind === "miss") && this.g.cb != null && this.playerActing)
		{
			if (!this.floats.has("hero")) this.floats.set("hero", []);
			const h = this.floats.get("hero");
			const recent = h.some(f => f.kind === "atk" && this.fxStagger - f.t0 < 300);
			if (!recent) h.push({ text: "", kind: "atk", t0: Math.max(now, this.fxStagger - 160) });
		}
		this.fxStagger += 90;
		if (kind === "mv" && target.startsWith("en") && this.g.cb != null)
		{
			for (const e of this.g.cb.enemies) if ("en" + e.uid === target) { this.addLog(clean(e.n) + ": " + clean(text)); break; }
		}
	}

	static fxSound(target, text, kind)
	{
		const hero = target === "hero";
		switch (kind)
		{
			case "hit": return hero ? "hurt" : "hit";
			case "miss": return text.includes("🛡") || (hero && text === "0") ? "block" : "whiff";
			case "blk": return "shield";
			case "heal": return "heal";
			case "pp": return text.includes("-") ? "drain" : "bond";
			case "stx": return "debuff";
			case "mv": return hero ? null : "whoosh";
			default: return null;
		}
	}

	addLog(s)
	{
		if (!s) return;
		this.log.push(s);
		while (this.log.length > 8) this.log.shift();
		if (this.logEl) this.paintLog();
	}

	/** Called every animation frame. */
	tick()
	{
		const now = Date.now();
		for (const l of this.floats.values()) for (let i = l.length - 1; i >= 0; i--) if (now - l[i].t0 > 1200) l.splice(i, 1);
		if (this.toastEl.classList.contains("show") && now > this.toastUntil) this.toastEl.classList.remove("show");
		if (!this.toastEl.classList.contains("show") && this.toastQ.length && now > this.toastUntil + 180)
		{
			this.toastEl.textContent = clean(this.toastQ.shift());
			this.toastEl.classList.add("show");
			this.toastUntil = now + 2600;
		}
	}

	// ===================== actions =====================
	act(fn)
	{
		this.err = null;
		const g = this.g;
		const gold0 = g.run ? g.run.gold : -1, hp0 = g.run ? g.run.hp : -1;
		const pick0 = g.picker ? g.picker.mode : null, scr0 = g.screen;
		try { fn(); }
		catch (ex) { console.error(ex); this.err = "Something went wrong: " + (ex && ex.message ? ex.message : ex); }
		this.actSounds(gold0, hp0, pick0, scr0);
		try { g.clogSync(); } catch (ex) { console.error(ex); }
		for (const t of g.drainLaterToasts()) this.toast(t);
		this.rebuild();
	}

	actSounds(gold0, hp0, pick0, scr0)
	{
		const g = this.g;
		if (g.run && gold0 >= 0 && g.run.gold !== gold0) Audio.play("coin");
		if (g.run && hp0 >= 0 && g.run.hp > hp0 && g.cb == null && g.screen === scr0) Audio.play("heal");
		if (pick0 === "upgrade" && g.picker == null) Audio.play("upgrade");
		if (scr0 === "map" && g.screen !== "map" && g.run) Audio.play("step");
	}

	screenAudio(s)
	{
		const g = this.g;
		if (g.cb) this.lastCombatKind = g.cb.kind;
		if (s !== this.lastScreen)
		{
			if (s === "reward" && this.lastScreen === "combat")
			{
				const after = Math.max(0, this.fxStagger - Date.now());
				Audio.play("defeat", after);
				Audio.play(this.lastCombatKind === "boss" ? "fanfare" : "victory", after + 380);
				if (g.rewards && g.rewards.some(it => it.k === "pet")) Audio.play("hatch", after + 2600);
			}
			else if (s === "over") Audio.play("lose");
			else if (s === "win") Audio.play("win");
			if (s === "combat") this.deadSeen.clear();
			this.lastScreen = s;
		}
		if (s === "combat" && g.cb)
		{
			for (const e of g.cb.enemies)
				if (e.dead && !this.deadSeen.has(e.uid)) { this.deadSeen.add(e.uid); Audio.play("defeat", Math.max(0, this.fxStagger - Date.now())); }
		}
		const act = g.run ? Math.max(1, Math.min(5, g.run.act)) : 1;
		let track;
		switch (s)
		{
			case "map": case "reward": case "event": case "treasure": track = "map" + act; break;
			case "combat": track = g.cb && g.cb.kind === "boss" ? "boss" + act : "battle" + act; break;
			case "shop": case "rest": track = "camp"; break;
			case "over": track = null; break;
			case "how": case "clog": case "ca": case "settings": track = g.run == null ? "title" : "keep"; break;
			default: track = "title";
		}
		if (track !== "keep") Audio.music(track);
		if (s === "map") { Audio.prepare("battle" + act); Audio.prepare("camp"); }
		else if (s === "title" || s === "class") Audio.prepare("map1");
		else if (s === "combat") Audio.prepare("map" + act);
	}

	screen() { return this.uiScreen != null ? this.uiScreen : this.g.screen; }
	W() { return Math.max(260, Math.min(this.root.clientWidth, 620) - 16); }
	narrow() { return this.W() < 440; }

	rebuild()
	{
		const g = this.g;
		this.lastW = this.root.clientWidth;
		const s = this.screen();
		const key = s + "|" + (this.modal || "") + "|" + (g.picker ? "p" : "") + "|" + (this.bossItem ? "b" : "");
		const keepScroll = key === this.lastRendered;
		const y = window.scrollY;
		this.root.textContent = "";
		this.logEl = null;
		this.screenAudio(s);
		if (g.picker) this.pickerModal();
		else if (this.bossItem) this.bossModal();
		else if (this.modal) this.modalView();
		else
		{
			switch (s)
			{
				case "title": this.title(); break;
				case "class": this.classScreen(); break;
				case "how": this.how(); break;
				case "settings": this.settings(); break;
				case "clog": this.clog(); break;
				case "ca": this.ca(); break;
				case "map": this.topBar(); this.map(); break;
				case "combat": if (g.cb) { this.topBar(); this.combat(); } else { g.screen = "map"; this.topBar(); this.map(); } break;
				case "reward": this.topBar(); this.reward(); break;
				case "shop": this.topBar(); this.shop(); break;
				case "rest": this.topBar(); this.rest(); break;
				case "event": this.topBar(); this.event(); break;
				case "treasure": this.topBar(); this.treasure(); break;
				case "over": this.over(false); break;
				case "win": this.over(true); break;
				default: this.title();
			}
		}
		if (this.err) this.add(this.para(this.err, C.RED, "small"));
		T.sweepCanvases();
		this.lastRendered = key;
		if (keepScroll) window.scrollTo(0, y);
		else
		{
			window.scrollTo(0, 0);
			// on the map, bring the nodes you can travel to into view
			const mc = s === "map" && !this.modal && !g.picker ? this.root.querySelector("canvas.tap") : null;
			if (mc && mc._focusY != null)
			{
				const top = mc.getBoundingClientRect().top + window.scrollY + mc._focusY;
				if (top > window.innerHeight * .8) window.scrollTo(0, top - window.innerHeight * .6);
			}
		}
	}

	// ===================== building blocks =====================
	add(n) { if (n) this.root.appendChild(n); return n; }

	para(text, color, size = "small")
	{
		const p = el("p", "para " + size);
		p.style.color = color;
		const t = clean(text);
		const lines = t.split("\n");
		lines.forEach((l, i) => { if (i) p.appendChild(document.createElement("br")); p.appendChild(document.createTextNode(l)); });
		return p;
	}

	h(text, ic)
	{
		const e = el("h2", "h");
		if (ic) e.appendChild(ic);
		e.appendChild(document.createTextNode(clean(text)));
		return e;
	}

	btn(text, fn, cls)
	{
		const b = el("button", "btn" + (cls ? " " + cls : ""), clean(text));
		b.type = "button";
		b.addEventListener("click", () => { if (b.disabled) return; Audio.play("tap"); this.act(fn); });
		return b;
	}

	row(...cs)
	{
		const r = el("div", "row");
		for (const c of cs) if (c) r.appendChild(c);
		return r;
	}

	/** A full-width option button with an icon, a title and a smaller description. */
	option(ic, title, desc, enabled, fn)
	{
		const b = el("button", "opt");
		b.type = "button";
		if (ic) { ic.classList.add("opt-ic"); b.appendChild(ic); }
		const tx = el("span", "opt-tx");
		tx.appendChild(el("b", null, clean(title)));
		if (desc)
		{
			const d = el("span", "opt-d");
			clean(desc).split("\n").forEach((l, i) => { if (i) d.appendChild(document.createElement("br")); d.appendChild(document.createTextNode(l)); });
			tx.appendChild(d);
		}
		b.appendChild(tx);
		b.disabled = !enabled;
		b.addEventListener("click", () => { if (b.disabled) return; Audio.play("tap"); this.act(fn); });
		return b;
	}

	// ===================== top bar =====================
	topBar()
	{
		const r = this.g.run;
		if (!r) return;
		const bar = el("div", "topbar");
		const l1 = el("div", "tb-row");
		l1.append(this.stat("❤️", Math.max(0, r.hp) + "/" + r.maxHp, "#ff7070"), this.stat("💞", r.pp + "/" + r.maxPP, C.CYAN), this.stat("🪙", String(r.gold), C.YELLOW));
		l1.appendChild(el("span", "tb-floor", "Act " + r.act + " · floor " + r.floor));
		bar.appendChild(l1);
		const l2 = el("div", "tb-row");
		for (let i = 0; i < r.potions.length; i++)
		{
			const p = r.potions[i];
			const b = el("button", "slot");
			b.type = "button";
			if (p) { b.appendChild(imgEl(emojiUrl(POTS.get(p).em), 24)); b.title = POTS.get(p).n; b.setAttribute("aria-label", POTS.get(p).n); }
			else b.setAttribute("aria-label", "Empty supply slot");
			b.addEventListener("click", () => { if (r.potions[i] != null) { Audio.play("tap"); this.modal = "potion"; this.modalIdx = i; this.rebuild(); } });
			l2.appendChild(b);
		}
		l2.appendChild(this.btn("Deck " + r.deck.length, () => { this.modal = "deck"; }, "sm"));
		l2.appendChild(this.btn("Menu", () => { this.modal = "menu"; }, "sm"));
		bar.appendChild(l2);
		if (r.relics.length)
		{
			const l3 = el("div", "tb-row relics");
			for (const id of r.relics)
			{
				const rd = RELICS.get(id);
				if (!rd) continue;
				const b = el("button", "slot rel");
				b.type = "button";
				b.title = rd.n;
				b.setAttribute("aria-label", rd.n);
				const ic = relicIcon(id, 22);
				if (ic) b.appendChild(ic);
				b.addEventListener("click", () => { Audio.play("tap"); this.modal = "info"; this.modalTitle = rd.n; this.modalBody = rd.x; this.modalImg = () => relicIcon(id, 34); this.rebuild(); });
				l3.appendChild(b);
			}
			bar.appendChild(l3);
		}
		this.add(bar);
	}

	stat(em, text, color)
	{
		const s = el("span", "stat");
		s.appendChild(icon(em, 17));
		const t = el("span", null, text);
		t.style.color = color;
		s.appendChild(t);
		return s;
	}

	// ===================== title / class / how =====================
	title()
	{
		const g = this.g, m = g.meta();
		this.add(el("h1", "title", "Wildbound"));
		this.add(el("p", "subtitle", "A creature-taming deckbuilder roguelike"));
		const strip = T.creatureStrip(["hero_R", "hero_W", "hero_M"], this.narrow() ? 76 : 96, this.W());
		this.add(el("div", "center")).appendChild(strip);
		const save = g.hasSave() ? g.peekSave() : null;
		if (save && save.cls) this.add(this.option(creatureIcon("hero_" + save.cls, 30), "Continue run", CLASSES.get(save.cls).n + ", Act " + save.act + ", floor " + save.floor, true, () => { if (!g.continueRun()) this.err = "That save could not be loaded."; }));
		this.add(this.option(icon("⚔️", 28), "New journey", "Pick a partner and a Feral Rank.", true, () => { this.uiScreen = "class"; this.clsSel = null; }));
		this.add(this.option(icon("📖", 28), "Field Journal", null, true, () => { this.uiScreen = "clog"; this.clogSlot = null; }));
		this.add(this.option(icon("🏆", 28), "Tamer Trials", Progress.points(m) + "/" + Progress.maxPoints() + " points", true, () => { this.uiScreen = "ca"; }));
		this.add(this.option(icon("❓", 28), "How to play", null, true, () => { this.uiScreen = "how"; }));
		this.add(this.option(imgEl("assets/ui/gear.png", 28), "Settings", "Music and sound effect volume.", true, () => { this.uiScreen = "settings"; }));
		this.add(this.row(this.btn("Export save", () => { this.modal = "export"; }), this.btn("Import save", () => { this.modal = "import"; this.importMeta = null; this.importErr = null; this.importText = ""; })));
		let got = 0;
		for (const b of PETS.keySet()) if (m.pet(b) > 0) got++;
		this.add(this.para("Hatchlings: " + got + "/" + PETS.size(), C.TEXT));
		for (const c of CLASSES.values())
		{
			const perm = m.vrare.get(c.id).length === 0 ? "" : " · Permanent: " + View.vrList(m.vrare.get(c.id));
			this.add(this.para(c.n + " (" + c.partner + "): Feral Rank " + m.wildOf(c.id) + "/5 unlocked, " + m.winsOf(c.id) + " win" + (m.winsOf(c.id) === 1 ? "" : "s") + perm, C.DIM));
		}
		if (!window.matchMedia("(display-mode: standalone)").matches && /iPhone|iPad|iPod/.test(navigator.userAgent))
			this.add(this.para("Tip: tap Share, then Add to Home Screen, to play Wildbound full-screen like an app (it works offline too).", C.DIM, "tiny"));
	}

	static vrList(ids)
	{
		const c = new Map();
		for (const id of ids) c.set(id, (c.get(id) || 0) + 1);
		return [...c].map(([k, v]) => CARDS.get(k).n + (v > 1 ? " x" + v : "")).join(", ");
	}

	classScreen()
	{
		const g = this.g, m = g.meta();
		this.add(this.h("Choose your partner"));
		for (const c of CLASSES.values())
		{
			const d = c.partner + ", the " + c.kind + ". " + c.blurb + "\n" + c.hp + " HP · starts with " + RELICS.get(c.relic).n + "\nFeral Rank " + m.wildOf(c.id) + "/5 unlocked · " + m.winsOf(c.id) + " wins"
				+ (m.vrare.get(c.id).length === 0 ? "" : "\nPermanent cards: " + View.vrList(m.vrare.get(c.id)));
			const b = this.option(creatureIcon("hero_" + c.id, 52), c.n, d, true, () => { this.clsSel = c.id; this.wildSel = m.wildOf(c.id); });
			if (c.id === this.clsSel) b.classList.add("on");
			this.add(b);
		}
		const top = this.clsSel == null ? 0 : m.wildOf(this.clsSel);
		this.wildSel = Math.min(this.wildSel, top);
		this.add(this.h("Feral Rank"));
		const wl = el("div", "row");
		for (let i = 0; i <= 5; i++)
		{
			const lock = this.clsSel == null || i > top;
			const b = this.btn(lock ? "-" : String(i), () => { this.wildSel = i; }, "rank");
			b.disabled = lock;
			b.title = lock ? "Locked" : "Feral Rank " + i;
			if (i === this.wildSel && !lock) b.classList.add("on");
			wl.appendChild(b);
		}
		this.add(wl);
		let wt = "";
		if (this.clsSel == null) wt = "Pick a partner to see its Feral Ranks.";
		else
		{
			for (let i = 1; i <= this.wildSel; i++) wt += "- " + WILD[i] + "\n";
			wt += "- " + (10 + this.wildSel) + " floors per act.\n";
			wt += top < 5 ? "Clear all 5 acts as the " + CLASSES.get(this.clsSel).n + " on Feral Rank " + top + " to unlock rank " + (top + 1) + "." : "Every Feral Rank is unlocked for this partner.";
		}
		this.add(this.para(wt, C.DIM));
		const owned = PETS.keySet().filter(b => m.pet(b) > 0);
		if (owned.length)
		{
			if (this.petSel == null || (this.petSel !== "" && !owned.includes(this.petSel))) this.petSel = m.petSel != null && owned.includes(m.petSel) ? m.petSel : owned[0];
			this.add(this.h("Hatchling buddy"));
			const pp = el("div", "row");
			for (const b of owned)
			{
				const pb = this.btn(this.narrow() ? "" : PETS.get(b), () => { this.petSel = b; m.petSel = b; g.saveMeta(); }, "pet");
				pb.prepend(petIcon(b, 32));
				pb.title = PETS.get(b);
				pb.setAttribute("aria-label", PETS.get(b));
				if (b === this.petSel) pb.classList.add("on");
				pp.appendChild(pb);
			}
			const none = this.btn("None", () => { this.petSel = ""; m.petSel = ""; g.saveMeta(); });
			if (this.petSel === "") none.classList.add("on");
			pp.appendChild(none);
			this.add(pp);
		}
		const go = this.btn("Begin", () => { this.uiScreen = null; g.newRun(this.clsSel, this.wildSel, this.petSel == null || this.petSel === "" ? null : this.petSel); }, "go");
		go.disabled = this.clsSel == null;
		this.add(this.row(this.btn("Back", () => { this.uiScreen = "title"; }), go));
	}

	// ===================== settings =====================
	settings()
	{
		this.add(this.h("Settings"));
		if (!window.AudioContext && !window.webkitAudioContext) this.add(this.para("This browser cannot play sound, so the game is silent. Your settings are still saved.", C.DIM));
		this.add(this.para("Sound", C.TEXT, "bold"));
		this.volumeRow("master", "Master volume", "Everything at once.");
		this.volumeRow("music", "Music", "Region, battle and camp themes.");
		this.volumeRow("sfx", "Sound effects", "Cards, hits, coins and jingles.");
		this.add(this.row(this.btn("Reset to defaults", () => Audio.resetVolumes()), this.btn("Back", () => { this.uiScreen = null; })));
	}

	volumeRow(which, title, desc)
	{
		const card = el("div", "vol");
		card.appendChild(imgEl("assets/ui/" + which + ".png", 34));
		const body = el("div", "vol-body");
		const top = el("div", "vol-top");
		const name = el("b", null, title);
		const pct = el("b", "vol-pct");
		const show = (v) => { pct.textContent = v === 0 ? "Off" : v + "%"; pct.style.color = v === 0 ? C.DIM : C.YELLOW; };
		top.append(name, pct);
		body.appendChild(top);
		body.appendChild(el("span", "vol-d", desc));
		const sl = el("input", "slider");
		sl.type = "range"; sl.min = "0"; sl.max = "100"; sl.step = "1";
		sl.value = String(Audio.volume(which));
		sl.setAttribute("aria-label", title);
		const paint = () => sl.style.setProperty("--p", sl.value + "%");
		show(Audio.volume(which)); paint();
		sl.addEventListener("input", () => { Audio.setVolume(which, +sl.value, false); show(+sl.value); paint(); });
		sl.addEventListener("change", () => { Audio.setVolume(which, +sl.value, true); if (which !== "music") Audio.play("coin"); });
		body.appendChild(sl);
		card.appendChild(body);
		this.add(card);
	}

	how()
	{
		this.add(this.h("How to play"));
		const ps = [
			"Goal: journey across five regions (Sunmeadow Isle, Thornwood Wilds, Frostpeak Range, Cinder Caldera and Starfall Spire) with your partner creature and defeat the legendary at the end of each map. The final legendary is Solaris.",
			"Your turn: you get 3 energy and draw 5 cards. Tap a card to select it, then tap it again (or tap an enemy) to play it. Press End turn when done. Block resets every turn.",
			"Intents: each wild creature shows what it will do next: the style icon and the damage it will deal.",
			"Wards: raise a Strike, Shot or Aether ward and every enemy attack of that style deals 0. It stays up and costs 5 Bond every enemy turn. Bond refills at campfires, from supplies and some cards.",
			"Surge: big moves cost Surge. You start each fight at 50%, regain 20% each turn and 15% per defeated enemy.",
			"Motes: the Mystic's strongest spells spend Motes. Gather them with cards like Gather Motes and Moonfire; they last through the fight.",
			"Style weakness: each creature is weak to one style (Strike, Shot or Aether) and takes 30% more from it.",
			"Map: pick your path. Alphas drop charms, campfires heal or train, the Trading Post sells moves, charms and supplies.",
			"Feral Ranks: beat all 5 regions with a partner to unlock the next rank for it. Each rank adds a challenge and a floor per region.",
			"Saving: your progress and your current journey are saved on this device automatically. Use Export save to back them up or move them to the desktop game.",
		];
		for (const p of ps) this.add(this.para(p, C.TEXT));
		this.add(this.row(this.btn("Back", () => { this.uiScreen = null; })));
	}

	// ===================== map =====================
	map()
	{
		const r = this.g.run;
		this.add(this.h("Act " + r.act + ": " + ACTS[r.act][0]));
		this.add(this.para(ACTS[r.act][1] + ". Legendary: " + EN.get(r.boss.get(0)).n + ". Tap a glowing node.", C.DIM));
		this.add(T.mapCanvas(this.g, this.W(), (k) => { Audio.play("tap"); this.act(() => { this.selIdx = null; this.g.enterNode(k); }); }));
		const leg = el("div", "legend");
		for (const t of ["monster", "elite", "event", "rest", "shop", "treasure"])
		{
			const l = el("span", null);
			l.append(icon(T.nodeEmoji(t), 16), document.createTextNode(T.nodeName(t)));
			leg.appendChild(l);
		}
		this.add(leg);
	}

	// ===================== combat =====================
	combat()
	{
		const g = this.g, w = this.W(), nar = this.narrow();
		const en = el("div", "enemies");
		const shown = g.cb.enemies.filter(e => !(e.dead && e.minion)).length;
		// on phones, two enemies per row keeps the hand on screen
		const ew = nar ? (shown >= 2 ? Math.floor((w - 5) / 2) : w) : Math.min(290, Math.floor((w - 6) / 2));
		for (let i = 0; i < g.cb.enemies.length; i++)
		{
			const e = g.cb.enemies[i];
			if (e.dead && e.minion) continue;
			en.appendChild(T.enemyTile(g, e, g.cb.target === i, this.fl("en" + e.uid), ew, nar, () => this.act(() => this.clickEnemy(i))));
		}
		this.add(en);
		this.add(el("div", "center")).appendChild(T.heroTile(g, this.fl("hero"), nar ? w : Math.min(w, 420)));
		const pr = el("div", "row center wards");
		for (const [st, em, nm] of [["melee", "🐾", "Strike"], ["ranged", "🍃", "Shot"], ["magic", "🌙", "Aether"]])
		{
			const on = st === g.cb.p.protect;
			const b = this.btn(nar ? nm : nm + " ward", () => { g.setWard(st); Audio.play("ward"); }, "ward" + (on ? " active" : ""));
			b.prepend(icon(em, 16));
			b.disabled = !(on || g.run.pp >= g.protCost());
			b.title = "Block all " + nm + " attacks (" + g.protCost() + " Bond per enemy turn)";
			pr.appendChild(b);
		}
		this.add(pr);
		let hint;
		if (this.selIdx != null && this.selIdx < g.cb.hand.length)
		{
			const c = g.cb.hand[this.selIdx];
			const why = g.playableReason(c);
			hint = why != null ? why : Engine.ctg(c) === "enemy" ? "Tap it again to play on the highlighted enemy, or tap another enemy." : "Tap it again to play.";
		}
		else hint = "Tap a card to select it. Energy " + g.cb.p.energy + ".";
		this.add(this.para(hint, C.DIM));
		const hand = el("div", nar ? "hand rows" : "hand");
		for (let i = 0; i < g.cb.hand.length; i++)
		{
			const c = g.cb.hand[i];
			const dim = g.playableReason(c) != null;
			const sel = this.selIdx === i;
			const click = () => this.act(() => this.clickCard(i));
			hand.appendChild(nar ? T.cardRow(g, c, w, { sel, dim }, click) : T.cardTile(g, c, { sel, dim, w: 104 }, click));
		}
		this.add(hand);
		const end = this.btn("End turn", () => { this.selIdx = null; Audio.play("turn"); g.endTurn(); }, "go big");
		const br = this.row(end, this.btn("Draw " + g.cb.draw.length, () => { this.modal = "pile:draw"; }, "sm"), this.btn("Discard " + g.cb.disc.length, () => { this.modal = "pile:disc"; }, "sm"));
		if (g.cb.exh.length) br.appendChild(this.btn("Exhausted " + g.cb.exh.length, () => { this.modal = "pile:exh"; }, "sm"));
		br.classList.add("center");
		this.add(br);
		this.logEl = this.add(el("div", "log"));
		this.paintLog();
	}

	fl(target)
	{
		if (!this.floats.has(target)) this.floats.set(target, []);
		return this.floats.get(target);
	}

	paintLog()
	{
		const lines = this.log.slice(-6);
		this.logEl.textContent = "";
		for (const s of lines) this.logEl.appendChild(el("div", null, s));
		if (!lines.length) this.logEl.appendChild(el("div", "dim", "The battle log appears here."));
	}

	clickCard(i)
	{
		const g = this.g;
		if (!g.cb) return;
		if (this.selIdx === i)
		{
			const c = g.cb.hand[i];
			const why = g.playableReason(c);
			if (why != null) { Audio.play("nope"); this.toast(why); return; }
			this.selIdx = null;
			Audio.play("card");
			this.playerActing = true;
			let r;
			try { r = g.playCard(i, -1); } finally { this.playerActing = false; }
			if (r != null) this.toast(r);
		}
		else { this.selIdx = i; Audio.play("tap"); }
	}

	clickEnemy(i)
	{
		const g = this.g;
		if (!g.cb || g.cb.enemies[i].dead) return;
		g.cb.target = i;
		if (this.selIdx != null && this.selIdx < g.cb.hand.length)
		{
			const c = g.cb.hand[this.selIdx];
			if (Engine.ctg(c) === "enemy")
			{
				const why = g.playableReason(c);
				if (why != null) { Audio.play("nope"); this.toast(why); return; }
				const si = this.selIdx;
				this.selIdx = null;
				Audio.play("card");
				this.playerActing = true;
				try { g.playCard(si, i); } finally { this.playerActing = false; }
			}
		}
	}

	// ===================== rewards =====================
	reward()
	{
		const g = this.g;
		this.add(this.h(g.rwKind === "boss" ? "Legendary calmed!" : g.rwKind === "elite" ? "Alpha defeated!" : "Victory!"));
		for (let i = 0; i < g.rewards.length; i++)
		{
			const it = g.rewards[i];
			if (it.done) continue;
			switch (it.k)
			{
				case "gold": this.add(this.option(icon("🪙", 28), it.v + " coins", null, true, () => g.takeReward(i))); break;
				case "relic": if (it.id != null) { const r = RELICS.get(it.id); this.add(this.option(relicIcon(it.id, 28), r.n, r.x, true, () => g.takeReward(i))); } break;
				case "potion": { const p = POTS.get(it.id); this.add(this.option(icon(p.em, 28), p.n, p.x, true, () => g.takeReward(i))); break; }
				case "card": this.add(this.option(icon("🃏", 28), (it.rare ? "Rare drop! " : "") + "Learn a new move", "Choose 1 of 3 cards, or skip.", true, () => g.takeReward(i))); break;
				case "boss": this.add(this.option(icon("👑", 28), "Choose a legendary charm", null, true, () => { this.bossItem = it; })); break;
				case "pet":
					this.add(this.option(petIcon(it.boss, 40), PETS.get(it.boss), "An egg was left behind... and it just hatched! Hatchling added to your Field Journal (1/" + PET_RATE[Math.min(5, g.run.wild)] + " at Feral Rank " + g.run.wild + ").", true, () => { }));
					break;
				case "vrare":
				{
					const c = new Card(0, it.id, false);
					c.perm = true;
					this.add(el("div", "center")).appendChild(T.cardTile(g, c, { big: true }));
					this.add(this.para("Legendary move! " + CARDS.get(it.id).n + " (1/" + PET_RATE[Math.min(5, g.run.wild)] + "). It is now permanent: every future " + CLASSES.get(g.run.cls).n + " run starts with it in the deck.", "#d79bff"));
					break;
				}
				default: break;
			}
		}
		this.add(this.row(this.btn("Proceed", () => g.rewardsDone(), "go")));
	}

	bossModal()
	{
		const g = this.g;
		this.add(this.h("Choose a legendary charm"));
		for (const id of this.bossItem.ids)
		{
			const r = RELICS.get(id);
			this.add(this.option(relicIcon(id, 28), r.n, r.x, true, () => { g.takeBossRelic(this.bossItem, id); this.bossItem = null; }));
		}
		this.add(this.row(this.btn("Cancel", () => { this.bossItem = null; })));
	}

	pickerModal()
	{
		const g = this.g, p = g.picker;
		this.add(this.h(p.title));
		if (p.mode === "upgrade") this.add(this.para("Showing upgraded versions.", C.DIM));
		const grid = el("div", "grid");
		const cs = p.mode === "take" ? p.cards : sorted(p.cards);
		const cw = this.cardW();
		for (const c of cs)
		{
			let show = c;
			if (p.mode === "upgrade") { show = new Card(c.uid, c.id, true); show.perm = c.perm; }
			grid.appendChild(T.cardTile(g, show, { w: cw }, () => this.act(() => g.pickCard(c))));
		}
		this.add(grid);
		if (!p.noCancel) this.add(this.row(this.btn(p.mode === "take" ? "Skip" : "Cancel", () => g.cancelPicker())));
	}

	/** Card width for grids: three across on a phone. */
	cardW() { return Math.min(120, Math.floor((this.W() - 12) / 3)); }

	// ===================== shop / rest / event / treasure =====================
	shop()
	{
		const g = this.g, s = g.shop;
		this.add(this.h("Trading Post"));
		this.add(this.para("You have " + g.run.gold + " coins.", C.YELLOW));
		const cards = el("div", "grid");
		const cw = this.cardW();
		for (let i = 0; i < s.cards.length; i++)
		{
			const it = s.cards[i];
			cards.appendChild(T.cardTile(g, it.c, { w: cw, dim: it.sold || g.run.gold < it.p, price: String(it.p), sale: it.sale, sold: it.sold }, () => this.act(() => { const e = g.buy("c", i); if (e != null) this.toast(e); })));
		}
		this.add(cards);
		this.add(this.h("Charms"));
		for (let i = 0; i < s.relics.length; i++)
		{
			const it = s.relics[i], r = RELICS.get(it.id);
			this.add(this.option(relicIcon(it.id, 28), r.n + (it.sold ? " (sold)" : ", " + it.p + " coins"), r.x, !it.sold, () => { const e = g.buy("r", i); if (e != null) this.toast(e); }));
		}
		this.add(this.h("Supplies"));
		for (let i = 0; i < s.pots.length; i++)
		{
			const it = s.pots[i], p = POTS.get(it.id);
			this.add(this.option(icon(p.em, 28), p.n + (it.sold ? " (sold)" : ", " + it.p + " coins"), p.x, !it.sold, () => { const e = g.buy("p", i); if (e != null) this.toast(e); }));
		}
		this.add(this.option(icon("🧹", 28), s.removed ? "Move forgotten" : "Forget a move, " + s.removeCost + " coins", "Remove a card to thin your deck.", !s.removed, () => { const e = g.buyRemove(); if (e != null) this.toast(e); }));
		this.add(this.row(this.btn("Leave", () => g.goMap())));
	}

	rest()
	{
		const g = this.g;
		this.add(this.h("Campfire"));
		if (g.restDone != null)
		{
			this.add(this.para(g.restDone, C.TEXT, "normal"));
			this.add(this.row(this.btn("Continue", () => g.goMap(), "go")));
			return;
		}
		const heal = g.has("thorn_crown") ? Math.trunc(g.cookHeal() * .75) : g.cookHeal();
		this.add(this.option(icon("🍲", 28), "Cook & rest", "Heal " + heal + " HP.", true, () => g.cook()));
		this.add(this.option(icon("🥋", 28), "Train", "Upgrade a card with your partner.", g.run.deck.some(c => Engine.canUpgrade(c)), () => g.smith()));
		this.add(this.option(icon("💞", 28), "Bond time", "Restore all Bond (" + g.run.pp + "/" + g.run.maxPP + ") and gain 3 Max Bond.", true, () => g.altar()));
	}

	event()
	{
		const ev = this.g.ev;
		this.add(this.h(ev.ev.n, icon(ev.ev.em, 26)));
		this.add(this.para(ev.ev.t, C.TEXT));
		if (ev.res != null)
		{
			this.add(this.para(ev.res, C.YELLOW, "normal"));
			this.add(this.row(this.btn("Continue", () => this.g.goMap(), "go")));
			return;
		}
		for (let i = 0; i < ev.opts.length; i++)
		{
			const o = ev.opts[i];
			this.add(this.option(null, o.t, null, !o.disabled(), () => this.g.chooseEvent(i)));
		}
	}

	treasure()
	{
		const g = this.g;
		this.add(this.h("Supply cache", icon("🎁", 26)));
		if (!g.treasureOpen) this.add(this.option(icon("🎁", 28), "Open the cache", null, true, () => g.openCasket()));
		else
		{
			this.add(this.para(g.treasureTxt, C.YELLOW));
			this.add(this.row(this.btn("Continue", () => g.goMap(), "go")));
		}
	}

	over(win)
	{
		const g = this.g;
		this.add(this.h(win ? "The wilds are at peace!" : "You and your partner retreat..."));
		const r = g.run;
		if (r)
		{
			this.add(el("div", "center")).appendChild(win ? creatureIcon("hero_" + r.cls, 96) : icon("💤", 80));
			this.add(this.para(CLASSES.get(r.cls).n + " · Feral Rank " + r.wild + " · reached Act " + r.act + ", floor " + r.floor, C.TEXT));
			this.add(this.para("Battles " + r.stat("fights") + " · Alphas " + r.stat("elites") + " · Legendaries " + r.stat("bosses") + " · Damage dealt " + r.stat("dmg") + " · Damage taken " + r.stat("taken") + " · Cards played " + r.stat("played"), C.DIM));
			if (win && g.unlocked != null) this.add(this.para("Feral Rank " + g.unlocked + " unlocked for the " + CLASSES.get(r.cls).n + "!", C.GREEN, "bold"));
		}
		this.add(this.row(this.btn("Main menu", () => { g.screen = "title"; g.run = null; this.uiScreen = null; }, "go")));
	}

	// ===================== modals =====================
	modalView()
	{
		const g = this.g, m = this.modal;
		const grid = (cards) =>
		{
			const gr = el("div", "grid");
			const cw = this.cardW();
			for (const c of cards) gr.appendChild(T.cardTile(g, c, { w: cw }));
			this.add(gr);
		};
		if (m === "deck")
		{
			this.add(this.h("Your deck (" + g.run.deck.length + ")"));
			grid(sorted(g.run.deck));
		}
		else if (m.startsWith("pile:") && g.cb)
		{
			const p = m.substring(5);
			const l = p === "draw" ? sorted(g.cb.draw) : p === "disc" ? g.cb.disc : g.cb.exh;
			this.add(this.h((p === "draw" ? "Draw pile (random order)" : p === "disc" ? "Discard pile" : "Exhausted") + " (" + l.length + ")"));
			grid(l);
		}
		else if (m === "menu")
		{
			this.add(this.h("Menu"));
			this.add(this.para("Your run is saved automatically whenever you are on the map.", C.DIM));
			this.add(this.option(icon("📖", 28), "Field Journal", null, true, () => { this.modal = null; this.uiScreen = "clog"; }));
			this.add(this.option(icon("🏆", 28), "Tamer Trials", null, true, () => { this.modal = null; this.uiScreen = "ca"; }));
			this.add(this.option(icon("❓", 28), "How to play", null, true, () => { this.modal = null; this.uiScreen = "how"; }));
			this.add(this.option(imgEl("assets/ui/gear.png", 28), "Settings", "Music and sound effect volume.", true, () => { this.modal = null; this.uiScreen = "settings"; }));
			this.add(this.option(null, "Export save", "Back up your progress as a code.", true, () => { this.modal = "export"; }));
			this.add(this.option(null, "Save & quit to title", null, true, () => { this.modal = null; g.quitToTitle(); }));
			this.add(this.option(null, "Abandon run", "Ends this run. Progress on the run is lost.", true, () => { this.modal = "abandon"; }));
		}
		else if (m === "abandon")
		{
			this.add(this.h("Abandon this run?"));
			this.add(this.row(this.btn("Yes, abandon", () => { this.modal = null; g.abandon(); }, "danger"), this.btn("No", () => { this.modal = null; })));
			return;
		}
		else if (m === "potion")
		{
			const id = g.run.potions[this.modalIdx];
			if (id == null) { this.modal = null; this.rebuild(); return; }
			const p = POTS.get(id);
			this.add(this.h(p.n, icon(p.em, 30)));
			this.add(this.para(p.x, C.TEXT));
			const can = g.screen === "combat" ? g.cb != null : p.anytime;
			if (!can) this.add(this.para("Can only be used in combat.", C.DIM));
			const row = this.row();
			if (can) row.appendChild(this.btn("Drink", () => { this.modal = null; const e = g.usePotion(this.modalIdx); if (e != null) this.toast(e); }, "go"));
			row.appendChild(this.btn("Discard", () => { this.modal = null; g.dropPotion(this.modalIdx); }));
			row.appendChild(this.btn("Close", () => { this.modal = null; }));
			this.add(row);
			return;
		}
		else if (m === "export")
		{
			const code = g.exportCode();
			this.add(this.h("Export save"));
			this.add(this.para("Copy this code and keep it somewhere safe. Paste it into Import save on another device (or in the desktop game) to restore your progress. Journeys in progress stay on this device.", C.DIM));
			this.add(this.para(Engine.summary(g.meta()), C.TEXT));
			const ta = el("textarea", "code");
			ta.readOnly = true;
			ta.value = code;
			ta.addEventListener("focus", () => ta.select());
			this.add(ta);
			const row = this.row(this.btn("Copy code", () => { this.copy(code, ta); }, "go"));
			if (navigator.share) row.appendChild(this.btn("Share", () => { navigator.share({ title: "Wildbound save", text: code }).catch(() => { }); }));
			row.appendChild(this.btn("Close", () => { this.modal = null; }));
			this.add(row);
			return;
		}
		else if (m === "import")
		{
			this.add(this.h("Import save"));
			if (this.importMeta == null)
			{
				this.add(this.para("Paste a save code (it starts with WB1:).", C.DIM));
				const ta = el("textarea", "code");
				ta.value = this.importText;
				ta.placeholder = "WB1:...";
				ta.autocapitalize = "off"; ta.autocomplete = "off"; ta.spellcheck = false;
				ta.addEventListener("input", () => { this.importText = ta.value; });
				this.add(ta);
				if (this.importErr) this.add(this.para(this.importErr, C.RED));
				const row = this.row();
				if (navigator.clipboard && navigator.clipboard.readText)
				{
					const pb = el("button", "btn", "Paste");
					pb.type = "button";
					pb.addEventListener("click", async () => { Audio.play("tap"); try { this.importText = await navigator.clipboard.readText(); } catch (e) { this.importErr = "Long-press the box and choose Paste."; } this.rebuild(); });
					row.appendChild(pb);
				}
				row.appendChild(this.btn("Check code", () => { try { this.importMeta = g.parseCode(this.importText); this.importErr = null; } catch (ex) { this.importErr = ex.message; } }, "go"));
				row.appendChild(this.btn("Cancel", () => { this.modal = null; }));
				this.add(row);
			}
			else
			{
				this.add(this.para("This save has: " + Engine.summary(this.importMeta) + ".", C.TEXT));
				this.add(this.para("Importing replaces ALL of your current progress here (" + Engine.summary(g.meta()) + ").", C.DIM));
				this.add(this.row(this.btn("Replace my progress", () => { g.importMeta(this.importMeta); this.importMeta = null; this.modal = null; this.toast("Save imported!"); }, "danger"),
					this.btn("Back", () => { this.importMeta = null; }), this.btn("Cancel", () => { this.importMeta = null; this.modal = null; })));
			}
			return;
		}
		else if (m === "info")
		{
			this.add(this.h(this.modalTitle, this.modalImg ? this.modalImg() : null));
			this.add(this.para(this.modalBody, C.TEXT));
		}
		this.add(this.row(this.btn("Close", () => { this.modal = null; })));
	}

	copy(text, ta)
	{
		const done = () => this.toast("Save code copied");
		if (navigator.clipboard && navigator.clipboard.writeText) navigator.clipboard.writeText(text).then(done, () => { ta.select(); document.execCommand("copy"); done(); });
		else { ta.select(); document.execCommand("copy"); done(); }
	}

	// ===================== field journal =====================
	static vrCount(m, id, cls)
	{
		let n = 0;
		for (const k of cls == null ? CLASSES.keySet() : [cls]) for (const x of m.vrare.get(k)) if (x === id) n++;
		return n;
	}

	clogTabs(m)
	{
		const cards = m.clog.cards, relics = m.clog.relics;
		const entry = (n, sub, note) => ({ n, sub, note, items: [], kc: [], kcOnly: false });
		const slot = (k, id, n, perm, agg) => ({ k, id, n, perm, agg });
		const bosses = [];
		for (const b of Progress.bosses())
		{
			const e = entry(b.name, "Act " + b.act, null);
			e.kc.push([b.name + " calmed", String(m.kc(b.key))]);
			e.items.push(slot("pet", b.key, m.pet(b.key), false, false));
			if (b.key === "solaris") for (const id of MEGA) e.items.push(slot("card", id, View.vrCount(m, id, null), true, true));
			bosses.push(e);
		}
		const megas = [];
		for (const c of CLASSES.values())
		{
			const e = entry("Permanent: " + c.n, "Solaris drop", "Starts in every " + c.n + " run. Duplicates stack.");
			for (const id of MEGA) e.items.push(slot("card", id, View.vrCount(m, id, c.id), true, false));
			megas.push(e);
		}
		const inrun = entry("In-run copies", "Rewards & shops", "Normal copies picked up during a journey. These do not carry over.");
		for (const id of MEGA) inrun.items.push(slot("card", id, cards.getOrDefault(id, 0), false, false));
		megas.push(inrun);
		const cardE = [];
		for (const k of ["W", "R", "M", "N"])
		{
			const e = entry(k === "N" ? "Neutral" : CLASSES.get(k).n, "Cards added to your deck", null);
			CARDS.values().filter(d => d.cls === k && "CUR".includes(d.r) && d.r.length === 1)
				.sort((a, b) => "CUR".indexOf(a.r) - "CUR".indexOf(b.r))
				.forEach(d => e.items.push(slot("card", d.id, cards.getOrDefault(d.id, 0), false, false)));
			cardE.push(e);
		}
		const relE = [];
		for (const [r, name] of [["C", "Common"], ["U", "Uncommon"], ["R", "Rare"], ["B", "Legendary"], ["X", "Special"]])
		{
			const e = entry(name + " charms", "Charms found on journeys", null);
			for (const d of RELICS.values()) if (d.r === r) e.items.push(slot("relic", d.id, relics.getOrDefault(d.id, 0), false, false));
			relE.push(e);
		}
		const other = [];
		const pets = entry("All Hatchlings", "Cosmetic buddies", null);
		for (const b of Progress.bosses()) pets.items.push(slot("pet", b.key, m.pet(b.key), false, false));
		other.push(pets);
		const kc = entry("Battle counts", "Alphas & legendaries", null);
		kc.kcOnly = true;
		for (let act = 1; act <= ACT_N; act++)
		{
			kc.kc.push(["#Act " + act + ": " + ACTS[act][0], ""]);
			for (const e of Progress.elites()) if (e.act === act) kc.kc.push([e.name, String(m.kc(e.key))]);
			for (const e of Progress.bosses()) if (e.act === act) kc.kc.push([e.name + " (legendary)", String(m.kc(e.key))]);
		}
		other.push(kc);
		return [["Legendaries", bosses], ["Legendary Moves", megas], ["Cards", cardE], ["Charms", relE], ["Other", other]];
	}

	static slotName(s) { return s.k === "pet" ? PETS.get(s.id) : s.k === "card" ? CARDS.get(s.id).n : RELICS.get(s.id).n; }

	static slotDesc(s)
	{
		if (s.k === "pet") return "Hatched from " + EN.get(s.id).n + "'s egg. A cosmetic buddy that follows you on journeys.";
		if (s.k === "relic") return RELICS.get(s.id).x;
		return (s.agg ? "Permanent copies across all classes. " : s.perm ? "Permanent copy. " : "") + clean(T.plainText(new Card(0, s.id, false)));
	}

	tabs(list, cur, pick)
	{
		const tb = el("div", "row tabs");
		list.forEach((name, i) =>
		{
			const b = this.btn(name, () => pick(i), "sm");
			if (i === cur) b.classList.add("on");
			tb.appendChild(b);
		});
		return tb;
	}

	clog()
	{
		const m = this.g.meta();
		const tabs = this.clogTabs(m);
		let got = 0, tot = 0;
		const seen = new Set();
		for (const [, ents] of tabs)
			for (const e of ents)
			{
				if (e.n === "All Hatchlings") continue;
				for (const s of e.items)
				{
					if (s.agg) continue;
					const key = s.k + s.id + (s.perm ? e.n : "");
					if (seen.has(key)) continue;
					seen.add(key);
					tot++;
					if (s.n > 0) got++;
				}
			}
		this.add(this.h("Field Journal"));
		this.add(this.para("Obtained: " + got + "/" + tot, got === 0 ? C.RED : got >= tot ? C.GREEN : C.YELLOW, "bold"));
		this.add(this.tabs(tabs.map(t => t[0]), this.clogTab, (i) => { this.clogTab = i; this.clogEntry = 0; this.clogSlot = null; }));
		const ents = tabs[this.clogTab][1];
		this.clogEntry = Math.min(this.clogEntry, ents.length - 1);
		const el2 = el("div", "row tabs");
		ents.forEach((e, i) =>
		{
			const gg = e.items.filter(s => s.n > 0).length;
			const b = this.btn(e.n, () => { this.clogEntry = i; this.clogSlot = null; }, "sm");
			b.style.color = !e.kcOnly && gg >= e.items.length && e.items.length ? C.GREEN : C.ORANGE;
			if (i === this.clogEntry) b.classList.add("on");
			el2.appendChild(b);
		});
		this.add(el2);
		const e = ents[this.clogEntry];
		const box = el("div", "box");
		box.appendChild(el("b", "box-t", e.n));
		box.appendChild(el("div", "tiny dim", e.sub));
		if (e.kcOnly)
		{
			for (const [k, v] of e.kc)
			{
				const head = k.startsWith("#");
				const l = el("div", head ? "kc-h" : "small", head ? k.substring(1) : k + ": " + v);
				if (!head) l.style.color = v === "0" ? C.DIM : C.TEXT;
				box.appendChild(l);
			}
		}
		else
		{
			const gg = e.items.filter(s => s.n > 0).length;
			const ob = el("div", "small", "Obtained: " + gg + "/" + e.items.length);
			ob.style.color = gg === 0 ? C.RED : gg >= e.items.length ? C.GREEN : C.YELLOW;
			box.appendChild(ob);
			for (const [k, v] of e.kc) box.appendChild(el("div", "small", k + ": " + v));
			if (e.note) box.appendChild(el("div", "tiny dim", e.note));
			const grid = el("div", "slots");
			e.items.forEach((s, i) =>
			{
				const b = el("button", "slotbtn" + (s.perm ? " perm" : "") + (s.perm && s.n > 0 ? " got" : "") + (this.clogSlot === i ? " on" : ""));
				b.type = "button";
				b.title = View.slotName(s);
				b.setAttribute("aria-label", View.slotName(s));
				const ic = s.k === "pet" ? petIcon(s.id, 38) : s.k === "card" ? imgEl(emojiUrl(CARDS.get(s.id).em), 34) : relicIcon(s.id, 34);
				if (s.n === 0) ic.style.opacity = ".25";
				b.appendChild(ic);
				if (s.n > 1) b.appendChild(el("span", "slot-n", String(s.n)));
				if (s.perm && s.n > 0) b.appendChild(el("span", "slot-star", "*"));
				b.addEventListener("click", () => { Audio.play("tap"); this.act(() => { this.clogSlot = this.clogSlot === i ? null : i; }); });
				grid.appendChild(b);
			});
			box.appendChild(grid);
			let info = "Tap an item for details.";
			if (this.clogSlot != null && this.clogSlot < e.items.length)
			{
				const s = e.items[this.clogSlot];
				info = View.slotName(s) + (s.n > 0 ? " x" + s.n : " (not obtained)") + "\n" + View.slotDesc(s);
			}
			box.appendChild(this.para(info, C.TEXT));
		}
		this.add(box);
		this.add(this.row(this.btn("Close", () => { this.uiScreen = null; })));
	}

	// ===================== tamer trials =====================
	ca()
	{
		const m = this.g.meta();
		const pts = Progress.points(m), max = Progress.maxPoints();
		this.add(this.h("Tamer Trials"));
		this.add(this.para("Points: " + pts + "/" + max, pts === 0 ? C.RED : pts >= max ? C.GREEN : C.YELLOW, "bold"));
		const keys = ["over", "tasks", "rew"];
		this.add(this.tabs(["Overview", "Tasks", "Rewards"], keys.indexOf(this.caTab), (i) => { this.caTab = keys[i]; }));
		const tierTasks = (t) => Progress.TASKS.filter(x => x.tier === t.id);
		if (this.caTab === "over")
		{
			for (const t of Progress.TIERS)
			{
				const ts = tierTasks(t), gg = ts.filter(x => m.ca.containsKey(x.id)).length;
				const b = el("button", "tier");
				b.type = "button";
				const col = hex(t.color);
				const pc = Math.round(gg * 100 / ts.length);
				const top = el("div", "tier-top");
				const nm = el("b", null, t.name); nm.style.color = col;
				const pcs = el("b", null, pc + "%"); pcs.style.color = gg === 0 ? C.RED : gg >= ts.length ? C.GREEN : C.YELLOW;
				top.append(nm, pcs);
				b.appendChild(top);
				b.appendChild(el("div", "tiny dim", gg + "/" + ts.length + " tasks · " + t.pts + " pt" + (t.pts > 1 ? "s" : "") + " each"));
				const bar = el("div", "tier-bar");
				const fill = el("div", null);
				fill.style.width = (gg * 100 / ts.length) + "%";
				fill.style.background = col;
				bar.appendChild(fill);
				b.appendChild(bar);
				b.addEventListener("click", () => { Audio.play("tap"); this.act(() => { this.caTab = "tasks"; this.caTier = t.id; }); });
				this.add(b);
			}
		}
		else if (this.caTab === "tasks")
		{
			const opts = [["all", "All"], ...Progress.TIERS.map(t => [t.id, t.name])];
			this.add(this.tabs(opts.map(o => o[1]), opts.findIndex(o => o[0] === this.caTier), (i) => { this.caTier = opts[i][0]; }));
			const st = [["all", "All"], ["todo", "Incomplete"], ["done", "Completed"]];
			this.add(this.tabs(st.map(o => o[1]), st.findIndex(o => o[0] === this.caStatus), (i) => { this.caStatus = st[i][0]; }));
			for (const t of Progress.TASKS)
			{
				const done = m.ca.containsKey(t.id);
				if (this.caTier !== "all" && t.tier !== this.caTier) continue;
				if ((this.caStatus === "done" && !done) || (this.caStatus === "todo" && done)) continue;
				const tier = Progress.tier(t.tier);
				const d = el("div", "task" + (done ? " done" : ""));
				const head = el("div", null);
				const nm = el("b", null, t.n); nm.style.color = done ? "#0dc10d" : "#ff981f";
				const tt = el("span", null, " (" + tier.name + ", " + tier.pts + " pt" + (tier.pts > 1 ? "s" : "") + ")"); tt.style.color = hex(tier.color);
				head.append(nm, tt);
				if (done) { const dn = el("span", null, " done"); dn.style.color = "#0dc10d"; head.appendChild(dn); }
				d.appendChild(head);
				d.appendChild(el("div", null, t.x));
				d.appendChild(el("div", "tiny dim", t.area + " · " + t.type));
				this.add(d);
			}
		}
		else
		{
			this.add(this.para("Rewards unlock as you complete each tier. Coming in a future update.", C.DIM));
			for (const t of Progress.TIERS)
			{
				const ts = tierTasks(t), gg = ts.filter(x => m.ca.containsKey(x.id)).length;
				const d = el("div", "tier");
				const nm = el("b", null, t.name + " rewards"); nm.style.color = hex(t.color);
				d.appendChild(nm);
				d.appendChild(el("div", "tiny dim", gg >= ts.length ? "Tier complete" : gg + "/" + ts.length + " tasks"));
				this.add(d);
			}
		}
		this.add(this.row(this.btn("Close", () => { this.uiScreen = null; })));
	}
}
