package com.wildbound.audio;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Composes and renders the looping soundtrack. Each track is a fixed seed plus a style:
 * key, mode, tempo, two chord progressions, an instrument palette and accompaniment patterns.
 * The melody is built like a real tune: a four-bar phrase from a motif (bar 3 sequences bar 1),
 * repeated with a new ending, a contrasting B phrase, then the opening phrase again with a
 * full cadence. Pads move to the nearest chord voicing, and timing and velocity are humanized.
 */
final class Music
{
	private Music() { }

	static final int[] MAJOR = {0, 2, 4, 5, 7, 9, 11}, MINOR = {0, 2, 3, 5, 7, 8, 10}, DORIAN = {0, 2, 3, 5, 7, 9, 10},
		LYDIAN = {0, 2, 4, 6, 7, 9, 11}, PHRYGIAN = {0, 1, 3, 5, 7, 8, 10}, MIXO = {0, 2, 4, 5, 7, 9, 10}, HARMONIC = {0, 2, 3, 5, 7, 8, 11};

	static final class Style
	{
		double bpm = 100, swing, reverb = .3, echo;
		int root = 60;
		int[] mode = MAJOR, progA = {0, 4, 5, 3}, progB = {3, 4, 5, 4};
		String lead = "flute", arp = "pluck8", pad = "soft", bass = "bounce", drums = "light", rhythm = "lively";
		boolean harmony, crackle, octaveLead;
		long seed = 1;
		double leadVol = 1, arpVol = 1, padVol = 1, bassVol = 1, drumVol = 1;
	}

	/** Track ids: title, camp, map1..5, battle1..5, boss1..5. */
	static Style style(String id)
	{
		Style s = new Style();
		int act = id.length() > 0 && Character.isDigit(id.charAt(id.length() - 1)) ? id.charAt(id.length() - 1) - '0' : 1;
		String kind = id.replaceAll("\\d", "");
		switch (kind)
		{
			case "title":
				s.bpm = 92; s.root = 60; s.mode = MAJOR; s.progA = new int[]{0, 4, 5, 3}; s.progB = new int[]{5, 3, 0, 4};
				s.lead = "flute"; s.arp = "pluck8"; s.pad = "soft"; s.bass = "bounce"; s.drums = "light"; s.rhythm = "lively";
				s.harmony = true; s.echo = .22; s.reverb = .35; s.seed = 7101;
				break;
			case "camp":
				s.bpm = 72; s.root = 55; s.mode = MAJOR; s.progA = new int[]{0, 5, 3, 4}; s.progB = new int[]{3, 0, 1, 4};
				s.lead = "flute"; s.arp = "guitar"; s.pad = "soft"; s.bass = "long"; s.drums = "none"; s.rhythm = "calm";
				s.crackle = true; s.reverb = .28; s.leadVol = .7; s.seed = 4410;
				break;
			case "battle":
			{
				int[] roots = {57, 57, 62, 59, 64, 60};
				s.bpm = 138; s.root = roots[act]; s.mode = MINOR; s.progA = new int[]{0, 5, 2, 6}; s.progB = new int[]{3, 5, 6, 4};
				s.lead = act == 3 ? "bellLead" : act == 2 ? "reed" : "saw"; s.arp = "chip16"; s.pad = "strings"; s.bass = "pulse8"; s.drums = "drive"; s.rhythm = "driving";
				s.reverb = .18; s.echo = .12; s.seed = 900 + act * 17; s.arpVol = .8;
				break;
			}
			case "boss":
			{
				int[] roots = {57, 57, 62, 59, 64, 62};
				s.bpm = 150; s.root = roots[act]; s.mode = HARMONIC; s.progA = new int[]{0, 5, 3, 4}; s.progB = new int[]{3, 0, 5, 4};
				s.lead = "saw"; s.octaveLead = true; s.arp = "chip16"; s.pad = "strings"; s.bass = "pulse8"; s.drums = "boss"; s.rhythm = "driving";
				s.reverb = .2; s.seed = 1500 + act * 31; s.arpVol = .7;
				break;
			}
			default: // map
				switch (act)
				{
					case 2:
						s.bpm = 84; s.root = 62; s.mode = DORIAN; s.progA = new int[]{0, 3, 0, 6}; s.progB = new int[]{2, 3, 6, 0};
						s.lead = "kalimba"; s.arp = "kalimba"; s.pad = "dark"; s.bass = "long"; s.drums = "forest"; s.rhythm = "calm";
						s.reverb = .4; s.echo = .25; s.seed = 2202;
						break;
					case 3:
						s.bpm = 76; s.root = 64; s.mode = LYDIAN; s.progA = new int[]{0, 1, 0, 1}; s.progB = new int[]{5, 1, 4, 0};
						s.lead = "celesta"; s.arp = "bell8"; s.pad = "strings"; s.bass = "long"; s.drums = "ice"; s.rhythm = "calm";
						s.reverb = .55; s.echo = .3; s.seed = 3303; s.arpVol = .6;
						break;
					case 4:
						s.bpm = 96; s.root = 64; s.mode = PHRYGIAN; s.progA = new int[]{0, 1, 0, 6}; s.progB = new int[]{5, 1, 6, 0};
						s.lead = "reed"; s.arp = "none"; s.pad = "dark"; s.bass = "dark"; s.drums = "fire"; s.rhythm = "lively";
						s.reverb = .3; s.seed = 4404;
						break;
					case 5:
						s.bpm = 100; s.root = 62; s.mode = MIXO; s.progA = new int[]{0, 6, 3, 0}; s.progB = new int[]{4, 3, 6, 0};
						s.lead = "horn"; s.arp = "pluck8"; s.pad = "strings"; s.bass = "bounce"; s.drums = "epic"; s.rhythm = "lively";
						s.harmony = true; s.reverb = .4; s.seed = 5505;
						break;
					default:
						s.bpm = 108; s.root = 65; s.mode = MAJOR; s.progA = new int[]{0, 3, 5, 4}; s.progB = new int[]{3, 4, 2, 5};
						s.lead = "whistle"; s.arp = "uke"; s.pad = "soft"; s.bass = "bounce"; s.drums = "light"; s.rhythm = "lively";
						s.swing = .18; s.reverb = .25; s.echo = .15; s.seed = 1101;
				}
		}
		return s;
	}

