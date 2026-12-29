package com.csf.vcpp.rabbitmq;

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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.context.annotation.DependsOn;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Service;
import org.springframework.util.ObjectUtils;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;

/**
 * 下行指令消费者：消费当前实例的 {@code vcpp.queue.{id}} 队列，解析 JSON 字符串后按协议分发到对应执行器。
 * <p>
 * 依赖 {@code appConfig} 与 {@code rabbitConfig} 初始化完成（AppConfig.id 就绪）后再启动监听。
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
@DependsOn({"appConfig", "rabbitConfig"})
public class PlatformCmdListener {

	/** 消息事件时间允许的最大偏差（秒）：消费时与当前系统时间相差超过该值视为过期消息丢弃 */
	private static final long EVENT_TIME_MAX_OFFSET_SECONDS = 20;

	@RabbitListener(queues = "#{@cmdQueue.name}")
	public void onMessage(byte[] body, com.rabbitmq.client.Channel channel, @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) {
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
		} finally {
			ack(channel, deliveryTag);
		}
	}

	private boolean isEventTimeExpired(LocalDateTime eventTime) {
		if (eventTime == null) {
			return true;
		}
		return Duration.between(eventTime, LocalDateTime.now()).abs()
			.compareTo(Duration.ofSeconds(EVENT_TIME_MAX_OFFSET_SECONDS)) > 0;
	}

	private void ack(com.rabbitmq.client.Channel channel, long deliveryTag) {
		try {
			channel.basicAck(deliveryTag, false);
		} catch (Exception e) {
			log.warn("【云快充】⬇️ 平台消息 ack 失败, deliveryTag: {}", deliveryTag, e);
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
