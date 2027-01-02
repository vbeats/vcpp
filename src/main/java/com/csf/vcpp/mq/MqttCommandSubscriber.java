package com.csf.vcpp.mq;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * MQTT 下行指令订阅器：订阅 {@code vcpp/cmd}，每条消息交给 {@link PlatformCmdDispatcher} 处理后由客户端手动 ack。
 * 仅在 {@code vcpp.transfer.type=mqtt} 时生效。
 */
@Component
@ConditionalOnProperty(name = "vcpp.transfer.type", havingValue = "mqtt")
public class MqttCommandSubscriber {

	public MqttCommandSubscriber(VcppMqProperties properties, MqttClientManager clientManager,
								 PlatformCmdDispatcher dispatcher) {
		String topic = VcppMqTopics.cmd(properties.getMqtt().getTopicPrefix());
		clientManager.registerSubscription(topic, properties.getMqtt().getQos(),
			(t, message) -> dispatcher.dispatch(message.getPayload()));
	}
}
