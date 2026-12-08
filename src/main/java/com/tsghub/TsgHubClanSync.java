package com.tsghub;

import com.google.gson.*;
import java.util.function.*;
import lombok.*;
import net.runelite.api.*;
import net.runelite.api.clan.*;
import net.runelite.api.events.*;
import net.runelite.client.eventbus.*;
import net.runelite.client.util.*;
import static com.tsghub.TsgHubJson.*;

@RequiredArgsConstructor
final class TsgHubClanSync
{
	private static final int ADMINISTRATOR = 100;
	private static final int CHECK_TICKS = 16;
	private static final long SEND_GAP_MILLIS = 60_000;

	private final TsgHubPlugin plugin;
	private final Client client;
	private final Supplier<String> key;
	private volatile String sent = "";
	private volatile long nextAt;
	private volatile boolean stopped;
	private int ticks;

	@Subscribe
	public void onClanChannelChanged(ClanChannelChanged event)
	{
		check();
	}

	@Subscribe
	public void onScriptPostFired(ScriptPostFired event)
	{
		if (event.getScriptId() == ScriptID.CLAN_SIDEPANEL_DRAW) check();
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		if (++ticks % CHECK_TICKS == 0) check();
	}

	void reset()
	{
		sent = "";
		nextAt = 0;
		stopped = false;
	}

	private void check()
	{
		String token = key.get();
		if (stopped || token.isEmpty() || System.currentTimeMillis() < nextAt || !plugin.sharingInClan() || plugin.clan().rank() < ADMINISTRATOR) return;
		JsonObject body = snapshot(client.getClanSettings(), plugin.clan().playerName());
		if (body == null || body.toString().equals(sent)) return;
		sent = body.toString();
		nextAt = System.currentTimeMillis() + SEND_GAP_MILLIS;
		plugin.api().call("POST", "/v1/clan/ranks", token, body, r -> { }, e -> {
			int status = TsgHubApi.status(e);
			if (status >= 400 && status < 500 && status != 429) stopped = true;
			else sent = "";
		});
	}

	static JsonObject snapshot(ClanSettings settings, String player)
	{
		ClanMember self = settings == null || settings.getName() == null || player.isEmpty() ? null : settings.findMember(player);
		if (self == null || self.getRank() == null) return null;
		JsonArray members = new JsonArray();
		for (ClanMember member : settings.getMembers())
		{
			if (member == null || member.getName() == null) continue;
			ClanRank rank = member.getRank();
			JsonObject row = obj("name", Text.toJagexName(member.getName()), "rank", rank == null ? -1 : rank.getRank());
			ClanTitle title = rank == null ? null : settings.titleForRank(rank);
			if (title != null) row.addProperty("titleId", title.getId());
			if (title != null && title.getName() != null) row.addProperty("title", title.getName());
			if (member.getJoinDate() != null) row.addProperty("joined", member.getJoinDate().toString());
			members.add(row);
		}
		return obj("clanName", settings.getName().trim(), "displayName", Text.toJagexName(player), "clanRank", self.getRank().getRank(), "snapshot", true, "members", members);
	}
}
