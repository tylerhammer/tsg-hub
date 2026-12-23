package com.tsghub;

import com.google.gson.*;
import com.tsghub.TsgHubSidebarPanel.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.time.*;
import java.util.*;
import javax.swing.*;
import lombok.*;
import net.runelite.api.gameval.ItemID;
import net.runelite.client.util.*;
import static com.tsghub.PlayerNames.*;
import static com.tsghub.TsgHubFormat.*;
import static com.tsghub.TsgHubJson.*;
import static com.tsghub.TsgHubSession.DROP_TYPE;
import static com.tsghub.TsgHubSession.DROP_VALUE;
import static com.tsghub.TsgHubTheme.*;
import static com.tsghub.TsgHubUi.*;

@RequiredArgsConstructor
final class TsgHubDropsView
{
	private final TsgHubPlugin plugin;
	private final TsgHubSidebarPanel shell;
	final JPanel dropsPanel = new JPanel(new BorderLayout(0, GAP_M));

	private final WidthTrackingPanel dropsPage = new WidthTrackingPanel();
	private final JScrollPane dropsScroll = scroll(dropsPage);
	private final JComboBox<String> dropType = new JComboBox<>(new String[] {"All types", "Mine", "Raids", "Pets", "Log"});
	private final JComboBox<String> dropValue = new JComboBox<>(new String[] {"Any value", "1m+", "10m+"});
	private volatile int dropTypeIndex;
	private volatile int dropValueIndex;
	private JsonArray drops;
	private static final int DROP_ICON_W = 36;
	private static final int LOG_ICON_W = 14;
	private static final int LOG_ICON_H = 14;
	private static final String[] DROP_KINDS = {"", "", "raid", "pet", "log"};
	private static final long[] DROP_VALUES = {0, 1_000_000, 10_000_000};
	void setDrops(JsonArray drops)
	{
		if (Objects.equals(this.drops, drops)) return;
		this.drops = drops;
		if (shell.shows(View.DROPS)) renderDrops();
	}

	JPanel buildDropsView()
	{
		JPanel filters = panel(new GridLayout(1, 2, GAP_S, 0));
		dropTypeIndex = sessionIndex(DROP_TYPE, dropType.getItemCount());
		dropValueIndex = sessionIndex(DROP_VALUE, dropValue.getItemCount());
		dropType.setSelectedIndex(dropTypeIndex);
		dropValue.setSelectedIndex(dropValueIndex);
		dropType.setToolTipText("Drop type");
		dropValue.setToolTipText("Minimum value");
		dropType.addActionListener(e -> changeDropFilter());
		dropValue.addActionListener(e -> changeDropFilter());
		filters.add(dropType);
		filters.add(dropValue);
		dropsPanel.setOpaque(false);
		dropsPanel.add(filters, BorderLayout.NORTH);
		dropsPanel.add(dropsScroll, BorderLayout.CENTER);
		return dropsPanel;
	}

	private int sessionIndex(String key, int size)
	{
		try
		{
			int index = Integer.parseInt(plugin.session().get(key));
			return index >= 0 && index < size ? index : 0;
		}
		catch (NumberFormatException e)
		{
			return 0;
		}
	}

	private void changeDropFilter()
	{
		if (dropTypeIndex == dropType.getSelectedIndex() && dropValueIndex == dropValue.getSelectedIndex()) return;
		dropTypeIndex = Math.max(0, dropType.getSelectedIndex());
		dropValueIndex = Math.max(0, dropValue.getSelectedIndex());
		plugin.session().set(DROP_TYPE, dropTypeIndex == 0 ? "" : String.valueOf(dropTypeIndex));
		plugin.session().set(DROP_VALUE, dropValueIndex == 0 ? "" : String.valueOf(dropValueIndex));
		drops = null;
		if (shell.shows(View.DROPS)) renderDrops();
		plugin.drops().load(false);
	}

	String dropsQuery()
	{
		String query = "";
		String kind = DROP_KINDS[dropTypeIndex];
		if (!kind.isEmpty()) query += "&kind=" + kind;
		if (dropTypeIndex == 1) query += "&player=" + TsgHubApi.encode(plugin.clan().playerName());
		if (dropValueIndex > 0) query += "&minValue=" + DROP_VALUES[dropValueIndex];
		return query;
	}

	void showDrops()
	{
		if (shell.pinned == View.DROPS)
		{
			shell.dock.expand();
			plugin.drops().load(false);
			return;
		}
		shell.setView(View.DROPS);
		renderDrops();
		plugin.drops().load(false);
	}

