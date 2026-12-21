#!/usr/bin/env python3
"""
A small Java -> JavaScript translator for Wildbound's own source files.

It is not a general Java compiler: it handles the subset of Java this project uses
(static helper classes, simple instance classes, lambdas, collections, casts, arrays)
and relies on web/src/java.js for Java-compatible library behaviour (Random, ordered
maps and sets, List/String methods). Output is reviewed and fixed by hand where it
prints a warning (integer division, overloads, shadowed fields).

usage: j2js.py Input.java out.js [--class-mode] [--imports "..."]
"""
import re
import sys

KEYWORDS = {
    "abstract", "assert", "boolean", "break", "byte", "case", "catch", "char", "class", "const", "continue",
    "default", "do", "double", "else", "enum", "extends", "final", "finally", "float", "for", "goto", "if",
    "implements", "import", "instanceof", "int", "interface", "long", "native", "new", "package", "private",
    "protected", "public", "return", "short", "static", "strictfp", "super", "switch", "synchronized", "this",
    "throw", "throws", "transient", "try", "void", "volatile", "while", "var", "true", "false", "null",
}
PRIMS = {"int", "long", "double", "float", "boolean", "char", "byte", "short", "void", "var"}
MODIFIERS = {"public", "private", "protected", "static", "final", "abstract", "synchronized", "transient", "volatile", "native", "strictfp"}
NOT_TYPE_START = KEYWORDS - PRIMS - {"final"}

# ------------------------------------------------------------------ tokenizer

TOKEN_RE = re.compile(r'''
    (?P<ws>\s+)
  | (?P<lcom>//[^\n]*)
  | (?P<bcom>/\*.*?\*/)
  | (?P<str>"(?:\\.|[^"\\])*")
  | (?P<chr>'(?:\\.|[^'\\])+')
  | (?P<num>0[xX][0-9a-fA-F_]+[lL]?|(?:\d[\d_]*\.?[\d_]*|\.\d[\d_]*)(?:[eE][+-]?\d+)?[fFdDlL]?)
  | (?P<id>[A-Za-z_$][\w$]*)
  | (?P<op>->|::|\+\+|--|&&|\|\||[+\-*/%&|^!=<]=|<<|\.\.\.|[{}()\[\];,.<>?:~+\-*/%=&|^!@])
''', re.S | re.X)


class Tok:
    __slots__ = ("k", "v")

    def __init__(self, k, v):
        self.k = k
        self.v = v

    def __repr__(self):
        return f"{self.k}:{self.v!r}"


def tokenize(src):
    out, i = [], 0
    while i < len(src):
        m = TOKEN_RE.match(src, i)
        if not m:
            raise SyntaxError("cannot tokenize at: " + src[i:i + 40])
        k = m.lastgroup
        out.append(Tok(k, m.group(k)))
        i = m.end()
    return out


def text(toks):
    return "".join(t.v for t in toks)


def sig(toks, i, step=1):
    """index of the next significant (non-whitespace, non-comment) token from i (inclusive)."""
    while 0 <= i < len(toks) and toks[i].k in ("ws", "lcom", "bcom"):
        i += step
    return i


def match_close(toks, i, o, c):
    depth = 0
    for j in range(i, len(toks)):
        if toks[j].k == "op":
            if toks[j].v == o:
                depth += 1
            elif toks[j].v == c:
                depth -= 1
                if depth == 0:
                    return j
    raise SyntaxError("unbalanced " + o)


def generic_end(toks, i):
    """If toks[i] is '<' opening a generic type list, return index of its matching '>', else -1."""
    depth = 0
    for j in range(i, len(toks)):
        t = toks[j]
        if t.k in ("ws",):
            continue
        if t.k == "op" and t.v == "<":
            depth += 1
        elif t.k == "op" and t.v == ">":
            depth -= 1
            if depth == 0:
                return j
        elif t.k == "id" and (t.v not in KEYWORDS or t.v in ("extends", "super") or t.v in PRIMS):
            continue
        elif t.k == "op" and t.v in (",", ".", "?", "[", "]", "&"):
            continue
        else:
            return -1
    return -1


