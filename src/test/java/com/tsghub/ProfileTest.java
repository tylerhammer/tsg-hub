package com.tsghub;

import java.time.LocalDate;
import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class ProfileTest
{
	@Test
	public void tenure()
	{
		LocalDate today = LocalDate.of(2026, 12, 18);
		assertEquals("1y 4m", TsgHubProfileView.tenure(LocalDate.of(2025, 8, 12), today));
		assertEquals("2y", TsgHubProfileView.tenure(LocalDate.of(2024, 12, 1), today));
		assertEquals("2 months", TsgHubProfileView.tenure(LocalDate.of(2026, 10, 2), today));
		assertEquals("1 day", TsgHubProfileView.tenure(LocalDate.of(2026, 12, 17), today));
		assertEquals("", TsgHubProfileView.tenure(LocalDate.of(2027, 1, 1), today));
	}
}
