package com.osrsdeckbuilder;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

/** Run this from your IDE to start RuneLite with OSRS Deck Builder loaded (developer mode). */
public class DeckBuilderPluginTest
{
	public static void main(String[] args) throws Exception
	{
		ExternalPluginManager.loadBuiltin(DeckBuilderPlugin.class);
		RuneLite.main(args);
	}
}