def type_end(toks, i):
    """If a type starts at i (identifier path, generics, array dims), return index after it, else -1."""
    i = sig(toks, i)
    if i >= len(toks) or toks[i].k != "id" or toks[i].v in NOT_TYPE_START:
        return -1
    j = i + 1
    while True:
        k = sig(toks, j)
        if k < len(toks) and toks[k].k == "op" and toks[k].v == "." and sig(toks, k + 1) < len(toks) and toks[sig(toks, k + 1)].k == "id":
            j = sig(toks, k + 1) + 1
            continue
        break
    k = sig(toks, j)
    if k < len(toks) and toks[k].k == "op" and toks[k].v == "<":
        e = generic_end(toks, k)
        if e < 0:
            return -1
        j = e + 1
    while True:
        k = sig(toks, j)
        if k + 1 < len(toks) and toks[k].v == "[" and toks[sig(toks, k + 1)].v == "]":
            j = sig(toks, k + 1) + 1
            continue
        if k < len(toks) and toks[k].v == "...":
            j = k + 1
        break
    return j


# ------------------------------------------------------------------ statement-level translation

ARRAY_TYPED = {"float": "Float32Array", "double": "Float64Array", "int": "Int32Array", "short": "Int16Array", "byte": "Int8Array", "long": "Float64Array"}


