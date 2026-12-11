package com.tsghub;

import java.awt.*;
import net.runelite.client.config.*;

@ConfigGroup("tsghub")
public interface TsgHubConfig extends Config
{
	String WRAP = "<div style='width:220px'>";
	String END = "</div>";

	@ConfigSection(name = "Sharing", description = "What TSG Hub sends to the clan's event service.", position = 0)
	String sharingSection = "sharing";

	@ConfigSection(name = "Bingo", description = "How your team's bingo board shows in game.", position = 3)
	String bingoSection = "bingo";

	@ConfigSection(name = "Chat", description = "TSG Hub messages in your chatbox.", position = 5)
	String chatSection = "chat";

	@ConfigSection(name = "Event countdown", description = "An on-screen countdown for clan events.", position = 6)
	String countdownSection = "countdown";

	@ConfigSection(name = "World map", description = "Clanmates on your world map.", position = 7)
	String mapSection = "map";

	@ConfigSection(name = "Boss Defence", description = "Track boss Defence after drain specs, shared with your party.", position = 9)
	String defenceSection = "defence";

	@ConfigSection(name = "Party", description = "How clan parties look in the TSG Hub sidebar.", position = 10)
	String partySection = "party";

	@ConfigSection(name = "Discord", description = "Link your Discord account and unlock the admin site.", position = 20)
	String discordSection = "admin";

	@ConfigItem(keyName = "dataSharingOptIn", position = 0, section = sharingSection, name = "Share game and clan progress", description = WRAP + "Send the TSG Hub service your RuneScape name, clan and rank, PvM progress, event loot, claims, raid, boss and minigame completions (with nearby clanmates' names), clan chat presence and world, clan drop, pet and collection log broadcasts, and anonymous counts of which plugin features you use.<br><br>No other game chat is sent." + END)
	default boolean dataSharingOptIn()
	{
		return true;
	}

	@ConfigItem(keyName = "shareLocation", position = 1, section = sharingSection, name = "Share location and activity", description = WRAP + "Show clanmates your area, activity and world map position. Your position isn't shared in instances.<br><br>When off, clanmates only see that you're online and your world." + END)
	default boolean shareLocation()
	{
		return true;
	}

	@ConfigItem(keyName = "shareDropScreenshots", position = 2, section = sharingSection, name = "Share drop screenshots", description = WRAP + "Screenshot drops the clan Discord announces, like pets and raid uniques, and your PvP kills, opened loot keys and deaths, to post with the announcement. Screenshots the server doesn't ask for never leave your computer." + END)
	default boolean shareDropScreenshots()
	{
		return true;
	}

	@ConfigItem(keyName = "hideScreenshotPms", position = 3, section = sharingSection, name = "Hide private messages", description = WRAP + "Black out private messages and login notices in drop, PvP, loot key and death screenshots." + END)
	default boolean hideScreenshotPms()
	{
		return true;
	}

	@ConfigItem(keyName = "shareDeaths", position = 4, section = sharingSection, name = "Share deaths", description = WRAP + "Tell the clan when you die: what killed you and where. Clanmates see it in their chatbox and the clan Discord may post it, with a screenshot when drop screenshots are on." + END)
	default boolean shareDeaths()
	{
		return true;
	}

	@ConfigItem(keyName = "bingoReveal", position = 0, section = bingoSection, name = "Tile reveal animation", description = WRAP + "When you complete a bingo tile, show your board in the middle of the screen and daub the tile with a bingo dauber, with a BINGO! stamp when it finishes a line. Never plays in the Wilderness or PvP areas. Click the board to skip it." + END)
	default boolean bingoReveal()
	{
		return true;
	}

	@ConfigItem(keyName = "bingoSounds", position = 1, section = bingoSection, name = "Reveal sounds", description = WRAP + "Play sounds with the tile reveal: the dauber stamp, the line wave and the BINGO! stamp." + END)
	default boolean bingoSounds()
	{
		return true;
	}

	@Range(max = 100)
	@ConfigItem(keyName = "bingoVolume", position = 2, section = bingoSection, name = "Reveal volume", description = WRAP + "How loud the reveal sounds play, from 0 to 100." + END)
	default int bingoVolume()
	{
		return 60;
	}

	@ConfigItem(keyName = "bingoOverlay", position = 3, section = bingoSection, name = "Show board on screen", description = WRAP + "Show your team's bingo board as an on-screen overlay. Clicks pass through to the game. Shift-click a tile to flip it over and see its task. Hold Alt and drag it to move it." + END)
	default boolean bingoOverlay()
	{
		return false;
	}

	@ConfigItem(keyName = "mapNoticeShown", name = "", description = "", hidden = true)
	default boolean mapNoticeShown()
	{
		return false;
	}

	@ConfigItem(keyName = "eventAnnouncements", position = 0, section = chatSection, name = "Event announcements", description = WRAP + "Show clan event announcements in your chatbox, such as a custom event starting soon, or an event starting or ending." + END)
	default boolean eventAnnouncements()
	{
		return true;
	}

