package com.tsghub;

import com.google.gson.*;
import com.tsghub.TsgHubUi.*;
import java.awt.*;
import java.awt.image.*;
import java.io.*;
import java.time.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.*;
import java.util.function.*;
import java.util.regex.*;
import javax.imageio.*;
import lombok.*;
import lombok.extern.slf4j.*;
import net.runelite.api.*;
import net.runelite.api.coords.*;
import net.runelite.api.events.*;
import net.runelite.client.ui.*;
import net.runelite.client.util.*;
import static com.tsghub.PlayerNames.*;
import static com.tsghub.TsgHubFormat.*;
import static com.tsghub.TsgHubHtml.*;
import static com.tsghub.TsgHubJson.*;
import static com.tsghub.TsgHubTheme.*;
import static com.tsghub.TsgHubUi.*;

@Slf4j
@RequiredArgsConstructor
final class TsgHubDrops
{
	static final int REFRESH_SECONDS = 60;
	static final String SCREENSHOT_PATH = "/v1/drops/screenshot";
	static final long SCREENSHOT_KEEP_SECONDS = 30;

	private final TsgHubPlugin plugin;
	private final Client client;
	private final DrawManager drawManager;
	private final ScheduledExecutorService executor;
	private final Set<ScheduledFuture<?>> pending = ConcurrentHashMap.newKeySet();
	private final Supplier<TsgHubApi> api;
	private final Supplier<TsgHubSidebarPanel> sidebar;
	private final Recent<JsonObject> lootSources = new Recent<>();
	private final Recent<String> countMessages = new Recent<>();
	private final Recent<Integer> lootKeys = new Recent<>();
	private final Map<String, Shot> screenshots = new ConcurrentHashMap<>();

	void onLoot(String source, List<String> items)
	{
		if (source == null || source.isEmpty() || !plugin.sharingEnabled()) return;
		JsonObject loot = new JsonObject();
		loot.addProperty("source", source);
		JsonArray names = new JsonArray();
		items.forEach(names::add);
		loot.add("items", names);
		lootSources.add(client.getTickCount(), loot);
	}

	void onLootKey(int slot)
	{
		lootKeys.add(client.getTickCount(), slot);
	}

	void onChatMessage(ChatMessage event)
	{
		if (!plugin.sharingEnabled()) return;
		if (event.getType() == ChatMessageType.GAMEMESSAGE)
		{
			String text = plain(event.getMessage()).trim();
			String lower = text.toLowerCase(Locale.ROOT);
			if (TsgHubRules.get().dropContext.stream().anyMatch(lower::contains)) countMessages.add(client.getTickCount(), text);
			return;
		}
		if (event.getType() != ChatMessageType.CLAN_MESSAGE) return;
		String message = broadcast(event.getMessage());
		long hash = client.getAccountHash();
		if (message == null || hash == -1 || executor.isShutdown()) return;
		String self = plugin.clan().playerName();
		JsonObject body = new JsonObject();
		body.addProperty("clanName", plugin.clan().name());
		body.addProperty("accountHash", Long.toString(hash));
		body.addProperty("message", message);
		body.addProperty("reporter", self);
		int tick = client.getTickCount();
		body.addProperty("tick", tick);
		if (fromSelf(message, self)) place(body);
		if (plugin.screenshotsEnabled() && fromSelf(message, self)) capture(body);
		pending.removeIf(Future::isDone);
		pending.add(executor.schedule(() -> {
			if (!plugin.sharingEnabled()) return;
			if (!fromSelf(message, self))
			{
				post(body);
				return;
			}
			JsonObject context = new JsonObject();
			int since = tick - TsgHubRules.get().dropContextTicks;
			context.add("loot", lootSources.since(since, JsonObject::deepCopy));
			context.add("chat", countMessages.since(since, text -> {
				JsonObject row = new JsonObject();
				row.addProperty("text", text);
				return row;
			}));
			context.add("keys", lootKeys.since(since, slot -> obj("slot", slot)));
			body.add("context", context);
			post(body);
		}, TsgHubRules.get().dropDelayMs, TimeUnit.MILLISECONDS));
	}

	void shutDown()
	{
		pending.forEach(task -> task.cancel(false));
		pending.clear();
		screenshots.clear();
	}

	private void place(JsonObject body)
	{
		body.addProperty("world", client.getWorld());
		Player player = client.getLocalPlayer();
		WorldView view = player == null ? null : player.getWorldView();
		if (!plugin.sharingEnabled() || view == null || !view.isTopLevel() || view.isInstance()) return;
		WorldPoint at = player.getWorldLocation();
		body.addProperty("x", at.getX());
		body.addProperty("y", at.getY());
		body.addProperty("plane", at.getPlane());
	}

	void capture(JsonObject body)
	{
		String id = TsgHubSignals.newId();
		body.addProperty("id", id);
		body.addProperty("screenshot", true);
		Shot shot = new Shot();
		screenshots.put(id, shot);
		grab(image -> {
			String token = shot.taken(image);
			if (token != null && screenshots.remove(id, shot)) upload(image, token);
		});
		pending.add(executor.schedule(() -> screenshots.remove(id), SCREENSHOT_KEEP_SECONDS, TimeUnit.SECONDS));
	}

