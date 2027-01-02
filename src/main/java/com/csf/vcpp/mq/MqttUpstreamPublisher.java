package com.csf.vcpp.mq;

import com.alibaba.fastjson2.JSON;
import com.csf.vcpp.upstream.UpstreamDataMsg;
import com.csf.vcpp.upstream.UpstreamPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;

/**
 * 上行数据上报 MQTT 实现：实时数据/运营信息发布到 {@code vcpp/data}，交易记录发布到 {@code vcpp/order}。
 * 两类消息均不设置消息过期（允许平台离线期间适当积压）；仅下发指令按 30 秒过期视为无效消息。
 * 消息体复用 {@link UpstreamMessageFactory}，与 RabbitMQ 完全一致。
 * 仅在 {@code vcpp.transfer.type=mqtt} 时生效。
 */
@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(name = "vcpp.transfer.type", havingValue = "mqtt")
public class MqttUpstreamPublisher implements UpstreamPublisher {

	private final VcppMqProperties properties;
	private final MqttClientManager clientManager;
	private final UpstreamMessageFactory messageFactory;

	@Override
	public void publishData(String deviceNo, String event, String rawEvent, Object payload) {
		send(VcppMqTopics.data(properties.getMqtt().getTopicPrefix()), event, rawEvent, deviceNo, payload, 0L);
	}

	@Override
	public void publishOps(String deviceNo, String event, String rawEvent, Object payload) {
		send(VcppMqTopics.data(properties.getMqtt().getTopicPrefix()), event, rawEvent, deviceNo, payload, 0L);
	}

	@Override
	public void publishTrade(String deviceNo, String event, String rawEvent, Object payload) {
		send(VcppMqTopics.order(properties.getMqtt().getTopicPrefix()), event, rawEvent, deviceNo, payload, 0L);
	}

	private void send(String topic, String event, String rawEvent, String deviceNo, Object payload, long expirySeconds) {
		try {
			UpstreamDataMsg<Object> message = messageFactory.build(deviceNo, event, rawEvent, payload);
			byte[] body = JSON.toJSONString(message).getBytes(StandardCharsets.UTF_8);
			clientManager.publish(topic, body, properties.getMqtt().getQos(), expirySeconds);
		} catch (Exception e) {
			log.warn("[upstream] MQTT 发送失败, topic: {}, event: {}", topic, event, e);
		}
	}
}
