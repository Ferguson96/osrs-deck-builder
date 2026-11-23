package com.osrsdeckbuilder;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(DeckBuilderConfig.GROUP)
public interface DeckBuilderConfig extends Config
{
	String GROUP = "osrsdeckbuilder";

	@ConfigItem(
		keyName = "itemIcons",
		name = "In-game item icons",
		description = "Show cards with their real OSRS item icons instead of the game's own drawings",
		position = 1
	)
	default boolean itemIcons()
	{
		return true;
	}

	@ConfigItem(
		keyName = "runescapeFont",
		name = "RuneScape font",
		description = "Use the in-game RuneScape font for headings and buttons instead of a clean, easy-to-read font",
		position = 3
	)
	default boolean runescapeFont()
	{
		return false;
	}

	@ConfigItem(
		keyName = "compactHand",
		name = "Compact hand in sidebar",
		description = "In the narrow sidebar, show your hand as compact rows instead of full cards",
		position = 2
	)
	default boolean compactHand()
	{
		return true;
	}
}
