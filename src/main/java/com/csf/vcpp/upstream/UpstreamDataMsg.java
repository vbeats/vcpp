package com.csf.vcpp.upstream;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * MQ 上行数据对象，与下行 {@code com.csf.vcpp.cmd.CmdMsg} 对称。
 * <p>
 * 充电实时数据 / 运营信息发布到 {@code vcpp.data}，交易记录发布到 {@code vcpp.order}，
 * 消息体统一为 JSON 字符串。
 * </p>
 */
@Data
public class UpstreamDataMsg<T> implements Serializable {

	@Serial
	private static final long serialVersionUID = 4827619304526183741L;

	private DataType dataType; // 数据类型（按需补充枚举值）

	private String event; // 原始帧/事件名，便于后续映射到 dataType

	@JSONField(format = "yyyy-MM-dd HH:mm:ss.SSS")
	private LocalDateTime eventTime = LocalDateTime.now(); // 消息事件时间

	private String deviceNo; // 桩号

	private Integer gunNo; // 枪号（桩级数据可为空）

	private String protocol = "ykc"; // 协议标识

	private String versionLabel; // 协议版本 V15 / V16 ...

	private T data; // 业务数据
}