	void grab(Consumer<BufferedImage> done)
	{
		drawManager.requestNextFrameListener(frame -> {
			try
			{
				List<Rectangle> hidden = plugin.hidePrivateChat() ? TsgHubRedaction.privateAreas(client) : List.of();
				done.accept(TsgHubRedaction.blackOut(opaque(frame), hidden, client.getCanvasWidth(), client.getCanvasHeight()));
			}
			catch (Exception e) { log.debug("TSG Hub screenshot not redacted", e); }
		});
	}

	// The server can ask before the next frame is drawn, on a nearby server and a slow or unfocused client,
	// so a token that comes first waits for the frame.
	void sendScreenshot(String id, String token)
	{
		Shot shot = screenshots.get(id);
		BufferedImage image = shot == null ? null : shot.asked(token);
		if (image != null && screenshots.remove(id, shot)) upload(image, token);
	}

	/** A screenshot and its upload token, which arrive in either order. */
	static final class Shot
	{
		private BufferedImage image;
		private String token;

		/** Keeps the frame, and returns the token when the server has already asked for it. */
		synchronized String taken(BufferedImage image)
		{
			this.image = image;
			return token;
		}

		/** Keeps the token, and returns the frame when it has already been taken. */
		synchronized BufferedImage asked(String token)
		{
			this.token = token;
			return image;
		}
	}

	void upload(BufferedImage image, String token)
	{
		if (image == null || !plugin.screenshotsEnabled() || executor.isShutdown()) return;
		executor.execute(() -> {
			try
			{
				ByteArrayOutputStream out = new ByteArrayOutputStream();
				ImageIO.write(image, "jpg", out);
				api.get().upload(SCREENSHOT_PATH, token, out.toByteArray()).whenComplete((response, error) -> {
					if (error != null) log.debug("TSG Hub drop screenshot not sent", error);
				});
			}
			catch (Exception e) { log.debug("TSG Hub drop screenshot not encoded", e); }
		});
	}

	static BufferedImage opaque(Image frame)
	{
		BufferedImage image = new BufferedImage(frame.getWidth(null), frame.getHeight(null), BufferedImage.TYPE_INT_RGB);
		Graphics2D g = image.createGraphics();
		g.drawImage(frame, 0, 0, null);
		g.dispose();
		return image;
	}

	private void post(JsonObject body)
	{
		plugin.tracker().report("broadcast", "POST", "/v1/broadcasts", null, body);
	}

	static boolean fromSelf(String message, String self)
	{
		if (self == null || self.isEmpty() || message.length() <= self.length() || message.charAt(self.length()) != ' ') return false;
		return samePlayer(message.substring(0, self.length()), self);
	}

	// "<int_0=N>" sets a value and shows nothing, "<int_0:spacer>" or "<str_quest_name_0>" shows it, and
	// "<switch,int_p1,his,her,their>" shows the option a value picks. PvP loot values use "long_0" the same way.
	private static final Pattern TEMPLATE = Pattern.compile("<(?:((?:int|long|str)_\\w+)(?:=([^>]*)|:(\\w+))?|switch,(\\w+),([^>]*))>");

	/**
	 * Strips tags after filling in the game's broadcast templates, which it has used since the 2026-11-18 update:
	 * "<int_0=14><int_0:spacer> x Runite ore<int_0=142926> (<int_0:spacer> coins)" shows "14 x Runite ore (142,926 coins)".
	 * Values are set again, so they're filled in from left to right.
	 */
	static String plain(String raw)
	{
		Map<String, String> values = new HashMap<>();
		Matcher tag = TEMPLATE.matcher(raw);
		StringBuilder out = new StringBuilder();
		while (tag.find())
		{
			String shown = "";
			if (tag.group(4) != null)
			{
				String[] options = tag.group(5).split(",", -1);
				String picked = values.getOrDefault(tag.group(4), "");
				if (picked.matches("\\d{1,9}") && Integer.parseInt(picked) < options.length) shown = options[Integer.parseInt(picked)];
			}
			else if (tag.group(2) != null) values.put(tag.group(1), tag.group(2));
			else
			{
				String value = values.getOrDefault(tag.group(1), "");
				shown = "spacer".equals(tag.group(3)) && value.matches("\\d{1,18}") ? String.format(Locale.ROOT, "%,d", Long.parseLong(value)) : value;
			}
			tag.appendReplacement(out, Matcher.quoteReplacement(shown));
		}
		tag.appendTail(out);
		return Text.removeTags(out.toString());
	}

	static String broadcast(String raw)
	{
		if (raw == null) return null;
		String message = plain(raw).replace(' ', ' ').trim();
		String lower = message.toLowerCase(Locale.ROOT);
		for (String keyword : TsgHubRules.get().broadcastKeywords) if (lower.contains(keyword)) return message;
		return null;
	}

