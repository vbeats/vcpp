package com.csf.vcpp.mq;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class MqttUpstreamPublisherTest {

	@Test
	void upstreamMessagesNeverExpire() {
		VcppMqProperties props = new VcppMqProperties();
		props.setType("mqtt");
		props.getMqtt().setTopicPrefix("vcpp");
		props.getMqtt().setQos(1);
		MqttClientManager client = mock(MqttClientManager.class);
		MqttUpstreamPublisher publisher = new MqttUpstreamPublisher(props, client, new UpstreamMessageFactory());

		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("gunNo", 1);
		payload.put("versionLabel", "V15");
		publisher.publishData("37000100010001", "REAL_TIME_DATA", "REAL_TIME_DATA_UP", payload);
		publisher.publishOps("37000100010001", "TIME_SYNC_RESULT", "TIME_SYNC_ACK", payload);
		publisher.publishTrade("37000100010001", "TRADE_BILL", "TRADE_UP", payload);

		verify(client, times(2)).publish(eq("vcpp/data"), any(byte[].class), eq(1), eq(0L));
		verify(client).publish(eq("vcpp/order"), any(byte[].class), eq(1), eq(0L));
	}
}
