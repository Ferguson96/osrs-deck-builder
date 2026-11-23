package com.osrsdeckbuilder.game;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Account-wide progress: unlocks, pets, permanent cards, collection log, combat achievements. */
public final class Meta
{
	public int v = 2;
	public Map<String, Integer> wild = new LinkedHashMap<>();
	public Map<String, Integer> wins = new LinkedHashMap<>();
	public Map<String, Integer> pets = new LinkedHashMap<>();
	public String petSel;
	public Map<String, List<String>> vrare = new LinkedHashMap<>();
	public Clog clog = new Clog();
	public Map<String, Long> ca = new LinkedHashMap<>();
	public boolean fast;

	public static final class Clog
	{
		public Map<String, Integer> kc = new LinkedHashMap<>();
		public Map<String, Integer> cards = new LinkedHashMap<>();
		public Map<String, Integer> relics = new LinkedHashMap<>();
	}

	void fix()
	{
		if (wild == null) wild = new LinkedHashMap<>();
		if (wins == null) wins = new LinkedHashMap<>();
		if (pets == null) pets = new LinkedHashMap<>();
		if (vrare == null) vrare = new LinkedHashMap<>();
		if (clog == null) clog = new Clog();
		if (clog.kc == null) clog.kc = new LinkedHashMap<>();
		if (clog.cards == null) clog.cards = new LinkedHashMap<>();
		if (clog.relics == null) clog.relics = new LinkedHashMap<>();
		if (ca == null) ca = new LinkedHashMap<>();
		for (String k : new String[]{"W", "R", "M"})
		{
			wild.putIfAbsent(k, 0);
			wins.putIfAbsent(k, 0);
			List<String> l = vrare.get(k);
			if (l == null) l = new ArrayList<>();
			l.removeIf(id -> !Defs.CARDS.containsKey(id));
			vrare.put(k, l);
		}
	}

	public int wild(String k) { Integer x = wild.get(k); return x == null ? 0 : x; }
	public int wins(String k) { Integer x = wins.get(k); return x == null ? 0 : x; }
	public int pet(String k) { Integer x = pets.get(k); return x == null ? 0 : x; }
	public int kc(String k) { Integer x = clog.kc.get(k); return x == null ? 0 : x; }
}
