// Java-compatible building blocks used by the code translated from the desktop game
// (web/tools/j2js.py). The goal is identical behaviour, not a full JDK: java.util.Random
// produces the exact same numbers, LinkedHashMap/HashSet keep Java's ordering rules, and
// arrays get the List methods the game logic calls (size, get, add, remove, contains, ...).

// ------------------------------------------------------------------ java.util.Random

const TWO24 = 16777216, TWO48 = 281474976710656;
const MUL_HI = 0x5DE, MUL_LO = 0xECE66D; // 0x5DEECE66D split into 24-bit halves

/** java.util.Random, bit for bit. */
export class JRandom
{
	constructor(seed)
	{
		if (seed === undefined) seed = Math.floor(Math.random() * 2 ** 47);
		this.setSeed(seed);
	}

	setSeed(seed)
	{
		const s = (BigInt.asUintN(64, BigInt(seed)) ^ 0x5DEECE66Dn) & ((1n << 48n) - 1n);
		this.hi = Number(s >> 24n);
		this.lo = Number(s & 0xFFFFFFn);
		this.haveGauss = false;
	}

	next(bits)
	{
		const sLo = this.lo, sHi = this.hi;
		const p0 = sLo * MUL_LO + 0xB;
		const carry = Math.floor(p0 / TWO24);
		this.lo = p0 - carry * TWO24;
		this.hi = (sHi * MUL_LO + sLo * MUL_HI + carry) % TWO24;
		return Math.floor((this.hi * TWO24 + this.lo) / 2 ** (48 - bits)) | 0;
	}

	nextInt(bound)
	{
		if (bound === undefined) return this._n(32);
		if (bound <= 0) throw new Error("bound must be positive");
		if ((bound & -bound) === bound) return Math.floor(bound * this._n(31) / 2147483648);
		let bits, val;
		do
		{
			bits = this._n(31);
			val = bits % bound;
		} while (((bits - val + (bound - 1)) | 0) < 0);
		return val;
	}

	nextDouble() { return (this._n(26) * 134217728 + this._n(27)) / 9007199254740992; }
	nextFloat() { return this._n(24) / 16777216; }
	nextBoolean() { return this._n(1) !== 0; }
	nextLong() { return this._n(32) * 4294967296 + this._n(32); }

	nextGaussian()
	{
		if (this.haveGauss) { this.haveGauss = false; return this.nextGauss; }
		let v1, v2, s;
		do
		{
			v1 = 2 * this.nextDouble() - 1;
			v2 = 2 * this.nextDouble() - 1;
			s = v1 * v1 + v2 * v2;
		} while (s >= 1 || s === 0);
		const mul = Math.sqrt(-2 * Math.log(s) / s); // StrictMath in Java; identical for these inputs in practice
		this.nextGauss = v2 * mul;
		this.haveGauss = true;
		return v1 * mul;
	}

	_n(bits) { return this.next(bits); }
}

// ------------------------------------------------------------------ hash codes and HashMap order

/** String.hashCode() */
export function hashCode(s)
{
	let h = 0;
	for (let i = 0; i < s.length; i++) h = (Math.imul(31, h) + s.charCodeAt(i)) | 0;
	return h;
}

function keyHash(k)
{
	if (typeof k === "string") return hashCode(k);
	if (typeof k === "number") return k | 0; // Integer.hashCode
	if (typeof k === "boolean") return k ? 1231 : 1237;
	throw new Error("no Java hash for " + typeof k);
}

/**
 * The iteration order Java's HashMap/HashSet would give these keys (inserted in this order into
 * a default-capacity table). Within a bucket Java keeps insertion order, also across resizes.
 */
export function javaHashOrder(keys, initialCapacity = 16)
{
	let cap = initialCapacity;
	let n = 0;
	for (let i = 0; i < keys.length; i++) { n++; if (n > cap * 0.75) cap *= 2; }
	const withIdx = keys.map((k, i) =>
	{
		const h = keyHash(k);
		return { k, i, b: (h ^ (h >>> 16)) & (cap - 1) };
	});
	withIdx.sort((a, b) => a.b - b.b || a.i - b.i);
	return withIdx.map(x => x.k);
}

// ------------------------------------------------------------------ collections

