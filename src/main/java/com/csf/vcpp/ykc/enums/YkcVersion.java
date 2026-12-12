package com.csf.vcpp.ykc.enums;

import com.csf.vcpp.ykc.consts.YkcProtocolConst;
import lombok.Getter;

import java.util.EnumSet;
import java.util.Set;

/**
 * 云快充协议版本能力模型。
 * <p>
 * 一个版本 = 一组「帧结构参数」+ 一组「支持的帧类型」。
 * 指令执行器只需按 {@code @ProtocolCmd(protocols = {V15, V16})} 声明自己支持的版本，
 * 注册表在启动时会用 {@link #supports(FrameType)} 做版本对应关系校验。
 * </p>
 * <p>
 * 版本对应关系修正要点（相对历史实现）：
 * </p>
 * <ul>
 *     <li>交易记录：V1.5 / V1.6 为 {@code 0x3B}；V1.7 起为 {@code 0x3D}（历史实现只在 V15/V16 注册了 0x3B）。</li>
 *     <li>数据长度域：V1.5 ~ V1.8 为 1 字节；V2.1 起为 2 字节。</li>
 *     <li>发送时间域：仅 V2.1 起存在（CP56Time2a，7 字节）。</li>
 *     <li>计费模型：V1.5 ~ V1.8 固定 4 段（尖峰平谷），深谷扩展为 5 段（按消息体长度识别）；V2.1 段数由「费率数量」字段决定。</li>
 *     <li>二维码：V1.5 补充协议 0xF0/0xF1；V1.6 补充协议 0x9C/0x9E + 0x9B；V2.1 为 0x5A/0x5B。</li>
 *     <li>深谷电价（云电）方案：V1.x 全版本可选，计费模型应答 0x0B（替代 0x0A）、计费模型设置 0x85（替代 0x58）、
 *     交易记录 0xB3（在 0x3B 基础上增加深谷 16 字节），应答帧 0x57 / 0x40 不变。</li>
 * </ul>
 */
@Getter
public enum YkcVersion {

	V15(YkcProtocolConst.V15, "云快充1.5", 1, false, FrameType.TRADE_UP, 4, false),
	V16(YkcProtocolConst.V16, "云快充1.6", 1, false, FrameType.TRADE_UP, 4, false),
	V17(YkcProtocolConst.V17, "云快充1.7", 1, false, FrameType.TRADE_UP2, 4, false),
	V18(YkcProtocolConst.V18, "云快充1.8", 1, false, FrameType.TRADE_UP2, 4, false),
	V21(YkcProtocolConst.V21, "云快充2.1", 2, true, FrameType.TRADE_UP2, 0, true),
	;

	/**
	 * 所有版本通用的帧类型。
	 * <p>
	 * 用内部类持有：枚举常量的构造先于普通静态字段初始化，直接声明静态常量会拿到 null。
	 * </p>
	 */
	private static final class Frames {

