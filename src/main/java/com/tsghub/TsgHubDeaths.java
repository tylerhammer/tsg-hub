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
	public void onHitsplatApplied(HitsplatApplied event)
	{
		Player self = client.getLocalPlayer();
		if (self == null || event.getActor() != self || !struck(event.getHitsplat())) return;
		Actor source = source(self);
		if (source == null) return;
		attacker = source;
		attackerTick = client.getTickCount();
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() != GameState.LOGGED_IN) attacker = null;
	}

	@Subscribe
	public void onActorDeath(ActorDeath event)
	{
		Player self = client.getLocalPlayer();
		if (self == null || event.getActor() != self || !plugin.broadcastingDeaths()) return;
		long hash = client.getAccountHash();
		String name = plugin.clan().playerName();
		if (hash == -1 || name.isEmpty()) return;
		Actor killer = killer(self);
		JsonObject body = obj("clanName", plugin.clan().name(), "accountHash", Long.toString(hash), "reporter", name);
		if (killer != null && killer.getName() != null)
		{
			body.addProperty("killer", Text.removeTags(killer.getName()).replace('\u00a0', ' ').trim());
			body.addProperty("killerPlayer", killer instanceof Player);
		}
		LocalPoint local = self.getLocalLocation();
		AreaNames.Area area = local == null ? null : AreaNames.at(WorldPoint.fromLocalInstance(client, local));
		if (plugin.locationSharingEnabled())
		{
			body.addProperty("world", client.getWorld());
			if (area != null) body.addProperty("area", area.name);
		}
		else if (area != null && area.type == AreaNames.Type.MINIGAMES) body.addProperty("minigame", true);
		if (plugin.screenshotsEnabled()) plugin.drops().capture(body);
		plugin.tracker().report("death", "POST", "/v1/deaths", null, body);
		attacker = null;
	}

	private static boolean struck(Hitsplat hitsplat)
	{
		switch (hitsplat.getHitsplatType())
		{
			case HitsplatID.POISON:
			case HitsplatID.VENOM:
			case HitsplatID.DISEASE:
			case HitsplatID.HEAL:
				return false;
			default:
				return hitsplat.getAmount() > 0;
		}
	}

	private Actor source(Player self)
	{
		Actor target = self.getInteracting();
		if (attacking(target, self)) return target;
		WorldView view = self.getWorldView();
		if (view == null) return null;
		for (NPC npc : view.npcs()) if (attacking(npc, self)) return npc;
		for (Player player : view.players()) if (player != self && attacking(player, self)) return player;
		return null;
	}

	private boolean attacking(Actor actor, Player self)
	{
		return actor != null && actor != client.getFollower() && actor.getInteracting() == self;
	}

	private Actor killer(Player self)
	{
		Actor now = source(self);
		if (now != null) return now;
		int age = client.getTickCount() - attackerTick;
		return attacker != null && age >= 0 && age <= ATTACKER_TICKS ? attacker : null;
	}
}
