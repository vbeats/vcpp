package com.csf.vcpp.upstream;

/**
 * 平台统一上行事件标识，协议无关，作为上层平台数据处理/落库的依据。
 * <p>
 * 与具体充电协议帧解耦：同一业务事件在不同协议/版本下可能对应多个帧，
 * 原始帧名保存在 {@link UpstreamDataMsg#getRawEvent()}，仅用于溯源。
 * </p>
 */
public final class UpstreamEvent {

	/** 启机结果（含远程启机回复、并充启机回复、充电机启动完成等） */
	public static final String START_CHARGE_RESULT = "START_CHARGE_RESULT";

	/** 充电握手 */
	public static final String HANDSHAKE = "HANDSHAKE";

	/** 参数配置 */
	public static final String PARAM_CONFIG = "PARAM_CONFIG";

	/** 充电过程 BMS 需求与充电机输出 */
	public static final String BMS_DEMAND = "BMS_DEMAND";

	/** 充电过程 BMS 信息 */
	public static final String BMS_STATUS = "BMS_STATUS";

	/** 充电阶段 BMS 中止 */
	public static final String BMS_STOP = "BMS_STOP";

	/** 实时监测数据 */
	public static final String REAL_TIME_DATA = "REAL_TIME_DATA";

	/** 交易账单 */
	public static final String TRADE_BILL = "TRADE_BILL";

	private UpstreamEvent() {
	}
}
