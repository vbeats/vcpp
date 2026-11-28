package com.csf.vcpp.mqtt;

import com.alibaba.fastjson2.JSON;
import com.csf.vcpp.cmd.CmdMsg;
import com.csf.vcpp.ykc.context.YkcServerContext;
import com.csf.vcpp.ykc.enums.FrameType;
import com.csf.vcpp.ykc.enums.YkcVersion;
import com.csf.vcpp.ykc.executor.YkcCmdExecutor;
import io.netty.channel.Channel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.paho.mqttv5.common.MqttMessage;
import org.springframework.stereotype.Service;
import org.springframework.util.ObjectUtils;

@Slf4j
@Service
@RequiredArgsConstructor
public class MqttMsgService {

	public void handleMsg(String topic, MqttMessage message) {
		String msg = new String(message.getPayload());
		log.info("vcpp rec 平台消息⬇️: {}", msg);

		CmdMsg cmdMsg = JSON.parseObject(msg, CmdMsg.class);

		switch (cmdMsg.getProtocol()) {
			case "ykc" -> handleYkcCmd(cmdMsg);
		}
	}

	private void handleYkcCmd(CmdMsg cmdMsg) {

		String deviceNo = cmdMsg.getDeviceNo();
		Channel channel = YkcServerContext.getChannel(deviceNo);
		if (ObjectUtils.isEmpty(channel)) {
			log.warn("【云快充】⬇️ 桩号: {} 未在线, 指令丢弃: {}", deviceNo, cmdMsg.getCmdType());
			return;
		}

		String versionLabel = cmdMsg.getVersionLabel();

		// 启机指令按版本分流：V1.5~V1.7 使用 0x34，V1.8 起使用 0xA8（远程启机(二)）
		FrameType frameType = switch (cmdMsg.getCmdType()) {
			case LOGIN -> FrameType.LOGIN_ACK;
			case BILLING_MODEL -> FrameType.BILLING_MODEL_ACK;
			case TIME_SYNC -> FrameType.TIME_SYNC;
			case RESTART -> FrameType.REMOTE_RESTART;
			case START_CHARGE -> isV18Plus(versionLabel) ? FrameType.REMOTE_CHARGE2 : FrameType.REMOTE_CHARGE;
			case PARALLEL_CHARGE -> FrameType.REMOTE_PARALLEL_CHARGE;
			case STOP_CHARGE -> FrameType.REMOTE_STOP;
		};

		YkcCmdExecutor cmdExecutor = YkcServerContext.EXECUTER_MAP.get(versionLabel + "_" + frameType.getType());
		if (ObjectUtils.isEmpty(cmdExecutor)) {
			log.warn("【云快充】{} ⬇️ data 帧类型未实现cmd executor {}", versionLabel, frameType.getType());
			return;
		}

		cmdExecutor.execute(channel, versionLabel, cmdExecutor.covertCmdData2YkcMsgData(cmdMsg));
	}

	private boolean isV18Plus(String versionLabel) {
		return YkcVersion.isSupported(versionLabel)
				&& (YkcVersion.V18 == YkcVersion.of(versionLabel) || YkcVersion.V21 == YkcVersion.of(versionLabel));
	}
}
