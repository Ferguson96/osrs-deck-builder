package com.wildbound.audio;

import java.util.Random;

/**
 * Small synthesis toolkit: band-limited oscillators, envelopes, filters, plucked strings,
 * bells, drums and a stereo reverb. Everything renders into interleaved stereo float buffers
 * at {@link #SR} Hz; times are in seconds.
 */
final class Dsp
{
	private Dsp() { }

	static final int SR = 44100;

	static final int SINE = 0, TRI = 1, SAW = 2, SQUARE = 3, NOISE = 4;

	/** An instrument: oscillator, envelope, filter and modulation settings. */
	static final class Inst
	{
		int wave = SINE;
		double duty = .5;
		/** Second oscillator detune in cents (0 = off) and its level. */
		double detune, detuneMix = .5;
		/** Extra sine an octave below, for weight. */
		double sub;
		double atk = .005, dec = .25, sus = .5, rel = .12;
		/** Low-pass cutoff (Hz) and how far above it the cutoff starts, decaying with cutDec. */
		double cut = 9000, cutEnv, cutDec = .15, res = .15;
		double vib, vibRate = 5.5, vibDelay = .15;
		/** Pitch glide from freqEnd... time constant. */
		double glide = .05;
		/** Breath / pick noise mixed at the start. */
		double noise;
		double vol = 1, pan;

		Inst copy()
		{
			Inst i = new Inst();
			i.wave = wave; i.duty = duty; i.detune = detune; i.detuneMix = detuneMix; i.sub = sub;
			i.atk = atk; i.dec = dec; i.sus = sus; i.rel = rel; i.cut = cut; i.cutEnv = cutEnv; i.cutDec = cutDec; i.res = res;
			i.vib = vib; i.vibRate = vibRate; i.vibDelay = vibDelay; i.glide = glide; i.noise = noise; i.vol = vol; i.pan = pan;
			return i;
		}
	}

	static float[] buf(double seconds) { return new float[(int) Math.ceil(seconds * SR) * 2]; }

	static double midi(double m) { return 440 * Math.pow(2, (m - 69) / 12.0); }

	private static double blep(double t, double dt)
	{
		if (t < dt) { t /= dt; return t + t - t * t - 1; }
		if (t > 1 - dt) { t = (t - 1) / dt; return t * t + t + t + 1; }
		return 0;
	}

	/** One sample of a band-limited waveform at phase p (0..1) with phase increment dt. */
	static double osc(int wave, double p, double dt, double duty, Random rng)
	{
		switch (wave)
		{
			case TRI: return 1 - 4 * Math.abs(p - .5);
			case SAW: return 2 * p - 1 - blep(p, dt);
			case SQUARE:
			{
				double v = p < duty ? 1 : -1;
				v += blep(p, dt);
				double q = p - duty;
				if (q < 0) q += 1;
				v -= blep(q, dt);
				return v;
			}
			case NOISE: return rng.nextDouble() * 2 - 1;
			default: return Math.sin(2 * Math.PI * p);
		}
	}

