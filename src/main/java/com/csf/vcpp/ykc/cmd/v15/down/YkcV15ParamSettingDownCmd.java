package com.csf.vcpp.ykc.cmd.v15.down;

import com.csf.vcpp.annotation.ProtocolCmd;
import com.csf.vcpp.ykc.enums.FrameType;
import com.csf.vcpp.ykc.executor.YkcPlatformDownCmd;
import org.springframework.stereotype.Service;

import static com.csf.vcpp.ykc.consts.YkcProtocolConst.*;

/**
 * 0x52 充电桩工作参数设置（V1.5 ~ V1.7）。
 * <p>
 * 消息体：桩编号(7B) + 是否允许工作(1B) + 最大允许输出功率(1B)，无枪号；
 * 后两个业务字段由平台附加数据携带。
 * </p>
 * <p>
 * V1.8 起结构变更为「桩编号 + 枪号 + 允许最大功率(2B) + 响应优先级(1B) + 限制时间(2B)」，
 * 由 {@code YkcV18ParamSettingDownCmd} 实现。
 * </p>
 */
@Service
@ProtocolCmd(value = FrameType.PARAM_SETTING, protocols = {V15, V16, V17})
public class YkcV15ParamSettingDownCmd extends YkcPlatformDownCmd {

	public YkcV15ParamSettingDownCmd() {
		super(FrameType.PARAM_SETTING, false, false);
	}
}
