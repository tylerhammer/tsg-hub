<div align="center">

# TSG Hub

**Clan events for TypeShii Gaming, right in your RuneLite sidebar.**

Join a bingo team, climb the Skill of the Week leaderboard, find a raid party, and let the plugin track your progress while you play.

[Getting started](#getting-started) · [Features](#features) · [Discord](#link-your-discord) · [Admins](#for-admins) · [Privacy](#privacy)

<img src="docs/images/hero.png" width="820" alt="TSG Hub sidebar: clan events, a live bingo board, and clan parties">

</div>

> **Members only.** TSG Hub only works for members of the **TSGaming** clan. Anyone else sees a members-only message, and nothing is sent.

## Getting started

1. Install **TSG Hub** from the Plugin Hub.
2. Log in to a character in the TSGaming clan and open the TSG Hub sidebar.
3. Click **Enable sharing**. Nothing is sent until you do.
4. Pick an event. For bingo, enter the team code an admin gave you, or [sign up](#sign-up-without-a-team) if the bingo takes sign-ups. Your team is fixed once you join.

<table align="center"><tr><td align="center" valign="top"><img src="docs/images/home.png" width="260" alt="TSG Hub home with the live event card and a row for each section"><br><sub>Home</sub></td><td align="center" valign="top"><img src="docs/images/events.png" width="260" alt="Live and upcoming events"><br><sub>Events</sub></td></tr></table>

**Disconnect from event** on the **Team** tab stops tracking on this device. Your team keeps its progress, and you can rejoin with the same code.

## Features

| Feature | What it does |
|---|---|
| 🎯 **[Bingo](#bingo)** | Team boards on a bingo card that update automatically from kills, drops, raids and collection log unlocks, with a dauber stamp when you finish a tile |
| 🏆 **[Competitions](#competitions-and-custom-events)** | Skill of the Week and Boss of the Week leaderboards you join with one click |
| 📣 **[Custom events](#competitions-and-custom-events)** | Drop parties, clan trips and more, announced with the time, world and location |
| 💰 **Prizes** | Optional GP prizes for 1st, 2nd and 3rd place |
| ⚔️ **[Clan parties](#clan-parties)** | Raids, bossing and skilling. One-click join, no passphrase, live health, prayer, gear, inventory and skills |
| 👥 **[Members](#members)** | Which clanmates are online, their world, area and what they're doing |
| 💎 **[Drops](#drops)** | The clan's big drops, raid loot, pets and collection log items, so you can catch up |
| 🏅 **[Records](#records)** | The clan's top kill counts and fastest PBs for every boss and raid, clue scroll counts and raid dry streaks |
| 🧭 **[Tile packs](#tile-packs)** | Ground marker packs clanmates share, such as boss safespots, that you can turn on in game |
| 📰 **[News](#news)** | Announcements from the admins, in the sidebar, your chatbox and on screen |
| 📌 **[Split view](#split-view)** | Pin Members, Parties or Drops below the main view |
| 🔗 **[Discord linking](#link-your-discord)** | Link your RuneScape account to the clan Discord |
| 🛠️ **[Admin tools](#for-admins)** | One click to the admin site, plus member notes and warnings in the sidebar |

---

## Bingo

Your team's board opens straight from the sidebar. The header shows your team's rank, points and tasks done, plus the prize for each place. Board bingos show your tasks as a bingo card: each tile shows the task's item icon, boss or raid icon, or name, a progress strip, and a tick once it's done. Finished rows, columns and diagonals light up gold, and the line count shows above the card. If the admins set line bonuses, each finished line also adds bonus points to your team's score: a fixed bonus, a hidden random one revealed when you finish the line, or both. The rule shows under the card. Click a tile to see its task details, submit proof, or check who contributed.

When you complete a tile, your board pops up in the middle of the game screen and a bingo dauber slams a red ink dot onto the tile, with a splash, a flash and its points floating up. If that tile finishes a line, a gold wave ripples across the line tile by tile, a gold strike runs through it, and a **BINGO!** stamp lands with the line bonus. Only the player who completed the tile sees it, so teammates aren't interrupted mid-fight. It never plays in the Wilderness, a PvP area or a PvP world; it waits until you're back somewhere safe. It comes with sound: the dauber thunk, a rising note for each tile in the line, and a slam for the BINGO! stamp. If you finish several tiles at once, it stamps up to three, favouring ones that finish a line, and counts the rest. Click the board to skip it. Under **Bingo** in the plugin settings, turn it off with **Tile reveal animation**, mute it with **Reveal sounds**, or set **Reveal volume**.

**Show board on screen** puts your team's board in the game view (hold Alt and drag to move it). Click a tile to flip it over and see its task, progress and points; it flips back after a few seconds, or when you click it again. Tiles there flip over as they complete too.

Switch to **List** to see every task as a card instead, with its points, a progress bar, and who contributed what. Open tasks sort first; tick **Hide completed** to focus on what's left.

Some bingos are task lists instead of boards. They show just the list, with no card, lines or dauber stamp; completing a task posts the usual chat message.

**Scores** ranks every team and shows completed lines and bonus points, and **Team** lists your teammates. The board updates live while it's open.

**Claim a tile** to tell your team you're going for it: right-click an open task and pick **Claim tile**, with an optional note such as "doing it tonight" (up to 100 characters). Each task shows who on your team has claimed it, and hovering it shows their notes. Tiles you've claimed are highlighted. Right-click again to **Change note** or **Drop claim**. Several teammates can claim the same tile, and only your team sees your claims. Claims clear when your team completes the tile or you disconnect from the event.

If the admins pick a color for each team, clanmates' names show in their team's color in clan chat and in the sidebar's Members list while the bingo is live. This only changes what you see. Turn it off with **Bingo team colors** under **Chat** in the plugin settings.

When you make progress, a message appears in **your own chatbox only**. When your team finishes a tile, teammates who are online in clan chat get a local alert too. TSG Hub never posts to public or clan chat.

![Daubed tiles and a BINGO! stamp on the board](docs/images/reveal.png)

<table align="center"><tr><td align="center" valign="top"><img src="docs/images/board-tasks.png" width="240" alt="A team's bingo board with progress on each task"><br><sub>Tasks</sub></td><td align="center" valign="top"><img src="docs/images/board-scores.png" width="240" alt="Team scoreboard"><br><sub>Scores</sub></td><td align="center" valign="top"><img src="docs/images/board-team.png" width="240" alt="Team tab listing teammates"><br><sub>Team</sub></td></tr></table>

### Sign up without a team

If an admin turns on sign-ups for a bingo, its page shows **Sign up for a team** with how many members are waiting and when sign-ups close. Add an optional note, such as when you can play (up to 200 characters), and click **Sign up**. While you wait, the bingo shows **Signed up, waiting for a team** with your note; **Edit note** changes it while sign-ups are open, and **Withdraw** takes you out of the pool. When an admin puts you on a team from the admin site, the bingo switches to your team's board, live if you have it open. No team code is needed, and progress only counts once you're on a team. Team codes keep working alongside sign-ups.

### What gets tracked

| Task type | How it's tracked |
|---|---|
| **Boss kills** | The in-game kill count message, or loot drops for bosses without one |
| **Item drops** | Any listed item from NPC loot, matched by RuneLite item ID |
| **Item sets** | Every piece of a set, such as Barrows or Bandos. Teammates can each find different pieces |
| **Any jar / Any boss pet** | Built-in groups, so admins don't have to list every item |
| **Raids** | Chambers of Xeric, Theatre of Blood, Tombs of Amascut and The Fractured Archive completions, per mode. Optionally clan-only; a clan-only completion where the plugin can't see who was in the raid doesn't count |
| **Collection log** | New collection log unlocks count toward set tasks |

Tasks can be **Team** (everyone's progress pools together), **Everyone** (each member reaches the target), or **Solo** (one member does it alone).

## Competitions and custom events

**Skill of the Week** tracks the XP you gain in one skill. **Boss of the Week** counts kills of one boss. Click the event, press join, and play: your gain and rank update as you go.

**Custom events**, like drop parties, show when and where they happen, the host, and an **About** section explaining the event. Press **I'm interested** to let the host know you're coming; it counts alongside members who marked the Discord event Interested. When an admin sets the event's spot, you count as attending once you've spent enough time near it on the event's world (10 minutes within 15 tiles unless the admin changes them), and the event shows **You attended**. Attendance comes from the world map position your own client shares, so it only counts with **Share location and activity** on.

When an admin posts a new event, the home screen's **Events** row counts it as new until you open the list, and your chatbox gets one line about it each session while **Event announcements** is on. With nothing live, the home screen shows the next event under **Coming up**.

The **Events** list splits live and upcoming events, with each one's prize pool. Open an event to see the prize for each place.

Every event shows its start and end in your own time zone, with the zone name (for example "Mon 5 Oct, 7pm AEDT") and how long until it starts or ends. Competitions count gains made between those exact times, wherever you are.

### Event countdown

A small countdown appears on screen when an event is close:

- **Custom events** from 30 minutes before they start until they end (or for 30 minutes after the start if they have no end time), with the world and location.
- **Competitions and bingos you've joined** in the 30 minutes before they start and in their last 24 hours.

It shows the time left and the start or end time in your own time zone. If a custom event is on another world, the card turns amber and shows the world you're on. When several events qualify, custom events come first, then whichever is soonest. Right-click the countdown and pick **Dismiss** to hide that event until you restart RuneLite, and hold Alt and drag to move it. Turn it off or change how early it appears under **Event countdown** in the plugin settings.

<p align="center"><img src="docs/images/competition.png" width="280" alt="Skill of the Week leaderboard"></p>

## Clan parties

The **Parties** section lists every open party in the clan, with its title, world and members. Click one to join, or start your own. A new party is titled by where its members are, like `Theatre of Blood` or `Wilderness lvl 40-42`, until a title is set. The leader can use **Lock party** to stop anyone else joining.

There's no passphrase to share. Once you're in, each member's panel shows their health, prayer, special attack, run energy, gear, inventory, skills and active prayers, live over RuneLite's party connection. Right-click a member to move them up or down your list.

A party closes when its last member leaves. Members drop out after 3 minutes without checking in, or after 30 minutes at the login screen.

<p align="center"><img src="docs/images/parties.png" width="280" alt="Clan party list"></p>

### Boss Defence

After a Defence-draining special attack lands on a boss, like a Dragon warhammer, Elder maul, Bandos godsword, Arclight, Emberlight, Bone dagger or Tonalztics of Ralos, a small label above the boss shows its estimated Defence and how far it has dropped, and an infobox shows the last boss you drained. Once the boss can't be drained further, the label turns gold. On bosses with a Defence floor, like most raid bosses, chat says how many more of that spec it takes to cap the boss (or how much more damage, for a Bandos godsword or Bone dagger), and the label shows the same for the drain weapon you're holding, so nobody wastes an extra spec. Each spec also posts a short line in your chatbox with who used it, whether it hit, and what it lowered, including Magic from a Seercull or Accursed sceptre and the Magic Defence bonus from an Eye of ayak. Specs from party members count too, including members who only use RuneLite's Special Attack Counter. Chambers of Xeric bosses scale with party size and Challenge Mode, and each Ocellus phase has its own Defence. For less clutter, set **Style** to a compact label that only shows the Defence, or to a side panel you can move anywhere on screen. Turn the display, infobox or chat lines off under **Boss Defence** in the plugin settings.

### Loot split

The leader can click **Start loot split** to share the party's raid purples. While it runs, each tradeable purple a member gets from Chambers of Xeric, Theatre of Blood, Tombs of Amascut or The Fractured Archive counts automatically, valued at Grand Exchange prices, and are split evenly between whoever was in the party at the time, so members who join or leave partway only share loot from while they were in it. A raid chest reopened with the same loot counts once. Everyone in the party sees what each member looted and their fair share. When the leader clicks **End split**, a short list of who pays whom shows how to settle up, and **Copy split** copies the summary to paste in chat or Discord.

## Members

The **Members** section lists clanmates who are in clan chat with sharing on. Each row shows their world, area and what they're doing, such as `Mining · Motherlode Mine`, `Vorkath` or `Chambers of Xeric`. Clanmates on your world have their world shown in green. The list is grouped by what people are doing: **Bossing** (bosses, raids and minigames), **Skilling** and **Elsewhere**.

Activity is detected automatically from where you are and the XP you gain.

Anyone in clan chat with sharing on appears in the list. Your area and activity are only shown if you turn on **Share location and activity** under **Sharing** in the plugin settings; otherwise clanmates just see **Online** and your world, the same as clan chat shows. Leave clan chat to hide yourself, and you also drop off the list when you log out.

Online clanmates are listed first, including those in clan chat without TSG Hub, who show just their world. The rest of the clan is listed under **Offline**; tick **Show offline** to expand it. Offline members who use TSG Hub show how long ago they were last online.

Click any member to open their profile: their rank, how long they've been in the clan and who invited them, their local time and previous names, their hours on the hub, active days, events attended and drops posted over the last year, their latest drops, and their full hiscores (skills, bosses and activities). Everyone in the clan sees the same profile; admin notes, warnings and alts are never shown on it.

Hover a clanmate whose clock is on a different time from yours to see their local time and zone, such as `9pm KST`, in the corner of the tooltip. It comes from their computer's time zone, so members on the same time as you show nothing extra.

<p align="center"><img src="docs/images/members.png" width="280" alt="Online clan members with their world, area and activity"></p>

### World map

Clanmates who share their location show on your world map with their name. Members close enough to overlap merge into one marker such as `Alice +2`, which splits apart as you zoom in. Hover a marker to see everyone in it and their worlds. Positions update every few seconds while the map is open. Your own position is shared only with **Share location and activity** on, and never from inside an instance such as a raid, boss room or player-owned house. To hide the markers, turn off **Show clanmates** under **World map** in the plugin settings; that doesn't change what you share.

<details>
<summary><b>Admin tools: notes, alts and warnings</b></summary>

Admins with a hub key can right-click any member to edit their admin note. On Gnome Child characters it also sets whose alt they are; type part of a name to search the clan for their main. Alt links, notes and last seen times follow TSG Hub users through name changes. Hover anywhere on a member to see their rank, whose alt they are or a main's alts, and for admins their admin note. Members with a note also show a note icon.

Admins can also right-click a member to **Add warning** with a reason and an expiry (30 days by default, 90 days, or never). Members with an active warning show a red warning icon, and the hover lists each warning with its date, who issued it and when it expires. Expired warnings stay in the history, greyed out. The admin site's **Members** page shows the same notes and warnings. Only admins see warnings.

</details>

## Drops

The **Drops** section keeps a history of the clan's big drops, so you can see what clanmates got while you were offline. Drops are grouped by day, and each row shows the item, who got it, its value and how long ago. Tags mark raid loot (`CoX`, `ToB`, `ToA`, `TFA`), pets and new collection log items.

It's built from the clan chat broadcasts your clan already has turned on: drops over the clan's value threshold, raid loot, pets and new collection log items. Anyone online with sharing on records them, so drops from clanmates who don't use TSG Hub show up too. If several people see the same broadcast, it's only recorded once.

The biggest drops (pets, raid uniques, and drops over 25M or spooned) are also posted to the clan Discord. Turn on **Share screenshots** under **Sharing** to attach a screenshot of your game to your own drop, PvP kill, loot key and death posts. Private messages, including split private chat and friends' login notices, are blacked out first unless you turn off **Hide private messages**.

<p align="center"><img src="docs/images/drops.png" width="280" alt="Recent clan drops with item, player, value and time"></p>

## Records

The **Records** section shows, for every boss and raid, who in the clan has the most kills and the fastest personal best, plus who has completed the most clue scrolls of each tier. Hover a row for the top three (top five for clues). Rows you lead are highlighted.

**Dry streaks** shows, for each raid, the clanmates who've gone the most completions without a purple, and a highlighted **You** line with your own current streak. Counting starts when TSG Hub first sees your raid count, from your own kill count messages or the hiscores, so a `+` means the streak began before tracking did. When a purple ends a streak, its row in **Drops** gets a tag such as `143 dry`, and the clan Discord post says so.

Kill and clue counts come from the official hiscores. The TSG Hub service looks clanmates up itself, about twice a day, so your client never fetches anyone's hiscores. PBs come from RuneLite's built-in **Chat Commands** plugin, which saves each one when you get it: with sharing on, TSG Hub sends your saved PBs when you log in and each new one as you set it. Only the overall time for a boss is shown, not team-size times. Records count clanmates who've used TSG Hub with sharing on in the last 60 days.

## Tile packs

The **Tile packs** section lists ground marker packs that clanmates have shared, such as safespots for a boss or where to stand in a raid room. Tick a pack to draw its tiles, colors and labels in the game; untick it to hide them. Each pack shows who added it, how many tiles it has, an optional note, and a **Guide** link if it has one. Search by pack name or member.

To share your own, mark the tiles with RuneLite's **Ground Markers** plugin, right-click the world map orb and export them, then click **Add pack**, give it a name (and a note or guide link if you like), click **Paste tiles** and **Share**. Packs go live for the whole clan straight away, up to 500 tiles each. You can delete packs you added, and admins can delete any pack. Tile packs are drawn separately, so they never change your own Ground Markers.

### Party tiles

In a party, hold **Shift** and right-click a tile to **Mark** a party tile. Everyone in the party running TSG Hub sees it right away. Shift-right-click a party tile to **Label** it, **Color** it, **Unmark** it or **Clear all**. Anyone in the party can change any party tile. Party tiles are temporary: they go away when you leave the party, up to 100 at a time. Untick **Party tiles** under your party's members to hide them and the menu options until you join another party.

## News

The **News** section lists announcements from the clan admins, pinned ones first. A pin marks pinned posts, a green dot marks ones you haven't read, and the **News** row on the home screen shows how many are new. Each new announcement appears in your chatbox once, when you log in or when it's posted. Links in an announcement show the full address and ask before opening in your browser. Turn that off with **Clan announcements** under **Chat** in the plugin settings.

New announcements from the last 3 days also show as a small card at the top of the game view, with the title, who posted it and when. **Dismiss** marks it read; **Read more** opens it. Clicking a post in **News** opens it in the middle of the game view, with its formatting, images and polls: scroll with the mouse wheel, click links or vote right there, and click **✕** to close it. The title stays put while you scroll. Turn the card off with **Announcements on screen** under **Chat**; posts still open in the reader.

## Split view

Click the pin icon on **Members**, **Parties** or **Drops** to dock it below the main view, then open an event or anything else above it. Drag the divider to resize, click the dock's bar or arrow to collapse it to a single row, and click **✕** to unpin. One section can be pinned at a time, and the dock remembers its size and what's pinned.

<p align="center"><img src="docs/images/dock.png" width="280" alt="A bingo board with the Members list pinned below it"></p>

---

## Link your Discord

Every clan member can link their RuneScape account to the clan Discord:

1. Click **Link Discord** at the bottom of the TSG Hub home screen, with sharing on. It copies a `/plugin link code:...` command and opens the clan Discord.
2. Paste the command in the clan Discord. The plugin fills in **Hub key** under **Discord** in its settings by itself within a few seconds.

You can also run `/plugin link` without a code. The bot replies with a key that starts with `tsghub_` for you to paste into **Hub key** yourself.

The plugin confirms the key in the sidebar and links your Discord account to the character you're logged in as. Using the same key on your alts links them too. A name change carries over automatically next time you log in. The key renews itself while you use it. If it stops working, or you lose it, click **Link Discord** again (it shows whenever your key is missing or rejected); `/plugin unlink` disables it and unlinks your account.

## For admins

Admin tools use the same hub key. If you're a Discord admin (the server owner, a member with an admin role, or anyone with Manage Server), linking gives you a key with admin access. Keys from before hub keys existed, starting with `tsgadm_`, keep working and move into the **Hub key** setting by themselves.

Once the key checks out, an admin button appears in the sidebar header. It opens the TSG Hub admin site in your browser, already signed in. That's where you create and edit events, teams (including each team's name color) and tasks, review results, post announcements, and manage members. `/admin login` in the clan Discord gives you the same one-time link. If you lose your Discord admin role, your key keeps linking your account but the admin button disappears.

Your in-game clan rank doesn't grant admin access. Owners and Deputy Owners keep admin access through their Discord admin role.

---

## Privacy

Sharing is on by default. Turn off **Share game and clan progress** in the plugin settings and it sends nothing.

While it's on, it sends the following to the TSG Hub service:

- Your RuneScape display name, and the clan name and rank your client detects
- If you've set a hub key, the key with your display name and RuneLite account hash when the plugin checks it, to link your Discord account to this character and follow name changes
- Your sign-up note, if you sign up for a bingo's team pool. Admins see it on the admin site while picking teams
- Progress for events you've joined: kill counts, drops, raid completions, collection log unlocks and skill XP
- Loot you receive while a bingo event you've joined is active, so admins can reconcile a task from earlier drops if its item list changes
- Your boss kill count messages and the loot you receive, even outside events, so the clan Discord can post a summary of each boss session. The service keeps only the running session, not a history
- Your personal bests saved by RuneLite's Chat Commands plugin, when you log in and as you set new ones, for the clan records
- Your RuneLite account hash when you open Records, so it can show your own raid dry streaks
- Your skill XP totals as they change, even outside events. The service keeps the XP you gain per skill per day for a year, for clan XP leaderboards
- Whether you're currently in the clan chat channel and your world, so teammates' completion alerts reach you and clanmates see you as online
- If you're ranked Administrator or above in the clan and have a hub key, the clan member list (names, ranks, titles and join dates) when you log in and whenever it changes, at most once a minute, so the admin site's roster and Discord ranks stay current
- Your computer's time zone (such as `Australia/Sydney`), so clanmates can see your local time. The service keeps your last one, and admins see it on the admin site
- With **Share location and activity** on (the default), your area name, current activity and world map position (except inside instances)
- With **Share screenshots** on (the default), a screenshot of your game when you get a drop the clan Discord announces (such as a pet or raid unique), posted with the announcement. The plugin takes one for each of your own drop broadcasts and sends it only if the service asks for it; the rest are discarded after 30 seconds. Private messages are blacked out of it while **Hide private messages** is on (the default)
- All clan and personal broadcast messages
- Tile packs you share: their name, note, guide link and tiles, with your display name
- How often you use each plugin feature, such as opening a sidebar page, clicking a header button, peeking a tile on the bingo overlay or skipping a tile reveal, and which on/off settings you have on, about every 5 minutes with your RuneLite account hash. The service keeps only monthly totals per feature (how many uses, and how many members), so admins can see what the clan relies on before removing anything. It doesn't record which member used what
- When you open the Clan Coffer, its coin total, and each change while it stays open: deposit or withdrawal, the balance before and after, and whether a coffer chat message showed you made it. Only clan admins can see this, on the admin site. The plugin doesn't show it

These go over a live connection to the service, with plain web requests as a fallback while it's down. Drops, kill counts, sales, payments, reports and loot split starts are kept until the service confirms them, and sent again with growing gaps if it's busy or doesn't answer, for up to 10 minutes. Location, XP and online status aren't queued, since the next update replaces them.

In a clan party, your stats, gear and inventory go to the other members through **RuneLite's party service**, not the TSG Hub service. The TSG Hub service only learns your display name, party and world, plus your area name and position if location sharing is on, and during a loot split the value of the loot you receive.

Turning sharing off, or disconnecting from an event, deletes your local token and asks the service to revoke it. Progress your team already earned stays with the clan.

Clan membership, rank and progress are reported by each player's client. They're useful for convenience checks, but a modified client can fake them, so admins should double-check high-stakes results. Admin access comes only from Discord-issued hub keys whose holder is a Discord admin, never from the reported rank.

## Credits

The live party member panels are adapted from [Party Panel](https://github.com/TheStonedTurtle/party-panel) by TheStonedTurtle, and the boss Defence tracker from [Better Party Defence](https://github.com/Falsary/better-party-defence), both under the BSD 2-Clause license. See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

TSG Hub is licensed under the [BSD 2-Clause License](LICENSE).
