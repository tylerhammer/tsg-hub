package com.tsghub;

import com.google.gson.*;
import java.awt.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.*;
import java.util.function.*;
import net.runelite.api.*;
import net.runelite.api.Point;
import net.runelite.api.coords.*;
import net.runelite.api.events.*;
import net.runelite.client.eventbus.*;
import net.runelite.client.ui.overlay.*;
import net.runelite.client.util.*;
import static com.tsghub.TsgHubJson.*;

final class TsgHubTilePacks extends Overlay
{
	static final int MAX_TILES = 500;
	private static final String ENABLED = "tilePacks";
	static final Color DEFAULT_COLOR = new Color(255, 214, 0);

	private final TsgHubPlugin plugin;
	private final Client client;
	private final Supplier<TsgHubApi> api;
	private final Gson gson;
	private final Map<String, JsonObject> details = new ConcurrentHashMap<>();
	private volatile JsonArray packs;
	private volatile Set<String> enabled = new HashSet<>();
	private volatile boolean dirty = true;
	private List<Object[]> points = new ArrayList<>();

	TsgHubTilePacks(TsgHubPlugin plugin, Client client, Supplier<TsgHubApi> api, Gson gson)
	{
		this.gson = gson;
		this.plugin = plugin;
		this.client = client;
		this.api = api;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_SCENE);
		setPriority(PRIORITY_LOW);
	}

	JsonArray packs() { return packs; }
	boolean enabled(String id) { return enabled.contains(id); }

	private String query()
	{
		return "?clanName=" + TsgHubApi.encode(plugin.clan().name()) + "&accountHash=" + plugin.clan().accountHash();
	}

	void load()
	{
		if (!plugin.canUseHub()) return;
		enabled = new HashSet<>(Arrays.asList(plugin.session().get(ENABLED).split(",")));
		enabled.remove("");
		api.get().call("GET", "/v1/tilepacks" + query(), null, null, response -> {
			packs = array(response, "packs");
			Set<String> live = new HashSet<>();
			for (JsonObject pack : objects(packs))
			{
				String id = str(pack, "id");
				live.add(id);
				JsonObject known = details.get(id);
				if (enabled.contains(id) && (known == null || !str(known, "updatedAt").equals(str(pack, "updatedAt")))) fetch(id);
			}
			details.keySet().retainAll(live);
			dirty = true;
			plugin.ui(s -> s.tilePacksView.render());
		}, e -> plugin.memberError("Couldn't load tile packs. ", e));
	}

	private void fetch(String id)
	{
		api.get().call("GET", "/v1/tilepacks/" + id + query(), null, null, response -> {
			details.put(id, object(response, "pack"));
			dirty = true;
		}, e -> plugin.memberError("Couldn't load a tile pack. ", e));
	}

	void toggle(String id, boolean on)
	{
		Set<String> next = new HashSet<>(enabled);
		if (on) next.add(id);
		else next.remove(id);
		enabled = next;
		plugin.session().set(ENABLED, String.join(",", next));
		if (on && !details.containsKey(id)) fetch(id);
		dirty = true;
	}

	void create(String name, String note, String link, JsonArray tiles, Consumer<String> done)
	{
		JsonObject body = plugin.clan().identity(plugin.clan().playerName());
		body.addProperty("name", name);
		body.addProperty("note", note);
		body.addProperty("link", link);
		body.add("tiles", tiles);
		api.get().call("POST", "/v1/tilepacks", null, body, response -> {
			toggle(str(object(response, "pack"), "id"), true);
			done.accept(null);
			load();
		}, e -> done.accept(TsgHubFormat.friendlyError(e)));
	}

	void delete(String id)
	{
		api.get().call("DELETE", "/v1/tilepacks/" + id + query(), plugin.isAdmin() ? plugin.keys().adminKey() : null, null, response -> {
			toggle(id, false);
			load();
		}, e -> plugin.memberError("Couldn't delete the tile pack. ", e));
	}

	JsonArray parseTiles(String text)
	{
		try
		{
			JsonArray tiles = gson.fromJson(text.trim(), JsonArray.class);
			if (tiles == null || tiles.size() == 0 || tiles.size() > MAX_TILES) return null;
			for (JsonElement tile : tiles)
			{
				JsonObject t = tile.getAsJsonObject();
				for (String key : new String[]{"regionId", "regionX", "regionY", "z"}) t.get(key).getAsInt();
			}
			return tiles;
		}
		catch (RuntimeException e)
		{
			return null;
		}
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() == GameState.LOGGED_IN) dirty = true;
	}

	private void rebuild(WorldView view)
	{
		List<Object[]> next = new ArrayList<>();
		Set<Integer> regions = new HashSet<>();
		for (int region : view.getMapRegions()) regions.add(region);
		for (String id : enabled)
		{
			for (JsonObject tile : objects(array(details.get(id), "tiles")))
			{
				int region = integer(tile, "regionId", -1);
				if (!regions.contains(region)) continue;
				WorldPoint point = WorldPoint.fromRegion(region, integer(tile, "regionX", 0), integer(tile, "regionY", 0), integer(tile, "z", 0));
				addTile(next, view, point, str(tile, "color"), str(tile, "label"));
			}
		}
		points = next;
	}

	static void addTile(List<Object[]> out, WorldView view, WorldPoint point, String hex, String label)
	{
		Color color = hex == null || hex.isEmpty() ? null : ColorUtil.fromHex(hex);
		for (WorldPoint local : WorldPoint.toLocalInstance(view, point)) out.add(new Object[]{local, color == null ? DEFAULT_COLOR : color, label == null ? "" : label});
	}

	static void draw(Client client, Graphics2D graphics, WorldView view, List<Object[]> points)
	{
		for (Object[] point : points)
		{
			WorldPoint world = (WorldPoint) point[0];
			if (world.getPlane() != view.getPlane()) continue;
			LocalPoint local = LocalPoint.fromWorld(view, world);
			Polygon poly = local == null ? null : Perspective.getCanvasTilePoly(client, local);
			if (poly == null) continue;
			Color color = (Color) point[1];
			OverlayUtil.renderPolygon(graphics, poly, color);
			String label = (String) point[2];
			Point text = label.isEmpty() ? null : Perspective.getCanvasTextLocation(client, graphics, local, label, 0);
			if (text != null) OverlayUtil.renderTextLocation(graphics, text, label, color);
		}
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		WorldView view = client.getTopLevelWorldView();
		if (view == null || enabled.isEmpty()) return null;
		if (dirty)
		{
			dirty = false;
			rebuild(view);
		}
		draw(client, graphics, view, points);
		return null;
	}
}
