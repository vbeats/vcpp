package com.csf.vcpp;

import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@Slf4j
@SpringBootTest(properties = {
		// 测试环境无 RabbitMQ broker，禁用监听容器自动启动，避免连接重试拖慢上下文启动
		"spring.rabbitmq.listener.simple.auto-startup=false"
})
public class AppTest {


	@Test
	public void test() throws Exception {

	}

}
