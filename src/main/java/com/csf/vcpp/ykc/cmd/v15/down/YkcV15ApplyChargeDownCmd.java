package com.csf.vcpp.ykc.cmd.v15.down;

import com.csf.vcpp.annotation.ProtocolCmd;
import com.csf.vcpp.ykc.enums.FrameType;
import com.csf.vcpp.ykc.executor.YkcPlatformDownCmd;
import org.springframework.stereotype.Service;

import static com.csf.vcpp.ykc.consts.YkcProtocolConst.*;

/**
 * 0x32 申请启动充电回复确认（V1.5 ~ V1.7；V1.8 起由 0xA6 替代）。
 * <p>
 * 消息体 = 交易流水号(16B) + 桩编号(7B) + 枪号(1B) + 逻辑卡号(8B) + 账户余额(4B)
 * + 鉴权成功标志(1B) + 失败原因(1B)，共 38 字节；鉴权字段由上行执行器回填。
 * </p>
 */
@Service
@ProtocolCmd(value = FrameType.APPLY_CHARGE_ACK, protocols = {V15, V16, V17})
public class YkcV15ApplyChargeDownCmd extends YkcPlatformDownCmd {

	public YkcV15ApplyChargeDownCmd() {
		super(FrameType.APPLY_CHARGE_ACK, true, true);
	}
}
