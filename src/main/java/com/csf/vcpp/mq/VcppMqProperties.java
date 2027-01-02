package com.csf.vcpp.mq;

import lombok.Getter;
import lombok.Setter;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * MQ 传输配置：{@code vcpp.transfer.type} 决定传输方式，none（默认，离线运行）/ rabbit / mqtt 三选一、互斥。
 */
@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "vcpp.transfer")
public class VcppMqProperties implements InitializingBean {

	/** 传输类型：none（默认，离线运行）/ rabbit / mqtt */
	private String type = "none";

	private Mqtt mqtt = new Mqtt();

	@Override
	public void afterPropertiesSet() {
		// 与 @ConditionalOnProperty 的精确匹配保持一致，不接受大小写或空白变体，避免条件不匹配导致双传输都未注册
		if (!"none".equals(type) && !"rabbit".equals(type) && !"mqtt".equals(type)) {
			throw new IllegalArgumentException("不支持的 vcpp.transfer.type: " + type + "（仅支持 none、rabbit 或 mqtt）");
		}
		if ("mqtt".equals(type) && !StringUtils.hasText(mqtt.getUrl())) {
			throw new IllegalArgumentException("vcpp.transfer.type=mqtt 时必须配置 vcpp.transfer.mqtt.url");
		}
		if (!StringUtils.hasText(mqtt.getClientIdPrefix())) {
			mqtt.setClientIdPrefix("vcpp");
		}
		if (!StringUtils.hasText(mqtt.getTopicPrefix())) {
			mqtt.setTopicPrefix("vcpp");
		}
	}

	public boolean isNone() {
		return "none".equals(type);
	}

	public boolean isMqtt() {
		return "mqtt".equals(type);
	}

	public boolean isRabbit() {
		return "rabbit".equals(type);
	}

	@Getter
	@Setter
	public static class Mqtt {

		private String url = "tcp://127.0.0.1:1883";

		private String username;

		private String password;

		private int qos = 1;

		private int keepAlive = 30;

		private int connectionTimeout = 10;

		private boolean autoStartup = true;

		private boolean cleanStart = true;

		private long sessionExpirySeconds = 0L;

		private String topicPrefix = "vcpp";

		private String clientIdPrefix = "vcpp";

		private String orderSharedGroup = "vcpp-order";

		private long orderSessionExpirySeconds = 86400L;

		private boolean clearSessionOnShutdown = true;

		private long reconnectDelaySeconds = 5L;
	}
}
