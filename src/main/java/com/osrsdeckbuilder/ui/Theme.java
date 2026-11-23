package com.osrsdeckbuilder.ui;

import java.awt.Color;
import java.awt.Font;
import java.util.regex.Pattern;

/** OSRS-styled colours and fonts. Fonts are replaced with RuneLite's RuneScape fonts by the plugin. */
public final class Theme
{
	private Theme() { }

	public static final Color BG = new Color(0x2b251c);
	public static final Color PANEL = new Color(0x3e3529);
	public static final Color PANEL2 = new Color(0x4a3f31);
	public static final Color EDGE = new Color(0x1d1a14);
	public static final Color HI = new Color(0x5d5244);
	public static final Color TEXT = new Color(0xe8dcb5);
	public static final Color DIM = new Color(0x9a8c6c);
	public static final Color ORANGE = new Color(0xff981f);
	public static final Color YELLOW = new Color(0xffff00);
	public static final Color GREEN = new Color(0x0dc10d);
	public static final Color RED = new Color(0xff3030);
	public static final Color HP = new Color(0x2e8b2e);
	public static final Color HP_BG = new Color(0x7a1414);
	public static final Color BLOCK = new Color(0x58a8ff);
	public static final Color PURPLE = new Color(0xc44aff);
	public static final Color GOLD = new Color(0xe8c23a);
	public static final Color CYAN = new Color(0x7ad6ff);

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
			case "U": return new Color(0x58a8ff);
			case "R": return new Color(0xf5c542);
			case "S": return new Color(0x8b7550);
			default: return new Color(0x7a5a8a);
		}
	}

	public static Color clsColor(String cls)
	{
		switch (cls)
		{
			case "W": return new Color(0x5a2a22);
			case "R": return new Color(0x2a4a22);
			case "M": return new Color(0x22305a);
			case "N": return new Color(0x4b4b4b);
			case "T": return new Color(0x2a4a22);
			default: return new Color(0x3a2a3a);
		}
	}

	private static final Pattern EMOJI = Pattern.compile("[\\x{1F000}-\\x{1FAFF}\\x{2600}-\\x{27BF}\\x{2B00}-\\x{2BFF}\\x{FE0F}\\x{200D}\\x{2300}-\\x{23FF}\\x{1F1E6}-\\x{1F1FF}\\x{2B50}\\x{2B55}]");

	/** Strip emoji and swap glyphs the RuneScape fonts may not have. */
	public static String clean(String s)
	{
		if (s == null) return "";
		String t = EMOJI.matcher(s).replaceAll("");
		t = t.replace('−', '-').replace('—', '-').replace('–', '-').replace("→", ">").replace("…", "...")
			.replace('“', '"').replace('”', '"').replace('’', '\'');
		return t.trim().replaceAll("\\s{2,}", " ");
	}
}
