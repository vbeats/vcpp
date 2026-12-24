package com.csf.vcpp.rabbitmq;

import com.alibaba.fastjson2.JSON;
import com.csf.vcpp.upstream.UpstreamPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 上行数据上报 RabbitMQ 实现：按设备桩号路由到主题交换机 {@value RabbitConfig#EXCHANGE}。
 * <p>
 * 路由键：{@code vcpp.data.{桩号}} / {@code vcpp.ops.{桩号}} / {@code vcpp.trade.{桩号}}。
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RabbitUpstreamPublisher implements UpstreamPublisher {

	private final RabbitTemplate rabbitTemplate;

	@Override
	public void publishData(String deviceNo, String event, Object payload) {
		send(RabbitConfig.DATA_ROUTING_KEY_PREFIX + deviceNo, event, deviceNo, payload);
	}

	@Override
	public void publishOps(String deviceNo, String event, Object payload) {
		send(RabbitConfig.OPS_ROUTING_KEY_PREFIX + deviceNo, event, deviceNo, payload);
	}

	@Override
	public void publishTrade(String deviceNo, String event, Object payload) {
		send(RabbitConfig.TRADE_ROUTING_KEY_PREFIX + deviceNo, event, deviceNo, payload);
	}

	private void send(String routingKey, String event, String deviceNo, Object payload) {
		Map<String, Object> message = new LinkedHashMap<>();
		message.put("event", event);
		message.put("deviceNo", deviceNo);
		if (payload instanceof Map<?, ?> map) {
			map.forEach((k, v) -> message.put(String.valueOf(k), v));
		} else {
			message.put("payload", payload);
		}
		try {
			rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE, routingKey, JSON.toJSONString(message),
					msg -> {
						msg.getMessageProperties().setContentType(MessageProperties.CONTENT_TYPE_JSON);
						return msg;
					});
		} catch (Exception e) {
			// 上行通道不可用时仅记录日志，不影响设备 TCP 接入
			log.warn("[upstream] RabbitMQ 发送失败, routingKey: {}, event: {}", routingKey, event, e);
		}
	}
}
