package com.csf.vcpp.ykc.cmd.v15.down;

import cn.hutool.core.util.HexUtil;
import com.csf.vcpp.annotation.ProtocolCmd;
import com.csf.vcpp.cmd.CmdMsg;
import com.csf.vcpp.utils.BcdUtil;
import com.csf.vcpp.ykc.enums.FrameType;
import com.csf.vcpp.ykc.enums.YkcVersion;
import com.csf.vcpp.ykc.executor.YkcCmdExecutor;
import com.csf.vcpp.ykc.model.YkcMsgData;
import com.csf.vcpp.ykc.utils.YkcAckUtil;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.Channel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import static com.csf.vcpp.ykc.consts.YkcProtocolConst.*;

@Service
@Slf4j
@RequiredArgsConstructor
@ProtocolCmd(value = FrameType.REMOTE_CHARGE, protocols = {V15, V16, V17})
public class YkcV15RemoteChargeDownCmd extends YkcCmdExecutor { // 运营平台远程控制启机

	@Override
	public void execute(Channel channel, String versionLabel, YkcMsgData data) {
		if (!BcdUtil.isFixedNumeric(data.getTradeNo(), 16)) {
			log.error("【云快充】{} 运营平台远程控制启机 交易流水号非法（须为 32 位数字，实为 {}），丢弃数据帧不响应: {}",
				versionLabel, data.getTradeNo() == null ? 0 : data.getTradeNo().length(), data.getTradeNo());
			return;
		}
		ByteBuf msgBody = Unpooled.buffer(44);

		String deviceNo = BcdUtil.bcdBytesToHex(data.getDeviceNoBytes());

		msgBody.writeBytes(BcdUtil.numStrToBcdBytes(data.getTradeNo())); // 交易流水号固定 16B BCD（32 位）
		msgBody.writeBytes(data.getDeviceNoBytes());

		msgBody.writeByte(data.getGunNo()); // 枪号

		// 逻辑卡号
		msgBody.writeBytes(BcdUtil.numStrToBcdBytes("0000000000000000"));

		// 物理卡号
		msgBody.writeBytes(BcdUtil.numStrToBcdBytes("0000000000000000"));

		// 账户余额
		msgBody.writeInt(0);

		log.info("【云快充】{} ⬇️ 运营平台远程控制启机 - 交易流水号: {} 桩号: {} 枪号: {} ", versionLabel, data.getTradeNo(), deviceNo, data.getGunNo());

		ByteBuf res = YkcAckUtil.createAck(YkcVersion.of(versionLabel), data.getSequence(), data.getEncryptFlag(), FrameType.REMOTE_CHARGE, msgBody);

		log.info("【云快充】{} ⬇️ 运营平台远程控制启机Hex: {}", versionLabel, new String(HexUtil.encodeHex(res.array())).toUpperCase());

		channel.writeAndFlush(res);
	}

	@Override
	public YkcMsgData covertCmdData2YkcMsgData(CmdMsg cmdMsg) {
		YkcMsgData data = platformMsgData(cmdMsg);
		Object payload = cmdMsg.getData();
		if (payload instanceof java.util.Map<?, ?> map) {
			Object tradeNo = map.get("tradeNo");
			if (tradeNo instanceof String text && !text.isBlank()) {
				data.setTradeNo(text);
			}
			Object gunNo = map.get("gunNo");
			if (gunNo instanceof Number number) {
				data.setGunNo(number.byteValue());
			}
		}
		// 远程启机必须携带交易流水号，否则无法组 0x34 报文，交由上层丢弃
		if (data.getTradeNo() == null || data.getTradeNo().isBlank()) {
			return null;
		}
		return data;
	}

	@Override
	public boolean supportPlatformCmd() {
		return true;
	}

}
