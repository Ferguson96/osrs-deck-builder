package com.osrsdeckbuilder;

import com.google.gson.Gson;
import com.google.inject.Provides;
import com.osrsdeckbuilder.game.Engine;
import com.osrsdeckbuilder.ui.Assets;
import com.osrsdeckbuilder.ui.Theme;
import java.awt.Font;
import java.awt.image.BufferedImage;
import java.util.Random;
import javax.inject.Inject;
import javax.swing.SwingUtilities;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.game.ItemManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.util.AsyncBufferedImage;
import net.runelite.client.util.ImageUtil;

@PluginDescriptor(
	name = "OSRS Deck Builder",
	description = "An OSRS-inspired roguelike deckbuilder you can play in the sidebar while you skill",
	tags = {"game", "deckbuilder", "roguelike", "cards", "minigame", "afk", "slay the spire"}
)
public class DeckBuilderPlugin extends Plugin
{
	@Inject
	private ClientToolbar clientToolbar;

	@Inject
	private ConfigManager configManager;

	@Inject
	private ItemManager itemManager;

	@Inject
	private Gson gson;

	@Inject
	private DeckBuilderConfig config;

	private NavigationButton navButton;
	private DeckBuilderPanel panel;

	@Override
	protected void startUp() throws Exception
	{
		if (config.runescapeFont())
		{
			Theme.font = FontManager.getRunescapeFont();
			Theme.bold = FontManager.getRunescapeBoldFont();
			Theme.title = FontManager.getRunescapeBoldFont().deriveFont(Font.BOLD, 26f);
		}
		else
		{
			Theme.useReadableFonts();
		}

		Engine.Store store = new Engine.Store()
		{
			@Override
			public String get(String key)
			{
				return configManager.getConfiguration(DeckBuilderConfig.GROUP, "save_" + key);
			}

			@Override
			public void set(String key, String value)
			{
				configManager.setConfiguration(DeckBuilderConfig.GROUP, "save_" + key, value);
			}

			@Override
			public void del(String key)
			{
				configManager.unsetConfiguration(DeckBuilderConfig.GROUP, "save_" + key);
			}
		};

		Engine engine = new Engine(store, gson, new Random());
		Assets assets = new Assets(gson);
		assets.useItemIcons = config.itemIcons();
		assets.itemIcons = (itemId, onLoaded) ->
		{
			AsyncBufferedImage img = itemManager.getImage(itemId);
			img.onLoaded(() -> SwingUtilities.invokeLater(onLoaded));
			return img;
		};

		panel = new DeckBuilderPanel(engine, assets, config.compactHand());
		BufferedImage icon = ImageUtil.loadImageResource(getClass(), "panel_icon.png");
		navButton = NavigationButton.builder()
			.tooltip("OSRS Deck Builder")
			.icon(icon)
			.priority(9)
			.panel(panel)
			.build();
		clientToolbar.addNavigation(navButton);
	}

	@Override
	protected void shutDown() throws Exception
	{
		clientToolbar.removeNavigation(navButton);
		if (panel != null)
		{
			panel.dispose();
		}
		navButton = null;
		panel = null;
	}

	@Provides
	DeckBuilderConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(DeckBuilderConfig.class);
	}
}