	// ---------------------------------------------------------------- theory helpers

	private static int pitch(Style s, int base, int idx)
	{
		return base + 12 * Math.floorDiv(idx, 7) + s.mode[Math.floorMod(idx, 7)];
	}

	private static boolean chordTone(int idx, int deg)
	{
		int r = Math.floorMod(idx - deg, 7);
		return r == 0 || r == 2 || r == 4;
	}

	static final class Note
	{
		final double pos, len;
		final int idx;
		final double vel;
		Note(double pos, double len, int idx, double vel) { this.pos = pos; this.len = len; this.idx = idx; this.vel = vel; }
	}

	private static final int[][] CALM = {{4, 4}, {3, 1, 4}, {2, 2, 4}, {2, 2, 2, 2}, {3, 3, 2}, {6, 2}, {2, 1, 1, 4}};
	private static final int[][] LIVELY = {{2, 1, 1, 2, 2}, {1, 1, 2, 2, 2}, {2, 2, 1, 1, 2}, {3, 1, 2, 2}, {2, 1, 1, 4}, {3, 3, 2}, {2, 2, 2, 2}};
	private static final int[][] DRIVING = {{1, 1, 2, 1, 1, 2}, {2, 1, 1, 2, 1, 1}, {3, 3, 2}, {2, 2, 1, 1, 2}, {1, 1, 1, 1, 2, 2}, {3, 1, 2, 2}};
	private static final int[][] CADENCE = {{2, 2, 4}, {1, 1, 6}, {3, 1, 4}, {8}, {2, 6}};

	private static int[] pickRhythm(Style s, Random r)
	{
		int[][] t = "calm".equals(s.rhythm) ? CALM : "driving".equals(s.rhythm) ? DRIVING : LIVELY;
		return t[r.nextInt(t.length)];
	}

	private static final int LO = -1, HI = 11;