	/**
	 * Render one note into b. f0 is the target frequency; fFrom (or 0) is where the pitch
	 * glides from. vel scales loudness; pan -1..1 adds to the instrument pan.
	 */
	static void note(float[] b, double start, double dur, double f0, double fFrom, Inst in, double vel, Random rng)
	{
		int s0 = (int) Math.max(0, Math.round(start * SR));
		int len = (int) ((dur + in.rel * 5) * SR);
		int frames = b.length / 2;
		double p1 = rng.nextDouble(), p2 = rng.nextDouble(), ps = rng.nextDouble();
		double det = Math.pow(2, in.detune / 1200.0);
		// two-pole state variable low-pass
		double lp = 0, bp = 0;
		double pan = Math.max(-1, Math.min(1, in.pan));
		double gl = Math.sqrt((1 - pan) / 2) * 1.414, gr = Math.sqrt((1 + pan) / 2) * 1.414;
		double relLevel = -1;
		for (int i = 0; i < len; i++)
		{
			int idx = s0 + i;
			if (idx >= frames) break;
			double t = i / (double) SR;
			// envelope
			double env;
			if (t < in.atk) env = t / in.atk;
			else if (t < dur) env = in.sus + (1 - in.sus) * Math.exp(-(t - in.atk) / Math.max(1e-4, in.dec));
			else
			{
				if (relLevel < 0) relLevel = in.sus + (1 - in.sus) * Math.exp(-(dur - in.atk) / Math.max(1e-4, in.dec));
				if (dur < in.atk) relLevel = Math.min(relLevel, dur / in.atk);
				env = relLevel * Math.exp(-(t - dur) / Math.max(1e-4, in.rel));
				if (env < 1e-4) break;
			}
			// pitch
			double f = f0;
			if (fFrom > 0) f = f0 + (fFrom - f0) * Math.exp(-t / Math.max(1e-4, in.glide));
			if (in.vib > 0 && t > in.vibDelay)
			{
				double vd = Math.min(1, (t - in.vibDelay) / .25);
				f *= Math.pow(2, in.vib * vd * Math.sin(2 * Math.PI * in.vibRate * t) / 1200.0);
			}
			double dt = f / SR;
			double v = osc(in.wave, p1, dt, in.duty, rng);
			if (in.detune != 0)
			{
				v = v * (1 - in.detuneMix) + osc(in.wave, p2, dt * det, in.duty, rng) * in.detuneMix;
				p2 += dt * det;
				if (p2 >= 1) p2 -= 1;
			}
			if (in.sub > 0) { v += Math.sin(2 * Math.PI * ps) * in.sub; ps += dt / 2; if (ps >= 1) ps -= 1; }
			if (in.noise > 0) v += (rng.nextDouble() * 2 - 1) * in.noise * Math.exp(-t / .04);
			p1 += dt;
			if (p1 >= 1) p1 -= 1;
			// filter
			// Chamberlin SVF run twice per sample so it stays stable up to high cutoffs
			double fc = Math.max(20, Math.min(SR * .3, in.cut + in.cutEnv * Math.exp(-t / Math.max(1e-4, in.cutDec))));
			double fq = 2 * Math.sin(Math.PI * fc / (2.0 * SR)), damp = Math.max(.12, (1 - in.res) * 1.6);
			for (int k = 0; k < 2; k++)
			{
				lp += fq * bp;
				double hp = v - lp - damp * bp;
				bp += fq * hp;
			}
			double out = lp * env * in.vol * vel;
			b[idx * 2] += (float) (out * gl);
			b[idx * 2 + 1] += (float) (out * gr);
		}
	}

	/** A Karplus-Strong plucked string (guitar, harp, ukulele). bright 0..1, decay in seconds to fade. */
	static void pluck(float[] b, double start, double f, double vel, double pan, double bright, double decay, Random rng)
	{
		int frames = b.length / 2;
		double period = SR / f;
		int n = (int) Math.ceil(period) + 2;
		double[] line = new double[n];
		// excitation: filtered noise burst
		double lpS = 0;
		for (int i = 0; i < n; i++)
		{
			double x = rng.nextDouble() * 2 - 1;
			lpS += (x - lpS) * (.25 + .7 * bright);
			line[i] = lpS;
		}
		double fb = Math.pow(.001, 1 / (decay * f));
		int s0 = (int) Math.max(0, Math.round(start * SR));
		int len = (int) (decay * SR * 1.2);
		double gl = Math.sqrt((1 - pan) / 2) * 1.414, gr = Math.sqrt((1 + pan) / 2) * 1.414;
		double readPos = 0;
		double prev = 0;
		double frac = period - Math.floor(period);
		int ip = (int) Math.floor(period);
		double[] hist = new double[n * 2 + len + 4];
		System.arraycopy(line, 0, hist, 0, n);
		for (int i = 0; i < len; i++)
		{
			int idx = s0 + i;
			if (idx >= frames) break;
			double out = hist[i];
			b[idx * 2] += (float) (out * vel * gl * .8);
			b[idx * 2 + 1] += (float) (out * vel * gr * .8);
			// next sample of the string = average of delayed samples * feedback
			int j = i + n;
			double d1 = hist[j - ip], d2 = hist[j - ip - 1];
			double delayed = d1 * (1 - frac) + d2 * frac;
			double avg = .5 * (delayed + prev);
			prev = delayed;
			if (j < hist.length) hist[j] = avg * fb;
		}
	}

