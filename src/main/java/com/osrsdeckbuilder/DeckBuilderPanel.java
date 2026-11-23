package com.osrsdeckbuilder;

import com.osrsdeckbuilder.game.Engine;
import com.osrsdeckbuilder.ui.Assets;
import com.osrsdeckbuilder.ui.GameView;
import com.osrsdeckbuilder.ui.Theme;
import com.osrsdeckbuilder.ui.Tiles;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ScrollPaneConstants;
import net.runelite.client.ui.PluginPanel;

/** Sidebar panel. Holds the game, or a placeholder while the game is popped out into its own window. */
class DeckBuilderPanel extends PluginPanel
{
	private final GameView view;
	private final JScrollPane scroll;
	private final JPanel docked;
	private JFrame frame;

	DeckBuilderPanel(Engine engine, Assets assets, boolean compactHand)
	{
		super(false);
		setLayout(new BorderLayout());
		setBackground(Theme.BG);
		view = new GameView(engine, assets);
		view.compactHand = compactHand;
		view.onPopout = this::togglePopout;
		scroll = scroller(view);
		add(scroll, BorderLayout.CENTER);

		docked = new JPanel();
		docked.setLayout(new BoxLayout(docked, BoxLayout.Y_AXIS));
		docked.setBackground(Theme.BG);
		docked.setBorder(BorderFactory.createEmptyBorder(10, 8, 10, 8));
		JLabel l = new JLabel("<html>OSRS Deck Builder is open in its own window.</html>");
		l.setForeground(Theme.TEXT);
		docked.add(l);
		docked.add(Tiles.btn("Dock it back here", this::togglePopout));
	}

	private static JScrollPane scroller(GameView v)
	{
		JPanel holder = GameView.wrap(v);
		JScrollPane sp = new JScrollPane(holder, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED, ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
		sp.setBorder(BorderFactory.createEmptyBorder());
		sp.getVerticalScrollBar().setUnitIncrement(24);
		sp.getViewport().setBackground(Theme.BG);
		return sp;
	}

	private void togglePopout()
	{
		if (frame == null)
		{
			remove(scroll);
			add(docked, BorderLayout.NORTH);
			frame = new JFrame("OSRS Deck Builder");
			frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
			frame.addWindowListener(new WindowAdapter()
			{
				@Override
				public void windowClosing(WindowEvent e)
				{
					togglePopout();
				}
			});
			frame.getContentPane().setBackground(Theme.BG);
			frame.getContentPane().add(scroll);
			frame.setMinimumSize(new Dimension(420, 500));
			frame.setSize(900, 860);
			frame.setLocationRelativeTo(this);
			view.popped = true;
			frame.setVisible(true);
		}
		else
		{
			frame.getContentPane().remove(scroll);
			frame.dispose();
			frame = null;
			remove(docked);
			add(scroll, BorderLayout.CENTER);
			view.popped = false;
		}
		view.rebuild();
		revalidate();
		repaint();
	}

	void dispose()
	{
		view.dispose();
		if (frame != null)
		{
			frame.dispose();
			frame = null;
		}
	}
}
