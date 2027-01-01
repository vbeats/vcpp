package com.csf.vcpp.mq;

import com.alibaba.fastjson2.JSON;
import com.csf.vcpp.upstream.UpstreamDataMsg;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UpstreamMessageFactoryTest {

	private final UpstreamMessageFactory factory = new UpstreamMessageFactory();

	@Test
	void buildFillsCommonFields() {
		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("gunNo", 2);
		payload.put("versionLabel", "V15");
		payload.put("energy", 1.25);

		UpstreamDataMsg<Object> msg = factory.build("37000100010001", "REAL_TIME_DATA", "REAL_TIME_DATA_UP", payload);

		assertEquals("REAL_TIME_DATA", msg.getEvent());
		assertEquals("REAL_TIME_DATA_UP", msg.getRawEvent());
		assertEquals("37000100010001", msg.getDeviceNo());
		assertEquals(2, msg.getGunNo());
		assertEquals("V15", msg.getVersionLabel());
		assertNotNull(msg.getEventTime());
		String json = JSON.toJSONString(msg);
		assertTrue(json.contains("\"event\":\"REAL_TIME_DATA\""));
		assertTrue(json.contains("\"versionLabel\":\"V15\""));
	}

	@Test
	void guessGunNoSupportsChineseKeyAndString() {
		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("枪号", "3");
		UpstreamDataMsg<Object> msg = factory.build("37000100010001", "BMS_DEMAND", "CHARGING_BMS_QA", payload);
		assertEquals(3, msg.getGunNo());
	}
}