/** LinkedHashMap (and HashMap where only lookups matter). */
export class JMap extends Map
{
	constructor(src)
	{
		super();
		if (src instanceof Map) for (const [k, v] of src) super.set(k, v);
		else if (src && typeof src === "object") for (const k of Object.keys(src)) super.set(k, src[k]);
	}
	get(k) { const v = super.get(k); return v === undefined ? null : v; }
	put(k, v) { const old = this.get(k); super.set(k, v); return old; }
	containsKey(k) { return super.has(k); }
	containsValue(v) { for (const x of super.values()) if (x === v) return true; return false; }
	getOrDefault(k, d) { return super.has(k) ? super.get(k) : d; }
	putIfAbsent(k, v) { if (!super.has(k) || super.get(k) == null) { super.set(k, v); return null; } return super.get(k); }
	computeIfAbsent(k, f) { if (!super.has(k) || super.get(k) == null) super.set(k, f(k)); return super.get(k); }
	merge(k, v, f) { const o = this.get(k); const n = o == null ? v : f(o, v); if (n == null) super.delete(k); else super.set(k, n); return n; }
	remove(k) { const o = this.get(k); super.delete(k); return o; }
	putAll(m) { for (const [k, v] of m) super.set(k, v); }
	size() { return super.size; }
	isEmpty() { return super.size === 0; }
	keySet() { return [...super.keys()]; }
	values() { return [...super.values()]; }
	entrySet()
	{
		const self = this;
		return [...super.entries()].map(([k, v]) => ({ getKey: () => k, getValue: () => v, setValue: (n) => { self.put(k, n); }, key: k, value: v }));
	}
	toJSON() { const o = {}; for (const [k, v] of super.entries()) o[k] = v; return o; }
}

/** LinkedHashSet semantics (insertion order); add() returns whether it was new, like Java. */
export class JSet extends Set
{
	constructor(src)
	{
		super();
		if (src) for (const x of src) super.add(x);
	}
	add(x) { if (super.has(x)) return false; super.add(x); return true; }
	contains(x) { return super.has(x); }
	remove(x) { return super.delete(x); }
	addAll(xs) { let ch = false; for (const x of xs) ch = this.add(x) || ch; return ch; }
	size() { return super.size; }
	isEmpty() { return super.size === 0; }
	toJSON() { return [...this]; }
}

// "new ArrayList<>(x)" and friends in translated code
export function ArrayList(src) { return src ? Array.from(src) : []; }
export function LinkedHashMap(src) { return new JMap(src); }
export function HashMap(src) { return new JMap(src); }
export function TreeMap(src) { return new JMap(src); }
export function HashSet(src) { return new JSet(src); }
export function LinkedHashSet(src) { return new JSet(src); }

const def = (proto, name, fn) => Object.defineProperty(proto, name, { value: fn, writable: true, configurable: true, enumerable: false });

// List methods on arrays
def(Array.prototype, "size", function () { return this.length; });
def(Array.prototype, "get", function (i) { if (i < 0 || i >= this.length) throw new RangeError("index " + i + " of " + this.length); return this[i]; });
def(Array.prototype, "set", function (i, v) { const o = this[i]; this[i] = v; return o; });
def(Array.prototype, "add", function (a, b) { if (arguments.length === 2) this.splice(a, 0, b); else this.push(a); return true; });
def(Array.prototype, "addAll", function (a, b) { if (arguments.length === 2) this.splice(a, 0, ...b); else for (const x of a) this.push(x); return true; });
def(Array.prototype, "isEmpty", function () { return this.length === 0; });
def(Array.prototype, "contains", function (x) { return this.indexOf(x) >= 0; });
def(Array.prototype, "remove", function (x)
{
	if (typeof x === "number") { if (x < 0 || x >= this.length) throw new RangeError("index " + x); return this.splice(x, 1)[0]; }
	const i = this.indexOf(x);
	if (i < 0) return false;
	this.splice(i, 1);
	return true;
});
def(Array.prototype, "removeIf", function (f) { let ch = false; for (let i = this.length - 1; i >= 0; i--) if (f(this[i])) { this.splice(i, 1); ch = true; } return ch; });
def(Array.prototype, "clear", function () { this.length = 0; });
def(Array.prototype, "subList", function (a, b) { return this.slice(a, b); });
// streams: an array is its own stream
def(Array.prototype, "stream", function () { return this; });
def(Array.prototype, "anyMatch", function (f) { return this.some(f); });
def(Array.prototype, "noneMatch", function (f) { return !this.some(f); });
def(Array.prototype, "allMatch", function (f) { return this.every(f); });
def(Array.prototype, "count", function () { return this.length; });
def(Array.prototype, "collect", function (c) { return c(this); });
def(Array.prototype, "limit", function (n) { return this.slice(0, n); });
def(Array.prototype, "sorted", function (cmp) { return [...this].sort(cmp || naturalOrder); });
def(Array.prototype, "mapToInt", function (f) { return this.map(f); });
def(Array.prototype, "mapToDouble", function (f) { return this.map(f); });
def(Array.prototype, "sum", function () { let s = 0; for (const x of this) s += x; return s; });
def(Array.prototype, "max", function (cmp) { return this.length ? this.reduce((a, b) => (cmp ? cmp(a, b) : a - b) >= 0 ? a : b) : null; });
def(Array.prototype, "toArray", function () { return [...this]; });
def(Array.prototype, "boxed", function () { return this; });
def(Array.prototype, "distinct", function () { return [...new Set(this)]; });

