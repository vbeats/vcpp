package com.csf.vcpp.rabbitmq;

import com.alibaba.fastjson2.JSON;
import com.csf.vcpp.upstream.UpstreamPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 上行数据上报 RabbitMQ 实现：以 JSON 字符串投递到 fanout 交换机，由平台服务监听消费。
 * <p>
 * 实时数据 / 运营信息 -> {@value RabbitConfig#EXCHANGE_DATA}；交易记录 -> {@value RabbitConfig#EXCHANGE_ORDER}。
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RabbitUpstreamPublisher implements UpstreamPublisher {

	private static final DateTimeFormatter EVENT_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");

	private final RabbitTemplate rabbitTemplate;

	@Override
	public void publishData(String deviceNo, String event, Object payload) {
		send(RabbitConfig.EXCHANGE_DATA, event, deviceNo, payload);
	}

	@Override
	public void publishOps(String deviceNo, String event, Object payload) {
		send(RabbitConfig.EXCHANGE_DATA, event, deviceNo, payload);
	}

	@Override
	public void publishTrade(String deviceNo, String event, Object payload) {
		send(RabbitConfig.EXCHANGE_ORDER, event, deviceNo, payload);
	}

	private void send(String exchange, String event, String deviceNo, Object payload) {
		Map<String, Object> message = new LinkedHashMap<>();
		message.put("event", event);
		message.put("deviceNo", deviceNo);
		message.put("eventTime", LocalDateTime.now().format(EVENT_TIME_FORMATTER));
		if (payload instanceof Map<?, ?> map) {
			map.forEach((k, v) -> message.put(String.valueOf(k), v));
		} else {
			message.put("payload", payload);
		}
		try {
			rabbitTemplate.convertAndSend(exchange, "", JSON.toJSONString(message),
					msg -> {
						msg.getMessageProperties().setContentType(MessageProperties.CONTENT_TYPE_JSON);
						return msg;
					});
		} catch (Exception e) {
			// 上行通道不可用时仅记录日志，不影响设备 TCP 接入
			log.warn("[upstream] RabbitMQ 发送失败, exchange: {}, event: {}", exchange, event, e);
		}
	}
}
