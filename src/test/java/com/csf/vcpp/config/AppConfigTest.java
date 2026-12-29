package com.csf.vcpp.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class AppConfigTest {

	@Test
	void parsePodOrdinal() {
		assertEquals(0, AppConfig.parsePodOrdinal("vcpp-0"));
		assertEquals(3, AppConfig.parsePodOrdinal("vcpp-server-3"));
		assertNull(AppConfig.parsePodOrdinal("vcpp"));
		assertNull(AppConfig.parsePodOrdinal(""));
		assertNull(AppConfig.parsePodOrdinal("DESKTOP-ABC123"));
		assertNull(AppConfig.parsePodOrdinal("vcpp-99999999999999999999"));
	}
}