		static final Set<FrameType> BASE = EnumSet.of(
			// ---------- 注册 / 心跳 ----------
			FrameType.LOGIN, FrameType.LOGIN_ACK,
			FrameType.HEARTBEAT, FrameType.HEARTBEAT_ACK,
			FrameType.BILLING_MODEL_VERIFY, FrameType.BILLING_MODEL_VERIFY_ACK,
			FrameType.BILLING_MODEL, FrameType.BILLING_MODEL_ACK,
			// ---------- 实时数据 ----------
			FrameType.REAL_TIME_DATA, FrameType.REAL_TIME_DATA_UP,
			FrameType.HANDSHAKE, FrameType.PARAM_CONFIG, FrameType.CHARGE_FINISH, FrameType.ERROR,
			FrameType.CHARGING_BMS_STOP, FrameType.CHARGING_MOTOR_STOP,
			FrameType.CHARGING_BMS_QA, FrameType.CHARGING_BMS_STATUS,
			// ---------- 运营交互 ----------
			// 注意：0x31~0x34（申请/远程启动充电）仅 V1.5~V1.7 支持，V1.8 起由 0xA5~0xA8 替代
			FrameType.REMOTE_STOP_ACK, FrameType.REMOTE_STOP,
			FrameType.TRADE_ACK,
			FrameType.BALANCE_UPDATE_ACK, FrameType.BALANCE_UPDATE,
			FrameType.CARD_SYNC_ACK, FrameType.CARD_SYNC,
			FrameType.CARD_CLEAR_ACK, FrameType.CARD_CLEAR,
			FrameType.CARD_QUERY_UP, FrameType.CARD_QUERY_ACK,
			// ---------- 平台设置 ----------
			FrameType.PARAM_SETTING_ACK, FrameType.PARAM_SETTING,
			FrameType.TIME_SYNC_ACK, FrameType.TIME_SYNC,
			FrameType.BILLING_MODEL_SETTING_ACK, FrameType.BILLING_MODEL_SETTING,
			// ---------- 车位锁 ----------
			FrameType.LOCK_UP, FrameType.REMOTE_LOCK, FrameType.REMOTE_LOCK_ACK,
			// ---------- 远程维护 ----------
			FrameType.REMOTE_RESTART_ACK, FrameType.REMOTE_RESTART,
			FrameType.REMOTE_UPDATE_ACK, FrameType.REMOTE_UPDATE,
			// ---------- 并充模式 ----------
				FrameType.PARALLEL_CHARGE, FrameType.PARALLEL_CHARGE_ACK,
				FrameType.REMOTE_PARALLEL_CHARGE_ACK, FrameType.REMOTE_PARALLEL_CHARGE);
	}

	private final String label;

	private final String desc;

	/**
	 * 数据长度域字节数：V1.x = 1，V2.1 = 2
	 */
	private final int lengthFieldLength;

	/**
	 * 是否携带 7 字节 CP56Time2a 发送时间域
	 */
	private final boolean sendTimeField;

	/**
	 * 该版本使用的交易记录帧类型（0x3B / 0x3D）
	 */
	private final FrameType tradeRecordFrameType;

	/**
	 * 计费模型固定费率段数；0 表示由「费率数量」字段动态决定（V2.1）
	 */
	private final int billingSectionCount;

	/**
	 * 计费模型费率段数是否由报文动态决定
	 */
	private final boolean variableBillingSections;

	/**
	 * 该版本支持的全部帧类型
	 */
	private final Set<FrameType> supportedFrames;

	YkcVersion(String label, String desc, int lengthFieldLength, boolean sendTimeField,
	            FrameType tradeRecordFrameType, int billingSectionCount, boolean variableBillingSections) {
		this.label = label;
		this.desc = desc;
		this.lengthFieldLength = lengthFieldLength;
		this.sendTimeField = sendTimeField;
		this.tradeRecordFrameType = tradeRecordFrameType;
		this.billingSectionCount = billingSectionCount;
		this.variableBillingSections = variableBillingSections;
		this.supportedFrames = buildSupportedFrames(this, tradeRecordFrameType);
	}