def translate_body(toks, warn, ctx=""):
    """Translate a token list of Java statements/expressions into JS tokens (returns new list)."""
    out = []
    i = 0
    n = len(toks)
    for_each_pending = []
    while i < n:
        t = toks[i]
        # annotations
        if t.k == "op" and t.v == "@":
            j = sig(toks, i + 1)
            j += 1
            k = sig(toks, j)
            if k < n and toks[k].v == "(":
                j = match_close(toks, k, "(", ")") + 1
            i = j
            continue
        # numbers: strip suffixes
        if t.k == "num":
            v = t.v.replace("_", "")
            if v[-1] in "lLfFdD" and not v.lower().startswith("0x"):
                v = v[:-1]
            elif v.lower().startswith("0x") and v[-1] in "lL":
                v = v[:-1]
            if v.endswith("."):
                v = v + "0"
            out.append(Tok("num", v))
            i += 1
            continue
        if t.k == "chr":
            out.append(Tok("str", t.v))  # 'x' is a 1-char string in JS
            i += 1
            continue
        if t.k == "op" and t.v == "->":
            out.append(Tok("op", "=>"))
            i += 1
            continue
        if t.k == "op" and t.v == "::":
            # method references
            prev = out[-1].v if out else ""
            j = sig(toks, i + 1)
            name = toks[j].v
            if prev == "Integer" and name == "sum":
                out.pop()
                out.append(Tok("id", "((a, b) => a + b)"))
            elif name == "new":
                out.append(Tok("id", ".new"))
                warn(f"{ctx}: constructor reference needs a hand fix")
            else:
                out.append(Tok("op", "."))
                out.append(Tok("id", name))
            i = j + 1
            continue
        if t.k == "id" and t.v == "final":
            j = sig(toks, i + 1)
            i = j
            continue
        if t.k == "id" and t.v == "length":
            # s.length() -> s.length
            j = sig(toks, i + 1)
            if j < n and toks[j].v == "(" and sig(toks, j + 1) < n and toks[sig(toks, j + 1)].v == ")" and out and out[-1].v == ".":
                out.append(Tok("id", "length"))
                i = sig(toks, j + 1) + 1
                continue
        # new T[]{...} / new T[n]
        if t.k == "id" and t.v == "new":
            j = sig(toks, i + 1)
            te = j
            if j < n and toks[j].k == "id":
                # type name path
                k = j + 1
                while sig(toks, k) < n and toks[sig(toks, k)].v == "." and toks[sig(toks, sig(toks, k) + 1)].k == "id":
                    k = sig(toks, sig(toks, k) + 1) + 1
                tname = text(toks[j:k]).strip()
                k2 = sig(toks, k)
                if k2 < n and toks[k2].v == "<":
                    e = generic_end(toks, k2)
                    if e > 0:
                        k = e + 1
                        k2 = sig(toks, k)
                if k2 < n and toks[k2].v == "[":
                    # array creation
                    dims = []
                    m = k2
                    while m < n and toks[m].v == "[":
                        c = match_close(toks, m, "[", "]")
                        dims.append(toks[m + 1:c])
                        m = sig(toks, c + 1)
                    if all(not text(d).strip() for d in dims):
                        # initializer follows
                        if m < n and toks[m].v == "{":
                            c = match_close(toks, m, "{", "}")
                            inner = translate_body(toks[m + 1:c], warn, ctx)
                            out.extend(brace_to_bracket(inner))
                            i = c + 1
                            continue
                    if len(dims) == 1:
                        size = translate_body(dims[0], warn, ctx)
                        if tname in ARRAY_TYPED:
                            out.append(Tok("id", f"new {ARRAY_TYPED[tname]}({text(size)})"))
                        elif tname == "boolean":
                            out.append(Tok("id", f"new Array({text(size)}).fill(false)"))
                        else:
                            out.append(Tok("id", f"new Array({text(size)}).fill(null)"))
                        i = m
                        continue
                    sizes = [text(translate_body(d, warn, ctx)) for d in dims]
                    fill = "0" if tname in ARRAY_TYPED else ("false" if tname == "boolean" else "null")
                    out.append(Tok("id", f"jarray([{', '.join(sizes)}], {fill}, {('\"' + ARRAY_TYPED[tname] + '\"') if tname in ARRAY_TYPED else 'null'})"))
                    i = m
                    continue
                # normal constructor: drop generics
                out.append(Tok("id", "new"))
                out.append(Tok("ws", " "))
                out.append(Tok("id", tname))
                i = k
                continue
        # catch (Type e)
        if t.k == "id" and t.v == "catch":
            j = sig(toks, i + 1)
            c = match_close(toks, j, "(", ")")
            inner = [x for x in toks[j + 1:c] if x.k == "id"]
            out.append(Tok("id", f"catch ({inner[-1].v})"))
            i = c + 1
            continue
        # for (Type x : expr) / for (int i = 0; ...)
        if t.k == "id" and t.v == "for":
            j = sig(toks, i + 1)
            c = match_close(toks, j, "(", ")")
            head = toks[j + 1:c]
            # find top-level ':' (for-each)
            depth = 0
            colon = -1
            for q, x in enumerate(head):
                if x.v in ("(", "[", "{"):
                    depth += 1
                elif x.v in (")", "]", "}"):
                    depth -= 1
                elif x.v == ":" and depth == 0:
                    colon = q
                    break
                elif x.v == "?" and depth == 0:
                    break
            if colon >= 0:
                lhs = [x for x in head[:colon] if x.k == "id"]
                var = lhs[-1].v
                rhs = translate_body(head[colon + 1:], warn, ctx)
                out.append(Tok("id", f"for (const {var} of {text(rhs).strip()})"))
            else:
                inner = translate_body(head, warn, ctx)
                out.append(Tok("id", "for (" + text(inner) + ")"))
            i = c + 1
            continue
        # casts
        if t.k == "op" and t.v == "(":
            j = sig(toks, i + 1)
            if j < n and toks[j].k == "id":
                te = type_end(toks, j) if toks[j].v not in PRIMS else j + 1
                if toks[j].v in PRIMS:
                    k = j + 1
                    while sig(toks, k) < n and toks[sig(toks, k)].v == "[":
                        k = match_close(toks, sig(toks, k), "[", "]") + 1
                    te = k
                if te > 0:
                    k = sig(toks, te)
                    if k < n and toks[k].v == ")":
                        tname = text(toks[j:te]).strip()
                        nxt = sig(toks, k + 1)
                        is_prim = toks[j].v in PRIMS
                        looks_cast = nxt < n and (toks[nxt].k in ("id", "num", "str", "chr") or toks[nxt].v in ("(", "!", "~") or (is_prim and toks[nxt].v in ("-", "+")))
                        if looks_cast and toks[nxt].k == "id" and toks[nxt].v in ("instanceof",):
                            looks_cast = False
                        if looks_cast and (is_prim or tname[:1].isupper()):
                            # find extent of the cast operand (a unary expression)
                            e = unary_end(toks, nxt)
                            operand = translate_body(toks[nxt:e], warn, ctx)
                            ot = text(operand)
                            if tname in ("int", "long") and not re.match(r"\s*Math\.(floor|round|ceil)\(", ot) and not re.fullmatch(r"\s*-?\d+\s*", ot):
                                out.append(Tok("id", f"Math.trunc({ot})"))
                            elif tname == "char":
                                out.append(Tok("id", f"String.fromCharCode({ot})"))
                            elif tname in ("float",):
                                out.append(Tok("id", f"Math.fround({ot})"))
                            else:
                                out.append(Tok("id", f"({ot})" if not re.fullmatch(r"[\w.$]+", ot.strip()) else ot.strip()))
                            i = e
                            continue
        # declarations: Type name (= | ; | , | :)
        if t.k == "id" and (t.v not in NOT_TYPE_START) and not (out and sig_prev_is_dot(out)):
            te = type_end(toks, i)
            if te > 0:
                k = sig(toks, te)
                if k < n and toks[k].k == "id" and toks[k].v not in KEYWORDS:
                    a = sig(toks, k + 1)
                    if a < n and toks[a].v in ("=", ";", ",", ":", ")"):
                        prevsig = last_sig(out)
                        # in parameter lists / lambda params just drop the type
                        if prevsig in ("(", ",") and toks[a].v in (",", ")"):
                            pass
                        else:
                            is_array_decl = "[" in text(toks[i:te])
                            out.append(Tok("id", "let"))
                            out.append(Tok("ws", " "))
                            if is_array_decl:
                                # T[] x = { ... }  ->  let x = [ ... ]
                                b = sig(toks, a + 1) if toks[a].v == "=" else -1
                                if b > 0 and toks[b].v == "{":
                                    c = match_close(toks, b, "{", "}")
                                    out.append(Tok("id", toks[k].v + " = "))
                                    out.extend(brace_to_bracket(translate_body(toks[b + 1:c], warn, ctx)))
                                    i = c + 1
                                    continue
                            i = k
                            continue
                        i = k
                        continue
                    if a < n and toks[a].v == "(" and False:
                        pass
        out.append(t)
        i += 1
    return out