	/** Pitches for one bar of rhythm over a chord, moving mostly by step, landing on chord tones on strong beats. */
	private static List<Note> bar(int[] rhythm, int deg, int[] prev, int dir, double barPos, Random r, boolean rests)
	{
		List<Note> out = new ArrayList<>();
		int pos = 0;
		for (int i = 0; i < rhythm.length; i++)
		{
			int d = rhythm[i];
			int n;
			if (pos % 4 == 0)
			{
				double want = prev[0] + dir * 1.5, best = 1e9;
				n = prev[0];
				for (int c = LO; c <= HI; c++)
				{
					if (!chordTone(c, deg)) continue;
					double sc = Math.abs(c - want) + r.nextDouble() * .9;
					if (sc < best) { best = sc; n = c; }
				}
			}
			else
			{
				double q = r.nextDouble();
				int step = q < .62 ? dir : q < .77 ? 0 : q < .9 ? -dir : dir * 2;
				n = prev[0] + step;
			}
			if (n > HI) n = HI - 1;
			if (n < LO) n = LO + 1;
			if (n >= HI - 1 || n <= LO + 1) dir = -dir;
			boolean rest = rests && i > 0 && pos % 4 != 0 && r.nextDouble() < .12;
			if (!rest) out.add(new Note(barPos + pos, d, n, pos % 4 == 0 ? 1 : .82));
			prev[0] = n;
			pos += d;
		}
		return out;
	}

	/** Snap strong-beat notes to the new chord after a motif is moved onto another bar. */
	private static List<Note> sequence(List<Note> src, double from, double to, int shift, int deg)
	{
		List<Note> out = new ArrayList<>();
		for (Note n : src)
		{
			int idx = n.idx + shift;
			if ((n.pos - from) % 4 == 0 && !chordTone(idx, deg)) idx += chordTone(idx + 1, deg) ? 1 : -1;
			idx = Math.max(LO, Math.min(HI, idx));
			out.add(new Note(n.pos - from + to, n.len, idx, n.vel));
		}
		return out;
	}

	private static List<Note> cadence(int deg, int target, int[] prev, double barPos, Random r)
	{
		int[] rh = CADENCE[r.nextInt(CADENCE.length)];
		List<Note> out = new ArrayList<>();
		int pos = 0;
		for (int i = 0; i < rh.length; i++)
		{
			int n;
			if (i == rh.length - 1) n = target;
			else { int left = rh.length - 1 - i; n = target + Integer.signum(prev[0] - target) * Math.min(Math.abs(prev[0] - target), left); }
			out.add(new Note(barPos + pos, rh[i], n, i == rh.length - 1 ? .95 : .85));
			prev[0] = n;
			pos += rh[i];
		}
		return out;
	}

	private static int nearestTone(int around, int deg, boolean root)
	{
		int best = around, bd = 99;
		for (int c = LO; c <= HI; c++)
		{
			boolean ok = root ? Math.floorMod(c, 7) == 0 : chordTone(c, deg);
			if (ok && Math.abs(c - around) < bd) { bd = Math.abs(c - around); best = c; }
		}
		return best;
	}

	/** The melody of a 16-bar loop in eighth-note positions. */
	static List<Note> melody(Style s, int[] chords, Random r)
	{
		boolean rests = "calm".equals(s.rhythm);
		int[] prev = {2 + r.nextInt(3)};
		// phrase A (bars 0-3)
		List<Note> a12 = new ArrayList<>();
		int[] r1 = pickRhythm(s, r), r2 = pickRhythm(s, r);
		List<Note> b1 = bar(r1, chords[0], prev, 1, 0, r, rests);
		List<Note> b2 = bar(r2, chords[1], prev, r.nextBoolean() ? 1 : -1, 8, r, rests);
		int shift = Math.floorMod(chords[2] - chords[0] + 3, 7) - 3;
		List<Note> b3 = sequence(b1, 0, 16, shift, chords[2]);
		prev[0] = b3.get(b3.size() - 1).idx;
		a12.addAll(b1); a12.addAll(b2); a12.addAll(b3);
		List<Note> out = new ArrayList<>(a12);
		int[] p2 = {prev[0]};
		out.addAll(cadence(chords[3], nearestTone(prev[0] - 1, chords[3], false), p2, 24, r));
		// phrase A' (bars 4-7): same opening, ending a little higher (half cadence)
		for (Note n : a12) out.add(new Note(n.pos + 32, n.len, n.idx, n.vel));
		p2[0] = prev[0];
		out.addAll(cadence(chords[7], nearestTone(prev[0] + 1, chords[7], false), p2, 56, r));
		// phrase B (bars 8-11): new motif, higher
		int[] pb = {Math.min(HI - 2, prev[0] + 3)};
		int[] r3 = pickRhythm(s, r), r4 = pickRhythm(s, r);
		List<Note> c1 = bar(r3, chords[8], pb, -1, 64, r, rests);
		List<Note> c2 = bar(r4, chords[9], pb, -1, 72, r, rests);
		int sh2 = Math.floorMod(chords[10] - chords[8] + 3, 7) - 3;
		List<Note> c3 = sequence(c1, 64, 80, sh2, chords[10]);
		pb[0] = c3.get(c3.size() - 1).idx;
		out.addAll(c1); out.addAll(c2); out.addAll(c3);
		out.addAll(cadence(chords[11], nearestTone(pb[0], chords[11], false), pb, 88, r));
		// phrase A'' (bars 12-15): the opening again, resolving home
		for (Note n : a12) out.add(new Note(n.pos + 96, n.len, n.idx, n.vel));
		p2[0] = prev[0];
		out.addAll(cadence(chords[15], nearestTone(prev[0] - 1, chords[15], false), p2, 120, r));
		return out;
	}

