package com.tsghub;

import com.google.gson.*;
import java.time.*;
import java.util.*;
import java.util.function.*;
import net.runelite.client.*;
import static com.tsghub.TsgHubJson.*;

final class TsgHubLfg
{
	static final List<String> ACTIVITIES = Arrays.asList("Chambers of Xeric", "Chambers of Xeric: CM", "Theatre of Blood", "Theatre of Blood: HM",
		"Tombs of Amascut", "Tombs of Amascut: Expert", "Nex", "The Nightmare", "Corporeal Beast", "Royal Titans", "Yama", "The Hueycoatl",
		"God Wars Dungeon", "Wilderness bosses", "Barbarian Assault", "Tempoross", "Wintertodt", "Guardians of the Rift", "Zalcano",
		"Volcanic Mine", "Clue scrolls", "Slayer", "Skilling", "Minigames");
	private static final Duration REMIND = Duration.ofMinutes(15);

	private final TsgHubPlugin plugin;
	private final Supplier<TsgHubApi> api;
	private final Notifier notifier;
	private final Map<String, Set<String>> hostedRosters = new HashMap<>();
	private final Set<String> reminded = new HashSet<>();
	private volatile JsonArray listings;

	TsgHubLfg(TsgHubPlugin plugin, Supplier<TsgHubApi> api, Notifier notifier)
	{
		this.plugin = plugin;
		this.api = api;
		this.notifier = notifier;
	}

	JsonArray listings()
	{
		return listings;
	}

	private String query()
	{
		return "?clanName=" + TsgHubApi.encode(plugin.clan().name()) + "&accountHash=" + plugin.clan().accountHash();
	}

	void load()
	{
		if (!plugin.canUseHub()) return;
		api.get().call("GET", "/v1/lfg" + query(), null, null, r -> apply(array(r, "listings")), e -> plugin.memberError("Couldn't load the group finder. ", e));
	}

	synchronized void apply(JsonArray next)
	{
		boolean first = listings == null;
		listings = next;
		Set<String> hosted = new HashSet<>();
		for (JsonObject l : objects(next))
		{
			if (!bool(l, "hosting")) continue;
			String id = str(l, "id");
			hosted.add(id);
			Set<String> names = new HashSet<>();
			for (JsonObject e : objects(array(l, "roster"))) names.add(str(e, "name"));
			Set<String> before = hostedRosters.put(id, names);
			if (first || before == null) continue;
			for (JsonObject e : objects(array(l, "roster")))
				if (!before.contains(str(e, "name"))) plugin.chat().message("", str(e, "name") + joinText(str(e, "status")) + " your " + str(l, "activity") + " (" + integer(l, "in", 0) + "/" + integer(l, "size", 0) + ").");
		}
		hostedRosters.keySet().retainAll(hosted);
		tick();
		plugin.ui(s -> s.lfgView.refresh());
	}

	private static String joinText(String status)
	{
		return "maybe".equals(status) ? " is a maybe for" : "wait".equals(status) ? " is waitlisted for" : " joined";
	}

	synchronized void tick()
	{
		JsonArray current = listings;
		if (current == null) return;
		Instant now = TsgHubFormat.clock.instant();
		for (JsonObject l : objects(current))
		{
			Instant start = Instant.ofEpochMilli(longValue(l, "start", 0));
			if (!"in".equals(str(l, "you")) || now.isBefore(start.minus(REMIND)) || now.isAfter(start) || !reminded.add(str(l, "id"))) continue;
			String text = str(l, "activity") + " starts in " + TsgHubFormat.span(Duration.between(now, start)) + ".";
			plugin.chat().message("", text);
			notifier.notify(text);
		}
	}

	void create(JsonObject body, Consumer<String> done)
	{
		JsonObject identity = plugin.clan().identity(plugin.clan().playerName());
		for (String key : identity.keySet()) body.add(key, identity.get(key));
		body.addProperty("zone", ZoneId.systemDefault().getId());
		api.get().call("POST", "/v1/lfg", null, body, r -> {
			done.accept(null);
			load();
		}, e -> done.accept(TsgHubFormat.friendlyError(e)));
	}

	void rsvp(String id, String status, Consumer<String> failed)
	{
		JsonObject body = obj("clanName", plugin.clan().name(), "accountHash", plugin.clan().accountHash(), "status", status);
		api.get().call("POST", "/v1/lfg/" + id + "/rsvp", null, body, r -> load(), e -> failed.accept(TsgHubFormat.friendlyError(e)));
	}

	void cancel(String id, Consumer<String> failed)
	{
		api.get().call("DELETE", "/v1/lfg/" + id + query(), plugin.isAdmin() ? plugin.keys().adminKey() : null, null, r -> load(), e -> failed.accept(TsgHubFormat.friendlyError(e)));
	}
}
