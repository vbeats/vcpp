package com.csf.vcpp.ykc.cmd.v18.down;

import com.csf.vcpp.annotation.ProtocolCmd;
import com.csf.vcpp.ykc.enums.FrameType;
import com.csf.vcpp.ykc.executor.YkcPlatformDownCmd;
import org.springframework.stereotype.Service;

import static com.csf.vcpp.ykc.consts.YkcProtocolConst.V18;
import static com.csf.vcpp.ykc.consts.YkcProtocolConst.V21;

/**
 * 0x52 功率修改（V1.8+，相对 V1.5 ~ V1.7 结构变更）。
 * <p>
 * 消息体：桩编号(7B) + 枪号(1B) + 允许最大功率(2B) + 指令响应优先级(1B) + 限制时间(2B)；
 * 功率/优先级/限制时间由平台附加数据携带（BIN 小端）。
 * </p>
 */
@Service
@ProtocolCmd(value = FrameType.PARAM_SETTING, protocols = {V18, V21})
public class YkcV18ParamSettingDownCmd extends YkcPlatformDownCmd {

	public YkcV18ParamSettingDownCmd() {
		super(FrameType.PARAM_SETTING, false, true);
	}
}
