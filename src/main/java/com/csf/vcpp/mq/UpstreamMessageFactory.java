package com.csf.vcpp.mq;

import com.csf.vcpp.upstream.UpstreamDataMsg;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 上行消息体构造器：RabbitMQ / MQTT 发布器共用，保证两种传输序列化出的 JSON 完全一致。
 */
@Component
public class UpstreamMessageFactory {

	public UpstreamDataMsg<Object> build(String deviceNo, String event, String rawEvent, Object payload) {
		UpstreamDataMsg<Object> message = new UpstreamDataMsg<>();
		message.setEvent(event);
		message.setRawEvent(rawEvent);
		message.setDeviceNo(deviceNo);
		message.setGunNo(guessGunNo(payload));
		if (payload instanceof Map<?, ?> map && map.get("versionLabel") instanceof String versionLabel) {
			message.setVersionLabel(versionLabel);
		}
		message.setData(payload);
		return message;
	}

	private Integer guessGunNo(Object payload) {
		if (!(payload instanceof Map<?, ?> map)) {
			return null;
		}
		Object gun = map.get("gunNo");
		if (gun == null) {
			gun = map.get("枪号");
		}
		if (gun instanceof Number n) {
			return n.intValue();
		}
		if (gun instanceof String s) {
			try {
				return Integer.parseInt(s.trim());
			} catch (NumberFormatException ignored) {
				return null;
			}
		}
		return null;
	}
}
