package com.tsghub;

import com.google.gson.*;
import com.tsghub.TsgHubSidebarPanel.*;
import java.awt.*;
import java.awt.image.*;
import java.time.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.*;
import java.util.function.*;
import javax.swing.*;
import lombok.*;
import net.runelite.client.hiscore.*;
import net.runelite.client.util.*;
import static com.tsghub.PlayerNames.*;
import static com.tsghub.TsgHubHtml.*;
import static com.tsghub.TsgHubFormat.*;
import static com.tsghub.TsgHubJson.*;
import static com.tsghub.TsgHubTheme.*;
import static com.tsghub.TsgHubUi.*;

@RequiredArgsConstructor
final class TsgHubProfileView
{
	private static final int TOP_SCORES = 5;
	private static final int RECENT_DROPS = 3;

	private final TsgHubPlugin plugin;
	private final TsgHubSidebarPanel shell;

	View profileReturn = View.MEMBERS;
	private JsonObject member = new JsonObject();
	private String name = "";
	private JsonObject profile;
	private String profileError = "";
	private JsonArray drops;
	private HiscoreResult hiscores;
	private String hiscoreError = "";
	private int seq;
	private final Set<HiscoreSkillType> expanded = EnumSet.noneOf(HiscoreSkillType.class);

	void showProfile(JsonObject member)
	{
		this.member = member;
		name = str(member, "displayName");
		expanded.clear();
		if (shell.view != View.PROFILE) profileReturn = shell.view;
		shell.setView(View.PROFILE);
		load();
	}

	void load()
	{
		int run = ++seq;
		profile = null;
		profileError = "";
		drops = null;
		hiscores = null;
		hiscoreError = "";
		render();
		if (plugin.canUseHub())
		{
			String query = "?clanName=" + TsgHubApi.encode(plugin.clan().name());
			track(run, plugin.api().call("GET", "/v1/members/profile" + query + "&name=" + TsgHubApi.encode(name), null, null), (result, error) -> {
				profile = error == null ? result : null;
				profileError = error == null ? "" : TsgHubApi.status(error) == 404 ? "No clan details for " + name + " yet." : friendlyError(error);
			});
			track(run, plugin.api().call("GET", "/v1/drops" + query + "&limit=" + RECENT_DROPS + "&player=" + TsgHubApi.encode(name), null, null),
				(result, error) -> drops = error == null ? array(result, "drops") : null);
		}
		track(run, plugin.lookupHiscores(name, TsgHubPresence.accountType(member)), (result, error) -> {
			hiscores = result;
			hiscoreError = error != null ? friendlyError(error) : result == null ? "Not found" : "";
		});
	}

	private <T> void track(int run, CompletableFuture<T> call, BiConsumer<T, Throwable> apply)
	{
		shell.setBusy(true);
		call.whenComplete((result, error) -> SwingUtilities.invokeLater(() -> {
			shell.setBusy(false);
			if (run != seq) return;
			apply.accept(result, error);
			if (shell.view == View.PROFILE) render();
		}));
	}

	private void render()
	{
		Instant now = clock.instant();
		shell.setHeader(name, subtitle(now), true, true);
		JPanel page = shell.page;
		page.removeAll();
		if (profile != null) addClan(page, now);
		else if (!profileError.isEmpty()) page.add(hint(profileError));
		else if (plugin.canUseHub()) page.add(caption("Loading profile..."));
		if (drops != null && drops.size() > 0)
		{
			addGap(page, GAP_L, listHeading("Recent drops", true, null));
			for (JsonObject drop : objects(drops)) addCard(page, shell.dropsView.dropCard(drop, now, ZoneId.systemDefault(), false));
		}
		addHiscores(page);
		shell.refreshPage();
	}

	private String subtitle(Instant now)
	{
		int world = integer(member, "world", 0);
		if (world > 0)
		{
			String detail = TsgHubRoster.activityDetail(str(member, "activity"), str(member, "area"));
			return "W" + world + (detail.isEmpty() ? "" : " · " + detail);
		}
		String seen = TsgHubRoster.lastSeen(profile != null ? str(profile, "lastSeenAt") : str(member, "lastSeenAt"), now);
		return seen.isEmpty() ? "Offline" : "Last seen " + seen;
	}

