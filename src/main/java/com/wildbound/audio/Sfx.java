package com.wildbound.audio;

import java.util.Random;

/**
 * Sound effects and short stings, synthesised once on first use and cached by the mixer.
 * Each is built from a few layered voices (a transient, a body and a tail) so it reads
 * clearly over the music without being harsh.
 */
final class Sfx
{
	private Sfx() { }

	static final String[] ALL = {"tap", "card", "hit", "hurt", "block", "whiff", "shield", "heal", "bond", "drain", "debuff",
		"whoosh", "defeat", "coin", "step", "turn", "upgrade", "ward", "nope", "victory", "fanfare", "lose", "win", "hatch"};

	/** Stings duck the music while they play. */
	static boolean isSting(String name)
	{
		switch (name)
		{
			case "victory": case "fanfare": case "lose": case "win": case "hatch": return true;
			default: return false;
		}
	}

	static float[] render(String name)
	{
		Random r = new Random(name.hashCode());
		float[] b;
		switch (name)
		{
			case "tap":
			{
				b = Dsp.buf(.12);
				Dsp.woodblock(b, 0, 1650, .55, 0, r);
				Dsp.bell(b, 0, 2600, .08, 0, .05, 2, r);
				break;
			}
			case "card":
			{
				b = Dsp.buf(.45);
				whoosh(b, 0, .16, 1800, 5200, .32, r);
				Dsp.pluck(b, .05, Dsp.midi(79), .32, .1, .7, .35, r);
				Dsp.pluck(b, .085, Dsp.midi(84), .22, .2, .7, .3, r);
				break;
			}
			case "hit":
			{
				b = Dsp.buf(.4);
				Dsp.Inst body = inst(Dsp.SINE, .001, .07, 0, .05);
				body.glide = .03; body.vol = .9; body.noise = .2;
				Dsp.note(b, 0, .1, 92, 240, body, 1, r);
				Dsp.Inst crack = inst(Dsp.NOISE, .0005, .035, 0, .03);
				crack.cut = 4200; crack.res = .3; crack.vol = .55;
				Dsp.note(b, 0, .05, 100, 0, crack, 1, r);
				Dsp.snare(b, .004, .4, 0, r);
				break;
			}
			case "hurt":
			{
				b = Dsp.buf(.5);
				Dsp.Inst body = inst(Dsp.SINE, .001, .1, 0, .08);
				body.glide = .05; body.vol = 1; body.noise = .3;
				Dsp.note(b, 0, .14, 62, 170, body, 1, r);
				Dsp.Inst grit = inst(Dsp.SQUARE, .002, .08, 0, .06);
				grit.cut = 900; grit.glide = .08; grit.vol = .18;
				Dsp.note(b, 0, .12, 110, 220, grit, 1, r);
				Dsp.Inst crack = inst(Dsp.NOISE, .0005, .05, 0, .04);
				crack.cut = 2600; crack.vol = .5;
				Dsp.note(b, 0, .06, 100, 0, crack, 1, r);
				break;
			}
			case "block":
			{
				b = Dsp.buf(.8);
				Dsp.Inst thud = inst(Dsp.SINE, .001, .04, 0, .03);
				thud.glide = .02; thud.vol = .5;
				Dsp.note(b, 0, .05, 140, 260, thud, 1, r);
				Dsp.bell(b, .002, 1240, .5, -.15, .5, 0, r);
				Dsp.bell(b, .004, 1873, .3, .15, .4, 0, r);
				break;
			}
			case "whiff":
			{
				b = Dsp.buf(.35);
				whoosh(b, 0, .22, 900, 2600, .4, r);
				break;
			}
			case "shield":
			{
				b = Dsp.buf(.9);
				int[] up = {67, 74, 79, 86};
				for (int i = 0; i < up.length; i++) Dsp.bell(b, i * .035, Dsp.midi(up[i]), .26, -.3 + i * .2, .7, 2, r);
				whoosh(b, 0, .25, 2500, 7000, .12, r);
				break;
			}
			case "heal":
			{
				b = Dsp.buf(1.3);
				int[] notes = {72, 76, 79, 84, 88};
				for (int i = 0; i < notes.length; i++) Dsp.bell(b, i * .06, Dsp.midi(notes[i]), .28, -.4 + i * .2, 1.0, 2, r);
				Dsp.Inst pad = inst(Dsp.TRI, .08, .3, .6, .4);
				pad.vol = .12; pad.cut = 3000;
				Dsp.note(b, 0, .4, Dsp.midi(60), 0, pad, 1, r);
				Dsp.note(b, 0, .4, Dsp.midi(64), 0, pad, 1, r);
				break;
			}
			case "bond":
			{
				b = Dsp.buf(1.3);
				Dsp.bell(b, 0, Dsp.midi(81), .36, -.2, 1.1, 0, r);
				Dsp.bell(b, .09, Dsp.midi(88), .3, .2, 1.1, 0, r);
				break;
			}
			case "drain":
			{
				b = Dsp.buf(.7);
				Dsp.Inst w = inst(Dsp.TRI, .01, .3, .5, .15);
				w.glide = .18; w.vib = 60; w.vibRate = 11; w.vol = .4; w.cut = 2000;
				Dsp.note(b, 0, .32, Dsp.midi(64), Dsp.midi(76), w, 1, r);
				break;
			}
			case "debuff":
			{
				b = Dsp.buf(.8);
				Dsp.Inst w = inst(Dsp.SQUARE, .01, .3, .4, .15);
				w.duty = .3; w.glide = .22; w.vib = 45; w.vibRate = 8; w.vol = .16; w.cut = 1300;
				Dsp.note(b, 0, .38, Dsp.midi(55), Dsp.midi(67), w, 1, r);
				Dsp.Inst w2 = w.copy();
				w2.pan = .3;
				Dsp.note(b, .015, .38, Dsp.midi(58), Dsp.midi(70), w2, .7, r);
				break;
			}
			case "whoosh":
			{
				b = Dsp.buf(.45);
				whoosh(b, 0, .3, 500, 1800, .42, r);
				break;
			}
			case "defeat":
			{
				b = Dsp.buf(1.2);
				whoosh(b, 0, .25, 700, 3000, .4, r);
				Dsp.Inst bl = inst(Dsp.SINE, .002, .15, .2, .1);
				bl.glide = .12; bl.vol = .55;
				Dsp.note(b, .02, .2, Dsp.midi(55), Dsp.midi(72), bl, 1, r);
				int[] sp = {84, 91, 96};
				for (int i = 0; i < sp.length; i++) Dsp.bell(b, .16 + i * .05, Dsp.midi(sp[i]), .16, -.3 + i * .3, .6, 2, r);
				break;
			}
			case "coin":
			{
				b = Dsp.buf(.8);
				Dsp.bell(b, 0, Dsp.midi(88), .3, 0, .25, 2, r);
				Dsp.bell(b, .07, Dsp.midi(95), .34, .1, .6, 2, r);
				break;
			}
			case "step":
			{
				b = Dsp.buf(.3);
				Dsp.Inst n = inst(Dsp.NOISE, .004, .05, 0, .04);
				n.cut = 1400; n.vol = .4;
				Dsp.note(b, 0, .06, 100, 0, n, 1, r);
				Dsp.note(b, .11, .05, 100, 0, n, .7, r);
				Dsp.woodblock(b, 0, 380, .3, 0, r);
				break;
			}
			case "turn":
			{
				b = Dsp.buf(.9);
				Dsp.bell(b, 0, Dsp.midi(76), .26, -.15, .5, 1, r);
				Dsp.bell(b, .1, Dsp.midi(71), .26, .15, .7, 1, r);
				break;
			}
			case "upgrade":
			{
				b = Dsp.buf(1.4);
				int[] notes = {67, 71, 74, 79, 83, 86};
				for (int i = 0; i < notes.length; i++) Dsp.bell(b, i * .045, Dsp.midi(notes[i]), .22, -.4 + i * .16, .9, 2, r);
				whoosh(b, 0, .4, 2000, 8000, .1, r);
				break;
			}
			case "ward":
			{
				b = Dsp.buf(.9);
				Dsp.bell(b, 0, Dsp.midi(74), .3, 0, .8, 0, r);
				Dsp.Inst hum = inst(Dsp.SINE, .02, .3, .4, .25);
				hum.vib = 15; hum.vibRate = 6; hum.vol = .2;
				Dsp.note(b, 0, .3, Dsp.midi(62), 0, hum, 1, r);
				break;
			}
			case "nope":
			{
				b = Dsp.buf(.4);
				Dsp.Inst n = inst(Dsp.SQUARE, .004, .06, .5, .04);
				n.duty = .4; n.cut = 1000; n.vol = .2;
				Dsp.note(b, 0, .07, Dsp.midi(50), 0, n, 1, r);
				Dsp.note(b, .1, .09, Dsp.midi(47), 0, n, 1, r);
				break;
			}
			case "victory": b = jingle(new int[][]{{0, 1, 72}, {1, 1, 76}, {2, 1, 79}, {3, 3, 84}}, new int[]{48, 55, 64}, 150, r); break;
			case "fanfare": b = jingle(new int[][]{{0, 1, 67}, {1, 1, 67}, {2, 1, 67}, {3, 3, 72}, {6, 1, 70}, {7, 1, 74}, {8, 4, 77}}, new int[]{41, 53, 57, 60}, 160, r); break;
			case "lose": b = jingle(new int[][]{{0, 2, 71}, {2, 2, 70}, {4, 2, 69}, {6, 6, 68}}, new int[]{40, 47, 52}, 80, r); break;
			case "win": b = jingle(new int[][]{{0, 1, 72}, {1, 1, 74}, {2, 1, 76}, {3, 2, 79}, {5, 1, 76}, {6, 6, 84}}, new int[]{48, 55, 60, 64}, 120, r); break;
			case "hatch":
			{
				b = Dsp.buf(1.6);
				Dsp.Inst crack = inst(Dsp.NOISE, .0005, .02, 0, .02);
				crack.cut = 5000; crack.vol = .5;
				Dsp.note(b, 0, .03, 100, 0, crack, 1, r);
				Dsp.note(b, .14, .03, 100, 0, crack, .8, r);
				Dsp.woodblock(b, 0, 900, .4, -.2, r);
				Dsp.woodblock(b, .14, 1100, .4, .2, r);
				int[] notes = {79, 84, 88, 91};
				for (int i = 0; i < notes.length; i++) Dsp.bell(b, .3 + i * .07, Dsp.midi(notes[i]), .26, -.3 + i * .2, 1.0, 2, r);
				break;
			}
			default: b = Dsp.buf(.01);
		}
		Dsp.reverb(b, isSting(name) ? .28 : .12, .7, .4);
		fadeOut(b, .03);
		Dsp.normalize(b, peak(name));
		return b;
	}

