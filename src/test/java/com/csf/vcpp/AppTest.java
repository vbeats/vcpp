package com.csf.vcpp;

import com.csf.vcpp.upstream.UpstreamPublisher;
import com.csf.vcpp.upstream.UpstreamPublisherGateway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Spring 上下文冒烟测试：默认 none（离线运行）模式下上下文可正常加载，
 * 仅上行发布门面生效（空实现），不注册 RabbitMQ / MQTT 传输。
 */
@SpringBootTest
public class AppTest {

	@Autowired
	private UpstreamPublisherGateway upstreamPublisherGateway;

	@Autowired
	private ApplicationContext context;

	@Test
	public void contextLoads() {
		assertNotNull(upstreamPublisherGateway);
		assertFalse(context.containsBean("rabbitConfig"));
		assertFalse(context.containsBean("rabbitUpstreamPublisher"));
		assertFalse(context.containsBean("platformCmdListener"));
		assertFalse(context.containsBean("mqttClientManager"));
		assertFalse(context.containsBean("mqttUpstreamPublisher"));
		assertFalse(context.containsBean("mqttCommandSubscriber"));
		assertEquals(1, context.getBeansOfType(UpstreamPublisher.class).size());
	}

}