	private static Set<FrameType> buildSupportedFrames(YkcVersion version, FrameType tradeRecordFrameType) {
		Set<FrameType> frames = EnumSet.copyOf(Frames.BASE);
		frames.add(tradeRecordFrameType);

		// 深谷电价（云电）方案：V1.x 全版本可选支持上行交易记录 0xB3。
		// 下行 0x0B / 0x85 是 0x0A / 0x58 的深谷编码，由同一执行器按费率段数选择帧类型，不单独注册。
		if (!version.variableBillingSections) {
			frames.add(FrameType.DV_TRADE_UP);
		}

		switch (version) {
			case V15 -> {
				// 0x31~0x34（申请/远程启动充电）仅 V1.5 ~ V1.7 支持，V1.8 起由 0xA5~0xA8 替代
				frames.addAll(EnumSet.of(
						FrameType.APPLY_CHARGE, FrameType.APPLY_CHARGE_ACK,
						FrameType.REMOTE_CHARGE_ACK, FrameType.REMOTE_CHARGE,
						FrameType.QR_PREFIX, FrameType.QR_PREFIX_ACK));
			}
			case V16 -> frames.addAll(EnumSet.of(
					FrameType.APPLY_CHARGE, FrameType.APPLY_CHARGE_ACK,
					FrameType.REMOTE_CHARGE_ACK, FrameType.REMOTE_CHARGE,
					FrameType.QR_PREFIX, FrameType.QR_PREFIX_ACK,
					FrameType.QR_SEND, FrameType.QR_SEND2, FrameType.QR_SEND_ACK));
			case V17 -> {
				// 0x31~0x34 + 交易记录帧；V1.7 相对 V1.6 只调整了交易记录帧
				frames.addAll(EnumSet.of(
						FrameType.APPLY_CHARGE, FrameType.APPLY_CHARGE_ACK,
						FrameType.REMOTE_CHARGE_ACK, FrameType.REMOTE_CHARGE));
			}
			case V18 -> frames.addAll(EnumSet.of(
					FrameType.MAX_POWER, FrameType.MAX_POWER_ACK,
					FrameType.APPLY_CHARGE2, FrameType.APPLY_CHARGE2_ACK,
					FrameType.REMOTE_CHARGE2, FrameType.REMOTE_CHARGE2_ACK));
			case V21 -> frames.addAll(EnumSet.of(
					FrameType.MAX_POWER, FrameType.MAX_POWER_ACK,
					FrameType.APPLY_CHARGE2, FrameType.APPLY_CHARGE2_ACK,
					FrameType.REMOTE_CHARGE2, FrameType.REMOTE_CHARGE2_ACK,
					FrameType.DEVICE_ERROR, FrameType.DEVICE_ERROR_ACK,
					FrameType.DEVICE_ERROR_RESET, FrameType.DEVICE_ERROR_RESET_ACK,
					FrameType.TRADE_LOG, FrameType.TRADE_LOG_ACK,
					FrameType.CHARGE_MOTOR_START, FrameType.CHARGE_MOTOR_START_ACK,
					FrameType.QR_SETTING, FrameType.QR_SETTING_ACK,
					FrameType.PLATFORM_CONNECT, FrameType.PLATFORM_CONNECT_ACK,
					FrameType.PARAM_SETTING2, FrameType.PARAM_SETTING2_ACK,
					FrameType.KEY_UPDATE, FrameType.KEY_UPDATE_ACK,
					FrameType.LOG, FrameType.LOG_ACK,
					FrameType.VIN_UPLOAD, FrameType.VIN_UPLOAD_ACK));
		}
		return frames;
	}

	public boolean supports(FrameType frameType) {
		return frameType != null && supportedFrames.contains(frameType);
	}

	/**
	 * 是否为交易记录上送帧（0x3B / 0x3D）
	 */
	public boolean isTradeRecord(FrameType frameType) {
		return tradeRecordFrameType == frameType;
	}

	/**
	 * 深谷（第 5 段）计费模型是否可用：V1.5 起为可选扩展，V2.1 由费率数量天然支持
	 */
	public boolean deepValleyCapable() {
		return variableBillingSections || this == V15 || this == V16 || this == V17 || this == V18;
	}

	/**
	 * 是否按深谷电价（云电）方案收发计费模型：V1.x 且费率段数为 5（尖/峰/平/谷/深谷）
	 */
	public boolean useDeepValleyFrames(int sectionCount) {
		return !variableBillingSections && sectionCount == 5;
	}

	/**
	 * 计费模型请求应答帧：深谷方案为 0x0B，否则 0x0A
	 */
	public FrameType billingModelAckFrame(int sectionCount) {
		return useDeepValleyFrames(sectionCount) ? FrameType.DV_BILLING_MODEL_ACK : FrameType.BILLING_MODEL_ACK;
	}

	/**
	 * 计费模型设置帧：深谷方案为 0x85，否则 0x58
	 */
	public FrameType billingModelSettingFrame(int sectionCount) {
		return useDeepValleyFrames(sectionCount) ? FrameType.DV_BILLING_MODEL_SETTING : FrameType.BILLING_MODEL_SETTING;
	}

	private static final Set<String> LABELS = EnumSet.allOf(YkcVersion.class).stream()
			.map(YkcVersion::getLabel)
			.collect(java.util.stream.Collectors.toUnmodifiableSet());

	public static boolean isSupported(String label) {
		return label != null && LABELS.contains(label);
	}

	public static YkcVersion of(String label) {
		for (YkcVersion version : values()) {
			if (version.label.equals(label)) {
				return version;
			}
		}
		throw new IllegalArgumentException("不支持的云快充协议版本: " + label);
	}
}
