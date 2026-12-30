package com.csf.vcpp.rabbitmq;

import com.alibaba.fastjson2.JSON;
import com.csf.vcpp.upstream.UpstreamDataMsg;
import com.csf.vcpp.upstream.UpstreamPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * 上行数据上报 RabbitMQ 实现：以 JSON 字符串投递到 fanout 交换机，由使用方自行声明队列绑定消费。
 * <p>
 * 实时数据 / 运营信息 -> {@value RabbitConfig#EXCHANGE_DATA}；交易记录 -> {@value RabbitConfig#EXCHANGE_ORDER}。
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RabbitUpstreamPublisher implements UpstreamPublisher {

	private final RabbitTemplate rabbitTemplate;

	@Override
	public void publishData(String deviceNo, String event, String rawEvent, Object payload) {
		send(RabbitConfig.EXCHANGE_DATA, event, rawEvent, deviceNo, payload);
	}

	@Override
	public void publishOps(String deviceNo, String event, String rawEvent, Object payload) {
		send(RabbitConfig.EXCHANGE_DATA, event, rawEvent, deviceNo, payload);
	}

	@Override
	public void publishTrade(String deviceNo, String event, String rawEvent, Object payload) {
		send(RabbitConfig.EXCHANGE_ORDER, event, rawEvent, deviceNo, payload);
	}

	private void send(String exchange, String event, String rawEvent, String deviceNo, Object payload) {
		UpstreamDataMsg<Object> message = new UpstreamDataMsg<>();
		message.setEvent(event);
		message.setRawEvent(rawEvent);
		message.setDeviceNo(deviceNo);
		message.setGunNo(guessGunNo(payload));
		if (payload instanceof Map<?, ?> map && map.get("versionLabel") instanceof String versionLabel) {
			message.setVersionLabel(versionLabel);
		}
		message.setData(payload);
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

	private Integer guessGunNo(Object payload) {
		if (!(payload instanceof Map<?, ?> map)) {
			return null;
		}
		Object gun = map.get("gunNo");
		if (gun == null) {
			gun = map.get("枪号");
		}
		if (gun instanceof Number n) {
			return n.intValue();
		}
		if (gun instanceof String s) {
			try {
				return Integer.parseInt(s.trim());
			} catch (NumberFormatException ignored) {
				return null;
			}
		}
		return null;
	}
}
