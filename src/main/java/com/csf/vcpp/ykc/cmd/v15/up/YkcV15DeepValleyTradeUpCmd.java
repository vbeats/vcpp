package com.csf.vcpp.ykc.cmd.v15.up;

import com.csf.vcpp.annotation.ProtocolCmd;
import com.csf.vcpp.ykc.enums.FrameType;
import com.csf.vcpp.ykc.executor.YkcCmdExecutor;
import com.csf.vcpp.ykc.model.YkcMsgData;
import io.netty.channel.Channel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import static com.csf.vcpp.ykc.consts.YkcProtocolConst.*;

/**
 * 0xB3 交易记录（深谷电价（云电）方案，V1.x 全版本）。
 * <p>
 * 结构 = V1.5 的 0x3B 在「谷金额」后增加 深谷单价 / 深谷电量 / 计损深谷电量 / 深谷金额（各 4B），
 * 消息体共 174 字节；应答仍为 0x40 交易记录确认。解析复用 {@link YkcV15TradeUpCmd}（按帧类型识别深谷字段）。
 * </p>
 */
@Service
@Slf4j
@RequiredArgsConstructor
@ProtocolCmd(value = FrameType.DV_TRADE_UP, protocols = {V15, V16, V17, V18})
public class YkcV15DeepValleyTradeUpCmd extends YkcCmdExecutor {

	private final YkcV15TradeUpCmd ykcV15TradeUpCmd;

	@Override
	public void execute(Channel channel, String versionLabel, YkcMsgData data) {
		ykcV15TradeUpCmd.execute(channel, versionLabel, data);
	}
}
