package com.csf.vcpp.ykc.utils;

import com.csf.vcpp.upstream.UpstreamEvent;
import com.csf.vcpp.ykc.enums.FrameType;

/**
 * 云快充帧类型 -> 平台统一上行事件标识映射。
 * <p>
 * 业务事件归一化为 {@link UpstreamEvent}；未纳入平台业务处理的运营/应答帧暂沿用原始帧名。
 * </p>
 */
public final class YkcUpstreamEventMapper {

	private YkcUpstreamEventMapper() {
	}

	public static String map(FrameType frameType) {
		if (frameType == null) {
			return null;
		}
		return switch (frameType) {
			case REMOTE_CHARGE_ACK, REMOTE_CHARGE2_ACK, REMOTE_PARALLEL_CHARGE_ACK, CHARGE_MOTOR_START ->
				UpstreamEvent.START_CHARGE_RESULT;
			case HANDSHAKE -> UpstreamEvent.HANDSHAKE;
			case PARAM_CONFIG -> UpstreamEvent.PARAM_CONFIG;
			case CHARGING_BMS_QA -> UpstreamEvent.BMS_DEMAND;
			case CHARGING_BMS_STATUS -> UpstreamEvent.BMS_STATUS;
			case CHARGING_BMS_STOP -> UpstreamEvent.BMS_STOP;
			case REAL_TIME_DATA_UP -> UpstreamEvent.REAL_TIME_DATA;
			case TRADE_UP, TRADE_UP2, DV_TRADE_UP -> UpstreamEvent.TRADE_BILL;
			default -> frameType.name();
		};
	}
}
