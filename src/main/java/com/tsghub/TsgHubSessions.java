package com.tsghub;

import com.google.gson.*;
import com.tsghub.TsgHubUi.*;
import java.util.*;
import java.util.concurrent.*;
import lombok.*;
import static com.tsghub.TsgHubSession.DISPLAY_NAME;
import static com.tsghub.TsgHubSession.EVENT_ID;
import static com.tsghub.TsgHubSession.MEMBER_NAME;
import static com.tsghub.TsgHubSession.MEMBER_TOKEN;
import static com.tsghub.TsgHubSession.SIGNUP_NOTE;
import static com.tsghub.TsgHubSession.TOKEN;
import static com.tsghub.TsgHubEvents.eventName;
import static com.tsghub.TsgHubEvents.eventWhen;
import static com.tsghub.TsgHubJson.*;

@RequiredArgsConstructor
final class TsgHubSessions
{
	private static final int HISTORY_PAGE = 5;
	private final TsgHubPlugin plugin;
	private final ScheduledExecutorService executor;
	private final Map<String, Integer> syncedClanRanks = new ConcurrentHashMap<>();
	private volatile List<String> joinedCompetitions = Collections.emptyList();
	private volatile JsonArray clanEvents;
	private final Set<String> alertedEvents = ConcurrentHashMap.newKeySet();
	private volatile String syncedIdentity = "";

	private TsgHubSession session()
	{
		return plugin.session();
	}

	private TsgHubApi api()
	{
		return plugin.api();
	}

	List<String> joinedCompetitions()
	{
		return joinedCompetitions;
	}

	JsonArray clanEvents()
	{
		return clanEvents;
	}

	void profileChanged()
	{
		syncedClanRanks.clear();
		syncedIdentity = "";
		joinedCompetitions = Collections.emptyList();
	}

	void loggedOut()
	{
		joinedCompetitions = Collections.emptyList();
		clanEvents = null;
	}

	void reset()
	{
		syncedClanRanks.clear();
		syncedIdentity = "";
		joinedCompetitions = Collections.emptyList();
	}

	private String joinBlocker(TsgHubClan clan)
	{
		if (!clan.isHubClan()) return "TSG Hub is only for members of the " + clan.hubName() + " clan.";
		if (!plugin.sharingEnabled()) return "Turn on sharing first.";
		if (clan.playerName().isEmpty()) return "Log in to RuneScape before joining.";
		if (clan.name().isEmpty()) return "No clan detected. Log in to a character in your clan first.";
		return null;
	}

	void join(String code, String expectedEventId)
	{
		TsgHubClan clan = plugin.clan();
		String blocker = joinBlocker(clan);
		if (blocker != null)
		{
			joinFailed(blocker);
			return;
		}
		JsonObject payload = clan.memberBody(clan.playerName());
		payload.addProperty("code", code.trim());
		if (expectedEventId != null && !expectedEventId.trim().isEmpty()) payload.addProperty("eventId", expectedEventId.trim());
		api().call("POST", "/v1/join", null, payload, result ->
		{
			String joinedEventId = result.getAsJsonObject("member").get("eventId").getAsString();
			saveMember(joinedEventId, result);
			setActiveEvent(joinedEventId);
			plugin.memberStatus("You're in! Progress now counts for your team.", Tone.SUCCESS);
			refreshBoard(true);
		}, e -> joinFailed(TsgHubFormat.friendlyError(e)));
	}

	private void joinFailed(String message)
	{
		plugin.ui(s -> s.eventsView.joinFailed(message));
	}

	void signup(String eventId, String note)
	{
		TsgHubClan clan = plugin.clan();
		String blocker = joinBlocker(clan);
		if (blocker != null)
		{
			signupFailed(blocker);
			return;
		}
		JsonObject payload = clan.memberBody(clan.playerName());
		payload.addProperty("note", note.trim());
		api().call("POST", "/v1/events/" + eventId + "/signup", null, payload, result ->
		{
			String memberToken = saveMember(eventId, result);
			session().set(SIGNUP_NOTE + eventId, str(result.getAsJsonObject("member"), "note"));
			setActiveEvent(eventId);
			plugin.memberStatus(TsgHubEvents.solo(result.getAsJsonObject("event")) ? "You're in! Your progress counts from now." : "Signed up! An admin will put you on a team.", Tone.SUCCESS);
			applyBoard(eventId, memberToken, result.getAsJsonObject("event"), true);
		}, e -> signupFailed(TsgHubFormat.friendlyError(e)));
	}

