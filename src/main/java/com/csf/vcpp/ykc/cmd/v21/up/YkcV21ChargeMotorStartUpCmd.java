package com.csf.vcpp.ykc.cmd.v21.up;

import com.csf.vcpp.annotation.ProtocolCmd;
import com.csf.vcpp.upstream.UpstreamEvent;
import com.csf.vcpp.upstream.UpstreamPublisherGateway;
import com.csf.vcpp.utils.BcdUtil;
import com.csf.vcpp.ykc.cmd.v21.down.YkcV21ChargeMotorStartAckDownCmd;
import com.csf.vcpp.ykc.enums.FrameType;
import com.csf.vcpp.ykc.executor.YkcUpAckCmd;
import com.csf.vcpp.ykc.model.YkcMsgData;
import io.netty.channel.Channel;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

import static com.csf.vcpp.ykc.consts.YkcProtocolConst.V21;

/**
 * 0x4F 充电机启动完成 → 平台确认 0x4E
 */
@Service
@ProtocolCmd(value = FrameType.CHARGE_MOTOR_START, protocols = {V21})
public class YkcV21ChargeMotorStartUpCmd extends YkcUpAckCmd {

	private final UpstreamPublisherGateway publisher;

	public YkcV21ChargeMotorStartUpCmd(YkcV21ChargeMotorStartAckDownCmd startAckDownCmd,
									   UpstreamPublisherGateway publisher) {
		super(FrameType.CHARGE_MOTOR_START, startAckDownCmd, true);
		this.publisher = publisher;
	}

	@Override
	protected byte[] resultBytes(String versionLabel, YkcMsgData data) {
		return new byte[]{0x00}; // 启动结果: 0x00 成功
	}

	@Override
	public void execute(Channel channel, String versionLabel, YkcMsgData data) {
		super.execute(channel, versionLabel, data);
		String deviceNo = BcdUtil.bcdBytesToHex(data.getDeviceNoBytes());
		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("tradeNo", data.getTradeNo());
		payload.put("deviceNo", deviceNo);
		payload.put("gunNo", data.getGunNo() & 0xFF);
		payload.put("startResult", 0x00);
		payload.put("versionLabel", versionLabel);
		publisher.publishData(deviceNo, UpstreamEvent.START_CHARGE_RESULT, FrameType.CHARGE_MOTOR_START.name(), payload);
	}
}
