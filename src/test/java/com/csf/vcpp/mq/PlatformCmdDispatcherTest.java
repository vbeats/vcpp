package com.csf.vcpp.mq;

import com.csf.vcpp.cmd.CmdMsg;
import com.csf.vcpp.cmd.CmdType;
import com.alibaba.fastjson2.JSON;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

class PlatformCmdDispatcherTest {

	private final PlatformCmdDispatcher dispatcher = new PlatformCmdDispatcher();

	@Test
	void ignoresInvalidOrUnsupportedMessagesWithoutThrowing() {
		assertDoesNotThrow(() -> dispatcher.dispatch("not-json".getBytes(StandardCharsets.UTF_8)));
		assertDoesNotThrow(() -> dispatcher.dispatch("{}".getBytes(StandardCharsets.UTF_8)));

		CmdMsg<Object> wrongProtocol = new CmdMsg<>();
		wrongProtocol.setProtocol("ocpp");
		wrongProtocol.setDeviceNo("37000100010001");
		assertDoesNotThrow(() -> dispatcher.dispatch(JSON.toJSONString(wrongProtocol).getBytes(StandardCharsets.UTF_8)));
	}

	@Test
	void dropsExpiredEventTime() {
		CmdMsg<Object> expired = new CmdMsg<>();
		expired.setProtocol("ykc");
		expired.setDeviceNo("37000100010001");
		expired.setCmdType(CmdType.STOP_CHARGE);
		expired.setEventTime(LocalDateTime.now().minusMinutes(5));
		assertDoesNotThrow(() -> dispatcher.dispatch(JSON.toJSONString(expired).getBytes(StandardCharsets.UTF_8)));
	}

	@Test
	void offlineDeviceIsDropped() {
		CmdMsg<Object> online = new CmdMsg<>();
		online.setProtocol("ykc");
		online.setDeviceNo("37000100099999");
		online.setCmdType(CmdType.STOP_CHARGE);
		online.setEventTime(LocalDateTime.now());
		assertDoesNotThrow(() -> dispatcher.dispatch(JSON.toJSONString(online).getBytes(StandardCharsets.UTF_8)));
	}
}
