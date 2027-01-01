package com.csf.vcpp.ykc.cmd.v15.up;

import com.csf.vcpp.annotation.ProtocolCmd;
import com.csf.vcpp.upstream.UpstreamEvent;
import com.csf.vcpp.upstream.UpstreamPublisherGateway;
import com.csf.vcpp.utils.BcdUtil;
import com.csf.vcpp.ykc.enums.FrameType;
import com.csf.vcpp.ykc.executor.YkcCmdExecutor;
import com.csf.vcpp.ykc.model.YkcMsgData;
import com.csf.vcpp.ykc.utils.YkcExceptionUtil;
import io.netty.buffer.ByteBuf;
import io.netty.channel.Channel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

import static com.csf.vcpp.ykc.consts.YkcProtocolConst.*;

@Service
@Slf4j
@RequiredArgsConstructor
@ProtocolCmd(value = FrameType.CHARGING_MOTOR_STOP, protocols = {V15, V16, V17, V18, V21})
public class YkcV15ChargingMotorStopUpCmd extends YkcCmdExecutor { // 充电阶段充电机中止

	private final UpstreamPublisherGateway publisher;

	@Override
	public void execute(Channel channel, String versionLabel, YkcMsgData data) {
		ByteBuf body = data.getMsgBody();

		byte[] tradeNoBytes = new byte[16];
		body.readBytes(tradeNoBytes);
		String tradeNo = BcdUtil.toString(tradeNoBytes);  // 交易流水号

		byte[] deviceNoBytes = new byte[7];
		body.readBytes(deviceNoBytes);
		String deviceNo = BcdUtil.bcdBytesToHex(deviceNoBytes);  // 桩号

		byte gunNo = body.readByte();// 枪号

		// 充电机中止充电原因
		String motorStopReason = YkcExceptionUtil.parseMotorStopReason(body.readByte());

		// 充电机中止充电故障原因
		byte[] faultBytes = new byte[2];
		body.readBytes(faultBytes);
		String motorFaultReason = YkcExceptionUtil.parseMotorFaultReason(faultBytes);

		// 充电机中止充电错误原因
		String motorErrorReason = YkcExceptionUtil.parseMotorErrorReason(body.readByte());


		log.info("""
				【云快充】{} ⬆️ 充电阶段充电机中止 - 交易流水号: {}
				桩号: {}
				枪号: {}
				中止原因: {}
				故障原因: {}
				错误原因: {}
				---------------------------------
				""",
			versionLabel, tradeNo, deviceNo, gunNo, motorStopReason, motorFaultReason, motorErrorReason);

		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("tradeNo", tradeNo);
		payload.put("deviceNo", deviceNo);
		payload.put("gunNo", gunNo & 0xFF);
		payload.put("stopReason", motorStopReason);
		payload.put("faultReason", motorFaultReason);
		payload.put("errorReason", motorErrorReason);
		payload.put("versionLabel", versionLabel);
		publisher.publishData(deviceNo, UpstreamEvent.MOTOR_STOP, FrameType.CHARGING_MOTOR_STOP.name(), payload);
	}
}
