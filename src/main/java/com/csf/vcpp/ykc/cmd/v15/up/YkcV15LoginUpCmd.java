package com.csf.vcpp.ykc.cmd.v15.up;

import com.csf.vcpp.annotation.ProtocolCmd;
import com.csf.vcpp.http.ApiClient;
import com.csf.vcpp.model.R;
import com.csf.vcpp.utils.BcdUtil;
import com.csf.vcpp.ykc.cmd.v15.down.YkcV15LoginDownCmd;
import com.csf.vcpp.ykc.cmd.v15.down.YkcV15TimeSyncDownCmd;
import com.csf.vcpp.ykc.context.YkcServerContext;
import com.csf.vcpp.ykc.context.YkcSession;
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

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import static com.csf.vcpp.ykc.consts.YkcProtocolConst.*;

@Service
@Slf4j
@RequiredArgsConstructor
@ProtocolCmd(value = FrameType.LOGIN, protocols = {V15, V16, V17})
public class YkcV15LoginUpCmd extends YkcCmdExecutor {    // 充电桩登录上送

	/** 登录应答未返回 qrCodeMode 时的默认二维码格式：1 带枪号（No=桩号+枪号） */
	private static final int DEFAULT_QR_CODE_MODE = 1;

	private final ApiClient apiClient;
	private final YkcV15LoginDownCmd ykcV15LoginDownCmd;
	private final YkcV15TimeSyncDownCmd ykcV15TimeSyncDownCmd;

	@Override
	public void execute(Channel channel, String versionLabel, YkcMsgData data) {
		ByteBuf body = data.getMsgBody();

		byte[] deviceNoBytes = new byte[7];
		body.readBytes(deviceNoBytes);
		String deviceNo = BcdUtil.bcdBytesToHex(deviceNoBytes);  // 桩号

		short pileType = body.readUnsignedByte(); // 桩类型 0 表示直流桩，1 表示交流桩

		short gunCount = body.readUnsignedByte(); // 枪数量

		short protocolVersion = body.readUnsignedByte(); // 通信协议版本

		byte[] mcuVersionBytes = new byte[8];
		body.readBytes(mcuVersionBytes);
		String mcuVersion = new String(mcuVersionBytes, StandardCharsets.US_ASCII).replaceAll("\\u0000+$", "");

		short netType = body.readUnsignedByte(); // 网络连接类型

		byte[] simBytes = new byte[10];
		body.readBytes(simBytes);
		String sim = BcdUtil.bcdBytesToHex(simBytes); // sim卡号

		/**
		 * 0x00 移动
		 * 0x02 电信
		 * 0x03 联通
		 * 0x04 其他
		 */
		short supplier = body.readUnsignedByte(); // 运营商

		log.info("""
			【云快充】{} ⬆️ 登录请求 - 桩号: {}
			桩类型: {}[{}]
			枪数量: {}
			通信协议版本: {}
			mcu程序版本: {}
			网络连接类型: {}[{}]
			sim卡号: {}
			运营商: {}[{}]
			---------------------------------
			""", versionLabel, deviceNo, pileType, getPileTypeDesc(pileType), gunCount, protocolVersion, mcuVersion, netType, getNetTypeDesc(netType), sim, supplier, getSupplierDesc(supplier));

		// 登录认证（平台 HTTP 校验）
		R loginResp = null;
		try {
			loginResp = apiClient.login(buildLoginParams(deviceNo, pileType, gunCount, protocolVersion, mcuVersion, netType, sim, supplier));
		} catch (Exception e) {
			log.error("【云快充】{} ⬆️ 登录请求 - 桩号: {} 调用平台登录接口异常", versionLabel, deviceNo, e);
		}

		boolean loginValid = loginResp != null && Boolean.TRUE.equals(loginResp.getSuccess());
		String baseApi = loginValid ? extractBaseApi(loginResp) : null;
		int qrCodeMode = loginValid ? extractQrCodeMode(loginResp) : DEFAULT_QR_CODE_MODE;

		// 登录认证应答
		byte loginRes = 0x01; // 0x00：登陆成功 0x01:登陆失败

		if (loginValid) {
			YkcServerContext.bind(channel, deviceNo);
			YkcSession session = YkcServerContext.getSession(channel);
			if (session != null) {
				session.setPileType(pileType);
				session.setGunCount(gunCount);
				session.setProtocolVersion(protocolVersion);
			}
			loginRes = 0x00;
			log.warn("【云快充】{} ⬆️ 登录请求 - 桩号: {} 登录成功", versionLabel, deviceNo);
		} else {
			log.warn("【云快充】{} ⬆️ 登录请求 - 桩号: {} 登录验证未通过: {}", versionLabel, deviceNo, loginResp == null ? "平台无响应" : loginResp.getMsg());
		}

		data.setDeviceNoBytes(deviceNoBytes);
		data.setLoginRes(loginRes);

		ykcV15LoginDownCmd.execute(channel, versionLabel, data);

		if (loginRes == 0x00) {
			// 下发对时设置
			ykcV15TimeSyncDownCmd.execute(channel, versionLabel, data);

			// 下发桩屏幕二维码
			sendQr(channel, versionLabel, data, baseApi, deviceNo, qrCodeMode);
		} else {
			// 登录失败应答已写出后再断开连接，避免直接关闭导致桩侧收不到应答
			channel.close();
		}
	}

