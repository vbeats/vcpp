package com.csf.vcpp.upstream;

/**
 * 平台统一上行事件标识，协议无关，作为上层平台数据处理/落库的依据。
 * <p>
 * 与具体充电协议帧解耦：同一业务事件在不同协议/版本下可能对应多个帧，
 * 原始帧名保存在 {@link UpstreamDataMsg#getRawEvent()}，仅用于溯源。
 * </p>
 */
public final class UpstreamEvent {

	// ---------------- 充电业务 ----------------

	/** 申请启动充电（0x31 / 0xA1 / 0xA5，桩侧刷卡 / VIN 申请） */
	public static final String START_CHARGE_REQUEST = "START_CHARGE_REQUEST";

	/** 启机结果（含远程启机回复、并充启机回复、充电机启动完成等） */
	public static final String START_CHARGE_RESULT = "START_CHARGE_RESULT";

	/** 停止充电结果（0x35 远程停机命令回复） */
	public static final String STOP_CHARGE_RESULT = "STOP_CHARGE_RESULT";

	/** 充电结束（0x19） */
	public static final String CHARGE_FINISH = "CHARGE_FINISH";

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

	/** 充电阶段充电机中止 */
	public static final String MOTOR_STOP = "MOTOR_STOP";

	/** 充电错误报文（0x1B） */
	public static final String CHARGE_ERROR = "CHARGE_ERROR";

	/** 实时监测数据 */
	public static final String REAL_TIME_DATA = "REAL_TIME_DATA";

	/** 交易账单 */
	public static final String TRADE_BILL = "TRADE_BILL";

	// ---------------- 设备 / 运营运维 ----------------

	/** 计费模型验证请求（0x05） */
	public static final String BILLING_MODEL_VERIFY = "BILLING_MODEL_VERIFY";

	/** 计费模型请求（0x09） */
	public static final String BILLING_MODEL_REQUEST = "BILLING_MODEL_REQUEST";

	/** 计费模型设置应答（0x57） */
	public static final String BILLING_MODEL_SETTING_RESULT = "BILLING_MODEL_SETTING_RESULT";

	/** 对时设置应答（0x55） */
	public static final String TIME_SYNC_RESULT = "TIME_SYNC_RESULT";

	/** 工作参数设置应答（0x51） */
	public static final String PARAM_SETTING_RESULT = "PARAM_SETTING_RESULT";

	/** 参数设置(二)应答（0x5E） */
	public static final String PARAM_SETTING2_RESULT = "PARAM_SETTING2_RESULT";

	/** 默认最大功率应答（0x59） */
	public static final String MAX_POWER_RESULT = "MAX_POWER_RESULT";

	/** 二维码设置应答（0x5A） */
	public static final String QR_SETTING_RESULT = "QR_SETTING_RESULT";

	/** 平台连接模式设置应答（0x5C） */
	public static final String PLATFORM_CONNECT_RESULT = "PLATFORM_CONNECT_RESULT";

	/** 二维码前缀应答（0xF1） */
	public static final String QR_PREFIX_RESULT = "QR_PREFIX_RESULT";

	/** 平台下发二维码应答（0x9B） */
	public static final String QR_SEND_RESULT = "QR_SEND_RESULT";

	/** 余额更新应答（0x41） */
	public static final String BALANCE_UPDATE_RESULT = "BALANCE_UPDATE_RESULT";

	/** 离线卡数据同步应答（0x43） */
	public static final String CARD_SYNC_RESULT = "CARD_SYNC_RESULT";

	/** 离线卡数据清除应答（0x45） */
	public static final String CARD_CLEAR_RESULT = "CARD_CLEAR_RESULT";

	/** 离线卡数据查询应答（0x47） */
	public static final String CARD_QUERY_RESULT = "CARD_QUERY_RESULT";

	/** 地锁数据上送（0x61） */
	public static final String LOCK_UP = "LOCK_UP";

	/** 遥控地锁应答（0x63） */
	public static final String REMOTE_LOCK_RESULT = "REMOTE_LOCK_RESULT";

	/** 远程重启应答（0x91） */
	public static final String REMOTE_RESTART_RESULT = "REMOTE_RESTART_RESULT";

	/** 远程更新应答（0x93） */
	public static final String REMOTE_UPDATE_RESULT = "REMOTE_UPDATE_RESULT";

	/** 密钥更新应答（0x95） */
	public static final String KEY_UPDATE_RESULT = "KEY_UPDATE_RESULT";

	/** 日志召唤应答（0x97） */
	public static final String LOG_CALL_RESULT = "LOG_CALL_RESULT";

	/** 交易记录召唤确认（0x4C） */
	public static final String TRADE_RECALL_RESULT = "TRADE_RECALL_RESULT";

	/** 设备故障上送（0x50） */
	public static final String DEVICE_ERROR = "DEVICE_ERROR";

	/** 设备故障复位上送（0x4B） */
	public static final String DEVICE_ERROR_RESET = "DEVICE_ERROR_RESET";

	/** VIN 上报（0xA9） */
	public static final String VIN_UPLOAD = "VIN_UPLOAD";

	private UpstreamEvent() {
	}
}
