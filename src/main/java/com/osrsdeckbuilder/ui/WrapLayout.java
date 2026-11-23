package com.osrsdeckbuilder.ui;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Insets;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;

/** FlowLayout that wraps to new rows and reports the wrapped height. */
public class WrapLayout extends FlowLayout
{
	public WrapLayout(int align, int hgap, int vgap) { super(align, hgap, vgap); }

	@Override
	public Dimension preferredLayoutSize(Container target) { return layoutSize(target, true); }

	@Override
	public Dimension minimumLayoutSize(Container target)
	{
		Dimension d = layoutSize(target, false);
		d.width -= getHgap() + 1;
		return d;
	}

	private Dimension layoutSize(Container target, boolean preferred)
	{
		synchronized (target.getTreeLock())
		{
			int targetWidth = target.getSize().width;
			Container c = target;
			while (c.getSize().width == 0 && c.getParent() != null) c = c.getParent();
			targetWidth = c.getSize().width;
			if (targetWidth == 0) targetWidth = Integer.MAX_VALUE;
			int hgap = getHgap(), vgap = getVgap();
			Insets in = target.getInsets();
			int maxWidth = targetWidth - (in.left + in.right + hgap * 2);
			Dimension dim = new Dimension(0, 0);
			int rowWidth = 0, rowHeight = 0;
			for (int i = 0; i < target.getComponentCount(); i++)
			{
				Component m = target.getComponent(i);
				if (!m.isVisible()) continue;
				Dimension d = preferred ? m.getPreferredSize() : m.getMinimumSize();
				if (rowWidth + d.width > maxWidth)
				{
					addRow(dim, rowWidth, rowHeight);
					rowWidth = 0; rowHeight = 0;
				}
				if (rowWidth != 0) rowWidth += hgap;
				rowWidth += d.width;
				rowHeight = Math.max(rowHeight, d.height);
			}
			addRow(dim, rowWidth, rowHeight);
			dim.width += in.left + in.right + hgap * 2;
			dim.height += in.top + in.bottom + vgap * 2;
			Container sp = SwingUtilities.getAncestorOfClass(JScrollPane.class, target);
			if (sp != null && target.isValid()) dim.width -= hgap + 1;
			return dim;
		}
	}

	private void addRow(Dimension dim, int rowWidth, int rowHeight)
	{
		dim.width = Math.max(dim.width, rowWidth);
		if (dim.height > 0) dim.height += getVgap();
		dim.height += rowHeight;
	}
}
