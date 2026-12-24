package com.csf.vcpp.upstream;

/**
 * 上行数据上报能力抽象。
 * <p>
 * 设备侧上行数据（状态 / 运营 / 订单）最终需要送到上层平台，
 * 当前通过 RabbitMQ 投递（路由键 {@code vcpp/data/{桩号}}、{@code vcpp/ops/{桩号}}、{@code vcpp/trade/{桩号}}）。
 * 指令执行器通过本接口上报，更换传输介质（Kafka / 数据库）时只需提供另一个实现 Bean。
 * </p>
 */
public interface UpstreamPublisher {

	/**
	 * 设备状态 / 一般数据：{@code vcpp/data/{桩号}}
	 */
	void publishData(String deviceNo, String event, Object payload);

	/**
	 * 登录 / 电价等运营信息：{@code vcpp/ops/{桩号}}
	 */
	void publishOps(String deviceNo, String event, Object payload);

	/**
	 * 订单：{@code vcpp/trade/{桩号}}
	 */
	void publishTrade(String deviceNo, String event, Object payload);
}
