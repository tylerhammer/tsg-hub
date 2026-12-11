package com.tsghub;

import com.google.gson.*;
import lombok.*;
import net.runelite.api.*;
import net.runelite.api.coords.*;
import net.runelite.api.events.*;
import net.runelite.client.eventbus.*;
import net.runelite.client.util.*;
import static com.tsghub.TsgHubJson.*;

@RequiredArgsConstructor
final class TsgHubDeaths
{
	private static final int ATTACKER_TICKS = 50;

	private final TsgHubPlugin plugin;
	private final Client client;
	private Actor attacker;
	private int attackerTick;

	@Subscribe
	public void onInteractingChanged(InteractingChanged event)
	{
		Player self = client.getLocalPlayer();
		if (self == null) return;
		Actor other = event.getSource() == self ? event.getTarget() : event.getTarget() == self ? event.getSource() : null;
		if (other == null || other == self) return;
		attacker = other;
		attackerTick = client.getTickCount();
	}

	@Subscribe
	public void onActorDeath(ActorDeath event)
	{
		Player self = client.getLocalPlayer();
		if (self == null || event.getActor() != self || !plugin.deathSharingEnabled()) return;
		long hash = client.getAccountHash();
		String name = plugin.clan().playerName();
		if (hash == -1 || name.isEmpty()) return;
		Actor killer = killer(self);
		JsonObject body = obj("clanName", plugin.clan().name(), "accountHash", Long.toString(hash), "reporter", name, "world", client.getWorld());
		if (killer != null && killer.getName() != null)
		{
			body.addProperty("killer", Text.removeTags(killer.getName()).replace(' ', ' ').trim());
			body.addProperty("killerPlayer", killer instanceof Player);
		}
		LocalPoint local = self.getLocalLocation();
		AreaNames.Area area = local == null ? null : AreaNames.at(WorldPoint.fromLocalInstance(client, local));
		if (area != null) body.addProperty("area", area.name);
		if (plugin.screenshotsEnabled()) plugin.drops().capture(body);
		plugin.tracker().report("death", "POST", "/v1/deaths", null, body);
		attacker = null;
	}

	private Actor killer(Player self)
	{
		Actor target = self.getInteracting();
		if (target != null && target.getInteracting() == self) return target;
		WorldView view = self.getWorldView();
		if (view != null)
		{
			for (NPC npc : view.npcs()) if (npc.getInteracting() == self) return npc;
			for (Player player : view.players()) if (player != self && player.getInteracting() == self) return player;
		}
		if (target != null) return target;
		return attacker != null && client.getTickCount() - attackerTick <= ATTACKER_TICKS ? attacker : null;
	}
}
