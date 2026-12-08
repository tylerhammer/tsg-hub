package com.tsghub;

import com.google.gson.JsonObject;
import java.lang.reflect.Proxy;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import net.runelite.api.clan.ClanMember;
import net.runelite.api.clan.ClanRank;
import net.runelite.api.clan.ClanSettings;
import net.runelite.api.clan.ClanTitle;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import org.junit.Test;

public class ClanSyncTest
{
	private static ClanMember member(String name, int rank, LocalDate joined)
	{
		return (ClanMember) Proxy.newProxyInstance(ClanMember.class.getClassLoader(), new Class<?>[]{ClanMember.class}, (p, m, a) -> {
			switch (m.getName())
			{
				case "getName": return name;
				case "getRank": return new ClanRank(rank);
				case "getJoinDate": return joined;
				default: return null;
			}
		});
	}

	private static ClanSettings settings(List<ClanMember> members)
	{
		return (ClanSettings) Proxy.newProxyInstance(ClanSettings.class.getClassLoader(), new Class<?>[]{ClanSettings.class}, (p, m, a) -> {
			switch (m.getName())
			{
				case "getName": return "TSGaming ";
				case "getMembers": return members;
				case "findMember": return members.stream().filter(x -> x.getName().equals(a[0])).findFirst().orElse(null);
				case "titleForRank": return ((ClanRank) a[0]).getRank() == 100 ? new ClanTitle(12, "Admin") : null;
				default: return null;
			}
		});
	}

	@Test
	public void snapshotListsEveryMember()
	{
		ClanSettings clan = settings(Arrays.asList(member("Officer", 100, LocalDate.of(2025, 1, 2)), member("Some One", 10, null)));
		JsonObject body = TsgHubClanSync.snapshot(clan, "Officer");
		assertEquals("TSGaming", body.get("clanName").getAsString());
		assertEquals(100, body.get("clanRank").getAsInt());
		assertEquals(true, body.get("snapshot").getAsBoolean());
		JsonObject officer = body.getAsJsonArray("members").get(0).getAsJsonObject();
		assertEquals("2025-01-02", officer.get("joined").getAsString());
		assertEquals(12, officer.get("titleId").getAsInt());
		assertEquals("Admin", officer.get("title").getAsString());
		JsonObject other = body.getAsJsonArray("members").get(1).getAsJsonObject();
		assertEquals("Some One", other.get("name").getAsString());
		assertFalse(other.has("joined") || other.has("title"));
	}

	@Test
	public void noSnapshotWhenNotInClan()
	{
		assertNull(TsgHubClanSync.snapshot(null, "Officer"));
		assertNull(TsgHubClanSync.snapshot(settings(Arrays.asList(member("Other", 100, null))), "Officer"));
	}
}
