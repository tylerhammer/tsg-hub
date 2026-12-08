package com.tsghub;

import com.google.gson.*;
import org.junit.*;
import static org.junit.Assert.*;

public class TilePacksTest
{
	private final TsgHubTilePacks packs = new TsgHubTilePacks(null, null, null, new Gson());

	@Test
	public void parsesGroundMarkersExport()
	{
		JsonArray tiles = packs.parseTiles("[{\"regionId\":12850,\"regionX\":10,\"regionY\":20,\"z\":0,\"color\":\"#FFFF0000\"},{\"regionId\":12850,\"regionX\":11,\"regionY\":20,\"z\":0,\"label\":\"Stand\"}]");
		assertNotNull(tiles);
		assertEquals(2, tiles.size());
	}

	@Test
	public void rejectsOtherText()
	{
		assertNull(packs.parseTiles(""));
		assertNull(packs.parseTiles("hello"));
		assertNull(packs.parseTiles("[]"));
		assertNull(packs.parseTiles("[{\"regionId\":12850}]"));
		assertNull(packs.parseTiles("{\"regionId\":12850,\"regionX\":1,\"regionY\":1,\"z\":0}"));
	}
}