	// ---------------------------------------------------------------- rendering

	static final class Track
	{
		final short[] pcm;
		final String id;
		Track(String id, short[] pcm) { this.id = id; this.pcm = pcm; }
	}

	static Track render(String id)
	{
		Style s = style(id);
		double beat = 60 / s.bpm, e8 = beat / 2, barLen = beat * 4;
		int bars = 16;
		double loopLen = bars * barLen;
		int[] chords = new int[bars];
		for (int i = 0; i < bars; i++) chords[i] = (i >= 8 && i < 12 ? s.progB : s.progA)[i % 4];
		Random r = new Random(s.seed);
		List<Note> mel = melody(s, chords, r);
		float[] mix = Dsp.buf(loopLen * 2 + .5);
		float[] lead = Dsp.buf(loopLen * 2 + .5);
		for (int loop = 0; loop < 2; loop++)
		{
			double off = loop * loopLen;
			Random h = new Random(s.seed * 31 + loop);
			parts(mix, lead, s, chords, mel, off, e8, h);
		}
		if (s.echo > 0) Dsp.echo(lead, e8 * 3, .32, s.echo);
		for (int i = 0; i < mix.length; i++) mix[i] += lead[i];
		if (s.crackle) crackle(mix, new Random(s.seed + 5));
		Dsp.reverb(mix, s.reverb, .84, .3);
		Dsp.lowCut(mix, 70);
		// the second pass contains the first pass's tails, so it loops seamlessly
		int from = (int) Math.round(loopLen * Dsp.SR) * 2, n = (int) Math.round(loopLen * Dsp.SR) * 2;
		float[] seg = new float[n];
		System.arraycopy(mix, from, seg, 0, Math.min(n, mix.length - from));
		// match loudness across tracks (RMS), without letting peaks pass .9
		double ss = 0, pk = 1e-9;
		for (float v : seg) { ss += v * v; pk = Math.max(pk, Math.abs(v)); }
		double rms = Math.sqrt(ss / Math.max(1, seg.length)) + 1e-9, g = Math.min(.14 / rms, .9 / pk);
		for (int i = 0; i < seg.length; i++) seg[i] *= g;
		short[] pcm = new short[n];
		for (int i = 0; i < n; i++) pcm[i] = (short) Math.max(-32767, Math.min(32767, seg[i] * 32767));
		return new Track(id, pcm);
	}

	private static double time(Style s, double pos, double e8, Random h)
	{
		double t = pos * e8;
		if (Math.floorMod((int) Math.round(pos * 2), 4) == 2) t += s.swing * e8; // offbeat eighths
		return t + (h.nextDouble() - .5) * .01;
	}