	/**
	 * 组装登录参数上送平台
	 */
	private Map<String, Object> buildLoginParams(String deviceNo, short pileType, short gunCount, short protocolVersion,
												 String mcuVersion, short netType, String sim, short supplier) {
		Map<String, Object> params = new HashMap<>(8);
		params.put("deviceNo", deviceNo);           // 桩号
		params.put("pileType", pileType);           // 桩类型
		params.put("gunCount", gunCount);           // 枪数量
		params.put("protocolVersion", protocolVersion); // 通信协议版本
		params.put("mcuVersion", mcuVersion);       // mcu程序版本
		params.put("netType", netType);             // 网络连接类型
		params.put("sim", sim);                     // sim卡号
		params.put("supplier", supplier);           // 运营商
		return params;
	}

	/**
	 * 从登录应答中提取 baseApi（用于拼接二维码 url）
	 */
	private String extractBaseApi(R r) {
		Object data = r == null ? null : r.getData();
		if (data instanceof Map<?, ?> map) {
			Object baseApi = map.get("baseApi");
			return baseApi == null ? null : String.valueOf(baseApi);
		}
		return data == null ? null : String.valueOf(data);
	}

	/**
	 * 从登录应答中提取下发二维码模式（云快充 1.5 补充协议二维码格式）：0 仅桩号;1 带枪号，未返回按默认 1 处理
	 */
	private int extractQrCodeMode(R r) {
		Object data = r == null ? null : r.getData();
		Object mode = null;
		if (data instanceof Map<?, ?> map) {
			mode = map.get("qrCodeMode");
		}
		if (mode == null) {
			return DEFAULT_QR_CODE_MODE;
		}
		try {
			int value = Integer.parseInt(String.valueOf(mode));
			if (value == 0 || value == 1) {
				return value;
			}
		} catch (NumberFormatException ignored) {
			// 非法值回退默认模式
		}
		log.warn("【云快充】登录应答 qrCodeMode={} 无效，按默认 1(带枪号)处理", mode);
		return DEFAULT_QR_CODE_MODE;
	}

	/**
	 * 下发桩屏幕二维码：云快充 1.5 补充协议 0xF0，仅下发前缀 baseApi + "?No="，
	 * 桩侧按二维码格式自动补 14 位桩编号（0x00）或 14 位桩编号+2 位枪编号（0x01）。
	 * 未配置/未返回模式时默认 1，即 No=桩号+枪号。
	 */
	private void sendQr(Channel channel, String versionLabel, YkcMsgData data, String baseApi, String deviceNo, int qrCodeMode) {
		if (baseApi == null || baseApi.isBlank()) {
			log.warn("【云快充】{} ⬆️ 登录请求 - 桩号: {} 未获取到 baseApi, 跳过二维码下发", versionLabel, deviceNo);
			return;
		}
		YkcVersion version = YkcVersion.of(versionLabel);
		if (!version.supports(FrameType.QR_PREFIX)) {
			log.warn("【云快充】{} ⬆️ 登录请求 - 桩号: {} 协议版本不支持二维码前缀下发, 跳过", versionLabel, deviceNo);
			return;
		}

		String prefix = baseApi + "?No=";
		byte[] prefixBytes = prefix.getBytes(StandardCharsets.US_ASCII);

		ByteBuf msgBody = Unpooled.buffer(7 + 2 + prefixBytes.length);
		msgBody.writeBytes(data.getDeviceNoBytes()); // 桩编码(7B BCD)
		msgBody.writeByte((byte) qrCodeMode);        // 二维码格式：0x00 前缀+桩编号;0x01 前缀+桩编号+枪编号
		msgBody.writeByte(prefixBytes.length);       // 前缀长度(1B)
		msgBody.writeBytes(prefixBytes);             // 二维码前缀(ASCII)

		ByteBuf res = YkcAckUtil.createAck(version, data.getSequence(), data.getEncryptFlag(), FrameType.QR_PREFIX, msgBody);
		YkcAckUtil.write(channel, res);

		log.info("【云快充】{} ⬇️ 登录请求 - 桩号: {} 下发屏幕二维码前缀(格式 {}): {}", versionLabel, deviceNo, qrCodeMode, prefix);
	}

	private String getPileTypeDesc(short pileType) {
		return switch (pileType) {
			case 0x00 -> "直流桩";
			case 0x01 -> "交流桩";
			default -> "未知";
		};
	}

	private String getSupplierDesc(short supplier) {
		return switch (supplier) {
			case 0x00 -> "移动";
			case 0x02 -> "电信";
			case 0x03 -> "联通";
			case 0x04 -> "其他";
			default -> "未知";
		};
	}

	private String getNetTypeDesc(short netType) {
		return switch (netType) {
			case 0x00 -> "SIM卡";
			case 0x01 -> "LAN";
			case 0x02 -> "WAN";
			default -> "其它";
		};
	}
}
