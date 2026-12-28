package com.csf.vcpp;

import com.csf.vcpp.ykc.context.YkcServerContext;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class Application {

	public static void main(String[] args) {
		// 兜底：确保 JVM 退出前关闭全部设备连接并释放映射
		Runtime.getRuntime().addShutdownHook(new Thread(YkcServerContext::closeAll, "vcpp-shutdown-hook"));

		SpringApplication.run(Application.class, args);
	}
}
