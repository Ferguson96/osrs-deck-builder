package com.wildbound.ui;

import java.awt.Color;
import java.awt.Font;
import java.util.regex.Pattern;

/** Colours and fonts: a twilight-purple base with bright, candy-coloured accents. */
public final class Theme
{
	private Theme() { }

	public static final Color BG = new Color(0x221d38);
	public static final Color PANEL = new Color(0x2f2850);
	public static final Color PANEL2 = new Color(0x3a3262);
	public static final Color EDGE = new Color(0x15122a);
	public static final Color HI = new Color(0x52478e);
	public static final Color TEXT = new Color(0xf2eeff);
	public static final Color DIM = new Color(0xa9a0d0);
	public static final Color ORANGE = new Color(0xffb347);
	public static final Color YELLOW = new Color(0xffe066);
	public static final Color GREEN = new Color(0x5fe08a);
	public static final Color RED = new Color(0xff5a72);
	public static final Color HP = new Color(0x4cd07a);
	public static final Color HP_BG = new Color(0x5a1a3a);
	public static final Color BLOCK = new Color(0x5ab8ff);
	public static final Color PURPLE = new Color(0xc77dff);
	public static final Color GOLD = new Color(0xffd23a);
	public static final Color CYAN = new Color(0xff8ac8);

	public static Font font = new Font("SansSerif", Font.PLAIN, 14);
	public static Font bold = new Font("SansSerif", Font.BOLD, 14);
	public static Font small = new Font("SansSerif", Font.PLAIN, 12);
	public static Font tiny = new Font("SansSerif", Font.PLAIN, 11);
	public static Font title = new Font("SansSerif", Font.BOLD, 24);

	/** Clean UI font: Segoe UI on Windows, the system sans elsewhere. */
	public static void useReadableFonts()
	{
		String fam = "SansSerif";
		try
		{
			for (String f : java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames())
			{
				if ("Segoe UI".equals(f)) { fam = f; break; }
			}
		}
		catch (Exception ignored) { }
		font = new Font(fam, Font.PLAIN, 14);
		bold = new Font(fam, Font.BOLD, 14);
		small = new Font(fam, Font.PLAIN, 12);
		tiny = new Font(fam, Font.PLAIN, 11);
		title = new Font(fam, Font.BOLD, 24);
	}

	public static Color rarity(String r)
	{
		switch (r)
		{
			case "C": return new Color(0x9a9a9a);
			case "U": return new Color(0x5ab8ff);
			case "R": return new Color(0xf5c542);
			case "S": return new Color(0xd08a50);
			default: return new Color(0x7a5a8a);
		}
	}

	public static Color clsColor(String cls)
	{
		switch (cls)
		{
			case "W": return new Color(0x7a2e3a);
			case "R": return new Color(0x22604e);
			case "M": return new Color(0x3c357e);
			case "N": return new Color(0x4a4668);
			case "T": return new Color(0x22604e);
			default: return new Color(0x4a2a4a);
		}
	}

	private static final Pattern EMOJI = Pattern.compile("[\\x{1F000}-\\x{1FAFF}\\x{2600}-\\x{27BF}\\x{2B00}-\\x{2BFF}\\x{FE0F}\\x{200D}\\x{2300}-\\x{23FF}\\x{1F1E6}-\\x{1F1FF}\\x{2B50}\\x{2B55}]");

	/** Strip emoji and swap glyphs the UI font may not have. */
	public static String clean(String s)
	{
		if (s == null) return "";
		String t = EMOJI.matcher(s).replaceAll("");
		t = t.replace('−', '-').replace('—', '-').replace('–', '-').replace("→", ">").replace("…", "...")
			.replace('“', '"').replace('”', '"').replace('’', '\'');
		return t.trim().replaceAll("\\s{2,}", " ");
	}
}