def sig_prev_is_dot(out):
    for t in reversed(out):
        if t.k in ("ws", "lcom", "bcom"):
            continue
        return t.v == "."
    return False


def last_sig(out):
    for t in reversed(out):
        if t.k in ("ws", "lcom", "bcom"):
            continue
        return t.v
    return ""


def unary_end(toks, i):
    """end index of a unary expression starting at i: prefix ops, primary, then .member / call / index chains."""
    n = len(toks)
    while i < n and toks[i].v in ("-", "+", "!", "~"):
        i = sig(toks, i + 1)
    if toks[i].v == "(":
        j = match_close(toks, i, "(", ")") + 1
    elif toks[i].k == "id" and toks[i].v == "new":
        j = sig(toks, i + 1) + 1
        while True:
            k = sig(toks, j)
            if k < n and toks[k].v == ".":
                j = sig(toks, k + 1) + 1
                continue
            break
        k = sig(toks, j)
        if k < n and toks[k].v == "(":
            j = match_close(toks, k, "(", ")") + 1
    else:
        j = i + 1
    while True:
        k = sig(toks, j)
        if k < n and toks[k].v == "(":
            j = match_close(toks, k, "(", ")") + 1
            continue
        if k < n and toks[k].v == "[":
            j = match_close(toks, k, "[", "]") + 1
            continue
        if k < n and toks[k].v == "." and sig(toks, k + 1) < n and toks[sig(toks, k + 1)].k == "id":
            j = sig(toks, k + 1) + 1
            continue
        break
    return j


def brace_to_bracket(toks):
    out = []
    for t in toks:
        if t.k == "op" and t.v == "{":
            out.append(Tok("op", "["))
        elif t.k == "op" and t.v == "}":
            out.append(Tok("op", "]"))
        else:
            out.append(t)
    return [Tok("op", "[")] + out + [Tok("op", "]")]


# ------------------------------------------------------------------ class structure

