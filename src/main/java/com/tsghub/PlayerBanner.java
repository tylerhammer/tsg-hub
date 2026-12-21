/*
 * Copyright (c) 2020, TheStonedTurtle <https://github.com/TheStonedTurtle>
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR
 * ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND
 * ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */
package com.tsghub;

import com.google.common.base.*;
import java.awt.*;
import java.awt.image.*;
import javax.swing.*;
import net.runelite.api.*;
import net.runelite.api.gameval.SpriteID;
import net.runelite.client.game.*;
import net.runelite.client.util.*;
import static com.tsghub.TsgHubTheme.*;
import static com.tsghub.TsgHubUi.*;

class PlayerBanner extends JPanel
{
	private static final int STAT_ICON = 16;
	private static final String SPRITE_KEY = "tsghub.sprite";
	private static final int[] SPELLBOOK_SPRITES = {SpriteID.SideIcons.MAGIC, SpriteID.SideIcons.SPELLBOOK_ANCIENT_MAGICKS, SpriteID.SideIcons.SPELLBOOK_LUNAR, SpriteID.SideIcons.SPELLBOOK_ARCEUUS};
	private static final String[] SPELLBOOKS = {"Standard", "Ancient", "Lunar", "Arceuus"};
	private static final Icon READY = readyIcon();

	private final SpriteManager spriteManager;
	private final JLabel nameLabel = fullTextLabel();
	private final JLabel worldLabel = worldChip(0, false);
	private final JLabel areaLabel = fullTextLabel();
	private final JLabel spellbookLabel = new JLabel();
	private final JLabel hpLabel = statLabel("Hitpoints");
	private final JLabel prayerLabel = statLabel("Prayer");
	private final JLabel specLabel = statLabel("Special attack");
	private final JLabel runLabel = statLabel("Run energy");

	private PartyPlayer player;
	private boolean displayWorld;
	private BufferedImage currentHeart;
	private boolean heartSet;
	private Boolean usingStamIcon;
	private int spellbook = Integer.MIN_VALUE;