	private void addClan(JPanel page, Instant now)
	{
		JPanel card = card();
		if (samePlayer(name, plugin.clan().playerName())) highlightSelf(card);
		JPanel lines = stack();
		List<String> tags = new ArrayList<>();
		String rank = str(profile, "rankTitle");
		if (!rank.isEmpty()) tags.add("<font color='" + ColorUtil.toHexColor(WARNING) + "'>" + escape(rank) + "</font>");
		HiscoreEndpoint endpoint = TsgHubHiscores.endpoint(TsgHubPresence.accountType(member));
		if (endpoint != HiscoreEndpoint.NORMAL) tags.add(escape(endpoint.getName()));
		if (bool(profile, "discordLinked")) tags.add("Discord linked");
		JsonObject who = member.deepCopy();
		if (!who.has("rankId") && profile.has("titleId")) who.addProperty("rankId", integer(profile, "titleId", 0));
		BufferedImage icon = plugin.presence().nameIcon(who);
		if (!tags.isEmpty() || icon != null)
		{
			JLabel tagLine = htmlLabel(html(String.join(" · ", tags), CARD_TEXT_W - 30), MUTED, smallFont());
			if (icon != null)
			{
				tagLine.setIcon(new ImageIcon(icon));
				tagLine.setIconTextGap(4);
			}
			lines.add(tagLine);
		}
		LocalDate joined = joined();
		String tenure = joined == null ? "" : tenure(joined, LocalDate.now());
		if (!tenure.isEmpty()) addGap(lines, GAP_S, label("Member for " + tenure, TEXT, headingFont()));
		List<String> since = new ArrayList<>();
		if (joined != null) since.add("Joined " + joined.format(DATE_WITH_YEAR));
		if (!str(profile, "invitedBy").isEmpty()) since.add("invited by " + str(profile, "invitedBy"));
		if (!since.isEmpty()) addGap(lines, GAP_XS, cardNote(String.join(" · ", since)));
		card.add(lines, BorderLayout.CENTER);
		if (lines.getComponentCount() > 0) page.add(fitHeight(card));

		JPanel stats = panel(new GridLayout(2, 2, GAP_S, GAP_S));
		stats.setAlignmentX(0f);
		stats.add(stat(number(longValue(profile, "minutesOnline", 0) / 60), "Hours on the hub"));
		stats.add(stat(number(longValue(profile, "activeDays", 0)), "Active days"));
		stats.add(stat(number(longValue(profile, "eventsAttended", 0)), "Events attended"));
		stats.add(stat(number(longValue(profile, "drops", 0)), "Drops posted"));
		lazyTooltip(stats, () -> "Last " + integer(profile, "days", 365) + " days");
		addGap(page, GAP_S, fitHeight(stats));

		JPanel facts = card();
		JPanel rows = stack();
		String zone = str(profile, "timeZone");
		addFact(rows, "Local time", zone.isEmpty() ? "" : theirTime(zone, now));
		addFact(rows, "Previous names", String.join(", ", strings(array(profile, "previousNames"))));
		Instant first = instant(str(profile, "firstSeenAt"));
		addFact(rows, "On the hub since", first == null ? "" : localDate(first, ZoneId.systemDefault()));
		addFact(rows, "Last seen", integer(member, "world", 0) > 0 ? "Online" : TsgHubRoster.lastSeen(str(profile, "lastSeenAt"), now));
		if (rows.getComponentCount() == 0) return;
		facts.add(rows, BorderLayout.CENTER);
		addGap(page, GAP_L, listHeading("In the clan", true, null));
		page.add(fitHeight(facts));
	}

	private LocalDate joined()
	{
		try { return LocalDate.parse(str(profile, "joined")); }
		catch (DateTimeException e) { return null; }
	}

	static String tenure(LocalDate joined, LocalDate today)
	{
		Period period = Period.between(joined, today);
		if (period.isNegative()) return "";
		if (period.getYears() > 0) return period.getYears() + "y" + (period.getMonths() > 0 ? " " + period.getMonths() + "m" : "");
		if (period.getMonths() > 0) return plural(period.getMonths(), "month");
		return plural(period.getDays(), "day");
	}

	private static String theirTime(String zone, Instant now)
	{
		try
		{
			ZonedDateTime time = now.atZone(ZoneId.of(zone));
			return clock(time, true) + " " + zoneName(time);
		}
		catch (DateTimeException e)
		{
			return "";
		}
	}

	private static JPanel stat(String value, String label)
	{
		JPanel tile = card();
		tile.add(twoLines(label(value, TEXT, headingFont()), caption(label)), BorderLayout.CENTER);
		return tile;
	}

	private static void addFact(JPanel rows, String label, String value)
	{
		if (value.isEmpty()) return;
		if (rows.getComponentCount() > 0) rows.add(gap(GAP_XS));
		JLabel text = shrinkable(label(value, TEXT, smallFont()));
		text.setHorizontalAlignment(JLabel.RIGHT);
		JPanel line = row();
		line.add(caption(label), BorderLayout.WEST);
		line.add(text, BorderLayout.CENTER);
		rows.add(fitHeight(line));
	}

	private void addHiscores(JPanel page)
	{
		String board = TsgHubHiscores.endpoint(TsgHubPresence.accountType(member)).getName() + " hiscores";
		addGap(page, GAP_L, listHeading("Skills", true, caption(board)));
		HiscoreResult result = hiscores;
		if (!hiscoreError.isEmpty()) page.add(hint("Not found".equals(hiscoreError) ? name + " isn't ranked on the " + board + "." : hiscoreError));
		else if (result == null) page.add(caption("Looking up " + name + "..."));
		else
		{
			page.add(TsgHubHiscores.skillGrid(result));
			addGap(page, GAP_XS, TsgHubHiscores.totalRow(result));
			addScores(page, "Bosses", result, HiscoreSkillType.BOSS);
			addScores(page, "Activities", result, HiscoreSkillType.ACTIVITY);
		}
	}

	private void addScores(JPanel page, String heading, HiscoreResult result, HiscoreSkillType type)
	{
		List<HiscoreSkill> scored = TsgHubHiscores.scored(result, type);
		if (scored.isEmpty()) return;
		scored.sort(Comparator.comparingInt((HiscoreSkill skill) -> TsgHubHiscores.level(result, skill)).reversed());
		boolean all = expanded.contains(type) || scored.size() <= TOP_SCORES;
		JLabel toggle = null;
		if (scored.size() > TOP_SCORES)
		{
			toggle = label(all ? "Show top " + TOP_SCORES : "Show all", ACCENT, smallFont());
			clickable(toggle, () -> {
				if (!expanded.remove(type)) expanded.add(type);
				render();
			});
		}
		addGap(page, GAP_L, listHeading(heading + " (" + scored.size() + ")", true, toggle));
		for (HiscoreSkill skill : all ? scored : scored.subList(0, TOP_SCORES))
		{
			page.add(TsgHubHiscores.scoreRow(result, skill, plugin.sprites()));
			page.add(gap(2));
		}
	}
}