	void load(boolean quiet)
	{
		if (!plugin.clan().isHubClan() || !plugin.sharingEnabled() || executor.isShutdown()) return;
		String clan = TsgHubApi.encode(plugin.clan().name());
		String query = query();
		Runnable done = quiet ? null : () -> plugin.ui(s -> s.setBusy(false));
		if (!quiet) plugin.ui(s -> s.setBusy(true));
		api.get().call("GET", "/v1/drops?clanName=" + clan + query, null, null).whenCompleteAsync((response, error) -> {
			try
			{
				JsonArray drops = TsgHubApi.result(response, error).getAsJsonArray("drops");
				if (query.equals(query())) apply(drops, done);
				else if (done != null) done.run();
			}
			catch (Exception e)
			{
				if (quiet) return;
				plugin.ui(s -> s.setStatus("Couldn't load drops. " + TsgHubFormat.friendlyError(e), Tone.ERROR));
				plugin.ui(s -> s.setBusy(false));
			}
		}, executor);
	}

	void onSnapshot(JsonArray drops)
	{
		if (query().isEmpty()) apply(drops, null);
		else load(true);
	}

	private String query()
	{
		TsgHubSidebarPanel s = sidebar.get();
		return s == null ? "" : s.dropsView.dropsQuery();
	}

	private void apply(JsonArray drops, Runnable done)
	{
		if (drops != null) plugin.ui(s -> s.dropsView.setDrops(drops));
		if (done != null) done.run();
	}

	void autoRefresh()
	{
		TsgHubSidebarPanel s = sidebar.get();
		if (s != null && s.wantsDrops()) load(true);
	}

	static String dropTooltip(JsonObject drop)
	{
		String source = str(drop, "source");
		String rate = str(drop, "rate");
		int kc = integer(drop, "killCount", 0);
		String out = "";
		if (!source.isEmpty())
		{
			out += tipSection(true, tipLine(MUTED, "<b>DROPPED BY</b>"))
				+ tipCard(null, "<b>" + escape(source) + "</b>" + (rate.isEmpty() ? "" : "<br>" + escape(rate) + tipLine(MUTED, " drop rate")));
		}
		if (kc > 0) out += tipSection(out.isEmpty(), tipLine(MUTED, "<b>KILL COUNT</b> ") + TsgHubFormat.number(kc));
		JsonObject luck = object(drop, "luck");
		if (luck != null && luck.has("share") && kc > 0)
		{
			String share = luckPercent(luck.get("share").getAsDouble());
			String text = "spooned".equals(str(luck, "verdict")) ? "Only " + share + " of players" : share + " of players";
			out += tipSection(out.isEmpty(), tipLine(MUTED, "<b>LUCK</b> ") + text + " would have it by this kill count");
		}
		return out;
	}

	static String luckPercent(double share)
	{
		double percent = share * 100;
		return (percent < 1 ? String.format(Locale.ROOT, "%.1f", percent) : String.format(Locale.ROOT, "%.0f", percent)) + "%";
	}

	static String dropAge(String iso, Instant now)
	{
		Instant then = instant(iso);
		if (then == null) return "";
		String elapsed = TsgHubFormat.elapsed(then, now);
		return elapsed.isEmpty() ? "now" : elapsed;
	}

	static String dropWhen(String iso, Instant now, ZoneId zone)
	{
		String day = dropDay(iso, now, zone);
		if ("Earlier".equals(day)) return "";
		if ("Today".equals(day)) return dropAge(iso, now);
		return Instant.parse(iso).atZone(zone).format(TsgHubFormat.CLOCK_24);
	}

	static String dropDate(String iso, Instant now, ZoneId zone)
	{
		Instant at = instant(iso);
		if (at == null) return "";
		boolean today = at.atZone(zone).toLocalDate().equals(now.atZone(zone).toLocalDate());
		return today ? dropWhen(iso, now, zone) : TsgHubFormat.shortDate(iso, now, zone);
	}

	static String dropDay(String iso, Instant now, ZoneId zone)
	{
		Instant then;
		try { then = Instant.parse(iso); }
		catch (Exception e) { return "Earlier"; }
		LocalDate day = then.atZone(zone).toLocalDate();
		LocalDate today = now.atZone(zone).toLocalDate();
		if (!day.isBefore(today)) return "Today";
		if (day.equals(today.minusDays(1))) return "Yesterday";
		return localDate(then, zone);
	}

	static final class Recent<T>
	{
		private final ArrayDeque<Map.Entry<Integer, T>> seen = new ArrayDeque<>();

		synchronized void add(int tick, T value)
		{
			seen.addLast(new AbstractMap.SimpleImmutableEntry<>(tick, value));
			while (seen.size() > TsgHubRules.get().dropContextKeep) seen.removeFirst();
		}

		synchronized JsonArray since(int tick, Function<T, JsonObject> row)
		{
			JsonArray out = new JsonArray();
			for (Map.Entry<Integer, T> entry : seen)
			{
				if (entry.getKey() < tick) continue;
				JsonObject value = row.apply(entry.getValue());
				value.addProperty("tick", entry.getKey());
				out.add(value);
			}
			return out;
		}
	}
}