	PlayerBanner(PartyPlayer player, boolean displayWorld, SpriteManager spriteManager)
	{
		this.player = player;
		this.displayWorld = displayWorld;
		this.spriteManager = spriteManager;
		setOpaque(false);
		setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));

		nameLabel.setFont(boldFont());
		nameLabel.setMinimumSize(new Dimension(0, 0));
		areaLabel.setFont(smallFont());
		areaLabel.setMinimumSize(new Dimension(0, 0));

		JPanel stats = new JPanel(new GridLayout(1, 4, 2, 0))
		{
			@Override
			protected void paintComponent(Graphics g)
			{
				paintSlot(g, this, SLOT);
			}
		};
		stats.setOpaque(false);
		stats.setBorder(BorderFactory.createEmptyBorder(4, 6, 3, 4));
		for (JLabel stat : new JLabel[]{hpLabel, prayerLabel, specLabel, runLabel}) stats.add(stat);
		add(row(nameLabel, north(worldLabel)));
		add(gap(GAP_XS));
		add(row(areaLabel, spellbookLabel));
		add(gap(GAP_S));
		add(stats);

		setSprite(prayerLabel, SpriteID.Staticons.PRAYER);
		setSprite(specLabel, SpriteID.OVERLAY_MULTIWAY);
		update(player);
	}

	void update(PartyPlayer player)
	{
		this.player = player;
		boolean online = !Strings.isNullOrEmpty(player.getUsername());
		nameLabel.setText(online ? player.getUsername() : "Not logged in");
		nameLabel.setForeground(online ? TEXT : MUTED);
		boolean ready = online && player.isReady();
		nameLabel.setIcon(ready ? READY : null);
		nameLabel.setIconTextGap(4);
		String combat = online && player.getStats() != null ? "Combat level " + player.getStats().getCombatLevel() : null;
		nameLabel.setToolTipText(ready ? (combat == null ? "Ready" : "Ready · " + combat) : combat);
		updateWorld(player, displayWorld);
		refreshStats();
		updateSpellbookIcon(player.getSpellbook());
	}

	void refreshStats()
	{
		int hp = player.getSkillBoostedLevel(Skill.HITPOINTS);
		int prayer = player.getSkillBoostedLevel(Skill.PRAYER);
		hpLabel.setText(String.valueOf(hp));
		hpLabel.setForeground(levelColor(hp, player.getSkillRealLevel(Skill.HITPOINTS, false)));
		prayerLabel.setText(String.valueOf(prayer));
		prayerLabel.setForeground(levelColor(prayer, player.getSkillRealLevel(Skill.PRAYER, false)));
		specLabel.setText(player.getStats() == null ? "0" : String.valueOf(player.getStats().getSpecialPercent()));
		runLabel.setText(player.getStats() == null ? "0" : String.valueOf(player.getStats().getRunEnergy()));
	}

	void updateWorld(PartyPlayer player, boolean displayWorlds)
	{
		displayWorld = displayWorlds;
		boolean online = !Strings.isNullOrEmpty(player.getUsername());
		boolean inGame = online && player.getWorld() > 0;
		worldLabel.setText(displayWorlds && inGame ? "W" + player.getWorld() : "");
		worldLabel.setVisible(displayWorlds && inGame);
		String area = Strings.nullToEmpty(player.getArea());
		String text = !online ? "Last seen stats" : !inGame ? "Not logged in" : area;
		areaLabel.setText(text);
		areaLabel.setForeground(inGame && !area.isEmpty() ? SUCCESS : MUTED);
	}

	void setCurrentHeart(BufferedImage img)
	{
		if (heartSet && img == currentHeart) return;
		heartSet = true;
		currentHeart = img;
		if (img == null)
		{
			setSprite(hpLabel, SpriteID.Staticons.HITPOINTS);
			return;
		}
		hpLabel.putClientProperty(SPRITE_KEY, null);
		hpLabel.setIcon(new ImageIcon(ImageUtil.resizeImage(img, STAT_ICON, STAT_ICON)));
	}

	void setUsingStamIcon(boolean stamina)
	{
		if (usingStamIcon != null && usingStamIcon == stamina) return;
		usingStamIcon = stamina;
		setSprite(runLabel, stamina ? SpriteID.OrbIcon.RUN_ICON_SLOWED_DEPLETION : SpriteID.OrbIcon.RUN);
	}

	private void updateSpellbookIcon(int book)
	{
		if (book == spellbook) return;
		spellbook = book;
		int i = book >= 1 && book <= 3 ? book : 0;
		setSprite(spellbookLabel, SPELLBOOK_SPRITES[i]);
		spellbookLabel.setToolTipText(SPELLBOOKS[i] + " spellbook");
	}

	private void setSprite(JLabel label, int spriteID)
	{
		label.putClientProperty(SPRITE_KEY, spriteID);
		spriteManager.getSpriteAsync(spriteID, 0, img -> SwingUtilities.invokeLater(() -> {
			if (Integer.valueOf(spriteID).equals(label.getClientProperty(SPRITE_KEY)))
				label.setIcon(new ImageIcon(ImageUtil.resizeImage(img, STAT_ICON, STAT_ICON)));
		}));
	}

	private static Icon readyIcon()
	{
		Font font = boldFont();
		BufferedImage probe = new BufferedImage(40, 40, BufferedImage.TYPE_INT_ARGB);
		Graphics2D p = probe.createGraphics();
		p.setFont(font);
		int ascent = p.getFontMetrics().getAscent();
		int height = p.getFontMetrics().getHeight();
		p.drawString("R", 10, 10 + ascent);
		p.dispose();
		int left = 40, right = -1, top = 40, bottom = -1;
		for (int y = 0; y < 40; y++)
			for (int x = 0; x < 40; x++)
				if (probe.getRGB(x, y) >>> 24 != 0)
				{
					left = Math.min(left, x);
					right = Math.max(right, x);
					top = Math.min(top, y);
					bottom = Math.max(bottom, y);
				}
		int w = right - left + 1, h = bottom - top + 1, pad = 2;
		int size = h + pad * 2;
		int y0 = top - 10 - pad;
		BufferedImage img = new BufferedImage(size, Math.max(height, y0 + size), BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = smooth(img.getGraphics());
		g.setColor(SUCCESS);
		g.fillRoundRect(0, y0, size, size, 4, 4);
		g.setFont(font);
		g.setColor(BACKGROUND);
		g.drawString("R", (size - w) / 2 - (left - 10), ascent);
		g.dispose();
		return new ImageIcon(img);
	}

	private static JLabel statLabel(String tooltip)
	{
		JLabel label = label("", TEXT, plainFont());
		label.setIconTextGap(3);
		label.setToolTipText(tooltip);
		return label;
	}

	@Override
	public Dimension getMaximumSize()
	{
		return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
	}
}
