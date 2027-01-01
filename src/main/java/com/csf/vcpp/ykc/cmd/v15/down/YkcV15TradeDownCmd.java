package com.csf.vcpp.ykc.cmd.v15.down;

import cn.hutool.core.util.HexUtil;
import com.csf.vcpp.annotation.ProtocolCmd;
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
import static com.csf.vcpp.ykc.consts.YkcProtocolConst.V16;

@Service
@Slf4j
@RequiredArgsConstructor
@ProtocolCmd(value = FrameType.TRADE_ACK, protocols = {V15, V16, V17, V18, V21})
public class YkcV15TradeDownCmd extends YkcCmdExecutor { // 交易记录确认
	@Override
	public void execute(Channel channel, String versionLabel, YkcMsgData data) {
		if (!BcdUtil.isFixedNumeric(data.getTradeNo(), 16)) {
			log.error("【云快充】{} 交易记录确认 交易流水号非法（须为 32 位数字，实为 {}），丢弃数据帧不响应: {}",
				versionLabel, data.getTradeNo() == null ? 0 : data.getTradeNo().length(), data.getTradeNo());
			return;
		}
		ByteBuf msgBody = Unpooled.buffer(17);
		msgBody.writeBytes(BcdUtil.numStrToBcdBytes(data.getTradeNo())); // 交易流水号固定 16B BCD（32 位）
		msgBody.writeByte(0x00); //0x00上传成功 0x01非法账单

		ByteBuf res = YkcAckUtil.createAck(YkcVersion.of(versionLabel), data.getSequence(), data.getEncryptFlag(), FrameType.TRADE_ACK, msgBody);
		log.info("【云快充】{} ⬇️ 交易记录 {} - 交易记录确认Hex: {}", versionLabel, data.getTradeNo(), new String(HexUtil.encodeHex(res.array())).toUpperCase());
		channel.writeAndFlush(res);
	}
}