class Member:
    def __init__(self, kind, name, mods, head, body, params=None, doc=""):
        self.kind, self.name, self.mods, self.head, self.body, self.params, self.doc = kind, name, mods, head, body, params, doc


def split_members(toks):
    """Split a class body token list into members."""
    members = []
    i, n = 0, len(toks)
    start = 0
    doc = []
    while i < n:
        i = sig(toks, i)
        if i >= n:
            break
        # collect leading comments as doc
        j = i
        # read until ; or { at depth 0
        depth = 0
        k = i
        while k < n:
            v = toks[k].v
            if toks[k].k == "op":
                if v in ("(", "["):
                    depth += 1
                elif v in (")", "]"):
                    depth -= 1
                elif v == "=" and depth == 0:
                    # field with initializer: read to ';' at brace depth 0
                    b = 0
                    q = k
                    while q < n:
                        if toks[q].k == "op":
                            if toks[q].v in ("{", "(", "["):
                                b += 1
                            elif toks[q].v in ("}", ")", "]"):
                                b -= 1
                            elif toks[q].v == ";" and b == 0:
                                break
                        q += 1
                    members.append(parse_member(toks[i:q + 1], comments_before(toks, i)))
                    k = q + 1
                    break
                elif v == ";" and depth == 0:
                    members.append(parse_member(toks[i:k + 1], comments_before(toks, i)))
                    k += 1
                    break
                elif v == "{" and depth == 0:
                    c = match_close(toks, k, "{", "}")
                    members.append(parse_member(toks[i:c + 1], comments_before(toks, i)))
                    k = c + 1
                    break
            k += 1
        i = k
    return members


def comments_before(toks, i):
    j = i - 1
    out = []
    while j >= 0 and toks[j].k in ("ws", "lcom", "bcom"):
        if toks[j].k in ("lcom", "bcom"):
            out.insert(0, toks[j].v)
        j -= 1
    return "\n".join(out)


def parse_member(toks, doc):
    sigs = [t for t in toks if t.k not in ("ws", "lcom", "bcom")]
    mods = []
    i = 0
    while i < len(sigs) and (sigs[i].v in MODIFIERS or sigs[i].v == "@"):
        if sigs[i].v == "@":
            i += 2
            continue
        mods.append(sigs[i].v)
        i += 1
    first = sigs[i].v if i < len(sigs) else ""
    if first in ("class", "interface", "enum") or (first == "static" and False):
        name = sigs[i + 1].v
        ob = next(q for q, t in enumerate(toks) if t.v == "{")
        cb = match_close(toks, ob, "{", "}")
        return Member(first, name, mods, toks[:ob], toks[ob + 1:cb], doc=doc)
    if first == "{" or (not mods and first == "{"):
        ob = next(q for q, t in enumerate(toks) if t.v == "{")
        return Member("init", "", mods, [], toks[ob + 1:-1], doc=doc)
    if "static" in mods and first == "{":
        ob = next(q for q, t in enumerate(toks) if t.v == "{")
        return Member("init", "", mods, [], toks[ob + 1:-1], doc=doc)
    # method?  [<T>] Type name ( params ) [throws ...] { body }  or ctor  Name ( params ) {
    # find first '(' at top level and check what precedes
    full = toks
    po = None
    eq = None
    depth = 0
    for q, t in enumerate(full):
        if t.k == "op" and t.v == "=" and depth == 0:
            eq = q
            break
        if t.k == "op" and t.v == "<":
            depth += 1
        if t.k == "op" and t.v == ">":
            depth -= 1
        if t.k == "op" and t.v == "(" and depth == 0:
            po = q
            break
    if po is not None and full[-1].v == "}":
        pc = match_close(full, po, "(", ")")
        name_tok = [t for t in full[:po] if t.k == "id"][-1].v
        params = parse_params(full[po + 1:pc])
        ob = next(q for q in range(pc, len(full)) if full[q].v == "{")
        return Member("method", name_tok, mods, full[:po], full[ob + 1:-1], params=params, doc=doc)
    if po is not None and full[-1].v == ";" and eq is None:
        # abstract/interface method declaration
        name_tok = [t for t in full[:po] if t.k == "id"][-1].v
        return Member("abstract", name_tok, mods, full, [], doc=doc)
    # field(s)
    return Member("field", "", mods, full, [], doc=doc)


