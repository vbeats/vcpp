package com.csf.vcpp.upstream;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 上行数据上报门面。
 * <p>
 * 传输实现（RabbitMQ / MQTT）通过配置 {@code vcpp.mq.type} 二选一，启动时校验恰好存在一个生效实现，
 * 避免双发布或漏发布。
 * </p>
 */
@Slf4j
@Component
public class UpstreamPublisherGateway implements UpstreamPublisher {

	private final List<UpstreamPublisher> publishers;

	public UpstreamPublisherGateway(ObjectProvider<UpstreamPublisher> provider) {
		this.publishers = provider.orderedStream()
				.filter(p -> !(p instanceof UpstreamPublisherGateway))
				.toList();
		if (publishers.isEmpty()) {
			throw new IllegalStateException("未找到生效的上行传输实现（UpstreamPublisher），请检查 vcpp.mq.type 配置");
		}
		if (publishers.size() > 1) {
			throw new IllegalStateException("检测到多个上行传输实现同时生效，请检查 vcpp.mq.type 配置: " + publishers);
		}
		log.info("【vcpp】当前上行传输实现: {}", publishers.get(0).getClass().getSimpleName());
	}

	@Override
	public void publishData(String deviceNo, String event, String rawEvent, Object payload) {
		publishers.forEach(p -> p.publishData(deviceNo, event, rawEvent, payload));
	}

	@Override
	public void publishOps(String deviceNo, String event, String rawEvent, Object payload) {
		publishers.forEach(p -> p.publishOps(deviceNo, event, rawEvent, payload));
	}

	@Override
	public void publishTrade(String deviceNo, String event, String rawEvent, Object payload) {
		publishers.forEach(p -> p.publishTrade(deviceNo, event, rawEvent, payload));
	}
}
