package com.csf.vcpp.upstream;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ListableBeanFactory;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 上行数据上报门面。
 * <p>
 * 传输实现（RabbitMQ / MQTT）通过配置 {@code vcpp.transfer.type} 三选一（none / rabbit / mqtt），
 * 启动时校验至多存在一个生效实现，避免双发布；{@code none} 时不注册任何传输实现，
 * 本门面作为空实现（离线运行：不对外发送数据，也不接收平台指令）。
 * </p>
 */
@Slf4j
@Component
public class UpstreamPublisherGateway implements UpstreamPublisher {

	private final List<UpstreamPublisher> publishers;

	public UpstreamPublisherGateway(ListableBeanFactory beanFactory) {
		List<UpstreamPublisher> list = new ArrayList<>();
		for (String beanName : beanFactory.getBeanNamesForType(UpstreamPublisher.class)) {
			// 跳过本门面自身，避免构造期自引用
			if ("upstreamPublisherGateway".equals(beanName)) {
				continue;
			}
			list.add(beanFactory.getBean(beanName, UpstreamPublisher.class));
		}
		this.publishers = List.copyOf(list);
		if (publishers.size() > 1) {
			throw new IllegalStateException("检测到多个上行传输实现同时生效，请检查 vcpp.transfer.type 配置: " + publishers);
		}
		if (publishers.isEmpty()) {
			log.info("【vcpp】当前上行传输实现: 无（离线运行，不对外发送数据，也不接收平台指令）");
		} else {
			log.info("【vcpp】当前上行传输实现: {}", publishers.get(0).getClass().getSimpleName());
		}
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
