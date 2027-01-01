package com.csf.vcpp.rabbitmq;

import com.csf.vcpp.config.AppConfig;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.FanoutExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.DependsOn;

import java.util.HashMap;
import java.util.Map;

/**
 * RabbitMQ 拓扑声明（全部 fanout，无路由键），上层平台由使用方自行实现。
 * <p>
 * 仅在 {@code vcpp.mq.type=rabbit}（缺省）时生效，与 MQTT 传输互斥。
 * </p>
 */
@Configuration
@DependsOn("appConfig")
@ConditionalOnProperty(name = "vcpp.mq.type", havingValue = "rabbit", matchIfMissing = true)
public class RabbitConfig {

	/** 指令下发交换机 */
	public static final String EXCHANGE_CMD = "vcpp.cmd";

	/** 充电实时数据交换机 */
	public static final String EXCHANGE_DATA = "vcpp.data";

	/** 交易记录交换机 */
	public static final String EXCHANGE_ORDER = "vcpp.order";

	/** 实例指令队列前缀：vcpp.queue.{id} */
	public static final String CMD_QUEUE_PREFIX = "vcpp.queue.";

	private final AppConfig appConfig;

	public RabbitConfig(AppConfig appConfig) {
		this.appConfig = appConfig;
	}

	/** 当前实例的指令队列名，依赖 AppConfig.id 初始化完成 */
	public String cmdQueueName() {
		return CMD_QUEUE_PREFIX + appConfig.getId();
	}

	@Bean
	public FanoutExchange vcppCmdExchange() {
		return new FanoutExchange(EXCHANGE_CMD, true, false);
	}

	@Bean
	public FanoutExchange vcppDataExchange() {
		return new FanoutExchange(EXCHANGE_DATA, true, false);
	}

	@Bean
	public FanoutExchange vcppOrderExchange() {
		return new FanoutExchange(EXCHANGE_ORDER, true, false);
	}

	/**
	 * 实例指令队列：持久化 + 自动删除（不能声明为非持久化的非独占队列，RabbitMQ 已禁止 transient_nonexcl_queues），
	 * 实例在线期间队列空闲属正常情况，不设置 x-expires，避免空闲被误删；
	 * 仅在实例下线（无消费者）后由 autoDelete 删除且不残留积压指令，
	 * x-message-ttl 限制指令有效期（30 秒，消息消费侧另有 eventTime 20 秒校验）。
	 */
	@Bean
	public Queue cmdQueue() {
		Map<String, Object> args = new HashMap<>();
		args.put("x-message-ttl", 30000);
		return new Queue(cmdQueueName(), true, false, true, args);
	}

	@Bean
	public Binding cmdBinding(Queue cmdQueue, FanoutExchange vcppCmdExchange) {
		return BindingBuilder.bind(cmdQueue).to(vcppCmdExchange);
	}
}