	/** A bell / celesta / kalimba: decaying inharmonic partials. kind 0 = bell, 1 = kalimba, 2 = glass. */
	static void bell(float[] b, double start, double f, double vel, double pan, double decay, int kind, Random rng)
	{
		double[][] parts = kind == 1 ? new double[][]{{1, 1, 1}, {5.4, .18, .12}, {8.9, .06, .06}}
			: kind == 2 ? new double[][]{{1, 1, 1}, {2.0, .3, .6}, {3.0, .12, .4}, {5.2, .05, .2}}
			: new double[][]{{1, 1, 1}, {2.0, .45, .7}, {2.76, .3, .45}, {4.07, .18, .3}, {5.4, .1, .2}};
		int s0 = (int) Math.max(0, Math.round(start * SR)), frames = b.length / 2;
		int len = (int) (decay * SR * 1.3);
		double gl = Math.sqrt((1 - pan) / 2) * 1.414, gr = Math.sqrt((1 + pan) / 2) * 1.414;
		for (double[] p : parts)
		{
			double fr = f * p[0];
			if (fr > SR * .45) continue;
			double ph = rng.nextDouble();
			double tau = decay * p[2] / 5;
			for (int i = 0; i < len; i++)
			{
				int idx = s0 + i;
				if (idx >= frames) break;
				double t = i / (double) SR;
				double env = Math.min(1, t / .002) * Math.exp(-t / tau);
				if (env < 1e-4 && t > .01) break;
				double v = Math.sin(2 * Math.PI * (ph + fr * t)) * env * p[1] * vel * .5;
				b[idx * 2] += (float) (v * gl);
				b[idx * 2 + 1] += (float) (v * gr);
			}
		}
	}

	// ---------------------------------------------------------------- drums

	static void kick(float[] b, double t, double vel, Random rng)
	{
		Inst k = new Inst();
		k.wave = SINE; k.atk = .001; k.dec = .12; k.sus = 0; k.rel = .05; k.glide = .035; k.cut = 2000; k.vol = .62;
		note(b, t, .22, 48, 165, k, vel, rng);
		Inst c = new Inst();
		c.wave = NOISE; c.atk = .0005; c.dec = .006; c.sus = 0; c.rel = .004; c.cut = 3500; c.vol = .25;
		note(b, t, .01, 100, 0, c, vel, rng);
	}

	static void snare(float[] b, double t, double vel, double pan, Random rng)
	{
		Inst body = new Inst();
		body.wave = TRI; body.atk = .001; body.dec = .05; body.sus = 0; body.rel = .03; body.glide = .02; body.vol = .55; body.pan = pan;
		note(b, t, .08, 185, 260, body, vel, rng);
		Inst n = new Inst();
		n.wave = NOISE; n.atk = .001; n.dec = .09; n.sus = 0; n.rel = .06; n.cut = 6500; n.res = .3; n.vol = .55; n.pan = pan;
		note(b, t, .12, 100, 0, n, vel, rng);
	}

	/** Hi-hat: high-passed noise with a short decay. */
	static void hat(float[] b, double t, double vel, double len, double pan, Random rng)
	{
		int s0 = (int) Math.max(0, Math.round(t * SR)), frames = b.length / 2, n = (int) ((len * 6 + .01) * SR);
		double gl = Math.sqrt((1 - pan) / 2) * 1.414, gr = Math.sqrt((1 + pan) / 2) * 1.414;
		double lp = 0, prevX = 0, hp = 0;
		for (int i = 0; i < n; i++)
		{
			int idx = s0 + i;
			if (idx >= frames) break;
			double tt = i / (double) SR;
			double x = rng.nextDouble() * 2 - 1;
			hp = .82 * (hp + x - prevX);
			prevX = x;
			lp += (hp - lp) * .6;
			double env = Math.min(1, tt / .0008) * Math.exp(-tt / len);
			double v = lp * env * vel * .28;
			b[idx * 2] += (float) (v * gl);
			b[idx * 2 + 1] += (float) (v * gr);
		}
	}

	static void shaker(float[] b, double t, double vel, double pan, Random rng)
	{
		Inst n = new Inst();
		n.wave = NOISE; n.atk = .012; n.dec = .03; n.sus = 0; n.rel = .03; n.cut = 9000; n.res = .6; n.vol = .12; n.pan = pan;
		note(b, t, .05, 100, 0, n, vel, rng);
	}

	static void tom(float[] b, double t, double f, double vel, double pan, Random rng)
	{
		Inst k = new Inst();
		k.wave = SINE; k.atk = .001; k.dec = .2; k.sus = 0; k.rel = .1; k.glide = .06; k.vol = .8; k.pan = pan; k.noise = .25; k.cut = 3000;
		note(b, t, .3, f, f * 1.6, k, vel, rng);
	}