	void editNote(String eventId, String note)
	{
		String token = session().memberToken(eventId);
		if (token.isEmpty()) return;
		api().call("PATCH", "/v1/events/" + eventId + "/signup", token, obj("note", note.trim()), result ->
		{
			session().set(SIGNUP_NOTE + eventId, str(result.getAsJsonObject("member"), "note"));
			plugin.memberStatus("Note saved.", Tone.SUCCESS);
			applyBoard(eventId, token, result.getAsJsonObject("event"), true);
		}, e ->
		{
			signupFailed(TsgHubFormat.friendlyError(e));
			refreshBoard();
		});
	}

	private void signupFailed(String message)
	{
		plugin.ui(s -> s.eventsView.signupFailed(message));
	}

	void withdraw(String eventId)
	{
		String token = session().memberToken(eventId);
		if (token.isEmpty()) return;
		plugin.sidebarBusy(true);
		api().call("DELETE", "/v1/events/" + eventId + "/signup", token, null, result ->
		{
			forgetEvent(eventId);
			plugin.memberStatus("You've left the sign-ups.", Tone.SUCCESS);
			loadClanEvents();
		}, e ->
		{
			signupFailed(TsgHubFormat.friendlyError(e));
			refreshBoard();
		}, () -> plugin.sidebarBusy(false));
	}

	void leaveEvent(String eventId)
	{
		String revokeToken = session().memberToken(eventId);
		if (!revokeToken.isEmpty()) disconnect(eventId, revokeToken);
		session().clear(MEMBER_TOKEN + eventId, MEMBER_NAME + eventId, SIGNUP_NOTE + eventId);
		if (eventId.equals(session().get(EVENT_ID))) session().clear(TOKEN, EVENT_ID);
		boolean solo = false;
		JsonArray events = clanEvents;
		if (events != null) for (JsonObject event : objects(events)) if (eventId.equals(str(event, "id"))) solo = TsgHubEvents.solo(event);
		plugin.memberStatus(solo ? "Disconnected. Sign up again anytime to rejoin." : "Disconnected. Rejoin anytime with your team code.", Tone.SUCCESS);
		plugin.ui(s -> s.eventsView.showEventList());
		loadClanEvents();
	}

	void clearAll()
	{
		joinedCompetitions = Collections.emptyList();
		revokeRemote();
		TsgHubSession session = session();
		session.clear(TOKEN, EVENT_ID);
		session.removePrefix(MEMBER_TOKEN);
		session.removePrefix(MEMBER_NAME);
		session.removePrefix(SIGNUP_NOTE);
		syncedClanRanks.clear();
		plugin.bingo().clear();
	}

	private void revokeRemote()
	{
		if (executor.isShutdown()) return;
		Map<String, String> sessions = new HashMap<>();
		for (String key : session().keysWithPrefix(MEMBER_TOKEN))
		{
			String eventId = key.substring(MEMBER_TOKEN.length());
			sessions.put(eventId, session().get(key));
		}
		String activeEventId = session().get(EVENT_ID);
		String activeToken = session().get(TOKEN);
		if (!activeEventId.isEmpty() && !activeToken.isEmpty()) sessions.putIfAbsent(activeEventId, activeToken);
		sessions.forEach(this::disconnect);
	}

	private void disconnect(String eventId, String token)
	{
		// Local disconnect still succeeds while the service is unavailable.
		// Local disconnect still succeeds while the service is unavailable.
		api().call("POST", "/v1/events/" + eventId + "/disconnect", token, new JsonObject());
	}

	void refreshBoard()
	{
		refreshBoard(false);
	}

	private void refreshBoard(boolean open)
	{
		if (!plugin.sharingInClan()) return;
		String eventId = session().get(EVENT_ID);
		String token = session().get(TOKEN);
		if (eventId.isEmpty() || token.isEmpty()) return;
		plugin.sidebarBusy(true);
		api().call("GET", "/v1/events/" + eventId + "?sets=1", token, null, response ->
		{
			JsonObject event = response.getAsJsonObject("event");
			applyBoard(eventId, token, event, open);
		}, e -> eventLoadFailed(eventId, e, "Couldn't update the board. "), () -> plugin.sidebarBusy(false));
	}

