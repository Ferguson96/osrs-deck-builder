package com.wildbound.audio;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;

/**
 * The game's sound: one output line fed by a mixer thread that sums sound effects and the
 * looping music. Everything is synthesised in code (see {@link Music} and {@link Sfx}), music
 * tracks on a background thread so screens never wait. If no sound device is available, or
 * {@code -Dwildbound.noAudio=true} is set, every call quietly does nothing.
 */
public final class Audio
{
	private Audio() { }

	private static final int CHUNK = 512;
	private static final float MUSIC_GAIN = .5f, SFX_GAIN = .9f, DUCK = .3f;
	private static final double XFADE = .9;

	private static volatile boolean running;
	private static volatile boolean musicOn = true, sfxOn = true;
	private static Path settings;
	private static SourceDataLine line;
	private static Thread mixer;
	private static final ExecutorService worker = Executors.newSingleThreadExecutor(r ->
	{
		Thread t = new Thread(r, "wildbound-audio-render");
		t.setDaemon(true);
		t.setPriority(Thread.MIN_PRIORITY);
		return t;
	});

	private static final Map<String, float[]> sfx = new ConcurrentHashMap<>();
	private static final Map<String, Long> lastPlayed = new ConcurrentHashMap<>();
	private static final Map<String, short[]> tracks = new LinkedHashMap<String, short[]>(8, .75f, true)
	{
		@Override
		protected boolean removeEldestEntry(Map.Entry<String, short[]> e) { return size() > 5; }
	};
	private static final ConcurrentLinkedQueue<Voice> incoming = new ConcurrentLinkedQueue<>();
	private static volatile String wanted;
	private static volatile short[] nextTrack;
	private static volatile boolean stopMusic;

	private static final class Voice
	{
		final float[] data;
		final boolean sting;
		int pos, delay;
		Voice(float[] data, int delay, boolean sting) { this.data = data; this.delay = delay; this.sting = sting; }
	}

	private static final class MusicVoice
	{
		final short[] pcm;
		int pos;
		float gain, target;
		MusicVoice(short[] pcm) { this.pcm = pcm; }
	}

	/** Open the sound device and load the sound settings. Safe to call when there is no audio hardware. */
	public static synchronized void init(Path settingsFile)
	{
		if (running) return;
		settings = settingsFile;
		loadSettings();
		if (Boolean.getBoolean("wildbound.noAudio")) return;
		try
		{
			AudioFormat fmt = new AudioFormat(Dsp.SR, 16, 2, true, false);
			SourceDataLine l = AudioSystem.getSourceDataLine(fmt);
			l.open(fmt, CHUNK * 4 * 8);
			l.start();
			line = l;
		}
		catch (Exception | LinkageError e)
		{
			line = null;
			return;
		}
		running = true;
		mixer = new Thread(Audio::mixLoop, "wildbound-audio");
		mixer.setDaemon(true);
		mixer.setPriority(Thread.MAX_PRIORITY);
		mixer.start();
		// warm the caches: the title theme first, then the effects
		worker.submit(() -> { for (String n : Sfx.ALL) sfx.computeIfAbsent(n, Sfx::render); });
	}

	public static synchronized void shutdown()
	{
		running = false;
		if (line != null)
		{
			try { line.stop(); line.close(); } catch (Exception ignored) { }
			line = null;
		}
		worker.shutdownNow();
	}

	public static boolean available() { return running; }
	public static boolean musicOn() { return musicOn; }
	public static boolean sfxOn() { return sfxOn; }

	public static void setMusicOn(boolean on)
	{
		musicOn = on;
		saveSettings();
		if (on && wanted != null) { String w = wanted; wanted = null; music(w); }
	}

	public static void setSfxOn(boolean on)
	{
		sfxOn = on;
		saveSettings();
	}

	/** Play a sound effect now. */
	public static void play(String name) { play(name, 0); }

	/** Play a sound effect after a delay in milliseconds (to line up with on-screen effects). */
	public static void play(String name, int delayMs)
	{
		if (!running || !sfxOn || name == null) return;
		long now = System.nanoTime() + delayMs * 1_000_000L;
		Long last = lastPlayed.get(name);
		if (last != null && Math.abs(now - last) < 45_000_000L) return; // one at a time is plenty
		lastPlayed.put(name, now);
		float[] d = sfx.get(name);
		int delay = (int) (Math.max(0, delayMs) / 1000.0 * Dsp.SR);
		if (d != null) incoming.add(new Voice(d, delay, Sfx.isSting(name)));
		else worker.submit(() -> incoming.add(new Voice(sfx.computeIfAbsent(name, Sfx::render), delay, Sfx.isSting(name))));
	}

	/** Switch the music to a track (crossfading); the same track keeps playing. null fades the music out. */
	public static void music(String id)
	{
		if (!running) return;
		if (id == null)
		{
			wanted = null;
			stopMusic = true;
			return;
		}
		if (id.equals(wanted)) return;
		wanted = id;
		if (!musicOn) { stopMusic = true; return; }
		short[] cached;
		synchronized (tracks) { cached = tracks.get(id); }
		if (cached != null) { nextTrack = cached; return; }
		worker.submit(() ->
		{
			if (!id.equals(wanted)) return;
			short[] pcm;
			synchronized (tracks) { pcm = tracks.get(id); }
			if (pcm == null)
			{
				pcm = Music.render(id).pcm;
				synchronized (tracks) { tracks.put(id, pcm); }
			}
			if (id.equals(wanted) && musicOn) nextTrack = pcm;
		});
	}

