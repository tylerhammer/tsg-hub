package com.tsghub;

import com.google.gson.*;
import com.tsghub.TsgHubSidebarPanel.*;
import java.awt.*;
import java.time.*;
import java.time.format.*;
import java.util.*;
import java.util.List;
import java.util.function.*;
import javax.swing.*;
import net.runelite.client.util.LinkBrowser;
import static com.tsghub.TsgHubIcons.*;
import static com.tsghub.TsgHubJson.*;
import static com.tsghub.TsgHubTheme.*;
import static com.tsghub.TsgHubUi.*;

final class TsgHubLfgView
{
	private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH);
	private static final String UNDECIDED = TsgHubLfg.ACTIVITIES.get(0);
	private static final String START_HINT = "Start group moves the roster into your party, or makes one. It starts on its own at the listed time.";
	private final TsgHubPlugin plugin;
	private final TsgHubSidebarPanel shell;
	private final JComboBox<String> activity = new JComboBox<>(TsgHubLfg.ACTIVITIES.toArray(new String[0]));
	private final JTextField title = new JTextField();
	private final JComboBox<String> date = new JComboBox<>();
	private final JTextField from = new JTextField();
	private final JTextField until = new JTextField();
	private final JTextField hint = new JTextField();
	private final JTextField upFor = new JTextField();
	private final JTextArea note = new JTextArea(3, 1);
	private final JCheckBox weekly = plain(new JCheckBox("Repeat weekly"), TEXT);
	private final JCheckBox discord = plain(new JCheckBox("Post to #lfg on Discord", true), TEXT);
	private final JLabel error = label("", ERROR, smallFont());
	private final List<LocalDate> dates = new ArrayList<>();
	private int size = 4;
	private String open;
	private String editing;
	private boolean creating;
	private boolean freeMode;

	TsgHubLfgView(TsgHubPlugin plugin, TsgHubSidebarPanel shell)
	{
		this.plugin = plugin;
		this.shell = shell;
		placeholder(title, "Title (optional)");
		placeholder(from, "6pm");
		placeholder(until, "9pm");
		placeholder(hint, "300 invo, learners ok");
		placeholder(upFor, "Anything");
		note.setLineWrap(true);
		note.setWrapStyleWord(true);
		note.setFont(from.getFont());
		note.setBackground(from.getBackground());
		note.setForeground(from.getForeground());
		note.setCaretColor(from.getCaretColor());
		note.setBorder(from.getBorder());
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
		int tonight = freeToday();
		if (all == null || all.size() == 0 && tonight == 0) return "";
		return all.size() + " open" + (tonight > 0 ? ", " + tonight + " free" : "");
	}

	boolean back()
	{
		if (open == null && !creating) return false;
		if (creating && editing != null) open = editing;
		else open = null;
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

	private static ZoneId zone()
	{
		return ZoneId.systemDefault();
	}

	private static LocalDate today()
	{
		return TsgHubFormat.clock.instant().atZone(zone()).toLocalDate();
	}

	private static LocalDate dayOf(JsonObject o)
	{
		return start(o).atZone(zone()).toLocalDate();
	}

	private int freeToday()
	{
		int n = 0;
		for (JsonObject f : objects(plugin.lfg().free())) if (!dayOf(f).isAfter(today())) n++;
		return n;
	}

	private void renderList()
	{
		open = null;
		int count = listings().size(), tonight = freeToday();
		String sub = count + " open" + (tonight > 0 ? ", " + tonight + " free tonight" : "");
		shell.setHeader("Group finder", plugin.lfg().listings() == null ? "Loading..." : count + tonight == 0 ? "Plan group content" : sub, true, true);
		if (plugin.lfg().listings() == null)
		{
			shell.page.add(caption("Loading listings..."));
			return;
		}
		Instant now = TsgHubFormat.clock.instant();
		List<JsonObject> soon = new ArrayList<>(), later = new ArrayList<>(), freeNow = new ArrayList<>(), freeLater = new ArrayList<>();
		for (JsonObject l : objects(listings())) (dayOf(l).isAfter(today()) ? later : soon).add(l);
		for (JsonObject f : objects(plugin.lfg().free())) (dayOf(f).isAfter(today()) ? freeLater : freeNow).add(f);
		if (count + plugin.lfg().free().size() == 0) shell.page.add(errorPanel("Nothing planned yet", "Post a listing, or say when you're free so others can plan around you."));
		section("Tonight", soon, l -> listCard(l, now));
		section("Free tonight", freeNow, this::freeCard);
		section("This week", later, l -> weekCard(l, now));
		section("Free later", freeLater, this::freeCard);
		JPanel buttons = panel(new GridLayout(1, 2, 4, 0));
		buttons.add(onClick(primaryButton("New listing"), () -> startForm(false, null, null)));
		JsonObject mine = myFree();
		buttons.add(onClick(button(mine == null ? "I'm free" : "Update free"), () -> startForm(true, null, mine)));
		addGap(shell.page, GAP_M, fitHeight(buttons));
		addGap(shell.page, GAP_S, error);
		error.setVisible(false);
		addGap(shell.page, GAP_S, hint("Times are in your timezone (" + zoneName() + "). Listings show here and in #lfg on Discord."));
	}

	private JsonObject myFree()
	{
		for (JsonObject f : objects(plugin.lfg().free())) if (bool(f, "you")) return f;
		return null;
	}

	private void section(String heading, List<JsonObject> items, Function<JsonObject, JComponent> card)
	{
		if (items.isEmpty()) return;
		shell.page.add(listHeading(heading, shell.page.getComponentCount() == 0, null));
		for (JsonObject item : items) addCard(shell.page, card.apply(item));
	}

	private JPanel listCard(JsonObject l, Instant now)
	{
		String you = str(l, "you");
		boolean in = you.equals("in"), hosting = bool(l, "hosting");
		JPanel lines = stack();
		lines.add(row(shrinkable(boldLabel(str(l, "name"))), badge(integer(l, "in", 0) + "/" + integer(l, "size", 0), in ? SUCCESS : MUTED)));
		lines.add(row(shrinkable(label(range(l), ACCENT, smallFont())), label(relative(l, now), in ? SUCCESS : MUTED, smallFont())));
		lines.add(label(names(l), in ? TEXT : MUTED, smallFont()));
		JPanel tags = chips(str(l, "hint"));
		JLabel status = label(you.isEmpty() || hosting ? "" : statusName(you), in ? SUCCESS : WARNING, smallFont());
		if (tags.getComponentCount() > 0 || !status.getText().isEmpty()) addGap(lines, GAP_XS, row(tags, status));
		if (you.isEmpty() && !hosting)
		{
			JPanel buttons = panel(new GridLayout(1, 2, 4, 0));
			buttons.add(onClick(primaryButton("I'm in"), () -> plugin.lfg().rsvp(str(l, "id"), "in", this::failed)));
			buttons.add(onClick(button("Maybe"), () -> plugin.lfg().rsvp(str(l, "id"), "maybe", this::failed)));
			addGap(lines, GAP_S, buttons);
		}
		return openable(l, lines);
	}

	private JPanel weekCard(JsonObject l, Instant now)
	{
		ZonedDateTime at = start(l).atZone(zone());
		JPanel chip = stack();
		chip.add(label(at.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.ENGLISH).toUpperCase(), ACCENT, smallFont()));
		chip.add(boldLabel(String.valueOf(at.getDayOfMonth())));
		chip.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, BORDER), BorderFactory.createEmptyBorder(0, 0, 0, 8)));
		int waiting = 0;
		for (JsonObject e : objects(array(l, "roster"))) if ("wait".equals(str(e, "status"))) waiting++;
		boolean full = integer(l, "in", 0) >= integer(l, "size", 0);
		JLabel count = label(full ? "Full" + (waiting > 0 ? ", " + waiting + " waiting" : "") : integer(l, "in", 0) + "/" + integer(l, "size", 0), full ? WARNING : MUTED, smallFont());
		JPanel lines = stack();
		lines.add(row(shrinkable(boldLabel(str(l, "name"))), count));
		lines.add(row(shrinkable(label(TsgHubLfg.when(l), ACCENT, smallFont())), label(bool(l, "weekly") ? "Weekly" : str(l, "host"), MUTED, smallFont())));
		JPanel body = panel(new BorderLayout(8, 0));
		body.add(chip, BorderLayout.WEST);
		body.add(lines, BorderLayout.CENTER);
		return openable(l, body);
	}

	private JPanel openable(JsonObject l, JComponent content)
	{
		JPanel card = card();
		card.add(fillWidth(content), BorderLayout.CENTER);
		if (bool(l, "hosting")) highlightSelf(card);
		clickable(card, () -> {
			open = str(l, "id");
			render();
		});
		return fitHeight(card);
	}

	private JPanel freeCard(JsonObject f)
	{
		boolean you = bool(f, "you");
		JLabel dot = new JLabel(icon("dot", bool(f, "online") ? SUCCESS : DIM, 8));
		JButton action = you ? onClick(button("Remove"), this::removeFree) : onClick(button("Plan"), () -> startForm(false, null, f));
		JPanel top = panel(new BorderLayout(6, 0));
		top.add(dot, BorderLayout.WEST);
		top.add(shrinkable(boldLabel(str(f, "name"))), BorderLayout.CENTER);
		top.add(action, BorderLayout.EAST);
		String day = dayOf(f).isAfter(today()) ? dayName(dayOf(f)) + ", " : "";
		JPanel lines = stack();
		lines.add(top);
		lines.add(row(shrinkable(label(day + range(f), ACCENT, smallFont())), label(str(f, "upFor").isEmpty() ? "Anything" : str(f, "upFor"), MUTED, smallFont())));
		JPanel card = card();
		card.add(fillWidth(lines), BorderLayout.CENTER);
		if (you) highlightSelf(card);
		return fitHeight(card);
	}

	private void renderDetail(JsonObject l)
	{
		Instant now = TsgHubFormat.clock.instant();
		boolean hosting = bool(l, "hosting");
		shell.setHeader(str(l, "name"), "Posted by " + str(l, "host") + ("discord".equals(str(l, "via")) ? " on Discord" : " in game"), true, true);
		JPanel top = stack();
		top.add(row(shrinkable(boldLabel(dayName(dayOf(l)))), label(relative(l, now), "in".equals(str(l, "you")) ? SUCCESS : MUTED, smallFont())));
		if (!str(l, "title").isEmpty() && !UNDECIDED.equals(str(l, "activity"))) top.add(label(str(l, "activity"), MUTED, smallFont()));
		top.add(label(range(l) + (bool(l, "weekly") ? " · Weekly" : ""), ACCENT, smallFont()));
		JPanel tags = chips(str(l, "hint"));
		if (tags.getComponentCount() > 0) addGap(top, GAP_XS, tags);
		if (!str(l, "note").isEmpty()) addGap(top, GAP_XS, wrapped(str(l, "note"), TEXT, smallFont(), CARD_TEXT_W));
		JPanel card = card();
		card.add(fillWidth(top), BorderLayout.CENTER);
		addCard(shell.page, fitHeight(card));
		roster(l, "in", "In", integer(l, "in", 0) + "/" + integer(l, "size", 0));
		roster(l, "maybe", "Maybe", "");
		roster(l, "wait", "Waitlist", "");
		if (!str(l, "party").isEmpty())
		{
			JPanel party = stack();
			party.add(row(shrinkable(label("Party passphrase", MUTED, smallFont())), boldLabel(str(l, "party"))));
			if (!plugin.groups().isGroupParty(str(l, "party")))
				addGap(party, GAP_S, fitHeight(onClick(primaryButton("Join party"), () -> plugin.groups().join(str(l, "groupId")))));
			JPanel box = card();
			box.add(fillWidth(party), BorderLayout.CENTER);
			addCard(shell.page, fitHeight(box));
		}
		String voice = str(l, "voice");
		if (voice.startsWith("https://discord.com/channels/"))
			addGap(shell.page, GAP_S, fitHeight(onClick(button("Open voice"), () -> LinkBrowser.browse(voice))));
		if (hosting) renderHost(l);
		else
		{
			String you = str(l, "you");
			int chosen = you.equals("in") || you.equals("wait") ? 0 : you.equals("maybe") ? 1 : -1;
			shell.page.add(listHeading("You", false, null));
			shell.page.add(fitHeight(segmented(new String[] {"I'm in", "Maybe"}, chosen, CHAT_SUCCESS, SUCCESS, i ->
				plugin.lfg().rsvp(str(l, "id"), i == chosen ? "" : i == 0 ? "in" : "maybe", this::failed))));
			addGap(shell.page, GAP_S, hint(chosen < 0 ? "Join here or on Discord." : "Click your choice again to leave."));
			if ("in".equals(you) && str(l, "party").isEmpty())
			{
				addGap(shell.page, GAP_M, fitHeight(onClick(button("Start group"), () -> plugin.lfg().start(l, this::failed))));
				addGap(shell.page, GAP_S, hint(START_HINT));
			}
		}
		addGap(shell.page, GAP_S, error);
		error.setVisible(false);
	}

	private void renderHost(JsonObject l)
	{
		shell.page.add(gap(GAP_M));
		if (str(l, "party").isEmpty()) shell.page.add(fitHeight(onClick(primaryButton("Start group"), () -> plugin.lfg().start(l, this::failed))));
		JPanel buttons = panel(new GridLayout(1, 2, 4, 0));
		buttons.add(onClick(button("Edit"), () -> startForm(false, l, null)));
		buttons.add(onClick(dangerButton("Cancel"), () -> {
			if (confirm(shell, "Cancel listing", "Cancel " + str(l, "name") + " for everyone?", "Cancel listing", true)) plugin.lfg().cancel(str(l, "id"), this::failed);
		}));
		addGap(shell.page, GAP_S, fitHeight(buttons));
		addGap(shell.page, GAP_S, hint(str(l, "party").isEmpty() ? START_HINT : "The roster has the passphrase."));
	}

	private void failed(String message)
	{
		plugin.ui(s -> showError(error, message, TEXT_W));
	}

	private void roster(JsonObject l, String status, String heading, String count)
	{
		List<JsonObject> people = new ArrayList<>();
		for (JsonObject e : objects(array(l, "roster"))) if (status.equals(str(e, "status"))) people.add(e);
		if (people.isEmpty()) return;
		JPanel top = row(caption(heading.toUpperCase()), label(count, SUCCESS, smallFont()));
		top.setBorder(BorderFactory.createEmptyBorder(6, 2, 4, 0));
		shell.page.add(fitHeight(top));
		JPanel list = stack();
		for (JsonObject e : people)
		{
			boolean discordUser = "discord".equals(str(e, "via"));
			JLabel source = discordUser ? new JLabel(icon("discord", DISCORD, 12)) : label("RS", WARNING, boldFont().deriveFont(10f));
			source.setPreferredSize(new Dimension(14, source.getPreferredSize().height));
			source.setToolTipText(discordUser ? "Joined on Discord" : "Joined in game");
			JPanel name = inline();
			((FlowLayout) name.getLayout()).setAlignment(FlowLayout.LEFT);
			name.add(label(str(e, "name"), TEXT, smallFont()));
			if (bool(e, "host")) inline(name, label("host", WARNING, smallFont()));
			JPanel row = row();
			row.add(source, BorderLayout.WEST);
			row.add(name, BorderLayout.CENTER);
			if (e.has("kc")) row.add(label(String.format("%,d KC", longValue(e, "kc", 0)), MUTED, smallFont()), BorderLayout.EAST);
			JPanel card = card();
			card.add(row, BorderLayout.CENTER);
			if (bool(e, "you")) highlightSelf(card);
			list.add(fitHeight(card));
			list.add(gap(GAP_XS));
		}
		shell.page.add(list);
	}

	private JPanel segmented(String[] labels, int chosen, Color fill, Color text, IntConsumer click)
	{
		JPanel bar = panel(new GridLayout(1, labels.length, 4, 0));
		bar.setOpaque(true);
		bar.setBackground(SLOT);
		bar.setBorder(BorderFactory.createEmptyBorder(3, 3, 3, 3));
		for (int i = 0; i < labels.length; i++)
		{
			int index = i;
			JButton b = onClick(button(labels[i]), () -> click.accept(index));
			b.setBackground(i == chosen ? fill : SLOT);
			b.setForeground(i == chosen ? text : MUTED);
			bar.add(b);
		}
		return bar;
	}

	private void startForm(boolean free, JsonObject listing, JsonObject plan)
	{
		creating = true;
		freeMode = free;
		editing = listing == null ? null : str(listing, "id");
		dates.clear();
		date.removeAllItems();
		for (int i = 0; i < 14; i++)
		{
			LocalDate d = today().plusDays(i);
			dates.add(d);
			date.addItem((i == 0 ? "Today, " : i == 1 ? "Tomorrow, " : "") + d.format(DAY));
		}
		JsonObject from = listing != null ? listing : plan;
		activity.setSelectedIndex(0);
		for (JTextField f : new JTextField[] {title, this.from, until, hint, upFor}) f.setText("");
		note.setText("");
		size = 4;
		weekly.setSelected(false);
		discord.setSelected(true);
		if (from != null)
		{
			date.setSelectedIndex(Math.max(0, Math.min(13, (int) (dayOf(from).toEpochDay() - today().toEpochDay()))));
			this.from.setText(TsgHubLfg.when(from));
			if (from.has("until")) until.setText(TsgHubFormat.clock(Instant.ofEpochMilli(longValue(from, "until", 0)).atZone(zone()), true));
			String wanted = listing != null ? str(listing, "activity") : str(plan, "upFor");
			for (String a : TsgHubLfg.ACTIVITIES) if (a.equalsIgnoreCase(wanted)) activity.setSelectedItem(a);
			if (plan != null && bool(plan, "you")) upFor.setText(str(plan, "upFor"));
		}
		if (listing != null)
		{
			title.setText(str(listing, "title"));
			hint.setText(str(listing, "hint"));
			note.setText(str(listing, "note"));
			size = integer(listing, "size", 4);
			weekly.setSelected(bool(listing, "weekly"));
		}
		error.setVisible(false);
		render();
	}

	private void renderForm()
	{
		shell.setHeader(editing != null ? "Edit listing" : freeMode ? "I'm free" : "New listing", freeMode ? "Let others plan around you" : "Plan group content", true, false);
		if (editing == null)
		{
			shell.page.add(fitHeight(segmented(new String[] {"Activity", "Just free"}, freeMode ? 1 : 0, ACCENT_STRONG, Color.WHITE, i -> {
				freeMode = i == 1;
				render();
			})));
			shell.page.add(gap(GAP_M));
		}
		if (!freeMode)
		{
			shell.page.add(field("Activity", fitHeight(activity)));
			shell.page.add(field("Title", fitHeight(title)));
		}
		shell.page.add(field("Day", fitHeight(date)));
		JPanel times = panel(new GridLayout(1, 2, 4, 0));
		times.add(field("From", fitHeight(from)));
		times.add(field(freeMode ? "Free until" : "Until", fitHeight(until)));
		shell.page.add(fitHeight(times));
		if (freeMode) shell.page.add(field("Up for", fitHeight(upFor)));
		else
		{
			JLabel count = boldLabel(String.valueOf(size));
			JPanel stepper = inline();
			stepper.add(onClick(button("-"), () -> count.setText(String.valueOf(size = Math.max(2, size - 1)))));
			inline(stepper, count);
			inline(stepper, onClick(button("+"), () -> count.setText(String.valueOf(size = Math.min(10, size + 1)))));
			addGap(shell.page, GAP_S, fitHeight(row(label("Team size", MUTED, smallFont()), stepper)));
			shell.page.add(field("Requirements hint", fitHeight(hint)));
			shell.page.add(field("Note", fitHeight(note)));
			shell.page.add(fitHeight(weekly));
			if (editing == null) shell.page.add(fitHeight(discord));
		}
		addGap(shell.page, GAP_S, error);
		String action = editing != null ? "Save" : freeMode ? "Post free time" : "Post listing";
		addGap(shell.page, GAP_S, fitHeight(onClick(primaryButton(action), this::submit)));
		if (freeMode && editing == null && myFree() != null) addGap(shell.page, GAP_S, fitHeight(onClick(dangerButton("Remove free time"), this::removeFree)));
		addGap(shell.page, GAP_S, hint("Times are in your timezone (" + zoneName() + "). Discord shows them in each reader's own timezone."));
	}

	private void removeFree()
	{
		plugin.lfg().clearFree(failure -> plugin.ui(s -> {
			if (failure != null) failed(failure);
			else
			{
				creating = false;
				render();
			}
		}));
	}

	private void submit()
	{
		if (from.getText().trim().isEmpty())
		{
			failed("When are you free?");
			return;
		}
		String when = from.getText().trim() + (until.getText().trim().isEmpty() ? "" : " to " + until.getText().trim());
		String day = dates.get(Math.max(0, date.getSelectedIndex())).toString();
		Consumer<String> done = failure -> plugin.ui(s -> {
			if (failure != null) failed(failure);
			else
			{
				creating = false;
				open = editing;
				render();
			}
		});
		if (freeMode)
		{
			plugin.lfg().setFree(obj("when", when, "date", day, "upFor", upFor.getText().trim()), done);
			return;
		}
		JsonObject body = obj("activity", activity.getSelectedItem(), "title", title.getText().trim(), "when", when, "date", day,
			"size", size, "hint", hint.getText().trim(), "note", note.getText().trim(), "weekly", weekly.isSelected());
		if (editing != null) plugin.lfg().edit(editing, body, done);
		else
		{
			body.addProperty("discord", discord.isSelected());
			plugin.lfg().create(body, done);
		}
	}

	private static JPanel chips(String text)
	{
		JPanel tags = inline();
		((FlowLayout) tags.getLayout()).setAlignment(FlowLayout.LEFT);
		int i = 0;
		for (String part : text.split(","))
			if (!part.trim().isEmpty()) inline(tags, badge(part.trim(), i++ == 0 ? WARNING : MUTED));
		return tags;
	}

	private static String names(JsonObject l)
	{
		List<String> names = new ArrayList<>();
		for (JsonObject e : objects(array(l, "roster"))) if ("in".equals(str(e, "status"))) names.add(str(e, "name"));
		return String.join(", ", names);
	}

	private static String statusName(String status)
	{
		return "maybe".equals(status) ? "Maybe" : "wait".equals(status) ? "Waitlisted" : "You're in";
	}

	private static Instant start(JsonObject o)
	{
		return Instant.ofEpochMilli(longValue(o, "start", 0));
	}

	private static String range(JsonObject o)
	{
		String text = TsgHubLfg.when(o);
		return o.has("until") ? text + " to " + TsgHubFormat.clock(Instant.ofEpochMilli(longValue(o, "until", 0)).atZone(zone()), true) : text;
	}

	private static String relative(JsonObject l, Instant now)
	{
		return now.isBefore(start(l)) ? "in " + TsgHubFormat.span(Duration.between(now, start(l))) : "now";
	}

	private static String dayName(LocalDate day)
	{
		return day.equals(today()) ? "Today" : day.equals(today().plusDays(1)) ? "Tomorrow" : day.format(DAY);
	}

	private static String zoneName()
	{
		return TsgHubFormat.zoneName(ZonedDateTime.now(zone()));
	}
}