	private static Dsp.Inst leadInst(String name)
	{
		Dsp.Inst i = new Dsp.Inst();
		switch (name)
		{
			case "whistle": i.wave = Dsp.SINE; i.atk = .025; i.dec = .4; i.sus = .85; i.rel = .1; i.vib = 22; i.vibRate = 5.8; i.noise = .04; i.vol = .42; i.pan = .1; break;
			case "reed": i.wave = Dsp.SAW; i.atk = .03; i.dec = .3; i.sus = .8; i.rel = .12; i.cut = 1500; i.res = .35; i.vib = 18; i.vibRate = 5.2; i.noise = .05; i.vol = .42; break;
			case "saw": i.wave = Dsp.SAW; i.detune = 9; i.atk = .008; i.dec = .25; i.sus = .7; i.rel = .1; i.cut = 2200; i.cutEnv = 2600; i.cutDec = .12; i.vib = 10; i.vol = .32; break;
			case "horn": i.wave = Dsp.SAW; i.detune = 6; i.atk = .05; i.dec = .5; i.sus = .85; i.rel = .2; i.cut = 1300; i.cutEnv = 1400; i.cutDec = .2; i.vib = 9; i.vol = .4; break;
			default: i.wave = Dsp.TRI; i.atk = .035; i.dec = .35; i.sus = .8; i.rel = .14; i.cut = 3800; i.vib = 14; i.vibRate = 5.1; i.noise = .06; i.vol = .55; i.pan = -.05;
		}
		return i;
	}

	private static void parts(float[] mix, float[] lead, Style s, int[] chords, List<Note> mel, double off, double e8, Random h)
	{
		int melBase = s.root >= 62 ? s.root : s.root + 12;
		if ("celesta".equals(s.lead) || "bellLead".equals(s.lead)) melBase += 12;
		// lead (+ optional harmony and octave doubling)
		for (Note n : mel)
		{
			double t = off + time(s, n.pos, e8, h), d = n.len * e8;
			double f = Dsp.midi(pitch(s, melBase, n.idx));
			double v = n.vel * (.88 + h.nextDouble() * .12) * s.leadVol;
			playLead(lead, s.lead, t, d, f, v, h);
			if (s.octaveLead) playLead(lead, s.lead, t, d, f / 2, v * .5, h);
			if (s.harmony && n.pos >= 64)
			{
				int bar = (int) (n.pos / 8);
				int hi = n.idx - 2;
				if (n.pos % 4 == 0 && !chordTone(hi, chords[bar])) hi = chordTone(n.idx - 3, chords[bar]) ? n.idx - 3 : n.idx - 4;
				Dsp.Inst hin = leadInst("flute");
				hin.vol *= .38; hin.pan = .35; hin.vib = 8;
				Dsp.note(lead, t + .006, d * .92, Dsp.midi(pitch(s, melBase, hi)), 0, hin, v, h);
			}
		}
		int bassBase = s.root - (s.root >= 60 ? 24 : 12);
		int[] voicing = null;
		for (int bar = 0; bar < chords.length; bar++)
		{
			int deg = chords[bar];
			double bt = off + bar * 8 * e8;
			// pad: nearest voicing to the previous one
			voicing = voice(s, deg, voicing);
			padBar(mix, s, voicing, bt, 8 * e8, h);
			bassBar(mix, s, deg, bassBase, bt, e8, bar, h);
			arpBar(mix, s, deg, bt, e8, h);
			drumBar(mix, s, bt, e8, bar, h);
		}
	}

	private static void playLead(float[] b, String kind, double t, double d, double f, double v, Random h)
	{
		switch (kind)
		{
			case "kalimba": Dsp.bell(b, t, f, v * .8, -.1, 1.4, 1, h); break;
			case "celesta": Dsp.bell(b, t, f, v * .7, .05, 1.8, 2, h); break;
			case "bellLead": Dsp.bell(b, t, f, v * .7, 0, 1.2, 2, h); Dsp.note(b, t, d * .9, f, 0, leadInst("flute"), v * .5, h); break;
			default: Dsp.note(b, t, d * .93, f, 0, leadInst(kind), v, h);
		}
	}

