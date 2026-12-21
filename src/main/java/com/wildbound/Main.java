package com.wildbound;

import com.google.gson.Gson;
import com.wildbound.audio.Audio;
import com.wildbound.game.Engine;
import com.wildbound.ui.Assets;
import com.wildbound.ui.CreatureArt;
import com.wildbound.ui.GameView;
import com.wildbound.ui.Theme;
import java.awt.Dimension;
import java.awt.Image;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingUtilities;
import javax.swing.ToolTipManager;

/** Starts Wildbound in its own window. */
public final class Main
{
	private Main() { }

	/** Saves each key as a small JSON file in the save folder (~/.wildbound by default). */
	public static final class FileStore implements Engine.Store
	{
		private final Path dir;

		public FileStore(Path dir) { this.dir = dir; }

		private Path file(String key) { return dir.resolve("save_" + key.replaceAll("[^a-zA-Z0-9_-]", "") + ".json"); }

		@Override
		public String get(String key)
		{
			try
			{
				Path f = file(key);
				return Files.exists(f) ? new String(Files.readAllBytes(f), StandardCharsets.UTF_8) : null;
			}
			catch (IOException e) { return null; }
		}

		@Override
		public void set(String key, String value)
		{
			try
			{
				Files.createDirectories(dir);
				Path tmp = dir.resolve(file(key).getFileName() + ".tmp");
				Files.write(tmp, value.getBytes(StandardCharsets.UTF_8));
				Files.move(tmp, file(key), StandardCopyOption.REPLACE_EXISTING);
			}
			catch (IOException e) { System.err.println("Wildbound: could not save " + key + ": " + e.getMessage()); }
		}

		@Override
		public void del(String key)
		{
			try { Files.deleteIfExists(file(key)); }
			catch (IOException ignored) { }
		}
	}

	public static Path saveDir()
	{
		String custom = System.getProperty("wildbound.saveDir", System.getenv("WILDBOUND_SAVE_DIR"));
		if (custom != null && !custom.isEmpty()) return Paths.get(custom);
		return Paths.get(System.getProperty("user.home"), ".wildbound");
	}

	public static void main(String[] args)
	{
		Audio.init(saveDir().resolve("audio.properties"));
		SwingUtilities.invokeLater(() ->
		{
			Theme.useReadableFonts();
			ToolTipManager.sharedInstance().setInitialDelay(300);
			Gson gson = new Gson();
			Engine engine = new Engine(new FileStore(saveDir()), gson, new Random());
			Assets assets = new Assets(gson);
			GameView view = new GameView(engine, assets);

			JPanel holder = GameView.wrap(view);
			JScrollPane sp = new JScrollPane(holder, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED, ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
			sp.setBorder(BorderFactory.createEmptyBorder());
			sp.getVerticalScrollBar().setUnitIncrement(24);
			sp.getViewport().setBackground(Theme.BG);

			JFrame frame = new JFrame("Wildbound");
			List<Image> icons = new ArrayList<>();
			for (int s : new int[]{16, 32, 48, 128}) icons.add(CreatureArt.icon(s));
			frame.setIconImages(icons);
			frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
			frame.getContentPane().setBackground(Theme.BG);
			frame.getContentPane().add(sp);
			frame.setMinimumSize(new Dimension(320, 500));
			frame.setSize(920, 900);
			frame.setLocationRelativeTo(null);
			frame.addWindowListener(new java.awt.event.WindowAdapter()
			{
				@Override
				public void windowClosing(java.awt.event.WindowEvent e)
				{
					if ("map".equals(engine.screen)) engine.saveRun();
					view.dispose();
					Audio.shutdown();
				}
			});
			frame.setVisible(true);
		});
	}
}
