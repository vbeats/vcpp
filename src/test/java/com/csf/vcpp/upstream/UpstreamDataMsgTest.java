package com.csf.vcpp.upstream;

import com.alibaba.fastjson2.JSON;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UpstreamDataMsgTest {

	@Test
	void jsonStringRoundTrip() {
		UpstreamDataMsg<Map<String, Object>> msg = new UpstreamDataMsg<>();
		msg.setEvent("REAL_TIME_DATA_UP");
		msg.setEventTime(LocalDateTime.of(2026, 12, 29, 12, 0, 0, 123_000_000));
		msg.setDeviceNo("37000100010001");
		msg.setGunNo(1);
		msg.setVersionLabel("V15");
		msg.setData(Map.of("voltage", 220.5));

		String json = JSON.toJSONString(msg);
		assertTrue(json.contains("\"event\":\"REAL_TIME_DATA_UP\""));
		assertTrue(json.contains("\"eventTime\":\"2026-12-29 12:00:00.123\""));
		assertTrue(json.contains("\"gunNo\":1"));

		UpstreamDataMsg<?> parsed = JSON.parseObject(json, UpstreamDataMsg.class);
		assertNotNull(parsed);
		assertNull(parsed.getDataType());
		assertEquals("REAL_TIME_DATA_UP", parsed.getEvent());
		assertEquals(msg.getEventTime(), parsed.getEventTime());
		assertEquals("37000100010001", parsed.getDeviceNo());
		assertEquals(1, parsed.getGunNo());
		assertEquals("ykc", parsed.getProtocol());
		assertEquals("V15", parsed.getVersionLabel());
	}
}
