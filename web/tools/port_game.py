#!/usr/bin/env python3
"""
Regenerates web/src/game/{cards,enemies,misc,progress,engine}.js from the desktop game's Java
sources with j2js.py, then applies the reviewed hand fixes below (integer division, renamed
methods, imports). Run from the repository root:  python3 web/tools/port_game.py
"""
import os
import re
import subprocess
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
JAVA = os.path.join(ROOT, "src/main/java/com/wildbound/game")
OUT = os.path.join(ROOT, "web/src/game")
J2JS = os.path.join(ROOT, "web/tools/j2js.py")


def translate(name, dst, class_mode=False):
    args = [sys.executable, J2JS, os.path.join(JAVA, name + ".java"), dst]
    if class_mode:
        args.append("--class-mode")
    r = subprocess.run(args, capture_output=True, text=True)
    if r.returncode != 0:
        print(r.stdout, r.stderr)
        raise SystemExit(1)
    return open(dst, encoding="utf-8").read(), r.stdout


def fix(js, pairs, name):
    for old, new in pairs:
        if old not in js:
            raise SystemExit(f"{name}: expected text not found: {old!r}")
        js = js.replace(old, new)
    return js


def common(js):
    # AtkOpt builder methods were renamed (they clash with its fields in JS)
    js = re.sub(r"\.(nostr|pierce|mh)\(\)", r".\1_()", js)
    js = re.sub(r"\.(mult|vsMinion|vsTag)\(", r".\1_(", js)
    # Meta.wild(k) / Meta.wins(k) clash with the maps of the same name
    js = re.sub(r"\.wild\(", ".wildOf(", js)
    js = re.sub(r"\.wins\(", ".winsOf(", js)
    return js


def write(name, js):
    with open(os.path.join(OUT, name), "w", encoding="utf-8") as f:
        f.write(js)


def cards():
    js, _ = translate("CardData", os.path.join(OUT, "cards.js"))
    js = common(js)
    js = fix(js, [
        ("g.missingHp() / v.g(\"k\")", "idiv(g.missingHp(), v.g(\"k\"))"),
        ("g.heal(c.up ? d / 2 : v.g(\"h\"))", "g.heal(c.up ? idiv(d, 2) : v.g(\"h\"))"),
        ("g.heal(d / 2); if (c.up) g.ppGain(d / 4);", "g.heal(idiv(d, 2)); if (c.up) g.ppGain(idiv(d, 4));"),
        ("t.hp * v.g(\"p\") / 100", "idiv(t.hp * v.g(\"p\"), 100)"),
        ("t.max * v.g(\"p\") / 100", "idiv(t.max * v.g(\"p\"), 100)"),
        ("g.heal(s / 4)", "g.heal(idiv(s, 4))"),
        ("t.hp / 10", "idiv(t.hp, 10)"),
        ("let h = g.atk(t, v.g(\"d\"), c) / 2;", "let h = idiv(g.atk(t, v.g(\"d\"), c), 2);"),
    ], "cards")
    js = js.replace("by web/tools/j2js.py, then reviewed by hand.\n",
                    "by web/tools/port_game.py.\nimport { C } from \"./defs.js\";\nimport { AtkOpt } from \"./model.js\";\nimport { idiv } from \"../java.js\";\n", 1)
    write("cards.js", js)


def enemies():
    js, _ = translate("EnemyData", os.path.join(OUT, "enemies.js"))
    js = common(js)
    # weighted-AI objects are plain functions in the port
    js = re.sub(r"(\w+W)\.pick\(e, g\)", r"\1(e, g)", js)
    js = js.replace("by web/tools/j2js.py, then reviewed by hand.\n",
                    "by web/tools/port_game.py.\nimport { A, E, L, P, blk, blkall, buff, buffall, card, cardDraw, cyc, deb, drainpp, heal, healall, healboss, simple, steal, summon, wr } from \"./defs.js\";\nimport { ArrayList, Arrays, StringBuilder } from \"../java.js\";\nimport * as Defs from \"./defs.js\";\n", 1)
    write("enemies.js", js)


def misc():
    js, _ = translate("MiscData", os.path.join(OUT, "misc.js"))
    js = common(js)
    js = js.replace("by web/tools/j2js.py, then reviewed by hand.\n",
                    "by web/tools/port_game.py.\nimport * as Defs from \"./defs.js\";\nimport { ENC, POT, RL, ST } from \"./defs.js\";\nimport { ArrayList, Arrays } from \"../java.js\";\n", 1)
    write("misc.js", js)


def progress():
    js, _ = translate("Progress", os.path.join(OUT, "progress.js"))
    js = common(js)
    # fk(key) and fk(key, check) overloads
    js = fix(js, [
        ("function fk(key)\n{\n\treturn (x, m) => key.equals(x.key);\n}\n\nfunction fk(key, f)\n{\n\treturn (x, m) => key.equals(x.key) && f.test(x, m);\n}",
         "function fk(key, f)\n{\n\treturn f ? (x, m) => key.equals(x.key) && f(x, m) : (x, m) => key.equals(x.key);\n}"),
    ], "progress")
    js = re.sub(r"\.test\(x, m\)", "(x, m)", js)
    js = js.replace("by web/tools/j2js.py, then reviewed by hand.\n",
                    "by web/tools/port_game.py.\nimport { Arrays, ArrayList, StringBuilder } from \"../java.js\";\nimport * as Defs from \"./defs.js\";\n", 1)
    write("progress.js", js)


