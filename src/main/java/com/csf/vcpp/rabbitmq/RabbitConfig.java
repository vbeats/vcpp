package com.csf.vcpp.rabbitmq;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 与上层平台交互的 RabbitMQ 拓扑声明。
 * <p>
 * 下行：平台发布到主题交换机 {@value #EXCHANGE}，路由键 {@value #CMD_ROUTING_KEY} 投递到队列 {@value #CMD_QUEUE}。
 * 上行：设备数据按路由键 {@code vcpp.data|ops|trade.{桩号}} 发布到同一交换机，由平台侧按需绑定消费。
 * </p>
 */
@Configuration
public class RabbitConfig {

	/**
	 * 平台交互主题交换机
	 */
	public static final String EXCHANGE = "vcpp.exchange";

	/**
	 * 平台下行指令队列
	 */
	public static final String CMD_QUEUE = "vcpp.cmd";

	/**
	 * 平台下行指令路由键
	 */
	public static final String CMD_ROUTING_KEY = "vcpp.cmd";

	/**
	 * 上行数据路由键前缀：设备状态 / 一般数据
	 */
	public static final String DATA_ROUTING_KEY_PREFIX = "vcpp.data.";

	/**
	 * 上行数据路由键前缀：登录 / 电价等运营信息
	 */
	public static final String OPS_ROUTING_KEY_PREFIX = "vcpp.ops.";

	/**
	 * 上行数据路由键前缀：订单
	 */
	public static final String TRADE_ROUTING_KEY_PREFIX = "vcpp.trade.";

	@Bean
	public TopicExchange vcppExchange() {
		return new TopicExchange(EXCHANGE, true, false);
	}

	@Bean
	public Queue cmdQueue() {
		return new Queue(CMD_QUEUE, true);
	}

	@Bean
	public Binding cmdBinding(Queue cmdQueue, TopicExchange vcppExchange) {
		return BindingBuilder.bind(cmdQueue).to(vcppExchange).with(CMD_ROUTING_KEY);
	}
}
