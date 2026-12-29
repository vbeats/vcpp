package com.csf.vcpp.cmd;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

@Data
public class CmdMsg<T> implements Serializable {

	@Serial
	private static final long serialVersionUID = -513477915493859066L;

	private String protocol; // ykc || .....

	private String versionLabel; // V15 V17 .....

	private int sequence = 0; // 序列号

	private byte encryptFlag = 0x00; // 加密标志 0x00 不加密  0x01 des加密

	private CmdType cmdType; // 平台指令

	private String deviceNo; // 桩号

	private T data;

	@JSONField(format = "yyyy-MM-dd HH:mm:ss.SSS")
	private LocalDateTime eventTime = LocalDateTime.now(); // 消息事件时间
}