	private static double peak(String name)
	{
		switch (name)
		{
			case "tap": case "step": case "whiff": case "whoosh": case "turn": return .3;
			case "card": case "coin": case "nope": case "bond": return .38;
			case "hit": case "hurt": case "defeat": return .62;
			default: return isSting(name) ? .6 : .48;
		}
	}

	private static Dsp.Inst inst(int wave, double atk, double dec, double sus, double rel)
	{
		Dsp.Inst i = new Dsp.Inst();
		i.wave = wave; i.atk = atk; i.dec = dec; i.sus = sus; i.rel = rel;
		return i;
	}

	/** Band-limited noise swept between two cutoffs: the "air" of a swing or swipe. */
	private static void whoosh(float[] b, double t, double len, double from, double to, double vol, Random r)
	{
		Dsp.Inst n = inst(Dsp.NOISE, len * .45, len * .5, 0, len * .3);
		n.cut = from; n.cutEnv = to - from; n.cutDec = len * .5; n.res = .55; n.vol = vol;
		Dsp.note(b, t, len, 100, 0, n, 1, r);
	}

	/** A short brass-and-bell jingle over a held chord. Each note is {start eighth, length eighths, midi}. */
	private static float[] jingle(int[][] notes, int[] chord, double bpm, Random r)
	{
		double e8 = 30 / bpm;
		int end = 0;
		for (int[] n : notes) end = Math.max(end, n[0] + n[1]);
		float[] b = Dsp.buf(end * e8 + 1.4);
		Dsp.Inst lead = inst(Dsp.SAW, .012, .25, .75, .25);
		lead.detune = 7; lead.cut = 1800; lead.cutEnv = 1600; lead.cutDec = .15; lead.vib = 10; lead.vibDelay = .15; lead.vol = .3;
		for (int[] n : notes)
		{
			double t = n[0] * e8, d = n[1] * e8 * .92, f = Dsp.midi(n[2]);
			Dsp.note(b, t, d, f, 0, lead, 1, r);
			Dsp.bell(b, t, f * 2, .12, .2, .5, 2, r);
		}
		Dsp.Inst pad = inst(Dsp.SAW, .06, .6, .7, .6);
		pad.detune = 10; pad.cut = 1200; pad.vol = .07;
		int lastStart = notes[notes.length - 1][0];
		for (int i = 0; i < chord.length; i++)
		{
			pad.pan = (i - chord.length / 2.0) * .3;
			Dsp.note(b, lastStart * e8, (end - lastStart) * e8 + .3, Dsp.midi(chord[i]), 0, pad, 1, r);
		}
		Dsp.kick(b, lastStart * e8, .5, r);
		return b;
	}

	private static void fadeOut(float[] b, double sec)
	{
		int n = Math.min(b.length / 2, (int) (sec * Dsp.SR));
		int frames = b.length / 2;
		for (int i = 0; i < n; i++)
		{
			float g = i / (float) n;
			int f = frames - 1 - i;
			b[f * 2] *= g;
			b[f * 2 + 1] *= g;
		}
	}
}
