package com.osrsdeckbuilder.game;

/** Options for a single attack. */
public final class AtkOpt
{
	public boolean nostr, pierce, mh;
	public double mult = 1;
	public int vsMinion;
	public String vsTag;
	public double vsTagMul = 1;

	public AtkOpt nostr() { nostr = true; return this; }
	public AtkOpt pierce() { pierce = true; return this; }
	public AtkOpt mh() { mh = true; return this; }
	public AtkOpt mult(double m) { mult = m; return this; }
	public AtkOpt vsMinion(int m) { vsMinion = m; return this; }
	public AtkOpt vsTag(String t, double m) { vsTag = t; vsTagMul = m; return this; }

	AtkOpt copy()
	{
		AtkOpt o = new AtkOpt();
		o.nostr = nostr; o.pierce = pierce; o.mh = mh; o.mult = mult; o.vsMinion = vsMinion; o.vsTag = vsTag; o.vsTagMul = vsTagMul;
		return o;
	}
}
