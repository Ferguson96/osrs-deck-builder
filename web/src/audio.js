// Music and sound effects for the web version. The sounds are the desktop game's synthesised
// audio, pre-rendered to files (see AudioExport); this module mixes them like the desktop mixer:
// crossfading music, ducking under jingles, and master / music / effects volumes.

const DEFAULTS = { master: 100, music: 85, sfx: 95 };
const MUSIC_GAIN = .7, DUCK = .3, XFADE = .9;
const KEY = "wildbound.audio";

let ctx = null;
let masterBus, musicBus, sfxBus, duckBus;
let index = null;
const vol = { ...DEFAULTS };
const sfxBuf = new Map();
const sfxLoading = new Map();
const musicBuf = new Map(); // decoded, least recently used first
const musicLoading = new Map();
let wanted = null;
let current = null; // { id, src, gain }
const lastPlayed = new Map();
let pending = [];

try { Object.assign(vol, JSON.parse(localStorage.getItem(KEY) || "{}")); } catch (e) { /* defaults */ }

const curve = (v) => (v / 100) * (v / 100);

export function volume(which) { return vol[which]; }

export function setVolume(which, v, save)
{
	vol[which] = Math.max(0, Math.min(100, Math.round(v)));
	apply();
	if (save) localStorage.setItem(KEY, JSON.stringify(vol));
}

export function resetVolumes()
{
	Object.assign(vol, DEFAULTS);
	apply();
	localStorage.setItem(KEY, JSON.stringify(vol));
}

function apply()
{
	if (!ctx) return;
	const t = ctx.currentTime;
	masterBus.gain.setTargetAtTime(curve(vol.master), t, .03);
	musicBus.gain.setTargetAtTime(MUSIC_GAIN * curve(vol.music), t, .03);
	sfxBus.gain.setTargetAtTime(curve(vol.sfx), t, .03);
}

/** True once sound can play (after the first tap on iPhones). */
export function started() { return ctx != null && ctx.state === "running"; }

/**
 * Create the audio graph. Browsers (iOS Safari in particular) only allow this from a user gesture,
 * so it is called from the first tap or key press.
 */
export async function unlock()
{
	if (!ctx)
	{
		const AC = window.AudioContext || window.webkitAudioContext;
		if (!AC) return;
		try { if (navigator.audioSession) navigator.audioSession.type = "playback"; } catch (e) { /* older Safari */ }
		ctx = new AC({ latencyHint: "interactive" });
		masterBus = ctx.createGain();
		const comp = ctx.createDynamicsCompressor();
		comp.threshold.value = -6; comp.knee.value = 6; comp.ratio.value = 4; comp.attack.value = .003; comp.release.value = .12;
		masterBus.connect(comp).connect(ctx.destination);
		musicBus = ctx.createGain();
		duckBus = ctx.createGain();
		musicBus.connect(duckBus).connect(masterBus);
		sfxBus = ctx.createGain();
		sfxBus.connect(masterBus);
		apply();
		// a silent buffer started inside the gesture fully unlocks iOS
		const b = ctx.createBuffer(1, 1, 22050);
		const s = ctx.createBufferSource();
		s.buffer = b; s.connect(ctx.destination); s.start(0);
		document.addEventListener("visibilitychange", () =>
		{
			if (!ctx) return;
			if (document.hidden) ctx.suspend(); else ctx.resume();
		});
	}
	if (ctx.state !== "running") { try { await ctx.resume(); } catch (e) { /* ignored */ } }
	if (wanted && (!current || current.id !== wanted)) startMusic(wanted);
	const p = pending; pending = [];
	for (const [n, d] of p) play(n, d);
}

async function loadIndex()
{
	if (!index) index = await fetch("assets/audio/index.json").then(r => r.json());
	return index;
}

async function decode(url)
{
	const data = await fetch(url).then(r => { if (!r.ok) throw new Error(url); return r.arrayBuffer(); });
	return await new Promise((ok, bad) => ctx.decodeAudioData(data, ok, bad));
}