// String methods
def(String.prototype, "equals", function (o) { return this === o; });
def(String.prototype, "equalsIgnoreCase", function (o) { return o != null && this.toLowerCase() === o.toLowerCase(); });
def(String.prototype, "contains", function (s) { return this.includes(s); });
def(String.prototype, "isEmpty", function () { return this.length === 0; });
def(String.prototype, "hashCode", function () { return hashCode(this); });
def(String.prototype, "compareTo", function (o) { return this < o ? -1 : this > o ? 1 : 0; });
def(String.prototype, "getAsString", function () { return String(this); });
def(Number.prototype, "equals", function (o) { return Number(this) === o; });
def(Boolean.prototype, "equals", function (o) { return Boolean(this) === o; });
String.join = (sep, parts) => Array.from(parts).join(sep);
String.valueOf = (x) => String(x);

function naturalOrder(a, b) { return a < b ? -1 : a > b ? 1 : 0; }

export const Arrays = {
	asList: (...a) => (a.length === 1 && Array.isArray(a[0]) ? a[0] : a),
	fill: (arr, v) => arr.fill(v),
	stream: (arr) => Array.from(arr),
	copyOf: (arr, n) => { const o = new arr.constructor(n); o.set ? o.set(arr.subarray ? arr.subarray(0, Math.min(n, arr.length)) : arr.slice(0, n)) : arr.slice(0, n).forEach((x, i) => (o[i] = x)); return o; },
	sort: (arr, cmp) => arr.sort(cmp || naturalOrder),
};

export const Collections = {
	shuffle(list, rnd)
	{
		for (let i = list.length; i > 1; i--)
		{
			const j = rnd.nextInt(i);
			const t = list[i - 1]; list[i - 1] = list[j]; list[j] = t;
		}
	},
	emptyList: () => [],
	singletonList: (x) => [x],
	unmodifiableList: (x) => x,
	sort: (list, cmp) => list.sort(cmp || naturalOrder),
	reverse: (list) => list.reverse(),
	max: (list) => list.reduce((a, b) => (b > a ? b : a)),
};

export const Collectors = {
	toList: () => (a) => [...a],
	joining: (sep = "") => (a) => a.join(sep),
};

export const Integer = { MAX_VALUE: 2147483647, MIN_VALUE: -2147483648, parseInt: (s) => { const n = Number.parseInt(s, 10); if (Number.isNaN(n)) throw new Error("NumberFormatException: " + s); return n; }, sum: (a, b) => a + b, compare: (a, b) => (a < b ? -1 : a > b ? 1 : 0) };
export const Double = { compare: (a, b) => (a < b ? -1 : a > b ? 1 : 0), MAX_VALUE: Number.MAX_VALUE };
export const Long = { MAX_VALUE: Number.MAX_SAFE_INTEGER };
export const System = { currentTimeMillis: () => Date.now(), nanoTime: () => Math.round(performance.now() * 1e6) };

export class StringBuilder
{
	constructor(s = "") { this.s = String(s); }
	append(x) { this.s += x; return this; }
	get length() { return this.s.length; }
	toString() { return this.s; }
}

// Java Math extras
Math.floorMod = (a, b) => ((a % b) + b) % b;
Math.floorDiv = (a, b) => Math.floor(a / b);
Math.toRadians = (d) => (d * Math.PI) / 180;
Math.toDegrees = (r) => (r * 180) / Math.PI;
Math.signum = Math.sign;

/** Integer division with Java semantics (truncate toward zero). */
export function idiv(a, b) { return Math.trunc(a / b); }

/** new T[a][b]... */
export function jarray(dims, fill, typed)
{
	if (dims.length === 1) return typed ? new globalThis[typed](dims[0]) : new Array(dims[0]).fill(fill);
	const out = new Array(dims[0]);
	for (let i = 0; i < dims[0]; i++) out[i] = jarray(dims.slice(1), fill, typed);
	return out;
}
