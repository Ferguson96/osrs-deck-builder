package com.wildbound.audio;

import java.io.DataOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Renders the game's synthesised music and sound effects to WAV files for the web version (which
 * compresses them). Each music loop is written with one second of the loop's end before it and one
 * second of its start after it, so the web player can loop any exact loop-length window inside the
 * file seamlessly, whatever delay the browser's decoder adds.
 */
public final class AudioExport
{
	private AudioExport() { }

	public static final String[] SFX = {"tap", "card", "hit", "hurt", "block", "whiff", "shield", "heal", "bond", "drain", "debuff", "whoosh",
		"defeat", "coin", "step", "turn", "upgrade", "ward", "nope", "victory", "fanfare", "lose", "win", "hatch"};

	public static void main(String[] args) throws IOException
	{
		Path dir = Paths.get(args.length > 0 ? args[0] : "build/web-audio");
		Files.createDirectories(dir.resolve("music"));
		Files.createDirectories(dir.resolve("sfx"));
		StringBuilder idx = new StringBuilder("{\"pad\":1,\"music\":{");
		boolean first = true;
		java.util.List<String> ids = new java.util.ArrayList<>();
		ids.add("title");
		ids.add("camp");
		for (String k : new String[]{"map", "battle", "boss"}) for (int a = 1; a <= 5; a++) ids.add(k + a);
		for (String id : ids)
		{
			short[] pcm = Music.render(id).pcm;
			int n = pcm.length, pad = Dsp.SR * 2;
			short[] out = new short[n + pad * 2];
			System.arraycopy(pcm, n - pad, out, 0, pad);
			System.arraycopy(pcm, 0, out, pad, n);
			System.arraycopy(pcm, 0, out, pad + n, pad);
			wav(dir.resolve("music/" + id + ".wav"), out);
			idx.append(first ? "" : ",").append('"').append(id).append("\":").append(n / 2.0 / Dsp.SR);
			first = false;
			System.out.println("music " + id + " " + n / 2 / Dsp.SR + "s");
		}
		idx.append("},\"stings\":[\"victory\",\"fanfare\",\"lose\",\"win\",\"hatch\"]}");
		for (String s : SFX)
		{
			float[] f = Sfx.render(s);
			short[] out = new short[f.length];
			for (int i = 0; i < f.length; i++) out[i] = (short) Math.max(-32767, Math.min(32767, Math.round(f[i] * 32767)));
			wav(dir.resolve("sfx/" + s + ".wav"), out);
		}
		Files.write(dir.resolve("index.json"), idx.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
	}

	private static void wav(Path p, short[] stereo) throws IOException
	{
		try (OutputStream os = Files.newOutputStream(p); DataOutputStream o = new DataOutputStream(new java.io.BufferedOutputStream(os)))
		{
			int bytes = stereo.length * 2;
			o.writeBytes("RIFF"); o.writeInt(Integer.reverseBytes(36 + bytes)); o.writeBytes("WAVE");
			o.writeBytes("fmt "); o.writeInt(Integer.reverseBytes(16)); o.writeShort(Short.reverseBytes((short) 1)); o.writeShort(Short.reverseBytes((short) 2));
			o.writeInt(Integer.reverseBytes(Dsp.SR)); o.writeInt(Integer.reverseBytes(Dsp.SR * 4)); o.writeShort(Short.reverseBytes((short) 4)); o.writeShort(Short.reverseBytes((short) 16));
			o.writeBytes("data"); o.writeInt(Integer.reverseBytes(bytes));
			for (short s : stereo) o.writeShort(Short.reverseBytes(s));
		}
	}
}