function sfxBuffer(name)
{
	if (sfxBuf.has(name)) return Promise.resolve(sfxBuf.get(name));
	if (!sfxLoading.has(name))
		sfxLoading.set(name, decode("assets/audio/sfx/" + name + ".mp3").then(b => { sfxBuf.set(name, b); return b; }).catch(() => null));
	return sfxLoading.get(name);
}

const STINGS = ["victory", "fanfare", "lose", "win", "hatch"];

/** Play a sound effect, optionally after a delay in milliseconds. */
export function play(name, delayMs = 0)
{
	if (!name) return;
	if (!ctx || ctx.state !== "running") { if (pending.length < 8 && delayMs < 400) pending.push([name, 0]); return; }
	if (vol.sfx === 0 || vol.master === 0) return;
	const at = performance.now() + delayMs;
	const last = lastPlayed.get(name);
	if (last != null && Math.abs(at - last) < 45) return;
	lastPlayed.set(name, at);
	const when = ctx.currentTime + Math.max(0, delayMs) / 1000;
	sfxBuffer(name).then(b =>
	{
		if (!b) return;
		const s = ctx.createBufferSource();
		s.buffer = b;
		s.connect(sfxBus);
		const t = Math.max(when, ctx.currentTime);
		s.start(t);
		if (STINGS.includes(name)) duck(t, b.duration);
	});
}

function duck(t, dur)
{
	const g = duckBus.gain;
	g.cancelScheduledValues(t);
	g.setTargetAtTime(DUCK, t, .03);
	g.setTargetAtTime(1, t + Math.max(.2, dur - .3), .35);
}

async function musicBuffer(id)
{
	if (musicBuf.has(id))
	{
		const b = musicBuf.get(id);
		musicBuf.delete(id); musicBuf.set(id, b); // most recently used
		return b;
	}
	if (!musicLoading.has(id))
	{
		musicLoading.set(id, (async () =>
		{
			try
			{
				const b = await decode("assets/audio/music/" + id + ".mp3");
				musicBuf.set(id, b);
				// decoded music is large: keep only the few most recent tracks
				while (musicBuf.size > 2)
				{
					const old = musicBuf.keys().next().value;
					if (current && current.id === old) { const keep = musicBuf.get(old); musicBuf.delete(old); musicBuf.set(old, keep); if (musicBuf.size <= 2) break; continue; }
					musicBuf.delete(old);
				}
				return b;
			}
			catch (e) { return null; }
			finally { musicLoading.delete(id); }
		})());
	}
	return musicLoading.get(id);
}

/** Switch the music (crossfading); null fades it out. */
export function music(id)
{
	if (id === wanted) return;
	wanted = id;
	if (!ctx || ctx.state !== "running") return;
	startMusic(id);
}

async function startMusic(id)
{
	if (id == null) { fadeOutCurrent(); return; }
	const idx = await loadIndex();
	const len = idx.music[id];
	if (len == null) return;
	const b = await musicBuffer(id);
	if (!b || wanted !== id || (current && current.id === id)) return;
	fadeOutCurrent();
	const src = ctx.createBufferSource();
	src.buffer = b;
	src.loop = true;
	src.loopStart = idx.pad;
	src.loopEnd = idx.pad + len;
	const gain = ctx.createGain();
	gain.gain.setValueAtTime(0, ctx.currentTime);
	gain.gain.linearRampToValueAtTime(1, ctx.currentTime + XFADE);
	src.connect(gain).connect(musicBus);
	src.start(0, idx.pad);
	current = { id, src, gain };
}

function fadeOutCurrent()
{
	if (!current) return;
	const { src, gain } = current;
	const t = ctx.currentTime;
	gain.gain.cancelScheduledValues(t);
	gain.gain.setValueAtTime(gain.gain.value, t);
	gain.gain.linearRampToValueAtTime(0, t + XFADE);
	src.stop(t + XFADE + .05);
	current = null;
}

/** Download a track ahead of time so a later switch is quick (decoding happens on switch). */
const fetched = new Set();
export function prepare(id)
{
	if (fetched.has(id)) return;
	fetched.add(id);
	loadIndex().then(idx => { if (idx.music[id] != null) fetch("assets/audio/music/" + id + ".mp3").catch(() => fetched.delete(id)); });
}