def parse_params(toks):
    parts, cur, depth = [], [], 0
    for t in toks:
        if t.k == "op" and t.v in ("<", "(", "["):
            depth += 1
        elif t.k == "op" and t.v in (">", ")", "]"):
            depth -= 1
        if t.k == "op" and t.v == "," and depth == 0:
            parts.append(cur)
            cur = []
        else:
            cur.append(t)
    if any(t.k != "ws" for t in cur):
        parts.append(cur)
    out = []
    for p in parts:
        ids = [t for t in p if t.k == "id" and t.v not in ("final",)]
        varargs = any(t.v == "..." for t in p)
        out.append(("..." if varargs else "") + ids[-1].v)
    return out


def field_declarators(m, warn, ctx):
    """[(name, init_js_or_None, type_text)] for a field member."""
    toks = [t for t in m.head]
    # strip modifiers/annotations
    i = 0
    while True:
        i = sig(toks, i)
        if toks[i].k == "id" and toks[i].v in MODIFIERS:
            i += 1
            continue
        break
    te = type_end(toks, i)
    if te < 0:
        if toks[i].v in PRIMS:
            te = i + 1
            while sig(toks, te) < len(toks) and toks[sig(toks, te)].v == "[":
                te = match_close(toks, sig(toks, te), "[", "]") + 1
        else:
            raise SyntaxError(ctx + ": cannot parse field: " + text(toks))
    ttxt = text(toks[i:te]).strip()
    rest = toks[te:]
    # remove trailing ;
    while rest and rest[-1].k in ("ws", "lcom", "bcom"):
        rest = rest[:-1]
    if rest and rest[-1].v == ";":
        rest = rest[:-1]
    decls, cur, depth = [], [], 0
    for t in rest:
        if t.k == "op" and t.v in ("(", "[", "{"):
            depth += 1
        elif t.k == "op" and t.v in (")", "]", "}"):
            depth -= 1
        if t.k == "op" and t.v == "," and depth == 0:
            decls.append(cur)
            cur = []
        else:
            cur.append(t)
    decls.append(cur)
    out = []
    for d in decls:
        q = sig(d, 0)
        name = d[q].v
        eqi = sig(d, q + 1)
        if eqi < len(d) and d[eqi].v == "=":
            init = d[eqi + 1:]
            b = sig(init, 0)
            if b < len(init) and init[b].v == "{":
                c = match_close(init, b, "{", "}")
                js = text(brace_to_bracket(translate_body(init[b + 1:c], warn, ctx)))
            else:
                js = text(translate_body(init, warn, ctx)).strip()
            out.append((name, js, ttxt))
        else:
            out.append((name, None, ttxt))
    return out


def default_for(ttxt):
    base = ttxt.split("<")[0].strip()
    if "[" in ttxt:
        return "null"
    if base in ("int", "long", "double", "float", "short", "byte", "char"):
        return "0"
    if base == "boolean":
        return "false"
    return "null"


# ------------------------------------------------------------------ this. prefixing

def prefix_members(js_toks, inst, statics, cls, locals_):
    # re-tokenize: some rewrites (for-each headers, casts) emit composite text tokens
    js_toks = tokenize(text(js_toks))
    out = []
    for idx, t in enumerate(js_toks):
        if t.k == "id" and (t.v in inst or t.v in statics) and t.v not in locals_:
            prev = last_sig(out)
            nxt_i = sig(js_toks, idx + 1)
            nxt = js_toks[nxt_i].v if nxt_i < len(js_toks) else ""
            if prev in (".",) or (nxt == ":" and prev in ("{", ",")):
                out.append(t)
                continue
            if prev == "?":
                pass
            out.append(Tok("id", ("this." if t.v in inst else cls + ".") + t.v))
            continue
        out.append(t)
    return out


