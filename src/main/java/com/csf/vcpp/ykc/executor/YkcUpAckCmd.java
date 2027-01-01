package com.csf.vcpp.ykc.executor;

import com.csf.vcpp.utils.BcdUtil;
import com.csf.vcpp.ykc.enums.FrameType;
import com.csf.vcpp.ykc.model.YkcMsgData;
import com.csf.vcpp.ykc.utils.YkcAckUtil;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.Channel;
import lombok.extern.slf4j.Slf4j;

/**
 * 「上行请求 -> 平台确认」型执行器基类。
 * <p>
 * 消息体固定头为「交易流水号(可选) + 桩编号 + 枪号」，解析后调用对应的下行确认帧执行器。
 * </p>
 * <p>
 * 内存约定：上行消息体在此处显式释放，随后放入 {@link YkcMsgData} 的是新构造的确认消息体，
 * 由下行执行器负责释放，保证一进一出、不会泄漏。
 * </p>
 */
@Slf4j
public abstract class YkcUpAckCmd extends YkcCmdExecutor {

	private final FrameType upFrameType;

	private final YkcCmdExecutor ackExecutor;

	private final boolean withTradeNo;

	protected YkcUpAckCmd(FrameType upFrameType, YkcCmdExecutor ackExecutor, boolean withTradeNo) {
		this.upFrameType = upFrameType;
		this.ackExecutor = ackExecutor;
		this.withTradeNo = withTradeNo;
	}

	@Override
	public void execute(Channel channel, String versionLabel, YkcMsgData data) {
		ByteBuf body = data.getMsgBody();

		String tradeNo = null;
		if (withTradeNo) {
			byte[] tradeNoBytes = new byte[16];
			body.readBytes(tradeNoBytes);
			tradeNo = BcdUtil.toString(tradeNoBytes); // 交易流水号
		}

		byte[] deviceNoBytes = new byte[7];
		body.readBytes(deviceNoBytes);
		byte gunNo = body.readByte(); // 枪号

		// 固定头之后的业务字段（启动方式/卡号/密码/VIN/并充序号等）由子类按帧结构解析
		parseExtra(body, data);

		// 上行消息体解析完毕，显式释放；后续应答使用新构造的消息体
		YkcAckUtil.release(body);

		data.setTradeNo(tradeNo);
		data.setDeviceNoBytes(deviceNoBytes);
		data.setGunNo(gunNo);

		afterParse(versionLabel, data);

		byte[] resultBytes = resultBytes(versionLabel, data);
		data.setMsgBody(Unpooled.buffer(resultBytes.length).writeBytes(resultBytes));

		log.info("【云快充】{} ⬆️ {} - 交易流水号: {} 桩号: {} 枪号: {}",
				versionLabel, upFrameType.getDesc(), tradeNo, BcdUtil.bcdBytesToHex(deviceNoBytes), gunNo);

		ackExecutor.execute(channel, versionLabel, data);
	}

	/**
	 * 固定头与扩展字段解析完成、数据已回填至 {@code data} 后调用（应答下发前），子类可在此上送 MQ 事件
	 */
	protected void afterParse(String versionLabel, YkcMsgData data) {
	}

	/**
	 * 解析固定头（[交易流水号] + 桩编号 + 枪号）之后的业务字段；默认无后续字段。
	 * 在消息体释放前调用，子类可将鉴权信息存入 {@code data} 供 {@link #resultBytes} 使用。
	 */
	protected void parseExtra(ByteBuf body, YkcMsgData data) {
	}

	/**
	 * 确认消息体在「固定头 + 枪号」之后的结果字段（长度按帧结构定长）。
	 * 子类必须按协议文档实现；默认不追加任何字段。
	 */
	protected byte[] resultBytes(String versionLabel, YkcMsgData data) {
		return new byte[0];
	}
}