	private static int[] voice(Style s, int deg, int[] prev)
	{
		int base = s.root - 12;
		int[] best = null;
		double bd = 1e9;
		for (int inv = 0; inv < 3; inv++)
			for (int oct = 0; oct <= 1; oct++)
			{
				int[] v = new int[3];
				for (int k = 0; k < 3; k++)
				{
					int idx = deg + ((k + inv) % 3) * 2 + ((k + inv) >= 3 ? 7 : 0);
					v[k] = pitch(s, base, idx) + oct * 12;
				}
				java.util.Arrays.sort(v);
				if (v[0] < s.root - 10 || v[2] > s.root + 10) continue;
				double dd = 0;
				if (prev != null) for (int k = 0; k < 3; k++) dd += Math.abs(v[k] - prev[k]);
				else dd = Math.abs(v[1] - s.root);
				if (dd < bd) { bd = dd; best = v; }
			}
		if (best == null)
		{
			best = new int[]{pitch(s, base, deg) + 12, pitch(s, base, deg + 2) + 12, pitch(s, base, deg + 4) + 12};
		}
		return best;
	}

	private static void padBar(float[] b, Style s, int[] v, double t, double len, Random h)
	{
		Dsp.Inst p = new Dsp.Inst();
		switch (s.pad)
		{
			case "strings": p.wave = Dsp.SAW; p.detune = 8; p.atk = .35; p.dec = 1; p.sus = .85; p.rel = .5; p.cut = 1900; p.vib = 5; p.vibRate = 4.5; p.vol = .085; break;
			case "dark": p.wave = Dsp.SAW; p.detune = 12; p.atk = .5; p.dec = 1.2; p.sus = .8; p.rel = .7; p.cut = 850; p.vol = .1; break;
			default: p.wave = Dsp.TRI; p.detune = 7; p.atk = .4; p.dec = 1; p.sus = .85; p.rel = .7; p.cut = 2200; p.vol = .14;
		}
		p.vol *= s.padVol;
		for (int k = 0; k < v.length; k++)
		{
			p.pan = (k - 1) * .45;
			Dsp.note(b, t + k * .008, len * .97, Dsp.midi(v[k]), 0, p, 1, h);
		}
	}

	private static void bassBar(float[] b, Style s, int deg, int base, double t, double e8, int bar, Random h)
	{
		Dsp.Inst in = new Dsp.Inst();
		boolean saw = "pulse8".equals(s.bass) || "dark".equals(s.bass);
		if (saw) { in.wave = Dsp.SAW; in.atk = .004; in.dec = .14; in.sus = .45; in.rel = .05; in.cut = 420; in.cutEnv = 1100; in.cutDec = .07; in.sub = .18; in.vol = .24; }
		else { in.wave = Dsp.TRI; in.atk = .006; in.dec = .3; in.sus = .55; in.rel = .08; in.cut = 1400; in.sub = .12; in.vol = .4; }
		in.vol *= s.bassVol;
		int r = pitch(s, base, deg), fifth = pitch(s, base, deg + 4), oct = r + 12;
		double[][] pat;
		switch (s.bass)
		{
			case "long": pat = new double[][]{{0, 6, r}, {6, 2, fifth}}; break;
			case "pulse8": pat = new double[][]{{0, 1, r}, {1, 1, r}, {2, 1, oct}, {3, 1, r}, {4, 1, r}, {5, 1, r}, {6, 1, oct}, {7, 1, bar % 4 == 3 ? fifth : r}}; break;
			case "dark": pat = new double[][]{{0, 1.5, r}, {1.5, 1.5, r}, {3, 1, r}, {4, 1.5, r}, {5.5, 1.5, r}, {7, 1, r + 1}}; break;
			default: pat = new double[][]{{0, 1.6, r}, {2, 1.6, fifth}, {3.5, .5, fifth}, {4, 1.6, r}, {6, .8, oct}, {7, .8, fifth}};
		}
		for (double[] p : pat) Dsp.note(b, t + time(s, p[0], e8, h), p[1] * e8 * .9, Dsp.midi(p[2]), 0, in, p[0] == 0 ? 1 : .85, h);
	}

