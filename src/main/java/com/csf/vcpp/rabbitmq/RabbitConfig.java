package com.csf.vcpp.rabbitmq;

import com.csf.vcpp.config.AppConfig;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.FanoutExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.DependsOn;

import java.util.HashMap;
import java.util.Map;

/**
 * RabbitMQ 拓扑声明（全部 fanout，无路由键），上层平台由使用方自行实现。
 * <p>
 * 交换机：
 * <ul>
 *   <li>{@value #EXCHANGE_CMD}：指令下发，每个 vcpp 实例各自绑定 {@code vcpp.queue.{id}}，
 *       同一条指令每个实例都消费一遍；</li>
 *   <li>{@value #EXCHANGE_DATA}：vcpp 上送充电实时数据，由使用方自行声明队列绑定消费；</li>
 *   <li>{@value #EXCHANGE_ORDER}：vcpp 上送交易记录，由使用方自行声明队列绑定消费。</li>
 * </ul>
 * </p>
 */
@Configuration
@DependsOn("appConfig")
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
	 * 实例下线后由 autoDelete 删除且不残留积压指令；x-expires 兜底清理从未被消费的孤儿队列（5 分钟），
	 * x-message-ttl 限制指令有效期（30 秒，消息消费侧另有 eventTime 20 秒校验）。
	 */
	@Bean
	public Queue cmdQueue() {
		Map<String, Object> args = new HashMap<>();
		args.put("x-expires", 300000);
		args.put("x-message-ttl", 30000);
		return new Queue(cmdQueueName(), true, false, true, args);
	}

	@Bean
	public Binding cmdBinding(Queue cmdQueue, FanoutExchange vcppCmdExchange) {
		return BindingBuilder.bind(cmdQueue).to(vcppCmdExchange);
	}
}
