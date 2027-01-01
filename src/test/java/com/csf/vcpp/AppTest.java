package com.csf.vcpp;

import com.csf.vcpp.upstream.UpstreamPublisherGateway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Spring 上下文冒烟测试：默认 RabbitMQ 模式下上下文可正常加载，并且上行发布门面唯一生效。
 */
@SpringBootTest(properties = {
		// 测试环境无 RabbitMQ broker，禁用监听容器自动启动，避免连接重试拖慢上下文启动
		"spring.rabbitmq.listener.simple.auto-startup=false"
})
public class AppTest {

	@Autowired
	private UpstreamPublisherGateway upstreamPublisherGateway;

	@Test
	public void contextLoads() {
		assertNotNull(upstreamPublisherGateway);
	}

}