	boolean claimTile(String eventId, String taskId, String note)
	{
		return sendTileClaim("tile.claim", "POST", eventId, taskId, note);
	}

	boolean dropTileClaim(String eventId, String taskId)
	{
		return sendTileClaim("tile.unclaim", "DELETE", eventId, taskId, null);
	}

	private boolean sendTileClaim(String type, String method, String eventId, String taskId, String note)
	{
		String token = session().get(TOKEN);
		if (!plugin.sharingInClan() || token.isEmpty() || !eventId.equals(session().get(EVENT_ID)) || executor.isShutdown()) return false;
		JsonObject body = TsgHubTileClaims.body(eventId, taskId, note);
		executor.execute(() -> plugin.tracker().report(type, method, TsgHubTileClaims.path(eventId, taskId), token, body));
		return true;
	}

	void applyBoard(String eventId, String token, JsonObject event, boolean open)
	{
		applyBoard(eventId, token, event, open, false);
	}

	void applyBoard(String eventId, String token, JsonObject event, boolean open, boolean pushed)
	{
		syncClanRank(eventId, token, event);
		String name = session().get(DISPLAY_NAME);
		boolean active = eventId.equals(session().get(EVENT_ID));
		if (TsgHubEvents.awaitingTeam(event, name))
		{
			if (active) plugin.bingo().clear();
			String note = session().get(SIGNUP_NOTE + eventId);
			plugin.ui(s -> s.eventsView.showSignedUp(event, note, open));
			return;
		}
		session().clear(SIGNUP_NOTE + eventId);
		boolean reveal = active && (pushed || !plugin.liveSync().live());
		plugin.ui(s ->
		{
			if (reveal) plugin.bingo().apply(event, name);
			boolean placed = s.view == TsgHubSidebarPanel.View.SIGNUP;
			if (placed) s.setStatus("You're on a team! Progress now counts for your team.", Tone.SUCCESS);
			s.boardView.showBoard(event, name, open || placed);
		});
	}

	private void eventLoadFailed(String eventId, Exception e, String failure)
	{
		String message = e.getMessage() == null ? "" : e.getMessage();
		if (message.startsWith("Event not found") || message.startsWith("Connect to this event first"))
		{
			// Event or team was deleted: forget it instead of failing every refresh.
			forgetEvent(eventId);
			plugin.memberStatus("That event is no longer available.", Tone.ERROR);
			loadClanEvents();
		}
		else plugin.memberError(failure, e);
	}

	void autoRefreshBoard(TsgHubSidebarPanel sidebar)
	{
		if (sidebar == null) return;
		if (wantsBoardUpdates(sidebar)) refreshBoard();
		String competitionId = sidebar.competitionView.openCompetitionId();
		if (competitionId != null) openCompetition(competitionId);
	}

	boolean wantsBoardUpdates(TsgHubSidebarPanel sidebar)
	{
		return sidebar.wantsAutoRefresh() || plugin.bingo().wantsBoard(session().get(EVENT_ID));
	}

	void participate(String eventId)
	{
		TsgHubClan clan = plugin.clan();
		if (!plugin.sharingInClan() || clan.playerName().isEmpty()) return;
		JsonObject body = clan.memberBody(clan.playerName());
		plugin.sidebarBusy(true);
		api().call("POST", "/v1/events/" + eventId + "/participate", null, body, result ->
		{
			saveMember(eventId, result);
			plugin.liveSync().syncNow();
			plugin.memberStatus("You're in! Your progress counts from now.", Tone.SUCCESS);
			loadClanEvents();
			openCompetition(eventId, true);
		}, e -> plugin.ui(s -> s.competitionView.competitionJoinFailed(TsgHubFormat.friendlyError(e))), () -> plugin.sidebarBusy(false));
	}

	void openCompetition(String eventId)
	{
		openCompetition(eventId, false);
	}

	void openCompetition(String eventId, boolean open)
	{
		String token = session().get(MEMBER_TOKEN + eventId);
		if (token.isEmpty()) return;
		String name = session().get(MEMBER_NAME + eventId);
		plugin.sidebarBusy(true);
		api().call("GET", "/v1/events/" + eventId, token, null, response ->
		{
			JsonObject event = response.getAsJsonObject("event");
			plugin.ui(s -> s.competitionView.showCompetition(event, name, open));
		}, e -> eventLoadFailed(eventId, e, "Couldn't load the leaderboard. "), () -> plugin.sidebarBusy(false));
	}