	private static void arpBar(float[] b, Style s, int deg, double t, double e8, Random h)
	{
		if ("none".equals(s.arp)) return;
		int base = s.root;
		int[] tones = new int[6];
		for (int k = 0; k < 6; k++) tones[k] = pitch(s, base, deg + (k % 3) * 2 + (k / 3) * 7);
		double v = s.arpVol;
		switch (s.arp)
		{
			case "uke":
			{
				// strummed off-beat chords, like a ukulele
				for (int k = 0; k < 4; k++)
				{
					double st = t + time(s, k * 2 + 1, e8, h);
					for (int n = 0; n < 4; n++) Dsp.pluck(b, st + n * .012, Dsp.midi(tones[Math.min(5, n + 1)]), .32 * v * (k % 2 == 0 ? 1 : .8), .25, .7, .5, h);
				}
				break;
			}
			case "guitar":
			{
				int[] order = {0, 2, 4, 3, 5, 3, 4, 2};
				for (int k = 0; k < 8; k++) Dsp.pluck(b, t + time(s, k, e8, h), Dsp.midi(tones[order[k]] - 12), .42 * v * (k == 0 ? 1 : .8), -.2, .45, 1.6, h);
				break;
			}
			case "kalimba":
			{
				int[] order = {0, 2, 4, 2};
				for (int k = 0; k < 4; k++) if (h.nextDouble() < .85) Dsp.bell(b, t + time(s, k * 2 + (k % 2), e8, h), Dsp.midi(tones[order[k]] + 12), .35 * v, .3, 1.1, 1, h);
				break;
			}
			case "bell8":
			{
				int[] order = {0, 1, 2, 4, 3, 2, 4, 5};
				for (int k = 0; k < 8; k++) Dsp.bell(b, t + time(s, k, e8, h), Dsp.midi(tones[order[k]] + 12), .22 * v, k % 2 == 0 ? -.4 : .4, 1.4, 2, h);
				break;
			}
			case "chip16":
			{
				Dsp.Inst c = new Dsp.Inst();
				c.wave = Dsp.SQUARE; c.duty = .125; c.atk = .002; c.dec = .06; c.sus = .2; c.rel = .03; c.cut = 3500; c.vol = .09 * v; c.pan = .3;
				int[] order = {0, 1, 2, 3, 2, 1};
				for (int k = 0; k < 16; k++) Dsp.note(b, t + k * e8 / 2, e8 * .45, Dsp.midi(tones[order[k % order.length]]), 0, c, k % 4 == 0 ? 1 : .7, h);
				break;
			}
			default: // pluck8: harp-like broken chords
			{
				int[] order = {0, 1, 2, 3, 4, 3, 2, 1};
				for (int k = 0; k < 8; k++) Dsp.pluck(b, t + time(s, k, e8, h), Dsp.midi(tones[order[k]]), .3 * v * (k % 2 == 0 ? 1 : .75), k % 2 == 0 ? -.3 : .3, .55, 1.1, h);
			}
		}
	}

