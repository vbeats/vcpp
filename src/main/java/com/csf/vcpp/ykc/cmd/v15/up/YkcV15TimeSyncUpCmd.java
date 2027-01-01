package com.csf.vcpp.ykc.cmd.v15.up;

import com.csf.vcpp.annotation.ProtocolCmd;
import com.csf.vcpp.upstream.UpstreamEvent;
import com.csf.vcpp.upstream.UpstreamPublisherGateway;
import com.csf.vcpp.utils.BcdUtil;
import com.csf.vcpp.utils.CP56Time2aUtil;
import com.csf.vcpp.ykc.enums.FrameType;
import com.csf.vcpp.ykc.executor.YkcCmdExecutor;
import com.csf.vcpp.ykc.model.YkcMsgData;
import io.netty.buffer.ByteBuf;
import io.netty.channel.Channel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

import static com.csf.vcpp.ykc.consts.YkcProtocolConst.*;

@Service
@Slf4j
@RequiredArgsConstructor
@ProtocolCmd(value = FrameType.TIME_SYNC_ACK, protocols = {V15, V16, V17, V18, V21})
public class YkcV15TimeSyncUpCmd extends YkcCmdExecutor { // 对时设置应答

	private final UpstreamPublisherGateway publisher;

	@Override
	public void execute(Channel channel, String versionLabel, YkcMsgData data) {
		ByteBuf body = data.getMsgBody();

		byte[] deviceNoBytes = new byte[7];
		body.readBytes(deviceNoBytes);
		String deviceNo = BcdUtil.bcdBytesToHex(deviceNoBytes);  // 桩号

		// 时间
		byte[] timeBytes = new byte[7];
		body.readBytes(timeBytes);
		LocalDateTime time = CP56Time2aUtil.decode(timeBytes);

		log.info("【云快充】{} ⬆️ 对时设置应答: 桩号 {} 设备时间: {}", versionLabel, deviceNo, time);

		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("deviceNo", deviceNo);
		payload.put("deviceTime", time == null ? null : time.toString());
		payload.put("versionLabel", versionLabel);
		publisher.publishOps(deviceNo, UpstreamEvent.TIME_SYNC_RESULT, FrameType.TIME_SYNC_ACK.name(), payload);
	}
}
