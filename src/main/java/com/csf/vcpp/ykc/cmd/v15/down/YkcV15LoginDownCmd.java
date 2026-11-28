package com.csf.vcpp.ykc.cmd.v15.down;

import com.csf.vcpp.annotation.ProtocolCmd;
import com.csf.vcpp.utils.BcdUtil;
import com.csf.vcpp.ykc.enums.FrameType;
import com.csf.vcpp.ykc.enums.YkcVersion;
import com.csf.vcpp.ykc.executor.YkcCmdExecutor;
import com.csf.vcpp.ykc.model.YkcMsgData;
import com.csf.vcpp.ykc.utils.YkcAckUtil;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufUtil;
import io.netty.buffer.Unpooled;
import io.netty.channel.Channel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import static com.csf.vcpp.ykc.consts.YkcProtocolConst.*;

/**
 * 0x02 登录应答。
 * <p>
 * V1.5 ~ V1.8 消息体：桩编号(7B BCD) + 登录结果(1B)，共 8 字节；
 * V2.1 消息体：桩编号(7B BCD) + 登录结果(1B) + 密钥长度(1B) + 最新密钥(N)。
 * </p>
 * <p>
 * 注意：协议文档中 0x02 不携带系统时间（对时由独立的 0x56 帧完成）。
 * </p>
 */
@Service
@Slf4j
@RequiredArgsConstructor
@ProtocolCmd(value = FrameType.LOGIN_ACK, protocols = {V15, V16, V17, V18, V21})
public class YkcV15LoginDownCmd extends YkcCmdExecutor { // 登录应答

	@Override
	public void execute(Channel channel, String versionLabel, YkcMsgData data) {
		ByteBuf msgBody = Unpooled.buffer(8);
		msgBody.writeBytes(data.getDeviceNoBytes()); // 桩编号
		msgBody.writeByte(data.getLoginRes());        // 登录结果

		if (YkcVersion.V21 == YkcVersion.of(versionLabel)) {
			// V2.1：密钥长度(1B) + 最新密钥(N)。
			// RSA 密钥管理尚未实现，暂下发密钥长度 0（不更新密钥），加密功能落地后接入真实公钥。
			msgBody.writeByte(0x00);
		}

		ByteBuf res = YkcAckUtil.createAck(YkcVersion.of(versionLabel), data.getSequence(), data.getEncryptFlag(),
				FrameType.LOGIN_ACK, msgBody);

		if (log.isDebugEnabled()) {
			log.debug("【云快充】{} ⬇️ 登录请求应答 - 桩号: {} Hex: {}", versionLabel,
					BcdUtil.bcdBytesToHex(data.getDeviceNoBytes()), ByteBufUtil.hexDump(res).toUpperCase());
		}

		YkcAckUtil.write(channel, res);
	}
}