def collect_locals(js_text):
    names = set(re.findall(r"\b(?:let|const)\s+([A-Za-z_$][\w$]*)", js_text))
    for m in re.finditer(r"\blet\s+[^;]*;", js_text):
        for x in re.findall(r",\s*([A-Za-z_$][\w$]*)\s*=", m.group(0)):
            names.add(x)
    names |= set(re.findall(r"\(([A-Za-z_$][\w$]*(?:\s*,\s*[A-Za-z_$][\w$]*)*)\)\s*=>", js_text) and
                 [y.strip() for x in re.findall(r"\(([A-Za-z_$][\w$]*(?:\s*,\s*[A-Za-z_$][\w$]*)*)\)\s*=>", js_text) for y in x.split(",")] or [])
    names |= set(re.findall(r"\b([A-Za-z_$][\w$]*)\s*=>", js_text))
    names |= set(re.findall(r"catch \((\w+)\)", js_text))
    return names


# ------------------------------------------------------------------ class emit

def emit_class(m, warn, cls_mode, depth_name, exported=True):
    """Emit a JS class for an instance (or nested) class member m."""
    name = m.name
    members = split_members(m.body)
    fields, sfields, methods, ctors, nested = [], [], [], [], []
    for x in members:
        if x.kind == "field":
            (sfields if "static" in x.mods else fields).append(x)
        elif x.kind == "method":
            if x.name == name and not [t for t in x.head if t.k == "id" and t.v not in MODIFIERS and t.v != name]:
                ctors.append(x)
            else:
                methods.append(x)
        elif x.kind in ("class",):
            nested.append(x)
        elif x.kind == "init":
            warn(f"{name}: instance/static init block needs a hand port")
    inst = set()
    statics = set()
    fdecls = []
    for f in fields:
        for (fn, init, tt) in field_declarators(f, warn, name):
            inst.add(fn)
            fdecls.append((fn, init, tt))
    sdecls = []
    for f in sfields:
        for (fn, init, tt) in field_declarators(f, warn, name):
            statics.add(fn)
            sdecls.append((fn, init, tt))
    seen = {}
    for mm in methods:
        (statics if "static" in mm.mods else inst).add(mm.name)
        seen[mm.name] = seen.get(mm.name, 0) + 1
    for k2, v in seen.items():
        if v > 1:
            warn(f"{name}.{k2}: {v} overloads, merge by hand")
    lines = []
    if m.doc:
        lines.append(m.doc)
    lines.append(("export " if exported else "") + f"class {name}")
    lines.append("{")
    for x in nested:
        warn(f"{name}: nested class {x.name} emitted after")
    for (fn, init, tt) in sdecls:
        v = init if init is not None else default_for(tt)
        lines.append(f"\tstatic {fn} = {v};")
    # constructor
    if len(ctors) > 1:
        warn(f"{name}: {len(ctors)} constructors, merge by hand")
    ctor = ctors[0] if ctors else None
    params = ctor.params if ctor else []
    lines.append(f"\tconstructor({', '.join(params)})")
    lines.append("\t{")
    for (fn, init, tt) in fdecls:
        v = init if init is not None else default_for(tt)
        lines.append(f"\t\tthis.{fn} = {v};")
    if ctor:
        body = translate_body(ctor.body, warn, name + ".<init>")
        loc = collect_locals(text(body)) | set(p.lstrip(".") for p in params)
        body = prefix_members(body, inst, statics, name, loc)
        lines.append(reindent(text(body), 2))
    lines.append("\t}")
    for mm in methods:
        body = translate_body(mm.body, warn, name + "." + mm.name)
        loc = collect_locals(text(body)) | set(p.lstrip(".") for p in mm.params)
        shadow = loc & (inst | statics)
        if shadow:
            warn(f"{name}.{mm.name}: locals shadow members {sorted(shadow)} (not prefixed there)")
        body = prefix_members(body, inst, statics, name, loc)
        if mm.doc:
            lines.append(indent_doc(mm.doc, 1))
        st = "static " if "static" in mm.mods else ""
        lines.append(f"\t{st}{mm.name}({', '.join(mm.params)})")
        lines.append("\t{")
        lines.append(reindent(text(body), 2))
        lines.append("\t}")
    lines.append("}")
    out = "\n".join(lines)
    for x in nested:
        out += "\n\n" + emit_class(x, warn, cls_mode, x.name)
    return out


