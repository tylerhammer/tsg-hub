package com.tsghub;

import java.awt.image.*;
import org.junit.*;
import static org.junit.Assert.*;

public class ScreenshotShotTest
{
	private final BufferedImage frame = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);

	@Test
	public void frameBeforeToken()
	{
		TsgHubDrops.Shot shot = new TsgHubDrops.Shot();
		assertNull(shot.taken(frame));
		assertSame(frame, shot.asked("token"));
	}

	@Test
	public void tokenBeforeFrame()
	{
		TsgHubDrops.Shot shot = new TsgHubDrops.Shot();
		assertNull(shot.asked("token"));
		assertEquals("token", shot.taken(frame));
	}
}
