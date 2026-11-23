package com.osrsdeckbuilder.game;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** A run in progress. Saved as JSON whenever the player is on the map. */
public final class Run
{
	public String cls;
	public int wild, hp, maxHp, gold, pp, maxPP, act, floor, removes, actFights, cooks;
	public List<Card> deck = new ArrayList<>();
	public List<String> relics = new ArrayList<>();
	public String[] potions = new String[3];
	public String protect, pos, lastEnc, lastElite;
	public List<String> boss = new ArrayList<>();
	public List<String> visited = new ArrayList<>();
	public List<String> seenEv = new ArrayList<>();
	public boolean lifeUsed;
	public MapState map;
	public Map<String, Integer> stats = new LinkedHashMap<>();
	public Set<Integer> seenU;
	public List<String> seenR;
	public int uidc;

	public int stat(String k) { Integer v = stats.get(k); return v == null ? 0 : v; }
	public void addStat(String k, int n) { stats.put(k, stat(k) + n); }

	public static final class MapNode
	{
		public int r, c;
		public String type;
		public List<String> next = new ArrayList<>();
		public MapNode() { }
		MapNode(int r, int c) { this.r = r; this.c = c; }
	}

	public static final class MapState
	{
		public Map<String, MapNode> nodes = new LinkedHashMap<>();
		public int rows;
	}
}