	/** Render a track ahead of time so a later switch is instant. */
	public static void prepare(String id)
	{
		if (!running || !musicOn) return;
		worker.submit(() ->
		{
			synchronized (tracks) { if (tracks.containsKey(id)) return; }
			short[] pcm = Music.render(id).pcm;
			synchronized (tracks) { tracks.put(id, pcm); }
		});
	}

	// ---------------------------------------------------------------- mixer

	private static final List<Voice> voices = new ArrayList<>();
	private static final List<MusicVoice> playing = new ArrayList<>();
	private static final float[] mix = new float[CHUNK * 2];
	private static float duck = 1;

	private static void mixLoop()
	{
		byte[] out = new byte[CHUNK * 4];
		while (running)
		{
			mixChunk(out);
			SourceDataLine l = line;
			if (l == null) break;
			l.write(out, 0, out.length);
		}
	}

	/** Mix the next CHUNK frames of sound effects and music into out (16-bit little-endian stereo). */
	static void mixChunk(byte[] out)
	{
		float fadeStep = (float) (1 / (XFADE * Dsp.SR));
		Voice v;
		while ((v = incoming.poll()) != null) voices.add(v);
		short[] nt = nextTrack;
		if (nt != null)
		{
			nextTrack = null;
			for (MusicVoice m : playing) m.target = 0;
			MusicVoice m = new MusicVoice(nt);
			m.target = 1;
			playing.add(m);
		}
		if (stopMusic || !musicOn)
		{
			stopMusic = false;
			for (MusicVoice m : playing) m.target = 0;
		}
		java.util.Arrays.fill(mix, 0);
		boolean sting = false;
		for (int k = voices.size() - 1; k >= 0; k--)
		{
			Voice s = voices.get(k);
			if (s.sting) sting = true;
			int i = 0;
			if (s.delay > 0)
			{
				int skip = Math.min(CHUNK, s.delay);
				s.delay -= skip;
				i = skip;
			}
			for (; i < CHUNK && s.pos < s.data.length; i++, s.pos += 2)
			{
				mix[i * 2] += s.data[s.pos] * SFX_GAIN;
				mix[i * 2 + 1] += s.data[s.pos + 1] * SFX_GAIN;
			}
			if (s.pos >= s.data.length) voices.remove(k);
		}
		float duckTarget = sting ? DUCK : 1;
		duck += (duckTarget - duck) * (sting ? .3f : .03f);
		for (int k = playing.size() - 1; k >= 0; k--)
		{
			MusicVoice m = playing.get(k);
			int n = m.pcm.length;
			for (int i = 0; i < CHUNK; i++)
			{
				if (m.gain < m.target) m.gain = Math.min(m.target, m.gain + fadeStep);
				else if (m.gain > m.target) m.gain = Math.max(m.target, m.gain - fadeStep);
				float g = m.gain * MUSIC_GAIN * duck / 32768f;
				mix[i * 2] += m.pcm[m.pos] * g;
				mix[i * 2 + 1] += m.pcm[m.pos + 1] * g;
				m.pos += 2;
				if (m.pos >= n) m.pos = 0;
			}
			if (m.target == 0 && m.gain == 0) playing.remove(k);
		}
		for (int i = 0; i < mix.length; i++)
		{
			float x = mix[i];
			// gentle soft clip so stacked effects never crackle
			float y = x > .8f || x < -.8f ? (float) (Math.signum(x) * (.8 + .2 * Math.tanh((Math.abs(x) - .8) / .2))) : x;
			int s = Math.round(y * 32767);
			out[i * 2] = (byte) s;
			out[i * 2 + 1] = (byte) (s >> 8);
		}
	}

	/** For tests: accept calls as if a device were open, without one; drive the mix with {@link #mixChunk}. */
	static void initOffline()
	{
		running = true;
		musicOn = true;
		sfxOn = true;
	}

	static final int CHUNK_FRAMES = CHUNK;

	// ---------------------------------------------------------------- settings

	private static void loadSettings()
	{
		if (settings == null || !Files.exists(settings)) return;
		Properties p = new Properties();
		try (InputStream in = Files.newInputStream(settings))
		{
			p.load(in);
			musicOn = !"false".equals(p.getProperty("music"));
			sfxOn = !"false".equals(p.getProperty("sfx"));
		}
		catch (IOException ignored) { }
	}

	private static void saveSettings()
	{
		if (settings == null) return;
		Properties p = new Properties();
		p.setProperty("music", String.valueOf(musicOn));
		p.setProperty("sfx", String.valueOf(sfxOn));
		try
		{
			Files.createDirectories(settings.getParent());
			try (OutputStream o = Files.newOutputStream(settings)) { p.store(o, "Wildbound sound settings"); }
		}
		catch (IOException ignored) { }
	}
}