	void renderDrops()
	{
		shell.viewHeader(View.DROPS, "Drops", "", "");
		dropsPage.removeAll();
		if (drops == null)
		{
			dropsPage.add(caption("Loading drops..."));
		}
		else if (drops.size() == 0 && dropTypeIndex == 0 && dropValueIndex == 0)
		{
			dropsPage.add(errorPanel("No drops yet", "Clan broadcasts for drops, raid loot, pets and collection log items show up here."));
		}
		else if (drops.size() == 0)
		{
			dropsPage.add(errorPanel("No matching drops", "Nothing recent matches this type and value."));
		}
		else
		{
			Instant now = clock.instant();
			ZoneId zone = ZoneId.systemDefault();
			String day = null;
			for (int i = 0; i < drops.size(); i++)
			{
				JsonObject drop = drops.get(i).getAsJsonObject();
				String nextDay = TsgHubDrops.dropDay(str(drop, "receivedAt"), now, zone);
				if (!nextDay.equals(day))
				{
					dropsPage.add(listHeading(nextDay, i == 0, null));
					day = nextDay;
				}
				addCard(dropsPage, dropCard(drop, now, zone, true));
			}
		}
		refresh(dropsPage);
	}

	JPanel dropCard(JsonObject drop, Instant now, ZoneId zone, boolean showPlayer)
	{
		String player = str(drop, "player");
		boolean self = samePlayer(player, plugin.clan().playerName());
		JPanel card = card();
		if (self) highlightSelf(card);
		JLabel icon = dropIcon(integer(drop, "itemId", 0));
		if (icon != null) card.add(icon, BorderLayout.WEST);

		String item = str(drop, "name");
		JLabel name = shrinkable(boldLabel(item.isEmpty() ? str(drop, "item") : item));
		JPanel tags = panel(new FlowLayout(FlowLayout.LEFT, 0, 0));
		JLabel log = null;
		for (JsonElement tag : array(drop, "tags"))
		{
			Color color = tag.isJsonObject() ? ColorUtil.fromHex(str(tag.getAsJsonObject(), "color")) : null;
			if (color == null) continue;
			String text = str(tag.getAsJsonObject(), "text");
			if ("Log".equals(text))
			{
				log = logIcon();
				continue;
			}
			if (tags.getComponentCount() > 0) tags.add(label(" \u00b7 ", MUTED, smallFont()));
			tags.add(label(text, color, smallFont()));
		}
		long value = drop.has("value") ? drop.get("value").getAsLong() : 0;
		Component east = value > 0 ? label(formatGp(value), value >= 1_000_000 ? WARNING : MUTED, smallFont()) : log;
		if (east == log) log = null;
		Component who = showPlayer ? shrinkable(label(player, self ? ACCENT : MUTED, smallFont())) : log == null ? tags : row(tags, log);
		JPanel second = row(who, east == null ? Box.createHorizontalStrut(0) : east);
		String at = str(drop, "receivedAt");
		String when = showPlayer ? TsgHubDrops.dropWhen(at, now, zone) : TsgHubDrops.dropDate(at, now, zone);
		JPanel text = twoLines(row(name, caption(when)), second);
		if (showPlayer && (tags.getComponentCount() > 0 || log != null)) addGap(text, GAP_XS, log == null ? tags : row(tags, log));
		card.add(fillWidth(text), BorderLayout.CENTER);
		fullTextTooltip(card, () -> TsgHubDrops.dropTooltip(drop));
		return fitHeight(card);
	}

	private JLabel logIcon()
	{
		JLabel label = new JLabel();
		label.setToolTipText("New collection log item");
		AsyncBufferedImage image = plugin.getItemImage(ItemID.COLLECTION_LOG);
		if (image == null) return label;
		ImageIcon icon = new ImageIcon(ImageUtil.resizeImage(trim(image), LOG_ICON_W, LOG_ICON_H, true));
		label.setIcon(icon);
		image.onLoaded(() -> SwingUtilities.invokeLater(() -> {
			icon.setImage(ImageUtil.resizeImage(trim(image), LOG_ICON_W, LOG_ICON_H, true));
			label.repaint();
		}));
		return label;
	}

	private static BufferedImage trim(BufferedImage image)
	{
		int minX = image.getWidth(), minY = image.getHeight(), maxX = -1, maxY = -1;
		for (int y = 0; y < image.getHeight(); y++)
		{
			for (int x = 0; x < image.getWidth(); x++)
			{
				if ((image.getRGB(x, y) >>> 24) == 0) continue;
				minX = Math.min(minX, x);
				minY = Math.min(minY, y);
				maxX = Math.max(maxX, x);
				maxY = Math.max(maxY, y);
			}
		}
		return maxX < 0 ? image : image.getSubimage(minX, minY, maxX - minX + 1, maxY - minY + 1);
	}

	private JLabel dropIcon(int itemId)
	{
		if (itemId <= 0) return null;
		AsyncBufferedImage image = plugin.getItemImage(itemId);
		if (image == null) return null;
		JLabel label = new JLabel()
		{
			@Override
			protected void paintComponent(Graphics g)
			{
				Graphics2D g2 = smooth(g);
				g2.setColor(SLOT);
				g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
				g2.dispose();
				super.paintComponent(g);
			}
		};
		label.setHorizontalAlignment(JLabel.CENTER);
		label.setPreferredSize(new Dimension(DROP_ICON_W, DROP_ICON_W));
		image.addTo(label);
		return label;
	}
}
