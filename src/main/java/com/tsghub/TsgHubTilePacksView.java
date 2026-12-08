package com.tsghub;

import com.google.gson.*;
import com.tsghub.TsgHubSidebarPanel.*;
import java.awt.*;
import java.awt.datatransfer.*;
import javax.swing.*;
import static com.tsghub.TsgHubHtml.*;
import static com.tsghub.TsgHubIcons.*;
import static com.tsghub.TsgHubJson.*;
import static com.tsghub.TsgHubTheme.*;
import static com.tsghub.TsgHubUi.*;

final class TsgHubTilePacksView
{
	private final TsgHubPlugin plugin;
	private final TsgHubSidebarPanel shell;
	private final JTextField search = new JTextField();
	private final JPanel list = stack();
	private final JTextField name = new JTextField();
	private final JTextField note = new JTextField();
	private final JTextField link = new JTextField();
	private final JLabel tilesStatus = caption("No tiles pasted yet");
	private final JLabel formError = label("", ERROR, smallFont());
	private JsonArray tiles;
	private boolean adding;

	TsgHubTilePacksView(TsgHubPlugin plugin, TsgHubSidebarPanel shell)
	{
		this.plugin = plugin;
		this.shell = shell;
		placeholder(search, "Search packs");
		onTextChange(search, this::renderList);
		placeholder(name, "Name, e.g. Vorkath safespots");
		placeholder(note, "Note (optional)");
		placeholder(link, "Guide link (optional)");
	}

	void showTilePacks()
	{
		adding = false;
		shell.setView(View.TILEPACKS);
		render();
		plugin.tilePacks().load();
	}

	void render()
	{
		if (shell.view != View.TILEPACKS) return;
		shell.setHeader("Tile packs", adding ? "Share a pack" : "Shared ground markers", true, !adding);
		shell.page.removeAll();
		if (adding) renderForm();
		else
		{
			shell.page.add(fitHeight(onClick(primaryButton("Add pack"), () -> {
				adding = true;
				tiles = null;
				name.setText("");
				note.setText("");
				link.setText("");
				tilesStatus.setText("No tiles pasted yet");
				formError.setVisible(false);
				render();
			})));
			addGap(shell.page, GAP_M, fitHeight(search));
			shell.page.add(gap(GAP_S));
			shell.page.add(list);
			renderList();
		}
		shell.refreshPage();
	}

	private void renderList()
	{
		list.removeAll();
		JsonArray packs = plugin.tilePacks().packs();
		String query = search.getText().trim().toLowerCase();
		if (packs == null) list.add(caption("Loading tile packs..."));
		else if (packs.size() == 0) list.add(errorPanel("No tile packs yet", "Mark tiles with RuneLite's Ground Markers, export them from the world map orb, then add them here."));
		for (JsonObject pack : objects(packs == null ? new JsonArray() : packs))
		{
			if ((str(pack, "name") + " " + str(pack, "author")).toLowerCase().contains(query)) addCard(list, packCard(pack));
		}
		refresh(list);
	}

	private JPanel packCard(JsonObject pack)
	{
		String id = str(pack, "id");
		JCheckBox show = plain(new JCheckBox(), TEXT);
		show.setSelected(plugin.tilePacks().enabled(id));
		show.setToolTipText("Show these tiles in game");
		show.addActionListener(e -> plugin.tilePacks().toggle(id, show.isSelected()));
		JPanel lines = stack();
		lines.add(row(shrinkable(boldLabel(str(pack, "name"))), show));
		lines.add(cardNote(str(pack, "author") + " · " + integer(pack, "tileCount", 0) + " tiles"));
		if (!str(pack, "note").isEmpty()) lines.add(cardNote(str(pack, "note")));
		JPanel actions = row();
		if (!str(pack, "link").isEmpty()) actions.add(linkedHtml("<a href=\"" + escape(str(pack, "link")) + "\">Guide</a>", ACCENT, smallFont(), CARD_TEXT_W), BorderLayout.WEST);
		if (bool(pack, "own") || plugin.isAdmin())
		{
			JButton delete = onClick(iconButton(hover("trash", ERROR), "Delete pack"), () -> {
				if (confirm(shell, "Delete tile pack", "Delete \"" + str(pack, "name") + "\" for everyone?", "Delete", true)) plugin.tilePacks().delete(id);
			});
			actions.add(delete, BorderLayout.EAST);
		}
		if (actions.getComponentCount() > 0) lines.add(actions);
		JPanel card = card();
		card.add(fillWidth(lines), BorderLayout.CENTER);
		return fitHeight(card);
	}

	private void renderForm()
	{
		shell.page.add(field("Name", fitHeight(name)));
		shell.page.add(field("Note", fitHeight(note)));
		shell.page.add(field("Guide link", fitHeight(link)));
		shell.page.add(fitHeight(onClick(button("Paste tiles"), this::paste)));
		addGap(shell.page, GAP_S, tilesStatus);
		shell.page.add(hint("Mark tiles with RuneLite's Ground Markers, right-click the world map orb and export them, then paste."));
		addGap(shell.page, GAP_S, formError);
		JPanel buttons = panel(new GridLayout(1, 2, 4, 0));
		buttons.add(onClick(button("Cancel"), () -> {
			adding = false;
			render();
		}));
		buttons.add(onClick(primaryButton("Share"), this::submit));
		addGap(shell.page, GAP_S, fitHeight(buttons));
	}

	private void paste()
	{
		String text = "";
		try { text = (String) Toolkit.getDefaultToolkit().getSystemClipboard().getData(DataFlavor.stringFlavor); }
		catch (Exception ignored) { }
		tiles = plugin.tilePacks().parseTiles(text);
		tilesStatus.setText(tiles == null ? "That isn't a Ground Markers export (1 to " + TsgHubTilePacks.MAX_TILES + " tiles)." : tiles.size() + " tiles ready");
		tilesStatus.setForeground(tiles == null ? ERROR : SUCCESS);
	}

	private void submit()
	{
		String error = name.getText().trim().isEmpty() ? "Give the pack a name." : tiles == null ? "Paste your tiles first." : null;
		if (error != null)
		{
			showError(formError, error, TEXT_W);
			return;
		}
		formError.setVisible(false);
		plugin.tilePacks().create(name.getText().trim(), note.getText().trim(), link.getText().trim(), tiles, failure -> plugin.ui(s -> {
			if (failure != null) showError(formError, failure, TEXT_W);
			else
			{
				adding = false;
				render();
			}
		}));
	}
}
