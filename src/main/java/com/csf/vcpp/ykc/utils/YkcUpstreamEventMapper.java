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
			case APPLY_CHARGE, APPLY_CHARGE2, PARALLEL_CHARGE -> UpstreamEvent.START_CHARGE_REQUEST;
			case REMOTE_CHARGE_ACK, REMOTE_CHARGE2_ACK, REMOTE_PARALLEL_CHARGE_ACK, CHARGE_MOTOR_START ->
				UpstreamEvent.START_CHARGE_RESULT;
			case REMOTE_STOP_ACK -> UpstreamEvent.STOP_CHARGE_RESULT;
			case CHARGE_FINISH -> UpstreamEvent.CHARGE_FINISH;
			case HANDSHAKE -> UpstreamEvent.HANDSHAKE;
			case PARAM_CONFIG -> UpstreamEvent.PARAM_CONFIG;
			case CHARGING_BMS_QA -> UpstreamEvent.BMS_DEMAND;
			case CHARGING_BMS_STATUS -> UpstreamEvent.BMS_STATUS;
			case CHARGING_BMS_STOP -> UpstreamEvent.BMS_STOP;
			case CHARGING_MOTOR_STOP -> UpstreamEvent.MOTOR_STOP;
			case ERROR -> UpstreamEvent.CHARGE_ERROR;
			case REAL_TIME_DATA_UP -> UpstreamEvent.REAL_TIME_DATA;
			case TRADE_UP, TRADE_UP2, DV_TRADE_UP -> UpstreamEvent.TRADE_BILL;
			case BILLING_MODEL_VERIFY -> UpstreamEvent.BILLING_MODEL_VERIFY;
			case BILLING_MODEL -> UpstreamEvent.BILLING_MODEL_REQUEST;
			case BILLING_MODEL_SETTING_ACK -> UpstreamEvent.BILLING_MODEL_SETTING_RESULT;
			case TIME_SYNC_ACK -> UpstreamEvent.TIME_SYNC_RESULT;
			case PARAM_SETTING_ACK -> UpstreamEvent.PARAM_SETTING_RESULT;
			case PARAM_SETTING2_ACK -> UpstreamEvent.PARAM_SETTING2_RESULT;
			case MAX_POWER_ACK -> UpstreamEvent.MAX_POWER_RESULT;
			case QR_SETTING_ACK -> UpstreamEvent.QR_SETTING_RESULT;
			case PLATFORM_CONNECT_ACK -> UpstreamEvent.PLATFORM_CONNECT_RESULT;
			case QR_PREFIX_ACK -> UpstreamEvent.QR_PREFIX_RESULT;
			case QR_SEND_ACK -> UpstreamEvent.QR_SEND_RESULT;
			case BALANCE_UPDATE_ACK -> UpstreamEvent.BALANCE_UPDATE_RESULT;
			case CARD_SYNC_ACK -> UpstreamEvent.CARD_SYNC_RESULT;
			case CARD_CLEAR_ACK -> UpstreamEvent.CARD_CLEAR_RESULT;
			case CARD_QUERY_UP -> UpstreamEvent.CARD_QUERY_RESULT;
			case LOCK_UP -> UpstreamEvent.LOCK_UP;
			case REMOTE_LOCK_ACK -> UpstreamEvent.REMOTE_LOCK_RESULT;
			case REMOTE_RESTART_ACK -> UpstreamEvent.REMOTE_RESTART_RESULT;
			case REMOTE_UPDATE_ACK -> UpstreamEvent.REMOTE_UPDATE_RESULT;
			case KEY_UPDATE_ACK -> UpstreamEvent.KEY_UPDATE_RESULT;
			case LOG_ACK -> UpstreamEvent.LOG_CALL_RESULT;
			case TRADE_LOG_ACK -> UpstreamEvent.TRADE_RECALL_RESULT;
			case DEVICE_ERROR -> UpstreamEvent.DEVICE_ERROR;
			case DEVICE_ERROR_RESET -> UpstreamEvent.DEVICE_ERROR_RESET;
			case VIN_UPLOAD -> UpstreamEvent.VIN_UPLOAD;
			default -> frameType.name();
		};
	}
}