def indent_doc(doc, n):
    return "\n".join("\t" * n + l.strip() for l in doc.split("\n"))


def reindent(s, n):
    lines = s.strip("\n").split("\n")
    # normalise leading tabs relative to the minimum
    def lead(l):
        return len(l) - len(l.lstrip("\t"))
    nonempty = [l for l in lines if l.strip()]
    if not nonempty:
        return ""
    base = min(lead(l) for l in nonempty[1:]) if len(nonempty) > 1 else lead(nonempty[0])
    out = []
    for i, l in enumerate(lines):
        if not l.strip():
            out.append("")
            continue
        if i == 0 and not l.startswith("\t"):
            out.append("\t" * n + l.strip())
        else:
            out.append("\t" * (n + max(0, lead(l) - base)) + l.lstrip("\t"))
    return "\n".join(out)


def emit_module(top, warn):
    """Static-only class -> module-level exports."""
    members = split_members(top.body)
    names = {}
    out = []
    for x in members:
        if x.kind == "method":
            names[x.name] = names.get(x.name, 0) + 1
    for k, v in names.items():
        if v > 1:
            warn(f"{top.name}.{k}: {v} overloads, merge by hand")
    for x in members:
        if x.doc:
            out.append(x.doc)
        if x.kind == "field":
            for (fn, init, tt) in field_declarators(x, warn, top.name):
                kw = "const" if "final" in x.mods else "let"
                v = init if init is not None else default_for(tt)
                ex = "export " if "private" not in x.mods else ""
                out.append(f"{ex}{kw} {fn} = {v};")
        elif x.kind == "method":
            if x.name == top.name:
                continue  # private constructor
            body = translate_body(x.body, warn, top.name + "." + x.name)
            ex = "export " if "private" not in x.mods else ""
            out.append(f"{ex}function {x.name}({', '.join(x.params)})")
            out.append("{")
            out.append(reindent(text(body), 1))
            out.append("}")
        elif x.kind == "class":
            out.append(emit_class(x, warn, False, x.name))
        elif x.kind == "init":
            body = translate_body(x.body, warn, top.name + ".<clinit>")
            out.append("// static initialiser")
            out.append("{")
            out.append(reindent(text(body), 1))
            out.append("}")
        elif x.kind in ("interface", "abstract"):
            out.append(f"// (interface {x.name} omitted)")
        out.append("")
    return "\n".join(out)


def main():
    args = sys.argv[1:]
    src, dst = args[0], args[1]
    class_mode = "--class-mode" in args
    imports = ""
    if "--imports" in args:
        imports = args[args.index("--imports") + 1]
    warnings = []
    warn = warnings.append
    toks = tokenize(open(src, encoding="utf-8").read())
    # drop package/import statements
    clean, i = [], 0
    while i < len(toks):
        t = toks[i]
        if t.k == "id" and t.v in ("package", "import") and (not clean or last_sig(clean) in (";", "", "}")):
            while toks[i].v != ";":
                i += 1
            i += 1
            continue
        clean.append(t)
        i += 1
    members = split_members(clean)
    out = ["// Generated from " + src.split("src/main/java/")[-1] + " by web/tools/j2js.py, then reviewed by hand.", imports, ""]
    for m in members:
        if m.kind != "class":
            continue
        if class_mode:
            out.append(emit_class(m, warn, True, m.name))
        else:
            out.append(emit_module(m, warn))
    js = "\n".join(out)
    # whole-text fixups
    js = re.sub(r"\.length\(\)", ".length", js)
    open(dst, "w", encoding="utf-8").write(js)
    for w in warnings:
        print("WARN", w)
    # report possible integer divisions
    for ln, line in enumerate(js.split("\n"), 1):
        code = re.sub(r'"(?:\\.|[^"\\])*"', '""', line)
        code = re.sub(r"//.*", "", code)
        if re.search(r"[^/*]/[^/*=]", code) and "/ 2.0" not in code:
            print(f"DIV {dst}:{ln}: {line.strip()[:140]}")


if __name__ == "__main__":
    main()
