package com.tsghub;

import com.google.gson.*;
import com.tsghub.TsgHubSidebarPanel.*;
import java.awt.*;
import java.time.*;
import java.time.format.*;
import java.util.*;
import java.util.List;
import javax.swing.*;
import static com.tsghub.TsgHubIcons.*;
import static com.tsghub.TsgHubJson.*;
import static com.tsghub.TsgHubTheme.*;
import static com.tsghub.TsgHubUi.*;

final class TsgHubLfgView
{
	private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH);
	private final TsgHubPlugin plugin;
	private final TsgHubSidebarPanel shell;
	private final JComboBox<String> activity = new JComboBox<>(TsgHubLfg.ACTIVITIES.toArray(new String[0]));
	private final JComboBox<String> date = new JComboBox<>();
	private final JTextField from = new JTextField();
	private final JTextField until = new JTextField();
	private final JComboBox<Integer> size = new JComboBox<>(new Integer[] {2, 3, 4, 5, 6, 7, 8, 9, 10});
	private final JTextField hint = new JTextField();
	private final JTextField note = new JTextField();
	private final JCheckBox discord = plain(new JCheckBox("Post to #lfg on Discord", true), TEXT);
	private final JLabel error = label("", ERROR, smallFont());
	private final List<LocalDate> dates = new ArrayList<>();
	private String open;
	private boolean creating;

	TsgHubLfgView(TsgHubPlugin plugin, TsgHubSidebarPanel shell)
	{
		this.plugin = plugin;
		this.shell = shell;
		activity.setEditable(true);
		size.setSelectedItem(4);
		placeholder(from, "From, e.g. 6pm");
		placeholder(until, "Until (optional)");
		placeholder(hint, "Hint, e.g. 300 invo, learners ok");
		placeholder(note, "Note (optional)");
	}

	void show()
	{
		open = null;
		creating = false;
		shell.setView(View.LFG);
		render();
		plugin.lfg().load();
	}

	String summary()
	{
		JsonArray all = plugin.lfg().listings();
		return all == null || all.size() == 0 ? "Plan group content" : all.size() + " open";
	}

	boolean back()
	{
		if (open == null && !creating) return false;
		open = null;
		creating = false;
		render();
		return true;
	}

	void refresh()
	{
		if (shell.view == View.HOME) shell.homeView.renderHome();
		else if (shell.view == View.LFG && !creating) render();
	}

	private void render()
	{
		if (shell.view != View.LFG) return;
		shell.page.removeAll();
		JsonObject listing = find(open);
		if (creating) renderForm();
		else if (listing != null) renderDetail(listing);
		else renderList();
		shell.refreshPage();
	}

	private JsonObject find(String id)
	{
		for (JsonObject l : objects(listings())) if (str(l, "id").equals(id)) return l;
		return null;
	}

	private JsonArray listings()
	{
		JsonArray all = plugin.lfg().listings();
		return all == null ? new JsonArray() : all;
	}

	private void renderList()
	{
		open = null;
		shell.setHeader("Group finder", "Plan group content", true, true);
		shell.page.add(fitHeight(onClick(primaryButton("New listing"), this::startForm)));
		shell.page.add(gap(GAP_M));
		if (plugin.lfg().listings() == null)
		{
			shell.page.add(caption("Loading listings..."));
			return;
		}
		if (listings().size() == 0) shell.page.add(errorPanel("No listings yet", "Post when you're free and what you want to do. Clanmates can join here or on Discord."));
		Instant now = TsgHubFormat.clock.instant();
		String heading = null;
		for (JsonObject l : objects(listings()))
		{
			String day = dayName(start(l), now);
			if (!day.equals(heading)) shell.page.add(listHeading(day, heading == null, null));
			heading = day;
			addCard(shell.page, listCard(l, now));
		}
	}

	private JPanel listCard(JsonObject l, Instant now)
	{
		JPanel lines = stack();
		lines.add(row(shrinkable(boldLabel(str(l, "activity"))), countBadge(l)));
		lines.add(row(shrinkable(label(times(l, now), ACCENT, smallFont())), label(TsgHubFormat.relativeTime(start(l), end(l), now), MUTED, smallFont())));
		List<String> names = new ArrayList<>();
		for (JsonObject e : objects(array(l, "roster"))) if ("in".equals(str(e, "status"))) names.add(str(e, "name"));
		lines.add(cardNote(String.join(", ", names)));
		JPanel tags = inline();
		((FlowLayout) tags.getLayout()).setAlignment(FlowLayout.LEFT);
		if (!str(l, "hint").isEmpty()) inline(tags, badge(str(l, "hint"), MUTED));
		if (!str(l, "you").isEmpty() && !bool(l, "hosting")) inline(tags, badge(statusName(str(l, "you")), "in".equals(str(l, "you")) ? SUCCESS : WARNING));
		if (tags.getComponentCount() > 0) addGap(lines, GAP_XS, tags);
		JPanel card = card();
		card.add(fillWidth(lines), BorderLayout.CENTER);
		if (bool(l, "hosting")) highlightSelf(card);
		clickable(card, () -> {
			open = str(l, "id");
			render();
		});
		return fitHeight(card);
	}

	private void renderDetail(JsonObject l)
	{
		Instant now = TsgHubFormat.clock.instant();
		shell.setHeader(str(l, "activity"), "Hosted by " + str(l, "host"), true, true);
		JPanel top = stack();
		top.add(row(shrinkable(label(times(l, now), ACCENT, smallFont())), countBadge(l)));
		top.add(caption(TsgHubFormat.capitalize(TsgHubFormat.relativeTime(start(l), end(l), now))));
		if (!str(l, "hint").isEmpty()) top.add(cardNote(str(l, "hint")));
		if (!str(l, "note").isEmpty()) top.add(cardNote(str(l, "note")));
		JPanel card = card();
		card.add(fillWidth(top), BorderLayout.CENTER);
		addCard(shell.page, fitHeight(card));
		roster(l, "in", "In");
		roster(l, "maybe", "Maybe");
		roster(l, "wait", "Waitlist");
		shell.page.add(gap(GAP_M));
		if (bool(l, "hosting"))
		{
			shell.page.add(hint("You're hosting. Clanmates get a chat line when they join."));
			addGap(shell.page, GAP_S, fitHeight(onClick(dangerButton("Cancel listing"), () -> {
				if (confirm(shell, "Cancel listing", "Cancel " + str(l, "activity") + " for everyone?", "Cancel listing", true))
					plugin.lfg().cancel(str(l, "id"), this::failed);
			})));
			return;
		}
		String you = str(l, "you");
		JPanel buttons = panel(new GridLayout(1, 2, 4, 0));
		buttons.add(choice(l, "I'm in", "in", you.equals("in") || you.equals("wait")));
		buttons.add(choice(l, "Maybe", "maybe", you.equals("maybe")));
		shell.page.add(fitHeight(buttons));
		addGap(shell.page, GAP_S, hint(you.isEmpty() ? "Join here or on Discord." : "Click your choice again to leave."));
		addGap(shell.page, GAP_S, error);
	}

	private JButton choice(JsonObject l, String text, String status, boolean chosen)
	{
		return onClick(chosen ? primaryButton(text) : button(text), () -> {
			error.setVisible(false);
			plugin.lfg().rsvp(str(l, "id"), chosen ? "" : status, this::failed);
		});
	}

	private void failed(String message)
	{
		plugin.ui(s -> showError(error, message, TEXT_W));
	}

	private void roster(JsonObject l, String status, String title)
	{
		List<JsonObject> people = new ArrayList<>();
		for (JsonObject e : objects(array(l, "roster"))) if (status.equals(str(e, "status"))) people.add(e);
		if (people.isEmpty()) return;
		shell.page.add(listHeading(title + " (" + people.size() + ("in".equals(status) ? "/" + integer(l, "size", 0) : "") + ")", false, null));
		JPanel list = stack();
		for (JsonObject e : people)
		{
			JLabel source = "discord".equals(str(e, "via")) ? new JLabel(icon("discord", DISCORD, 12)) : label("RS", CAPPED, boldFont().deriveFont(10f));
			source.setToolTipText("discord".equals(str(e, "via")) ? "Joined on Discord" : "Joined in game");
			JPanel row = row();
			row.add(source, BorderLayout.WEST);
			row.add(shrinkable(label(str(e, "name"), TEXT, smallFont())), BorderLayout.CENTER);
			JPanel card = card();
			card.add(row, BorderLayout.CENTER);
			if (bool(e, "you")) highlightSelf(card);
			list.add(fitHeight(card));
			list.add(gap(GAP_XS));
		}
		shell.page.add(list);
	}

	private void startForm()
	{
		creating = true;
		dates.clear();
		date.removeAllItems();
		LocalDate today = LocalDate.now();
		for (int i = 0; i < 14; i++)
		{
			LocalDate d = today.plusDays(i);
			dates.add(d);
			date.addItem(i == 0 ? "Today" : i == 1 ? "Tomorrow" : d.format(DAY));
		}
		activity.setSelectedIndex(0);
		size.setSelectedItem(4);
		for (JTextField f : new JTextField[] {from, until, hint, note}) f.setText("");
		discord.setSelected(true);
		error.setVisible(false);
		render();
	}

	private void renderForm()
	{
		shell.setHeader("New listing", "Times are in " + TsgHubFormat.zoneName(ZonedDateTime.now()), true, false);
		shell.page.add(field("Activity", fitHeight(activity)));
		shell.page.add(field("Day", fitHeight(date)));
		JPanel range = panel(new GridLayout(1, 2, 4, 0));
		range.add(from);
		range.add(until);
		shell.page.add(field("Time", fitHeight(range)));
		shell.page.add(field("Team size", fitHeight(size)));
		shell.page.add(field("Hint", fitHeight(hint)));
		shell.page.add(field("Note", fitHeight(note)));
		shell.page.add(fitHeight(discord));
		addGap(shell.page, GAP_S, error);
		JPanel buttons = panel(new GridLayout(1, 2, 4, 0));
		buttons.add(onClick(button("Cancel"), this::back));
		buttons.add(onClick(primaryButton("Post"), this::submit));
		addGap(shell.page, GAP_S, fitHeight(buttons));
	}

	private void submit()
	{
		String name = String.valueOf(activity.getEditor().getItem()).trim();
		String problem = name.isEmpty() ? "Pick an activity." : from.getText().trim().isEmpty() ? "When are you free?" : null;
		if (problem != null)
		{
			failed(problem);
			return;
		}
		String when = from.getText().trim() + (until.getText().trim().isEmpty() ? "" : " to " + until.getText().trim());
		JsonObject body = obj("activity", name, "when", when, "date", dates.get(Math.max(0, date.getSelectedIndex())).toString(),
			"size", size.getSelectedItem(), "hint", hint.getText().trim(), "note", note.getText().trim(), "discord", discord.isSelected());
		plugin.lfg().create(body, failure -> plugin.ui(s -> {
			if (failure != null) failed(failure);
			else
			{
				creating = false;
				render();
			}
		}));
	}

	private JLabel countBadge(JsonObject l)
	{
		int in = integer(l, "in", 0), max = integer(l, "size", 0);
		return badge(in + "/" + max, in >= max ? SUCCESS : ACCENT);
	}

	private static String statusName(String status)
	{
		return "maybe".equals(status) ? "Maybe" : "wait".equals(status) ? "Waitlisted" : "You're in";
	}

	private static Instant start(JsonObject l)
	{
		return Instant.ofEpochMilli(longValue(l, "start", 0));
	}

	private static Instant end(JsonObject l)
	{
		long until = longValue(l, "until", 0);
		return until > 0 ? Instant.ofEpochMilli(until) : start(l).plus(Duration.ofHours(2));
	}

	private static String times(JsonObject l, Instant now)
	{
		ZoneId zone = ZoneId.systemDefault();
		ZonedDateTime from = start(l).atZone(zone);
		if (longValue(l, "until", 0) == 0) return TsgHubFormat.clock(from, true) + " " + TsgHubFormat.zoneName(from);
		ZonedDateTime to = end(l).atZone(zone);
		return TsgHubFormat.clock(from, from.getHour() < 12 != to.getHour() < 12) + "-" + TsgHubFormat.clock(to, true) + " " + TsgHubFormat.zoneName(to);
	}

	private static String dayName(Instant start, Instant now)
	{
		LocalDate day = start.atZone(ZoneId.systemDefault()).toLocalDate();
		LocalDate today = now.atZone(ZoneId.systemDefault()).toLocalDate();
		return day.isBefore(today.plusDays(1)) ? "Today" : day.equals(today.plusDays(1)) ? "Tomorrow" : day.format(DAY);
	}
}
