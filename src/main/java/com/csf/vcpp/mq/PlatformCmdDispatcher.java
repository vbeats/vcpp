package com.csf.vcpp.mq;

import com.alibaba.fastjson2.JSON;
import com.csf.vcpp.cmd.CmdMsg;
import com.csf.vcpp.cmd.CmdType;
import com.csf.vcpp.ykc.context.YkcServerContext;
import com.csf.vcpp.ykc.context.YkcSession;
import com.csf.vcpp.ykc.enums.FrameType;
import com.csf.vcpp.ykc.enums.YkcVersion;
import com.csf.vcpp.ykc.executor.YkcCmdExecutor;
import com.csf.vcpp.ykc.model.YkcMsgData;
import io.netty.channel.Channel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.ObjectUtils;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;

/**
 * 平台下行指令的传输无关分发器：解析 JSON、校验协议与 eventTime、按版本/指令类型分发到桩协议执行器。
 * RabbitMQ 与 MQTT 订阅适配器只负责收取消息并在 {@link #dispatch(byte[])} 返回后完成各自 ack。
 */
@Slf4j
@Service
public class PlatformCmdDispatcher {

	/** 消息事件时间允许的最大偏差（秒）：消费时与当前系统时间相差超过该值视为过期消息丢弃 */
	private static final long EVENT_TIME_MAX_OFFSET_SECONDS = 20;

	/**
	 * 处理一条平台下行消息；所有异常均在此捕获并记录日志丢弃，不向上抛出。
	 */
	public void dispatch(byte[] body) {
		String message = new String(body, StandardCharsets.UTF_8);
		log.info("vcpp rec 平台消息⬇️: {}", message);
		try {
			CmdMsg cmdMsg = JSON.parseObject(message, CmdMsg.class);
			if (cmdMsg == null || !"ykc".equals(cmdMsg.getProtocol())) {
				log.warn("【云快充】⬇️ 平台消息解析失败或协议不支持: {}", message);
			} else if (isEventTimeExpired(cmdMsg.getEventTime())) {
				log.warn("【云快充】⬇️ 平台消息 eventTime 与当前时间相差超过 {}s, 丢弃: eventTime={}, now={}",
					EVENT_TIME_MAX_OFFSET_SECONDS, cmdMsg.getEventTime(), LocalDateTime.now());
			} else {
				handleYkcCmd(cmdMsg);
			}
		} catch (Exception e) {
			log.error("【云快充】⬇️ 平台消息处理失败, 丢弃: {}", message, e);
		}
	}

	private boolean isEventTimeExpired(LocalDateTime eventTime) {
		if (eventTime == null) {
			return true;
		}
		return Duration.between(eventTime, LocalDateTime.now()).abs()
			.compareTo(Duration.ofSeconds(EVENT_TIME_MAX_OFFSET_SECONDS)) > 0;
	}

	private void handleYkcCmd(CmdMsg cmdMsg) {
		String deviceNo = cmdMsg.getDeviceNo();
		Channel channel = YkcServerContext.getChannel(deviceNo);
		if (ObjectUtils.isEmpty(channel)) {
			log.warn("【云快充】⬇️ 桩号: {} 未在线, 指令丢弃: {}", deviceNo, cmdMsg.getCmdType());
			return;
		}

		String versionLabel = cmdMsg.getVersionLabel();
		if (!YkcVersion.isSupported(versionLabel)) {
			// 平台未指定或版本非法时，按该桩当前 TCP 连接对应的协议版本兜底
			YkcSession session = YkcServerContext.getSession(channel);
			if (session != null && YkcVersion.isSupported(session.getVersionLabel())) {
				versionLabel = session.getVersionLabel();
			}
		}
		if (!YkcVersion.isSupported(versionLabel)) {
			log.warn("【云快充】⬇️ 桩号: {} 协议版本未知, 指令丢弃: {}", deviceNo, cmdMsg.getCmdType());
			return;
		}
		CmdType cmdType = cmdMsg.getCmdType();
		if (cmdType == null) {
			log.warn("【云快充】⬇️ 指令类型缺失, 丢弃: {}", cmdMsg);
			return;
		}

		// 启机指令按版本分流：V1.5~V1.7 使用 0x34，V1.8 起使用 0xA8（远程启机(二)）
		FrameType frameType = switch (cmdType) {
			// 登录应答为预留平台接口，不支持平台主动下发
			case LOGIN -> null;
			// 下发电价模型走计费模型设置帧 0x58（0x0A 为请求应答，不用于主动下发）
			case BILLING_MODEL -> FrameType.BILLING_MODEL_SETTING;
			case TIME_SYNC -> FrameType.TIME_SYNC;
			case RESTART -> FrameType.REMOTE_RESTART;
			case START_CHARGE -> isV18Plus(versionLabel) ? FrameType.REMOTE_CHARGE2 : FrameType.REMOTE_CHARGE;
			case PARALLEL_CHARGE -> FrameType.REMOTE_PARALLEL_CHARGE;
			case STOP_CHARGE -> FrameType.REMOTE_STOP;
			default -> null;
		};
		if (frameType == null) {
			log.warn("【云快充】{} ⬇️ 指令 {} 不支持平台主动下发, 丢弃", versionLabel, cmdType);
			return;
		}

		YkcCmdExecutor cmdExecutor = YkcServerContext.EXECUTER_MAP.get(versionLabel + "_" + frameType.getType());
		if (ObjectUtils.isEmpty(cmdExecutor)) {
			log.warn("【云快充】{} ⬇️ data 帧类型未实现cmd executor {}", versionLabel, frameType.getType());
			return;
		}

		YkcMsgData data = cmdExecutor.covertCmdData2YkcMsgData(cmdMsg);
		if (data == null) {
			log.warn("【云快充】{} ⬇️ 指令 {} 未实现平台下发转换, 丢弃", versionLabel, cmdType);
			return;
		}
		cmdExecutor.execute(channel, versionLabel, data);
	}

	private boolean isV18Plus(String versionLabel) {
		return YkcVersion.isSupported(versionLabel)
			&& (YkcVersion.V18 == YkcVersion.of(versionLabel) || YkcVersion.V21 == YkcVersion.of(versionLabel));
	}
}
