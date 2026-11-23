package com.osrsdeckbuilder.game;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** State of the current fight (not saved; fights restart from the map). */
public final class Combat
{
	public String kind;
	public final List<Enemy> enemies = new ArrayList<>();
	public List<Card> hand = new ArrayList<>(), draw = new ArrayList<>(), disc = new ArrayList<>(), exh = new ArrayList<>();
	public int atks, turn, played, target;
	public Integer sel;
	public boolean gotBlock, over, phoenix;
	public final PlayerState p = new PlayerState();
	public Set<String> fresh = new HashSet<>();
	public final Ca ca = new Ca();

	public static final class PlayerState
	{
		public int block, energy, spec, runes;
		public String protect;
		public final Map<String, Integer> st = new LinkedHashMap<>();
		public int s(String k) { Integer v = st.get(k); return v == null ? 0 : v; }
		public boolean has(String k) { return s(k) != 0; }
	}

	/** Combat achievement tracking for this fight. */
	public static final class Ca
	{
		public int taken, pots, prayed, prot, specs, maxHit, hitProt, healed, minHp;
	}
}
