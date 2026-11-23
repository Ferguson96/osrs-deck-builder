package com.osrsdeckbuilder.game;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** A live enemy in combat. */
public final class Enemy
{
	public int uid;
	public String id, n, em, weak, intent, eprot, phase, vk;
	public Defs.EnemyDef def;
	public int hp, max, block, turn, stolen, ph = -1;
	public boolean elite, boss, minion, dead, reborn;
	public List<String> tags;
	public final Map<String, Integer> st = new LinkedHashMap<>();
	public final List<String> hist = new ArrayList<>();
	public final Set<String> flags = new HashSet<>();
	public Map<String, Integer> hitsBy = new HashMap<>();

	public int s(String k) { Integer v = st.get(k); return v == null ? 0 : v; }
	public boolean has(String k) { return s(k) != 0; }
}
