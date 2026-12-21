package com.tsghub;

import java.awt.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.*;
import java.util.function.*;
import javax.swing.*;
import lombok.*;
import net.runelite.api.*;
import net.runelite.api.coords.*;
import net.runelite.api.events.*;
import net.runelite.client.eventbus.*;
import net.runelite.client.events.PartyChanged;
import net.runelite.client.game.chatbox.*;
import net.runelite.client.party.*;
import net.runelite.client.party.events.*;
import net.runelite.client.party.messages.*;
import net.runelite.client.ui.components.colorpicker.*;
import net.runelite.client.ui.overlay.*;
import net.runelite.client.util.*;

final class TsgHubPartyTiles extends Overlay
{
	static final int MAX_TILES = 100;
	private static final int MAX_LABEL = 40;
	private static final String TARGET = ColorUtil.wrapWithColorTag("Party tile", TsgHubTilePacks.DEFAULT_COLOR);

	@Data
	@NoArgsConstructor
	@EqualsAndHashCode(callSuper = true)
	static final class TsgPartyTiles extends PartyMemberMessage
	{
		boolean clear;
		boolean remove;
		List<Mark> t = new ArrayList<>();
	}

	@Data
	@NoArgsConstructor
	@AllArgsConstructor
	static final class Mark
	{
		int x;
		int y;
		int z;
		String c;
		String l;

		WorldPoint point() { return new WorldPoint(x, y, z); }
	}

	private final Client client;
	private final PartyService partyService;
	private final WSClient wsClient;
	private final ChatboxPanelManager chatbox;
	private final ColorPickerManager colorPicker;
	private final Map<WorldPoint, Mark> marks = new ConcurrentHashMap<>();
	private volatile boolean dirty = true;
	@Getter @Setter private volatile boolean shown = true;
	private List<Object[]> points = new ArrayList<>();

	TsgHubPartyTiles(Client client, PartyService partyService, WSClient wsClient, ChatboxPanelManager chatbox, ColorPickerManager colorPicker)
	{
		this.client = client;
		this.partyService = partyService;
		this.wsClient = wsClient;
		this.chatbox = chatbox;
		this.colorPicker = colorPicker;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_SCENE);
		setPriority(PRIORITY_LOW);
	}

	void start()
	{
		wsClient.registerMessage(TsgPartyTiles.class);
	}

	void stop()
	{
		wsClient.unregisterMessage(TsgPartyTiles.class);
		clear();
	}

	@Subscribe
	public void onMenuEntryAdded(MenuEntryAdded event)
	{
		if (!shown || !partyService.isInParty() || !client.isKeyPressed(KeyCode.KC_SHIFT) || !event.getOption().equals("Walk here")) return;
		Tile tile = client.getTopLevelWorldView().getSelectedSceneTile();
		if (tile == null) return;
		WorldPoint point = WorldPoint.fromLocalInstance(client, tile.getLocalLocation());
		Mark mark = marks.get(point);
		if (mark == null)
		{
			if (marks.size() < MAX_TILES) entry("Mark", () -> share(false, new Mark(point.getX(), point.getY(), point.getPlane(), "", "")));
			return;
		}
		entry("Clear all", () -> {
			TsgPartyTiles update = new TsgPartyTiles();
			update.setClear(true);
			send(update);
		});
		entry("Color", () -> pickColor(mark));
		entry("Label", () -> chatbox.openTextInput("Party tile label").value(mark.l).onDone((Consumer<String>) text -> {
			String label = text.trim();
			share(false, new Mark(mark.x, mark.y, mark.z, mark.c, label.substring(0, Math.min(label.length(), MAX_LABEL))));
		}).build());
		entry("Unmark", () -> share(true, mark));
	}

	private void entry(String option, Runnable action)
	{
		client.getMenu().createMenuEntry(-1).setOption(option).setTarget(TARGET).setType(MenuAction.RUNELITE).onClick(e -> action.run());
	}

	private void pickColor(Mark mark)
	{
		Color current = mark.c.isEmpty() ? null : ColorUtil.fromHex(mark.c);
		SwingUtilities.invokeLater(() -> {
			RuneliteColorPicker picker = colorPicker.create(client, current == null ? TsgHubTilePacks.DEFAULT_COLOR : current, "Party tile color", true);
			picker.setOnClose(color -> share(false, new Mark(mark.x, mark.y, mark.z, ColorUtil.colorToHexCode(color), mark.l)));
			picker.setVisible(true);
		});
	}

	private void share(boolean remove, Mark mark)
	{
		TsgPartyTiles update = new TsgPartyTiles();
		update.setRemove(remove);
		update.getT().add(mark);
		send(update);
	}

	private void send(TsgPartyTiles update)
	{
		if (!partyService.isInParty()) return;
		apply(update);
		partyService.send(update);
	}

	@Subscribe
	public void onTsgPartyTiles(TsgPartyTiles update)
	{
		PartyMember local = partyService.getLocalMember();
		if (local != null && local.getMemberId() == update.getMemberId()) return;
		if (update.getT() != null && update.getT().size() <= MAX_TILES) apply(update);
	}

	private void apply(TsgPartyTiles update)
	{
		if (update.isClear()) marks.clear();
		for (Mark mark : update.getT())
		{
			if (mark == null) continue;
			WorldPoint point = mark.point();
			if (update.isRemove()) marks.remove(point);
			else if (marks.size() < MAX_TILES || marks.containsKey(point))
			{
				String label = mark.l == null ? "" : mark.l;
				marks.put(point, new Mark(mark.x, mark.y, mark.z, mark.c == null ? "" : mark.c, label.substring(0, Math.min(label.length(), MAX_LABEL))));
			}
		}
		dirty = true;
	}

	@Subscribe
	public void onUserJoin(UserJoin event)
	{
		PartyMember local = partyService.getLocalMember();
		if (marks.isEmpty() || local == null || local.getMemberId() == event.getMemberId()) return;
		TsgPartyTiles update = new TsgPartyTiles();
		update.getT().addAll(marks.values());
		partyService.send(update);
	}

	@Subscribe
	public void onPartyChanged(PartyChanged event)
	{
		shown = true;
		clear();
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() == GameState.LOGGED_IN) dirty = true;
	}

	private void clear()
	{
		marks.clear();
		dirty = true;
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		WorldView view = client.getTopLevelWorldView();
		if (view == null || !shown || marks.isEmpty()) return null;
		if (dirty)
		{
			dirty = false;
			List<Object[]> next = new ArrayList<>();
			for (Mark mark : marks.values()) TsgHubTilePacks.addTile(next, view, mark.point(), mark.c, mark.l);
			points = next;
		}
		TsgHubTilePacks.draw(client, graphics, view, points);
		return null;
	}
}
