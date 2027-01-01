package com.csf.vcpp.ykc.cmd.v15.up;

import cn.hutool.core.util.HexUtil;
import com.csf.vcpp.annotation.ProtocolCmd;
import com.csf.vcpp.upstream.UpstreamEvent;
import com.csf.vcpp.upstream.UpstreamPublisherGateway;
import com.csf.vcpp.utils.BcdUtil;
import com.csf.vcpp.ykc.cmd.v15.down.YkcV15ParallelChargeDownCmd;
import com.csf.vcpp.ykc.enums.FrameType;
import com.csf.vcpp.ykc.executor.YkcUpAckCmd;
import com.csf.vcpp.ykc.model.YkcMsgData;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

import static com.csf.vcpp.ykc.consts.YkcProtocolConst.*;

/**
 * 0xA1 并充模式充电桩主动申请启动充电 → 平台回复确认 0xA2。
 * <p>
 * 文档 12.1：消息体 = 桩编号(7B) + 枪号(1B) + 启动方式(1B) + 是否需要密码(1B)
 * + 账号或物理卡号(8B) + 输入密码(16B) + VIN码(17B) + 主辅枪标记(1B) + 并充序号(6B BCD)，
 * <b>没有交易流水号</b>。
 * </p>
 * <p>
 * 0xA2 确认帧消息体 = 交易流水号(16B) + 桩编号(7B) + 枪号(1B) + 逻辑卡号(8B)
 * + 账户余额(4B) + 鉴权成功标志(1B) + 失败原因(1B) + 并充序号(6B)，共 44 字节。
 * </p>
 */
@Slf4j
@Service
@ProtocolCmd(value = FrameType.PARALLEL_CHARGE, protocols = {V15, V16, V17, V18, V21})
public class YkcV15ParallelChargeUpCmd extends YkcUpAckCmd {

	private final UpstreamPublisherGateway publisher;

	public YkcV15ParallelChargeUpCmd(YkcV15ParallelChargeDownCmd parallelChargeDownCmd,
									 UpstreamPublisherGateway publisher) {
		super(FrameType.PARALLEL_CHARGE, parallelChargeDownCmd, false);
		this.publisher = publisher;
	}

	@Override
	protected void parseExtra(ByteBuf body, YkcMsgData data) {
		byte startWay = body.readByte();       // 启动方式
		byte needPassword = body.readByte();   // 是否需要密码
		byte[] accountNo = new byte[8];
		body.readBytes(accountNo);             // 账号/物理卡号
		byte[] password = new byte[16];
		body.readBytes(password);              // 输入密码
		byte[] vin = new byte[17];
		body.readBytes(vin);                   // VIN码
		byte mainGunFlag = body.readByte();    // 主辅枪标记
		byte[] parallelSeq = new byte[6];
		body.readBytes(parallelSeq);           // 并充序号 BCD

		data.setAccountNoBytes(accountNo);
		data.setParallelSeqBytes(parallelSeq);
		Map<String, Object> extra = new LinkedHashMap<>();
		extra.put("startWay", startWay & 0xFF);
		extra.put("needPassword", needPassword & 0xFF);
		extra.put("accountNo", BcdUtil.bcdBytesToHex(accountNo));
		extra.put("vin", vinText(vin));
		extra.put("mainGunFlag", mainGunFlag & 0xFF);
		extra.put("parallelSeq", BcdUtil.bcdBytesToHex(parallelSeq));
		data.setExtra(extra);

		log.info("    启动方式: {} 是否需要密码: {} 账号/物理卡号: {} VIN: {} 主辅枪标记: {} 并充序号: {}",
				startWay, needPassword == 0x01 ? "需要" : "不需要",
				BcdUtil.bcdBytesToHex(accountNo), vinText(vin), mainGunFlag,
				BcdUtil.bcdBytesToHex(parallelSeq));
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
		publisher.publishData(deviceNo, UpstreamEvent.START_CHARGE_REQUEST, FrameType.PARALLEL_CHARGE.name(), payload);
	}

	@Override
	protected byte[] resultBytes(String versionLabel, YkcMsgData data) {
		// 逻辑卡号(8B) + 账户余额(4B LE) + 鉴权成功标志(1B) + 失败原因(1B) + 并充序号(6B)
		ByteBuf buf = Unpooled.buffer(20);
		try {
			buf.writeBytes(accountBytes(data));
			buf.writeIntLE(0);   // 账户余额：由平台鉴权结果覆盖，默认 0
			buf.writeByte(0x01); // 鉴权成功标志：0x01 成功
			buf.writeByte(0x00); // 失败原因：无
			buf.writeBytes(data.getParallelSeqBytes() != null
					&& data.getParallelSeqBytes().length == 6 ? data.getParallelSeqBytes() : new byte[6]);
			byte[] out = new byte[buf.readableBytes()];
			buf.readBytes(out);
			return out;
		} finally {
			buf.release();
		}
	}

	private byte[] accountBytes(YkcMsgData data) {
		if (data.getAccountNoBytes() != null && data.getAccountNoBytes().length == 8) {
			return data.getAccountNoBytes();
		}
		return new byte[8];
	}

	private String vinText(byte[] vin) {
		if (HexUtil.encodeHexStr(vin).toUpperCase().startsWith("FF")) {
			return "-";
		}
		return new String(vin, StandardCharsets.US_ASCII).replaceAll("\u0000+$", "");
	}
}
