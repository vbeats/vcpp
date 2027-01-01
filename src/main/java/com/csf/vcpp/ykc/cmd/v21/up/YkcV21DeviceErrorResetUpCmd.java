package com.csf.vcpp.ykc.cmd.v21.up;

import com.csf.vcpp.annotation.ProtocolCmd;
import com.csf.vcpp.upstream.UpstreamEvent;
import com.csf.vcpp.upstream.UpstreamPublisherGateway;
import com.csf.vcpp.utils.BcdUtil;
import com.csf.vcpp.utils.CP56Time2aUtil;
import com.csf.vcpp.ykc.cmd.v21.down.YkcV21DeviceErrorResetAckDownCmd;
import com.csf.vcpp.ykc.enums.FrameType;
import com.csf.vcpp.ykc.executor.YkcUpAckCmd;
import com.csf.vcpp.ykc.model.YkcMsgData;
import io.netty.buffer.ByteBuf;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

import static com.csf.vcpp.ykc.consts.YkcProtocolConst.V21;

/**
 * 0x4B 设备故障复位 → 平台确认 0x4A
 */
@Service
@ProtocolCmd(value = FrameType.DEVICE_ERROR_RESET, protocols = {V21})
public class YkcV21DeviceErrorResetUpCmd extends YkcUpAckCmd {

	private final UpstreamPublisherGateway publisher;

	public YkcV21DeviceErrorResetUpCmd(YkcV21DeviceErrorResetAckDownCmd resetAckDownCmd,
									   UpstreamPublisherGateway publisher) {
		super(FrameType.DEVICE_ERROR_RESET, resetAckDownCmd, false);
		this.publisher = publisher;
	}

	@Override
	protected void parseExtra(ByteBuf body, YkcMsgData data) {
		byte errorType = body.readByte();
		int errorCode = body.readUnsignedShortLE();
		byte[] timeBytes = new byte[7];
		body.readBytes(timeBytes);
		LocalDateTime time = CP56Time2aUtil.decode(timeBytes);
		Map<String, Object> extra = new LinkedHashMap<>();
		extra.put("errorType", errorType & 0xFF);
		extra.put("errorCode", errorCode);
		extra.put("resetTime", time == null ? null : time.toString());
		data.setExtra(extra);
	}

	@Override
	protected void afterParse(String versionLabel, YkcMsgData data) {
		String deviceNo = BcdUtil.bcdBytesToHex(data.getDeviceNoBytes());
		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("deviceNo", deviceNo);
		payload.put("gunNo", data.getGunNo() & 0xFF);
		if (data.getExtra() != null) {
			payload.putAll(data.getExtra());
		}
		payload.put("versionLabel", versionLabel);
		publisher.publishOps(deviceNo, UpstreamEvent.DEVICE_ERROR_RESET,
			FrameType.DEVICE_ERROR_RESET.name(), payload);
	}

	@Override
	protected byte[] resultBytes(String versionLabel, YkcMsgData data) {
		return new byte[]{0x00}; // 确认结果: 0x00 成功
	}
}
