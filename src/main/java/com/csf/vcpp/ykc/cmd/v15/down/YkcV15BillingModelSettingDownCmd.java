package com.csf.vcpp.ykc.cmd.v15.down;

import com.csf.vcpp.annotation.ProtocolCmd;
import com.csf.vcpp.cmd.CmdMsg;
import com.csf.vcpp.model.BillingModel;
import com.csf.vcpp.model.BillingSection;
import com.csf.vcpp.utils.BcdUtil;
import com.csf.vcpp.ykc.enums.FrameType;
import com.csf.vcpp.ykc.enums.YkcVersion;
import com.csf.vcpp.ykc.executor.YkcCmdExecutor;
import com.csf.vcpp.ykc.model.YkcDefaultBillingModelProvider;
import com.csf.vcpp.ykc.model.YkcMsgData;
import com.csf.vcpp.ykc.utils.YkcAckUtil;
import com.csf.vcpp.ykc.utils.YkcBillingModelCodec;
import io.netty.buffer.ByteBuf;
import io.netty.channel.Channel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.util.List;

import static com.csf.vcpp.ykc.consts.YkcProtocolConst.*;

@Service
@Slf4j
@RequiredArgsConstructor
@ProtocolCmd(value = FrameType.BILLING_MODEL_SETTING, protocols = {V15, V16, V17, V18, V21})
public class YkcV15BillingModelSettingDownCmd extends YkcCmdExecutor { // 计费模型设置（支持深谷扩展 / V2.1 可变费率数量）

	private final YkcDefaultBillingModelProvider billingModelProvider;
	@Override
	public void execute(Channel channel, String versionLabel, YkcMsgData data) {
		YkcVersion version = YkcVersion.of(versionLabel);

		List<BillingSection> sections = data.getBillingSections();
		if (CollectionUtils.isEmpty(sections)) {
			// 平台未指定时使用默认计费模型（含深谷扩展）
			sections = billingModelProvider.sections(version);
			data.setBillingModels(billingModelProvider.models(version));
		}

		List<Integer> rates = data.getBillingModels() == null
				? List.of()
				: data.getBillingModels().stream().map(BillingModel::getSectionIndex).toList();

		// V1.x 5 段（深谷方案）自动改用 0x85 下发，其余 0x58；桩应答均为 0x57
		FrameType frameType = version.billingModelSettingFrame(sections.size());
		ByteBuf msgBody = YkcBillingModelCodec.build(version, data.getDeviceNoBytes(), sections, rates);

		log.info("""
				【云快充】{} ⬇️ 计费模型设置(0x{}) - 桩号: {}
				费率段数: {}
				费率: {}
				48时段电价: {}
				---------------------------------
				""", versionLabel, String.format("%02X", frameType.getType()), BcdUtil.bcdBytesToHex(data.getDeviceNoBytes()), sections.size(),
				YkcBillingModelCodec.describe(sections), rates);

		sendAck(channel, versionLabel, data, frameType, msgBody);
	}

	/**
	 * 平台下发计费模型
	 */
	@Override
	public YkcMsgData covertCmdData2YkcMsgData(CmdMsg cmdMsg) {
		return platformMsgData(cmdMsg);
	}

	@Override
	public boolean supportPlatformCmd() {
		return true;
	}
}