	void syncIdentity()
	{
		TsgHubClan clan = plugin.clan();
		String name = clan.playerName();
		String hash = clan.accountHash();
		if (name.isEmpty() || hash.isEmpty() || clan.name().isEmpty()) return;
		String identity = hash + ":" + name;
		if (identity.equals(syncedIdentity)) return;
		syncedIdentity = identity;
		TsgHubSession session = session();
		JsonArray memberTokens = new JsonArray();
		for (String key : session.keysWithPrefix(MEMBER_TOKEN)) memberTokens.add(session.get(key));
		if (!session.get(TOKEN).isEmpty()) memberTokens.add(session.get(TOKEN));
		for (String key : session.keysWithPrefix(MEMBER_NAME)) renameStored(key, name);
		renameStored(DISPLAY_NAME, name);
		api().call("POST", "/v1/identity", null, obj("displayName", name, "clanName", clan.name(), "accountHash", hash, "memberTokens", memberTokens), result ->
		{
			if (bool(result, "updated") && !session().get(EVENT_ID).isEmpty() && !plugin.live()) refreshBoard();
		}, e -> syncedIdentity = "");
	}

	private void renameStored(String key, String name)
	{
		String stored = session().get(key);
		if (!stored.isEmpty() && !PlayerNames.samePlayer(stored, name)) session().set(key, name);
	}

	void loadClanEvents()
	{
		if (!plugin.sharingInClan()) return;
		String clanName = plugin.clan().name();
		if (clanName.trim().isEmpty())
		{
			plugin.ui(s -> s.eventsView.setEvents(new JsonArray()));
			return;
		}
		plugin.sidebarBusy(true);
		api().call("GET", "/v1/events?clanName=" + TsgHubApi.encode(clanName) + "&accountHash=" + TsgHubApi.encode(plugin.clan().accountHash()), plugin.keys().adminKey(), null, response ->
		{
			applyClanEvents(response);
		}, e -> plugin.memberError("Couldn't load events. ", e), () -> plugin.sidebarBusy(false));
	}

	void markInterest(String eventId, boolean interested)
	{
		TsgHubClan clan = plugin.clan();
		api().call("POST", "/v1/events/" + eventId + "/interest", null, obj("clanName", clan.name(), "accountHash", clan.accountHash(), "interested", interested), result -> loadClanEvents(), e ->
		{
			plugin.memberError("Couldn't save that. ", e);
			JsonArray events = clanEvents;
			if (events != null) plugin.ui(s -> s.eventsView.setEvents(events.deepCopy()));
		});
	}

	private void noticeNewEvents(JsonArray events)
	{
		Set<String> seen = seenEvents();
		if (seen.isEmpty()) markEventsSeen(events);
		else for (JsonObject event : objects(events))
			if (!seen.contains(str(event, "id")) && !bool(event, "hidden") && alertedEvents.add(str(event, "id")))
				plugin.chat().announce("New event: " + eventName(event) + ", " + eventWhen(event) + ". See it in TSG Hub.");
	}

	private Set<String> seenEvents()
	{
		String stored = session().get(TsgHubSession.EVENTS_SEEN);
		return stored.isEmpty() ? new HashSet<>() : new HashSet<>(Arrays.asList(stored.split(",")));
	}

	void markEventsSeen(JsonArray events)
	{
		Set<String> ids = new LinkedHashSet<>(Collections.singleton("-"));
		for (JsonObject event : objects(events)) ids.add(str(event, "id"));
		if (!ids.equals(new LinkedHashSet<>(seenEvents()))) session().set(TsgHubSession.EVENTS_SEEN, String.join(",", ids));
	}

	int unseenEvents()
	{
		Set<String> seen = seenEvents();
		int count = 0;
		if (clanEvents != null && !seen.isEmpty())
			for (JsonObject event : objects(clanEvents)) if (!seen.contains(str(event, "id")) && !bool(event, "hidden")) count++;
		return count;
	}

	void applyClanEvents(JsonObject response)
	{
		plugin.teamColors().apply(object(response, "teamColors"));
		JsonArray events = array(response, "events");
		clanEvents = events;
		noticeNewEvents(events);
		joinedCompetitions = joinedCompetitionIds(events);
		plugin.ui(s -> {
			s.eventsView.setEvents(events);
			if (s.view == TsgHubSidebarPanel.View.EVENTS) loadEventHistory("");
		});
	}

