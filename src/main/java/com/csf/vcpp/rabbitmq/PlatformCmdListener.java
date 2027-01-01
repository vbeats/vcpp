package com.csf.vcpp.rabbitmq;

import com.csf.vcpp.mq.PlatformCmdDispatcher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.DependsOn;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Service;

/**
 * RabbitMQ 下行指令适配器：消费当前实例的 {@code vcpp.queue.{id}} 队列，
 * 业务解析与分发统一委托给 {@link PlatformCmdDispatcher}，本类只负责传输与手动 ack。
 * <p>
 * 仅在 {@code vcpp.mq.type=rabbit}（缺省）时生效。
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
@DependsOn({"appConfig", "rabbitConfig"})
@ConditionalOnProperty(name = "vcpp.mq.type", havingValue = "rabbit", matchIfMissing = true)
public class PlatformCmdListener {

	private final PlatformCmdDispatcher dispatcher;

	@RabbitListener(queues = "#{@cmdQueue.name}")
	public void onMessage(byte[] body, com.rabbitmq.client.Channel channel, @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) {
		try {
			dispatcher.dispatch(body);
		} finally {
			ack(channel, deliveryTag);
		}
	}

	private void ack(com.rabbitmq.client.Channel channel, long deliveryTag) {
		try {
			channel.basicAck(deliveryTag, false);
		} catch (Exception e) {
			log.warn("【云快充】⬇️ 平台消息 ack 失败, deliveryTag: {}", deliveryTag, e);
		}
	}
}