	private static void drumBar(float[] b, Style s, double t, double e8, int bar, Random h)
	{
		double st = e8 / 2; // sixteenth
		double dv = s.drumVol;
		boolean fill = bar % 4 == 3;
		switch (s.drums)
		{
			case "light":
				Dsp.kick(b, t, .75 * dv, h);
				Dsp.kick(b, t + 8 * st, .6 * dv, h);
				if (bar % 2 == 1) Dsp.kick(b, t + 11 * st, .4 * dv, h);
				for (int k = 0; k < 8; k++) Dsp.hat(b, t + time(s, k, e8, h), (k % 2 == 0 ? .45 : .7) * dv, .03, .3, h);
				Dsp.snare(b, t + 4 * st, .3 * dv, -.1, h);
				Dsp.snare(b, t + 12 * st, .4 * dv, -.1, h);
				if (fill) { Dsp.snare(b, t + 14 * st, .25 * dv, .2, h); Dsp.snare(b, t + 15 * st, .3 * dv, .2, h); }
				break;
			case "forest":
				Dsp.woodblock(b, t, 820, .5 * dv, -.4, h);
				Dsp.woodblock(b, t + 6 * st, 640, .45 * dv, .4, h);
				Dsp.woodblock(b, t + 10 * st, 820, .4 * dv, -.4, h);
				if (bar % 2 == 0) Dsp.kick(b, t, .5 * dv, h);
				for (int k = 0; k < 16; k++) if (k % 2 == 1 || h.nextDouble() < .3) Dsp.shaker(b, t + k * st, (k % 4 == 2 ? .9 : .55) * dv, .2, h);
				break;
			case "ice":
				if (bar % 2 == 0) Dsp.kick(b, t, .45 * dv, h);
				for (int k = 0; k < 8; k++) Dsp.shaker(b, t + k * e8, (k % 2 == 1 ? .7 : .4) * dv, -.3, h);
				break;
			case "fire":
				Dsp.tom(b, t, 70, .9 * dv, -.2, h);
				Dsp.tom(b, t + 3 * st, 70, .6 * dv, -.2, h);
				Dsp.tom(b, t + 6 * st, 95, .7 * dv, .2, h);
				Dsp.tom(b, t + 8 * st, 70, .85 * dv, -.2, h);
				Dsp.snare(b, t + 12 * st, .35 * dv, 0, h);
				if (fill) for (int k = 12; k < 16; k++) Dsp.tom(b, t + k * st, 120 - (k - 12) * 12, .55 * dv, (k - 13.5) * .3, h);
				for (int k = 0; k < 16; k += 2) Dsp.shaker(b, t + k * st, .5 * dv, .4, h);
				break;
			case "epic":
				Dsp.kick(b, t, .9 * dv, h);
				Dsp.kick(b, t + 6 * st, .55 * dv, h);
				Dsp.kick(b, t + 8 * st, .8 * dv, h);
				Dsp.snare(b, t + 4 * st, .45 * dv, 0, h);
				Dsp.snare(b, t + 12 * st, .5 * dv, 0, h);
				for (int k = 0; k < 8; k++) Dsp.hat(b, t + k * e8, (k % 2 == 1 ? .6 : .35) * dv, .04, .3, h);
				if (fill) { Dsp.tom(b, t + 12 * st, 140, .5 * dv, .3, h); Dsp.tom(b, t + 13 * st, 115, .5 * dv, 0, h); Dsp.tom(b, t + 14 * st, 90, .55 * dv, -.3, h); Dsp.tom(b, t + 15 * st, 75, .6 * dv, -.3, h); }
				break;
			case "drive":
				Dsp.kick(b, t, 1 * dv, h);
				Dsp.kick(b, t + 7 * st, .6 * dv, h);
				Dsp.kick(b, t + 8 * st, .9 * dv, h);
				if (bar % 2 == 1) Dsp.kick(b, t + 10 * st, .6 * dv, h);
				Dsp.snare(b, t + 4 * st, .6 * dv, 0, h);
				Dsp.snare(b, t + 12 * st, .65 * dv, 0, h);
				for (int k = 0; k < 16; k++) Dsp.hat(b, t + k * st, (k % 4 == 2 ? .7 : k % 2 == 0 ? .5 : .3) * dv, .025, .25, h);
				if (fill) for (int k = 13; k < 16; k++) Dsp.snare(b, t + k * st, (.35 + (k - 13) * .1) * dv, (k - 14) * .4, h);
				break;
			case "boss":
				for (int k : new int[]{0, 3, 6, 8, 10, 11}) Dsp.kick(b, t + k * st, (k == 0 || k == 8 ? 1 : .7) * dv, h);
				Dsp.snare(b, t + 4 * st, .65 * dv, 0, h);
				Dsp.snare(b, t + 12 * st, .7 * dv, 0, h);
				for (int k = 0; k < 16; k++) Dsp.hat(b, t + k * st, (k % 2 == 0 ? .55 : .35) * dv, .02, .25, h);
				if (fill) for (int k = 12; k < 16; k++) Dsp.tom(b, t + k * st, 160 - (k - 12) * 25, .6 * dv, (k - 13.5) * .3, h);
				break;
			default: break;
		}
	}

	/** Campfire crackle: sparse soft pops and a faint low rumble. */
	private static void crackle(float[] b, Random r)
	{
		double len = b.length / 2.0 / Dsp.SR;
		for (double t = 0; t < len; t += r.nextDouble() * .25)
		{
			Dsp.Inst c = new Dsp.Inst();
			c.wave = Dsp.NOISE; c.atk = .0005; c.dec = .004 + r.nextDouble() * .01; c.sus = 0; c.rel = .004; c.cut = 2500 + r.nextDouble() * 4000; c.res = .5;
			c.vol = .05 + r.nextDouble() * .08; c.pan = r.nextDouble() * 1.2 - .6;
			Dsp.note(b, t, .01, 100, 0, c, 1, r);
		}
	}
}