ENGINE_CODES = """	exportCode()
	{
		const o = { game: "wildbound", v: 1, t: Date.now(), meta: this.meta() };
		const bytes = new TextEncoder().encode(JSON.stringify(o));
		let bin = "";
		for (const b of bytes) bin += String.fromCharCode(b);
		return "WB1:" + btoa(bin);
	}
	/** Parse a backup code. Throws an Error with a readable message. */
	parseCode(code)
	{
		const c = code == null ? "" : String(code).replace(/\\s+/g, "");
		if (!c.startsWith("WB1:")) throw new Error("That is not a Wildbound save code (it should start with WB1:).");
		let o;
		try
		{
			const bin = atob(c.substring(4));
			const bytes = Uint8Array.from(bin, ch => ch.charCodeAt(0));
			o = JSON.parse(new TextDecoder("utf-8", { fatal: true }).decode(bytes));
		}
		catch (e)
		{
			throw new Error("The code looks damaged or incomplete. Copy the whole thing and try again.");
		}
		if (o == null || typeof o !== "object" || o.game !== "wildbound" || o.meta == null)
			throw new Error("That save code is from an unsupported version.");
		let m;
		try { m = Meta.fromJSON(o.meta); }
		catch (e) { throw new Error("That save code is from an unsupported version."); }
		if (m == null || m.v != 2) throw new Error("That save code is from an unsupported version.");
		m.fix();
		return m;
	}
"""


def engine():
    js, out = translate("Engine", os.path.join(OUT, "engine.js"), class_mode=True)
    js = common(js)
    # save codes: Gson/Base64 -> JSON/btoa, compatible with the desktop game's WB1: codes
    i = js.index("\texportCode()")
    j = js.index("\t/** Replace account progress")
    js = js[:i] + ENGINE_CODES + js[j:]
    js = fix(js, [
        ("static ALL = acts(", "static ALL = Engine.acts("),
        ("constructor(store, gson, rng)", "constructor(store, rng)"),
        ("\t\tthis.gson = null;\n", ""),
        ("\t\tDefs.load();\n", "\t\tloadContent();\n"),
        ("\t\tthis.gson = gson;\n", ""),
        ("this.gson.fromJson(s, Meta.class)", "Meta.fromJSON(JSON.parse(s))"),
        ("this.gson.toJson(this.meta())", "JSON.stringify(this.meta())"),
        ("this.gson.toJson(this.run)", "JSON.stringify(this.run)"),
        ("this.gson.fromJson(this.store.get(\"run\"), Run.class)", "Run.fromJSON(JSON.parse(this.store.get(\"run\")))"),
        ("\tatk(t, base, c)\n\t{\n\t\treturn this.atk(t, base, c, null);\n\t}\n\tatk(t, base, c, o)\n", "\tatk(t, base, c, o = null)\n"),
        ("\topt(t, f)\n\t{\n\t\treturn new EvOpt(t, null, f);\n\t}\n\topt(t, dis, f)\n\t{\n\t\treturn new EvOpt(t, dis, f);\n\t}\n",
         "\topt(t, dis, f)\n\t{\n\t\treturn f === undefined ? new EvOpt(t, null, dis) : new EvOpt(t, dis, f);\n\t}\n"),
        ("r.pick.accept(this.run)", "r.pick(this.run)"),
        ("d.f.run(this, v, t, c)", "d.f(this, v, t, c)"),
        ("d.f.run(this, v, t != null", "d.f(this, v, t != null"),
        ("pd.f.accept(this)", "pd.f(this)"),
        ("p.cb.accept(c)", "p.cb(c)"),
        ("this.ev.opts = e.o.get();", "this.ev.opts = e.o();"),
        ("let r = o.f.get();", "let r = o.f();"),
        ("this.dis.getAsBoolean()", "this.dis()"),
        ("ok = t.f.test(x, m);", "ok = t.f(x, m);"),
        ("e.def.ai.pick(e, this)", "e.def.ai(e, this)"),
        ("new Run.MapNode(", "new MapNode("),
        ("new Run.MapState()", "new MapState()"),
        # integer division
        ("else if (p.has(\"barrier\")) d = d / 2;", "else if (p.has(\"barrier\")) d = idiv(d, 2);"),
        ("raw * this.cb.p.s(\"mirror\") / 100", "idiv(raw * this.cb.p.s(\"mirror\"), 100)"),
        ("n.r == rows / 2", "n.r == idiv(rows, 2)"),
        ("sale.p = sale.p / 2;", "sale.p = idiv(sale.p, 2);"),
        ("let s = this.run.gold / 2;", "let s = idiv(this.run.gold, 2);"),
    ], "engine")
    js = js.replace("new Run.MapNode(", "new MapNode(")
    # the meta() accessor and its backing field share a name in Java
    js = re.sub(r"this\.meta(?!\()", "this._meta", js)
    # Java HashSet iteration order for map edges (keeps maps identical to the desktop game per seed)
    js = fix(js, [("for (const e of edges)", "for (const e of javaHashOrder([...edges]))")], "engine")
    js = js.replace("by web/tools/j2js.py, then reviewed by hand.\n",
                    "by web/tools/port_game.py.\n"
                    "import { ArrayList, Arrays, Collections, Collectors, HashSet, LinkedHashMap, System, idiv, javaHashOrder } from \"../java.js\";\n"
                    "import * as Defs from \"./defs.js\";\n"
                    "import { Fx } from \"./defs.js\";\n"
                    "import * as Progress from \"./progress.js\";\n"
                    "import { AtkOpt, Card, Combat, Enemy, MapNode, MapState, Meta, Run } from \"./model.js\";\n"
                    "import { loadContent } from \"./index.js\";\n", 1)
    write("engine.js", js)


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    cards()
    enemies()
    misc()
    progress()
    engine()
    print("ok")
