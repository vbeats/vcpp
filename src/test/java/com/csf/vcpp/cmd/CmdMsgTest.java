package com.csf.vcpp.cmd;

import com.alibaba.fastjson2.JSON;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CmdMsgTest {

	@Test
	void jsonStringRoundTrip() {
		CmdMsg<Object> msg = new CmdMsg<>();
		msg.setProtocol("ykc");
		msg.setVersionLabel("V15");
		msg.setSequence(12);
		msg.setEncryptFlag((byte) 0x00);
		msg.setCmdType(CmdType.START_CHARGE);
		msg.setDeviceNo("12345678901234");
		msg.setEventTime(LocalDateTime.of(2026, 12, 29, 12, 0, 0, 123_000_000));

		String json = JSON.toJSONString(msg);
		assertTrue(json.contains("\"eventTime\":\"2026-12-29 12:00:00.123\""));
		CmdMsg<?> parsed = JSON.parseObject(json, CmdMsg.class);

		assertNotNull(parsed);
		assertEquals("ykc", parsed.getProtocol());
		assertEquals("V15", parsed.getVersionLabel());
		assertEquals(12, parsed.getSequence());
		assertEquals(CmdType.START_CHARGE, parsed.getCmdType());
		assertEquals("12345678901234", parsed.getDeviceNo());
		assertEquals(msg.getEventTime(), parsed.getEventTime());
	}
}
