package com.csf.vcpp.upstream;

/**
 * 上行数据上报能力抽象。
 * <p>
 * 设备侧上行数据（状态 / 运营 / 订单）送往上层的抽象，上层平台由使用方自行实现，
 * 当前通过 RabbitMQ fanout 交换机投递：实时数据 -> {@code vcpp.data}，交易记录 -> {@code vcpp.order}。
 * 指令执行器通过本接口上报，更换传输介质（Kafka / 数据库）时只需提供另一个实现 Bean。
 * </p>
 */
public interface UpstreamPublisher {

	/**
	 * 充电实时数据 -> {@code vcpp.data}
	 *
	 * @param event    平台统一业务事件标识（协议无关，见 {@link UpstreamEvent}）
	 * @param rawEvent 原始协议帧名，仅用于溯源
	 */
	void publishData(String deviceNo, String event, String rawEvent, Object payload);

	/**
	 * 运营信息 -> {@code vcpp.data}
	 */
	void publishOps(String deviceNo, String event, String rawEvent, Object payload);

	/**
	 * 交易记录 -> {@code vcpp.order}
	 */
	void publishTrade(String deviceNo, String event, String rawEvent, Object payload);
}