	static void woodblock(float[] b, double t, double f, double vel, double pan, Random rng)
	{
		Inst k = new Inst();
		k.wave = SINE; k.atk = .0005; k.dec = .035; k.sus = 0; k.rel = .02; k.vol = .5; k.pan = pan;
		note(b, t, .05, f, f * 1.08, k, vel, rng);
	}

	// ---------------------------------------------------------------- effects

	/** A Freeverb-style stereo reverb added on top of the dry signal. */
	static void reverb(float[] b, double wet, double room, double damp)
	{
		int[] combs = {1116, 1188, 1277, 1356, 1422, 1491, 1557, 1617};
		int[] aps = {556, 441, 341, 225};
		int frames = b.length / 2;
		float[] out = new float[b.length];
		for (int ch = 0; ch < 2; ch++)
		{
			int spread = ch * 23;
			double[] acc = new double[frames];
			for (int c : combs)
			{
				int n = (int) ((c + spread) * SR / 44100.0);
				double[] line = new double[n];
				int pos = 0;
				double store = 0;
				for (int i = 0; i < frames; i++)
				{
					double in = (b[i * 2] + b[i * 2 + 1]) * .5 * .03;
					double o = line[pos];
					store = o * (1 - damp) + store * damp;
					line[pos] = in + store * room;
					if (++pos >= n) pos = 0;
					acc[i] += o;
				}
			}
			for (int a : aps)
			{
				int n = (int) ((a + spread) * SR / 44100.0);
				double[] line = new double[n];
				int pos = 0;
				for (int i = 0; i < frames; i++)
				{
					double bo = line[pos];
					double o = -acc[i] + bo;
					line[pos] = acc[i] + bo * .5;
					if (++pos >= n) pos = 0;
					acc[i] = o;
				}
			}
			for (int i = 0; i < frames; i++) out[i * 2 + ch] = (float) acc[i];
		}
		for (int i = 0; i < b.length; i++) b[i] += (float) (out[i] * wet);
	}

	/** A tempo-synced ping-pong echo. */
	static void echo(float[] b, double delay, double fb, double wet)
	{
		int d = Math.max(1, (int) (delay * SR));
		int frames = b.length / 2;
		float[] l = new float[frames], r = new float[frames];
		for (int i = 0; i < frames; i++)
		{
			double in = (b[i * 2] + b[i * 2 + 1]) * .5;
			double fromR = i >= d ? r[i - d] : 0, fromL = i >= d ? l[i - d] : 0;
			l[i] = (float) (in + fromR * fb);
			r[i] = (float) (fromL * fb);
		}
		for (int i = 0; i < frames; i++)
		{
			b[i * 2] += (float) ((i >= d ? l[i - d] : 0) * wet);
			b[i * 2 + 1] += (float) (r[i] * wet);
		}
	}

	/** Scale so the loudest sample sits at peak. */
	static void normalize(float[] b, double peak)
	{
		double m = 1e-9;
		for (float v : b) m = Math.max(m, Math.abs(v));
		float k = (float) (peak / m);
		for (int i = 0; i < b.length; i++) b[i] *= k;
	}

	/** Two-pole high-pass (Butterworth) to take out rumble small speakers can't play anyway. */
	static void lowCut(float[] b, double hz)
	{
		double w = Math.tan(Math.PI * hz / SR), n = 1 / (1 + Math.sqrt(2) * w + w * w);
		double a0 = n, a1 = -2 * n, a2 = n, b1 = 2 * (w * w - 1) * n, b2 = (1 - Math.sqrt(2) * w + w * w) * n;
		for (int ch = 0; ch < 2; ch++)
		{
			double x1 = 0, x2 = 0, y1 = 0, y2 = 0;
			for (int i = ch; i < b.length; i += 2)
			{
				double x = b[i], y = a0 * x + a1 * x1 + a2 * x2 - b1 * y1 - b2 * y2;
				x2 = x1; x1 = x; y2 = y1; y1 = y;
				b[i] = (float) y;
			}
		}
	}

	/** Mix src into dst starting at time t. */
	static void mixIn(float[] dst, float[] src, double t, double gain)
	{
		int o = (int) (t * SR) * 2;
		for (int i = 0; i < src.length && o + i < dst.length; i++) if (o + i >= 0) dst[o + i] += (float) (src[i] * gain);
	}
}
