package com.csf.vcpp.rabbitmq;

import com.alibaba.fastjson2.JSON;
import com.csf.vcpp.mq.UpstreamMessageFactory;
import com.csf.vcpp.upstream.UpstreamDataMsg;
import com.csf.vcpp.upstream.UpstreamPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

/**
 * 上行数据上报 RabbitMQ 实现：以 JSON 字符串投递到 fanout 交换机，由使用方自行声明队列绑定消费。
 * <p>
 * 实时数据 / 运营信息 -> {@value RabbitConfig#EXCHANGE_DATA}；交易记录 -> {@value RabbitConfig#EXCHANGE_ORDER}。
 * 消息体构造统一委托 {@link UpstreamMessageFactory}，与 MQTT 实现保持一致；仅在 {@code vcpp.mq.type=rabbit}（缺省）时生效。
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(name = "vcpp.mq.type", havingValue = "rabbit", matchIfMissing = true)
public class RabbitUpstreamPublisher implements UpstreamPublisher {

	private final RabbitTemplate rabbitTemplate;
	private final UpstreamMessageFactory messageFactory;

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
		try {
			UpstreamDataMsg<Object> message = messageFactory.build(deviceNo, event, rawEvent, payload);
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
