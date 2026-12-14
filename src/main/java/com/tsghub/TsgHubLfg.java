package com.tsghub;

import com.google.gson.*;
import java.time.*;
import java.util.*;
import java.util.function.*;
import net.runelite.client.*;
import static com.tsghub.TsgHubJson.*;

final class TsgHubLfg
{
	static final List<String> ACTIVITIES = Arrays.asList("Undecided", "Chambers of Xeric", "Chambers of Xeric: CM", "Theatre of Blood", "Theatre of Blood: HM",
		"Tombs of Amascut", "Tombs of Amascut: Expert", "The Fractured Archive", "Nex", "The Nightmare", "Corporeal Beast", "Royal Titans", "Yama", "The Hueycoatl",
		"God Wars Dungeon", "Wilderness bosses", "Barbarian Assault", "Tempoross", "Wintertodt", "Guardians of the Rift", "Zalcano",
		"Clue scrolls", "Slayer", "Skilling", "Minigames");
	private static final Duration REMIND = Duration.ofMinutes(15);

	private final TsgHubPlugin plugin;
	private final Supplier<TsgHubApi> api;
	private final Notifier notifier;
	private final Map<String, Set<String>> rosters = new HashMap<>();
	private final Map<String, String> parties = new HashMap<>();
	private final Set<String> reminded = new HashSet<>();
	// Listings whose party we already started or joined for you, and those we warned you about instead.
	private final Set<String> partied = new HashSet<>();
	private final Set<String> partyWarned = new HashSet<>();
	private volatile JsonArray listings;
	private volatile JsonArray free = new JsonArray();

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

	JsonArray free()
	{
		return free;
	}

	private String query()
	{
		return "?clanName=" + TsgHubApi.encode(plugin.clan().name()) + "&accountHash=" + plugin.clan().accountHash();
	}

	void load()
	{
		if (!plugin.canUseHub()) return;
		api.get().call("GET", "/v1/lfg" + query(), null, null, this::apply, e -> plugin.memberError("Couldn't load the group finder. ", e));
	}

	synchronized void apply(JsonObject data)
	{
		boolean first = listings == null;
		JsonArray next = array(data, "listings");
		free = array(data, "free");
		listings = next;
		Set<String> ids = new HashSet<>();
		for (JsonObject l : objects(next))
		{
			String id = str(l, "id");
			ids.add(id);
			Set<String> names = new HashSet<>();
			for (JsonObject e : objects(array(l, "roster"))) names.add(str(e, "name"));
			Set<String> before = rosters.put(id, names);
			String party = str(l, "party"), oldParty = parties.put(id, party);
			if (first) continue;
			String count = " (" + integer(l, "in", 0) + "/" + integer(l, "size", 0) + ")";
			if (before == null && !bool(l, "hosting")) say("New listing: " + str(l, "name") + " at " + when(l) + count + ".");
			if (before != null && bool(l, "hosting"))
				for (JsonObject e : objects(array(l, "roster")))
					if (!before.contains(str(e, "name"))) say(str(e, "name") + joinText(str(e, "status")) + " your " + str(l, "name") + count + (integer(l, "in", 0) >= integer(l, "size", 0) ? ". Full." : "."));
			if (!party.isEmpty() && !party.equals(oldParty) && !bool(l, "hosting")) say(str(l, "host") + " started the group. Party: " + party);
		}
		rosters.keySet().retainAll(ids);
		parties.keySet().retainAll(ids);
		partied.retainAll(ids);
		partyWarned.retainAll(ids);
		tick();
		plugin.ui(s -> s.lfgView.refresh());
	}

	private void say(String text)
	{
		plugin.chat().message("", text);
	}

	static String when(JsonObject l)
	{
		return TsgHubFormat.clock(Instant.ofEpochMilli(longValue(l, "start", 0)).atZone(ZoneId.systemDefault()), true);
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
			autoParty(l, now, start);
			if (!"in".equals(str(l, "you")) || now.isBefore(start.minus(REMIND)) || now.isAfter(start) || !reminded.add(str(l, "id"))) continue;
			String soon = str(l, "name") + " starts in " + TsgHubFormat.span(Duration.between(now, start));
			say(soon + ".");
			notifier.notify(soon + " (" + integer(l, "in", 0) + "/" + integer(l, "size", 0) + ")");
		}
	}

	// At start time the host's client makes the party, and roster members who are in join it once it exists.
	// Nobody gets pulled out of a party they're already in: they get one chat warning and the buttons still work.
	private void autoParty(JsonObject l, Instant now, Instant start)
	{
		String id = str(l, "id"), party = str(l, "party");
		boolean hosting = bool(l, "hosting");
		boolean due = hosting ? party.isEmpty() && !now.isBefore(start) : !party.isEmpty() && "in".equals(str(l, "you"));
		if (!due || partied.contains(id) || !plugin.canUseHub()) return;
		String current = plugin.groups().partyPassphrase();
		if (current != null)
		{
			if (!current.equals(party) && partyWarned.add(id))
				say("You're already in a party, so " + (hosting ? "your " + str(l, "name") + " party wasn't started. Use Start group" : "you weren't moved into the " + str(l, "name") + " party. Use Join party") + " in the group finder.");
			if (current.equals(party)) partied.add(id);
			return;
		}
		partied.add(id);
		if (hosting) start(l, e -> say("Couldn't start your " + str(l, "name") + " party. " + e));
		else plugin.groups().join(str(l, "groupId"));
	}

	private JsonObject signed(JsonObject body)
	{
		JsonObject identity = plugin.clan().identity(plugin.clan().playerName());
		for (String key : identity.keySet()) body.add(key, identity.get(key));
		body.addProperty("zone", ZoneId.systemDefault().getId());
		return body;
	}

	private void send(String method, String path, JsonObject body, Consumer<String> done)
	{
		api.get().call(method, path, null, signed(body), r -> {
			done.accept(null);
			load();
		}, e -> done.accept(TsgHubFormat.friendlyError(e)));
	}

	void create(JsonObject body, Consumer<String> done)
	{
		send("POST", "/v1/lfg", body, done);
	}

	void edit(String id, JsonObject body, Consumer<String> done)
	{
		send("PATCH", "/v1/lfg/" + id, body, done);
	}

	void setFree(JsonObject body, Consumer<String> done)
	{
		send("POST", "/v1/lfg/free", body, done);
	}

	void clearFree(Consumer<String> done)
	{
		api.get().call("DELETE", "/v1/lfg/free" + query(), null, null, r -> {
			done.accept(null);
			load();
		}, e -> done.accept(TsgHubFormat.friendlyError(e)));
	}

	void rsvp(String id, String status, Consumer<String> failed)
	{
		send("POST", "/v1/lfg/" + id + "/rsvp", obj("status", status), e -> { if (e != null) failed.accept(e); });
	}

	void start(JsonObject l, Consumer<String> failed)
	{
		synchronized (this) { partied.add(str(l, "id")); }
		plugin.groups().create(str(l, "name"), (group, passphrase) ->
			send("POST", "/v1/lfg/" + str(l, "id") + "/start", obj("groupId", group, "passphrase", passphrase), e -> { if (e != null) failed.accept(e); }));
	}

	void cancel(String id, Consumer<String> failed)
	{
		api.get().call("DELETE", "/v1/lfg/" + id + query(), plugin.isAdmin() ? plugin.keys().adminKey() : null, null, r -> load(), e -> failed.accept(TsgHubFormat.friendlyError(e)));
	}
}
