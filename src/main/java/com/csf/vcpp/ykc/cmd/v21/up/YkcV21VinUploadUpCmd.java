package com.csf.vcpp.ykc.cmd.v21.up;

import com.csf.vcpp.annotation.ProtocolCmd;
import com.csf.vcpp.upstream.UpstreamEvent;
import com.csf.vcpp.upstream.UpstreamPublisherGateway;
import com.csf.vcpp.utils.BcdUtil;
import com.csf.vcpp.utils.CP56Time2aUtil;
import com.csf.vcpp.ykc.cmd.v21.down.YkcV21VinUploadAckDownCmd;
import com.csf.vcpp.ykc.enums.FrameType;
import com.csf.vcpp.ykc.executor.YkcUpAckCmd;
import com.csf.vcpp.ykc.model.YkcMsgData;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

import static com.csf.vcpp.ykc.consts.YkcProtocolConst.V21;

/**
 * 0xA9 充电桩上报 VIN 码 → 平台确认 0xAA（V2.1）。
 * <p>
 * 文档 8.17：0xA9 消息体 = 桩编号(7B) + 枪号(1B) + VIN码(17B) + 当前时间(7B CP56Time2a)。
 * </p>
 * <p>
 * 文档 8.18：0xAA 确认帧消息体 = 桩编号(7B) + 枪号(1B) + 鉴权成功标志(1B) + 交易流水号(16B)，
 * 共 25 字节；交易流水号由平台生成。
 * </p>
 */
@Slf4j
@Service
@ProtocolCmd(value = FrameType.VIN_UPLOAD, protocols = {V21})
public class YkcV21VinUploadUpCmd extends YkcUpAckCmd {

	private final UpstreamPublisherGateway publisher;

	public YkcV21VinUploadUpCmd(YkcV21VinUploadAckDownCmd vinUploadAckDownCmd,
								UpstreamPublisherGateway publisher) {
		super(FrameType.VIN_UPLOAD, vinUploadAckDownCmd, false);
		this.publisher = publisher;
	}

	@Override
	protected void parseExtra(ByteBuf body, YkcMsgData data) {
		byte[] vinBytes = new byte[17];
		body.readBytes(vinBytes);
		byte[] timeBytes = new byte[7];
		body.readBytes(timeBytes);
		LocalDateTime time = CP56Time2aUtil.decode(timeBytes);
		String vin = new String(vinBytes, StandardCharsets.US_ASCII).replaceAll("\u0000+$", "");

		Map<String, Object> extra = new LinkedHashMap<>();
		extra.put("vin", vin);
		extra.put("uploadTime", time == null ? null : time.toString());
		data.setExtra(extra);

		log.info("    VIN: {} 上报时间: {}", vin, time);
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
		publisher.publishData(deviceNo, UpstreamEvent.VIN_UPLOAD, FrameType.VIN_UPLOAD.name(), payload);
	}

	@Override
	protected byte[] resultBytes(String versionLabel, YkcMsgData data) {
		// 鉴权成功标志(1B) + 交易流水号(16B BCD)
		ByteBuf buf = Unpooled.buffer(17);
		buf.writeByte(0x01); // 鉴权成功标志：0x01 成功
		// 交易流水号固定 16B BCD（32 位），不足 32 位不补 0，写全 0 占位
		byte[] tradeNoBytes = BcdUtil.isFixedNumeric(data.getTradeNo(), 16)
			? BcdUtil.numStrToBcdBytes(data.getTradeNo()) : new byte[16];
		buf.writeBytes(tradeNoBytes);
		return buf.array();
	}
}
