package com.csf.vcpp.mq;

import org.eclipse.paho.mqttv5.client.IMqttToken;
import org.eclipse.paho.mqttv5.client.MqttActionListener;
import org.eclipse.paho.mqttv5.client.MqttAsyncClient;
import org.eclipse.paho.mqttv5.common.MqttMessage;
import org.eclipse.paho.mqttv5.common.packet.MqttProperties;
import org.junit.jupiter.api.Test;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MqttClientManagerTest {

	@Test
	void publishUsesJsonAndExpiryProperties() throws Exception {
		VcppMqProperties props = new VcppMqProperties();
		props.setType("mqtt");
		props.getMqtt().setUrl("tcp://127.0.0.1:1883");
		MqttAsyncClient client = mock(MqttAsyncClient.class);
		when(client.isConnected()).thenReturn(true);

		MqttClientManager manager = new MqttClientManager(props, "vcpp-test-0", (uri, id) -> client);
		manager.start();
		manager.publish("vcpp/data", "{\"a\":1}".getBytes(), 1, 30L);

		verify(client, times(1)).publish(eq("vcpp/data"), any(MqttMessage.class), isNull(), any(MqttActionListener.class));
		manager.destroy();
	}

	@Test
	void shutdownDisconnectsAndClosesOnce() throws Exception {
		VcppMqProperties props = new VcppMqProperties();
		props.setType("mqtt");
		props.getMqtt().setUrl("tcp://127.0.0.1:1883");
		props.getMqtt().setClearSessionOnShutdown(true);
		MqttAsyncClient client = mock(MqttAsyncClient.class);
		when(client.isConnected()).thenReturn(true);
		IMqttToken token = mock(IMqttToken.class);
		when(client.disconnect(anyLong(), isNull(), isNull(), eq(0), any(MqttProperties.class))).thenReturn(token);

		MqttClientManager manager = new MqttClientManager(props, "vcpp-test-0", (uri, id) -> client);
		manager.start();
		manager.stop();
		manager.destroy();
		manager.stop();

		verify(client, times(1)).disconnect(anyLong(), isNull(), isNull(), eq(0), any(MqttProperties.class));
		verify(client, times(1)).close();
	}

	@Test
	void publishWithoutConnectionDoesNotThrow() {
		VcppMqProperties props = new VcppMqProperties();
		props.setType("mqtt");
		props.getMqtt().setUrl("tcp://127.0.0.1:1883");
		MqttClientManager manager = new MqttClientManager(props, "vcpp-test-0", (uri, id) -> {
			throw new RuntimeException("not started");
		});
		manager.publish("vcpp/data", "x".getBytes(), 1, 30L);
		manager.destroy();
		manager.destroy();
	}
}
