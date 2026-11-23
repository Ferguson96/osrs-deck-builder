package com.osrsdeckbuilder;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.google.gson.Gson;
import com.osrsdeckbuilder.game.Card;
import com.osrsdeckbuilder.game.Defs;
import com.osrsdeckbuilder.game.Engine;
import com.osrsdeckbuilder.game.Run;
import java.util.Random;
import org.junit.Test;

public class DeckBuilderSimTest
{
	@Test
	public void botsFinishRunsWithoutErrors()
	{
		Random rng = new Random(42);
		for (String cls : new String[]{"W", "R", "M"})
		{
			for (int i = 0; i < 8; i++)
			{
				Engine g = new Engine(new BotSim.Mem(), new Gson(), rng);
				String res = BotSim.play(g, cls, rng, new String[]{""});
				assertTrue("run ended: " + res, "over".equals(res) || "win".equals(res));
				assertEquals("no duplicate relics", g.run.relics.size(), new java.util.HashSet<>(g.run.relics).size());
			}
		}
	}

	@Test
	public void runSaveRoundTrips()
	{
		BotSim.Mem store = new BotSim.Mem();
		Gson gson = new Gson();
		Engine a = new Engine(store, gson, new Random(3));
		a.newRun("R", 2, null);
		a.run.deck.add(a.mkCard("r_tbow", true));
		a.saveRun();
		Engine b = new Engine(store, gson, new Random(4));
		assertTrue(b.continueRun());
		Run r = b.run;
		assertEquals("R", r.cls);
		assertEquals(2, r.wild);
		assertEquals(a.run.deck.size(), r.deck.size());
		Card last = r.deck.get(r.deck.size() - 1);
		assertEquals("r_tbow", last.id);
		assertTrue(last.up);
		assertEquals(a.run.map.nodes.size(), r.map.nodes.size());
		assertNotNull(b.availNodes());
		b.enterNode(b.availNodes().get(0));
		assertEquals("combat", b.screen);
	}

	@Test
	public void saveCodesRoundTrip()
	{
		Engine a = new Engine(new BotSim.Mem(), new Gson(), new Random(8));
		a.meta().clog.kc.put("elvarg", 4);
		a.meta().pets.put("sol", 1);
		a.meta().vrare.get("M").add("m_tumeken");
		a.saveMeta();
		String code = a.exportCode();
		assertTrue(code.startsWith("ODB1:"));
		Engine b = new Engine(new BotSim.Mem(), new Gson(), new Random(9));
		b.importMeta(b.parseCode("  " + code + "\n"));
		assertEquals(4, b.meta().kc("elvarg"));
		assertEquals(1, b.meta().pet("sol"));
		assertEquals("m_tumeken", b.meta().vrare.get("M").get(0));
		try { b.parseCode(code.substring(0, 40)); assertTrue("should reject", false); } catch (IllegalArgumentException expected) { }
	}

	@Test
	public void relicsAreOnePerRun()
	{
		Engine g = new Engine(new BotSim.Mem(), new Gson(), new Random(5));
		g.newRun("W", 0, null);
		int n = g.run.relics.size();
		g.gainRelic("berserker");
		g.gainRelic("berserker");
		assertEquals(n + 1, g.run.relics.size());
		for (int i = 0; i < 200; i++) assertTrue(!"berserker".equals(g.randRelic("U")));
	}

	@Test
	public void everyCardHasAnEffectOrIsUnplayable()
	{
		Defs.load();
		for (Defs.CardDef d : Defs.CARDS.values())
		{
			assertTrue(d.id, d.f != null || d.unplay);
		}
	}
}
