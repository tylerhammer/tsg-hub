package com.tsghub;

import com.google.gson.*;
import java.awt.image.*;
import java.util.*;
import java.util.concurrent.*;
import lombok.*;
import net.runelite.api.*;
import net.runelite.api.events.*;
import net.runelite.api.gameval.*;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.eventbus.*;
import net.runelite.client.game.*;
import static com.tsghub.TsgHubJson.*;

@RequiredArgsConstructor
final class TsgHubLootKeys
{
	private static final int[] KEYS = {ItemID.WILDY_LOOT_KEY0, ItemID.WILDY_LOOT_KEY1, ItemID.WILDY_LOOT_KEY2, ItemID.WILDY_LOOT_KEY3, ItemID.WILDY_LOOT_KEY4};
	private static final int[] TABS = {InventoryID.DEADMAN_LOOT_INV0, InventoryID.DEADMAN_LOOT_INV1, InventoryID.DEADMAN_LOOT_INV2, InventoryID.DEADMAN_LOOT_INV3, InventoryID.DEADMAN_LOOT_INV4};
	private static final long KEEP_MS = 60_000;

	private final TsgHubPlugin plugin;
	private final Client client;
	private final ItemManager itemManager;
	private final Map<Integer, String> tokens = new ConcurrentHashMap<>();
	private final Map<Integer, BufferedImage> shots = new ConcurrentHashMap<>();
	private final Set<Integer> captured = new HashSet<>();
	private Set<Integer> held;
	private boolean reported;
	private long openedAt;

	@Subscribe
	public void onItemContainerChanged(ItemContainerChanged event)
	{
		if (event.getContainerId() != InventoryID.INV) return;
		Set<Integer> now = new HashSet<>();
		for (int slot = 0; slot < KEYS.length; slot++) if (event.getItemContainer().contains(KEYS[slot])) now.add(slot);
		if (held != null && plugin.sharingInClan())
		{
			for (int slot : now) if (!held.contains(slot)) plugin.drops().onLootKey(slot);
		}
		held = now;
	}

	@Subscribe
	public void onWidgetLoaded(WidgetLoaded event)
	{
		if (event.getGroupId() != InterfaceID.WILDY_LOOT_CHEST) return;
		reported = false;
		captured.clear();
		tokens.clear();
		shots.clear();
		openedAt = System.currentTimeMillis();
	}

	@Subscribe
	public void onGameTick(GameTick tick)
	{
		Widget items = client.getWidget(InterfaceID.WildyLootChest.ITEMS);
		if (items == null || items.isHidden() || !plugin.sharingInClan()) return;
		if (!reported) reported = report();
		int slot = shownTab(items);
		if (slot < 0 || !captured.add(slot) || !plugin.screenshotsEnabled() || System.currentTimeMillis() - openedAt > KEEP_MS) return;
		plugin.drops().grab(image -> {
			shots.put(slot, image);
			send(slot);
		});
	}

	void onScreenshotToken(int slot, String token)
	{
		tokens.put(slot, token);
		send(slot);
	}

	private synchronized void send(int slot)
	{
		if (!shots.containsKey(slot) || !tokens.containsKey(slot)) return;
		plugin.drops().upload(shots.remove(slot), tokens.remove(slot));
	}

	private boolean report()
	{
		long hash = client.getAccountHash();
		String self = plugin.clan().playerName();
		if (hash == -1 || self.isEmpty()) return false;
		JsonArray keys = new JsonArray();
		for (int slot = 0; slot < TABS.length; slot++)
		{
			JsonArray items = new JsonArray();
			for (Map.Entry<Integer, Integer> item : contents(slot).entrySet())
			{
				items.add(obj("itemId", item.getKey(), "name", itemManager.getItemComposition(item.getKey()).getName(), "quantity", item.getValue()));
			}
			if (items.size() > 0) keys.add(obj("slot", slot, "items", items));
		}
		if (keys.size() == 0) return false;
		plugin.tracker().report("lootkeys", "POST", "/v1/pvp/keys", null, obj("clanName", plugin.clan().name(), "accountHash", Long.toString(hash),
			"reporter", self, "screenshot", plugin.screenshotsEnabled(), "keys", keys));
		return true;
	}

	private Map<Integer, Integer> contents(int slot)
	{
		Map<Integer, Integer> items = new HashMap<>();
		ItemContainer container = client.getItemContainer(TABS[slot]);
		if (container == null) return items;
		for (Item item : container.getItems())
		{
			if (item.getId() > 0 && item.getQuantity() > 0) items.merge(item.getId(), item.getQuantity(), Integer::sum);
		}
		return items;
	}

	private int shownTab(Widget widget)
	{
		Map<Integer, Integer> shown = new HashMap<>();
		Widget[] children = widget.getDynamicChildren();
		if (children != null)
		{
			for (Widget child : children)
			{
				if (child != null && !child.isHidden() && child.getItemId() > 0 && child.getItemQuantity() > 0) shown.merge(child.getItemId(), child.getItemQuantity(), Integer::sum);
			}
		}
		if (shown.isEmpty()) return -1;
		int match = -1;
		for (int slot = 0; slot < TABS.length; slot++)
		{
			if (!shown.equals(contents(slot))) continue;
			if (match >= 0) return -1;
			match = slot;
		}
		return match;
	}
}
