package com.wildbound.audio;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import org.junit.Test;

public class AudioTest
{
	private static double rms(byte[] out)
	{
		double ss = 0;
		for (int i = 0; i < out.length; i += 2)
		{
			int s = (short) ((out[i] & 0xff) | (out[i + 1] << 8));
			ss += (double) s * s;
		}
		return Math.sqrt(ss / (out.length / 2.0));
	}

	@Test
	public void everySoundRendersCleanly()
	{
		for (String n : Sfx.ALL)
		{
			float[] b = Sfx.render(n);
			assertTrue(n + " is empty", b.length > 1000);
			double peak = 0;
			for (float v : b)
			{
				assertFalse(n + " has NaN", Float.isNaN(v));
				peak = Math.max(peak, Math.abs(v));
			}
			assertTrue(n + " is silent", peak > .1);
			assertTrue(n + " clips", peak <= .7);
		}
	}

	@Test
	public void musicLoopsAndMixes() throws Exception
	{
		Music.Track t = Music.render("battle2");
		assertEquals(0, t.pcm.length % 2);
		// a whole number of bars: 16 bars at 138 bpm
		assertEquals(16 * 4 * 60 / 138.0, t.pcm.length / 2.0 / Dsp.SR, .01);
		long loud = 0;
		for (short s : t.pcm) loud += Math.abs(s);
		assertTrue("track is silent", loud / (double) t.pcm.length > 500);

		Audio.initOffline();
		Audio.play("hit");
		Thread.sleep(200); // the effect renders on the audio worker the first time
		byte[] out = new byte[Audio.CHUNK_FRAMES * 4];
		double sfx = 0;
		for (int i = 0; i < 8; i++) { Audio.mixChunk(out); sfx = Math.max(sfx, rms(out)); }
		assertTrue("effect did not play", sfx > 300);

		Audio.music("battle2");
		double music = 0;
		for (int i = 0; i < 300 && music < 300; i++)
		{
			Thread.sleep(50);
			for (int k = 0; k < 20; k++) { Audio.mixChunk(out); music = Math.max(music, rms(out)); }
		}
		assertTrue("music did not start", music > 300);
	}

	@Test
	public void volumesSaveAndOldSettingsMigrate() throws Exception
	{
		Path dir = Files.createTempDirectory("wb-audio");
		Path f = dir.resolve("audio.properties");
		// the earlier on/off switches
		Files.write(f, "music=false\nsfx=true\n".getBytes(StandardCharsets.UTF_8));
		Audio.useSettings(f);
		assertEquals(0, Audio.musicVolume());
		assertEquals(Audio.DEFAULT_SFX, Audio.sfxVolume());
		assertFalse(Audio.musicOn());

		Audio.setVolume("music", 40, true);
		Audio.setVolume("master", 150, true);
		assertTrue(Audio.musicOn());
		assertEquals(100, Audio.masterVolume());
		Properties p = new Properties();
		try (java.io.InputStream in = Files.newInputStream(f)) { p.load(in); }
		assertEquals("40", p.getProperty("musicVolume"));
		assertEquals("100", p.getProperty("master"));

		Audio.setVolume("master", 0, true);
		assertFalse(Audio.sfxOn());
		Audio.resetVolumes();
		Audio.useSettings(f);
		assertEquals(Audio.DEFAULT_MUSIC, Audio.musicVolume());
		assertEquals(Audio.DEFAULT_MASTER, Audio.masterVolume());
		Audio.useSettings(null);
	}
}
