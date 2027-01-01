package com.csf.vcpp.mq;

import org.springframework.util.StringUtils;

/**
 * MQTT topic 拼接工具，默认前缀 {@code vcpp}：
 * {@code vcpp/cmd}（指令下发）、{@code vcpp/data}（实时数据/运维事件）、{@code vcpp/order}（交易记录）。
 */
public final class VcppMqTopics {

	private VcppMqTopics() {
	}

	public static String cmd(String prefix) {
		return topic(prefix, "cmd");
	}

	public static String data(String prefix) {
		return topic(prefix, "data");
	}

	public static String order(String prefix) {
		return topic(prefix, "order");
	}

	/** 共享订阅 topic：$share/{group}/{topic} */
	public static String sharedOrder(String prefix, String group) {
		return "$share/" + group + "/" + order(prefix);
	}

	private static String topic(String prefix, String suffix) {
		String normalized = StringUtils.hasText(prefix) ? prefix.trim() : "vcpp";
		while (normalized.endsWith("/")) {
			normalized = normalized.substring(0, normalized.length() - 1);
		}
		return normalized + "/" + suffix;
	}
}