	@ConfigItem(keyName = "clanAnnouncements", position = 1, section = chatSection, name = "Clan announcements", description = WRAP + "Show new admin announcements in your chatbox. They're always under News in the sidebar." + END)
	default boolean clanAnnouncements()
	{
		return true;
	}

	@ConfigItem(keyName = "newsOverlay", position = 4, section = chatSection, name = "Announcements on screen", description = WRAP + "Show new admin announcements in a card over the game until you dismiss them." + END)
	default boolean newsOverlay()
	{
		return true;
	}

	@ConfigItem(keyName = "clanDeaths", position = 5, section = chatSection, name = "Clanmate deaths", description = WRAP + "Show in your chatbox when a clanmate dies, with what killed them and where." + END)
	default boolean clanDeaths()
	{
		return true;
	}

	@ConfigItem(keyName = "chatColor", position = 2, section = chatSection, name = "Message color", description = WRAP + "Color of the TSG Hub tag and highlighted text in TSG Hub chat messages." + END)
	default Color chatColor()
	{
		return TsgHubTheme.CHAT;
	}

	@ConfigItem(keyName = "teamNameColors", position = 3, section = chatSection, name = "Bingo team colors", description = WRAP + "During a live bingo, color clanmates' names by team in clan chat and the Members list." + END)
	default boolean teamNameColors()
	{
		return true;
	}

	@ConfigItem(keyName = "eventCountdown", position = 0, section = countdownSection, name = "Show countdown", description = WRAP + "Show an on-screen countdown for upcoming and running clan events you've joined.<br><br>Right-click to dismiss, Alt+drag to move." + END)
	default boolean eventCountdown()
	{
		return true;
	}

	@Range(min = 1, max = 1440)
	@Units(Units.MINUTES)
	@ConfigItem(keyName = "countdownLeadMinutes", position = 1, section = countdownSection, name = "Show before start", description = WRAP + "How long before an event starts the countdown appears." + END)
	default int countdownLeadMinutes()
	{
		return 30;
	}

	@ConfigItem(keyName = "showClanMap", position = 0, section = mapSection, name = "Show clanmates", description = WRAP + "Show clanmates who share their location on your world map. This only affects what you see." + END)
	default boolean showClanMap()
	{
		return true;
	}

	enum DefenceStyle
	{
		FULL("Full label"),
		COMPACT("Compact label"),
		PANEL("Side panel");

		private final String label;

		DefenceStyle(String label)
		{
			this.label = label;
		}

		@Override
		public String toString()
		{
			return label;
		}
	}

	@ConfigItem(keyName = "defenceLabel", position = 0, section = defenceSection, name = "Show Defence", description = WRAP + "Show a boss's estimated Defence after a drain spec like a Dragon warhammer or Bandos godsword lands. Party members' specs count too." + END)
	default boolean defenceLabel()
	{
		return true;
	}

	@ConfigItem(keyName = "defenceStyle", position = 1, section = defenceSection, name = "Style", description = WRAP + "Full label: a card above the boss with the drop and specs left to cap. Compact label: just the Defence above the boss. Side panel: a box you can move anywhere on screen." + END)
	default DefenceStyle defenceStyle()
	{
		return DefenceStyle.FULL;
	}

	@ConfigItem(keyName = "defenceInfoBox", position = 2, section = defenceSection, name = "Defence infobox", description = WRAP + "Show the Defence of the last drained boss in an infobox." + END)
	default boolean defenceInfoBox()
	{
		return true;
	}

	@ConfigItem(keyName = "defenceChat", position = 3, section = defenceSection, name = "Specs in chat", description = WRAP + "Post each drain spec on a boss in your chatbox: who used it, whether it hit, and how far the boss's Defence dropped." + END)
	default boolean defenceChat()
	{
		return true;
	}

	@ConfigItem(keyName = "partyShowSelf", name = "Show yourself", description = WRAP + "Show your own health, gear, inventory and skills at the top of your party, exactly as your party members see them." + END, section = partySection, position = 0)
	default boolean partyShowSelf()
	{
		return true;
	}

	@ConfigItem(keyName = "partyExpandMembers", name = "Expand members by default", description = WRAP + "Open each party member's details (gear, inventory, skills, prayers) instead of showing just their banner." + END, section = partySection, position = 1)
	default boolean partyExpandMembers()
	{
		return false;
	}

	@ConfigItem(keyName = "partyVirtualLevels", name = "Display virtual levels", description = WRAP + "Show levels above 99 from experience instead of capping at 99." + END, section = partySection, position = 2)
	default boolean partyVirtualLevels()
	{
		return true;
	}

	@ConfigItem(keyName = "partyShowWorlds", name = "Display player worlds", description = WRAP + "Show the world each party member is on." + END, section = partySection, position = 3)
	default boolean partyShowWorlds()
	{
		return true;
	}

	@ConfigItem(keyName = "hubKey", position = 0, section = discordSection, secret = true, name = "Hub key", description = WRAP + "Filled in by Link Discord, or paste your key from /plugin link in Discord. Unlocks the admin site button for Discord admins." + END)
	default String hubKey()
	{
		return "";
	}
}