	void loadEventHistory(String before)
	{
		String clanName = plugin.clan().name();
		if (!plugin.sharingInClan() || clanName.trim().isEmpty()) return;
		String path = "/v1/events/history?clanName=" + TsgHubApi.encode(clanName) + "&limit=" + HISTORY_PAGE + (before.isEmpty() ? "" : "&before=" + TsgHubApi.encode(before));
		api().call("GET", path, null, null, response ->
		{
			JsonArray rows = array(response, "events");
			boolean more = bool(response, "more");
			plugin.ui(s -> s.eventsView.setHistory(rows, more, !before.isEmpty()));
		}, e -> plugin.ui(s -> s.eventsView.setHistory(new JsonArray(), false, !before.isEmpty())));
	}

	private List<String> joinedCompetitionIds(JsonArray events)
	{
		List<String> ids = new ArrayList<>();
		for (JsonObject event : objects(events))
		{
			String type = str(event, "type");
			if (!("skill".equals(type) || "boss".equals(type)) || "ended".equals(str(event, "status"))) continue;
			String id = str(event, "id");
			if (!session().get(MEMBER_TOKEN + id).isEmpty()) ids.add(id);
		}
		return ids;
	}

	void activateEvent(String eventId)
	{
		activateEvent(eventId, true);
	}

	void activateEvent(String eventId, boolean open)
	{
		String token = session().memberToken(eventId);
		if (token.isEmpty())
		{
			plugin.memberStatus("Join this event with your team code first.", Tone.ERROR);
			return;
		}
		setActiveEvent(eventId);
		refreshBoard(open);
	}

	private String saveMember(String eventId, JsonObject result)
	{
		String token = result.get("token").getAsString();
		session().set(MEMBER_TOKEN + eventId, token);
		session().set(MEMBER_NAME + eventId, result.getAsJsonObject("member").get("displayName").getAsString());
		return token;
	}

	private void setActiveEvent(String eventId)
	{
		session().set(TOKEN, session().memberToken(eventId));
		session().set(DISPLAY_NAME, session().memberName(eventId));
		session().set(EVENT_ID, eventId);
		plugin.liveSync().syncNow();
	}

	private void syncClanRank(String eventId, String token, JsonObject event)
	{
		TsgHubClan clan = plugin.clan();
		String displayName = clan.playerName();
		String memberName = session().get(DISPLAY_NAME);
		String eventClan = str(event, "clanName");
		if (token.isEmpty() || displayName.isEmpty() || !PlayerNames.samePlayer(displayName, memberName)
			|| eventClan.isEmpty() || !eventClan.equalsIgnoreCase(clan.name())) return;
		int rank = clan.rank();
		String key = eventId + ":" + PlayerNames.key(displayName);
		Integer synced = syncedClanRanks.get(key);
		if (synced != null && synced == rank) return;
		syncedClanRanks.put(key, rank);
		plugin.tracker().report("clan-rank", "POST", "/v1/events/" + eventId + "/clan-rank", token, obj("eventId", eventId, "displayName", displayName, "clanName", clan.name(), "clanRank", rank));
	}

	void forgetEvent(String eventId)
	{
		TsgHubSession session = session();
		session.clear(MEMBER_TOKEN + eventId, MEMBER_NAME + eventId, SIGNUP_NOTE + eventId);
		if (eventId.equals(session.get(EVENT_ID)))
		{
			session.clear(TOKEN, EVENT_ID);
			plugin.bingo().clear();
			plugin.ui(s -> s.boardView.closeBoard());
		}
	}

	void pollNotifications()
	{
		TsgHubClan clan = plugin.clan();
		if (!plugin.sharingInClan() || executor.isShutdown()) return;
		String token = session().get(TOKEN);
		String eventId = session().get(EVENT_ID);
		if (token.isEmpty() || eventId.isEmpty()) return;
		String path = "/v1/events/" + eventId + "/notifications?inClanChat=" + clan.inClanChat() + "&clanName=" + TsgHubApi.encode(clan.name());
		api().call("GET", path, token, null).thenAcceptAsync(result -> {
			if (plugin.chat().notifications(result.getAsJsonArray("notifications"))) refreshBoard();
		}, executor);
	}
}
